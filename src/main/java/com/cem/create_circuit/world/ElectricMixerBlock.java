package com.cem.create_circuit.world;

import com.cem.create_circuit.Reg;
import com.simibubi.create.AllShapes;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlock;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/** Create's Mixer on wires: does a recipe up to three times in one go, for the cube of the stress. */
public final class ElectricMixerBlock extends HorizontalKineticBlock implements IBE<ElectricMixerBlock.Entity> {

    /** Recipes in one go. */
    public static final int BATCH = 3;
    /** Create's Mixer needs 4 for each RPM. */
    public static final double STRESS = 4 * 4 * 4;

    public ElectricMixerBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(HORIZONTAL_FACING, Direction.NORTH));
    }

    /** The terminals point away from the player. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(HORIZONTAL_FACING, Aim.around(context, context.getHorizontalDirection().getOpposite()).getOpposite());
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return !BasinBlock.isBasin(level, pos.below());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return context instanceof EntityCollisionContext e && e.getEntity() instanceof Player
                ? AllShapes.CASING_14PX.get(Direction.DOWN) : AllShapes.MECHANICAL_PROCESSOR_SHAPE;
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return Direction.Axis.Y;
    }

    @Override
    public SpeedLevel getMinimumRequiredSpeedLevel() {
        return SpeedLevel.MEDIUM;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        PowerGrids.removed(state, level, pos, now, moved);
        super.onRemove(state, level, pos, now, moved);
    }

    @Override
    public Class<Entity> getBlockEntityClass() {
        return Entity.class;
    }

    @Override
    public BlockEntityType<? extends Entity> getBlockEntityType() {
        return Reg.ELECTRIC_MIXER_ENTITY.get();
    }

    public static final class Entity extends MechanicalMixerBlockEntity implements ElectricMachine {
        /** Made in {@link #addBehaviours}, which the constructor above this one calls. */
        private ElectricDrive drive;

        public Entity(BlockPos pos, BlockState state) {
            super(Reg.ELECTRIC_MIXER_ENTITY.get(), pos, state);
        }

        @Override
        public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
            super.addBehaviours(behaviours);
            drive = new ElectricDrive(this, STRESS);
            drive.addTo(behaviours, new DriveSlot(11, (state, side) -> side.getAxis().isHorizontal()));
        }

        @Override
        public ElectricDrive drive() {
            return drive;
        }

        @Override
        public boolean busy() {
            return running;
        }

        @Override
        public Vec3 terminal(BlockState state, int index) {
            return Electric.spin(new Vec3(index == 0 ? 4.5 / 16 : 11.5 / 16, 18 / 16.0, 3 / 16.0), state.getValue(HORIZONTAL_FACING));
        }

        @Override
        protected void applyBasinRecipe() {
            boolean open = getBasin().filter(BasinBlockEntity::canContinueProcessing).isPresent();
            for (int i = 0; i < BATCH && (i == 0 || matchBasinRecipe(currentRecipe)); i++) {
                super.applyBasinRecipe();
            }
            // each time asked for another round; only the last answer counts
            runningTicks = open && matchBasinRecipe(currentRecipe) ? 20 : 21;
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
        protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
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
