package com.cem.create_circuit.item;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.world.CircuitRef;
import com.cem.create_circuit.world.DesignLibrary;
import com.cem.create_circuit.world.LegacyDesign;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** An item that carries a design through production. */
public final class CircuitItem extends Item {

    public CircuitItem(Properties properties) {
        super(properties);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        upgrade(stack, level);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        describe(stack, tooltip);
    }

    /** Turns a drawing from an older version of the mod into a library entry. */
    static void upgrade(ItemStack stack, Level level) {
        if (level.isClientSide || !stack.has(Reg.LEGACY_DESIGN.get())) {
            return;
        }
        Design d = LegacyDesign.convert(stack.get(Reg.LEGACY_DESIGN.get()));
        stack.remove(Reg.LEGACY_DESIGN.get());
        stack.remove(Reg.LEGACY_ENERGY.get());
        stack.remove(Reg.SOLDERED.get()); // the old parts have no counterpart, the board has to be fitted again
        if (d != null) {
            DesignLibrary lib = DesignLibrary.get(level.getServer());
            stack.set(Reg.CIRCUIT.get(), CircuitRef.of(lib.add(d), d, lib));
        }
    }

    static void describe(ItemStack stack, List<Component> tooltip) {
        CircuitRef ref = stack.get(Reg.CIRCUIT.get());
        if (ref == null) {
            tooltip.add(Component.translatable("tooltip.create_circuit.no_design").withStyle(ChatFormatting.GRAY));
            return;
        }
        tooltip.add(Component.literal(ref.name()).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.create_circuit.parts", ref.parts(), ref.cost()).withStyle(ChatFormatting.GRAY));
        Component next = Fabrication.nextStep(stack);
        if (next != null) {
            tooltip.add(Component.translatable("tooltip.create_circuit.next", next).withStyle(ChatFormatting.DARK_AQUA));
        }
    }
}
