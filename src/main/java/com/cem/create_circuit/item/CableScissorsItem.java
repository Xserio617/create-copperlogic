package com.cem.create_circuit.item;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.world.Electric;
import com.cem.create_circuit.world.Ports;
import com.cem.create_circuit.world.PowerGrids;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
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
