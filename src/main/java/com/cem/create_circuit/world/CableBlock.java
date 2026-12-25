package com.cem.create_circuit.world;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Ribbon cable: joins boards, racks, screens, keyboards and interface modules into one network. */
public final class CableBlock extends PipeBlock implements BusNetwork.Conductor, IWrenchable {

    public static final MapCodec<CableBlock> CODEC = simpleCodec(CableBlock::new);
    /** What it lies on. */
    public static final DirectionProperty SIDE = DirectionProperty.create("side");

    public CableBlock(Properties properties) {
        super(2.5f / 16, properties);
        BlockState s = stateDefinition.any();
        for (var p : PROPERTY_BY_DIRECTION.values()) {
            s = s.setValue(p, false);
        }
        registerDefaultState(s.setValue(SIDE, Direction.DOWN));
    }

    @Override
    protected MapCodec<? extends PipeBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SIDE, NORTH, EAST, SOUTH, WEST, UP, DOWN);
    }

    /** Goes on like the cable or device that was clicked, otherwise it lies on the clicked block. */
    private static Direction side(BlockPlaceContext context) {
        Direction on = context.getClickedFace().getOpposite();
        BlockPos pos = context.getClickedPos();
        BlockState clicked = context.getLevel().getBlockState(pos.relative(on));
        if (clicked.getBlock() instanceof BusNetwork.Conductor c) {
            Direction lies = c.lies(clicked);
            if (lies != null) {
                return lies;
            }
            BlockPos below = pos.below();
            return context.getLevel().getBlockState(below).isFaceSturdy(context.getLevel(), below, Direction.UP) ? Direction.DOWN : on;
        }
        return on;
    }

    @Override
    public Direction lies(BlockState state) {
        return state.getValue(SIDE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = Shapes.empty();
        for (CablePath.Box b : CablePath.of(level, pos, state)) {
            double[] c = new double[6];
            for (int i = 0; i < 3; i++) {
                c[i] = Math.clamp(b.from()[i], 0, 16);
                c[i + 3] = Math.clamp(b.to()[i], 0, 16);
            }
            if (c[0] < c[3] && c[1] < c[4] && c[2] < c[5]) {
                shape = Shapes.or(shape, box(c[0], c[1], c[2], c[3], c[4], c[5]));
            }
        }
        return shape;
    }

    @Override
    public BlockState getRotatedBlockState(BlockState state, Direction side) {
        Direction lies = state.getValue(SIDE);
        return state.setValue(SIDE, lies.getAxis() == side.getAxis() ? lies.getOpposite() : lies.getClockWise(side.getAxis()));
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState s = state.setValue(SIDE, rotation.rotate(state.getValue(SIDE)));
        for (Direction d : Direction.values()) {
            s = s.setValue(PROPERTY_BY_DIRECTION.get(rotation.rotate(d)), state.getValue(PROPERTY_BY_DIRECTION.get(d)));
        }
        return s;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState s = state.setValue(SIDE, mirror.mirror(state.getValue(SIDE)));
        for (Direction d : Direction.values()) {
            s = s.setValue(PROPERTY_BY_DIRECTION.get(mirror.mirror(d)), state.getValue(PROPERTY_BY_DIRECTION.get(d)));
        }
        return s;
    }

    private static boolean joins(BlockGetter level, BlockPos pos, Direction d) {
        BlockState other = level.getBlockState(pos.relative(d));
        return other.getBlock() instanceof BusNetwork.Conductor c && c.connects(other, d.getOpposite());
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState s = defaultBlockState().setValue(SIDE, side(context));
        for (Direction d : Direction.values()) {
            s = s.setValue(PROPERTY_BY_DIRECTION.get(d), joins(context.getLevel(), context.getClickedPos(), d));
        }
        return s;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction d, BlockState neighbour, LevelAccessor level,
                                     BlockPos pos, BlockPos other) {
        return state.setValue(PROPERTY_BY_DIRECTION.get(d), joins(level, pos, d));
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!old.is(this)) {
            BusNetwork.changed(level, pos);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        super.onRemove(state, level, pos, now, moved);
        if (!now.is(this)) {
            BusNetwork.changed(level, pos);
        }
    }
}
