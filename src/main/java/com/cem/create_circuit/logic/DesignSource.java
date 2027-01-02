package com.cem.create_circuit.logic;

@FunctionalInterface
public interface DesignSource {

    DesignSource NONE = ref -> null;

    Design design(String ref);
}
