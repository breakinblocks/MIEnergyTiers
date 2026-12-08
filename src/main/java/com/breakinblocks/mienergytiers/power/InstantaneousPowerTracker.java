package com.breakinblocks.mienergytiers.power;

import aztech.modern_industrialization.api.energy.CableTier;
import aztech.modern_industrialization.machines.components.EnergyComponent;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import org.jspecify.annotations.Nullable;

public final class InstantaneousPowerTracker {
    private static final Map<EnergyComponent, InstantaneousPowerBudget> BUDGETS = new WeakHashMap<>();

    public static synchronized void receive(
            EnergyComponent component, long tick, long amount, @Nullable CableTier tier) {
        budget(component).receive(tick, amount, tier);
    }

    public static synchronized void attach(EnergyComponent component, InstantaneousPowerBudget budget) {
        BUDGETS.put(component, budget);
    }

    public static synchronized long available(EnergyComponent component, long tick) {
        return budget(component).available(tick);
    }

    public static synchronized long received(EnergyComponent component, long tick) {
        return budget(component).received(tick);
    }

    public static synchronized long received(Iterable<EnergyComponent> components, long tick) {
        long total = 0;
        Set<InstantaneousPowerBudget> counted = Collections.newSetFromMap(new IdentityHashMap<>());
        for (EnergyComponent component : components) {
            InstantaneousPowerBudget budget = budget(component);
            if (!counted.add(budget)) continue;
            long received = budget.received(tick);
            total = received > Long.MAX_VALUE - total ? Long.MAX_VALUE : total + received;
        }
        return total;
    }

    public static synchronized @Nullable CableTier inputTier(EnergyComponent component, long tick) {
        return budget(component).inputTier(tick);
    }

    public static synchronized @Nullable CableTier inputTier(Iterable<EnergyComponent> components, long tick) {
        CableTier highest = null;
        for (EnergyComponent component : components) {
            CableTier tier = budget(component).inputTier(tick);
            if (tier != null && (highest == null || tier.compareTo(highest) > 0)) highest = tier;
        }
        return highest;
    }

    public static synchronized boolean spend(EnergyComponent component, long tick, long amount) {
        return budget(component).spend(tick, amount);
    }

    static synchronized InstantaneousPowerBudget budget(EnergyComponent component) {
        return BUDGETS.computeIfAbsent(component, ignored -> new InstantaneousPowerBudget());
    }

    private InstantaneousPowerTracker() {}
}
