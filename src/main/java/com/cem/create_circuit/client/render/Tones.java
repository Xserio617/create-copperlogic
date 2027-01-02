package com.cem.create_circuit.client.render;

import com.cem.create_circuit.logic.PictureChip;
import net.minecraft.client.gui.GuiGraphics;

public final class Tones {

    private static final int DARK = 0x120E08, BRIGHT = 0xFFC24A;
    private static final int[] COLOURS = new int[16];

    static {
        for (int t = 0; t < COLOURS.length; t++) {
            int rgb = 0;
            for (int shift = 0; shift <= 16; shift += 8) {
                int from = DARK >> shift & 255, to = BRIGHT >> shift & 255;
                rgb |= from + (to - from) * t / 15 << shift;
            }
            COLOURS[t] = 0xFF000000 | rgb;
        }
    }

    private Tones() {
    }

    public static int colour(int tone) {
        return COLOURS[tone & 15];
    }

    public static void draw(GuiGraphics g, byte[] frame, int x, int y, int w, int h) {
        if (frame.length != PictureChip.FRAME || w <= 0 || h <= 0) {
            return;
        }
        int step = Math.max(1, (w + 47) / 48);
        for (int dy = 0; dy < h; dy += step) {
            for (int dx = 0; dx < w; dx += step) {
                int tone = PictureChip.tone(frame, dx * PictureChip.WIDTH / w, dy * PictureChip.HEIGHT / h);
                g.fill(x + dx, y + dy, Math.min(x + w, x + dx + step), Math.min(y + h, y + dy + step), colour(tone));
            }
        }
    }
}
