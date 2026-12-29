package com.cem.create_circuit.world;

import com.cem.create_circuit.Reg;
import com.simibubi.create.content.kinetics.saw.SawBlock;
import com.simibubi.create.content.kinetics.saw.SawBlockEntity;
import com.simibubi.create.content.processing.recipe.ProcessingInventory;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Create's Saw on wires: three items at once and trees three times as fast, for the cube of the stress. */
public final class ElectricSawBlock extends SawBlock {

    public static final int BATCH = 3;
    /** Create's Saw needs 4 for each RPM. */
    public static final double STRESS = 4 * 4 * 4;

    public ElectricSawBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        return state.setValue(FACING, Aim.or(context, state.getValue(FACING)));
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return false;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        PowerGrids.removed(state, level, pos, now, moved);
        super.onRemove(state, level, pos, now, moved);
    }

    @Override
    public BlockEntityType<? extends SawBlockEntity> getBlockEntityType() {
        return Reg.ELECTRIC_SAW_ENTITY.get();
    }

    public static final class Entity extends SawBlockEntity implements ElectricMachine {
        /** Made in {@link #addBehaviours}, which the constructor above this one calls. */
        private ElectricDrive drive;
        /** Items under the blade; with fewer than three it works faster instead. */
        private int batch = BATCH;

        public Entity(BlockPos pos, BlockState state) {
            super(Reg.ELECTRIC_SAW_ENTITY.get(), pos, state);
            boolean bulk = inventory.getSlotLimit(0) > 1;
            inventory = new ProcessingInventory(this::start) {
                @Override
                public int getSlotLimit(int slot) {
                    return bulk || slot > 0 ? 64 : BATCH;
                }
            };
            inventory.remainingTime = -1;
        }

        @Override
        public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
            super.addBehaviours(behaviours);
            drive = new ElectricDrive(this, STRESS);
            drive.addTo(behaviours, new DriveSlot(8, (state, side) -> {
                Vec3 out = Vec3.atLowerCornerOf(side.getNormal()).scale(0.5).add(0.5, 0.5, 0.5);
                // beside the blade if it looks sideways, else across from the terminals
                return isHorizontal(state) ? side.getAxis().isHorizontal() && side.getAxis() != state.getValue(FACING).getAxis()
                        : MachineTurn.saw(new Vec3(0.5, 0.5, 1), state).distanceToSqr(out) < 0.01;
            }));
        }

        @Override
        public ElectricDrive drive() {
            return drive;
        }

        @Override
        public boolean busy() {
            if (shouldRun()) {
                BlockState target = level.getBlockState(getBreakingPos());
                return canBreak(target, target.getDestroySpeed(level, getBreakingPos()));
            }
            return canProcess() && !inventory.isEmpty() && inventory.remainingTime > 0;
        }

        @Override
        public Vec3 terminal(BlockState state, int index) {
            return MachineTurn.saw(new Vec3(index == 0 ? 4.5 / 16 : 11.5 / 16, (isHorizontal(state) ? 8 : 7) / 16.0, -1 / 16.0), state);
        }

        @Override
        public void tick() {
            int count = inventory.getStackInSlot(0).getCount();
            if (count > 0) {
                batch = Math.min(count, BATCH);
            }
            super.tick();
        }

        @Override
        protected float getBreakSpeed() {
            return Math.abs(drive.rpm() / 100f) * BATCH;
        }

        @Override
        public float getTheoreticalSpeed() {
            return drive.rpm() * (canProcess() ? (float) BATCH / batch : 1);
        }

        @Override
        public void onLoad() {
            super.onLoad();
            PowerGrids.join(this);
        }

        @Override
        public void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
            super.write(tag, registries, clientPacket);
            drive.write(tag);
        }

        @Override
        protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
            drive.read(tag);
            super.read(tag, registries, clientPacket);
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
            super.addToGoggleTooltip(tooltip, sneaking);
            drive.tooltip(tooltip);
            return true;
        }
    }
}
