package com.cem.create_circuit.world;

public interface PowerNode {

    int voltage();

    int powerWatts();

    default int batteryPercent() {
        return -1;
    }

    default boolean overloaded() {
        return false;
    }

    default void setRemoteControl(boolean on) {
    }

    default void setRemoteLevel(int level) {
        setRemoteControl((level & 1) != 0);
    }
}
