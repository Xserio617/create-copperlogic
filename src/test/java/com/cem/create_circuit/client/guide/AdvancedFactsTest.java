package com.cem.create_circuit.client.guide;

import com.cem.create_circuit.logic.Compiler;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.Netlist;
import com.cem.create_circuit.logic.Parts;
import com.cem.create_circuit.logic.Sim;
import com.cem.create_circuit.logic.Trial;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What the last chapters of the handbook promise about their boards. The expected numbers come from the texts or are
 * worked out here once more, never copied from what the simulator printed.
 */
final class AdvancedFactsTest {

    static Topic topic(String id) {
        return Advanced.topics().values().stream().flatMap(List::stream).filter(t -> t.id.equals(id)).findFirst().orElseThrow();
    }

    static List<Topic> all() {
        return Advanced.topics().values().stream().flatMap(List::stream).toList();
    }

    static Design board(String id, int index) {
        return topic(id).boards.get(index).get();
    }

    static Sim sim(Design d) {
        Netlist n = Compiler.compile(d, Examples.SOURCE);
        assertFalse(n.hasErrors(), () -> n.issues.toString());
        Sim s = new Sim(n);
        s.mail().echo();
        s.settle();
        return s;
    }

    static Sim sim(String id, int index) {
        return sim(board(id, index));
    }

    /** All parts of a kind that lie on the board itself, in the order they were put there. */
    static List<Sim.Cell> cells(Sim s, String type) {
        return s.cells().stream().filter(c -> c.top() >= 0 && c.type().equals(type)).toList();
    }

    static Sim.Cell named(Sim s, String type, String label) {
        return cells(s, type).stream().filter(c -> c.part().label.equals(label)).findFirst().orElseThrow();
    }

    static void ticks(Sim s, int n) {
        for (int i = 0; i < n; i++) {
            s.tick();
        }
    }

    static void press(Sim s, String label) {
        s.use(named(s, "button", label), 1);
        s.settle();
    }

    /** What the parts of a kind show, one digit or number after the other. */
    static String shown(Sim s, String type) {
        return cells(s, type).stream().map(c -> "" + c.in(0)).collect(Collectors.joining(" "));
    }

    // ---- the tables that are worked out

    private final Map<String, List<GuidePage.Table>> open = new TreeMap<>();
    private final List<String> wrong = new ArrayList<>();

    private GuidePage.Table next(String id) {
        List<GuidePage.Table> left = open.get(id);
        assertTrue(left != null && !left.isEmpty(), "no more tables in " + id);
        return left.removeFirst();
    }

    /** The next table of a topic: {@code rule} says what must stand behind the inputs of a row. */
    private void rule(String id, Function<int[], int[]> rule) {
        for (List<String> row : next(id).rows()) {
            int[] all = row.stream().mapToInt(Integer::parseInt).toArray();
            int[] out = rule.apply(all);
            if (!Arrays.equals(out, Arrays.copyOfRange(all, all.length - out.length, all.length))) {
                wrong.add(id + " " + row + " should end in " + Arrays.toString(out));
            }
        }
    }

    /** The next table of a topic, for steps in time: the outputs of every row. */
    private void rows(String id, String... expected) {
        GuidePage.Table t = next(id);
        int width = expected[0].split(" ").length;
        List<String> found = t.rows().stream().map(r -> String.join(" ", r.subList(r.size() - width, r.size()))).toList();
        if (!found.equals(List.of(expected))) {
            wrong.add(id + " shows " + found + " and not " + List.of(expected));
        }
    }

    private static int[] of(int... values) {
        return values;
    }

    private static int bit(boolean b) {
        return b ? 1 : 0;
    }

    /** The lowest {@code count} bits, the highest first. */
    private static int[] bits(int n, int count) {
        return IntStream.range(0, count).map(i -> n >> count - 1 - i & 1).toArray();
    }

    @Test
    void theTriedTablesAreRight() {
        for (Topic t : all()) {
            open.put(t.id, t.elements.stream().filter(Topic.Tried.class::isInstance).map(e -> ((Topic.Tried) e).table())
                    .collect(Collectors.toCollection(ArrayList::new)));
        }
        // the board
        rule("copper_trace", r -> of(r[0], r[0], r[0]));
        rule("trace_junction", r -> of(r[1], r[0]));
        rule("board_bits", r -> of(8 * r[0] + 4 * r[1] + 2 * r[2] + r[3]));
        rule("board_bits", r -> bits(r[0], 8));
        rule("board_short", r -> of(r[0] | r[1]));
        rule("board_shared", r -> of(r[0] == 1 ? r[1] : r[2]));
        rule("board_shared", r -> of(r[0] & r[1] | r[2] & r[3]));
        rule("board_open", r -> of(r[0], 0));
        rows("board_speed", "1 0", "1 0", "1 1");
        rows("board_loop", "0", "1", "1");
        // wiring
        rule("tag", r -> of(r[0]));
        rule("tag4", r -> of(r[0] / 16));
        rule("tag8", r -> of(r[0]));
        rule("tag8", r -> of(r[0] + r[1]));
        rule("split8", r -> bits(r[0], 8));
        rows("merge8", "1", "2", "128", "65", "15");
        rule("merge8", r -> of(16 * r[0] + 32 * r[1] + 64 * r[2]));
        rule("split4", r -> bits(r[0], 4));
        rule("merge4", r -> of(8 * r[0] + 4 * r[1] + 2 * r[2] + r[3]));
        rule("merge4", r -> of(8 * r[0] + 4 * r[1]));
        rule("nibbles", r -> of(r[0] / 16, r[0] % 16));
        rule("byte", r -> of(16 * r[0] + r[1]));
        rule("byte", r -> of(r[0] % 16 * 16 + r[0] / 16));
        rule("pin_in", r -> of(1 - r[0]));
        rule("pin_in", r -> of((r[0] + r[1] + r[2]) % 2, (r[0] + r[1] + r[2]) / 2));
        rule("pin_in4", r -> of(15 - r[0]));
        rule("pin_in8", r -> of(255 - r[0]));
        rows("pin_in8", "255", "255", "77");
        rows("pin_in8", "255");
        rule("pin_out", r -> of(1 - r[0]));
        rule("pin_out", r -> IntStream.range(0, 8).map(i -> bit(i == r[0])).toArray());
        rule("pin_out4", r -> of(15 - r[0]));
        rows("pin_out4", "15", "0", "1", "9");
        rule("pin_out8", r -> of(255 - r[0]));
        rule("pin_out8", r -> of(new int[]{r[0] + r[1], r[0] - r[1], r[0] & r[1], r[0] | r[1]}[2 * r[2] + r[3]]));
        // gates
        rule("not", r -> of(1 - r[0]));
        rule("and", r -> of(r[0] & r[1]));
        rule("and", r -> of(r[0] & r[1] & r[2]));
        rule("or", r -> of(r[0] | r[1]));
        rows("or", "0", "1", "1");
        rule("nand", r -> of(1 - (r[0] & r[1])));
        rule("nand", r -> of(r[0] | r[1]));
        rule("nand", r -> of(r[0] ^ r[1]));
        rule("nor", r -> of(1 - (r[0] | r[1])));
        rule("nor", r -> of(r[0] & r[1]));
        rows("nor", "1", "1", "1", "0");
        rule("xor", r -> of(r[0] ^ r[1]));
        rule("xor", r -> of(r[0] ^ r[1], r[0] & r[1]));
        rule("xnor", r -> of(bit(r[0] == r[1])));
        rule("xnor", r -> of(bit(r[0] == 1 && r[1] == 0)));
        rule("tri", r -> of(r[2] == 1 ? r[0] : r[1]));
        rule("tri", r -> of(r[0] & r[1] | r[2] & r[3]));
        rule("mux", r -> of(r[0] == 0 ? r[1] : r[2]));
        rule("mux", r -> of(r[0] == 0 ? r[1] : r[2]));
        rule("not8", r -> of(255 - r[0]));
        rule("not8", r -> of(r[0] - r[1] & 255, bit(r[0] >= r[1])));
        rule("and8", r -> of(r[0] & r[1]));
        rule("and8", r -> of(r[0] & 16, r[0] / 16 % 2));
        rule("or8", r -> of(r[0] | r[1]));
        rule("or8", r -> of(r[0] / 16 * 16 + r[1] % 16));
        rule("xor8", r -> of(r[0] ^ r[1]));
        rule("xor8", r -> of(r[0] ^ r[1], bit(r[0] == r[1])));
        rule("tri8", r -> of(r[2] == 1 ? r[0] : r[1]));
        rule("tri8", r -> of(r[0] * r[1] | r[2] * r[3]));
        rule("tri8", r -> of(r[0] < 4 ? 10 * (r[0] + 1) : 0));
        rule("mux8", r -> of(r[0] == 0 ? r[1] : r[2]));
        rule("mux8", r -> of(new int[]{16, 64, 128, 255}[2 * r[0] + r[1]]));
        // memory
        rows("latch", "1", "1", "0", "0");
        rows("dff", "0 1", "1 0", "1 0", "0 1");
        rows("toggle", "1", "1", "0", "0", "0");
        rows("reg8", "48", "0", "0", "0");
        rows("counter8", "0 0", "1 0", "48 0", "255 1", "0 0");
        rule("rom", r -> of(r[0] / 16 * (r[0] / 16)));
        rows("ram", "80", "0", "0");
        rows("flag_reg", "1", "2", "4", "8", "0");
        rows("stack8", "0 1 0", "9 0 0", "0 1 0");
        // math
        rule("add8", r -> of(r[0] + r[1] + r[2] & 255, r[0] + r[1] + r[2] >> 8));
        rule("add8", r -> {
            int sum = 256 * (r[0] + r[2]) + r[1] + r[3];
            return of(sum >> 8 & 255, sum & 255, sum >> 16);
        });
        rule("add8", r -> of(r[0] - r[1] & 255, bit(r[0] >= r[1])));
        for (int i = 0; i < 5; i++) {
            rule("alu8", r -> {
                int[] yc = simple(r[2], r[0], r[1]);
                return of(yc[0], yc[1], bit(yc[0] == 0));
            });
        }
        rule("alu8", r -> simple(r[2], r[0], r[1]));
        rule("alu8_pro", r -> enhanced(r[2], r[0], r[1], 0));
        rule("alu8_pro", r -> enhanced(r[2], r[0], r[1], r[3]));
        rule("alu8_pro", r -> enhanced(r[2], r[0], r[1], 0));
        rule("alu8_pro", r -> enhanced(r[2], r[0], r[1], r[3]));
        rule("alu8_pro", r -> enhanced(r[2], r[0], r[1], 0));
        rule("alu8_pro", r -> {
            int[] cmp = enhanced(15, r[0], r[1], 0);
            return of(cmp[3], cmp[4], bit((byte) r[0] < (byte) r[1]));
        });
        rule("cmp8", r -> of(bit(r[0] < r[1]), bit(r[0] == r[1]), bit(r[0] > r[1])));
        rule("cmp8", r -> of(bit(r[0] >= r[1]), bit(r[0] != r[1])));
        rule("dec4", r -> of((r[1] << r[0]) & 255, (r[1] << r[0]) >> 8));
        rule("threshold", r -> of(bit(r[0] >= 50)));
        rule("threshold", r -> of(bit(r[0] < 25)));
        rows("hysteresis", "0", "0", "1", "1", "1", "0", "0");
        rows("hysteresis", "0 0", "1 0", "0 0", "1 1", "0 1", "0 0");
        // 16 bits; the dials of the practice boards count in 256s
        rule("sixteen", r -> of(r[0] + r[1]));
        rule("merge16", r -> of(r[0] + 256 * r[1]));
        rows("reg16", "1000", "2000", "3000");
        rule("add16", r -> of(256 * (r[0] + r[1]) + r[2] & 65535, 256 * (r[0] + r[1]) + r[2] >> 16));
        rows("alu16", "6144 0 0", "2048 0 0", "63488 1 0", "0 0 1", "2 0 0");
        rule("cmp16", r -> of(bit(r[0] < r[1]), bit(r[0] == r[1]), bit(r[0] > r[1])));
        rule("mux16", r -> of(r[0] == 0 ? 4096 : 8192));
        rule("rom16", r -> of(r[0] / 16 * 1000));
        // panel
        rows("clock", "0", "1", "1", "0", "1");
        rows("clock", "1 1", "1 0", "0 0");
        rows("clock", "1 10", "3 50", "5 100"); // up at 10, 30, 50, 70, 90; the fast one once a tick
        rows("delay", "0", "1", "1", "0");
        rows("delay", "0", "0");
        rows("delay", "1 0 0", "1 1 0", "1 1 1", "0 1 1", "0 0 1");
        rows("delay", "1", "1", "1", "0");
        rows("pulse", "1", "1", "0", "0", "1", "0");
        rows("pulse", "1", "0", "1", "0");
        rule("const1", r -> of(1 - r[0]));
        rule("const8", r -> of(r[0] == 0 ? 32 : 128));
        rule("switch", r -> of(r[0] ^ r[1]));
        rows("button", "1 1", "1 1", "0 1", "1 1", "0 1", "1 2");
        rule("dial", r -> of(bit(r[0] >= 128)));
        rule("led", r -> of(r[0], 1 - r[0]));
        rule("probe", r -> of(r[0], r[0] + 10 & 255));
        rule("probe", r -> of(r[0]));
        rows("buzzer", "0 0", "0 1", "1 0", "0 1");
        // volts
        rule("volts", r -> of(r[0], bit(r[0] > 153)));
        rows("volts", "128 0", "128 1");
        rule("ground", r -> of(r[0]));
        rule("resistor", r -> of(r[0], r[0], r[0]));
        rule("pot", r -> of(r[0]));
        rows("capacitor", "1", "1", "1", "0");
        rows("capacitor", "0", "0", "1", "1", "0");
        rule("diode", r -> of(r[0] | r[1]));
        rows("diode_led", "1", "1", "0");
        rule("diode_led", r -> of(r[0], 0));
        rule("npn", r -> of(r[0]));
        rule("npn", r -> of(1 - r[0]));
        rule("pnp", r -> of(1 - r[0]));
        rule("pnp", r -> of(r[0]));
        rule("adc8", r -> of(r[0]));
        rule("adc8", r -> of(r[0], bit(r[0] >= 180)));
        rule("dac8", r -> of(bit(r[0] >= 91)));
        rule("dac8", r -> of(r[0], bit(r[0] >= 154)));
        // the world
        rule("rs_ain", r -> of(16 * r[0]));
        rule("rs_aout", r -> of(r[0] % 16, r[0] / 16));
        rows("sensor", "1", "1", "0", "0", "1", "1");
        rule("speed_out", r -> of(r[0] == 0 ? 32 : 192));
        rule("bus_out", r -> of(r[0] | r[1]));
        // the processor
        rows("mcu", "48 0", "42 1", "4 1");
        rows("wr_values", "27 13 140", "27 243 140", "4 240 196");
        rows("wr_values", "2 6 1", "0 7 0", "255 9 1");
        rows("asm_base", "0 0", "1 0", "0 1");
        rows("mcu_speed", "1 10", "2 20", "10 100");
        rows("prog_tank", "0 50", "1 20", "1 50", "0 85");
        rule("control_unit", r -> of(r[0] / 16 < 3 ? r[0] % 16 : 0, bit(r[0] / 16 == 1 || r[0] / 16 == 2), bit(r[0] / 16 == 1), bit(r[0] / 16 == 3)));
        rule("control_unit", r -> of(bit(r[0] / 16 == 4 || r[0] / 16 >= 5 && r[0] / 16 <= 8 && (r[1] >> r[0] / 16 - 5 & 1) == 1), bit(r[0] / 16 == 9)));
        rows("control_unit", "0 0", "1 0", "1 0", "0 1");

        open.values().removeIf(List::isEmpty);
        assertEquals(Set.of(), open.keySet(), "tables that nobody checked");
        assertEquals("", String.join("\n", wrong));
    }

    /** Y and C of the 8-bit ALU as its tables describe them. */
    private static int[] simple(int op, int a, int b) {
        int y = switch (op) {
            case 0 -> a + b;
            case 1 -> a - b;
            case 2 -> a & b;
            case 3 -> a | b;
            case 4 -> a ^ b;
            case 5 -> 255 - a;
            case 6 -> 2 * a;
            case 7 -> a / 2;
            case 8 -> b;
            case 9 -> a;
            case 10 -> a * b;
            case 11 -> b == 0 ? 255 : a / b;
            case 12 -> b == 0 ? a : a % b;
            case 13 -> a + 1;
            case 14 -> a - 1;
            default -> 0;
        };
        boolean carry = op == 7 ? a % 2 == 1 : op == 11 ? b == 0 : y < 0 || y > 255;
        return of(y & 255, bit(carry));
    }

    /** Y, Z, C, N and V of the enhanced ALU as its tables describe them. */
    private static int[] enhanced(int op, int a, int b, int ci) {
        int sa = (byte) a, sb = (byte) b;
        int y = 0, signed = 0;
        boolean carry = false;
        switch (op) {
            case 0, 1 -> {
                int in = op == 1 ? ci : 0;
                y = a + b + in;
                signed = sa + sb + in;
                carry = y > 255;
            }
            case 2, 3, 15 -> {
                int in = op == 3 ? ci : 0;
                y = a - b - in;
                signed = sa - sb - in;
                carry = y < 0;
            }
            case 4 -> y = a & b;
            case 5 -> y = a | b;
            case 6 -> y = a ^ b;
            case 7 -> y = 255 - a;
            case 8 -> {
                y = 2 * a;
                carry = a > 127;
            }
            case 9 -> {
                y = a / 2;
                carry = a % 2 == 1;
            }
            case 10 -> {
                y = sa >> 1;
                carry = a % 2 == 1;
            }
            case 11 -> {
                y = 2 * a + ci;
                carry = a > 127;
            }
            case 12 -> {
                y = a + 1;
                signed = sa + 1;
                carry = y > 255;
            }
            case 13 -> {
                y = a - 1;
                signed = sa - 1;
                carry = y < 0;
            }
            default -> y = b;
        }
        y &= 255;
        return of(y, bit(y == 0), bit(carry), y >> 7, bit(signed < -128 || signed > 127));
    }

    /** The rules above hold for every order, not only for the rows in the book. */
    @Test
    void theCalculatorsFollowTheirTablesEverywhere() {
        Trial simple = new Trial(board("alu8", 0)), pro = new Trial(board("alu8_pro", 0));
        int[] some = {0, 1, 2, 15, 16, 47, 100, 127, 128, 129, 200, 254, 255};
        for (int op = 0; op < 16; op++) {
            for (int a : some) {
                for (int b : some) {
                    String set = "A=" + a + " B=" + b + " OP=" + op;
                    simple.run(set);
                    int[] y = simple(op, a, b);
                    assertEquals(y[0] + " " + y[1] + " " + bit(y[0] == 0), simple.read("Y") + " " + simple.read("C") + " " + simple.read("Z"), "alu8 " + set);
                    for (int ci = 0; ci < 2; ci++) {
                        pro.run(set + " CI=" + ci);
                        assertEquals(Arrays.toString(enhanced(op, a, b, ci)),
                                Arrays.toString(of(pro.read("Y"), pro.read("Z"), pro.read("C"), pro.read("N"), pro.read("V"))), "alu8_pro " + set + " CI=" + ci);
                    }
                }
            }
        }
    }

    // ---- the tables that are written by hand

    static List<List<String>> table(String id, String firstHeader) {
        return topic(id).elements.stream().filter(GuidePage.Table.class::isInstance).map(GuidePage.Table.class::cast)
                .filter(t -> t.headers().getFirst().endsWith(firstHeader)).findFirst().orElseThrow().rows();
    }

    private static double number(String s) {
        return Double.parseDouble(s.replaceAll("[^0-9.-]", ""));
    }

    @Test
    void timesFitTheirTicks() {
        for (List<String> r : table("clock", "t.set")) {
            if (number(r.get(0)) > 0) {
                assertEquals(number(r.get(0)) / 20, number(r.get(1)), 1e-9, r.toString());
                assertEquals(number(r.get(0)) / 10, number(r.get(2)), 1e-9, r.toString());
                assertEquals(10 / number(r.get(0)), number(r.get(3)), 1e-9, r.toString());
            }
        }
        for (String id : List.of("delay", "pulse", "button")) {
            for (List<String> r : table(id, "t.set")) {
                assertEquals(number(r.get(0)) / 20, number(r.get(1)), 1e-9, id + r);
            }
        }
        for (List<String> r : topic("clock").elements.stream().filter(GuidePage.Table.class::isInstance).map(GuidePage.Table.class::cast)
                .filter(t -> t.headers().getLast().endsWith("t.persec")).findFirst().orElseThrow().rows()) {
            assertEquals(-number(r.get(0)), number(r.get(1)), r.toString());
            assertEquals(-20 * number(r.get(0)), number(r.get(2)), r.toString());
        }
    }

    @Test
    void hexTablesAreRight() {
        for (List<String> r : table("hex", "t.digit")) {
            int v = Integer.parseInt(r.get(0), 16);
            assertEquals(v + " " + String.format("%4s", Integer.toBinaryString(v)).replace(' ', '0'), r.get(1) + " " + r.get(2));
        }
        for (List<String> r : table("hex", "t.shown")) {
            int v = Integer.parseInt(r.get(0), 16);
            assertEquals(v / 16 + " x 16 + " + v % 16 + " " + v, r.get(1) + " " + r.get(2));
        }
        for (List<String> r : table("rom", "h.dec")) {
            assertEquals(Integer.parseInt(r.get(0)), Integer.parseInt(r.get(1), 16));
        }
        for (List<String> r : table("mcu_hex", "Hex")) {
            assertEquals(Integer.parseInt(r.get(0), 16), Integer.parseInt(r.get(1)));
        }
        for (List<String> r : table("board_bits", "number")) {
            assertEquals(Integer.parseInt(r.get(0)), Integer.parseInt(r.get(1), 16));
        }
        for (List<String> r : table("split8", "split8.pin")) {
            assertEquals(1 << Integer.parseInt(r.get(0)), Integer.parseInt(r.get(1)));
        }
    }

    @Test
    void pagesAndPricesAreRight() {
        for (List<String> r : table("rom", "PG")) {
            int from = Integer.parseInt(r.get(0)) * 256;
            assertEquals(from + " - " + (from + 255), r.get(1));
        }
        for (List<String> r : table("ram", "PG")) {
            assertEquals(Integer.parseInt(r.get(0)) * 256 + Integer.parseInt(r.get(1)), Integer.parseInt(r.get(2)));
        }
        for (List<String> r : table("board_cost", "cost")) {
            double cost = number(r.get(0));
            assertEquals(cost > 64 ? Math.ceil(cost / 32) : 0, number(r.get(1)), r.toString());
        }
        for (List<String> r : table("alu8_pro", "0..255")) {
            int v = Integer.parseInt(r.get(0));
            assertEquals((byte) v + " " + (v >> 7), r.get(1) + " " + r.get(2));
        }
    }

    // ---- what the texts say about their boards

    /** Reads one label after the other. */
    private static void says(String id, int index, String steps, String expected) {
        Trial t = new Trial(board(id, index)).run(steps);
        for (String e : expected.split(" ")) {
            int at = e.lastIndexOf('=');
            assertEquals(Integer.parseInt(e.substring(at + 1)), t.read(e.substring(0, at)), id + ", board " + index + ", " + steps + ", " + e);
        }
    }

    @Test
    void boardsOfTheFirstChapters() {
        says("board_layers", 0, "", "X=0");
        says("board_layers", 0, "A=1", "X=1");
        says("board_via", 0, "A=1", "X=0 Y=1");
        says("board_via", 0, "B=1", "X=1 Y=0");
        says("board_chip", 0, "IN=1", "OUT=0");
        // NOT and a delay of 10: half a second dark, half a second lit
        says("board_loop", 0, "~9", "Y=0");
        for (int k = 0; k < 5; k++) {
            says("board_loop", 0, "~" + (10 + 20 * k), "Y=1");
            says("board_loop", 0, "~" + (19 + 20 * k), "Y=1");
            says("board_loop", 0, "~" + (20 + 20 * k), "Y=0");
            says("board_loop", 0, "~" + (29 + 20 * k), "Y=0");
        }
        Sim tags = sim("tag", 1);
        assertEquals("0 0 0", shown(tags, "led"));
        tags.use(cells(tags, "switch").getFirst(), 1);
        tags.settle();
        assertEquals("1 1 1", shown(tags, "led"));

        // a clock of 5 counts once in 10 ticks, first after 5
        for (int t : new int[]{0, 5, 14, 15, 40, 75, 155}) {
            int n = (t + 5) / 10;
            says("split8", 1, "~" + t, "0=" + (n & 1) + " 1=" + (n >> 1 & 1) + " 2=" + (n >> 2 & 1) + " 3=" + (n >> 3 & 1));
        }
        for (int strength = 0; strength < 16; strength++) {
            Sim s = sim("split4", 1);
            cells(s, "rs_ain").getFirst().drive(0, strength);
            s.settle();
            assertEquals(strength >= 8 ? "1" : "0", shown(s, "led"));
        }
    }

    @Test
    void boardsOfTheMemoryChapter() {
        // Q takes D only when the clock goes up, at 20 and 60
        says("clock_edge", 0, "~5 D=1 ~14", "D=1 Q=0 CLK=0");
        says("clock_edge", 0, "~5 D=1 ~15", "D=1 Q=1 CLK=1");
        says("clock_edge", 0, "~5 D=1 ~16 D=0 ~38", "D=0 Q=1");
        says("clock_edge", 0, "~5 D=1 ~16 D=0 ~39", "D=0 Q=0");
        says("latch", 1, "S! ~50", "Q=1");
        says("latch", 1, "S! ~50 R! ~50", "Q=0");
        says("dff", 1, "D=1 CLK! D=0", "Q1=1 Q2=0 Q3=0");
        says("dff", 1, "D=1 CLK! D=0 ~12 CLK!", "Q1=0 Q2=1 Q3=0");
        says("dff", 1, "D=1 CLK! D=0 ~12 CLK! ~12 CLK!", "Q1=0 Q2=0 Q3=1");
        says("dff", 1, "D=1 CLK! D=0 ~12 CLK! ~12 CLK! ~12 CLK!", "Q1=0 Q2=0 Q3=0");
        for (int t = 0; t < 100; t += 5) {
            int ups = (t + 10) / 20;
            says("toggle", 1, "~" + t, "T=" + t / 10 % 2 + " Q1=" + ups % 2 + " Q2=" + (ups + 1) / 2 % 2);
        }
        says("reg8", 1, "D=7 CLK!", "1=7 2=0");
        says("reg8", 1, "D=7 CLK! ~12 D=9 CLK!", "1=9 2=7");
        // counts 0, 1, 2, 3, 4, 0
        StringBuilder presses = new StringBuilder();
        for (int i = 0; i < 12; i++) {
            says("counter8", 1, presses.toString(), "Q=" + i % 5);
            presses.append("CLK! ~12 ");
        }
        says("counter8", 2, "LD=1 CLK! ~12", "Q1=250 Q2=0");
        says("counter8", 2, "LD=1 CLK! ~12 LD=0" + " CLK! ~12".repeat(5), "Q1=255 Q2=0");
        says("counter8", 2, "LD=1 CLK! ~12 LD=0" + " CLK! ~12".repeat(6), "Q1=0 Q2=1");

        // sixteen pictures, then from the start; a step is 8 ticks and the first comes after 4
        int[] pictures = {1, 2, 4, 8, 16, 32, 64, 128, 0x81, 0x42, 0x24, 0x18, 0x18, 0x24, 0x42, 0x81};
        Sim lights = sim("rom", 1);
        for (int t = 1; t < 400; t++) {
            lights.tick();
            int p = pictures[(t + 4) / 8 % 16];
            assertEquals(IntStream.range(0, 8).mapToObj(i -> "" + (p >> i & 1)).collect(Collectors.joining(" ")), shown(lights, "led"), "tick " + t);
        }
        Sim letters = sim("rom", 2);
        ticks(letters, 200);
        assertEquals("HELLO", Sim.lines(cells(letters, "terminal").getFirst().memory()).getFirst());
    }

    @Test
    void recorderFlagsRegistersAndStack() {
        // the recorder writes at the old place and shows the next one
        says("ram", 0, "D=80 WE=1 CLK! ~12 A=5", "Q=0");
        says("ram", 0, "D=80 WE=1 CLK! ~12 A=5 A=0", "Q=80");

        says("flag_reg", 1, "", "Y=240 Z=0 C=0 N=0 V=0");
        says("flag_reg", 1, "CLK!", "Z=0 C=1 N=1 V=0");
        says("flag_reg", 1, "CLK! ~12 A=32", "Y=0 Z=0 C=1 N=1 V=0");
        says("flag_reg", 1, "CLK! ~12 A=32 CLK!", "Y=0 Z=1 C=0 N=0 V=0");
        says("flag_reg", 0, "Z=1 C=1 WE=1 CLK!", "F=3");
        says("flag_reg", 0, "Z=1 C=1 WE=1 CLK! RST!", "F=0");

        String steps = "WE=1";
        for (List<String> r : table("reg_file", "RD")) {
            steps += " RD=" + r.get(0) + " D=" + r.get(1) + " RS1=" + r.get(2) + " RS2=" + r.get(3) + " CLK! ~12";
            says("reg_file", 0, steps, "A=" + r.get(4) + " B=" + r.get(5));
        }
        for (int d = 0; d < 16; d++) {
            for (int r = 0; r < 4; r++) {
                says("reg_file", 0, "WE=1 D=99 RD=" + d + " CLK! RS1=" + r, "A=" + (d % 4 == r ? 99 : 0));
            }
        }
        says("reg_file", 0, "D=99 CLK!", "A=0 B=0");
        says("reg_file", 1, "D=16 S=1 CLK! ~12", "R0=0 R1=16");
        for (int i = 1; i < 5; i++) {
            says("reg_file", 1, "D=16 S=1 CLK! ~12 S=0" + " CLK! ~12".repeat(i), "R0=" + 16 * i + " R1=16");
        }

        steps = "";
        for (List<String> r : table("stack8", "PUSH")) {
            steps += "PUSH=" + r.get(0) + " POP=" + r.get(1) + " D=" + r.get(2) + " CLK! ~12 ";
            says("stack8", 0, steps, "Q=" + r.get(3) + " EMPTY=" + (r.get(4).endsWith("s.none") ? 1 : 0) + " FULL=0");
        }
        String fill = "D=1 PUSH=1" + " CLK! ~12".repeat(15) + " D=77 CLK! ~12";
        says("stack8", 0, "D=1 PUSH=1" + " CLK! ~12".repeat(15), "FULL=0");
        says("stack8", 0, fill, "Q=77 FULL=1");
        says("stack8", 0, fill + " D=5 CLK! ~12", "Q=77 FULL=1");
        says("stack8", 0, fill + " POP=1 CLK! ~12", "Q=1 FULL=0");
        says("stack8", 0, "D=8 PUSH=1 CLK! ~12 D=9 POP=1 CLK! ~12", "Q=9");
        says("stack8", 0, "D=8 PUSH=1 CLK! RST!", "Q=0 EMPTY=1");
        // the way back
        says("stack8", 1, "CLK! ~12 CLK! ~12", "CNT=2 Q=0");
        says("stack8", 1, "CLK! ~12 CLK! ~12 PUSH=1 CLK! ~12", "CNT=32 Q=2");
        says("stack8", 1, "CLK! ~12 CLK! ~12 PUSH=1 CLK! ~12 PUSH=0 CLK! ~12 CLK! ~12", "CNT=34 Q=2");
        says("stack8", 1, "CLK! ~12 CLK! ~12 PUSH=1 CLK! ~12 PUSH=0 CLK! ~12 CLK! ~12 POP=1 CLK! ~12", "CNT=2 Q=0");
    }

    @Test
    void theRecorderPlaysWhatWasWritten() {
        Trial t = new Trial(board("ram", 1)).run("WE=1");
        for (int i = 0; i < 4; i++) {
            assertEquals(i, t.read("A"));
            t.run("D=" + (10 + i) + " CLK! ~12");
        }
        t.run("WE=0 RST! ~12");
        List<Integer> heard = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            heard.add(t.read("Q"));
            t.run("CLK! ~12");
        }
        assertTrue(java.util.Collections.indexOfSubList(heard, List.of(10, 11, 12, 13)) >= 0, heard.toString());
    }

    @Test
    void boardsOfThePanelChapter() {
        for (int a = 0; a < 16; a++) {
            int lit = a; // from 8 on the light is in HI and none of the eight is lit
            says("dec4", 1, "A=" + a, IntStream.range(0, 8).mapToObj(i -> i + "=" + bit(i == lit)).collect(Collectors.joining(" ")));
        }
        says("const1", 0, "", "Y=1");
        says("const8", 0, "", "Y=0");
        Sim sw = sim("switch", 0);
        sw.use(cells(sw, "switch").getFirst(), 1);
        ticks(sw, 100);
        assertEquals("1", shown(sw, "led"));
        Sim button = sim("button", 1);
        button.use(cells(button, "button").getFirst(), 1);
        ticks(button, 9);
        assertEquals("1", shown(button, "led"));
        ticks(button, 1);
        assertEquals("0", shown(button, "led"));
        Sim dial = sim("dial", 0);
        for (int i = 0; i < 20; i++) {
            dial.use(cells(dial, "dial").getFirst(), 16);
        }
        dial.settle();
        assertEquals("255", shown(dial, "probe"));
        Sim led = sim("led", 0);
        assertEquals("0 0 0 0 0 0", shown(led, "led"));
        led.use(cells(led, "switch").getFirst(), 1);
        led.settle();
        assertEquals("1 1 1 1 1 1", shown(led, "led"));
        assertEquals(6, cells(led, "led").stream().map(c -> c.part().param).distinct().count());
        Sim hex = sim("hex", 1);
        for (int i = 1; i < 20; i++) {
            press(hex, "T");
            ticks(hex, 5);
            assertEquals(i + " " + i, shown(hex, "hex") + " " + shown(hex, "probe"));
        }
        for (String id : List.of("hex", "probe")) {
            Sim s = sim(id, 0);
            s.set(named(s, "dial", "A"), 160);
            s.settle();
            assertEquals("160", shown(s, id));
        }
        Sim buzzer = sim("buzzer", 0);
        buzzer.use(cells(buzzer, "switch").getFirst(), 1);
        ticks(buzzer, 300);
        assertEquals("1", shown(buzzer, "buzzer"));
        // the siren always has one of its two sounds, and none when it is off
        Sim siren = sim("buzzer", 1);
        assertEquals("0 0", shown(siren, "buzzer"));
        siren.use(cells(siren, "switch").getFirst(), 1);
        siren.settle();
        Set<String> heard = new HashSet<>();
        for (int i = 0; i < 40; i++) {
            heard.add(shown(siren, "buzzer"));
            siren.tick();
        }
        assertEquals(Set.of("1 0", "0 1"), heard);
    }

    // ---- the world, with somebody else playing the neighbours

    private static void arrive(Sim s, String type, int out, int value) {
        cells(s, type).getFirst().drive(out, value);
        s.settle();
    }

    @Test
    void boardsOfTheWorldChapter() {
        for (int on = 0; on < 2; on++) {
            Sim s = sim("rs_in", 0);
            arrive(s, "rs_in", 0, on);
            assertEquals("" + on, shown(s, "led"));
            Sim press = sim("rs_in", 1);
            arrive(press, "rs_in", 0, on);
            assertEquals(on + " " + (1 - on), shown(press, "led") + " " + shown(press, "rs_out"), "lever on, the clutch lets the press run");
            Sim out = sim("rs_out", 0);
            if (on == 1) {
                out.use(cells(out, "switch").getFirst(), 1);
            }
            out.settle();
            assertEquals("" + on, shown(out, "rs_out"));
        }
        Sim door = sim("rs_out", 1);
        press(door, "open");
        ticks(door, 59);
        assertEquals("1", shown(door, "rs_out"));
        ticks(door, 1);
        assertEquals("0", shown(door, "rs_out"), "three seconds");
        for (int v = 0; v < 16; v++) {
            Sim s = sim("rs_ain", 0);
            arrive(s, "rs_ain", 0, v);
            assertEquals("" + v, shown(s, "probe"));
            Sim lever = sim("rs_ain", 1);
            arrive(lever, "rs_ain", 0, v);
            assertEquals(16 * v + " " + 16 * v, shown(lever, "probe") + " " + shown(lever, "speed_out"));
            Sim gauge = sim("link_aout", 1);
            arrive(gauge, "rs_ain", 0, v);
            assertEquals("" + v, shown(gauge, "link_aout"));
            for (String id : List.of("rs_aout", "link_aout")) {
                Sim o = sim(id, 0);
                o.set(cells(o, "dial").getFirst(), 16 * v);
                o.settle();
                assertEquals("" + v, shown(o, id));
            }
            Sim street = sim("sensor", 1);
            arrive(street, "sensor", 0, v);
            assertEquals(v < 8 ? "1" : "0", shown(street, "rs_out"));
        }
        Sim parcels = sim("rs_aout", 1);
        for (int i = 1; i < 20; i++) {
            arrive(parcels, "rs_in", 0, 1);
            arrive(parcels, "rs_in", 0, 0);
            assertEquals(i + " " + i % 16, shown(parcels, "probe") + " " + shown(parcels, "rs_aout"));
        }
        Sim link = sim("link_in", 0);
        arrive(link, "link_in", 0, 1);
        arrive(link, "link_in", 1, 9);
        assertEquals("1 9", shown(link, "led") + " " + shown(link, "probe"));
        Sim throttle = sim("link_in", 1);
        arrive(throttle, "link_in", 1, 9);
        assertEquals("144", shown(throttle, "speed_out"));
        Sim send = sim("link_out", 0);
        send.use(cells(send, "switch").getFirst(), 1);
        send.settle();
        assertEquals("1", shown(send, "link_out"));
        Sim tank = sim("link_out", 1);
        String heard = "";
        for (int fill : new int[]{20, 60, 89, 90, 60, 31, 30, 60}) {
            arrive(tank, "sensor", 0, fill);
            heard += shown(tank, "link_out");
        }
        assertEquals("00011100", heard);
        Sim sensor = sim("sensor", 0);
        arrive(sensor, "sensor", 0, 100);
        assertEquals("100", shown(sensor, "probe"));
        Sim speed = sim("speed_out", 1);
        speed.use(named(speed, "switch", "FAST"), 1);
        speed.use(named(speed, "switch", "BACK"), 1);
        speed.settle();
        assertEquals("192 1", shown(speed, "speed_out") + " " + cells(speed, "speed_out").getFirst().in(1));
        Sim plain = sim("speed_out", 0);
        plain.set(named(plain, "dial", "RPM"), 64);
        plain.settle();
        assertEquals("64", shown(plain, "speed_out"));
        Sim in = sim("bus_in", 0);
        arrive(in, "bus_in", 0, 200);
        assertEquals("200", shown(in, "probe"));
        for (int fill : new int[]{0, 89, 90, 100}) {
            Sim store = sim("bus_in", 1);
            arrive(store, "bus_in", 0, fill);
            assertEquals((fill >= 90 ? "1" : "0") + " " + fill, shown(store, "rs_out") + " " + shown(store, "hex"));
            Sim sender = sim("bus_out", 1);
            arrive(sender, "sensor", 0, fill);
            assertEquals("" + fill, shown(sender, "bus_out"));
        }
        Sim out = sim("bus_out", 0);
        out.set(cells(out, "dial").getFirst(), 16);
        out.settle();
        assertEquals("16", shown(out, "bus_out"));
        Sim data = sim("data_in", 0);
        assertEquals("0", shown(data, "probe"), "until the first number comes");
        arrive(data, "data_in", 0, 77);
        assertEquals("77", shown(data, "probe"));
        Sim rpm = sim("data_in", 1);
        cells(rpm, "data_in").get(0).drive(0, 64);
        cells(rpm, "data_in").get(1).drive(0, 1);
        rpm.settle();
        assertEquals("64 1", shown(rpm, "speed_out") + " " + cells(rpm, "speed_out").getFirst().in(1));
    }

    /** The texts name a side, a mode and a channel for these boards. */
    @Test
    void worldPartsAreSetAsTheTextsSay() {
        assertEquals("2 3", params("rs_in", 1, "rs_in", "rs_out"), "left, right");
        assertEquals("1", params("rs_out", 1, "rs_out"), "back");
        assertEquals("2 1", params("rs_ain", 1, "rs_ain", "speed_out"), "left, back");
        assertEquals("2 3", params("rs_aout", 1, "rs_in", "rs_aout"), "left, right");
        assertEquals("" + (1 + 8), params("link_out", 1, "sensor"), "back, fluid");
        assertEquals((4 + 8 * 8) + " 8 3", params("sensor", 1, "sensor", "threshold", "rs_out"), "top, light; right");
        assertEquals("1 3", params("bus_out", 1, "sensor", "bus_out"), "back, items; channel 3");
        assertEquals("3 90 3", params("bus_in", 1, "bus_in", "threshold", "rs_out"), "channel 3; right");
        assertEquals("minecraft:iron_ingot|minecraft:redstone", texts("link_out", 1, "link_out"));
        assertEquals("minecraft:gold_ingot|minecraft:clock", texts("link_aout", 1, "link_aout"));
        assertEquals(texts("link_out", 0, "link_out"), texts("link_in", 0, "link_in"), "the two practice boards hear each other");
        assertEquals(params("bus_out", 0, "bus_out"), params("bus_in", 0, "bus_in"));
    }

    private static String params(String id, int index, String... types) {
        Sim s = sim(id, index);
        return Arrays.stream(types).map(t -> "" + cells(s, t).getFirst().part().param).collect(Collectors.joining(" "));
    }

    private static String texts(String id, int index, String type) {
        return cells(sim(id, index), type).getFirst().part().text;
    }

    // ---- all boards

    /** Boards whose open inputs are meant to be open; the text or the board itself says so. */
    private static final Set<String> OPEN = Set.of("board_layers/0", "board_open/0", "tag4/0", "merge4/0", "merge4/1", "nibbles/0", "pin_in4/0",
            "pin_out4/0", "pin_out4/1", "flag_reg/0", "rs_ain/0", "rs_ain/1", "link_in/0", "link_in/1", "link_aout/1", "control_unit/0", "control_unit/1");

    @Test
    void noBoardHasAForgottenTrace() {
        Set<String> found = new LinkedHashSet<>();
        for (Topic t : all()) {
            for (int i = 0; i < t.boards.size(); i++) {
                if (!Compiler.compile(board(t.id, i), Examples.SOURCE).issues.isEmpty()) {
                    found.add(t.id + "/" + i);
                }
            }
        }
        assertEquals(new java.util.TreeSet<>(OPEN), new java.util.TreeSet<>(found));
    }

    /**
     * These never change, and their texts say so: constants, closed rings, an LED the wrong way round, traces that end
     * nowhere, and OUT2, which the practice program does not write. FULL needs 16 numbers and has its own test.
     */
    private static final Set<String> STILL = Set.of("const1/0 Y", "const8/0 Y", "const16/0 Y", "counter16/0 CO", "split16/0 LO", "battery/0 Y", "battery/1 #3", "ground/1 #3", "diode_led/1 Z",
            "board_layers/0 #2", "board_open/0 Y", "mcu/0 OUT2", "mcu/0 STB", "mcu16/0 OUT2", "mcu16/0 STB", "stack8/0 FULL");

    @Test
    void layersViasChipsAndTheEdge() {
        // the wire below the display reaches the lamp, the display itself stays at 0
        Sim s = sim("board_layers", 0);
        for (int on : new int[]{1, 0, 1}) {
            s.use(cells(s, "switch").getFirst(), 1);
            s.settle();
            assertEquals(on + " 0", shown(s, "led") + " " + shown(s, "hex"));
        }
        // the two wires cross and do not meet
        Sim cross = sim("board_via", 0);
        List<Sim.Cell> switches = cells(cross, "switch");
        Set<String> seen = new java.util.TreeSet<>();
        for (int i : new int[]{0, 1, 0, 1}) {
            cross.use(switches.get(i), 1);
            cross.settle();
            seen.add(shown(cross, "led"));
        }
        assertEquals(Set.of("0 0", "0 1", "1 0", "1 1"), seen);
        Sim flip = sim("board_chip", 0);
        assertEquals("1", shown(flip, "led"));
        flip.use(cells(flip, "switch").getFirst(), 1);
        flip.settle();
        assertEquals("0", shown(flip, "led"));
        // D follows at once, Q only when CLK lights up, and CLK turns every second
        Sim edge = sim("clock_edge", 0);
        int q = 0, before = 0, d = 0, turned = 0;
        for (int t = 1; t <= 400; t++) {
            edge.tick();
            int clk = named(edge, "led", "CLK").in(0);
            if (clk != before) {
                assertTrue(turned == 0 || t - turned == 20, "tick " + t);
                turned = t;
                q = clk == 1 ? d : q;
            }
            before = clk;
            assertEquals(q, named(edge, "led", "Q").in(0), "tick " + t);
            if (t % 7 == 0) {
                edge.use(cells(edge, "switch").getFirst(), 1);
                edge.settle();
                d ^= 1;
                assertEquals(d, named(edge, "led", "D").in(0));
            }
        }
        assertTrue(turned > 300);
    }

    @Test
    void everyOutputReactsToSomething() {
        Set<String> still = new LinkedHashSet<>();
        for (Topic t : all()) {
            for (int i = 0; i < t.boards.size(); i++) {
                Sim s = sim(t.id, i);
                List<Sim.Cell> outs = s.cells().stream().filter(c -> c.top() >= 0 && shows(c)).toList();
                assertFalse(outs.isEmpty(), t.id + "/" + i + " shows nothing");
                Map<Sim.Cell, Set<String>> seen = new java.util.IdentityHashMap<>();
                Random random = new Random(7);
                for (int k = 0; k < 3000; k++) {
                    outs.forEach(c -> seen.computeIfAbsent(c, x -> new HashSet<>()).add(view(s, c)));
                    List<Sim.Cell> all = s.cells().stream().filter(c -> c.top() >= 0).toList();
                    Sim.Cell c = all.get(random.nextInt(all.size()));
                    touch(s, c, random);
                    ticks(s, random.nextInt(4));
                }
                for (Sim.Cell c : outs) {
                    if (seen.get(c).size() < 2) {
                        still.add(t.id + "/" + i + " " + (c.part().label.isEmpty() ? "#" + c.top() : c.part().label));
                    }
                }
            }
        }
        assertEquals(new java.util.TreeSet<>(STILL), new java.util.TreeSet<>(still));
    }

    private static boolean shows(Sim.Cell c) {
        return c.type().equals("diode_led") || Parts.get(c.type()) != null && !Parts.get(c.type()).ports().isEmpty()
                && Set.of("led", "probe", "probe16", "hex", "buzzer", "terminal", "pixels", "picture16", "rs_out", "rs_aout", "link_out", "link_aout", "speed_out", "bus_out").contains(c.type());
    }

    private static String view(Sim s, Sim.Cell c) {
        return switch (c.type()) {
            case "diode_led" -> "" + (s.look(c) > 0);
            case "terminal", "pixels", "picture16" -> Arrays.toString(c.memory());
            default -> "" + c.in(0);
        };
    }

    private static void touch(Sim s, Sim.Cell c, Random random) {
        switch (c.type()) {
            case "switch", "button" -> s.use(c, 1);
            case "dial", "pot" -> s.set(c, random.nextInt(4) == 0 ? random.nextInt(256) : 85 * random.nextInt(4));
            case "rs_in" -> c.drive(0, random.nextInt(2));
            case "rs_ain" -> c.drive(0, random.nextInt(16));
            case "link_in" -> {
                c.drive(0, random.nextInt(2));
                c.drive(1, random.nextInt(16));
            }
            case "sensor", "bus_in", "data_in" -> c.drive(0, random.nextInt(256));
            case "keyboard" -> s.type(65 + random.nextInt(2));
            default -> {
            }
        }
        s.settle();
    }
}
