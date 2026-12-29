package com.cem.create_circuit.client.guide;

import java.util.function.DoubleUnaryOperator;

/** Pictures the chapters about single parts have in common, so that all of them look alike. */
final class Draw {

    private static final int EDGE = 0xFF121412, FACE = 0xFF3C423E, LIGHT = 0xFF56605A;

    private Draw() {
    }

    /**
     * A part with a wire at every pin, its name beside the pin inside and the value at the outer end. A wire glows if
     * its value is not 0.
     *
     * @param pic    picture in the middle, or null; {@code name} stands below it, or in the middle
     * @param in     names of the pins on the left, separated by spaces, from top to bottom; {@code out} on the right
     * @param values what the pins carry, first the left ones; a missing or negative one is not written
     */
    static void block(Stage s, String name, String pic, double x, double y, double w, double h, String in, String out, int... values) {
        String[] left = in.isEmpty() ? new String[0] : in.split(" "), right = out.isEmpty() ? new String[0] : out.split(" ");
        for (int i = 0; i < left.length + right.length; i++) {
            boolean first = i < left.length;
            int n = first ? left.length : right.length, k = first ? i : i - left.length;
            double py = y - h / 2 + h * (k + 0.5) / n, side = first ? x - w / 2 : x + w / 2, end = first ? side - 14 : side + 14;
            int v = i < values.length ? values[i] : -1;
            s.wire(v > 0 ? Stage.LIVE : Stage.COPPER, side, py, end, py);
            if (v >= 0) {
                String text = Integer.toString(v);
                double size = 0.85, wide = s.font.width(text) * size;
                s.line(text, first ? end - 3 - wide : end + 4, py, v > 0 ? Stage.LIVE : Stage.MUTED, size);
            }
        }
        s.box(x - w / 2, y - h / 2, w, h, EDGE);
        s.box(x - w / 2 + 1, y - h / 2 + 1, w - 2, h - 2, FACE);
        s.box(x - w / 2 + 1, y - h / 2 + 1, w - 2, 1, LIGHT);
        double from = x - w / 2 + 2, to = x + w / 2 - 2; // what the pins beside the name leave free
        for (int i = 0; i < left.length + right.length; i++) {
            boolean first = i < left.length;
            int n = first ? left.length : right.length, k = first ? i : i - left.length;
            double py = y - h / 2 + h * (k + 0.5) / n;
            String pin = first ? left[k] : right[k];
            s.line(pin, first ? x - w / 2 + 3 : x + w / 2 - 3 - s.font.width(pin) * 0.6, py, Stage.MUTED, 0.6);
            if (Math.abs(py - y) < 7 && first) {
                from = Math.max(from, x - w / 2 + 5 + s.font.width(pin) * 0.6);
            } else if (Math.abs(py - y) < 7) {
                to = Math.min(to, x + w / 2 - 5 - s.font.width(pin) * 0.6);
            }
        }
        if (pic != null) {
            s.pic(pic, x, name == null ? y : y - 4);
        }
        if (name != null) {
            double half = s.font.width(name) * 0.75 / 2;
            boolean fits = pic != null || to - from >= 2 * half; // else it goes above the pins
            s.text(name, pic == null && fits ? Math.clamp(x, from + half, to - half) : x, pic != null ? y + 10 : fits ? y : y - h / 2 + 7, Stage.TEXT, 0.7);
        }
    }

    /** Eight lights for the bits of a number, 128 on the left and 1 on the right, with their worth below. */
    static void bits(Stage s, int value, double x, double y) {
        for (int i = 0; i < 8; i++) {
            int bit = 7 - i;
            boolean on = (value >> bit & 1) == 1;
            double left = x - 64 + i * 16;
            s.box(left + 1, y - 7, 14, 13, EDGE);
            s.box(left + 2, y - 6, 12, 11, on ? Stage.LIVE : FACE);
            s.text(on ? "1" : "0", left + 8.5, y, on ? EDGE : Stage.MUTED, 0.8);
            s.text(Integer.toString(1 << bit), left + 8, y + 11, on ? Stage.LIVE : Stage.DIM, 0.6);
        }
    }

    /**
     * One line of a timing diagram that runs to the left; now is at its right end.
     *
     * @param level from 0 to 1 at a time in seconds, which may be negative
     */
    static void wave(Stage s, String name, double y, DoubleUnaryOperator level) {
        double x0 = 34, x1 = 146, h = 12, per = 28; // pixels in a second
        s.line(name, 4, y, Stage.TEXT, 0.7);
        s.box(x0, y + h / 2, x1 - x0, 0.5, Stage.DIM);
        double before = level.applyAsDouble(s.t - (x1 - x0) / per);
        for (double x = x0; x < x1; x++) {
            double now = Math.clamp(level.applyAsDouble(s.t - (x1 - x) / per), 0.0, 1.0);
            double a = y + h / 2 - h * now, b = y + h / 2 - h * before;
            s.box(x, Math.min(a, b), 1.4, Math.abs(a - b) + 1.4, now > 0.5 ? Stage.LIVE : Stage.COPPER);
            before = now;
        }
    }
}
