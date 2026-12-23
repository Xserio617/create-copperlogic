package com.cem.create_circuit.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.List;

/** The board as an item: placeable, and carries its design. */
public class CircuitBlockItem extends BlockItem {

    public CircuitBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    /** The item has its own name; the block is called differently. */
    @Override
    public String getDescriptionId() {
        return getOrCreateDescriptionId();
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        CircuitItem.upgrade(stack, level);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        CircuitItem.describe(stack, tooltip);
    }
}
