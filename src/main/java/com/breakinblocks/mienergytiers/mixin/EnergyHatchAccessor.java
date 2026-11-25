package com.breakinblocks.mienergytiers.mixin;

import aztech.modern_industrialization.api.energy.MIEnergyStorage;
import aztech.modern_industrialization.machines.blockentities.hatches.EnergyHatch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(EnergyHatch.class)
public interface EnergyHatchAccessor {
    @Accessor("extractable")
    MIEnergyStorage miEnergyTiers$getExtractable();
}
