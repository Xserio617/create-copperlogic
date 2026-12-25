package com.cem.create_circuit.world;

/** Values that parts are made with. */
final class Steps {

    private Steps() {
    }

    /** Where the closest value stands in an ascending list. */
    static int nearest(int[] steps, int value) {
        int best = 0;
        for (int i = 1; i < steps.length; i++) {
            if (Math.abs(steps[i] - value) < Math.abs(steps[best] - value)) {
                best = i;
            }
        }
        return best;
    }
}
