package com.breakinblocks.mienergytiers.mixin;

import aztech.modern_industrialization.api.energy.CableTier;
import aztech.modern_industrialization.api.energy.MIEnergyStorage;
import aztech.modern_industrialization.machines.blockentities.AbstractStorageMachineBlockEntity;
import aztech.modern_industrialization.machines.blockentities.TransformerMachineBlockEntity;
import com.breakinblocks.mienergytiers.energy.AmperagePolicy;
import com.breakinblocks.mienergytiers.power.GeneratorHatchAmperage;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractStorageMachineBlockEntity.class)
abstract class TransformerAmperageMixin {
    @Shadow
    @Final
    protected MIEnergyStorage extractable;

    @Shadow
    @Final
    protected CableTier from;

    @Shadow
    @Final
    protected CableTier to;

    @Inject(
            method =
                    "<init>(Laztech/modern_industrialization/machines/BEP;Laztech/modern_industrialization/api/energy/CableTier;Laztech/modern_industrialization/api/energy/CableTier;Ljava/lang/String;JZ)V",
            at = @At("RETURN"))
    private void miEnergyTiers$stepDownAmperage(CallbackInfo ci) {
        if (!((Object) this instanceof TransformerMachineBlockEntity)) return;
        long outputEu = to.getEu();
        if (outputEu <= 0 || from.getEu() <= outputEu) return;
        GeneratorHatchAmperage.set(extractable, Math.min(AmperagePolicy.maxAmps(to), from.getEu() / outputEu));
    }
}
