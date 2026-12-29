package com.cem.create_circuit.world;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.Grid;
import com.cem.create_circuit.logic.PowerMath;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.kinetics.gauge.GaugeBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/**
 * A voltmeter or an ammeter with a needle, made like Create's gauges. As in class, the first goes across a load
 * and lets almost nothing through, and the second goes into the wire and is almost a wire itself.
 */
public final class MeterBlock extends ElectricBlock.Mounted implements IWrenchable {

    /** The other terminals: a quarter turn on the floor, one above the other on a wall. */
    public static final BooleanProperty TURNED = BooleanProperty.create("turned");
    private static final double VOLTMETER_OHMS = 100_000, AMMETER_OHMS = 0.01;
    /** Where the scales end. */
    public static final double MAX_VOLTS = PowerMath.HIGH_VOLTAGE, MAX_AMPS = 40;

    public final boolean amps;

    public MeterBlock(Properties properties, boolean amps) {
        super(properties);
        this.amps = amps;
        registerDefaultState(defaultBlockState().setValue(TURNED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(TURNED);
    }

    /** On the floor and at the ceiling a dial looks at the player. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return towards(defaultBlockState(), context);
    }

    static BlockState towards(BlockState state, BlockPlaceContext context) {
        Direction face = Aim.top(context);
        return state.setValue(FACING, face).setValue(TURNED,
                face.getAxis().isVertical() && context.getHorizontalDirection().getAxis() == Direction.Axis.Z);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        boolean quarter = rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90;
        return state.getValue(FACING).getAxis().isVertical() ? quarter ? state.cycle(TURNED) : state : super.rotate(state, rotation);
    }

    /** Around its own axis the terminals change places, otherwise it goes to another side. */
    @Override
    public BlockState getRotatedBlockState(BlockState state, Direction side) {
        return wrenched(state, side);
    }

    static BlockState wrenched(BlockState state, Direction side) {
        Direction facing = state.getValue(FACING);
        return facing.getAxis() == side.getAxis() ? state.cycle(TURNED) : state.setValue(FACING, facing.getClockWise(side.getAxis()));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape(state);
    }

    static VoxelShape shape(BlockState state) {
        Direction facing = state.getValue(FACING);
        return GaugeBlock.GAUGE.get(facing, facing.getAxis() == Direction.Axis.Z ? !state.getValue(TURNED) : state.getValue(TURNED));
    }

    /** Whether there is a dial on a side. */
    public static boolean dial(BlockState state, Direction side) {
        Direction facing = state.getValue(FACING);
        return facing.getAxis().isVertical() ? side.getAxis() == (state.getValue(TURNED) ? Direction.Axis.Z : Direction.Axis.X) : side == facing;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof Entity e ? e.signal() : 0;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? (l, pos, s, be) -> ((Entity) be).moveNeedle() : null;
    }

    /** Position of the needle, 0 to 1. The scale is logarithmic, so that 5 V and 2000 V can both be read. */
    public static double needle(boolean amps, double value) {
        double v = Math.abs(value);
        return Math.min(1, amps ? Math.log(1 + v) / Math.log(1 + MAX_AMPS) : Math.log(1 + v / 10) / Math.log(1 + MAX_VOLTS / 10));
    }

    public static final class Entity extends Base {
        private final boolean amps;
        private int element;
        private int shownSignal;
        private float needle, before;

        public Entity(BlockPos pos, BlockState state) {
            super(Reg.METER_ENTITY.get(), pos, state);
            amps = ((MeterBlock) state.getBlock()).amps;
        }

        /** Volts or amperes, whichever it measures. */
        public double value() {
            return amps ? ports().amps() : ports().volts();
        }

        /** For the W scenes, where no current flows. */
        public void show(double volts, double amps) {
            ports().measure(volts, amps, volts * amps);
        }

        int signal() {
            return Mth.ceil(MeterBlock.needle(amps, value()) * 15 - 1e-3);
        }

        private void moveNeedle() {
            before = needle;
            needle += ((float) MeterBlock.needle(amps, value()) - needle) * 0.125f;
        }

        public float needle(float partialTick) {
            return Mth.lerp(partialTick, before, needle);
        }

        /** An ammeter does not care; with a voltmeter the wrong way round the value is below zero. */
        @Override
        public boolean polar() {
            return !amps;
        }

        @Override
        public double maxVolts(int terminal) {
            return PowerMath.HIGH_VOLTAGE;
        }

        @Override
        public Vec3 terminal(BlockState state, int index) {
            return MachineTurn.meter(new Vec3(0.5, 0.5, index == 0 ? -0.75 / 16 : 16.75 / 16), state.getValue(FACING), state.getValue(TURNED));
        }

        @Override
        public void stamp(Grid grid, int[] node) {
            element = grid.resistor(node[0], node[1], amps ? AMMETER_OHMS : VOLTMETER_OHMS);
        }

        @Override
        public void solved(Grid grid, int[] node) {
            double volts = grid.seen(node[0], node[1]);
            double through = amps ? grid.heatingAmps(element) : Math.abs(volts) / VOLTMETER_OHMS;
            ports().measure(volts, through, Math.abs(volts) * through);
            ports().share();
            if (signal() != shownSignal) {
                shownSignal = signal();
                level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
            }
        }

        /** "48.0 V DC" or "1.25 A" */
        public String text() {
            return amps ? number(value(), 2) + " A" : volts(value(), ports().hertz(), 1);
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
            line(tooltip, getBlockState().getBlock().getName().withStyle(ChatFormatting.WHITE));
            line(tooltip, Component.literal(text()).withStyle(ChatFormatting.AQUA));
            line(tooltip, Component.translatable("goggles.create_circuit.meter." + (amps ? "amps" : "volts")).withStyle(ChatFormatting.DARK_GRAY));
            strain(tooltip, this);
            return true;
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            shownSignal = signal();
        }
    }
}
