package com.cem.create_circuit.compat;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.item.Fabrication;
import com.simibubi.create.content.kinetics.deployer.DeployerApplicationRecipe;
import com.simibubi.create.content.kinetics.deployer.DeployerRecipeSearchEvent;
import com.simibubi.create.content.kinetics.deployer.ItemApplicationRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.Optional;

/**
 * Lets deployers drill, fit and solder boards. The recipes are built on demand because the result carries
 * the design of the workpiece, which a data pack recipe cannot do.
 */
final class DeployerSteps {

    /** Above ordinary deploying recipes (50), below a running sequenced assembly (100). */
    private static final int PRIORITY = 75;

    private DeployerSteps() {
    }

    static void search(DeployerRecipeSearchEvent event) {
        ItemStack piece = event.getInventory().getItem(0);
        ItemStack tool = event.getInventory().getItem(1);
        Fabrication.Step step = Fabrication.find(piece, tool);
        if (step != null) {
            event.addRecipe(() -> Optional.of(recipe(step, piece, tool)), PRIORITY);
        }
    }

    /** The deployer damages tools that have durability and uses up everything else by itself. */
    private static RecipeHolder<DeployerApplicationRecipe> recipe(Fabrication.Step step, ItemStack piece, ItemStack tool) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, "deploying/" + step.id());
        var builder = new ItemApplicationRecipe.Builder<>(DeployerApplicationRecipe::new, id)
                .require(Ingredient.of(piece.getItem())).require(Ingredient.of(tool.getItem())).output(step.result());
        return new RecipeHolder<>(id, builder.build());
    }
}
