package com.breakinblocks.mienergytiers.mixin;

import aztech.modern_industrialization.api.energy.CableTier;
import com.breakinblocks.mienergytiers.energy.AmperagePolicy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(CableTier.class)
abstract class CableTierMixin {
    @ModifyConstant(method = "getMaxTransfer", constant = @Constant(longValue = 8L))
    private long miEnergyTiers$cableAmps(long amps) {
        return AmperagePolicy.CABLE_AMPS;
    }
}
