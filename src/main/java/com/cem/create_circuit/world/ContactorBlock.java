package com.cem.create_circuit.world;

import com.cem.create_circuit.Reg;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** A switch that redstone can work too, so a circuit board can control machines. It protects nothing; the {@link FuseBoxBlock} does. */
public final class ContactorBlock extends SwitchBlock {

    public ContactorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof Entity e) {
            e.setRemoteControl(!state.getValue(CLOSED));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moved) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof Entity e) {
            e.redstone(level.hasNeighborSignal(pos));
        }
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        neighborChanged(state, level, pos, this, pos, moved);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    public static final class Entity extends SwitchBlock.Entity {
        private boolean manual;
        private boolean powered;

        public Entity(BlockPos pos, BlockState state) {
            super(Reg.CONTACTOR_ENTITY.get(), pos, state);
        }

        /** A changing signal decides; it also takes back an earlier click. */
        void redstone(boolean now) {
            if (now != powered) {
                powered = now;
                manual = false;
                update();
            }
        }

        @Override
        public void setRemoteControl(boolean on) {
            manual = on;
            update();
        }

        private void update() {
            set(level, worldPosition, getBlockState(), manual || powered);
            setChanged();
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putBoolean("Manual", manual);
            tag.putBoolean("Powered", powered);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            manual = tag.getBoolean("Manual");
            powered = tag.getBoolean("Powered");
        }
    }
}
