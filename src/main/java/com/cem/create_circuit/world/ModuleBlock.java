package com.cem.create_circuit.world;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.compat.CreateBridge;
import com.cem.create_circuit.compat.Sensors;
import com.cem.create_circuit.net.Net;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Interface module: sits at a machine, points at it, and connects it to one bus channel. Lets a
 * computer read and steer machines that are far away from the board.
 */
public final class ModuleBlock extends BaseEntityBlock implements BusNetwork.Conductor, IWrenchable {

    public static final MapCodec<ModuleBlock> CODEC = simpleCodec(ModuleBlock::new);
    /** Points at the machine. */
    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    /** The first modes are {@link Sensors.Mode}; these follow. The number is stored, so {@link Sensors.Mode#VEHICLE} came last. */
    public static final int REDSTONE_IN = 10, REDSTONE_OUT = 11, SPEED_OUT = 12, SPEED_REVERSE_OUT = 13, RHEOSTAT_OUT = 14, VEHICLE = 15, MODES = 16;

    public ModuleBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, Aim.or(context, context.getClickedFace().getOpposite()));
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
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public boolean connects(BlockState state, Direction side) {
        return side != state.getValue(FACING);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : (l, p, s, be) -> ((Entity) be).serverTick();
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        BusNetwork.changed(level, pos);
        if (old.is(this)) {
            level.updateNeighborsAt(pos.relative(state.getValue(FACING)), this);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        super.onRemove(state, level, pos, now, moved);
        BusNetwork.changed(level, pos);
        if (now != state) {
            level.updateNeighborsAt(pos.relative(state.getValue(FACING)), this);
        }
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return direction == state.getValue(FACING).getOpposite() && level.getBlockEntity(pos) instanceof Entity e ? e.signal : 0;
    }

    @Override
    protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return getSignal(state, level, pos, direction);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof Entity e) {
            Net.openModule(sp, pos, e.mode, e.channel, e.value);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    public static final class Entity extends BlockEntity {
        private int mode;
        private int channel;
        private int value;
        private int signal;
        private int age;

        public Entity(BlockPos pos, BlockState state) {
            super(Reg.MODULE_ENTITY.get(), pos, state);
        }

        public int mode() {
            return mode;
        }

        public int channel() {
            return channel;
        }

        public int value() {
            return value;
        }

        public void configure(int newMode, int newChannel) {
            mode = Math.clamp(newMode, 0, MODES - 1);
            channel = newChannel & BusNetwork.CHANNELS - 1;
            setSignal(0);
            setChanged();
        }

        void serverTick() {
            Direction d = getBlockState().getValue(FACING);
            BlockPos target = worldPosition.relative(d);
            BusNetwork bus = BusNetwork.at(level, worldPosition);
            switch (mode) {
                case REDSTONE_OUT -> {
                    value = bus.read(level, channel);
                    setSignal(Math.min(15, value));
                }
                case SPEED_OUT, SPEED_REVERSE_OUT -> {
                    value = bus.read(level, channel);
                    CreateBridge.setSpeed(level, target, mode == SPEED_OUT ? value : -value);
                }
                case RHEOSTAT_OUT -> {
                    value = bus.read(level, channel);
                    if (level.getBlockEntity(target) instanceof RheostatBlock.Entity rheostat) {
                        rheostat.setRemoteLevel(value);
                    }
                }
                default -> {
                    if (age++ % 4 == 0) {
                        value = mode == REDSTONE_IN ? level.getSignal(target, d)
                                : Math.max(0, Sensors.read(level, target, d.getOpposite(), mode == VEHICLE ? Sensors.Mode.VEHICLE.ordinal() : mode));
                    }
                    bus.write(level, channel, value);
                }
            }
        }

        private void setSignal(int s) {
            if (s != signal) {
                signal = s;
                setChanged();
                BlockPos target = worldPosition.relative(getBlockState().getValue(FACING));
                level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
                level.updateNeighborsAt(target, getBlockState().getBlock());
            }
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putInt("Mode", mode);
            tag.putInt("Channel", channel);
            tag.putInt("Signal", signal);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            mode = Math.clamp(tag.getInt("Mode"), 0, MODES - 1);
            channel = tag.getInt("Channel") & BusNetwork.CHANNELS - 1;
            signal = Math.clamp(tag.getInt("Signal"), 0, 15);
        }
    }
}
