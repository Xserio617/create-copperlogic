package com.cem.create_circuit.logic;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.BitSet;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** The rectangles a screen draws show exactly the picture. */
class ScreenPictureTest {

    private static final int N = Sim.PIXELS;

    @Test
    void rectanglesCoverThePicture() {
        Random random = new Random(7);
        for (int run = 0; run < 50; run++) {
            byte[] picture = new byte[N * N / 8];
            for (int i = 0; i < picture.length; i++) {
                picture[i] = (byte) (run % 2 == 0 ? random.nextInt() : random.nextInt() & random.nextInt() & random.nextInt());
            }
            BitSet drawn = new BitSet();
            for (int r : Sim.rectangles(picture)) {
                int x = r & 255, y = r >> 8 & 255, w = r >> 16 & 255, h = r >>> 24;
                for (int i = 0; i < w * h; i++) {
                    int at = (y + i / w) * N + x + i % w;
                    assertFalse(drawn.get(at), "drawn twice");
                    drawn.set(at);
                }
            }
            assertArrayEquals(picture, Arrays.copyOf(drawn.toByteArray(), picture.length));
        }
    }

    @Test
    void aFullPictureIsOneRectangle() {
        byte[] full = new byte[N * N / 8];
        Arrays.fill(full, (byte) -1);
        assertEquals(1, Sim.rectangles(full).length);
        assertEquals(0, Sim.rectangles(new byte[N * N / 8]).length);
    }
}
