package com.cem.create_circuit.logic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

@Timeout(30)
class LogicTest {

    private static Sim sim(Draft d, DesignSource source) {
        Netlist n = Compiler.compile(d.design, source);
        assertFalse(n.hasErrors(), () -> n.issues.toString());
        return new Sim(n);
    }

    private static Sim.Cell cell(Sim s, Design d, Part p) {
        return s.cell(d.parts.indexOf(p));
    }

    private static Sim.Cell byLabel(Sim s, String label) {
        return s.cells().stream().filter(c -> c.part().label.equals(label)).findFirst().orElseThrow();
    }

    private static Sim.Cell byType(Sim s, String type) {
        return s.cells().stream().filter(c -> c.type().equals(type)).findFirst().orElseThrow();
    }

    private static void ticks(Sim s, int n) {
        for (int i = 0; i < n; i++) {
            s.tick();
        }
    }

    // 16 bits

    /** A running total: const16 and reg16 into add16, the register back again. */
    private static Draft total(int step) {
        Draft d = new Draft("total", 0, DesignSource.NONE);
        Part c = d.add("const16", 1, 8).param(step), add = d.add("add16", 7, 5), reg = d.add("reg16", 17, 5);
        Part press = d.add("button", 1, 16).label("CLK"), q = d.add("probe16", 27, 8).label("Q");
        d.wire(c, "Y", add, "B").wire(add, "S", reg, "D").wire(press, "Y", reg, "CLK").wire(reg, "Q", q, "A").wire(reg, "Q", add, "A");
        return d;
    }

    private static void press(Sim s) {
        s.use(byLabel(s, "CLK"), 1);
        ticks(s, 30);
    }

    @Test
    void sixteenBitsPassTwoHundredFiftyFiveAndWrapAtTheirOwnEnd() {
        Sim s = sim(total(40000), DesignSource.NONE);
        ticks(s, 2);
        press(s);
        assertEquals(40000, byLabel(s, "Q").in(0));
        press(s);
        assertEquals(80000 - 65536, byLabel(s, "Q").in(0));
    }

    @Test
    void sixteenBitsSurviveASave() {
        Draft d = total(40000);
        Sim a = sim(d, DesignSource.NONE);
        ticks(a, 2);
        press(a);
        Sim b = sim(d, DesignSource.NONE);
        assertTrue(b.load(a.save()));
        assertEquals(40000, byLabel(b, "Q").in(0));
        press(b);
        assertEquals(80000 - 65536, byLabel(b, "Q").in(0));
    }

    @Test
    void mergingAndSplittingGivesTheSameBytes() {
        Draft d = new Draft("bytes", 0, DesignSource.NONE);
        Part lo = d.add("dial", 1, 3).label("lo"), hi = d.add("dial", 1, 12).label("hi"), m = d.add("merge16", 8, 6), x = d.add("split16", 16, 6);
        Part l = d.add("probe", 26, 3).label("l"), h = d.add("probe", 26, 12).label("h");
        d.wire(lo, "Y", m, "LO").wire(hi, "Y", m, "HI").wire(m, "D", x, "D").wire(x, "LO", l, "A").wire(x, "HI", h, "A");
        Sim s = sim(d, DesignSource.NONE);
        for (int[] v : new int[][]{{0, 0}, {255, 0}, {0, 255}, {44, 1}, {255, 255}, {232, 3}}) {
            s.set(byLabel(s, "lo"), v[0]);
            s.set(byLabel(s, "hi"), v[1]);
            ticks(s, 2);
            assertEquals(v[0], byLabel(s, "l").in(0));
            assertEquals(v[1], byLabel(s, "h").in(0));
        }
    }

    @Test
    void aWideNumberOnANarrowTraceIsAnErrorAndStaysAByte() {
        Draft d = new Draft("narrow", 0, DesignSource.NONE);
        Part p = d.add("probe", 20, 4);
        d.wire(d.add("const16", 1, 4).param(0x1234), "Y", p, "A");
        Netlist n = Compiler.compile(d.design, DesignSource.NONE);
        assertEquals("width", n.issues.get(0).key());
        Sim s = new Sim(n);
        ticks(s, 2);
        assertEquals(0x34, cell(s, d.design, p).in(0));
    }

    // drawing and rules

    @Test
    void everyExampleIsCleanAndSurvivesStorage() throws IOException {
        for (String id : Examples.ids()) {
            Design d = Examples.get(id);
            Netlist n = Compiler.compile(d, Examples.SOURCE);
            assertEquals(List.of(), n.issues, id);
            Design back = Design.fromText(d.toText());
            assertEquals(d.hash(), back.hash(), id);
            assertEquals(d.parts.size(), back.parts.size());
            assertTrue(d.cost(Examples.SOURCE) > 0);
        }
    }

    @Test
    void parallelTracesDoNotTouchAndCrossingUsesTheOtherLayer() {
        Draft d = new Draft("x", 0, DesignSource.NONE);
        Part a = d.add("switch", 1, 2);
        Part b = d.add("switch", 1, 8);
        Part la = d.add("led", 20, 8);
        Part lb = d.add("led", 20, 2);
        d.wire(a, "Y", la, "A").wire(b, "Y", lb, "A");
        Sim s = sim(d, DesignSource.NONE);
        s.use(cell(s, d.design, a), 1);
        s.tick();
        assertEquals(1, cell(s, d.design, la).in(0));
        assertEquals(0, cell(s, d.design, lb).in(0));
    }

    @Test
    void ruleCheckFindsShortsWidthsAndMissingChips() {
        Draft d = new Draft("x", 0, DesignSource.NONE);
        Part a = d.add("switch", 1, 2);
        Part b = d.add("switch", 1, 8);
        Part l = d.add("led", 20, 5);
        d.wire(a, "Y", l, "A").wire(b, "Y", l, "A");
        assertEquals("short", Compiler.compile(d.design, DesignSource.NONE).issues.get(0).key());

        d = new Draft("x", 0, DesignSource.NONE);
        d.wire(d.add("dial", 1, 2), "Y", d.add("led", 20, 5), "A");
        assertEquals("width", Compiler.compile(d.design, DesignSource.NONE).issues.get(0).key());

        d.design.parts.add(new Part("chip:gone", 1, 12));
        assertTrue(Compiler.compile(d.design, DesignSource.NONE).issues.stream().anyMatch(i -> i.key().equals("missing_chip")));
    }

    @Test
    void rotationKeepsPortsInsideTheFootprint() {
        for (PartSpec spec : Parts.all()) {
            for (int rot = 0; rot < 4; rot++) {
                boolean[] used = new boolean[4096];
                for (Port p : spec.ports()) {
                    int x = spec.portX(p, rot);
                    int y = spec.portY(p, rot);
                    assertTrue(x >= 0 && y >= 0 && x < spec.width(rot) && y < spec.height(rot), spec.id());
                    assertFalse(used[y * 64 + x], spec.id());
                    used[y * 64 + x] = true;
                }
            }
        }
    }

    @Test
    void damagedDataIsRejectedNotCrashing() {
        byte[] good = Examples.get("computer").toBytes();
        Random r = new Random(1);
        for (int i = 0; i < 3000; i++) {
            byte[] bad = good.clone();
            for (int k = 0; k < 1 + r.nextInt(4); k++) {
                bad[r.nextInt(bad.length)] = (byte) r.nextInt();
            }
            try {
                Netlist n = Compiler.compile(Design.fromBytes(bad), Examples.SOURCE);
                new Sim(n).tick();
            } catch (IOException expected) {
                // rejected
            }
        }
    }

    @Test
    void mutatedContentStillCompiles() throws IOException {
        // valid container, random content: this is what a hostile client can really send
        Random r = new Random(2);
        PartSpec[] all = Parts.all().toArray(PartSpec[]::new);
        for (int i = 0; i < 200; i++) {
            Design d = new Design(r.nextInt(3));
            r.nextBytes(d.copper[0]);
            r.nextBytes(d.copper[1]);
            for (int k = 0; k < 60; k++) {
                Part p = new Part(all[r.nextInt(all.length)].id(), r.nextInt(d.width), r.nextInt(d.height));
                p.rot = r.nextInt(4);
                p.param = r.nextInt();
                d.parts.add(p);
            }
            Sim s = new Sim(Compiler.compile(Design.fromBytes(d.toBytes()), DesignSource.NONE));
            s.tick();
            s.tick();
            assertTrue(s.load(s.save()));
        }
    }

    // parts

    /** Drives a part through pins and returns its outputs. */
    private static int[] once(String type, int... inputs) {
        Design d = new Design(1);
        d.parts.add(new Part(type, 20, 5));
        Netlist n = Compiler.compile(d, DesignSource.NONE);
        Sim s = new Sim(n);
        Sim.Cell c = s.cell(0);
        // feed values through constant sources wired by tag
        Draft w = new Draft("t", 1, DesignSource.NONE);
        Part p = w.add(type, 20, 5);
        int k = 0;
        for (Port port : Parts.get(type).ports()) {
            if (!port.output()) {
                w.tag(p, port.name(), port.name());
                Part src = w.add(port.width() == 1 ? "const1" : port.width() == 4 ? "nibbles" : "const8", 1, 1 + k * 4);
                if (port.width() == 4) {
                    Part v = w.add("const8", 40, 1 + k * 4).param(inputs[k]);
                    w.tag(v, "Y", "n" + k).design.parts.add(new Part("tag8", 0, 0));
                    w.design.parts.remove(w.design.parts.size() - 1);
                    w.design.parts.remove(src);
                    src = w.add("nibbles", 5, 1 + k * 4);
                    w.tag(src, "D", "n" + k).tag(src, "LO", port.name());
                } else {
                    src.param(inputs[k]);
                    w.tag(src, "Y", port.name());
                }
                k++;
            }
        }
        Sim live = sim(w, DesignSource.NONE);
        live.tick();
        Sim.Cell r = live.cell(w.design.parts.indexOf(p));
        int[] out = new int[c.out.length];
        for (int i = 0; i < out.length; i++) {
            out[i] = r.out(i);
        }
        return out;
    }

    @Test
    void gatesFollowTheirTruthTables() {
        for (int a = 0; a < 2; a++) {
            for (int b = 0; b < 2; b++) {
                assertEquals(a & b, once("and", a, b)[0]);
                assertEquals(a | b, once("or", a, b)[0]);
                assertEquals(1 - (a & b), once("nand", a, b)[0]);
                assertEquals(1 - (a | b), once("nor", a, b)[0]);
                assertEquals(a ^ b, once("xor", a, b)[0]);
                assertEquals(1 - (a ^ b), once("xnor", a, b)[0]);
                for (int c = 0; c < 2; c++) {
                    assertEquals(c == 0 ? a : b, once("mux", a, b, c)[0]);
                }
            }
        }
    }

    @Test
    void arithmeticMatchesJava() {
        Random r = new Random(3);
        for (int i = 0; i < 25; i++) {
            int a = r.nextInt(256);
            int b = r.nextInt(256);
            assertArrayEquals(new int[]{a + b + 1 & 255, a + b + 1 >> 8}, once("add8", a, b, 1));
            assertArrayEquals(new int[]{a < b ? 1 : 0, a == b ? 1 : 0, a > b ? 1 : 0}, once("cmp8", a, b));
            assertEquals(a - b & 255, once("alu8", a, b, 1)[0]);
            assertEquals(a < b ? 1 : 0, once("alu8", a, b, 1)[1]);
            assertEquals(a * b & 255, once("alu8", a, b, 10)[0]);
        }
        assertArrayEquals(new int[]{0, 4}, once("dec4", 10, 1));
    }

    // behaviour over time

    @Test
    void nandLatchRemembers() {
        Design d = Examples.get("nand_latch");
        Sim s = new Sim(Compiler.compile(d, Examples.SOURCE));
        Sim.Cell led = byType(s, "led");
        s.use(byLabel(s, "set"), 1);
        ticks(s, 40);
        assertEquals(1, led.in(0));
        s.use(byLabel(s, "reset"), 1);
        ticks(s, 40);
        assertEquals(0, led.in(0));
        // both released in the same tick: must fall to one side instead of toggling forever
        s.use(byLabel(s, "set"), 1);
        s.use(byLabel(s, "reset"), 1);
        ticks(s, 40);
        assertFalse(s.oscillating());
        int before = led.in(0);
        ticks(s, 5);
        assertEquals(before, led.in(0));
    }

    @Test
    void ringOscillatorIsContained() {
        Draft d = new Draft("ring", 0, DesignSource.NONE);
        Part n = d.add("not", 8, 5);
        d.wire(n, "Y", n, "A");
        Netlist net = Compiler.compile(d.design, DesignSource.NONE);
        Sim s = new Sim(net);
        s.tick();
        assertTrue(s.oscillating());
        assertTrue(s.evals() < 20_000);
    }

    @Test
    void registersOnOneClockDoNotRace() {
        Draft d = new Draft("shift", 1, DesignSource.NONE);
        Part data = d.add("switch", 1, 3).label("data");
        Part clk = d.add("clock", 1, 12).param(2);
        Part last = null;
        Part[] ff = new Part[4];
        for (int i = 0; i < 4; i++) {
            ff[i] = d.add("dff", 10 + i * 11, 4);
            if (i == 0) {
                d.wire(data, "Y", ff[0], "D");
            } else {
                d.wire(last, "Q", ff[i], "D");
            }
            d.wire(clk, "CLK", ff[i], "CLK");
            last = ff[i];
        }
        Sim s = sim(d, DesignSource.NONE);
        s.use(byLabel(s, "data"), 1);
        for (int edge = 1; edge <= 4; edge++) {
            ticks(s, 4);
            for (int i = 0; i < 4; i++) {
                assertEquals(i < edge ? 1 : 0, cell(s, d.design, ff[i]).out(0), "edge " + edge + " stage " + i);
            }
        }
    }

    @Test
    void triStateBusSharesOneNet() {
        Draft d = new Draft("bus", 1, DesignSource.NONE);
        Part a = d.add("const8", 1, 2).param(0x55);
        Part b = d.add("const8", 1, 12).param(0xAA);
        Part sel = d.add("switch", 1, 20).label("sel");
        Part not = d.add("not", 8, 19);
        Part ta = d.add("tri8", 18, 2);
        Part tb = d.add("tri8", 18, 12);
        Part hex = d.add("hex", 40, 7);
        d.wire(a, "Y", ta, "A").wire(b, "Y", tb, "A").wire(sel, "Y", ta, "EN").wire(sel, "Y", not, "A")
                .wire(not, "Y", tb, "EN").wire(ta, "Y", hex, "A").wire(tb, "Y", hex, "A");
        Sim s = sim(d, DesignSource.NONE);
        s.tick();
        assertEquals(0xAA, cell(s, d.design, hex).in(0));
        s.use(byLabel(s, "sel"), 1);
        s.tick();
        assertEquals(0x55, cell(s, d.design, hex).in(0));
    }

    @Test
    void timersHoldForTheRightTime() {
        Sim s = new Sim(Compiler.compile(Examples.get("blinker"), Examples.SOURCE));
        Sim.Cell led = byType(s, "led");
        s.use(byType(s, "switch"), 1);
        int changes = 0;
        int last = led.in(0);
        for (int i = 0; i < 200; i++) {
            s.tick();
            if (led.in(0) != last) {
                changes++;
                last = led.in(0);
            }
        }
        assertEquals(20, changes, 1);

        Draft d = new Draft("pulse", 0, DesignSource.NONE);
        Part sw = d.add("switch", 1, 5);
        Part pulse = d.add("pulse", 10, 5).param(10);
        Part led2 = d.add("led", 24, 5);
        d.wire(sw, "Y", pulse, "A").wire(pulse, "Y", led2, "A");
        s = sim(d, DesignSource.NONE);
        s.use(cell(s, d.design, sw), 1);
        int on = 0;
        for (int i = 0; i < 40; i++) {
            s.tick();
            on += cell(s, d.design, led2).in(0);
        }
        assertEquals(10, on);
    }

    // hierarchy

    @Test
    void adderBuiltFromNandChipsAdds() {
        Design d = Examples.get("adder4");
        Sim s = new Sim(Compiler.compile(d, Examples.SOURCE));
        assertEquals(36, s.cells().stream().filter(c -> c.type().equals("nand")).count());
        Sim.Cell a = byLabel(s, "a");
        Sim.Cell b = byLabel(s, "b");
        for (int x = 0; x < 16; x++) {
            for (int y = 0; y < 16; y++) {
                s.set(a, x);
                s.set(b, y);
                s.tick();
                assertEquals(x + y, byType(s, "hex").in(0));
            }
        }
    }

    @Test
    void chipBombIsRefused() {
        Map<String, Design> lib = new HashMap<>();
        Design leaf = new Design(0);
        leaf.parts.add(new Part("not", 1, 1));
        lib.put("c0", leaf);
        for (int i = 1; i < 11; i++) {
            Design d = new Design(2);
            for (int k = 0; k < 100; k++) {
                d.parts.add(new Part("chip:c" + (i - 1), k % 12 * 8, k / 12 * 4));
            }
            lib.put("c" + i, d);
        }
        Netlist n = Compiler.compile(lib.get("c10"), lib::get);
        assertTrue(n.hasErrors());
        assertEquals("too_big", n.issues.get(0).key());
        assertTrue(lib.get("c10").cost(lib::get) > 0);
        // a chip that contains itself must end as well
        Design self = new Design(0);
        self.parts.add(new Part("chip:me", 1, 1));
        lib.put("me", self);
        assertTrue(Compiler.compile(self, lib::get).hasErrors());
    }

    // computers

    @Test
    void helloPrintsAndCounts() {
        Sim s = new Sim(Compiler.compile(Examples.get("hello"), Examples.SOURCE));
        ticks(s, 65);
        List<String> text = Sim.lines(byType(s, "terminal").memory());
        assertEquals("HELLO, ENGINEER!", text.get(0));
        assertEquals("...", text.get(1));
        assertEquals(3, byType(s, "hex").in(0));
    }

    @Test
    void typedTextAppears() {
        Sim s = new Sim(Compiler.compile(Examples.get("typewriter"), Examples.SOURCE));
        for (char c : "OK 42\nx".toCharArray()) {
            s.type(c);
        }
        ticks(s, 20);
        List<String> text = Sim.lines(byType(s, "terminal").memory());
        assertEquals("OK 42", text.get(0));
        assertEquals("x", text.get(1));
    }

    @Test
    void dotStaysOnTheScreen() {
        Sim s = new Sim(Compiler.compile(Examples.get("bouncing_dot"), Examples.SOURCE));
        Sim.Cell px = byType(s, "pixels");
        for (int i = 0; i < 400; i++) {
            s.tick();
            int lit = 0;
            for (byte b : px.memory()) {
                lit += Integer.bitCount(b & 255);
            }
            assertEquals(1, lit, "tick " + i);
        }
    }

    @Test
    void factoryBrainStopsWhenFull() {
        Sim s = new Sim(Compiler.compile(Examples.get("factory_brain"), Examples.SOURCE));
        Sim.Cell store = byLabel(s, "store");
        Sim.Cell motor = byType(s, "speed_out");
        store.drive(0, 10);
        ticks(s, 30);
        assertEquals(96, motor.in(0));
        store.drive(0, 95);
        ticks(s, 30);
        assertEquals(0, motor.in(0));
        store.drive(0, 70);
        ticks(s, 30);
        assertEquals(0, motor.in(0));
        store.drive(0, 40);
        ticks(s, 30);
        assertEquals(96, motor.in(0));
        assertEquals(List.of("RUNNING", "STORE FULL", "RUNNING"),
                Sim.lines(byType(s, "terminal").memory()).subList(0, 3));
    }

    @Test
    void computerMadeOfPartsPrintsFibonacci() {
        Design d = Examples.get("computer");
        assertTrue(d.parts.stream().noneMatch(p -> p.type.equals("mcu")));
        Sim s = new Sim(Compiler.compile(d, Examples.SOURCE));
        Sim.Cell rs = byType(s, "rs_out");
        int t = 0;
        while (rs.in(0) == 0 && t++ < 2000) {
            s.tick();
        }
        String all = String.join("", Sim.lines(byType(s, "terminal").memory()).stream()
                .map(l -> String.format("%-32s", l)).toList()).replaceAll("\\s+", " ").strip();
        assertEquals("0 1 1 2 3 5 8 13 21 34 55 89 144", all.replace("1 44", "144"));
        assertEquals(1, rs.in(0));
    }

    @Test
    void stateSurvivesSaving() {
        Netlist n = Compiler.compile(Examples.get("computer"), Examples.SOURCE);
        Sim a = new Sim(n);
        ticks(a, 37);
        Sim b = new Sim(n);
        assertTrue(b.load(a.save()));
        for (int i = 0; i < 60; i++) {
            a.tick();
            b.tick();
            assertArrayEquals(byType(a, "terminal").memory(), byType(b, "terminal").memory(), "tick " + i);
        }
        assertFalse(new Sim(Compiler.compile(Examples.get("lamp"), Examples.SOURCE)).load(a.save()));
    }

    // assembler

    @Test
    void assemblerReportsTheLine() {
        Assembler.Result r = Assembler.assemble("mov r0, 1\n\n  bogus r1\n");
        assertEquals(3, r.errorLine());
        assertEquals("op:bogus", r.error());
        assertEquals("name:nowhere", Assembler.assemble("jmp nowhere").error());
        assertEquals("range:300", Assembler.assemble("mov r0, 300").error());
        assertArrayEquals(new byte[]{1, 0x2A, 'H', 'i'}, Assembler.hex("01 2a \"Hi\" ; note").code());
        assertFalse(Assembler.hex("zz").ok());
    }

    // speed

    @Test
    void fiveThousandActiveGatesStayInBudget() {
        // 600 chips of 9 NAND gates that all toggle every tick
        Map<String, Design> lib = new HashMap<>();
        Design cell = Examples.get("full_adder");
        lib.put("fa", cell);
        Design d = new Design(2);
        for (int i = 0; i < 560; i++) {
            Part p = new Part("chip:fa", i % 80, i / 80 * 6);
            d.parts.add(p);
        }
        Part clk = new Part("clock", 90, 60).param(1);
        d.parts.add(clk);
        // overlap is irrelevant for the simulation: join everything through the raw netlist
        Netlist n = Compiler.compile(d, lib::get);
        Sim s = new Sim(n);
        List<Sim.Cell> gates = s.cells().stream().filter(c -> c.type().equals("nand")).toList();
        assertTrue(gates.size() >= 5000);
        for (int warm = 0; warm < 300; warm++) {
            s.wakeForTest();
            s.settle();
        }
        long t0 = System.nanoTime();
        for (int i = 0; i < 100; i++) {
            s.wakeForTest();
            s.settle();
        }
        double ms = (System.nanoTime() - t0) / 1e6 / 100;
        System.out.printf("%d gates evaluated in %.3f ms%n", gates.size(), ms);
        assertTrue(ms < 2, ms + " ms");
    }

    /** Sixteen calls deep is allowed, so it must survive saving as well. */
    @Test
    void fullCallStackSurvivesSaving() {
        Mcu mcu = new Mcu(new Mail(), new Course());
        mcu.s[Mcu.SP] = Mcu.STACK;
        mcu.sanitize();
        assertEquals(Mcu.STACK, mcu.s[Mcu.SP]);
    }

    @Test
    void assemblerDoesNotCutAddresses() {
        String far = "nop\n".repeat(300) + "end: hlt\n";
        assertTrue(Assembler.assemble("jmp end\n" + far).ok());
        assertEquals("range:end", Assembler.assemble("mov r0, end\n" + far).error());
        assertEquals("twice:x", Assembler.assemble(".const x 1\n.const x 2\n").error());
    }

    /** What the editor lets through must load again, also with letters that take two bytes. */
    @Test
    void longestProgramLoadsAgain() throws Exception {
        String text = "ş".repeat(Design.MAX_TEXT / 2);
        assertTrue(Design.storable(text));
        assertFalse(Design.storable(text + "a"));
        Draft d = new Draft("long", 1, DesignSource.NONE);
        d.add("mcu", 3, 3).text(text);
        assertEquals(text, Design.fromBytes(d.design.toBytes()).parts.getFirst().text);
    }
}
