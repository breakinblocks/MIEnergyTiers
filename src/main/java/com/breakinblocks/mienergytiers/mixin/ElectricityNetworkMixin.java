package com.breakinblocks.mienergytiers.mixin;

import aztech.modern_industrialization.api.energy.CableTier;
import aztech.modern_industrialization.api.energy.MIEnergyStorage;
import aztech.modern_industrialization.pipes.electricity.ElectricityNetwork;
import com.breakinblocks.mienergytiers.energy.EnergyTransferContext;
import com.breakinblocks.mienergytiers.energy.TransferEndpoint;
import com.breakinblocks.mienergytiers.overload.OverloadManager;
import com.breakinblocks.mienergytiers.power.HardPowerError;
import com.breakinblocks.mienergytiers.power.HardPowerStateHolder;
import com.breakinblocks.mienergytiers.power.NetworkPowerPolicy;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ElectricityNetwork.class)
abstract class ElectricityNetworkMixin {
    @Shadow
    @Final
    private static List<MIEnergyStorage> STORAGES_CACHE;

    @Shadow
    @Final
    private CableTier tier;

    @ModifyArg(
            method = "tick",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Laztech/modern_industrialization/pipes/electricity/ElectricityNetwork;transferForTargets(Laztech/modern_industrialization/pipes/electricity/ElectricityNetwork$TransferOperation;Ljava/util/List;J)J",
                            ordinal = 0),
            index = 2)
    private long miEnergyTiers$captureNominalSourceThroughput(long maximum, @Local(ordinal = 0) long networkAmount) {
        EnergyTransferContext context = EnergyTransferContext.current();
        if (context == null) return maximum;
        // Probe before MI drains source buffers. Each source may contribute at most one
        // nominal tier packet per tick; cable packet capacity must not turn stored generator
        // EU into fresh throughput. Multiple real sources may still aggregate normally.
        long sourcePower = NetworkPowerPolicy.nominalSourceThroughput(STORAGES_CACHE, tier);
        context.setFreshAllowance(sourcePower);
        context.setSourcePower(sourcePower);
        long demand = NetworkPowerPolicy.demand(STORAGES_CACHE, tier);
        return Math.min(maximum, Math.max(0, demand - networkAmount));
    }

    @ModifyArg(
            method = "tick",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Laztech/modern_industrialization/pipes/electricity/ElectricityNetwork;transferForTargets(Laztech/modern_industrialization/pipes/electricity/ElectricityNetwork$TransferOperation;Ljava/util/List;J)J",
                            ordinal = 1),
            index = 2)
    private long miEnergyTiers$captureOfferedNetworkPower(long maximum) {
        EnergyTransferContext context = EnergyTransferContext.current();
        if (context != null) context.setNetworkPowerOffered(maximum);
        return maximum;
    }

    @WrapMethod(method = "tick")
    private void miEnergyTiers$carryNetworkTier(ServerLevel world, Operation<Void> original) {
        var context = new EnergyTransferContext(
                tier,
                TransferEndpoint.unknown("MI electricity network"),
                TransferEndpoint.unknown("MI electricity endpoint"),
                world.getGameTime());
        context.setFreshAllowance(0);
        try (var ignored = EnergyTransferContext.push(context)) {
            original.call(world);
            if (context.networkPowerOffered() > 0 || context.sourcePower() > 0) {
                for (EnergyTransferContext.OverloadCandidate candidate : context.overloadCandidates()) {
                    var endpoint = world.getBlockEntity(candidate.endpointPosition());
                    if (endpoint instanceof HardPowerStateHolder stateHolder) {
                        stateHolder
                                .miEnergyTiers$getHardPowerState()
                                .update(0, 0, null, candidate.acceptedTier(), HardPowerError.OVERVOLTAGE_REJECTED);
                    }
                    // ElectricityNetwork.tick has returned from node iteration; actual block damage
                    // remains queued until the server tick post event.
                    OverloadManager.reject(
                            world,
                            candidate.cablePosition(),
                            candidate.endpointPosition(),
                            tier,
                            candidate.acceptedTier());
                }
            }
        }
    }
}
