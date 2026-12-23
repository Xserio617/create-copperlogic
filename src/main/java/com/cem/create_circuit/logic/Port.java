package com.cem.create_circuit.logic;

/** One connection point of a part. {@code x}/{@code y} are cells relative to the unrotated part. */
public record Port(String name, int width, boolean output, int x, int y) {
}
