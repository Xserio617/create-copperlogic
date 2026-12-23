package com.cem.create_circuit.item;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.world.CircuitRef;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.function.Supplier;

/**
 * The part of the production chain that is one tool or material applied to one workpiece, so the same
 * rules serve work by hand and Create's deployers. Printing and etching happen in a basin instead, see
 * {@link com.cem.create_circuit.compat.BoardRecipe}.
 */
public final class Fabrication {

    /** What happens to the applied item. */
    public enum Use { DAMAGE, CONSUME }

    /**
     * @param result one finished workpiece
     * @param use    what happens to the tool
     */
    public record Step(String id, ItemStack result, Use use) {
    }

    private Fabrication() {
    }

    /** The step that {@code tool} performs on {@code piece}, or null. Changes neither. */
    public static Step find(ItemStack piece, ItemStack tool) {
        if (piece.isEmpty() || tool.isEmpty()) {
            return null;
        }
        CircuitRef ref = piece.get(Reg.CIRCUIT.get());
        if (ref == null) {
            return null;
        }
        if (piece.is(Reg.PATTERNED_PLATE.get())) {
            return tool.is(Reg.IRON_TOOL.get()) ? step("clean", new ItemStack(Reg.COPPER_CLAD_PLATE.get()), Use.DAMAGE) : null;
        }
        if (piece.is(Reg.BLANK_PCB.get())) {
            if (tool.is(Reg.HAND_DRILL.get()) && RefillableItem.usable(tool)) {
                return step("drill", next(piece, Reg.DRILLED_PCB), Use.DAMAGE);
            }
            return tool.is(Reg.DRILL_BIT.get()) ? step("drill", next(piece, Reg.DRILLED_PCB), Use.CONSUME) : null;
        }
        if (!piece.is(Reg.DRILLED_PCB.get()) || piece.getOrDefault(Reg.SOLDERED.get(), false)) {
            return null;
        }
        ItemStack out = piece.copyWithCount(1);
        if (!piece.getOrDefault(Reg.FITTED.get(), false)) {
            if (!tool.is(kit(ref))) {
                return null;
            }
            out.set(Reg.FITTED.get(), true);
            return step("fit", out, Use.CONSUME);
        }
        boolean iron = tool.is(Reg.SOLDERING_IRON.get()) && RefillableItem.usable(tool);
        if (!iron && !tool.is(Reg.SOLDER.get())) {
            return null;
        }
        out.set(Reg.SOLDERED.get(), true);
        return step("solder", out, iron ? Use.DAMAGE : Use.CONSUME);
    }

    private static Step step(String id, ItemStack result, Use use) {
        return new Step(id, result, use);
    }

    private static ItemStack next(ItemStack from, Supplier<? extends Item> item) {
        ItemStack out = new ItemStack(item.get());
        out.set(Reg.CIRCUIT.get(), from.get(Reg.CIRCUIT.get()));
        return out;
    }

    /** Component kit for a design. */
    public static Item kit(CircuitRef ref) {
        return switch (ref.tier()) {
            case 0 -> Reg.PARTS_BASIC.get();
            case 1 -> Reg.PARTS_LOGIC.get();
            default -> Reg.PARTS_ADVANCED.get();
        };
    }

    /** What has to be done or is needed next, or null when the piece is finished. */
    public static Component nextStep(ItemStack piece) {
        CircuitRef ref = piece.get(Reg.CIRCUIT.get());
        Item needed = null;
        if (ref == null) {
            return null;
        } else if (piece.is(Reg.PCB_DESIGN.get())) {
            return Component.translatable("tooltip.create_circuit.next.print");
        } else if (piece.is(Reg.PATTERNED_PLATE.get())) {
            return Component.translatable("tooltip.create_circuit.next.etch");
        } else if (piece.is(Reg.BLANK_PCB.get())) {
            needed = Reg.HAND_DRILL.get();
        } else if (piece.is(Reg.DRILLED_PCB.get()) && !piece.getOrDefault(Reg.SOLDERED.get(), false)) {
            needed = piece.getOrDefault(Reg.FITTED.get(), false) ? Reg.SOLDERING_IRON.get() : kit(ref);
        }
        return needed == null ? null : needed.getDescription();
    }

    /** Pays for one step and returns the finished piece. The caller removes one workpiece. */
    public static ItemStack byHand(Step step, ItemStack tool, Player player) {
        switch (step.use()) {
            case DAMAGE -> tool.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
            case CONSUME -> tool.consume(1, player);
        }
        return step.result().copy();
    }

    public static void give(Player player, ItemStack stack) {
        if (!player.addItem(stack)) {
            player.drop(stack, false);
        }
    }
}
