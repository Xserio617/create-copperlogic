package com.cem.create_circuit.item;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.world.Electric;
import com.cem.create_circuit.world.Ports;
import com.cem.create_circuit.world.PowerGrids;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.List;

/**
 * Takes hanging wires off a terminal, all wires of a block when sneaking, and cuts ribbon cable.
 * Ordinary shears can do the first of these.
 */
public final class CableScissorsItem extends Item {

    /** Milliseconds a picture stays while the scissors snip twice: 0 open, 1 half shut, 2 shut. */
    private static final int FRAME = 50;
    private static final int[] SNIP = {1, 2, 1, 0, 1, 2, 1};
    /** When the own player last used them; only counts on the client. */
    private static long snipped = -10_000;

    public CableScissorsItem(Properties properties) {
        super(properties);
    }

    /** Whether this tool takes wires off terminals. */
    public static boolean cutsWires(ItemStack stack) {
        return stack.is(Reg.CABLE_SCISSORS.get()) || stack.is(Tags.Items.TOOLS_SHEAR);
    }

    /** Whether a click takes all wires of the block instead of one terminal. */
    public static boolean cutsAll(ItemStack stack, Player player) {
        return stack.is(Reg.CABLE_SCISSORS.get()) && player.isSecondaryUseActive();
    }

    /** How far they are shut in the hands of someone: 0, 0.5 or 1. */
    public static float shut(LivingEntity holder) {
        if (holder instanceof Player player && player.isLocalPlayer()) {
            long at = (Util.getMillis() - snipped) / FRAME;
            return at < SNIP.length ? SNIP[(int) at] / 2f : 0;
        }
        // of the others only the moving arm is known
        return holder == null || !holder.swinging ? 0 : holder.swingTime == 2 || holder.swingTime == 3 ? 1 : 0.5f;
    }

    private static boolean snip() {
        long now = Util.getMillis();
        if (now - snipped < FRAME * SNIP.length) {
            return false;
        }
        snipped = now;
        return true;
    }

    /** They snip at the air too. The other hand may still do its work. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide && snip()) {
            player.playSound(SoundEvents.SHEEP_SHEAR, 0.35f, 1.5f);
        }
        return InteractionResultHolder.pass(player.getItemInHand(hand));
    }

    /** Comes before the block, which may open a screen or switch itself. */
    public static void onUse(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        if (!cutsWires(stack)) {
            return;
        }
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        Player player = event.getEntity();
        boolean ribbon = stack.is(Reg.CABLE_SCISSORS.get()) && level.getBlockState(pos).is(Reg.CABLE.get());
        BlockEntity be = Electric.at(level, pos);
        if (!ribbon && !(be instanceof Electric e && !e.ports().links().isEmpty()) || !player.mayBuild() || !level.mayInteract(player, pos)) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        if (level.isClientSide) {
            snip();
            return;
        }
        boolean cut = ribbon ? level.destroyBlock(pos, !player.isCreative(), player)
                : PowerGrids.strip(be, cutsAll(stack, player) ? -1 : Ports.nearest(be, event.getHitVec().getLocation())) > 0;
        if (cut) {
            level.playSound(null, pos, SoundEvents.SHEEP_SHEAR, SoundSource.BLOCKS, 0.8f, 1.2f);
            stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(event.getHand()));
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
