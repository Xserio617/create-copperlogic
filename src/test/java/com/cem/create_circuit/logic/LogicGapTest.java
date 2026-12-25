package com.cem.create_circuit.logic;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Rules of the parts that the handbook states and no other test looks at. */
final class LogicGapTest {

    /** One part with a pin on every input that is not listed as open. */
    private static final class Bench {
        final Sim sim;
        final Sim.Cell part;
        private final PartSpec spec;
        private final Map<String, Sim.Cell> pins = new HashMap<>();

        Bench(Part p, String... open) {
            p.x = 20;
            p.y = 10;
            spec = Parts.get(p.type);
            Design d = new Design(2);
            d.parts.add(p);
            for (Port port : spec.ports()) {
                if (!port.output() && !Set.of(open).contains(port.name())) {
                    // the pin lies right on the input
                    d.parts.add(new Part(port.width() == 1 ? "pin_in" : "pin_in" + port.width(), p.x + port.x() - 2, p.y + port.y())
                            .label(port.name()));
                }
            }
            Netlist n = Compiler.compile(d, DesignSource.NONE);
            assertFalse(n.hasErrors(), () -> n.issues.toString());
            sim = new Sim(n);
            part = sim.cell(0);
            sim.cells().stream().filter(c -> c != part).forEach(c -> pins.put(c.part().label, c));
        }

        Bench(String type, String... open) {
            this(new Part(type, 0, 0), open);
        }

        /** {@code "D=5 EN=1 CLK!"}; an exclamation mark is one full stroke. */
        Bench go(String steps) {
            for (String step : steps.split(" ")) {
                if (step.endsWith("!")) {
                    String name = step.substring(0, step.length() - 1);
                    set(name, 1);
                    set(name, 0);
                } else {
                    int at = step.lastIndexOf('=');
                    set(step.substring(0, at), Integer.parseInt(step.substring(at + 1)));
                }
            }
            return this;
        }

        void set(String pin, int value) {
            pins.get(pin).drive(0, value);
            sim.settle();
        }

        Bench ticks(int n) {
            for (int i = 0; i < n; i++) {
                sim.tick();
            }
            return this;
        }

        int out(String name) {
            int k = 0;
            for (Port p : spec.ports()) {
                if (p.output()) {
                    if (p.name().equals(name)) {
                        return part.out(k);
                    }
                    k++;
                }
            }
            throw new AssertionError(name);
        }

        String text() {
            return String.join("\n", Sim.lines(part.memory())).stripTrailing();
        }
    }

    // memory

    @Test
    void resetWinsOverSetAndOverPresses() {
        Bench latch = new Bench("latch").go("S=1");
        assertEquals(1, latch.out("Q"));
        assertEquals(0, latch.go("R=1").out("Q"), "both held");
        Bench toggle = new Bench("toggle").go("T!");
        assertEquals(1, toggle.out("Q"));
        assertEquals(0, toggle.go("R=1").out("Q"));
        assertEquals(0, toggle.go("T! R=0").out("Q"), "a press during R is lost");
        assertEquals(1, toggle.go("T!").out("Q"));
    }

    @Test
    void counterCountsAllValuesAndCarriesAt255() {
        Bench c = new Bench("counter8").go("EN=1");
        for (int i = 0; i < 600; i++) {
            assertEquals(i % 256, c.out("Q"));
            assertEquals(i % 256 == 255 ? 1 : 0, c.out("CO"), "at " + i);
            c.go("CLK!");
        }
    }

    @Test
    void counterTakesThePresetWithoutEnable() {
        Bench c = new Bench("counter8").go("EN=0 D=200 LD=1 CLK!");
        assertEquals(200, c.out("Q"));
        assertEquals(200, c.go("LD=0 CLK!").out("Q"), "EN is off");
        assertEquals(0, c.go("RST=1 LD=1 EN=1 CLK!").out("Q"), "RST wins");
    }

    @Test
    void pagesReachAll4096Cells() {
        byte[] data = new byte[4096];
        for (int i = 0; i < data.length; i++) {
            data[i] = (byte) (i * 31 + (i >> 8) * 7);
        }
        Bench rom = new Bench(new Part("rom", 0, 0).data(data)), ram = new Bench("ram").go("WE=1");
        for (int i = 0; i < 4096; i += 64) {
            assertEquals(data[i] & 255, rom.go("A=" + i % 256 + " PG=" + i / 256).out("Q"), "cell " + i);
            ram.go("A=" + i % 256 + " PG=" + i / 256 + " D=" + (data[i] & 255) + " CLK!");
        }
        for (int i = 0; i < 4096; i += 64) {
            assertEquals(data[i] & 255, ram.go("A=" + i % 256 + " PG=" + i / 256).out("Q"), "cell " + i);
        }
    }

    @Test
    void registerFileKeepsFourNumbersApartUntilReset() {
        Bench r = new Bench("reg_file").go("WE=1");
        for (int i = 0; i < 4; i++) {
            r.go("RD=" + i + " D=" + (10 + i) + " CLK!");
        }
        for (int i = 0; i < 16; i++) {
            r.go("RS1=" + i + " RS2=" + (15 - i));
            assertEquals(10 + i % 4, r.out("A"));
            assertEquals(10 + (15 - i) % 4, r.out("B"));
        }
        r.go("RST=1 RST=0");
        for (int i = 0; i < 4; i++) {
            assertEquals(0, r.go("RS1=" + i).out("A"));
        }
    }

    @Test
    void flagRegisterClearsAtOnce() {
        Bench f = new Bench("flag_reg").go("Z=1 C=1 N=1 V=1 WE=1 CLK!");
        assertEquals(15, f.out("F"));
        assertEquals(0, f.go("RST=1").out("F"));
        assertEquals(0, f.go("CLK! RST=0").out("F"), "RST wins over CLK");
    }

    @Test
    void stackHoldsSixteenAndFollowsItsSpecialCases() {
        Bench s = new Bench("stack8").go("PUSH=1");
        for (int i = 1; i <= 16; i++) {
            assertEquals(0, s.out("FULL"), "before number " + i);
            s.go("D=" + i * 3 + " CLK!");
            assertEquals(i * 3, s.out("Q"));
        }
        assertEquals(1, s.out("FULL"));
        assertEquals(48, s.go("D=99 CLK!").out("Q"), "the 17th is lost");
        assertEquals(45, s.go("POP=1 CLK!").out("Q"), "both on and full: POP is done");
        assertEquals(99, s.go("CLK!").out("Q"), "both on and room: PUSH wins");
        s.go("RST=1");
        assertEquals("0 1 0", s.out("Q") + " " + s.out("EMPTY") + " " + s.out("FULL"));
        assertEquals(1, s.go("CLK!").out("EMPTY"), "CLK is ignored during RST");
    }

    // arithmetic, checked with whole numbers

    @Test
    void aluFlagsTellWhatDidNotFit() {
        Bench alu = new Bench("alu8");
        for (int a = 0; a < 256; a += 5) {
            for (int b = 0; b < 256; b += 15) {
                alu.go("A=" + a + " B=" + b);
                // result, and whether the handbook lights C
                int[][] want = {{a + b, a + b > 255 ? 1 : 0}, {a - b, a < b ? 1 : 0}, {a & b, 0}, {a | b, 0}, {a ^ b, 0}, {255 - a, 0},
                        {a * 2, a >= 128 ? 1 : 0}, {a / 2, a % 2}, {b, 0}, {a, 0}, {a * b, a * b > 255 ? 1 : 0},
                        {b == 0 ? 255 : a / b, b == 0 ? 1 : 0}, {b == 0 ? a : a % b, 0}, {a + 1, a == 255 ? 1 : 0}, {a - 1, a == 0 ? 1 : 0}};
                for (int op = 0; op < want.length; op++) {
                    alu.go("OP=" + op);
                    String at = a + " op " + op + " " + b;
                    int y = Math.floorMod(want[op][0], 256);
                    assertEquals(y, alu.out("Y"), at);
                    assertEquals(want[op][1], alu.out("C"), at);
                    assertEquals(y == 0 ? 1 : 0, alu.out("Z"), at);
                }
            }
        }
    }

    /** The true result is worked out twice, once without and once with signs. */
    @Test
    void aluProFlagsFollowTheTrueResult() {
        Bench alu = new Bench("alu8_pro");
        for (int a = 0; a < 256; a += 5) {
            for (int b : new int[]{0, 1, 2, 50, 127, 128, 129, 200, 255}) {
                for (int ci = 0; ci < 2; ci++) {
                    alu.go("A=" + a + " B=" + b + " CI=" + ci);
                    int sa = (byte) a, sb = (byte) b;
                    check(alu, 0, a + b, sa + sb);
                    check(alu, 1, a + b + ci, sa + sb + ci);
                    check(alu, 2, a - b, sa - sb);
                    check(alu, 3, a - b - ci, sa - sb - ci);
                    check(alu, 12, a + 1, sa + 1);
                    check(alu, 13, a - 1, sa - 1);
                    check(alu, 15, a - b, sa - sb);
                    int[][] bits = {{4, a & b, 0}, {5, a | b, 0}, {6, a ^ b, 0}, {7, 255 - a, 0}, {8, a * 2 % 256, a / 128}, {9, a / 2, a % 2},
                            {10, Math.floorMod(Math.floorDiv(sa, 2), 256), a % 2}, {11, (a * 2 + ci) % 256, a / 128}, {14, b, 0}};
                    for (int[] w : bits) {
                        flags(alu, w[0], w[1], w[2], 0);
                    }
                }
            }
        }
    }

    private static void check(Bench alu, int op, int plain, int signed) {
        flags(alu, op, Math.floorMod(plain, 256), plain < 0 || plain > 255 ? 1 : 0, signed < -128 || signed > 127 ? 1 : 0);
    }

    private static void flags(Bench alu, int op, int y, int c, int v) {
        alu.go("OP=" + op);
        assertEquals(y + " Z" + (y == 0 ? 1 : 0) + " C" + c + " N" + y / 128 + " V" + v,
                alu.out("Y") + " Z" + alu.out("Z") + " C" + alu.out("C") + " N" + alu.out("N") + " V" + alu.out("V"),
                () -> "op " + op + " " + alu.pins.get("A").out(0) + " " + alu.pins.get("B").out(0) + " " + alu.pins.get("CI").out(0));
    }

    @Test
    void adderCarriesTheCarryInToo() {
        Bench add = new Bench("add8").go("A=255 B=0 CI=1");
        assertEquals("0 1", add.out("S") + " " + add.out("CO"));
        assertEquals("255 0", add.go("CI=0").out("S") + " " + add.out("CO"));
        assertEquals("255 1", add.go("B=255 CI=1").out("S") + " " + add.out("CO"));
    }

    @Test
    void controlUnitJumpsOnItsOwnFlagOnly() {
        Bench cu = new Bench("control_unit");
        for (int kind = 0; kind < 15; kind++) {
            for (int f = 0; f < 16; f++) {
                cu.go("OP=" + (kind * 16 + 5) + " F=" + f);
                // F holds Z, C, N, V from bit 0 up; orders 5 to 8 look at one each
                boolean jump = kind == 4 || kind >= 5 && kind <= 8 && (f >> kind - 5 & 1) == 1;
                assertEquals(jump ? 1 : 0, cu.out("PCLD"), kind + " with " + f);
                assertEquals(5, cu.out("ALU"));
            }
        }
        assertEquals(0, cu.go("OP=240").out("HLT"), "waits for the clock");
        assertEquals(1, cu.go("CLK! OP=64").out("HLT"));
        assertEquals(0, cu.out("PCLD"), "all lines are 0 while it is halted");
        assertEquals("0 1", cu.go("RST=1").out("HLT") + " " + cu.out("PCLD"));
        assertEquals(0, cu.go("RST=0").out("HLT"));
    }

    // time

    @Test
    void delaySwallowsFlickers() {
        Bench d = new Bench(new Part("delay", 0, 0).param(10));
        for (int i = 0; i < 5; i++) {
            d.go("A=1").ticks(9).go("A=0").ticks(1);
            assertEquals(0, d.out("Y"), "round " + i);
        }
        assertEquals(0, d.go("A=1").ticks(9).out("Y"));
        assertEquals(1, d.ticks(1).out("Y"));
    }

    @Test
    void aSecondStartGivesThePulseItsFullTimeAgain() {
        Bench p = new Bench(new Part("pulse", 0, 0).param(10)).go("A!").ticks(6).go("A!").ticks(9);
        assertEquals(1, p.out("Y"));
        assertEquals(0, p.ticks(1).out("Y"));
    }

    @Test
    void nothingIsAnEdgeWhenTheBoardStarts() {
        Draft d = new Draft("start", 1, DesignSource.NONE);
        Part one = d.add("const1", 2, 4), pulse = d.add("pulse", 12, 4), toggle = d.add("toggle", 12, 14);
        d.wire(one, "Y", pulse, "A").wire(one, "Y", toggle, "T");
        Sim s = new Sim(Compiler.compile(d.design, DesignSource.NONE));
        assertEquals(0, s.cell(1).out(0) + s.cell(2).out(0));
    }

    /** Below zero the setting is full turns per tick, and EN may stay open. */
    @Test
    void fastClockTurnsAsOftenAsItSays() {
        for (int turns : new int[]{1, 3, 64}) {
            Draft d = new Draft("fast", 1, DesignSource.NONE);
            Part clock = d.add("clock", 2, 4).param(-turns), counter = d.add("counter8", 14, 4);
            d.wire(clock, "CLK", counter, "CLK");
            Sim s = new Sim(Compiler.compile(d.design, DesignSource.NONE));
            s.tick();
            assertEquals(turns, s.cell(1).out(0));
            s.tick();
            assertEquals(2 * turns, s.cell(1).out(0));
            assertEquals(0, s.cell(0).out(0), "low at the end of a tick");
        }
    }

    // screens

    @Test
    void terminalFollowsItsControlCodes() {
        Bench t = new Bench("terminal");
        write(t, "AB\b");
        assertEquals("A", t.text());
        write(t, "\bC");
        assertEquals("C", t.text());
        t.go("CLR=1 CLR=0");
        assertEquals("", t.text());
        write(t, "x".repeat(Sim.COLS) + "y");
        assertEquals("x".repeat(Sim.COLS) + "\ny", t.text(), "a full line goes on in the next one");
        write(t, "\f");
        StringBuilder want = new StringBuilder();
        for (int i = 0; i < Sim.ROWS + 3; i++) {
            write(t, (i == 0 ? "" : "\n") + (char) ('a' + i));
            if (i >= 3) {
                want.append(i == 3 ? "" : "\n").append((char) ('a' + i));
            }
        }
        assertEquals(want.toString(), t.text(), "the top lines are lost");
        write(t, "xyz\nq");
        assertEquals("oxyz", Sim.lines(t.part.memory()).get(Sim.ROWS - 2));
        assertEquals("q", Sim.lines(t.part.memory()).get(Sim.ROWS - 1), "nothing is left of the old line");
    }

    private static void write(Bench terminal, String text) {
        text.chars().forEach(c -> terminal.go("D=" + c + " WR!"));
    }

    @Test
    void pixelsAreSetAndPutOutAtColumnAndRow() {
        Bench p = new Bench("pixels").go("X=3 Y=10 ON=1 WR!");
        assertArrayEquals(dots(3, 10), p.part.memory());
        assertArrayEquals(dots(3, 10), p.go("X=5 ON=0").part.memory(), "nothing without WR");
        p.go("X=3 WR!");
        assertArrayEquals(new byte[512], p.part.memory(), "put out");
        p.go("ON=1 WR! X=60 Y=1 WR! CLR=1");
        assertArrayEquals(new byte[512], p.part.memory());
    }

    /** 64 dots in a row, eight to a byte, the lowest bit on the left. */
    private static byte[] dots(int x, int y) {
        byte[] m = new byte[512];
        m[(y * 64 + x) / 8] = (byte) (1 << x % 8);
        return m;
    }

    @Test
    void thirtyTwoKeysWaitInOrder() {
        Draft d = new Draft("keys", 1, DesignSource.NONE);
        Part keys = d.add("keyboard", 2, 4), term = d.add("terminal", 20, 4);
        d.wire(keys, "K", term, "D").wire(keys, "STB", term, "WR");
        Sim s = new Sim(Compiler.compile(d.design, DesignSource.NONE));
        String typed = "ABCDEFGHIJKLMNOPQRSTUVWXYZ012345";
        (typed + "lost").chars().forEach(s::type);
        for (int i = 0; i < 64; i++) {
            s.tick();
        }
        assertEquals(typed, Sim.lines(s.cell(1).memory()).getFirst());
        assertEquals("", Sim.lines(s.cell(1).memory()).get(1));
    }

    // wires

    @Test
    void twoTriStatePartsOnOneLine() {
        // EN and value of both, what is read, and whether the wire is red
        int[][] cases = {{0, 32, 0, 128, 0, 0}, {1, 32, 0, 128, 32, 0}, {0, 32, 1, 128, 128, 0}, {1, 32, 1, 128, 160, 1},
                {1, 48, 1, 48, 48, 0}, {1, 48, 1, 16, 48, 1}, {1, 48, 1, 0, 48, 1}, {1, 0, 0, 48, 0, 0}};
        for (int[] c : cases) {
            Draft d = new Draft("bus", 1, DesignSource.NONE);
            Part a = d.add("const8", 1, 2).param(c[1]), b = d.add("const8", 1, 12).param(c[3]);
            Part ea = d.add("const1", 1, 6).param(c[0]), eb = d.add("const1", 1, 18).param(c[2]);
            Part ta = d.add("tri8", 18, 2), tb = d.add("tri8", 18, 12), hex = d.add("hex", 40, 7);
            d.wire(a, "Y", ta, "A").wire(b, "Y", tb, "A").wire(ea, "Y", ta, "EN").wire(eb, "Y", tb, "EN")
                    .wire(ta, "Y", hex, "A").wire(tb, "Y", hex, "A");
            Sim s = new Sim(Compiler.compile(d.design, DesignSource.NONE));
            s.tick();
            int line = s.netlist().portNet[6][0];
            assertEquals(c[4], s.cell(6).in(0));
            assertEquals(c[5] == 1, s.conflict(line));
            assertEquals(c[0] + c[2] == 0, s.floating(line));
        }
    }

    /** The board itself counts as the first of twelve drawings. */
    @Test
    void twelveDrawingsMayLieInEachOther() {
        Map<String, Design> lib = new HashMap<>();
        Design inner = new Design(0);
        inner.parts.add(new Part("not", 1, 1));
        for (int deep = 1; deep <= 13; deep++) {
            Netlist n = Compiler.compile(inner, lib::get);
            assertEquals(deep > 12, n.hasErrors(), deep + " deep");
            lib.put("d" + deep, inner);
            inner = new Design(0);
            inner.parts.add(new Part("chip:d" + deep, 1, 1));
        }
    }

    @Test
    void chipPinsStandInReadingOrder() {
        Design d = new Design(0);
        d.parts.add(new Part("pin_in", 9, 9).label("last"));
        d.parts.add(new Part("pin_in8", 1, 9).label("third"));
        d.parts.add(new Part("pin_in", 12, 2));
        d.parts.add(new Part("pin_in4", 20, 1).label("first"));
        d.parts.add(new Part("pin_out", 1, 15));
        assertEquals("[first 4, I1 1, third 8, last 1, O0 1]",
                Parts.chipSpec("chip:x", d).ports().stream().map(p -> p.name() + " " + p.width()).toList().toString());
    }

    @Test
    void openInputsAreReportedOnce() {
        Design d = new Design(0);
        d.parts.add(new Part("and", 5, 5));
        d.parts.add(new Part("tri", 15, 5));
        List<Netlist.Issue> issues = Compiler.compile(d, DesignSource.NONE).issues;
        // EN may stay open, the outputs as well
        assertEquals(List.of("open A", "open B", "open A"), issues.stream().map(i -> i.key() + " " + i.detail()).toList());
        assertTrue(issues.stream().allMatch(i -> i.level() == Netlist.Level.WARNING));
    }

    @Test
    void tooMuchWorkIsReportedAndStops() {
        Sim s = new Sim(Compiler.compile(Examples.get("gate_cpu"), Examples.SOURCE));
        s.evalLimit(3);
        boolean seen = false;
        for (int i = 0; i < 40; i++) {
            s.tick();
            seen |= s.overloaded();
        }
        assertTrue(seen);
    }

    // processor

    /** Runs a program on the real part; its results are the outputs. */
    private static Bench program(String asm, String... open) {
        Assembler.Result r = Assembler.assemble(asm);
        assertTrue(r.ok(), () -> r.errorLine() + ": " + r.error());
        Bench b = new Bench(new Part("mcu", 0, 0).param(Sim.MAX_INSTRUCTIONS).data(r.code()), open);
        // a wired RUN pauses the processor until it is 1
        return b.pins.containsKey("RUN") ? b.go("RUN=1") : b;
    }

    /** Result, Z and C of one order, worked out on the processor. */
    private static String after(String order, int r, int s, boolean carry) {
        Bench b = program("mov r3, " + (carry ? 255 : 0) + "\nadd r3, 1\nmov r0, " + r + "\nmov r1, " + s + "\n" + order
                + "\nout 0, r0\nmov r4, 0\nmov r5, 0\njnz a\nmov r4, 1\na: jnc b\nmov r5, 1\nb: shl r4\nadd r4, r5\nout 1, r4\nhlt",
                "IN0", "IN1", "RUN", "RST").ticks(1);
        return b.out("OUT0") + " Z" + b.out("OUT1") / 2 + " C" + b.out("OUT1") % 2;
    }

    private static String flags(int value, boolean carry) {
        int y = Math.floorMod(value, 256);
        return y + " Z" + (y == 0 ? 1 : 0) + " C" + (carry ? 1 : 0);
    }

    @Test
    void ordersSetResultAndFlagsAsListed() {
        int[] samples = {0, 1, 2, 7, 127, 128, 200, 255};
        for (int r : samples) {
            assertEquals(flags(r * 2, r > 127), after("shl r0", r, 0, false));
            assertEquals(flags(r / 2, r % 2 == 1), after("shr r0", r, 0, false));
            assertEquals(flags(255 - r, false), after("not r0", r, 0, true));
            assertEquals(flags(r + 1, r == 255), after("inc r0", r, 0, false));
            assertEquals(flags(r - 1, r == 0), after("dec r0", r, 0, false));
            for (int s : samples) {
                assertEquals(flags(r + s, r + s > 255), after("add r0, r1", r, s, true));
                assertEquals(flags(r + s + 1, r + s + 1 > 255), after("adc r0, r1", r, s, true));
                assertEquals(flags(r + s, r + s > 255), after("adc r0, r1", r, s, false));
                assertEquals(flags(r - s, r < s), after("sub r0, r1", r, s, true));
                assertEquals(flags(r * s, r * s > 255), after("mul r0, r1", r, s, false));
                assertEquals(flags(s == 0 ? 255 : r / s, s == 0), after("div r0, r1", r, s, false));
                assertEquals(flags(s == 0 ? r : r % s, s == 0), after("mod r0, r1", r, s, false));
                assertEquals(flags(r ^ s, false), after("xor r0, r1", r, s, true));
                // r stays, the flags are those of sub
                assertEquals(r + " Z" + (r == s ? 1 : 0) + " C" + (r < s ? 1 : 0), after("cmp r0, r1", r, s, false));
            }
        }
    }

    /** The example of the handbook: 200 + 100 = 1 x 256 + 44. */
    @Test
    void twoBytesHoldLargerNumbers() {
        Bench b = program("mov r0, 200\nmov r1, 0\nmov r2, 100\nmov r3, 0\nadd r0, r2\nadc r1, r3\nout 0, r0\nout 1, r1\nhlt").ticks(1);
        assertEquals("44 1", b.out("OUT0") + " " + b.out("OUT1"));
    }

    @Test
    void allJumpNamesAskTheRightQuestion() {
        String[] names = {"je", "jz", "jne", "jnz", "jb", "jc", "jae", "jnc"};
        for (int a : new int[]{4, 5, 6}) {
            boolean[] want = {a == 5, a == 5, a != 5, a != 5, a < 5, a < 5, a >= 5, a >= 5};
            for (int i = 0; i < names.length; i++) {
                Bench b = program("mov r0, " + a + "\ncmp r0, 5\n" + names[i] + " yes\nout 0, r0\nhlt\nyes: out 1, r0\nhlt").ticks(1);
                assertEquals(want[i] ? a : 0, b.out("OUT1"), names[i] + " " + a);
                assertEquals(want[i] ? 0 : a, b.out("OUT0"), names[i] + " " + a);
            }
        }
    }

    @Test
    void sixteenCallsFindTheirWayBack() {
        StringBuilder asm = new StringBuilder("call s0\nout 0, r0\nhlt\n");
        for (int i = 0; i < 16; i++) {
            asm.append("s").append(i).append(": ").append(i < 15 ? "call s" + (i + 1) : "nop").append("\ninc r0\nret\n");
        }
        assertEquals(16, program(asm.toString()).ticks(1).out("OUT0"));
        assertEquals(1, program("inc r0\nout 0, r0\nret\nmov r0, 9\nout 0, r0\nhlt").ticks(3).out("OUT0"), "ret without a call halts");
    }

    @Test
    void waitTableAndKeyOrdersKeepTheirPromises() {
        String count = "top: inc r0\nout 0, r0\nwait %d\njmp top";
        assertEquals(6, program(count.formatted(0)).ticks(6).out("OUT0"), "0 counts as 1");
        assertEquals(2, program(count.formatted(3)).ticks(6).out("OUT0"));
        // behind the end of .data there is 0
        Bench table = program("mov r1, 2\nlpm r0, [r1]\nout 0, r0\nmov r1, 3\nlpm r0, [r1]\nout 1, r0\nhlt\nt: .data 7, 8, 9").ticks(1);
        assertEquals("9 0", table.out("OUT0") + " " + table.out("OUT1"));
        // getc sets Z, in does not
        Bench key = program("top: mov r1, 5\ncmp r1, 1\ngetc r0\njz none\nout 0, r1\njmp end\nnone: out 1, r1\nend: hlt");
        assertEquals("0 5", key.ticks(1).out("OUT0") + " " + key.out("OUT1"));
        key = program("mov r1, 5\ncmp r1, 1\nin r0, 0\njz none\nout 0, r1\nhlt\nnone: out 1, r1\nhlt").ticks(1);
        assertEquals("5 0", key.out("OUT0") + " " + key.out("OUT1"));
    }

    @Test
    void runPausesAndResetStartsAgain() {
        Bench b = program("top: inc r0\nst [9], r0\nld r1, [9]\nout 0, r1\nwait 1\njmp top").ticks(3);
        assertEquals(3, b.out("OUT0"));
        assertEquals(3, b.go("RUN=0").ticks(5).out("OUT0"));
        assertEquals(4, b.go("RUN=1").ticks(1).out("OUT0"));
        b.go("RST=1").ticks(4);
        assertEquals(1, b.go("RST=0").ticks(1).out("OUT0"));
    }

    // assembler

    @Test
    void assemblerKeepsItsLimits() {
        assertTrue(Assembler.assemble("mov r0, -128").ok());
        assertEquals("range:-129", Assembler.assemble("mov r0, -129").error());
        assertTrue(Assembler.assemble("out 2, r0").ok());
        assertEquals("port:3", Assembler.assemble("out 3, r0").error());
        assertEquals("port:2", Assembler.assemble("in r0, 2").error());
        assertTrue(Assembler.hex("00 ".repeat(4096)).ok());
        assertEquals("full:", Assembler.hex("00 ".repeat(4097)).error());
        assertTrue(Assembler.assemble(".data \"" + "x".repeat(256) + "\"").ok());
        assertEquals("full:", Assembler.assemble(".data \"" + "x".repeat(257) + "\"").error());
        assertTrue(Assembler.assemble("nop\n".repeat(2048)).ok());
        assertEquals("full:", Assembler.assemble("nop\n".repeat(2049)).error());
        assertTrue(Assembler.assemble("nop\n".repeat(1920) + ".data 1").ok());
        assertEquals("full:", Assembler.assemble("nop\n".repeat(1921) + ".data 1").error());
    }
}
