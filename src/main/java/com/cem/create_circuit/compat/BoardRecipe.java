package com.cem.create_circuit.compat;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.Reg;
import com.cem.create_circuit.world.CircuitRef;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.List;

/**
 * Printing and etching in a basin. The data pack recipes say what is needed and are what recipe viewers
 * show; before a machine runs one, it is replaced by a copy whose result carries the design.
 */
public final class BoardRecipe extends BasinRecipe {

    /** The printed design that has to lie in the basin; it is not used up. Null when etching. */
    private CircuitRef stamp;

    private BoardRecipe(ProcessingRecipeParams params) {
        super(params);
    }

    /** Replaces the plain recipes in a list of matches; those without a design to carry are dropped. */
    public static List<Recipe<?>> carryDesigns(BasinBlockEntity basin, List<Recipe<?>> matches) {
        List<Recipe<?>> out = new ArrayList<>(matches.size());
        for (Recipe<?> r : matches) {
            if (makes(r, Reg.PATTERNED_PLATE.get())) {
                add(out, basin, (BasinRecipe) r, Reg.PCB_DESIGN.get(), true);
            } else if (makes(r, Reg.BLANK_PCB.get())) {
                add(out, basin, (BasinRecipe) r, Reg.PATTERNED_PLATE.get(), false);
            } else {
                out.add(r);
            }
        }
        return out;
    }

    /** Someone may have taken the design out while the machine was running. */
    public boolean ready(BasinBlockEntity basin) {
        return stamp == null || stamp.equals(find(basin, Reg.PCB_DESIGN.get()));
    }

    private static boolean makes(Recipe<?> r, Item item) {
        return r instanceof BasinRecipe b && !(r instanceof BoardRecipe)
                && b.getRollableResults().stream().anyMatch(o -> o.getStack().is(item));
    }

    private static void add(List<Recipe<?>> out, BasinBlockEntity basin, BasinRecipe plain, Item carrier, boolean keep) {
        CircuitRef design = find(basin, carrier);
        if (design == null) {
            return;
        }
        ItemStack sample = new ItemStack(carrier);
        NonNullList<Ingredient> needs = NonNullList.create();
        for (Ingredient i : plain.getIngredients()) {
            if (!i.test(sample)) {
                needs.add(i);
            } else if (!keep) {
                needs.add(DataComponentIngredient.of(false, Reg.CIRCUIT.get(), design, carrier));
            }
        }
        NonNullList<ProcessingOutput> gives = NonNullList.create();
        for (ProcessingOutput o : plain.getRollableResults()) {
            ItemStack stack = o.getStack().copy();
            if (stack.is(Reg.PATTERNED_PLATE.get()) || stack.is(Reg.BLANK_PCB.get())) {
                stack.set(Reg.CIRCUIT.get(), design);
            }
            gives.add(new ProcessingOutput(stack, o.getChance()));
        }
        BoardRecipe made = new StandardProcessingRecipe.Builder<>(BoardRecipe::new,
                ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, "board_step"))
                .withItemIngredients(needs).withItemOutputs(gives)
                .withFluidIngredients(plain.getFluidIngredients()).withFluidOutputs(plain.getFluidResults())
                .duration(plain.getProcessingDuration()).requiresHeat(plain.getRequiredHeat()).build();
        made.stamp = keep ? design : null;
        out.add(made);
    }

    private static CircuitRef find(BasinBlockEntity basin, Item carrier) {
        for (IItemHandler items : List.<IItemHandler>of(basin.getInputInventory(), basin.getOutputInventory())) {
            for (int i = 0; i < items.getSlots(); i++) {
                ItemStack s = items.getStackInSlot(i);
                if (s.is(carrier) && s.has(Reg.CIRCUIT.get())) {
                    return s.get(Reg.CIRCUIT.get());
                }
            }
        }
        return null;
    }
}
