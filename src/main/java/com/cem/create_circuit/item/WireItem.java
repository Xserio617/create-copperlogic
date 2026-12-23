package com.cem.create_circuit.item;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.world.Electric;
import com.cem.create_circuit.world.Ports;
import com.cem.create_circuit.world.PowerGrids;
import com.cem.create_circuit.world.WireKind;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Hung from one terminal to another with two clicks. Bare wire joins single terminals; a cord and a
 * high-voltage line join plus to plus and minus to minus at once.
 */
public final class WireItem extends Item {

    /** Where the first click was. */
    public record Start(BlockPos pos, int terminal) {
        public static final Codec<Start> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockPos.CODEC.fieldOf("pos").forGetter(Start::pos),
                Codec.INT.fieldOf("terminal").forGetter(Start::terminal)).apply(i, Start::new));
        public static final StreamCodec<ByteBuf, Start> STREAM_CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, Start::pos, ByteBufCodecs.VAR_INT, Start::terminal, Start::new);
    }

    public final WireKind kind;

    public WireItem(Properties properties, WireKind kind) {
        super(properties);
        this.kind = kind;
    }

    /** The terminal a click means; a pair always starts at the plus side of a pair. */
    public int aim(BlockEntity be, Vec3 hit) {
        int terminal = Ports.nearest(be, hit);
        return kind.cores == 2 ? terminal & ~1 : terminal;
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        BlockEntity be = Electric.at(level, context.getClickedPos());
        if (player == null || !(be instanceof Electric e && e.takesWires())) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        int terminal = aim(be, context.getClickLocation());
        Start start = stack.get(Reg.WIRE_START.get());
        BlockEntity from = start != null && level.isLoaded(start.pos) ? level.getBlockEntity(start.pos) : null;
        if (!(from instanceof Electric first) || start.terminal + kind.cores - 1 >= first.terminals()) {
            stack.set(Reg.WIRE_START.get(), new Start(be.getBlockPos(), terminal));
            say(player, Component.translatable("wire.create_circuit.start"), ChatFormatting.GRAY);
            level.playSound(null, be.getBlockPos(), SoundEvents.COPPER_HIT, SoundSource.BLOCKS, 0.6f, 1.3f);
            return InteractionResult.CONSUME;
        }
        String no = PowerGrids.refuse(level, from, start.terminal, be, terminal, kind);
        if (no != null) {
            if (no.equals("same") || no.equals("far")) {
                stack.remove(Reg.WIRE_START.get());
            }
            say(player, Component.translatable("wire.create_circuit." + no, (int) kind.reach), ChatFormatting.RED);
            return InteractionResult.CONSUME;
        }
        int cost = PowerGrids.cost(Ports.end(from, start.terminal).distanceTo(Ports.end(be, terminal)));
        if (!player.hasInfiniteMaterials() && stack.getCount() < cost) {
            say(player, Component.translatable("wire.create_circuit.short", cost), ChatFormatting.RED);
            return InteractionResult.CONSUME;
        }
        PowerGrids.connect(from, start.terminal, be, terminal, kind);
        stack.remove(Reg.WIRE_START.get());
        stack.consume(cost, player);
        level.playSound(null, be.getBlockPos(), SoundEvents.COPPER_PLACE, SoundSource.BLOCKS, 0.8f, 1.2f);
        return InteractionResult.CONSUME;
    }

    /** Sneaking and clicking into the air lets go of the first end. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSecondaryUseActive() && stack.remove(Reg.WIRE_START.get()) != null) {
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.has(Reg.WIRE_START.get());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }

    private static void say(Player player, Component text, ChatFormatting color) {
        player.displayClientMessage(text.copy().withStyle(color), true);
    }
}
