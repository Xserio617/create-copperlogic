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

final class DeployerSteps {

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

    private static RecipeHolder<DeployerApplicationRecipe> recipe(Fabrication.Step step, ItemStack piece, ItemStack tool) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, "deploying/" + step.id());
        var builder = new ItemApplicationRecipe.Builder<>(DeployerApplicationRecipe::new, id)
                .require(Ingredient.of(piece.getItem())).require(Ingredient.of(tool.getItem())).output(step.result());
        return new RecipeHolder<>(id, builder.build());
    }
}
