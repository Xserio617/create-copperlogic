package com.cem.create_circuit.logic;

public record PrintSize(int width, int height) {

    public static final int LARGEST = 3;

    private static final PrintSize[] BASES = {
            new PrintSize(1, 1), new PrintSize(2, 1), new PrintSize(1, 2), new PrintSize(3, 2), new PrintSize(2, 3),
            new PrintSize(3, 1), new PrintSize(1, 3)
    };

    public static PrintSize of(int pixelsWide, int pixelsHigh) {
        if (pixelsWide < 1 || pixelsHigh < 1) {
            throw new IllegalArgumentException(pixelsWide + "x" + pixelsHigh);
        }
        double shape = Math.log((double) pixelsWide / pixelsHigh);
        PrintSize best = BASES[0];
        for (PrintSize b : BASES) {
            if (Math.abs(shape - b.shape()) < Math.abs(shape - best.shape()) - 1e-9) {
                best = b;
            }
        }
        return best;
    }

    private double shape() {
        return Math.log((double) width / height);
    }

    public PrintSize times(int scale) {
        int s = Math.clamp(scale, 1, LARGEST);
        return new PrintSize(width * s, height * s);
    }

    public static int paper(int scale) {
        return Math.clamp(scale, 1, LARGEST);
    }

    @Override
    public String toString() {
        return width + "x" + height;
    }
}
