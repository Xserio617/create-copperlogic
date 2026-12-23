package com.cem.create_circuit.mixin;

import com.cem.create_circuit.compat.BoardRecipe;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import net.minecraft.world.item.crafting.Recipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The design is not an ingredient, so its presence is checked here. */
@Mixin(value = BasinRecipe.class, remap = false)
abstract class BasinRecipeMixin {

    @Inject(method = "apply(Lcom/simibubi/create/content/processing/basin/BasinBlockEntity;Lnet/minecraft/world/item/crafting/Recipe;Z)Z",
            at = @At("HEAD"), cancellable = true)
    private static void create_circuit$needsDesign(BasinBlockEntity basin, Recipe<?> recipe, boolean test,
                                                   CallbackInfoReturnable<Boolean> cir) {
        if (recipe instanceof BoardRecipe board && !board.ready(basin)) {
            cir.setReturnValue(false);
        }
    }
}
