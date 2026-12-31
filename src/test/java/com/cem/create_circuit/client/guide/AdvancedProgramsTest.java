package com.cem.create_circuit.client.guide;

import com.cem.create_circuit.logic.Assembler;
import com.cem.create_circuit.logic.Compiler;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.Draft;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.Part;
import com.cem.create_circuit.logic.Sim;
import com.cem.create_circuit.logic.wrench.Library;
import com.cem.create_circuit.logic.wrench.Wrench;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static com.cem.create_circuit.client.guide.AdvancedFactsTest.all;
import static com.cem.create_circuit.client.guide.AdvancedFactsTest.cells;
import static com.cem.create_circuit.client.guide.AdvancedFactsTest.press;
import static com.cem.create_circuit.client.guide.AdvancedFactsTest.shown;
import static com.cem.create_circuit.client.guide.AdvancedFactsTest.sim;
import static com.cem.create_circuit.client.guide.AdvancedFactsTest.table;
import static com.cem.create_circuit.client.guide.AdvancedFactsTest.ticks;
import static com.cem.create_circuit.client.guide.AdvancedFactsTest.topic;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The programs that are printed in the handbook do what stands beside them. */
final class AdvancedProgramsTest {

    /** The program on a page that contains {@code part}. */
    private static String code(String id, String part) {
        return topic(id).elements.stream().filter(GuidePage.CodeBlock.class::isInstance)
                .map(e -> String.join("\n", ((GuidePage.CodeBlock) e).lines())).filter(c -> c.contains(part)).findFirst().orElseThrow();
    }

    /** A processor with a program, two dials, a text screen and a pixel screen. */
    private static final class Bench {
        final Sim sim;
        final Sim.Cell mcu, term, pixels, in0, in1, rst, run;

        Bench(boolean wrench, String source) {
            Part cpu;
            Draft d = new Draft("test", 1, Examples.SOURCE);
            cpu = d.add("mcu", 14, 6);
            if (wrench) {
                Wrench.Result r = Wrench.compile(source);
                assertTrue(r.ok(), r.errorLine() + ": " + r.error() + "\n" + source);
                cpu.text(Wrench.HEADER + source).data(r.code());
            } else {
                Assembler.Result r = Assembler.assemble(source);
                assertTrue(r.ok(), r.errorLine() + ": " + r.error() + "\n" + source);
                cpu.text(source).data(r.code());
            }
            Part a = d.add("dial", 2, 6), b = d.add("dial", 2, 12), reset = d.add("switch", 2, 18), go = d.add("switch", 2, 24);
            Part text = d.add("terminal", 36, 4);
            Part dots = d.add("pixels", 36, 22);
            d.wire(a, "Y", cpu, "IN0").wire(b, "Y", cpu, "IN1").wire(reset, "Y", cpu, "RST").wire(go, "Y", cpu, "RUN");
            d.wire(cpu, "OUT2", text, "D").wire(cpu, "STB", text, "WR");
            d.wire(cpu, "OUT0", dots, "X").wire(cpu, "OUT1", dots, "Y").wire(cpu, "STB", dots, "WR");
            sim = sim(d.design);
            mcu = cells(sim, "mcu").getFirst();
            term = cells(sim, "terminal").getFirst();
            pixels = cells(sim, "pixels").getFirst();
            in0 = cells(sim, "dial").get(0);
            in1 = cells(sim, "dial").get(1);
            rst = cells(sim, "switch").get(0);
            run = cells(sim, "switch").get(1);
            use(run);
        }

        void use(Sim.Cell c) {
            sim.use(c, 1);
            sim.settle();
        }

        Bench in(int a, int b) {
            sim.set(in0, a);
            sim.set(in1, b);
            sim.settle();
            return this;
        }

        Bench tick(int n) {
            ticks(sim, n);
            return this;
        }

        int out(int port) {
            return mcu.out(port);
        }

        List<String> text() {
            return Sim.lines(term.memory());
        }

        /** Every value of OUT0 and for how many ticks it stood there. */
        String history(int ticks) {
            List<String> h = new ArrayList<>();
            int last = -1, count = 0;
            for (int i = 0; i < ticks; i++) {
                sim.tick();
                if (out(0) != last && last >= 0) {
                    h.add(last + "x" + count);
                    count = 0;
                }
                last = out(0);
                count++;
            }
            return String.join(" ", h);
        }
    }

    private static Bench wrench(String source) {
        return new Bench(true, source);
    }

    private static Bench asm(String source) {
        return new Bench(false, source);
    }

    // ---- all listings

    /** Bytes for a ROM, a program for another mod and the list of words. */
    private static final Set<String> NO_PROGRAM = Set.of("rom", "control_unit", "cu_cpu", "data_in");

    @Test
    void everyListingIsAProgram() throws IOException {
        Set<String> bad = new TreeSet<>();
        int seen = 0;
        for (Topic t : all()) {
            for (GuidePage.Element e : t.elements) {
                if (e instanceof GuidePage.CodeBlock c && !NO_PROGRAM.contains(t.id)) {
                    String source = String.join("\n", c.lines());
                    seen++;
                    boolean wrench = Wrench.compile(t.id.equals("wr_libraries") ? complete(source) : source).ok(), assembly = Assembler.assemble(source).ok();
                    if (t.id.startsWith("wr_") ? !wrench : t.id.startsWith("asm_") ? !assembly : !wrench && !assembly) {
                        bad.add(t.id + ":\n" + source);
                    }
                }
            }
        }
        assertEquals(Set.of(), bad);
        assertTrue(seen > 25, "only " + seen + " listings");
    }

    // ---- Wrench

    @Test
    void namesAndNumbers() {
        Bench b = wrench(code("wr_values", "x = x + 1"));
        b.tick(1);
        assertEquals(6, b.out(0));
        b = wrench(code("wr_values", "output 1 = input 1")).in(9, 200).tick(1);
        assertEquals("9 200", b.out(0) + " " + b.out(1));
        b = wrench(code("wr_values", "(2 + 3)")).tick(1);
        assertEquals("14 20", b.out(0) + " " + b.out(1));
        // four ways to write a number, no matter how the name is written
        for (List<String> r : topic("wr_values").elements.stream().filter(GuidePage.Table.class::isInstance).map(GuidePage.Table.class::cast)
                .filter(t -> t.rows().stream().anyMatch(x -> x.getLast().endsWith("num.hex"))).findFirst().orElseThrow().rows()) {
            assertEquals(65, wrench("Level = " + r.getFirst() + "\noutput 0 = level").tick(1).out(0), r.toString());
        }
        Map<String, java.util.function.IntBinaryOperator> signs = Map.of("<", (x, y) -> x < y ? 1 : 0, "<=", (x, y) -> x <= y ? 1 : 0, ">", (x, y) -> x > y ? 1 : 0,
                ">=", (x, y) -> x >= y ? 1 : 0, "==", (x, y) -> x == y ? 1 : 0, "=", (x, y) -> x == y ? 1 : 0, "!=", (x, y) -> x != y ? 1 : 0,
                "+", (x, y) -> x + y & 255, "-", (x, y) -> x - y & 255, "*", (x, y) -> x * y & 255);
        for (var s : signs.entrySet()) {
            Bench p = wrench("forever\n  output 0 = input 0 " + s.getKey() + " input 1\nend");
            for (int[] v : new int[][]{{1, 2}, {2, 1}, {7, 7}, {255, 0}, {0, 255}, {200, 100}}) {
                assertEquals(s.getValue().applyAsInt(v[0], v[1]), p.in(v[0], v[1]).tick(2).out(0), v[0] + s.getKey() + v[1]);
            }
        }
        // first * / mod, then + -, then comparing, then not, then and, last or
        assertEquals(1, wrench("output 0 = 1 or 0 and 0").tick(1).out(0));
        assertEquals(0, wrench("output 0 = not 1 or 0 and 1").tick(1).out(0));
        assertEquals(1, wrench("output 0 = not 3 > 4 and 2 + 2 * 3 == 8").tick(1).out(0));
        assertFalse(Wrench.compile("x = 2\noutput 0 = 1 < x < 5").ok());
    }

    @Test
    void decidingAndRepeating() {
        for (int[] v : new int[][]{{0, 1}, {19, 1}, {20, 2}, {49, 2}, {50, 3}, {255, 3}}) {
            assertEquals(v[1], wrench(code("wr_flow", "else if x < 50")).in(v[0], 0).tick(1).out(0), "input " + v[0]);
        }
        assertEquals(128, wrench(code("wr_flow", "while x < 100")).tick(2).out(0));
        assertEquals("1x5 2x5 4x5 8x5 16x5 32x5 64x5 128x5 1x5", wrench(code("wr_flow", "repeat 8 times")).history(46));
        assertEquals("10x20 8x20 6x20 4x20 2x20", wrench(code("wr_flow", "down to 0")).history(400));
        assertEquals(4, wrench(code("wr_flow", "break")).tick(2).out(0));
        assertEquals("1x40 2x10", wrench(code("wr_flow", "wait 2 seconds")).history(300));
        // both ends belong to it, and it never starts over
        assertEquals(0, wrench("n = 0\nfor i = 0 to 255\n  n = n + 1\nend\noutput 0 = n").tick(100).out(0));
        assertEquals("3x1 2x1 1x1", wrench("for i = 3 down to 0\n  output 0 = i\n  wait\nend").history(50), "wait alone is one tick");
        assertEquals(20, wrench("output 0 = 1\nwait 255 seconds\noutput 0 = 20").tick(255 * 20 + 1).out(0));
        assertEquals(1, wrench("output 0 = 1\nwait 255 seconds\noutput 0 = 20").tick(255 * 20).out(0));
        // the board: one lamp wanders
        Sim s = sim("wr_flow", 0);
        for (int i = 0; i < 80; i++) {
            s.tick();
            int lit = i / 5 % 8;
            assertEquals(IntStream.range(0, 8).mapToObj(k -> k == lit ? "1" : "0").collect(Collectors.joining(" ")), shown(s, "led"), "tick " + i);
        }
    }

    @Test
    void textKeysAndChance() {
        List<String> text = wrench("n = 42\nprint \"N = \", n, line\nprint letter 65, line").tick(1).text();
        assertEquals("N = 42/A", text.get(0) + "/" + text.get(1));
        Bench b = wrench(code("wr_io", "print letter 12")).tick(3);
        assertEquals("NEW", b.text().get(0));
        assertEquals("", b.text().get(1));

        Sim type = sim("wr_io", 0);
        "Hey!".chars().forEach(type::type);
        ticks(type, 10);
        assertEquals("Hey!", Sim.lines(cells(type, "terminal").getFirst().memory()).getFirst());
        assertEquals("" + (int) '!', shown(type, "probe"));

        Bench dice = wrench(code("wr_io", "dice = random"));
        Set<Integer> thrown = new TreeSet<>();
        List<Integer> first = new ArrayList<>(), second = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            thrown.add(dice.tick(i == 0 ? 1 : 20).out(0));
            first.add(dice.out(0));
        }
        assertEquals(Set.of(1, 2, 3, 4, 5, 6), thrown);
        dice.use(dice.rst);
        dice.tick(1).use(dice.rst);
        for (int i = 0; i < 100; i++) {
            second.add(dice.tick(i == 0 ? 1 : 20).out(0));
        }
        assertEquals(first, second, "after a restart the same numbers come");
    }

    @Test
    void ownCommandsAndLists() {
        assertEquals("1x5 0x5 1x20 0x20 1x5 0x5", wrench(code("wr_own", "define blink")).history(62));
        assertEquals(12, wrench(code("wr_own", "bigger(7, 12)")).tick(1).out(0));
        assertEquals(12, wrench(code("wr_own", "bigger(7, 12)").replace("7, 12", "12, 7")).tick(1).out(0));
        assertEquals(25, wrench(code("wr_own", "list a 8")).tick(5).out(0));
        assertEquals(0, wrench("list a 3\nn = 7\na[n] = 9\noutput 0 = a[n]").tick(1).out(0), "beyond the end");
        assertEquals(5, wrench("x = 1\nchange\noutput 0 = x\n\ndefine change\n  x = 5\nend").tick(1).out(0), "names are shared");
        assertEquals(1, wrench("a = 1\nother 5\noutput 0 = a\n\ndefine other a\n  output 1 = a\nend").tick(1).out(0), "what it takes is its own");
        assertFalse(Wrench.compile("again\n\ndefine again\n  again\nend").ok());
        assertFalse(Wrench.compile("table t = 1, 2\nt[0] = 5").ok());
        assertFalse(Wrench.compile("forever\n  list a 3\nend").ok());

        Sim s = sim("wr_own", 0);
        Set<Integer> seen = new TreeSet<>();
        for (int i = 0; i < 60; i++) {
            press(s, "GO");
            ticks(s, 25);
            int n = cells(s, "probe").getFirst().in(0);
            seen.add(n);
            assertEquals(IntStream.range(0, 6).mapToObj(k -> k < n ? "1" : "0").collect(Collectors.joining(" ")), shown(s, "led"), "as many lamps as the throw");
        }
        assertEquals(Set.of(1, 2, 3, 4, 5, 6), seen);
    }

    /** The program with the libraries that stand beside it in the book or in the folder with our bolts. */
    private static String complete(String program) throws IOException {
        return Library.join(program, List.of(new Library("counter", "", AdvancedComputer.LIBRARY),
                new Library("xserio/math", "1.0", Files.readString(Path.of("bolts/xserio/math/1.0.wrench")).replace("\r", ""))));
    }

    @Test
    void librariesWork() throws IOException {
        assertTrue(Library.check(AdvancedComputer.LIBRARY).ok());
        assertEquals(100, wrench(complete(code("wr_libraries", "import \"counter\""))).tick(1).out(0));
        assertEquals(100, wrench(complete(code("wr_libraries", "import \"counter\""))).tick(90).out(0));
        assertEquals(14, wrench(complete(code("wr_libraries", "m.root"))).tick(20).out(0));
    }

    @Test
    void mistakesAreFound() {
        Map<String, String> reasons = Map.of("x = 300", "300", "x = y", "y");
        for (List<String> r : table("wr_errors", "code")) {
            String program = (r.get(0).startsWith("a[") ? "list a 3\n" : "") + r.get(0);
            Wrench.Result bad = Wrench.compile(program);
            assertFalse(bad.ok(), program);
            assertEquals(r.get(0).equals("forever") ? 1 : program.split("\n").length, bad.errorLine(), program);
            assertTrue(bad.error().contains(reasons.getOrDefault(r.get(0), ":")), bad.error());
        }
        // and the advice beside them helps
        for (String good : List.of("x = 255", "y = 0\nx = y", "output 2 = 1", "wait 5 ticks", "list a 3\na[2] = 1", "x = 'A'", "forever\nend", "print \"A\"", "k = 1")) {
            assertTrue(Wrench.compile(good).ok(), good);
        }
        assertEquals(4, wrench("output 0 = 5 + 255").tick(1).out(0));
        String words = code("wr_errors", "forever repeat").replace("#", "");
        for (String word : words.trim().split("\\s+")) {
            assertFalse(Wrench.compile(word + " = 1").ok(), word + " is no name");
        }
        for (String word : List.of("big", "import", "list", "table", "for", "break", "return")) {
            assertTrue(Wrench.compile(word + " = 1\noutput 0 = " + word).ok(), word + " may be a name");
        }
    }

    private static String nested(int depth, String inside) {
        return "output 0 = 1\n" + "if 1 == 1\n".repeat(depth) + inside + "\n" + "end\n".repeat(depth);
    }

    /** Commands that call each other; the last one also writes, and that needs a place on the pile as well. */
    private static String calls(int depth) {
        StringBuilder b = new StringBuilder("c1\n");
        for (int i = 1; i <= depth; i++) {
            b.append("define c").append(i).append("\n  ").append(i < depth ? "c" + (i + 1) : "output 0 = 7\n  print \"HI\"").append("\nend\n");
        }
        return b.toString();
    }

    private static boolean ok(String source) {
        return Wrench.compile(source).ok();
    }

    @Test
    void theLimitsAreExact() {
        Map<String, Integer> limit = table("wr_errors", "value").stream()
                .collect(Collectors.toMap(r -> r.get(1).substring(r.get(1).lastIndexOf('.') + 1), r -> Integer.parseInt(r.get(0).replace("0..", ""))));
        assertEquals(255, limit.get("num"));
        assertTrue(ok("x = 255"));
        assertFalse(ok("x = 256"));
        int calls = limit.get("calls"), nest = limit.get("nest"), names = limit.get("names"), text = limit.get("text"), list = limit.get("list"), steps = limit.get("steps");
        assertEquals(7, wrench(calls(calls)).tick(2).out(0));
        assertFalse(ok(calls(calls + 1)));
        assertTrue(ok(nested(nest, "stop")));
        assertFalse(ok(nested(nest + 1, "stop")));
        assertEquals(2, wrench(nested(nest, "output 0 = 2")).tick(2).out(0));
        assertTrue(ok("list a " + list));
        assertFalse(ok("list a " + (list + 1)));
        assertTrue(ok("list a 200\nlist b " + (names - 200)));
        assertFalse(ok("list a 200\nlist b " + (names - 199)));
        assertTrue(ok("print \"" + "x".repeat(text - 1) + "\""), "one more than its letters");
        assertFalse(ok("print \"" + "x".repeat(text) + "\""));
        assertEquals(Wrench.MAX_STEPS, steps);
        assertFalse(ok("x = 5\n".repeat(steps)));
        assertEquals((int) limit.get("size"), Design.MAX_TEXT);
        assertTrue(Design.storable("x".repeat(limit.get("size"))));
        assertFalse(Design.storable("x".repeat(limit.get("size") + 1)));
        // the processor itself: 2048 orders, 1920 with fixed data
        assertTrue(Assembler.assemble("nop\n".repeat(2048)).ok());
        assertFalse(Assembler.assemble("nop\n".repeat(2049)).ok());
        assertTrue(Assembler.assemble("nop\n".repeat(1920) + ".data 1").ok());
        assertFalse(Assembler.assemble("nop\n".repeat(1921) + ".data 1").ok());
    }

    // ---- assembly

    /** Result, Z and C of one order on r0 and r1. */
    private static String does(String order, int r, int s, int carry) {
        Bench b = asm("mov r2, " + (carry == 1 ? 255 : 0) + "\nmov r0, " + r + "\nmov r1, " + s + "\nadd r2, 1\n" + order
                + "\nout 0, r0\njz z\nback: jc c\nhlt\nz: mov r5, 1\nout 1, r5\nmov r6, 1\njc zc\nhlt\nzc: mov r5, 3\nout 1, r5\nhlt\nc: mov r5, 2\nout 1, r5\nhlt").tick(2);
        return b.out(0) + " " + (b.out(1) & 1) + " " + b.out(1) / 2;
    }

    @Test
    void ordersCalculateAsTheTablesSay() {
        assertEquals("15 0 0", does("add r0, 5", 10, 0, 0));
        assertEquals("4 0 1", does("add r0, r1", 250, 10, 0));
        assertEquals("0 1 1", does("add r0, r1", 250, 6, 0));
        assertEquals("9 0 0", does("adc r0, r1", 5, 3, 1));
        assertEquals("8 0 0", does("adc r0, r1", 5, 3, 0));
        assertEquals("254 0 1", does("sub r0, 5", 3, 0, 0));
        assertEquals("3 0 1", does("cmp r0, 5", 3, 0, 0));
        assertEquals("5 1 0", does("cmp r0, r1", 5, 5, 0));
        assertEquals("44 0 1", does("mul r0, r1", 30, 10, 0));
        assertEquals("2 0 0", does("div r0, r1", 20, 7, 1));
        assertEquals("255 0 1", does("div r0, r1", 20, 0, 0));
        assertEquals("6 0 0", does("mod r0, r1", 20, 7, 1));
        assertEquals("20 0 1", does("mod r0, r1", 20, 0, 0));
        assertEquals("0 1 1", does("inc r0", 255, 0, 0));
        assertEquals("255 0 1", does("dec r0", 0, 0, 0));
        assertEquals("0 1 0", does("dec r0", 1, 0, 0));
        assertEquals("4 0 0", does("and r0, 5", 12, 0, 1));
        assertEquals("13 0 0", does("or r0, 5", 12, 0, 1));
        assertEquals("9 0 0", does("xor r0, 5", 12, 0, 1));
        assertEquals("243 0 0", does("not r0", 12, 0, 1));
        assertEquals("144 0 1", does("shl r0", 200, 0, 0));
        assertEquals("17 0 1", does("shr r0", 35, 0, 0));
        // these leave the flags alone; add r2, 1 before them set Z and C
        for (String order : List.of("mov r0, 5", "mov r0, r1", "ld r0, [9]", "st [9], r0", "ld r0, [r1]", "st [r1], r0", "in r0, 1", "out 2, r0", "wait 1", "nop")) {
            assertTrue(does(order, 1, 1, 1).endsWith(" 1 1"), order);
        }
        // whether a label may be reached both ways
        for (int[] v : new int[][]{{3, 5}, {5, 5}, {7, 5}}) {
            for (var j : Map.of("je", v[0] == v[1], "jne", v[0] != v[1], "jb", v[0] < v[1], "jae", v[0] >= v[1]).entrySet()) {
                assertEquals(j.getValue() ? 1 : 0, asm("mov r0, " + v[0] + "\ncmp r0, " + v[1] + "\n" + j.getKey() + " yes\nhlt\nyes: mov r1, 1\nout 0, r1\nhlt").tick(1).out(0),
                        j.getKey() + " " + v[0] + " " + v[1]);
            }
        }
        for (String bad : List.of("mul r0, 5", "adc r0, 5", "div r0, 5", "mod r0, 5")) {
            assertFalse(Assembler.assemble(bad).ok(), bad);
        }
        assertEquals(77, asm("mov r0, 77\nst [9], r0\nmov r0, 0\nmov r1, 9\nld r0, [r1]\nout 0, r0\nhlt").tick(1).out(0));
        assertEquals(1, asm("mov r0, 1\nout 0, r0\nret\nmov r0, 2\nout 0, r0").tick(5).out(0), "ret without a call halts");
        assertEquals("1x20 2x1", asm("mov r0, 1\nout 0, r0\nwait 20\nmov r0, 2\nout 0, r0\nwait 0\nmov r0, 3\nout 0, r0\nhlt").history(30), "0 counts as 1");
    }

    @Test
    void assemblyListings() {
        Bench b = asm(code("asm_ops", "adc r1, r3")).tick(1);
        assertEquals("44 1", b.out(0) + " " + b.out(1));
        b = asm(code("asm_jump", "dec  r0"));
        assertEquals("3x20 2x20 1x20", b.history(200));
        assertEquals(0, b.out(0));
        b = asm(code("asm_jump", "mov  r1, 90"));
        for (int v : new int[]{0, 89, 90, 91, 255}) {
            assertEquals(v > 90 ? 1 : 0, b.in(v, 0).tick(2).out(0), "above 90: " + v);
        }
        b = asm(code("asm_jump", ".data 0, 10, 50, 200"));
        for (int v = 0; v < 9; v++) {
            assertEquals(new int[]{0, 10, 50, 200}[v % 4], b.in(v, 0).tick(2).out(0), "speed " + v);
        }
        assertEquals("HELLO", asm(code("asm_jump", "HELLO")).tick(5).text().getFirst());
        Sim hello = sim("asm_jump", 0);
        ticks(hello, 5);
        assertEquals("HELLO", Sim.lines(cells(hello, "terminal").getFirst().memory()).getFirst());
    }

    @Test
    void ordersInBytes() {
        for (String line : code("mcu_hex", "mov r1, 5").split("\n")) {
            String[] half = line.split(";");
            assertArrayEquals(Assembler.hex(half[1]).code(), Assembler.assemble(half[0]).code(), line);
        }
        assertArrayEquals(Assembler.hex("1E 10 90 F0").code(), Assembler.hex("1E1090F0").code());
        assertArrayEquals(new byte[]{0x48, 0x49}, Assembler.hex("\"HI\" ; a note").code());
        // what the ROM page says
        assertArrayEquals(new byte[]{10}, Assembler.hex("A").code());
        assertArrayEquals(new byte[]{10, 0x1B, 0x2C}, Assembler.hex("0A1B2C").code());
        assertArrayEquals(new byte[]{0x23}, Assembler.hex("123").code());
        assertFalse(Assembler.hex("0x0A").ok());
        assertTrue(Assembler.hex("00 ".repeat(4096)).ok());
        assertFalse(Assembler.hex("00 ".repeat(4097)).ok());
        // every order in the tables, and its kind
        Map<String, int[]> kinds = Map.of("hlt", new int[]{0, 0}, "adc r0, r1", new int[]{1, 1}, "mov r0, 5", new int[]{2, 8}, "cmp r0, 5", new int[]{2, 8}, "lpm r0, [r1]", new int[]{9, 13},
                "wait 5", new int[]{14, 16}, "jmp 0", new int[]{17, 22}, "call 0", new int[]{17, 22}, "putc r0", new int[]{23, 28}, "pact r0", new int[]{23, 28});
        kinds.forEach((order, range) -> {
            int kind = (Assembler.assemble(order).code()[0] & 255) >> 3;
            assertTrue(kind >= range[0] && kind <= range[1], order + " is of kind " + kind);
        });
    }

    // ---- speed

    private static int steps(String source) {
        Wrench.Result r = Wrench.compile(source);
        assertTrue(r.ok(), source + r.error());
        return r.steps();
    }

    @Test
    void whatALineCosts() {
        String two = "x = 1\nx = 2\n";
        for (List<String> r : table("mcu_speed", "Wrench")) {
            String line = r.get(0);
            String after = line.startsWith("if") ? line + "\nend\n" : line + "\n";
            assertEquals(Integer.parseInt(r.get(1)), steps(two + after + "x = 9\n") - steps(two + "x = 9\n"), line);
        }
        for (List<String> r : table("mcu_speed", "set")) {
            assertEquals(20 * number(r.get(0)), number(r.get(1)), r.toString());
        }
        Bench b = wrench("x = 0\nforever\n  x = x + 1\n  output 0 = x\nend");
        int before = b.tick(1).out(0);
        assertEquals(16, (b.tick(10).out(0) - before & 255) / 10.0, 1);
    }

    private static double number(String s) {
        return Double.parseDouble(s.replaceAll("[^0-9.]", ""));
    }

    @Test
    void resetPauseAndTheOrderOfATick() {
        Bench b = wrench("n = 7\noutput 0 = n\nforever\n  wait 1 tick\n  n = n + 1\n  output 0 = n\nend").tick(4);
        assertEquals(10, b.out(0));
        b.use(b.rst);
        assertEquals(10, b.tick(5).out(0), "the pins keep their numbers");
        b.use(b.rst);
        assertEquals(7, b.tick(1).out(0));
        b.use(b.run);
        assertEquals(7, b.tick(9).out(0), "paused");
        b.use(b.run);
        assertEquals(8, b.tick(1).out(0));
        // several strokes in one tick all arrive
        assertEquals("ABCDEF", wrench("for i = 0 to 5\n  print letter 'A' + i\nend").tick(1).text().getFirst());
        // the program sees what the world and the clocks did in the same tick
        assertEquals(33, wrench("forever\n  output 0 = input 0\nend").in(33, 0).tick(1).out(0));
    }

    // ---- power

    @Test
    void chargingAndTheSlider() {
        Bench b = wrench(code("mcu_power", "power off"));
        int[][] levels = {{50, -1}, {19, 0}, {40, -1}, {60, -1}, {61, 1}, {20, -1}};
        b.sim.setPowerTelemetry(0, levels[0][0], 0);
        for (int[] l : levels) {
            b.sim.setPowerTelemetry(0, l[0], 0);
            b.tick(20);
            assertEquals(l[1], b.sim.consumePowerAction(), "battery at " + l[0]);
            assertEquals(l[0], b.out(0));
        }
        Bench slider = asm(code("mcu_power", "pact r0"));
        for (int v : new int[]{0, 1, 128, 255}) {
            slider.in(v, 0).tick(2);
            assertEquals(v, slider.sim.consumePowerAction());
        }
        Bench read = wrench("forever\n  output 0 = volts\n  output 1 = watts\nend");
        assertEquals("0 0", read.tick(1).out(0) + " " + read.out(1), "no neighbours in the book");
        read.sim.setPowerTelemetry(230, 50, 12);
        assertEquals("230 12", read.tick(1).out(0) + " " + read.out(1));
    }

    // ---- the three programs

    @Test
    void tankCounterAndDot() {
        Bench tank = wrench(code("prog_tank", "low = 30"));
        String pump = "";
        for (int level : new int[]{50, 30, 29, 30, 79, 80, 79, 30, 29}) {
            pump += tank.in(level, 0).tick(6).out(0);
            assertEquals(level, tank.out(1));
        }
        assertEquals("001110001", pump);

        Bench counter = asm(code("prog_counter", "ZERO"));
        for (int n : new int[]{0, 1, 2, 3}) {
            assertEquals("00" + n, counter.tick(n == 0 ? 1 : 20).text().getFirst());
        }
        assertEquals("137", counter.tick(20 * 134).text().getFirst());
        assertEquals("000", counter.tick(20 * 119).text().getFirst(), "after 255");
        Bench easy = wrench(code("prog_counter", "print letter 12, n")).tick(1 + 20 * 12);
        assertEquals("12", easy.text().getFirst(), "without zeros in front");
        Sim board = sim("prog_counter", 0);
        ticks(board, 41);
        assertEquals("002", Sim.lines(cells(board, "terminal").getFirst().memory()).getFirst());

        Sim dot = sim("prog_dot", 0);
        for (int i = 0; i < 300; i++) {
            dot.tick();
            int x = i % 126 < 64 ? i % 126 : 126 - i % 126;
            assertEquals(Set.of(x + ",32"), dots(cells(dot, "pixels").getFirst()), "tick " + i);
        }
    }

    // ---- screens and keys

    private static Set<String> dots(Sim.Cell pixels) {
        Set<String> lit = new TreeSet<>();
        for (int y = 0; y < Sim.PIXELS; y++) {
            for (int x = 0; x < Sim.PIXELS; x++) {
                int i = y * Sim.PIXELS + x;
                if ((pixels.memory()[i >> 3] >> (i & 7) & 1) != 0) {
                    lit.add(x + "," + y);
                }
            }
        }
        return lit;
    }

    private static List<String> typed(int... codes) {
        Draft d = new Draft("test", 1, Examples.SOURCE);
        Part dial = d.add("dial", 2, 6).label("D"), wr = d.add("button", 2, 12).label("WR").param(1), term = d.add("terminal", 24, 6);
        d.wire(dial, "Y", term, "D").wire(wr, "Y", term, "WR");
        Sim s = sim(d.design);
        for (int c : codes) {
            s.set(cells(s, "dial").getFirst(), c);
            s.settle();
            press(s, "WR");
            ticks(s, 2);
        }
        return Sim.lines(cells(s, "terminal").getFirst().memory());
    }

    private static int[] letters(String before, int... after) {
        return IntStream.concat(before.chars(), IntStream.of(after)).toArray();
    }

    @Test
    void theTextScreen() {
        assertEquals(12, typed().size());
        assertEquals("AC", typed('A', 'B', 8, 'C').getFirst(), "back by one");
        assertEquals("AB", typed('A', 0, 'B').getFirst(), "nothing");
        assertEquals("A B", typed('A', 9, 'B').getFirst());
        assertEquals("A/B", String.join("/", typed('A', 10, 'B').subList(0, 2)));
        assertEquals("A//B", String.join("/", typed('A', 13, 10, 'B').subList(0, 3)), "both make two");
        assertEquals("B", typed('A', 10, 'A', 12, 'B').getFirst());
        assertEquals("", typed('A', 10, 'A', 12, 'B').get(1));
        assertEquals("\u00E7", typed(0xE7).getFirst());
        String full = "x".repeat(32);
        assertEquals(full + "/y", String.join("/", typed(letters(full, 'y')).subList(0, 2)));
        assertEquals(full + "//y", String.join("/", typed(letters(full, 10, 'y')).subList(0, 3)), "an empty line appears");
        assertEquals("x".repeat(31) + "z", typed(letters(full + "y", 8, 8, 'z')).getFirst(), "to the end of the line above");
        List<String> scrolled = typed(letters("0\n1\n2\n3\n4\n5\n6\n7\n8\n9\na\n" + "b".repeat(32), 'c'));
        assertEquals("1", scrolled.getFirst());
        assertEquals("b".repeat(32) + "/c", String.join("/", scrolled.subList(10, 12)));

        Sim s = sim("terminal", 0);
        assertEquals("", Sim.lines(cells(s, "terminal").getFirst().memory()).getFirst());
        press(s, "WR");
        assertEquals("A", Sim.lines(cells(s, "terminal").getFirst().memory()).getFirst());
        press(s, "CLR");
        assertEquals("", Sim.lines(cells(s, "terminal").getFirst().memory()).getFirst());
        Sim rom = sim("terminal", 1);
        Set<String> seen = new java.util.LinkedHashSet<>();
        for (int i = 0; i < 400; i++) {
            rom.tick();
            seen.add(Sim.lines(cells(rom, "terminal").getFirst().memory()).getFirst());
        }
        assertEquals(List.of("", "H", "HE", "HEL", "HELL", "HELLO"), List.copyOf(seen));
    }

    @Test
    void thePixelScreen() {
        Map<String, String> places = Map.of("w.tl", "0,0", "w.tr", "63,0", "w.bl", "0,63", "w.br", "63,63", "w.mid", "32,32", "w.over", "0,0", "w.far", "8,0");
        for (List<String> r : table("pixels", "X, Y")) {
            Sim s = sim("pixels", 0);
            s.set(cells(s, "dial").get(0), Integer.parseInt(r.get(0).split(", ")[0]));
            s.set(cells(s, "dial").get(1), Integer.parseInt(r.get(0).split(", ")[1]));
            s.use(cells(s, "switch").getFirst(), 1);
            s.settle();
            assertEquals(Set.of(), dots(cells(s, "pixels").getFirst()), "nothing without WR");
            press(s, "WR");
            assertEquals(Set.of(places.get(r.get(1).substring(r.get(1).indexOf("w.")))), dots(cells(s, "pixels").getFirst()), r.toString());
        }
        Sim line = sim("pixels", 1);
        int most = 0, least = 64;
        for (int i = 0; i < 128 * 2 * 3; i++) {
            line.tick();
            Set<String> lit = dots(cells(line, "pixels").getFirst());
            assertTrue(lit.stream().allMatch(p -> p.split(",")[0].equals(p.split(",")[1])), "only the slope");
            most = Math.max(most, lit.size());
            least = i > 200 ? Math.min(least, lit.size()) : least;
        }
        assertEquals("64 0", most + " " + least, "one round draws, the next one wipes");

        Set<String> frame = new TreeSet<>();
        for (int i = 10; i <= 50; i++) {
            frame.addAll(List.of(i + ",10", i + ",50", "10," + i, "50," + i));
        }
        assertEquals(frame, dots(wrench(code("pixels", "for y = 10 to 50")).tick(100).pixels));
    }

    @Test
    void theKeyboard() {
        Sim s = sim("keyboard", 0);
        s.type('H');
        s.type('I');
        for (List<String> r : table("keyboard", "tick")) {
            s.tick();
            assertEquals(r.get(1) + " " + r.get(2), shown(s, "probe") + " " + shown(s, "led"), r.toString());
        }
        for (int i = 0; i < 40; i++) {
            s.type(65 + i);
        }
        int strokes = 0;
        for (int i = 0; i < 200; i++) {
            s.tick();
            strokes += cells(s, "led").getFirst().in(0);
        }
        assertEquals(32, strokes, "more than 32 are lost");
        assertEquals("" + (65 + 31), shown(s, "probe"));
        for (List<String> r : topic("keyboard").elements.stream().filter(GuidePage.Table.class::isInstance).map(GuidePage.Table.class::cast)
                .filter(t -> t.headers().getLast().equals("A - Z")).findFirst().orElseThrow().rows()) {
            int from = Integer.parseInt(r.get(0).split(" - ")[0]), to = Integer.parseInt(r.get(0).split(" - ")[1]);
            assertEquals(IntStream.rangeClosed(from, to).mapToObj(c -> "" + (char) c).collect(Collectors.joining(" ")), r.get(1));
        }

        Sim lock = sim("keyboard", 1);
        String lamp = "";
        for (char c : "BAAaCA".toCharArray()) {
            lock.type(c);
            ticks(lock, 3);
            lamp += shown(lock, "led");
        }
        assertEquals("010001", lamp, "only A switches it");
    }

    // ---- the control unit

    @Test
    void ordersByHand() {
        Sim s = sim("control_unit", 1);
        String[] names = {"RWE", "MWE", "PCLD", "IMM", "OUT"};
        Map<Integer, Set<String>> lit = Map.of(0x1E, Set.of("RWE", "IMM"), 0x23, Set.of("RWE"), 0x30, Set.of("MWE"), 0x90, Set.of("OUT"), 0x40, Set.of("PCLD"));
        int[] rom = {0x1E, 0x23, 0x30, 0x90, 0x40};
        for (int i = 0; i < 11; i++) {
            assertEquals(i % 5 + " " + rom[i % 5], shown(s, "probe") + " " + shown(s, "hex"));
            List<Sim.Cell> lamps = cells(s, "led");
            assertEquals(new TreeSet<>(lit.get(rom[i % 5])), IntStream.range(0, 5).filter(k -> lamps.get(k).in(0) != 0).mapToObj(k -> names[k]).collect(Collectors.toCollection(TreeSet::new)));
            press(s, "CLK");
            ticks(s, 5);
        }
    }

    /** Lets the ready processor run; every number that it shows, and the tick in which it halts. */
    private static String processor(Design d) {
        Sim s = new Sim(Compiler.compile(d, Examples.SOURCE));
        s.settle();
        Sim.Cell shown = cells(s, "hex").getFirst(), halt = cells(s, "led").stream().filter(c -> c.part().label.equals("HLT")).findFirst().orElseThrow();
        List<String> seen = new ArrayList<>();
        for (int t = 1; t < 400; t++) {
            s.tick();
            String v = "" + shown.in(0);
            if (seen.isEmpty() || !seen.getLast().equals(v)) {
                seen.add(v);
            }
            if (halt.in(0) != 0) {
                int last = shown.in(0);
                ticks(s, 100);
                assertEquals(last, shown.in(0), "it stays");
                return String.join(" ", seen) + " halt " + t;
            }
        }
        return String.join(" ", seen);
    }

    @Test
    void theReadyProcessor() {
        assertEquals("0 15 halt 14", processor(Examples.get("modular_cpu")));
        List<String> lines = topic("cu_cpu").elements.stream().filter(GuidePage.CodeBlock.class::isInstance).map(e -> ((GuidePage.CodeBlock) e).lines()).findFirst().orElseThrow();
        Design d = Examples.get("modular_cpu").copy();
        for (Part p : d.parts) {
            if (p.type.equals("rom")) {
                p.data = Assembler.hex(lines.get(p.label.equals("OP") ? 1 : 3)).code();
            }
        }
        assertTrue(processor(d).startsWith("0 3 2 1 halt"), processor(d));
        // the bytes and the explanation of each line are the same
        List<List<String>> steps = topic("cu_cpu").elements.stream().filter(GuidePage.Table.class::isInstance).map(GuidePage.Table.class::cast)
                .filter(t -> t.headers().getFirst().equals("PC")).toList().getLast().rows();
        assertEquals(lines.get(1), steps.stream().map(r -> r.get(1).split(" ")[0]).collect(Collectors.joining(" ")));
        assertEquals(lines.get(3), steps.stream().map(r -> r.get(1).split(" ")[1]).collect(Collectors.joining(" ")));
    }
}
