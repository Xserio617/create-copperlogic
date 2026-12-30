package com.cem.create_circuit.world;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.net.Net;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The Engineer's Table: opens the editor and keeps all unfinished drawings. The creative one gives finished boards. */
public final class TableBlock extends BaseEntityBlock implements IWrenchable {

    public static final MapCodec<TableBlock> CODEC = simpleCodec(TableBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public TableBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    /** Whether the table there gives finished boards instead of printed paper. */
    public static boolean creative(BlockGetter level, BlockPos pos) {
        return level.getBlockState(pos).is(Reg.CREATIVE_TABLE.get());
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
        return defaultBlockState().setValue(FACING, Aim.around(context, context.getHorizontalDirection().getOpposite()));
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
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof Entity table) {
            Net.openTable(sp, table);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Any item that carries a design can be laid on the table to edit a copy of it. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        CircuitRef ref = stack.get(Reg.CIRCUIT.get());
        if (ref == null) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level instanceof ServerLevel sl && level.getBlockEntity(pos) instanceof Entity table) {
            Design d = DesignLibrary.get(sl.getServer()).design(ref.id());
            boolean ok = d != null && table.save(table.freeName(d.name), d);
            player.displayClientMessage(Component.translatable("message.create_circuit." + (ok ? "copied" : "table_full")), true);
            level.playSound(null, pos, SoundEvents.VILLAGER_WORK_CARTOGRAPHER, SoundSource.BLOCKS, 0.6f, 1.2f);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** A drawing inside the item: its name and where the {@link DesignLibrary} keeps it. */
    public record Kept(String name, String id) {
        public static final Codec<Kept> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("name").forGetter(Kept::name), Codec.STRING.fieldOf("id").forGetter(Kept::id)).apply(i, Kept::new));
        public static final StreamCodec<ByteBuf, Kept> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, Kept::name, ByteBufCodecs.STRING_UTF8, Kept::id, Kept::new);
    }

    /** In creative mode blocks drop nothing, but drawings are work. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && player.isCreative() && level.getBlockEntity(pos) instanceof Entity table && !table.drafts.isEmpty()) {
            dropResources(state, level, pos, table);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    /** The same for a Wrench. */
    @Override
    public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        boolean keep = context.getPlayer() != null && context.getPlayer().isCreative() && level.getBlockEntity(pos) instanceof Entity table && !table.drafts.isEmpty();
        List<ItemStack> drops = keep && level instanceof ServerLevel sl ? getDrops(state, sl, pos, level.getBlockEntity(pos)) : List.of();
        InteractionResult result = IWrenchable.super.onSneakWrenched(state, context);
        if (!level.getBlockState(pos).is(this)) {
            drops.forEach(d -> popResource(level, pos, d));
        }
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (this == Reg.CREATIVE_TABLE.get()) {
            tooltip.add(Component.translatable("tooltip.create_circuit.creative_table").withStyle(ChatFormatting.GRAY));
        }
        List<Kept> kept = stack.getOrDefault(Reg.DRAWINGS.get(), List.of());
        if (!kept.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.create_circuit.drawings", kept.size()).withStyle(ChatFormatting.GRAY));
        }
    }

    public static final class Entity extends BlockEntity {
        public static final int MAX_DRAFTS = 48;
        private static final int MAX_TOTAL = 1_500_000;

        private final Map<String, byte[]> drafts = new LinkedHashMap<>();

        public Entity(BlockPos pos, BlockState state) {
            super(Reg.TABLE_ENTITY.get(), pos, state);
        }

        /** Tells two drawings apart without sending them; never 0. */
        public static int mark(byte[] drawing) {
            int h = Arrays.hashCode(drawing);
            return h == 0 ? 1 : h;
        }

        public Map<String, byte[]> drafts() {
            return Collections.unmodifiableMap(drafts);
        }

        public boolean save(String name, Design design) {
            byte[] data = design.toBytes();
            int total = data.length;
            for (var e : drafts.entrySet()) {
                total += e.getKey().equals(name) ? 0 : e.getValue().length;
            }
            if (total > MAX_TOTAL || !drafts.containsKey(name) && drafts.size() >= MAX_DRAFTS) {
                return false;
            }
            drafts.put(name, data);
            setChanged();
            return true;
        }

        public void delete(String name) {
            if (drafts.remove(name) != null) {
                setChanged();
            }
        }

        public String freeName(String wish) {
            return Design.freeName(wish, drafts::containsKey);
        }

        @Override
        protected void collectImplicitComponents(DataComponentMap.Builder components) {
            super.collectImplicitComponents(components);
            if (!(level instanceof ServerLevel server) || drafts.isEmpty()) {
                return;
            }
            DesignLibrary lib = DesignLibrary.get(server.getServer());
            List<Kept> kept = new ArrayList<>();
            drafts.forEach((name, data) -> {
                try {
                    kept.add(new Kept(name, lib.add(Design.fromBytes(data))));
                } catch (IOException e) {
                    CreateCircuit.LOGGER.warn("Drawing {} cannot be read: {}", name, e.getMessage());
                }
            });
            components.set(Reg.DRAWINGS.get(), List.copyOf(kept));
        }

        @Override
        protected void applyImplicitComponents(DataComponentInput input) {
            super.applyImplicitComponents(input);
            if (level instanceof ServerLevel server) {
                DesignLibrary lib = DesignLibrary.get(server.getServer());
                for (Kept k : input.getOrDefault(Reg.DRAWINGS.get(), List.<Kept>of())) {
                    byte[] data = lib.bytes(k.id());
                    if (data != null) {
                        drafts.put(k.name(), data);
                    }
                }
            }
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            ListTag list = new ListTag();
            drafts.forEach((name, data) -> {
                CompoundTag t = new CompoundTag();
                t.putString("Name", name);
                t.putByteArray("Data", data);
                list.add(t);
            });
            tag.put("Drafts", list);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            drafts.clear();
            ListTag list = tag.getList("Drafts", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag t = list.getCompound(i);
                drafts.put(t.getString("Name"), t.getByteArray("Data"));
            }
        }
    }
}
