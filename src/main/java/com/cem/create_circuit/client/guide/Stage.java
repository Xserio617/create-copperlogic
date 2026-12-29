package com.cem.create_circuit.client.guide;

import com.cem.create_circuit.client.editor.UiTheme;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

/** The little stage of 152 x 84 on which a {@link Scene} plays. Positions are the middle of a thing. */
final class Stage {

    static final int W = 152, H = 84;

    static final int COPPER = 0xFFC9743A, RED = 0xFFD9483B, BLUE = 0xFF4C86A8, LIVE = 0xFFFFC24A, GREEN = 0xFF59B86B,
            DIM = 0xFF5B6E66, TEXT = 0xFFEAE6DC, MUTED = 0xFF9DB0A6;

    private static final Map<String, int[]> SIZES = new HashMap<>();

    static {
        String all = "dot 7 7 dot_blue 7 7 hand 14 16 lamp 28 28 lamp_on 28 28 switch 26 18 switch_on 26 18 gear_0 32 32 gear_1 32 32 gear_2 32 32 gear_3 32 32 gear_4 32 32 gear_5 32 32 shaft 16 6 "
                + "belt 16 8 drop 7 10 spark 15 15 smoke 15 15 cross 14 14 check 16 14 board 44 30 chip 34 26 screen 52 38 keyboard 44 18 "
                + "key 12 12 battery 24 34 tank 30 40 eye 22 16 arrow 20 13 fire 16 18 wave_1 14 21 wave_2 14 21 wave_3 14 21 magnet 14 24 "
                + "sheet 26 32 dial_face 16 16";
        String[] words = all.split(" ");
        for (int i = 0; i < words.length; i += 3) {
            SIZES.put(words[i], new int[]{Integer.parseInt(words[i + 1]), Integer.parseInt(words[i + 2])});
        }
    }

    final GuiGraphics g;
    final Font font;
    /** Seconds since the step began. */
    final double t;
    /** Pixels of the screen in one unit of the stage. */
    private final int px;

    Stage(GuiGraphics g, Font font, double t, int px) {
        this.g = g;
        this.font = font;
        this.t = t;
        this.px = px;
    }

    /** From 0 to 1, starting at {@code from} seconds, soft at both ends. */
    double go(double from, double seconds) {
        double v = Math.clamp((t - from) / seconds, 0.0, 1.0);
        return v * v * (3 - 2 * v);
    }

    /** The time inside a loop of so many seconds. */
    double loop(double seconds) {
        return t % seconds;
    }

    Stage at(double time) {
        return new Stage(g, font, time, px);
    }

    static double mix(double a, double b, double v) {
        return a + (b - a) * v;
    }

    /** The nearest place that lies on a whole pixel of the screen. */
    private float snap(double at) {
        return Math.round(at * px) / (float) px;
    }

    /** The nearest size at which every pixel of a picture becomes equally many pixels of the screen. */
    private float even(double size) {
        return Math.max(1, Math.round(size * px)) / (float) px;
    }

    /** As {@link #even}, but letters never grow, and stay as they are where they would become much smaller. */
    private float evenText(double size) {
        float even = (float) Math.floor(size * px + 0.3) / px;
        return even < size * 0.7 ? (float) size : even;
    }

    void pic(String name, double x, double y) {
        pic(name, x, y, 1, 0);
    }

    void pic(String name, double x, double y, double size, double degrees) {
        if (name.equals("gear")) { // six drawn pictures from one tooth to the next, so its pixels stay straight
            pic("gear_" + (int) (((degrees % 45) + 45) % 45 / 7.5) % 6, x, y, size, 0);
            return;
        }
        if (name.equals("dial")) { // only the needle turns
            pic("dial_face", x, y, size, 0);
            needle(x, y, size, degrees);
            return;
        }
        int[] s = SIZES.getOrDefault(name, new int[]{16, 16}); // the pictures of the parts are 16 x 16
        if (size <= 0.02) {
            return;
        }
        if (name.equals("board") && size > 1 && degrees == 0) { // grows without growing its border
            int w = (int) Math.round(s[0] * size), h = (int) Math.round(s[1] * size);
            g.pose().pushPose();
            g.pose().translate(snap(x - w / 2.0), snap(y - h / 2.0), 0);
            UiTheme.sprite(g, "scene/board", 0, 0, w, h);
            g.pose().popPose();
            raise(0.5f);
            return;
        }
        float even = even(size);
        boolean lies = Math.abs(Math.round(degrees / 90)) % 2 == 1;
        double w = (lies ? s[1] : s[0]) * even / 2, h = (lies ? s[0] : s[1]) * even / 2;
        g.pose().pushPose();
        g.pose().translate(snap(x - w) + w, snap(y - h) + h, 0);
        if (degrees != 0) {
            g.pose().mulPose(Axis.ZP.rotationDegrees((float) degrees));
        }
        g.pose().scale(even, even, 1);
        g.pose().translate(-s[0] / 2f, -s[1] / 2f, 0);
        UiTheme.sprite(g, SIZES.containsKey(name) ? "scene/" + name : "part/" + name, 0, 0, s[0], s[1]);
        g.pose().popPose();
        raise(0.5f);
    }

    /** The needle of the dial, drawn in the pixels of the dial; 0 degrees is up. */
    private void needle(double x, double y, double size, double degrees) {
        float even = even(size), left = snap(x - 8 * even), top = snap(y - 8 * even);
        double a = Math.toRadians(degrees);
        for (int i = 0; i < 5; i++) {
            long dx = Math.round(7.5 + Math.sin(a) * i - 0.5), dy = Math.round(8.5 - Math.cos(a) * i - 0.5);
            box(left + dx * even, top + dy * even, even, even, LIVE);
        }
    }

    /** The hex display with a digit from 0 to 9; the picture has all seven bars lit. */
    void digit(double x, double y, double size, int value) {
        pic("hex", x, y, size, 0);
        float even = even(size), left = snap(x - 8 * even), top = snap(y - 8 * even);
        int[][] bars = {{5, 3, 4, 1}, {9, 4, 1, 3}, {9, 8, 1, 4}, {5, 12, 4, 1}, {4, 8, 1, 4}, {4, 4, 1, 3}, {5, 7, 4, 1}};
        int lit = new int[]{0x3F, 0x06, 0x5B, 0x4F, 0x66, 0x6D, 0x7D, 0x07, 0x7F, 0x6F}[value % 10];
        for (int i = 0; i < 7; i++) {
            int[] b = bars[i];
            box(left + b[0] * even, top + b[1] * even, b[2] * even, b[3] * even, (lit >> i & 1) == 1 ? 0xFFD9483B : 0xFF3C423E);
        }
    }

    /** Falls into its place, a moment after {@code from}. */
    void drop(String name, double x, double y, double from) {
        if (t >= from) {
            pic(name, x, y - 26 * (1 - go(from, 0.35)));
        }
    }

    void item(ItemStack stack, double x, double y, double size) {
        if (size <= 0.5) {
            return;
        }
        boolean flat = !Minecraft.getInstance().getItemRenderer().getModel(stack, null, null, 0).isGui3d();
        float s = flat ? even(size / 16) : (float) size / 16, deep = 16 * s;
        raise(deep);
        g.pose().pushPose();
        g.pose().translate(flat ? snap(x - 8 * s) + 8 * s : x, flat ? snap(y - 8 * s) + 8 * s : y, -150 * s);
        g.pose().scale(s, s, s);
        g.renderItem(stack, -8, -8);
        g.pose().popPose();
        raise(deep);
    }

    /** Items are solid: what is drawn later has to stand in front of them. */
    private void raise(float z) {
        g.pose().translate(0, 0, z);
    }

    void box(double x, double y, double w, double h, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale((float) w, (float) h, 1);
        g.fill(0, 0, 1, 1, color);
        g.pose().popPose();
        raise(0.1f);
    }

    /** A wire through corners x, y, x, y, … that lie straight above or beside each other. */
    void wire(int color, double... at) {
        for (int i = 0; i + 3 < at.length; i += 2) {
            double x0 = Math.min(at[i], at[i + 2]), x1 = Math.max(at[i], at[i + 2]);
            double y0 = Math.min(at[i + 1], at[i + 3]), y1 = Math.max(at[i + 1], at[i + 3]);
            box(x0 - 1, y0 - 1, x1 - x0 + 2, y1 - y0 + 2, color);
        }
    }

    /** Dots that run along a wire, so many units in a second; a negative speed turns them round. */
    void flow(double speed, double... at) {
        dots("dot", t * speed, 13, at);
    }

    void dots(String picture, double moved, double gap, double... at) {
        double length = 0;
        for (int i = 0; i + 3 < at.length; i += 2) {
            length += Math.abs(at[i + 2] - at[i]) + Math.abs(at[i + 3] - at[i + 1]);
        }
        for (double d = ((moved % gap) + gap) % gap; d < length; d += gap) {
            along(picture, d, at);
        }
    }

    private void along(String picture, double d, double... at) {
        for (int i = 0; i + 3 < at.length; i += 2) {
            double part = Math.abs(at[i + 2] - at[i]) + Math.abs(at[i + 3] - at[i + 1]);
            if (d <= part) {
                double v = part == 0 ? 0 : d / part;
                pic(picture, mix(at[i], at[i + 2], v), mix(at[i + 1], at[i + 3], v));
                return;
            }
            d -= part;
        }
    }

    void text(String text, double x, double y, int color) {
        text(text, x, y, color, 1);
    }

    void text(String text, double x, double y, int color, double size) {
        float even = evenText(size);
        g.pose().pushPose();
        g.pose().translate(snap(x - font.width(text) * even / 2), snap(y - 4 * even), 0);
        g.pose().scale(even, even, 1);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
        raise(0.1f);
    }

    /** Text that begins at x. */
    void line(String text, double x, double y, int color, double size) {
        text(text, x + font.width(text) * evenText(size) / 2, y, color, size);
    }

    void bar(double x, double y, double w, double h, double full, int color) {
        box(x - 1, y - 1, w + 2, h + 2, 0xFF121412);
        box(x, y, w, h, 0xFF24322C);
        if (full > 0) {
            box(x, y, w * Math.min(1, full), h, color);
        }
    }

    void column(double x, double y, double w, double h, double full, int color) {
        if (full > 0) {
            box(x, y + h * (1 - Math.min(1, full)), w, h * Math.min(1, full), color);
        }
    }

    /** The hand comes, clicks at {@code when} and stays. */
    void hand(double x, double y, double when) {
        double near = go(when - 0.6, 0.5), press = t > when && t < when + 0.18 ? 2 : 0;
        if (t > when - 0.6) {
            pic("hand", x + 4 + 16 * (1 - near), y + 7 + 14 * (1 - near) - press);
        }
    }

    boolean blink(double seconds) {
        return t % seconds < seconds / 2;
    }
}
