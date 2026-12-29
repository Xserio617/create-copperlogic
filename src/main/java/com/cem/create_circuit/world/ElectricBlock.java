package com.cem.create_circuit.world;

import com.cem.create_circuit.logic.Grid;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;
import java.util.Locale;

/** What electric blocks without a shaft share: wires fall off with the block, values reach the goggles. */
public abstract class ElectricBlock extends Block implements EntityBlock {

    protected ElectricBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        PowerGrids.removed(state, level, pos, now, moved);
        super.onRemove(state, level, pos, now, moved);
    }

    /** "48.0 V DC" or "56.0 V AC, 51 Hz"; nothing behind a voltage of 0 */
    public static String volts(double volts, double hertz, int digits) {
        String text = number(volts, digits) + " V";
        return Math.abs(volts) < 0.05 ? text : hertz > 0 ? text + " AC, " + Math.round(hertz) + " Hz" : text + " DC";
    }

    /** Says that a block gets the wrong kind of current. */
    static void needs(List<Component> tooltip, String kind) {
        line(tooltip, Component.translatable("goggles.create_circuit.power.needs_" + kind).withStyle(ChatFormatting.RED));
    }

    /** "48.0 V DC   0.17 A   8 W" */
    static Component reading(Ports ports) {
        return Component.translatable("goggles.create_circuit.power.reading", volts(ports.volts(), ports.hertz(), 1), number(ports.amps(), 2),
                String.valueOf(Math.round(ports.watts()))).withStyle(ChatFormatting.AQUA);
    }

    static String number(double value, int digits) {
        String text = String.format(Locale.ROOT, "%." + digits + "f", value);
        return text.matches("-0\\.0*") ? text.substring(1) : text;
    }

    /** Warns while a block gets more voltage than it is made for. */
    static void strain(List<Component> tooltip, Electric e) {
        if (e.ports().overWire() > 0) {
            line(tooltip, Component.translatable("goggles.create_circuit.power.wire", (int) e.ports().overWire())
                    .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        }
        if (e.ports().strain() > 0 && e.hot()) {
            line(tooltip, Component.translatable("goggles.create_circuit.power.hot", (int) Math.ceil(e.ports().strain() * 100))
                    .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        } else if (e.ports().strain() > 0) {
            line(tooltip, Component.translatable("goggles.create_circuit.power.strain", (int) e.ports().rated(),
                    (int) Math.ceil(e.ports().strain() * 100)).withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        }
    }

    static void line(List<Component> tooltip, Component text) {
        tooltip.add(Component.literal("    ").append(text));
    }

    /** Attached with its foot to the block it was placed on, looking away from it. */
    public abstract static class Mounted extends ElectricBlock {
        public static final DirectionProperty FACING = BlockStateProperties.FACING;

        protected Mounted(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(FACING, Direction.UP));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(FACING, Aim.top(context));
        }

        @Override
        protected BlockState rotate(BlockState state, Rotation rotation) {
            return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
        }

        @Override
        protected BlockState mirror(BlockState state, Mirror mirror) {
            return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
        }

        /** A box on the side the block is attached to; {@code m} margin and {@code h} height in pixels. */
        static VoxelShape foot(Direction facing, int m, int h) {
            int n = 16 - m;
            return switch (facing) {
                case UP -> box(m, 0, m, n, h, n);
                case DOWN -> box(m, 16 - h, m, n, 16, n);
                case NORTH -> box(m, m, 16 - h, n, n, 16);
                case SOUTH -> box(m, m, 0, n, n, h);
                case WEST -> box(16 - h, m, m, 16, n, n);
                case EAST -> box(0, m, m, h, n, n);
            };
        }
    }

    /** Mounted, and turned around its own axis as well. */
    public abstract static class Standing extends Mounted implements Turnable.Standing {
        protected Standing(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(Pose.TURN, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(Pose.TURN);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return placed(defaultBlockState(), context, false);
        }

        @Override
        protected BlockState rotate(BlockState state, Rotation rotation) {
            return turned(state, rotation);
        }

        @Override
        protected BlockState mirror(BlockState state, Mirror mirror) {
            return mirrored(state, mirror);
        }
    }

    /** One of the parts on a ceramic foot, with a terminal at each end. */
    public abstract static class Lying extends ElectricBlock implements Turnable.Lying {
        /** The side it is read from; on a wall the side it stands out to. */
        public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
        private static final VoxelShape[][] SHAPES = Pose.shapes(0, 0, 3, 16, 14, 13);

        protected Lying(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH)
                    .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR).setValue(Pose.TURN, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING, BlockStateProperties.ATTACH_FACE, Pose.TURN);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return placed(defaultBlockState(), context, false);
        }

        @Override
        protected BlockState rotate(BlockState state, Rotation rotation) {
            return turned(state, rotation);
        }

        @Override
        protected BlockState mirror(BlockState state, Mirror mirror) {
            return mirrored(state, mirror);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPES[top(state).ordinal()][front(state).ordinal()];
        }
    }

    /** The entity of a {@link Lying} block. */
    public abstract static class Part extends Base {
        protected Part(BlockEntityType<?> type, BlockPos pos, BlockState state) {
            super(type, pos, state);
        }

        /** What is written on its foot; {@code back} is the side behind it. */
        public abstract String label(boolean back);

        @Override
        public Vec3 terminal(BlockState state, int index) {
            return ((Turnable) state.getBlock()).point(state, new Vec3(index == 0 ? 15 / 16.0 : 1 / 16.0, 13.25 / 16, 0.5));
        }
    }

    public abstract static class Base extends BlockEntity implements Electric, IHaveGoggleInformation {
        private final Ports ports = new Ports(this);

        protected Base(BlockEntityType<?> type, BlockPos pos, BlockState state) {
            super(type, pos, state);
        }

        @Override
        public Ports ports() {
            return ports;
        }

        @Override
        public void onLoad() {
            super.onLoad();
            PowerGrids.join(this);
        }

        @Override
        public int voltage() {
            return (int) Math.round(Math.abs(ports.volts()));
        }

        @Override
        public int powerWatts() {
            return (int) Math.round(Math.abs(ports.watts()));
        }

        @Override
        public boolean overloaded() {
            return ports.strain() > 0;
        }

        @Override
        public void stamp(Grid grid, int[] node) {
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            ports.write(tag);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            ports.read(tag);
        }

        @Override
        public ClientboundBlockEntityDataPacket getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }

        @Override
        public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
            return saveWithoutMetadata(registries);
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
            line(tooltip, getBlockState().getBlock().getName().withStyle(ChatFormatting.WHITE));
            line(tooltip, reading(ports));
            strain(tooltip, this);
            return true;
        }
    }
}
