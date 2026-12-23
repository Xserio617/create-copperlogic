package com.cem.create_circuit.mixin;

import com.cem.create_circuit.compat.BoardRecipe;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.basin.BasinOperatingBlockEntity;
import net.minecraft.world.item.crafting.Recipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.Optional;

/** Create has no event for basin recipes, and a data pack recipe cannot copy the design to its result. */
@Mixin(value = BasinOperatingBlockEntity.class, remap = false)
abstract class BasinOperatingMixin {

    @Shadow
    protected abstract Optional<BasinBlockEntity> getBasin();

    @Inject(method = "getMatchingRecipes", at = @At("RETURN"), cancellable = true)
    private void create_circuit$carryDesigns(CallbackInfoReturnable<List<Recipe<?>>> cir) {
        List<Recipe<?>> found = cir.getReturnValue();
        if (!found.isEmpty()) {
            getBasin().ifPresent(basin -> cir.setReturnValue(BoardRecipe.carryDesigns(basin, found)));
        }
    }
}
