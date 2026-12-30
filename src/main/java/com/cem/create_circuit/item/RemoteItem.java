package com.cem.create_circuit.item;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.compat.CreateBridge;
import com.cem.create_circuit.net.Net;
import com.cem.create_circuit.world.GaugeHand;
import com.cem.create_circuit.world.GaugePanelBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * One button on one redstone link frequency: it sends while the button is held, or until the next click. A click on a
 * Redstone Link takes over its frequency, a click on a gauge hands it on, and sneaking opens its settings.
 */
public final class RemoteItem extends Item {

    /** Create drops a signal that has not been renewed for 30 ticks. */
    private static final int RENEW = 10;

    public RemoteItem(Properties properties) {
        super(properties);
    }

    public static String frequency(ItemStack stack) {
        return stack.getOrDefault(Reg.FREQUENCY.get(), "");
    }

    public static boolean latches(ItemStack stack) {
        return stack.getOrDefault(Reg.LATCH.get(), false);
    }

    public static boolean sending(ItemStack stack) {
        return stack.getOrDefault(Reg.SENDING.get(), false);
    }

    /** From the settings window. */
    public static void configure(Player player, ItemStack stack, String frequency, boolean latch) {
        release(player, stack);
        String clean = CreateBridge.clean(frequency);
        if (clean.equals("|")) {
            stack.remove(Reg.FREQUENCY.get());
        } else {
            stack.set(Reg.FREQUENCY.get(), clean);
        }
        if (latch) {
            stack.set(Reg.LATCH.get(), true);
        } else {
            stack.remove(Reg.LATCH.get());
        }
    }

    private static void release(Entity user, ItemStack stack) {
        if (sending(stack)) {
            send(user.level(), user, stack, false);
            stack.remove(Reg.SENDING.get());
        }
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        if (player == null || !player.mayBuild() || player.isSecondaryUseActive()) {
            return InteractionResult.PASS;
        }
        String of = CreateBridge.frequencyOf(level, pos);
        if (of != null) {
            if (!level.isClientSide) {
                release(player, stack);
                boolean blank = of.equals("|");
                if (blank) {
                    stack.remove(Reg.FREQUENCY.get());
                } else {
                    stack.set(Reg.FREQUENCY.get(), of);
                }
                player.displayClientMessage(Component.translatable("remote.create_circuit." + (blank ? "blank" : "taken")), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (level.getBlockEntity(pos) instanceof GaugeHand.Holder gauge && !frequency(stack).isEmpty()) {
            if (!level.isClientSide) {
                int dial = gauge instanceof GaugePanelBlock.Entity panel
                        ? panel.free(GaugePanelBlock.dial(panel.getBlockState(), context.getClickLocation().subtract(Vec3.atLowerCornerOf(pos)))) : 0;
                gauge.listen(dial, frequency(stack));
                player.displayClientMessage(Component.translatable("remote.create_circuit.given"), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSecondaryUseActive()) {
            if (player instanceof ServerPlayer sp) {
                Net.openRemote(sp, hand);
            }
            return InteractionResultHolder.consume(stack);
        }
        if (frequency(stack).isEmpty()) {
            if (level.isClientSide) {
                player.displayClientMessage(Component.translatable("remote.create_circuit.empty"), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        if (latches(stack)) {
            if (!level.isClientSide) {
                if (sending(stack)) {
                    release(player, stack);
                } else {
                    stack.set(Reg.SENDING.get(), true);
                    send(level, player, stack, true);
                }
            }
            return InteractionResultHolder.consume(stack);
        }
        player.startUsingItem(hand);
        send(level, player, stack, true);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int left) {
        if (left % RENEW == 0) {
            send(level, user, stack, true);
        }
    }

    /** Switched on, it sends for as long as it is in a hand. */
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !sending(stack)) {
            return;
        }
        if (!(entity instanceof Player player) || player.getMainHandItem() != stack && player.getOffhandItem() != stack) {
            release(entity, stack);
        } else if (level.getGameTime() % RENEW == 0) {
            send(level, player, stack, true);
        }
    }

    @Override
    public boolean onDroppedByPlayer(ItemStack stack, Player player) {
        if (!player.level().isClientSide) {
            release(player, stack);
        }
        return true;
    }

    /** Also when the player drops it or takes another item. */
    @Override
    public void onStopUsing(ItemStack stack, LivingEntity user, int left) {
        send(user.level(), user, stack, false);
    }

    private static void send(Level level, Entity user, ItemStack stack, boolean pressed) {
        if (level instanceof ServerLevel && !frequency(stack).isEmpty()) {
            CreateBridge.press(level, user, frequency(stack), pressed);
        }
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return 72_000;
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack old, ItemStack now, boolean slotChanged) {
        return slotChanged || !old.is(now.getItem());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        String frequency = frequency(stack);
        if (frequency.isEmpty()) {
            tooltip.add(Component.translatable("remote.create_circuit.empty").withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("remote.create_circuit.frequency", CreateBridge.name(frequency)).withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("remote.create_circuit." + (latches(stack) ? "click" : "hold")).withStyle(ChatFormatting.DARK_GRAY));
        }
        tooltip.add(Component.translatable("remote.create_circuit.settings").withStyle(ChatFormatting.DARK_GRAY));
    }
}
