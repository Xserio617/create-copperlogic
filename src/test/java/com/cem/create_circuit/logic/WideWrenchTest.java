package com.cem.create_circuit.logic;

import com.cem.create_circuit.logic.wrench.Library;
import com.cem.create_circuit.logic.wrench.Wrench;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The same language on the 16-bit processor, and the large memories beside it. */
final class WideWrenchTest {

    private static Sim machine(String source) {
        Wrench.Result r = Wrench.compile(source, true);
        assertTrue(r.ok(), () -> r.errorLine() + ": " + r.error() + "\n" + source);
        Draft d = new Draft("wide", 1, DesignSource.NONE);
        Part keys = d.add("keyboard", 2, 4), one = d.add("merge8", 10, 12);
        Part mcu = d.add("mcu16", 20, 6).text(Wrench.HEADER + source).data(r.code());
        mcu.param = Sim.MAX_INSTRUCTIONS_16;
        Part term = d.add("terminal", 38, 6);
        d.wire(keys, "K", mcu, "IN0").wire(keys, "STB", one, "0").wire(one, "D", mcu, "IN1")
                .wire(mcu, "OUT2", term, "D").wire(mcu, "STB", term, "WR");
        Netlist n = Compiler.compile(d.design, DesignSource.NONE);
        assertFalse(n.hasErrors(), () -> n.issues.toString());
        return new Sim(n);
    }

    private static Sim.Cell cell(Sim sim, String type) {
        return sim.cells().stream().filter(c -> c.type().equals(type)).findFirst().orElseThrow();
    }

    private static Sim run(String source, int ticks) {
        Sim sim = machine(source);
        for (int i = 0; i < ticks; i++) {
            sim.tick();
        }
        return sim;
    }

    private static int out(String source) {
        return cell(run(source, 2), "mcu16").out(0);
    }

    private static String text(String source) {
        return Sim.lines(cell(run(source, 2), "terminal").memory()).getFirst();
    }

    private static int value(String expression) {
        return out("a = 7\nz = 0\nw = 1000\nm = 65535\no = 256\noutput 0 = " + expression);
    }

    @Test
    void everyNumberReaches65535() {
        assertEquals(7000, value("a * w"));
        assertEquals(9, value("m + 10"));
        assertEquals(65535, value("z - 1"));
        assertEquals(65535, value("w / z"));
        assertEquals(1000, value("w mod z"));
        assertEquals(500, value("250 * 2"));
        assertEquals(1, value("w > a and not (w < 256)"));
        assertEquals(1000, out("big r = 1000\noutput 0 = r"), "the word big still works, it is only not needed");
    }

    @Test
    void randomExpressionsMatchJava() {
        Random random = new Random(1616);
        for (int i = 0; i < 600; i++) {
            int[] want = new int[1];
            String e = expression(random, 4, want);
            assertEquals(want[0], value(e), e);
        }
    }

    private static String expression(Random random, int depth, int[] value) {
        if (depth == 0 || random.nextInt(6) == 0) {
            String[] names = {"a", "z", "w", "m", "o"};
            int[] values = {7, 0, 1000, 65535, 256};
            int n = random.nextInt(7);
            value[0] = n < 5 ? values[n] : random.nextInt(65536);
            return n < 5 ? names[n] : Integer.toString(value[0]);
        }
        String left = expression(random, depth - 1, value);
        int a = value[0];
        String right = expression(random, depth - 1, value);
        int b = value[0];
        String[] ops = {"+", "-", "*", "/", "mod", "<", ">", "<=", ">=", "==", "!=", "and", "or"};
        String op = ops[random.nextInt(ops.length)];
        value[0] = switch (op) {
            case "+" -> a + b & 65535;
            case "-" -> a - b & 65535;
            case "*" -> a * b & 65535;
            case "/" -> b == 0 ? 65535 : a / b;
            case "mod" -> b == 0 ? a : a % b;
            case "<" -> a < b ? 1 : 0;
            case ">" -> a > b ? 1 : 0;
            case "<=" -> a <= b ? 1 : 0;
            case ">=" -> a >= b ? 1 : 0;
            case "==" -> a == b ? 1 : 0;
            case "!=" -> a != b ? 1 : 0;
            case "and" -> a != 0 && b != 0 ? 1 : 0;
            default -> a != 0 || b != 0 ? 1 : 0;
        };
        return "(" + left + " " + op + " " + right + ")";
    }

    @Test
    void loopsListsAndTablesAreLarge() {
        assertEquals(500, out("n = 0\nfor i = 1 to 500\nn = n + 1\nend\noutput 0 = n"));
        assertEquals(6, out("n = 0\nfor i = 65530 to 65535\nn = n + 1\nend\noutput 0 = n"), "the count ends at the largest number");
        assertEquals(3, out("n = 0\nfor i = 2 down to 0\nn = n + 1\nend\noutput 0 = n"));
        assertEquals(300, out("n = 0\nrepeat 300 times\nn = n + 1\nend\noutput 0 = n"));
        assertEquals(40000, out("list a 5000\na[4999] = 40000\ni = 4999\noutput 0 = a[i]"));
        assertEquals(0, out("list a 5000\ni = 5000\na[i] = 9\noutput 0 = a[i]"), "outside of a list is 0");
        String values = String.join(", ", java.util.stream.IntStream.range(0, 3000).mapToObj(i -> String.valueOf(i * 20)).toList());
        assertEquals(59980, out("table t = " + values + "\ni = 2999\noutput 0 = t[i]"));
        assertEquals(0, out("table t = " + values + "\ni = 3000\noutput 0 = t[i]"));
        assertFalse(Wrench.compile("table t = 65536", true).ok());
    }

    @Test
    void commandsAndTheScreenWork() {
        assertEquals("0 7 1000 65535 A", text("m = 65535\nprint 0, \" \", 7, \" \", 1000, \" \", m, \" \", \"A\""));
        assertEquals(1500, out("output 0 = twice(700) + 100\ndefine twice n\nreturn n * 2\nend"));
        Library l = new Library("far", "", "define get\nreturn 30000\nend");
        assertEquals(30000, out(Library.join("import \"far\"\noutput 0 = far.get()", List.of(l))));
        assertEquals(1, Library.check("define f\na = 1\nend").error() == null ? 1 : 0);
    }

    @Test
    void eightBitProgramsStayAsTheyWere() {
        assertFalse(Mcu16.is(Wrench.compile("output 0 = 260 - 10").code()));
        assertTrue(Mcu16.is(Wrench.compile("output 0 = 260 - 10", true).code()));
        assertFalse(Wrench.compile("x = 1000").ok());
        assertTrue(Wrench.compile("x = 1000", true).ok());
    }

    @Test
    void itGoesOnWhereItWasSaved() {
        String source = "list a 30000\nn = 0\nforever\na[20000] = n\nn = n + 1\noutput 0 = a[20000]\nwait 1 tick\nend";
        Sim a = run(source, 300);
        int there = cell(a, "mcu16").out(0);
        assertTrue(there > 255);
        byte[] saved = a.save();
        assertTrue(saved.length < 2000, "empty memory costs nothing: " + saved.length);
        Sim b = machine(source);
        assertTrue(b.load(saved));
        a.tick();
        b.tick();
        assertEquals(cell(a, "mcu16").out(0), cell(b, "mcu16").out(0));
        assertArrayEquals(a.save(), b.save());
    }

    @Test
    void theTracerShowsWholeNumbers() {
        Wrench.Result r = Wrench.compile("a = 1000\nlist l 300\nl[299] = a * 2\noutput 0 = a", true);
        Tracer t = new Tracer(r);
        for (int i = 0; i < 4; i++) {
            t.next();
        }
        assertEquals(1000, t.output(0));
        assertEquals(1000, t.value(r.memory().stream().filter(s -> s.name().equals("a")).findFirst().orElseThrow(), 0));
        assertEquals(2000, t.value(r.memory().stream().filter(s -> s.name().equals("l")).findFirst().orElseThrow(), 299));
    }

    @Test
    void theLargestProgramCanBeKept() {
        Wrench.Result r = Wrench.compile("output 0 = 1\n".repeat(4095), true);
        assertTrue(r.ok(), r.error());
        assertTrue(r.code().length <= Design.MAX_DATA);
        assertTrue(Wrench.compile("output 0 = 1\n".repeat(4096), true).error().startsWith("big:"));
        assertTrue(4 + Mcu16.MAX_STEPS * 4 + Mcu16.MAX_TABLES * 2 <= Design.MAX_DATA);
    }

    @Test
    void romAndRamHave65536Places() {
        Draft d = new Draft("m", 1, DesignSource.NONE);
        Part a = d.add("const16", 1, 2), v = d.add("const16", 1, 8), on = d.add("const1", 1, 14), clk = d.add("button", 1, 20);
        Part ram = d.add("ram16", 14, 4), rom = d.add("rom16", 14, 18);
        a.param = 60000;
        v.param = 54321;
        on.param = 1;
        rom.data = new byte[]{1, 2, 3, 4};
        d.wire(a, "Y", ram, "A").wire(v, "Y", ram, "D").wire(on, "Y", ram, "WE").wire(clk, "Y", ram, "CLK").wire(on, "Y", ram, "WE");
        Sim sim = new Sim(Compiler.compile(d.design, DesignSource.NONE));
        sim.tick();
        assertEquals(0, cell(sim, "ram16").out(0));
        sim.use(cell(sim, "button"), 1);
        sim.tick();
        assertEquals(54321, cell(sim, "ram16").out(0));
        assertEquals(0x0102, cell(sim, "rom16").out(0));
        byte[] saved = sim.save();
        Sim again = new Sim(Compiler.compile(d.design, DesignSource.NONE));
        assertTrue(again.load(saved));
        assertEquals(54321, cell(again, "ram16").out(0));
        assertArrayEquals(saved, again.save());
    }

    @Test
    void aByteMayGoIntoSixteenBitsButNotBack() {
        Draft d = new Draft("w", 1, DesignSource.NONE);
        d.wire(d.add("const8", 1, 2).param(200), "Y", d.add("probe16", 12, 2), "A");
        assertFalse(Compiler.compile(d.design, DesignSource.NONE).hasErrors());
        d = new Draft("w", 1, DesignSource.NONE);
        d.wire(d.add("const16", 1, 2), "Y", d.add("probe", 12, 2), "A");
        assertTrue(Compiler.compile(d.design, DesignSource.NONE).hasErrors());
        d = new Draft("w", 1, DesignSource.NONE);
        d.wire(d.add("const1", 1, 2), "Y", d.add("probe16", 12, 2), "A");
        assertTrue(Compiler.compile(d.design, DesignSource.NONE).hasErrors());
    }

    @Test
    void damagedSavesDoNotBreakTheProcessor() {
        Random random = new Random(5);
        String source = "list a 100\nforever\na[random mod 100] = random\noutput 0 = a[3]\nend";
        byte[] good = run(source, 3).save();
        for (int i = 0; i < 300; i++) {
            byte[] bad = good.clone();
            bad[random.nextInt(bad.length)] = (byte) random.nextInt();
            Sim sim = machine(source);
            sim.load(bad);
            sim.tick();
        }
        assertNotEquals(0, Arrays.hashCode(good));
    }
}
