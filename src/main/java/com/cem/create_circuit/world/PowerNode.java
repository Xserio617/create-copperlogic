package com.cem.create_circuit.world;

/**
 * What sensors and processors can read from an electric block, and the switch they can work. See
 * {@link Electric} for the wires.
 */
public interface PowerNode {

    /** Present bus voltage in Volts (0..255). */
    int voltage();

    /** Present power generated or drawn in FE/t (watts equivalent). */
    int powerWatts();

    /** Battery fill percentage (0..100), or -1 if this node is not a battery. */
    default int batteryPercent() {
        return -1;
    }

    /** True if the node is tripped by overheating or overload. */
    default boolean overloaded() {
        return false;
    }

    /** Remote switch hook used by MCU PACT instructions (Phase 2). */
    default void setRemoteControl(boolean on) {
    }

    /** The whole number of a {@code PACT}, 0..255. Most blocks only care whether it is odd: that is on. */
    default void setRemoteLevel(int level) {
        setRemoteControl((level & 1) != 0);
    }
}
