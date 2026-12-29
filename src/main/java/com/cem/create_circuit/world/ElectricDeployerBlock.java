package com.cem.create_circuit.world;

import com.cem.create_circuit.Reg;
import com.simibubi.create.content.kinetics.deployer.DeployerBlock;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;
import com.simibubi.create.content.kinetics.deployer.DeployerItemHandler;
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
import net.neoforged.neoforge.items.IItemHandler;

import java.util.List;

/** Create's Deployer on wires instead of a shaft; three times as fast, for the cube of the stress. */
public final class ElectricDeployerBlock extends DeployerBlock {

    public static final int FASTER = 3;
    /** Create's Deployer needs 4 for each RPM. */
    public static final double STRESS = 4 * 4 * 4;

    public ElectricDeployerBlock(Properties properties) {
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
    public BlockEntityType<? extends DeployerBlockEntity> getBlockEntityType() {
        return Reg.ELECTRIC_DEPLOYER_ENTITY.get();
    }

    public static final class Entity extends DeployerBlockEntity implements ElectricMachine {
        /** Made in {@link #addBehaviours}, which the constructor above this one calls. */
        private ElectricDrive drive;
        private IItemHandler items;

        public Entity(BlockPos pos, BlockState state) {
            super(Reg.ELECTRIC_DEPLOYER_ENTITY.get(), pos, state);
        }

        @Override
        public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
            super.addBehaviours(behaviours);
            drive = new ElectricDrive(this, STRESS);
            drive.addTo(behaviours, new DriveSlot(8, (state, side) -> {
                Vec3 across = MachineTurn.upright(state) ? new Vec3(0.5, 0, 0.5) : new Vec3(1, 0.5, 0.5);
                return MachineTurn.deployer(across, state).distanceToSqr(Vec3.atLowerCornerOf(side.getNormal()).scale(0.5).add(0.5, 0.5, 0.5)) < 0.01;
            }));
        }

        /** Create only answers this for its own block; without it the hand clicks the wrong side. */
        @Override
        protected Vec3 getMovementVector() {
            return Vec3.atLowerCornerOf(getBlockState().getValue(FACING).getNormal());
        }

        /** Its hand exists from the first tick on. */
        public IItemHandler items() {
            if (items == null && player != null) {
                items = new DeployerItemHandler(this);
            }
            return items;
        }

        @Override
        public void initialize() {
            super.initialize();
            invalidateCapabilities();
        }

        @Override
        public ElectricDrive drive() {
            return drive;
        }

        @Override
        public boolean busy() {
            Object now = state; // its type is hidden
            return !now.toString().equals("WAITING");
        }

        /** One way of the hand is 1000 long. */
        @Override
        protected int getTimerSpeed() {
            return Math.min(1000, super.getTimerSpeed() * FASTER);
        }

        /** Create waits one more tick at the end of each way, which is a lot for a hand as fast as this. */
        @Override
        public void tick() {
            if (timer > 0 && timer <= getTimerSpeed()) {
                timer = 0;
            }
            super.tick();
        }

        @Override
        public Vec3 terminal(BlockState state, int index) {
            double along = index == 0 ? 4.5 / 16 : 11.5 / 16;
            return MachineTurn.deployer(MachineTurn.upright(state) ? new Vec3(along, 17 / 16.0, 7 / 16.0) : new Vec3(-1 / 16.0, along, 7 / 16.0), state);
        }

        @Override
        public void onLoad() {
            super.onLoad();
            PowerGrids.join(this);
        }

        @Override
        public float getTheoreticalSpeed() {
            return drive.rpm();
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
