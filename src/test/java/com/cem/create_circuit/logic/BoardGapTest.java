package com.cem.create_circuit.logic;

import com.cem.create_circuit.logic.Rules.Condition;
import com.cem.create_circuit.logic.Rules.Result;
import com.cem.create_circuit.logic.Rules.Rule;
import com.cem.create_circuit.logic.Rules.Then;
import com.cem.create_circuit.logic.Rules.When;
import com.cem.create_circuit.logic.wrench.Wrench;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Drawing on the board, rules and Wrench programs: promises that no other test looks at. */
final class BoardGapTest {

    // board

    private static Set<String> copper(Design d) {
        Set<String> all = new HashSet<>();
        for (int layer = 0; layer < 2; layer++) {
            for (int y = 0; y < d.height; y++) {
                for (int x = 0; x < d.width; x++) {
                    if (d.copper[layer][d.index(x, y)] != 0) {
                        all.add(layer + ":" + x + "," + y + "=" + d.copper[layer][d.index(x, y)]);
                    }
                }
            }
        }
        return all;
    }

    @Test
    void wipingAHoleOpensBothLayers() {
        Design d = new Design(0);
        d.addVia(5, 5);
        d.clearCell(Design.TOP, 5, 5);
        assertEquals(Set.of(), copper(d));
    }

    @Test
    void partsStayInsideTheBoard() {
        Design d = new Design(0);
        PartSpec and = Parts.get("and");
        int x = d.width - and.width(0), y = d.height - and.height(0);
        assertTrue(d.fits(new Part("and", x, y), DesignSource.NONE, null));
        assertFalse(d.fits(new Part("and", x + 1, y), DesignSource.NONE, null));
        assertFalse(d.fits(new Part("and", x, y + 1), DesignSource.NONE, null));
        assertFalse(d.fits(new Part("and", -1, y), DesignSource.NONE, null));
    }

    @Test
    void aTakenNameGetsTheNextNumber() {
        assertEquals("Door", Design.freeName("Door", Set.<String>of()::contains));
        assertEquals("Door 2", Design.freeName("Door", Set.of("Door")::contains));
        assertEquals("Door 4", Design.freeName("Door", Set.of("Door", "Door 2", "Door 3")::contains));
    }

    @Test
    void onlyItsOwnDrawingIsReplaced() {
        Set<String> table = Set.of("Design", "Door");
        assertEquals("Design 2", Design.saveName("Design", null, table::contains), "a new drawing");
        assertEquals("Design", Design.saveName("Design", "Design", table::contains), "the opened drawing");
        assertEquals("Door 2", Design.saveName("Door", "Design", table::contains), "renamed to another drawing");
        assertEquals("Gate", Design.saveName("Gate", "Design", table::contains), "renamed to a free name");
    }

    /** The id must not depend on how a computer compresses; this one was worked out from the bare content. */
    @Test
    void theIdComesFromTheContent() throws Exception {
        Design d = new Design(0);
        d.name = "Door";
        d.parts.add(new Part("and", 3, 4));
        byte[] content;
        try (var in = new java.util.zip.InflaterInputStream(new java.io.ByteArrayInputStream(d.toBytes()))) {
            content = in.readAllBytes();
        }
        byte[] digest = java.security.MessageDigest.getInstance("SHA-256").digest(content);
        assertEquals(java.util.HexFormat.of().formatHex(digest, 0, 12), d.hash());
        assertEquals(d.hash(), Design.fromBytes(d.toBytes()).hash());
        var fast = new java.io.ByteArrayOutputStream();
        try (var out = new java.util.zip.DeflaterOutputStream(fast, new java.util.zip.Deflater(java.util.zip.Deflater.NO_COMPRESSION))) {
            out.write(content);
        }
        assertEquals(d.hash(), Design.fromBytes(fast.toByteArray()).hash(), "packed by another computer");
    }

    // rules

    private static Rule lamp(int side, int color) {
        return new Rule(false, List.of(new Condition(When.REDSTONE, side, true, 0, 0, "")), new Result(Then.LAMP, 0, color, ""), 0);
    }

    @Test
    void lampsOfTwoColoursAreTwoLamps() {
        Rules.Plan plan = Rules.plan("lamps", List.of(lamp(1, 0), lamp(2, 3)));
        Sim s = new Sim(Compiler.compile(plan.design(), Examples.SOURCE));
        s.cell(plan.values()[0][0]).drive(0, 1);
        s.tick();
        List<Sim.Cell> lamps = s.cells().stream().filter(c -> c.type().equals("led")).toList();
        assertEquals(2, lamps.size());
        for (Sim.Cell c : lamps) {
            assertEquals(c.part().param == 0 ? 1 : 0, c.in(0), "colour " + c.part().param);
        }
        assertEquals(1, Rules.plan("lamps", List.of(lamp(1, 3), lamp(2, 3))).design().parts.stream().filter(p -> p.type.equals("led")).count());
    }

    /** Light goes from 0 to 15 in the game. */
    @Test
    void lightEndsAtFifteen() {
        assertEquals(15, new Condition(When.LIGHT, 0, true, 99, 0, "").value());
    }

    // Wrench

    private static int[] run(String source, int ticks) {
        Wrench.Result r = Wrench.compile(source);
        assertTrue(r.ok(), () -> r.errorLine() + ": " + r.error());
        Tracer t = new Tracer(r);
        for (int i = 0; i < ticks; i++) {
            t.tick(2000);
        }
        return new int[]{t.output(0), t.output(1)};
    }

    @Test
    void randomGivesManyNumbers() {
        // each place of the list notes whether its number came
        int[] out = run("list seen 6\nrepeat 200 times\nseen[random mod 6] = 1\nend\nfor i = 0 to 5\nn = n + seen[i]\nend\noutput 0 = n", 20);
        assertEquals(6, out[0], "a dice shows all its sides in 200 throws");
    }

    /** The processor has 16 places for the way back. */
    @Test
    void commandsMayCallSixteenDeep() {
        assertEquals(16, run(chain(16), 1)[0]);
        assertEquals("calls:16", Wrench.compile(chain(17)).error());
    }

    private static String chain(int deep) {
        StringBuilder s = new StringBuilder("c1\noutput 0 = n\n");
        for (int i = 1; i <= deep; i++) {
            s.append("define c").append(i).append("\nn = n + 1\n").append(i < deep ? "c" + (i + 1) + "\n" : "").append("end\n");
        }
        return s.toString();
    }

    @Test
    void theTracerCountsTicksAndGivesAKeyOnce() {
        Tracer t = new Tracer(Wrench.compile("a = key\nb = key\noutput 0 = a\noutput 1 = b\nwait 3 ticks\noutput 0 = 9"));
        t.press('A');
        while (!t.halted()) {
            t.next();
        }
        assertEquals(0, t.output(1), "the key was read already");
        assertEquals(3, t.ticks());
        t.reset();
        t.press('A');
        t.next();
        t.next();
        t.next();
        assertEquals('A', t.output(0));
    }
}
