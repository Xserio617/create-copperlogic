package com.cem.create_circuit.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;
import java.util.function.Supplier;

/**
 * A tool that runs empty instead of breaking. Right-click it with its supply in the inventory, or use
 * an anvil, to fill it up.
 */
public final class RefillableItem extends Item {

    private final Supplier<? extends Item> supply;
    private final int perItem;

    public RefillableItem(Properties properties, Supplier<? extends Item> supply, int perItem) {
        super(properties);
        this.supply = supply;
        this.perItem = perItem;
    }

    /** False when the tool has to be refilled first. */
    public static boolean usable(ItemStack stack) {
        return !stack.isDamageableItem() || stack.getDamageValue() < stack.getMaxDamage() - 1;
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack candidate) {
        return candidate.is(supply.get());
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack stack, ItemStack other, Slot slot, ClickAction action,
                                            Player player, SlotAccess access) {
        if (action != ClickAction.SECONDARY || !other.is(supply.get()) || !stack.isDamaged()) {
            return false;
        }
        while (stack.isDamaged() && !other.isEmpty()) {
            stack.setDamageValue(Math.max(0, stack.getDamageValue() - perItem));
            other.shrink(1);
        }
        player.playSound(SoundEvents.ARMOR_EQUIP_IRON.value(), 0.6f, 1.4f);
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.create_circuit.charge",
                stack.getMaxDamage() - 1 - stack.getDamageValue(), stack.getMaxDamage() - 1).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.create_circuit.refill", supply.get().getDescription())
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
