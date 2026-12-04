package com.lanzr.hexranthought.mixin;

import at.petrak.hexcasting.common.recipe.BrainsweepRecipe;
import at.petrak.hexcasting.common.recipe.ingredient.brainsweep.BrainsweepeeIngredient;
import com.lanzr.hexranthought.recipe.TamedWolfBrainsweepSerializer;
import net.minecraft.world.item.crafting.RecipeSerializer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BrainsweepRecipe.class)
public abstract class BrainsweepRecipeMixin {
    @Shadow(remap = false)
    public abstract BrainsweepeeIngredient entityIn();

    @Inject(method = "getSerializer", at = @At("HEAD"), cancellable = true)
    private void hex_ranthought$useTamedWolfSerializer(CallbackInfoReturnable<RecipeSerializer<?>> callback) {
        if (entityIn() instanceof TamedWolfBrainsweepSerializer.TamedWolfIngredient) {
            callback.setReturnValue(TamedWolfBrainsweepSerializer.SERIALIZER.get());
        }
    }
}
