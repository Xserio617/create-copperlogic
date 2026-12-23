package com.cem.create_circuit.client;

/** The one lamp palette, by {@code Part.param}: 0 red, 1 amber, 2 green, 3 blue, 4 white, 5 violet (ARGB). */
public final class LedColors {

    private static final int[] LIT = {0xFFE5483B, 0xFFFFC24A, 0xFF4ADE80, 0xFF4CA6FF, 0xFFF5F2E8, 0xFFB975FF};
    private static final int[] DARK = {0xFF4A1B18, 0xFF4E3A14, 0xFF163824, 0xFF172E47, 0xFF4A4842, 0xFF38224A};
    public static final int COUNT = LIT.length;

    private LedColors() {
    }

    public static int index(int param) {
        return Math.floorMod(param, COUNT);
    }

    public static int of(int param, boolean lit) {
        return (lit ? LIT : DARK)[index(param)];
    }
}
