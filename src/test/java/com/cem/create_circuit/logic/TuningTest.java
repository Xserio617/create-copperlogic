package com.cem.create_circuit.logic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TuningTest {

    private static Design board() {
        Design d = new Design(0);
        d.parts.add(new Part("link_in", 1, 1));
        d.parts.add(new Part("resistor", 10, 1).param(100));
        d.parts.add(new Part("mcu", 20, 1).param(50));
        d.rules = new byte[]{1};
        return d;
    }

    @Test
    void onlySettingsChange() {
        Design d = board(), w = board();
        w.parts.get(0).text = "a:b|";
        w.parts.get(1).param = 5000;
        w.parts.get(2).data = new byte[]{1, 2};
        w.parts.get(2).label = "x";
        Design out = Tuning.apply(d, w);
        assertEquals("a:b|", out.parts.get(0).text);
        assertEquals(100, out.parts.get(1).param, "a resistor is a real part");
        assertArrayEquals(new byte[]{1, 2}, out.parts.get(2).data);
        assertEquals("", out.parts.get(2).label);
        assertEquals(0, out.rules.length);
        assertEquals("", d.parts.get(0).text, "the old board stays");
    }

    @Test
    void nothingChangedIsTheSameDesign() {
        assertEquals(board().hash(), Tuning.apply(board(), board()).hash());
    }

    @Test
    void anotherBoardIsRefused() {
        Design moved = board(), other = board(), fewer = board();
        moved.parts.get(0).x = 2;
        other.parts.set(0, new Part("link_out", 1, 1));
        fewer.parts.removeLast();
        assertNull(Tuning.apply(board(), moved));
        assertNull(Tuning.apply(board(), other));
        assertNull(Tuning.apply(board(), fewer));
    }

    @Test
    void theProcessorOfTheScreenIsFound() {
        Design d = Examples.get("pong");
        Netlist n = Compiler.compile(d, Examples.SOURCE);
        int screen = -1;
        for (int i = 0; i < d.parts.size(); i++) {
            String t = d.parts.get(i).type;
            screen = t.equals("pixels") || t.equals("terminal") ? i : screen;
        }
        assertTrue(screen >= 0);
        assertEquals("mcu", d.parts.get(Tuning.program(d, n, screen)).type);
        assertEquals(-1, Tuning.program(new Design(0), null, -1));
    }
}
