package com.cem.create_circuit.world;

import com.cem.create_circuit.Reg;
import com.simibubi.create.content.kinetics.millstone.MillstoneBlock;
import com.simibubi.create.content.kinetics.millstone.MillstoneBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/** Create's Millstone on wires: three times as fast, for the cube of the stress. */
public final class ElectricGrinderBlock extends MillstoneBlock {

    /** The side of the terminals. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final int FASTER = 3;
    /** Create's Millstone needs 4 for each RPM. */
    public static final double STRESS = 4 * 4 * 4;

    public ElectricGrinderBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, Aim.around(context, context.getHorizontalDirection().getOpposite()).getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.block();
    }

    /** No cogwheel drives it. */
    @Override
    public boolean isSmallCog() {
        return false;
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
    public BlockEntityType<? extends MillstoneBlockEntity> getBlockEntityType() {
        return Reg.ELECTRIC_GRINDER_ENTITY.get();
    }

    public static final class Entity extends MillstoneBlockEntity implements ElectricMachine {
        /** Made in {@link #addBehaviours}, which the constructor above this one calls. */
        private ElectricDrive drive;

        public Entity(BlockPos pos, BlockState state) {
            super(Reg.ELECTRIC_GRINDER_ENTITY.get(), pos, state);
        }

        @Override
        public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
            super.addBehaviours(behaviours);
            drive = new ElectricDrive(this, STRESS);
            drive.addTo(behaviours, new DriveSlot(12, (state, side) -> side.getAxis().isHorizontal() && side != state.getValue(FACING)));
        }

        @Override
        public ElectricDrive drive() {
            return drive;
        }

        @Override
        public boolean busy() {
            return timer > 0;
        }

        @Override
        public Vec3 terminal(BlockState state, int index) {
            return Electric.spin(new Vec3(index == 0 ? 4.5 / 16 : 11.5 / 16, 12.5 / 16, -1 / 16.0), state.getValue(FACING));
        }

        @Override
        public int getProcessingSpeed() {
            return super.getProcessingSpeed() * FASTER;
        }

        @Override
        public float getTheoreticalSpeed() {
            return drive.rpm();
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
