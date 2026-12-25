package com.cem.create_circuit.logic;

import java.util.Locale;

/**
 * The rings of a resistor: two digits, how many zeros follow, and the tolerance, which is always gold here.
 *
 * @param tens  1 to 9
 * @param ones  0 to 9
 * @param zeros 0 to 5, or -1 for a tenth, which is a gold ring
 */
public record ColorCode(int tens, int ones, int zeros) {

    public static final int GOLD = 10;
    /** Black, brown, red, orange, yellow, green, blue, violet, grey, white, gold. */
    public static final int[] COLORS = {0x1E1E20, 0x7A4A28, 0xC8332B, 0xE8802A, 0xF0CC36, 0x3C9A48, 0x3A62C0, 0x8A4CB0, 0x8C9094, 0xF0F0EC, 0xD4A440};
    public static final String[] NAMES = {"black", "brown", "red", "orange", "yellow", "green", "blue", "violet", "grey", "white", "gold"};
    public static final ColorCode DEFAULT = new ColorCode(4, 7, 1);

    public ColorCode {
        tens = Math.clamp(tens, 1, 9);
        ones = Math.clamp(ones, 0, 9);
        zeros = Math.clamp(zeros, -1, 5);
    }

    public double ohms() {
        return (tens * 10 + ones) * Math.pow(10, zeros);
    }

    /** Number of the color of a ring, 0 to 3 from the left. */
    public int ring(int index) {
        return switch (index) {
            case 0 -> tens;
            case 1 -> ones;
            case 2 -> zeros < 0 ? GOLD : zeros;
            default -> GOLD;
        };
    }

    /** The code whose value is nearest. */
    public static ColorCode of(int ohms) {
        int zeros = 0;
        double digits = Math.max(1, ohms);
        while (digits >= 99.5) {
            digits /= 10;
            zeros++;
        }
        if (digits < 10) {
            digits *= 10;
            zeros--;
        }
        int two = (int) Math.round(digits);
        if (two == 100) {
            two = 10;
            zeros++;
        }
        return new ColorCode(two / 10, two % 10, zeros);
    }

    public int pack() {
        return tens * 100 + ones * 10 + zeros + 1;
    }

    public static ColorCode unpack(int packed) {
        return packed < 100 ? DEFAULT : new ColorCode(packed / 100, packed / 10 % 10, packed % 10 - 1);
    }

    @Override
    public String toString() {
        return text(ohms());
    }

    /** "470 Ω", "4.7 kΩ", "1 MΩ" */
    public static String text(double ohms) {
        String unit = ohms >= 999_500 ? " MΩ" : ohms >= 999.5 ? " kΩ" : " Ω";
        double value = ohms >= 999_500 ? ohms / 1e6 : ohms >= 999.5 ? ohms / 1e3 : ohms;
        String number = String.format(Locale.ROOT, value >= 100 ? "%.0f" : value >= 10 ? "%.1f" : "%.2f", value);
        return (number.contains(".") ? number.replaceAll("\\.?0+$", "") : number) + unit;
    }
}
