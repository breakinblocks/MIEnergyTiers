package com.breakinblocks.mienergytiers.power;

import java.util.function.IntToLongFunction;

public final class BatchPolicy {
    private BatchPolicy() {}

    public static int fitMultiplier(int multiplier, long cap, IntToLongFunction batchEu) {
        if (multiplier <= 1) return multiplier;
        if (batchEu.applyAsLong(multiplier) <= cap) return multiplier;
        int low = 1;
        int high = multiplier - 1;
        while (low < high) {
            int mid = (low + high + 1) >>> 1;
            if (batchEu.applyAsLong(mid) <= cap) {
                low = mid;
            } else {
                high = mid - 1;
            }
        }
        return low;
    }
}
