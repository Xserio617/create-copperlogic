package com.cem.create_circuit.logic;

import com.cem.create_circuit.logic.wrench.Wrench;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The picture chip on a board: the processor writes a number to OUT0 and the register to OUT2. */
final class PicturePartTest {

    private static final String SET = "define set r, v\n  output 0 = v\n  output 2 = r\nend\n";
    private static final String WHOLE = SET + "set(1, 0)\nset(2, 100)\nset(9, 160)\n";

    private static Sim board(String source) {
        Wrench.Result r = Wrench.compile(source, true);
        assertTrue(r.ok(), () -> r.errorLine() + ": " + r.error());
        Draft d = new Draft("picture", 1, DesignSource.NONE);
        Part mcu = d.add("mcu16", 10, 6).text(Wrench.HEADER + source).data(r.code());
        mcu.param = Sim.MAX_INSTRUCTIONS_16;
        Part chip = d.add("picture16", 34, 6);
        d.wire(mcu, "OUT0", chip, "D").wire(mcu, "OUT2", chip, "REG").wire(mcu, "STB", chip, "WR");
        Netlist n = Compiler.compile(d.design, DesignSource.NONE);
        assertFalse(n.hasErrors(), () -> n.issues.toString());
        return new Sim(n);
    }

    private static byte[] seen(Sim sim) {
        return sim.cells().stream().filter(c -> c.type().equals("picture16")).findFirst().orElseThrow().memory();
    }

    @Test
    void aProgramFillsThePicture() {
        Sim sim = board(WHOLE + "set(8, 9)\nset(15, 3)\nset(15, 4)");
        int before = sim.screenVersion();
        sim.tick();
        sim.tick();
        for (int y = 0; y < PictureChip.HEIGHT; y++) {
            for (int x = 0; x < PictureChip.WIDTH; x++) {
                assertEquals(9, PictureChip.tone(seen(sim), x, y));
            }
        }
        assertTrue(sim.screenVersion() > before);
    }

    /** Whoever shows the screen looks again only when there is another picture. */
    @Test
    void onlyAShownPictureCounts() {
        Sim sim = board(WHOLE + "for i = 1 to 5\n  set(15, 3)\nend\nset(15, 4)");
        int before = sim.screenVersion();
        sim.tick();
        sim.tick();
        sim.tick();
        assertEquals(1, sim.screenVersion() - before);
    }

    @Test
    void muchPaintTakesMoreTicksAndLosesNothing() {
        Sim sim = board(WHOLE + "for i = 1 to 20\n  set(8, 3)\n  set(15, 3)\nend\nset(8, 12)\nset(15, 3)\nset(15, 4)");
        int ticks = 0, all = 0;
        while (PictureChip.tone(seen(sim), 80, 50) != 12) {
            sim.tick();
            assertTrue(sim.painted() <= Sim.PAINT_LIMIT + 16_000, "painted " + sim.painted());
            all += sim.painted();
            assertTrue(++ticks < 20);
        }
        assertEquals(21 * 16_000, all);
        assertTrue(ticks >= 5, "only " + ticks);
    }

    /** One that paints without end leaves the others on the board their turn, whichever was placed first. */
    @Test
    void aPainterDoesNotStopTheOtherProcessors() {
        String painter = WHOLE + "forever\n  set(15, 3)\nend", counter = "n = 0\nforever\n  n = n + 1\n  output 0 = n\nend";
        for (int first = 0; first < 2; first++) {
            Draft d = new Draft("two", 2, DesignSource.NONE);
            Part[] mcu = new Part[2];
            for (int i = 0; i < 2; i++) {
                String source = i == first ? painter : counter;
                Wrench.Result r = Wrench.compile(source, true);
                assertTrue(r.ok(), () -> r.errorLine() + ": " + r.error());
                mcu[i] = d.add("mcu16", 10, 6 + i * 24).text(Wrench.HEADER + source).data(r.code());
                mcu[i].param = Sim.MAX_INSTRUCTIONS_16;
            }
            Part chip = d.add("picture16", 34, 6 + first * 24);
            d.wire(mcu[first], "OUT0", chip, "D").wire(mcu[first], "OUT2", chip, "REG").wire(mcu[first], "STB", chip, "WR");
            Netlist n = Compiler.compile(d.design, DesignSource.NONE);
            assertFalse(n.hasErrors(), () -> n.issues.toString());
            Sim sim = new Sim(n);
            Sim.Cell other = null;
            for (Sim.Cell c : sim.cells()) {
                other = c.part == mcu[1 - first] ? c : other;
            }
            int painted = 0;
            for (int i = 0; i < 10; i++) {
                sim.tick();
                painted += sim.painted();
            }
            assertTrue(other.outVal[0] > 0, "the other never ran, painter at " + first);
            assertTrue(painted > Sim.PAINT_LIMIT, "the painter goes on");
        }
    }

    @Test
    void thePictureSurvivesASave() {
        String source = WHOLE + "set(8, 6)\nset(15, 3)\nset(15, 4)\nset(8, 2)\nset(15, 3)\nwait 10 ticks\nset(15, 4)";
        Sim sim = board(source);
        for (int i = 0; i < 4; i++) {
            sim.tick();
        }
        assertEquals(6, PictureChip.tone(seen(sim), 1, 1));
        Sim other = board(source);
        assertTrue(other.load(sim.save()));
        assertArrayEquals(seen(sim), seen(other));
        for (int i = 0; i < 12; i++) {
            other.tick();
        }
        assertEquals(2, PictureChip.tone(seen(other), 1, 1), "what was behind it came along");
        other.reset();
        assertEquals(0, PictureChip.tone(seen(other), 1, 1));
    }

    @Test
    void itsNameIsTheCartridge() {
        Draft d = new Draft("name", 0, DesignSource.NONE);
        d.add("picture16", 10, 5).label("../x");
        Sim sim = new Sim(Compiler.compile(d.design, DesignSource.NONE));
        sim.tick();
        assertEquals(PictureChip.FRAME, seen(sim).length);
    }

    @Test
    void aBoardHoldsOnlySixteenLargeParts() {
        Draft d = new Draft("many", 2, DesignSource.NONE);
        for (int i = 0; i < 17; i++) {
            d.add("picture16", 2 + i % 6 * 14, 2 + i / 6 * 12);
        }
        assertTrue(Compiler.compile(d.design, DesignSource.NONE).issues.stream().anyMatch(i -> i.key().equals("memory_big")));
    }
}
