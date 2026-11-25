package com.breakinblocks.mienergytiers.mixin.tesseract;

import aztech.modern_industrialization.machines.recipe.MachineRecipe;
import com.breakinblocks.mienergytiers.power.BatchPolicy;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.swedz.tesseract.neoforge.compat.mi.component.craft.multiplied.MultipliedCrafterComponent;
import net.swedz.tesseract.neoforge.compat.mi.machine.blockentity.multiblock.multiplied.AbstractElectricMultipliedCraftingMultiblockBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MultipliedCrafterComponent.class)
abstract class MultipliedCrafterComponentMixin {
    @Shadow(remap = false)
    private int recipeMultiplier;

    @ModifyReturnValue(method = "calculateMultiplier", at = @At("RETURN"), remap = false)
    private int miEnergyTiers$fitBatchToHatches(int multiplier, RecipeHolder<MachineRecipe> recipe) {
        MultipliedCrafterComponent crafter = (MultipliedCrafterComponent) (Object) this;
        if (multiplier <= 1
                || !(crafter.getBehavior()
                        instanceof AbstractElectricMultipliedCraftingMultiblockBlockEntity machine)) {
            return multiplier;
        }
        long unitEu = Math.max(machine.getBaseRecipeEu(), recipe.value().eu);
        long cap = machine.getMaxRecipeEu();
        int previous = recipeMultiplier;
        try {
            return BatchPolicy.fitMultiplier(multiplier, cap, batch -> {
                recipeMultiplier = batch;
                return crafter.transformEuCost(unitEu, 0);
            });
        } finally {
            recipeMultiplier = previous;
        }
    }
}
