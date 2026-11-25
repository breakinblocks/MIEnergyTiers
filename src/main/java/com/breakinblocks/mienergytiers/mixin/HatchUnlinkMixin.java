package com.breakinblocks.mienergytiers.mixin;

import aztech.modern_industrialization.machines.blockentities.hatches.EnergyHatch;
import aztech.modern_industrialization.machines.multiblocks.HatchBlockEntity;
import com.breakinblocks.mienergytiers.power.GeneratorHatchAmperage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HatchBlockEntity.class)
abstract class HatchUnlinkMixin {
    @Inject(method = "unlink", at = @At("HEAD"))
    private void miEnergyTiers$clearGeneratorAmperage(CallbackInfo ci) {
        if ((Object) this instanceof EnergyHatch hatch) {
            GeneratorHatchAmperage.clear(((EnergyHatchAccessor) hatch).miEnergyTiers$getExtractable());
        }
    }
}
