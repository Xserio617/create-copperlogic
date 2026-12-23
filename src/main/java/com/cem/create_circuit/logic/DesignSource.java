package com.cem.create_circuit.logic;

/** Looks up packaged designs by reference. */
@FunctionalInterface
public interface DesignSource {

    DesignSource NONE = ref -> null;

    /** The design behind {@code ref}, or null when it is unknown. Callers must not modify it. */
    Design design(String ref);
}
