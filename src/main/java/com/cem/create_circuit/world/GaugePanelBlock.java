package com.cem.create_circuit.world;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.net.Net;
import com.cem.create_circuit.world.DashboardGaugeBlock.Source;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/**
 * Three dials on a flat panel: a large one with a red and a black needle, and a small one on each side of it. It lies
 * on a wall, the floor, the ceiling or a tank, and every needle shows something of its own.
 */
public final class GaugePanelBlock extends BaseEntityBlock implements BusNetwork.Conductor, IWrenchable {

    public static final MapCodec<GaugePanelBlock> CODEC = simpleCodec(GaugePanelBlock::new);
    public static final EnumProperty<AttachFace> FACE = BlockStateProperties.ATTACH_FACE;
    /** Away from the wall; on the floor and at the ceiling where the player looked. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** The needles in their order. */
    public static final int LEFT = 0, RED = 1, BLACK = 2, RIGHT = 3;
    private static final int THICK = 4;

    public GaugePanelBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACE, AttachFace.WALL).setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACE, FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction front = Aim.top(context);
        return front.getAxis().isHorizontal() ? defaultBlockState().setValue(FACING, front)
                : defaultBlockState().setValue(FACE, front == Direction.UP ? AttachFace.FLOOR : AttachFace.CEILING)
                .setValue(FACING, context.getHorizontalDirection());
    }

    /** Where the dials look. */
    public static Direction front(BlockState state) {
        return switch (state.getValue(FACE)) {
            case FLOOR -> Direction.UP;
            case CEILING -> Direction.DOWN;
            case WALL -> state.getValue(FACING);
        };
    }

    /** Where twelve o'clock is. */
    public static Direction top(BlockState state) {
        return switch (state.getValue(FACE)) {
            case FLOOR -> state.getValue(FACING);
            case CEILING -> state.getValue(FACING).getOpposite();
            case WALL -> Direction.UP;
        };
    }

    /** The needle of the dial that was hit; the large one has two, this is the red one. */
    public static int dial(BlockState state, Vec3 inBlock) {
        Direction top = top(state);
        Vec3 p = inBlock.subtract(0.5, 0.5, 0.5);
        double x = p.dot(Vec3.atLowerCornerOf(Side.right(front(state), top).getNormal())) * 16;
        double y = p.dot(Vec3.atLowerCornerOf(top.getNormal())) * 16;
        return Math.hypot(x, y - 2) < 5 || Math.abs(x) < 1 ? RED : x < 0 ? LEFT : RIGHT;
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
    public BlockState getRotatedBlockState(BlockState state, Direction side) {
        return side.getAxis().isVertical() ? state.setValue(FACING, state.getValue(FACING).getClockWise()) : state;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (front(state)) {
            case UP -> Block.box(0, 0, 0, 16, THICK, 16);
            case DOWN -> Block.box(0, 16 - THICK, 0, 16, 16, 16);
            case NORTH -> Block.box(0, 0, 16 - THICK, 16, 15, 16);
            case SOUTH -> Block.box(0, 0, 0, 16, 15, THICK);
            case WEST -> Block.box(16 - THICK, 0, 0, 16, 15, 16);
            case EAST -> Block.box(0, 0, 0, THICK, 15, 16);
        };
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public boolean connects(BlockState state, Direction side) {
        return side != front(state);
    }

    @Override
    public Direction lies(BlockState state) {
        return front(state).getOpposite();
    }

    /** The socket is at the bottom; from the other sides a cable goes on under the dials. */
    @Override
    public float gap(BlockState state, Direction side) {
        Direction top = top(state);
        return side == top ? 1 : side.getAxis() == top.getAxis() || side.getAxis() == front(state).getAxis() ? 0 : 3;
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

    /** The red needle starts with what the block behind it has to say. */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof Entity e) {
            e.choose();
        }
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof Entity e ? e.hands.get(RED).signal() : 0;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof Entity) {
            Net.openGauge(sp, pos, dial(state, hit.getLocation().subtract(Vec3.atLowerCornerOf(pos))));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? (l, p, s, be) -> ((Entity) be).hands.forEach(GaugeHand::move) : (l, p, s, be) -> ((Entity) be).serverTick();
    }

    public static final class Entity extends BlockEntity implements IHaveGoggleInformation, GaugeHand.Holder {
        /** The black needle is hidden until it has something to show. */
        private final List<GaugeHand> hands = List.of(new GaugeHand(this, Source.CHANNEL), new GaugeHand(this, Source.CHANNEL),
                new GaugeHand(this, Source.FREQUENCY), new GaugeHand(this, Source.CHANNEL));
        private int age;

        public Entity(BlockPos pos, BlockState state) {
            super(Reg.GAUGE_PANEL_ENTITY.get(), pos, state);
            for (int i = 0; i < hands.size(); i++) {
                hands.get(i).configure(hands.get(i).source().ordinal(), i, hands.get(i).max());
            }
        }

        @Override
        public List<GaugeHand> hands() {
            return hands;
        }

        @Override
        public Direction front() {
            return GaugePanelBlock.front(getBlockState());
        }

        private void choose() {
            for (Source s : List.of(Source.FLUID, Source.ENERGY, Source.STRESS, Source.SPEED, Source.VEHICLE, Source.ITEMS)) {
                if (hands.get(RED).touch(s) >= 0) {
                    configure(RED, s.ordinal(), RED, s.max);
                    return;
                }
            }
        }

        /** Which needle of a dial a frequency is for: the second one on the large dial goes to the black needle. */
        public int free(int dial) {
            GaugeHand red = hands.get(RED);
            return dial == RED && red.source() == Source.FREQUENCY && !red.frequency().isEmpty() && hands.get(BLACK).frequency().isEmpty() ? BLACK : dial;
        }

        /** For the W scenes, where nothing is measured. */
        public void show(int hand, Source what, int max, int now) {
            hands.get(hand).show(what, max, now);
        }

        void serverTick() {
            if (age++ % 4 == 0) {
                measure();
            }
        }

        @Override
        public void setRemoved() {
            hands.forEach(GaugeHand::silence);
            super.setRemoved();
        }

        @Override
        public void onChunkUnloaded() {
            hands.forEach(GaugeHand::silence);
            super.onChunkUnloaded();
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
            ElectricBlock.line(tooltip, getBlockState().getBlock().getName().withStyle(ChatFormatting.WHITE));
            for (int i = 0; i < hands.size(); i++) {
                GaugeHand h = hands.get(i);
                if (i != BLACK || h.value() >= 0) {
                    ElectricBlock.line(tooltip, name(i).withStyle(ChatFormatting.GRAY).append(": ")
                            .append(Component.literal(h.text()).withStyle(ChatFormatting.AQUA)));
                }
            }
            return true;
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            ListTag list = new ListTag();
            for (GaugeHand h : hands) {
                CompoundTag one = new CompoundTag();
                h.save(one);
                list.add(one);
            }
            tag.put("Hands", list);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            ListTag list = tag.getList("Hands", Tag.TAG_COMPOUND);
            for (int i = 0; i < Math.min(list.size(), hands.size()); i++) {
                hands.get(i).load(list.getCompound(i));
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

    public static net.minecraft.network.chat.MutableComponent name(int hand) {
        return Component.translatable("gauge.create_circuit.hand." + hand);
    }
}
