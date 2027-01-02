package com.cem.create_circuit.world;

import com.cem.create_circuit.logic.Grid;
import com.cem.create_circuit.logic.PowerMath;

public interface ElectricMachine extends Electric {

    ElectricDrive drive();

    boolean busy();

    @Override
    default Ports ports() {
        return drive().ports;
    }

    @Override
    default double maxVolts(int terminal) {
        return PowerMath.LOW_VOLTAGE;
    }

    @Override
    default void stamp(Grid grid, int[] node) {
        drive().stamp(grid, node);
    }

    @Override
    default void solved(Grid grid, int[] node) {
        drive().solved(grid, node, busy());
    }

    @Override
    default int voltage() {
        return Math.round(Math.abs(ports().volts()));
    }

    @Override
    default int powerWatts() {
        return Math.round(ports().watts());
    }

    @Override
    default boolean overloaded() {
        return ports().strain() > 0;
    }

    @Override
    default void setRemoteControl(boolean on) {
        drive().enable(on);
    }
}
