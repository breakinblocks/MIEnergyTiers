package com.breakinblocks.mienergytiers.mixin;

import aztech.modern_industrialization.api.energy.CableTier;
import com.breakinblocks.mienergytiers.energy.AmperagePolicy;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CableTier.class)
abstract class CableTierMixin {
    @Unique
    private static volatile List<CableTier> miEnergyTiers$sortedTiers;

    @ModifyConstant(method = "getMaxTransfer", constant = @Constant(longValue = 8L))
    private long miEnergyTiers$cableAmps(long amps) {
        return AmperagePolicy.CABLE_AMPS;
    }

    @Inject(method = "allTiers", at = @At("HEAD"), cancellable = true)
    private static void miEnergyTiers$cachedTiers(CallbackInfoReturnable<List<CableTier>> cir) {
        List<CableTier> cached = miEnergyTiers$sortedTiers;
        if (cached != null) {
            cir.setReturnValue(cached);
        }
    }

    @Inject(method = "allTiers", at = @At("RETURN"))
    private static void miEnergyTiers$storeTiers(CallbackInfoReturnable<List<CableTier>> cir) {
        miEnergyTiers$sortedTiers = cir.getReturnValue();
    }

    @Inject(method = "addTier", at = @At("TAIL"))
    private static void miEnergyTiers$clearTiers(CableTier tier, CallbackInfo ci) {
        miEnergyTiers$sortedTiers = null;
    }
}
