package com.breakinblocks.mienergytiers.mixin.tesseract;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.swedz.tesseract.neoforge.compat.mi.component.craft.AbstractModularCrafterComponent;
import net.swedz.tesseract.neoforge.compat.mi.component.craft.ModularCrafterAccessBehavior;
import net.swedz.tesseract.neoforge.compat.mi.machine.blockentity.multiblock.multiplied.AbstractElectricMultipliedCraftingMultiblockBlockEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AbstractModularCrafterComponent.class)
abstract class ModularCrafterComponentMixin {
    @Shadow(remap = false)
    @Final
    protected ModularCrafterAccessBehavior behavior;

    @WrapOperation(
            method = "getRecipeMaxEu",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/swedz/tesseract/neoforge/compat/mi/component/craft/AbstractModularCrafterComponent;transformEuCost(JJ)J",
                            ordinal = 2),
            remap = false)
    private long miEnergyTiers$capRecipeMaxEu(
            AbstractModularCrafterComponent<?> crafter, long eu, long bonusEu, Operation<Long> original) {
        return miEnergyTiers$capped(original.call(crafter, eu, bonusEu));
    }

    @WrapOperation(
            method = "getRecipeMaxEfficiencyTicks",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/swedz/tesseract/neoforge/compat/mi/component/craft/AbstractModularCrafterComponent;transformEuCost(JJ)J",
                            ordinal = 1),
            remap = false)
    private long miEnergyTiers$capEfficiencyTarget(
            AbstractModularCrafterComponent<?> crafter, long eu, long bonusEu, Operation<Long> original) {
        return miEnergyTiers$capped(original.call(crafter, eu, bonusEu));
    }

    @Unique
    private long miEnergyTiers$capped(long transformed) {
        if (behavior instanceof AbstractElectricMultipliedCraftingMultiblockBlockEntity machine) {
            return Math.min(transformed, machine.getMaxRecipeEu());
        }
        return transformed;
    }
}
