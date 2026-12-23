package com.cem.create_circuit.item;

import com.cem.create_circuit.world.HangingWires;
import com.cem.create_circuit.world.Ports;
import com.cem.create_circuit.world.WireKind;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Dried Kelp wraps a hanging wire, so that it is safe to touch; dye colors the wrapping. */
public final class WireCover {

    private WireCover() {
    }

    /** Whether this item does something to a hanging wire. */
    public static boolean fits(ItemStack stack) {
        return stack.is(Items.DRIED_KELP) || DyeColor.getColor(stack) != null;
    }

    /** Why this item does nothing to a wire, as the end of a translation key, or null. */
    public static String refuse(ItemStack stack, Ports.Link link) {
        if (link.kind == WireKind.CORD) {
            return "cord";
        }
        if (stack.is(Items.DRIED_KELP)) {
            return link.covered() ? "covered" : null;
        }
        return !link.covered() ? "bare" : link.color() == DyeColor.getColor(stack) ? "colored" : null;
    }

    public static void onBlock(PlayerInteractEvent.RightClickBlock event) {
        if (use(event.getEntity(), event.getItemStack())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        }
    }

    public static void onAir(PlayerInteractEvent.RightClickItem event) {
        if (use(event.getEntity(), event.getItemStack())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        }
    }

    /** Whether the click went to a wire, even if nothing came of it. */
    private static boolean use(Player player, ItemStack stack) {
        HangingWires.Hit hit = fits(stack) && player.mayBuild() ? HangingWires.aimed(player) : null;
        if (hit == null || !player.level().mayInteract(player, hit.be().getBlockPos())) {
            return false;
        }
        Level level = player.level();
        if (level.isClientSide) {
            return true;
        }
        String no = refuse(stack, hit.link());
        if (no != null) {
            player.displayClientMessage(Component.translatable("wire.create_circuit." + no).withStyle(ChatFormatting.RED), true);
            return true;
        }
        DyeColor color = DyeColor.getColor(stack);
        Ports.cover(hit.be(), hit.link(), color);
        level.playSound(null, BlockPos.containing(hit.at()), color == null ? SoundEvents.WOOL_PLACE : SoundEvents.DYE_USE, SoundSource.BLOCKS, 0.8f, 1);
        stack.consume(1, player);
        return true;
    }
}
