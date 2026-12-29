package com.cem.create_circuit.world;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.compat.CreateBridge;
import com.cem.create_circuit.compat.Sensors;
import com.cem.create_circuit.net.Net;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/**
 * A needle for one number: what the block it is fixed to has to say, a bus channel, or the strength on a redstone
 * link frequency. The last two show things that are far away. Stands like a {@link MeterBlock}.
 */
public final class DashboardGaugeBlock extends BaseEntityBlock implements BusNetwork.Conductor, IWrenchable {

    public static final MapCodec<DashboardGaugeBlock> CODEC = simpleCodec(DashboardGaugeBlock::new);
    /** Away from the block it is fixed to. */
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final BooleanProperty TURNED = MeterBlock.TURNED;

    /** What it can show; the number is stored, so only append. */
    public enum Source {
        SPEED(Sensors.Mode.SPEED, 255, " RPM"), FLUID(Sensors.Mode.FLUID, 100, " %"), VEHICLE(Sensors.Mode.VEHICLE, 50, ""),
        ENERGY(Sensors.Mode.ENERGY, 100, " %"), STRESS(Sensors.Mode.STRESS, 100, " %"), ITEMS(Sensors.Mode.ITEMS, 100, " %"),
        CHANNEL(null, 100, ""), FREQUENCY(null, 15, "");

        final Sensors.Mode sensor;
        /** The end of the scale when nobody chose another one. */
        public final int max;
        final String unit;

        Source(Sensors.Mode sensor, int max, String unit) {
            this.sensor = sensor;
            this.max = max;
            this.unit = unit;
        }

        public Component label() {
            return Component.translatable(sensor == null ? "gauge.create_circuit.source." + ordinal() : Sensors.Mode.key(sensor.ordinal()));
        }

        public static Source of(int id) {
            return values()[Math.clamp(id, 0, values().length - 1)];
        }
    }

    public DashboardGaugeBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP).setValue(TURNED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, TURNED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return MeterBlock.towards(defaultBlockState(), context);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        boolean quarter = rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90;
        Direction facing = state.getValue(FACING);
        return facing.getAxis().isHorizontal() ? state.setValue(FACING, rotation.rotate(facing)) : quarter ? state.cycle(TURNED) : state;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    public BlockState getRotatedBlockState(BlockState state, Direction side) {
        return MeterBlock.wrenched(state, side);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return MeterBlock.shape(state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    /** A cable goes on where there is no dial. */
    @Override
    public boolean connects(BlockState state, Direction side) {
        return !MeterBlock.dial(state, side);
    }

    @Override
    public Direction lies(BlockState state) {
        return state.getValue(FACING).getOpposite();
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        BusNetwork.changed(level, pos);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        super.onRemove(state, level, pos, now, moved);
        BusNetwork.changed(level, pos);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof Entity e ? e.signal() : 0;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof Entity) {
            Net.openGauge(sp, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? (l, p, s, be) -> ((Entity) be).moveNeedle() : (l, p, s, be) -> ((Entity) be).serverTick();
    }

    public static final class Entity extends BlockEntity implements IHaveGoggleInformation {
        private Source source = Source.SPEED;
        private int channel;
        private int max = Source.SPEED.max;
        private String frequency = "";
        /** What it shows, or -1 when there is nothing to read. */
        private int value = -1;
        private int age;
        private CreateBridge.Receiver receiver;
        private float needle, before;

        public Entity(BlockPos pos, BlockState state) {
            super(Reg.DASHBOARD_GAUGE_ENTITY.get(), pos, state);
        }

        public Source source() {
            return source;
        }

        public int channel() {
            return channel;
        }

        public int value() {
            return value;
        }

        public String frequency() {
            return frequency;
        }

        /** The end of the scale, at least 1. */
        public int max() {
            return max;
        }

        public void configure(int newSource, int newChannel, int newMax) {
            source = Source.of(newSource);
            channel = newChannel & BusNetwork.CHANNELS - 1;
            max = Math.clamp(newMax, 1, 255);
            changed();
        }

        /** Listens to a frequency from now on, written as "item|item". */
        public void listen(String text) {
            frequency = text;
            source = Source.FREQUENCY;
            max = source.max;
            silence();
            changed();
        }

        /** For the W scenes, where nothing is measured. */
        public void show(Source what, int newMax, int now) {
            source = what;
            max = newMax;
            value = now;
        }

        private void changed() {
            value = measure();
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }

        void serverTick() {
            if (age++ % 4 != 0) {
                return;
            }
            int now = measure();
            if (now != value) {
                value = now;
                changed();
            }
        }

        private int measure() {
            if (source != Source.FREQUENCY) {
                silence();
            }
            return switch (source) {
                case CHANNEL -> BusNetwork.at(level, worldPosition).read(level, channel);
                case FREQUENCY -> {
                    if (frequency.isEmpty()) {
                        yield -1;
                    }
                    if (receiver == null) {
                        receiver = new CreateBridge.Receiver(this, frequency);
                        receiver.connect();
                    }
                    yield receiver.received();
                }
                default -> {
                    Direction facing = getBlockState().getValue(FACING);
                    yield Sensors.read(level, worldPosition.relative(facing.getOpposite()), facing, source.sensor.ordinal());
                }
            };
        }

        private void silence() {
            if (receiver != null) {
                receiver.disconnect();
                receiver = null;
            }
        }

        @Override
        public void setRemoved() {
            silence();
            super.setRemoved();
        }

        @Override
        public void onChunkUnloaded() {
            silence();
            super.onChunkUnloaded();
        }

        /** Where the needle stands, 0 to 1. */
        public float share() {
            return Mth.clamp(value / (float) max, 0, 1);
        }

        int signal() {
            return value <= 0 ? 0 : Math.max(1, Math.round(share() * 15));
        }

        private void moveNeedle() {
            before = needle;
            needle += (share() - needle) * 0.125f;
        }

        public float needle(float partialTick) {
            return Mth.lerp(partialTick, before, needle);
        }

        /** "45 %" or "128 RPM" */
        public String text() {
            return value < 0 ? "-" : value + source.unit;
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
            ElectricBlock.line(tooltip, getBlockState().getBlock().getName().withStyle(ChatFormatting.WHITE));
            ElectricBlock.line(tooltip, source.label().copy().withStyle(ChatFormatting.GRAY));
            ElectricBlock.line(tooltip, Component.literal(text()).withStyle(ChatFormatting.AQUA));
            return true;
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putInt("Source", source.ordinal());
            tag.putInt("Channel", channel);
            tag.putInt("Max", max);
            tag.putInt("Value", value);
            tag.putString("Frequency", frequency);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            if (tag.contains("Source")) {
                source = Source.of(tag.getInt("Source"));
                channel = tag.getInt("Channel") & BusNetwork.CHANNELS - 1;
                max = Math.clamp(tag.getInt("Max"), 1, 255);
                value = tag.getInt("Value");
                frequency = tag.getString("Frequency");
            }
        }

        @Override
        public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
            return saveCustomOnly(registries);
        }

        @Override
        public ClientboundBlockEntityDataPacket getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }
    }
}
