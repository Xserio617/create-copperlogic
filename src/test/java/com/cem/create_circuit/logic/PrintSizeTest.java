package com.cem.create_circuit.logic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class PrintSizeTest {

    private static void base(String expected, int w, int h) {
        assertEquals(expected, PrintSize.of(w, h).toString(), w + "x" + h);
    }

    @Test
    void thePictureGetsTheNearestShape() {
        base("1x1", 1920, 1920);
        base("1x1", 1100, 1000);
        base("2x1", 2000, 1000);
        base("1x2", 1000, 2000);
        base("3x2", 1500, 1000);
        base("2x3", 1000, 1500);
        base("3x1", 4000, 1000);
        base("1x1", 1, 1);
        base("3x1", 10000, 1);
    }

    @Test
    void turningThePictureTurnsTheShape() {
        for (int w = 1; w < 60; w++) {
            for (int h = 1; h < 60; h++) {
                PrintSize a = PrintSize.of(w, h), b = PrintSize.of(h, w);
                assertEquals(a.width(), b.height(), w + "x" + h);
                assertEquals(a.height(), b.width(), w + "x" + h);
            }
        }
    }

    @Test
    void everyTimeCostsOneSheet() {
        PrintSize two = PrintSize.of(2000, 1000);
        assertEquals("4x2", two.times(2).toString());
        assertEquals(2, PrintSize.paper(2));
        assertEquals("6x3", two.times(3).toString());
        assertEquals(3, PrintSize.paper(3));
        assertEquals("3x3", PrintSize.of(1920, 1920).times(3).toString());
        assertEquals("9x6", PrintSize.of(1500, 1000).times(3).toString());
    }

    @Test
    void sizesFromOutsideStayInTheLimits() {
        assertEquals("9x6", PrintSize.of(3, 2).times(99).toString());
        assertEquals(1, PrintSize.paper(-5));
        assertThrows(IllegalArgumentException.class, () -> PrintSize.of(0, 5));
        assertTrue(PrintSize.of(Integer.MAX_VALUE, 1).width() == 3);
    }
}
