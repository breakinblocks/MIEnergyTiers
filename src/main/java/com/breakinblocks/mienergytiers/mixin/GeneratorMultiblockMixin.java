package com.breakinblocks.mienergytiers.mixin;

import aztech.modern_industrialization.machines.blockentities.hatches.EnergyHatch;
import aztech.modern_industrialization.machines.blockentities.multiblocks.GeneratorMultiblockBlockEntity;
import aztech.modern_industrialization.machines.components.FluidItemConsumerComponent;
import aztech.modern_industrialization.machines.multiblocks.HatchBlockEntity;
import aztech.modern_industrialization.machines.multiblocks.HatchTypes;
import aztech.modern_industrialization.machines.multiblocks.ShapeMatcher;
import com.breakinblocks.mienergytiers.power.GeneratorHatchAmperage;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GeneratorMultiblockBlockEntity.class)
abstract class GeneratorMultiblockMixin {
    @Shadow
    @Final
    private FluidItemConsumerComponent fluidConsumer;

    @Inject(method = "onRematch", at = @At("TAIL"))
    private void miEnergyTiers$outputHatchAmperage(ShapeMatcher matcher, CallbackInfo ci) {
        if (!matcher.isMatchSuccessful()) return;
        for (HatchBlockEntity hatch : matcher.getMatchedHatches()) {
            if (hatch instanceof EnergyHatch energyHatch && hatch.getHatchType() == HatchTypes.ENERGY_OUTPUT) {
                GeneratorHatchAmperage.set(
                        ((EnergyHatchAccessor) energyHatch).miEnergyTiers$getExtractable(),
                        GeneratorHatchAmperage.amps(energyHatch.getCableTier(), fluidConsumer.maxEuProduction));
            }
        }
    }
}
