package com.cem.create_circuit.world;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.Grid;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Locale;

/**
 * One piece of the ring around a {@link RingGeneratorBlock large generator}: iron, windings and a steel
 * shell. It turns the right way by itself once a rotor finds it, and carries the terminals of that generator.
 */
public final class GeneratorHousingBlock extends ElectricBlock implements IWrenchable {

    public enum Shape implements StringRepresentable {
        LOOSE, EDGE, CORNER;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    public static final EnumProperty<Shape> SHAPE = EnumProperty.create("shape", Shape.class);
    /** Quarter turns clockwise, seen from the front: an edge starts at the top, a corner at the top right. */
    public static final IntegerProperty TURN = IntegerProperty.create("turn", 0, 3);

    public GeneratorHousingBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.Z).setValue(SHAPE, Shape.LOOSE).setValue(TURN, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, SHAPE, TURN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(AXIS, Aim.around(context, context.getHorizontalDirection()).getAxis());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        boolean quarter = rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90;
        return quarter ? state.cycle(AXIS) : state;
    }

    /** The rotor decides once it belongs to one. */
    @Override
    public BlockState getRotatedBlockState(BlockState state, Direction side) {
        return state.getValue(SHAPE) == Shape.LOOSE && side.getAxis().isVertical() ? state.cycle(AXIS) : state;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    public static final class Entity extends Base {
        /** Where the rotor is, relative to this block. */
        private BlockPos rotor;

        public Entity(BlockPos pos, BlockState state) {
            super(Reg.HOUSING_ENTITY.get(), pos, state);
        }

        /** The rotor this block belongs to, or null. */
        public RingGeneratorBlock.Entity generator() {
            return rotor != null && level != null && level.isLoaded(worldPosition.offset(rotor))
                    && level.getBlockEntity(worldPosition.offset(rotor)) instanceof RingGeneratorBlock.Entity g
                    && !g.isRemoved() && g.surrounds(worldPosition) ? g : null;
        }

        /** A rotor asks for this block; one that already belongs to another says no. */
        boolean join(RingGeneratorBlock.Entity by, Direction.Axis axis, int right, int up, int radius) {
            RingGeneratorBlock.Entity now = generator();
            if (now != null && now != by) {
                return false;
            }
            if (now == null) {
                rotor = by.getBlockPos().subtract(worldPosition);
                Ports.changed(this);
            }
            boolean corner = Math.abs(right) == radius && Math.abs(up) == radius;
            int turn = corner ? (up > 0 ? right > 0 ? 0 : 3 : right > 0 ? 1 : 2) : up == radius ? 0 : right == radius ? 1 : up == -radius ? 2 : 3;
            look(getBlockState().setValue(AXIS, axis).setValue(SHAPE, corner ? Shape.CORNER : Shape.EDGE).setValue(TURN, turn));
            return true;
        }

        void release() {
            rotor = null;
            look(getBlockState().setValue(SHAPE, Shape.LOOSE).setValue(TURN, 0));
            Ports.changed(this);
        }

        private void look(BlockState state) {
            if (state != getBlockState()) {
                level.setBlock(worldPosition, state, Block.UPDATE_CLIENTS);
            }
        }

        @Override
        public Electric feeder() {
            RingGeneratorBlock.Entity g = generator();
            return g != null && g.complete() ? g : null;
        }

        /** Corners have no room for terminals. */
        @Override
        public boolean takesWires() {
            return getBlockState().getValue(SHAPE) != Shape.CORNER;
        }

        @Override
        public Vec3 terminal(BlockState state, int index) {
            double x = index == 0 ? 5 / 16.0 : 11 / 16.0, y = 15.5 / 16;
            for (int i = state.getValue(TURN); i > 0; i--) {
                double old = x;
                x = y;
                y = 1 - old;
            }
            return Electric.spin(new Vec3(x, y, 0.5), state.getValue(AXIS) == Direction.Axis.Z ? Direction.NORTH : Direction.EAST);
        }

        @Override
        public void solved(Grid grid, int[] node) {
            double volts = grid.seen(node[0], node[1]);
            RingGeneratorBlock.Entity g = generator();
            ports().measure(volts, g == null ? 0 : g.ports().amps(), g == null ? 0 : g.ports().watts());
            ports().share();
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            if (rotor != null) {
                tag.put("Rotor", NbtUtils.writeBlockPos(rotor));
            }
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            rotor = NbtUtils.readBlockPos(tag, "Rotor").orElse(null);
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
            RingGeneratorBlock.Entity g = generator();
            if (g != null) {
                return g.addToGoggleTooltip(tooltip, sneaking);
            }
            super.addToGoggleTooltip(tooltip, sneaking);
            line(tooltip, Component.translatable("goggles.create_circuit.housing.loose").withStyle(ChatFormatting.GRAY));
            return true;
        }
    }
}
