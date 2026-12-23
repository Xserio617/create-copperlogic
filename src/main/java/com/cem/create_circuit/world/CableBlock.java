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
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/** Ribbon cable: joins boards, racks, screens, keyboards and interface modules into one network. */
public final class CableBlock extends PipeBlock implements BusNetwork.Conductor, IWrenchable {

    public static final MapCodec<CableBlock> CODEC = simpleCodec(CableBlock::new);

    public CableBlock(Properties properties) {
        super(2.5f / 16, properties);
        BlockState s = stateDefinition.any();
        for (var p : PROPERTY_BY_DIRECTION.values()) {
            s = s.setValue(p, false);
        }
        registerDefaultState(s);
    }

    @Override
    protected MapCodec<? extends PipeBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN);
    }

    private static boolean joins(BlockGetter level, BlockPos pos, Direction d) {
        BlockState other = level.getBlockState(pos.relative(d));
        return other.getBlock() instanceof BusNetwork.Conductor c && c.connects(other, d.getOpposite());
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState s = defaultBlockState();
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
