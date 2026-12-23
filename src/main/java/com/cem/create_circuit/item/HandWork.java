package com.cem.create_circuit.item;

import com.cem.create_circuit.world.HostBlock;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Work by hand: workpiece in one hand, tool or material in the other, right-click. */
public final class HandWork {

    private HandWork() {
    }

    public static void onItem(PlayerInteractEvent.RightClickItem event) {
        if (work(event.getEntity(), event.getHand())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        }
    }

    public static void onBlock(PlayerInteractEvent.RightClickBlock event) {
        // a board or rack that was clicked handles the held item itself
        if (!(event.getLevel().getBlockState(event.getPos()).getBlock() instanceof HostBlock)
                && work(event.getEntity(), event.getHand())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        }
    }

    private static boolean work(Player player, InteractionHand used) {
        if (used != InteractionHand.MAIN_HAND) {
            return false; // the main hand click has already done the work
        }
        InteractionHand pieceHand = InteractionHand.OFF_HAND;
        Fabrication.Step step = Fabrication.find(player.getOffhandItem(), player.getMainHandItem());
        if (step == null) {
            pieceHand = InteractionHand.MAIN_HAND;
            step = Fabrication.find(player.getMainHandItem(), player.getOffhandItem());
        }
        if (step == null) {
            return false;
        }
        if (!player.level().isClientSide) {
            ItemStack piece = player.getItemInHand(pieceHand);
            ItemStack tool = pieceHand == InteractionHand.MAIN_HAND ? player.getOffhandItem() : player.getMainHandItem();
            ItemStack done = Fabrication.byHand(step, tool, player);
            piece.shrink(1);
            if (piece.isEmpty()) {
                player.setItemInHand(pieceHand, done);
            } else {
                Fabrication.give(player, done);
            }
            player.level().playSound(null, player.blockPosition(), sound(step.id()), SoundSource.PLAYERS, 0.6f, 1.3f);
        }
        return true;
    }

    public static SoundEvent sound(String step) {
        return switch (step) {
            case "drill" -> SoundEvents.GRINDSTONE_USE;
            case "fit" -> SoundEvents.ITEM_FRAME_ADD_ITEM;
            default -> SoundEvents.LAVA_EXTINGUISH;
        };
    }
}
