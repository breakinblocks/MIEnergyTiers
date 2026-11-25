package com.breakinblocks.mienergytiers.power;

import aztech.modern_industrialization.api.energy.CableTier;
import aztech.modern_industrialization.api.energy.MIEnergyStorage;
import com.breakinblocks.mienergytiers.energy.AmperagePolicy;
import java.util.Map;
import java.util.WeakHashMap;

public final class GeneratorHatchAmperage {
    private static final Map<MIEnergyStorage, Long> AMPS = new WeakHashMap<>();

    public static long amps(CableTier tier, long maxEuProduction) {
        long eu = tier.getEu();
        if (eu <= 0 || maxEuProduction <= 0) return 1;
        long needed = maxEuProduction / eu + (maxEuProduction % eu == 0 ? 0 : 1);
        return Math.max(1, Math.min(AmperagePolicy.maxAmps(tier), needed));
    }

    public static synchronized void set(MIEnergyStorage storage, long amps) {
        if (amps <= 1) AMPS.remove(storage);
        else AMPS.put(storage, amps);
    }

    public static synchronized void clear(MIEnergyStorage storage) {
        AMPS.remove(storage);
    }

    public static synchronized long of(MIEnergyStorage storage) {
        Long amps = AMPS.get(storage);
        return amps == null ? 1 : amps;
    }

    private GeneratorHatchAmperage() {}
}
