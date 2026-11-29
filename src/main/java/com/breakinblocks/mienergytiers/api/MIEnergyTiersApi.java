package com.breakinblocks.mienergytiers.api;

import aztech.modern_industrialization.api.energy.CableTier;
import aztech.modern_industrialization.machines.components.EnergyComponent;
import aztech.modern_industrialization.util.Simulation;
import com.breakinblocks.mienergytiers.power.InstantaneousPowerTracker;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;

public final class MIEnergyTiersApi {
    private static final List<TierOverride> OVERRIDES = new CopyOnWriteArrayList<>();

    private MIEnergyTiersApi() {}

    @FunctionalInterface
    public interface TierOverride {
        @Nullable
        CableTier override(BlockEntity machine, CableTier installed);
    }

    public static void registerTierOverride(TierOverride override) {
        OVERRIDES.add(override);
    }

    public static CableTier effectiveTier(BlockEntity machine, CableTier installed) {
        CableTier best = installed;
        for (TierOverride override : OVERRIDES) {
            CableTier tier = override.override(machine, installed);
            if (tier != null && tier.compareTo(best) > 0) {
                best = tier;
            }
        }
        return best;
    }

    public static long supply(BlockEntity machine, EnergyComponent target, long eu, @Nullable CableTier tier) {
        if (eu <= 0 || machine.getLevel() == null) {
            return 0;
        }
        long inserted = target.insertEu(eu, Simulation.ACT);
        if (inserted > 0) {
            InstantaneousPowerTracker.receive(target, machine.getLevel().getGameTime(), inserted, tier);
            machine.setChanged();
        }
        return inserted;
    }
}
