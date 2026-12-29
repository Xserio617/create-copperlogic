package com.cem.create_circuit.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Behaviour shared by blocks that carry circuits: ticking, redstone and the ribbon cable network. */
public abstract class HostBlock extends BaseEntityBlock implements BusNetwork.Conductor {

    protected HostBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : (l, p, s, be) -> {
            if (be instanceof CircuitHostEntity host) {
                host.serverTick();
            }
        };
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        BusNetwork.changed(level, pos);
        if (old.is(this) && level.getBlockEntity(pos) instanceof CircuitHostEntity host) {
            host.turned();
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        boolean gone = !state.is(now.getBlock());
        if (gone && !moved && level.getBlockEntity(pos) instanceof CircuitHostEntity host) {
            for (int i = 0; i < host.slots(); i++) {
                popResource(level, pos, host.card(i));
            }
        }
        super.onRemove(state, level, pos, now, moved);
        BusNetwork.changed(level, pos);
        if (level.getBlockState(pos) != state) { // gone, or turned with a wrench
            for (Direction d : Direction.values()) {
                level.updateNeighborsAt(pos.relative(d), this);
            }
        }
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    /** The querying block sits on the side opposite to {@code direction}. */
    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return level.getBlockEntity(pos) instanceof CircuitHostEntity host ? host.signal(direction.getOpposite()) : 0;
    }

    @Override
    protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return level.getBlockEntity(pos) instanceof CircuitHostEntity host
                && direction == host.front() ? host.signal(direction.getOpposite()) : 0;
    }
}
