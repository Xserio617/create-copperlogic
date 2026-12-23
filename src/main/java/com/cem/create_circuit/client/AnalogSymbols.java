package com.cem.create_circuit.client;

import com.cem.create_circuit.client.editor.UiTheme;
import com.cem.create_circuit.logic.Analog;
import com.cem.create_circuit.logic.ColorCode;
import com.cem.create_circuit.logic.Part;
import com.cem.create_circuit.logic.PartSpec;
import com.cem.create_circuit.logic.Port;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.FastColor;

import java.util.Locale;

/** Circuit symbols of the analog parts, for the editor and the handbook. */
public final class AnalogSymbols {

    private static final int LINE = 0xFFE4DFD0, CASE = 0xFFD9C79A, ACCENT = 0xFFE3BC6B, BURNT = 0xFF241C1A;

    private AnalogSymbols() {
    }

    public static boolean draws(String type) {
        return switch (type) {
            case "battery", "ground", "resistor", "pot", "capacitor", "diode", "diode_led", "npn", "pnp" -> true;
            default -> false;
        };
    }

    /**
     * @param cell size of a board cell in pixels
     * @param look brightness of an LED or position of a slider, 0 to 255
     */
    public static void draw(GuiGraphics g, Font font, Part part, PartSpec spec, float cx, float cy, int cell, int look, boolean burnt) {
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.pose().pushPose();
        g.pose().mulPose(Axis.ZP.rotationDegrees(90 * (part.rot & 3)));
        int u = Math.max(2, cell), t = Math.max(1, cell / 8);
        int left = -spec.w() * cell / 2 + cell / 2, right = -left;
        switch (part.type) {
            case "resistor" -> {
                bar(g, left, right, t);
                body(g, -u * 5 / 4, -u / 2, u * 5 / 2, u, CASE);
                rings(g, part.param, u);
            }
            case "pot" -> {
                bar(g, left, right, t);
                body(g, -u * 5 / 4, -u / 2, u * 5 / 2, u, 0xFF5C6660);
                // the slider touches the track where it stands
                int x = u - look * 2 * u / 255;
                g.fill(x - t, -u / 2, x + t, u / 2, ACCENT);
                UiTheme.drawLine(g, 0, u, x, u / 2, ACCENT);
            }
            case "capacitor" -> {
                int gap = Math.max(1, u / 4);
                bar(g, left, -gap, t);
                bar(g, gap, right, t);
                g.fill(-gap - t, -u * 3 / 4, -gap + t, u * 3 / 4, LINE);
                g.fill(gap - t, -u * 3 / 4, gap + t, u * 3 / 4, LINE);
            }
            case "battery" -> {
                bar(g, left, -u * 3 / 4, t);
                bar(g, u * 3 / 4, right, t);
                for (int i = 0; i < 4; i++) {
                    int x = -u * 3 / 4 + i * u / 2, half = i % 2 == 0 ? u : u / 2;
                    g.fill(x - (i % 2 == 0 ? 0 : t), -half, x + t, half, i % 2 == 0 ? 0xFFD9483B : LINE);
                }
                int px = -u * 3 / 2;
                g.fill(px - u / 4, -u * 3 / 4, px + u / 4 + 1, -u * 3 / 4 + 1, 0xFFD9483B);
                g.fill(px, -u, px + 1, -u / 2 + 1, 0xFFD9483B);
            }
            case "ground" -> {
                g.fill(-t / 2, -cell / 2, t - t / 2, 0, LINE);
                for (int i = 0; i < 3; i++) {
                    int half = u * (3 - i) / 3, y = i * Math.max(2, u / 4);
                    g.fill(-half, y, half, y + Math.max(1, t), LINE);
                }
            }
            case "diode", "diode_led" -> {
                boolean lamp = part.type.equals("diode_led");
                bar(g, left, right, t);
                int dark = LedColors.of(part.param, false), lit = LedColors.of(part.param, true);
                int color = !lamp ? LINE : burnt ? BURNT : look == 0 ? dark : FastColor.ARGB32.lerp(0.35f + 0.65f * look / 255, dark, lit);
                if (lamp && look > 0) {
                    int r = u + u / 3;
                    g.fill(-r, -r, r, r, lit & 0xFFFFFF | look / 4 << 24);
                }
                int s = u * 3 / 4;
                for (int x = -s; x <= s; x++) {
                    int half = (s - x) / 2 + 1;
                    g.fill(x, -half, x + 1, half, color);
                }
                g.fill(s, -s, s + Math.max(1, t), s, LINE);
                if (lamp) {
                    arrow(g, 0, -s, u / 2);
                    arrow(g, u / 2, -s, u / 2);
                }
                if (burnt) {
                    UiTheme.drawLine(g, -s, -s, s, s, UiTheme.ERROR);
                    UiTheme.drawLine(g, -s, s, s, -s, UiTheme.ERROR);
                }
            }
            case "npn", "pnp" -> transistor(g, spec, cell, t, part.type.equals("npn"));
            default -> {
            }
        }
        g.pose().popPose();
        String value = value(part);
        if (!value.isEmpty() && cell >= 7) {
            // upright parts have their number on the side, turned like the part
            g.pose().mulPose(Axis.ZP.rotationDegrees(90 * (part.rot & 1)));
            float scale = Math.min(cell / 14f, (spec.w() - 0.5f) * cell / font.width(value));
            boolean slider = part.type.equals("pot"); // its lower edge has the third pin
            g.pose().translate(0, slider ? -spec.h() * cell / 2f + 2 : spec.h() * cell / 2f - 8 * scale - 1, 0);
            g.pose().scale(scale, scale, 1);
            g.drawString(font, value, -font.width(value) / 2, 0, ACCENT, false);
        }
        g.pose().popPose();
    }

    private static void transistor(GuiGraphics g, PartSpec spec, int cell, int t, boolean npn) {
        int base = -cell / 4, top = -cell * 3 / 4;
        g.fill(-spec.w() * cell / 2 + cell / 2, -t / 2, base, t - t / 2, LINE);
        g.fill(base, top, base + t + 1, -top, LINE);
        for (int side = -1; side <= 1; side += 2) {
            Port end = spec.ports().get(npn == side < 0 ? 1 : 2);
            int x = end.x() * cell + cell / 2 - spec.w() * cell / 2, y = end.y() * cell + cell / 2 - spec.h() * cell / 2;
            int bend = side * cell * 5 / 4;
            UiTheme.drawLine(g, base, side * cell / 3, x, bend, LINE);
            g.fill(x, Math.min(y, bend), x + Math.max(1, t), Math.max(y, bend), LINE);
            if (end.name().equals("E")) {
                // the arrow shows the way of the current: out of an NPN, into a PNP
                double way = Math.atan2(bend - side * cell / 3.0, x - base) + (npn ? 0 : Math.PI);
                int ax = (base + x) / 2, ay = (side * cell / 3 + bend) / 2;
                for (int i = -1; i <= 1; i += 2) {
                    UiTheme.drawLine(g, ax, ay, ax - (int) Math.round(Math.cos(way + i * 0.6) * cell / 2),
                            ay - (int) Math.round(Math.sin(way + i * 0.6) * cell / 2), ACCENT);
                }
            }
        }
    }

    private static void bar(GuiGraphics g, int from, int to, int thick) {
        g.fill(from, -thick / 2, to, thick - thick / 2, LINE);
    }

    private static void body(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + h, color);
        UiTheme.drawOutline(g, x, y, w, h, 0xFF6B5D3E);
    }

    private static void arrow(GuiGraphics g, int x, int y, int size) {
        UiTheme.drawLine(g, x, y, x + size, y - size, ACCENT);
        g.fill(x + size - 1, y - size, x + size + 1, y - size + 1, ACCENT);
        g.fill(x + size, y - size, x + size + 1, y - size + 2, ACCENT);
    }

    private static void rings(GuiGraphics g, int ohms, int u) {
        ColorCode code = ColorCode.of(ohms);
        int w = Math.max(1, u / 4);
        for (int i = 0; i < 4; i++) {
            int x = -u + i * u / 2 + (i == 3 ? u / 8 : 0);
            g.fill(x, -u / 2 + 1, x + w, u / 2 - 1, 0xFF000000 | ColorCode.COLORS[code.ring(i)]);
        }
    }

    /** What is printed on the part. */
    public static String value(Part part) {
        return switch (part.type) {
            case "battery" -> Math.clamp(part.param, 1, Analog.MAX_BATTERY) + " V";
            case "resistor", "pot" -> ColorCode.text(Math.clamp(part.param, 1, 1_000_000));
            case "capacitor" -> Math.clamp(part.param, 1, 10_000) + " µF";
            default -> "";
        };
    }

    /** Colour of a trace: copper at 0 V, brighter up to 5 V, blue below zero. */
    public static int trace(double volts, int copper) {
        return FastColor.ARGB32.lerp((float) Math.clamp(Math.abs(volts) / 5, 0, 1), copper, volts < 0 ? 0xFF7FB4FF : 0xFFFFE05A);
    }

    public static String volts(double v) {
        return String.format(Locale.ROOT, Math.abs(v) < 0.005 ? "0 V" : "%.2f V", v);
    }

    public static String amps(double a) {
        double size = Math.abs(a);
        return size < 5e-7 ? "0 mA" : size < 1e-3 ? String.format(Locale.ROOT, "%.0f µA", a * 1e6)
                : size < 1 ? String.format(Locale.ROOT, "%.1f mA", a * 1e3) : String.format(Locale.ROOT, "%.2f A", a);
    }
}
