package com.cem.create_circuit.world;

import java.util.List;

/** A block with one value that is set on a slider, see {@code DialScreen}. */
public interface Dial {

    int dial();

    /** How many positions the slider has. */
    int dials();

    /** The value at a position, with its unit. */
    String dialText(int position);

    /** Out of range is fine; the closest one counts. */
    void setDial(int position, int range);

    default int range() {
        return 0;
    }

    /** Names of the ranges, or nothing if there is only one. */
    default List<String> ranges() {
        return List.of();
    }
}
