package com.breakinblocks.mienergytiers.mixin;

import aztech.modern_industrialization.api.energy.CableTier;
import aztech.modern_industrialization.api.energy.MIEnergyStorage;
import aztech.modern_industrialization.machines.blockentities.GeneratorMachineBlockEntity;
import aztech.modern_industrialization.machines.components.FluidItemConsumerComponent;
import com.breakinblocks.mienergytiers.power.GeneratorHatchAmperage;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GeneratorMachineBlockEntity.class)
abstract class GeneratorMachineAmperageMixin {
    @Shadow
    @Final
    private CableTier outputTier;

    @Shadow
    @Final
    private MIEnergyStorage extractable;

    @Shadow
    protected FluidItemConsumerComponent fluidItemConsumer;

    @Inject(
            method =
                    "<init>(Laztech/modern_industrialization/machines/BEP;Ljava/lang/String;ZLaztech/modern_industrialization/api/energy/CableTier;JJLaztech/modern_industrialization/machines/components/FluidItemConsumerComponent;)V",
            at = @At("RETURN"))
    private void miEnergyTiers$generatorAmperage(CallbackInfo ci) {
        GeneratorHatchAmperage.set(
                extractable, GeneratorHatchAmperage.amps(outputTier, fluidItemConsumer.maxEuProduction));
    }
}
