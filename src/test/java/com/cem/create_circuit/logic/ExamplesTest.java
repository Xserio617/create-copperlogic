package com.cem.create_circuit.logic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/** Every example has to do what its description promises. */
@Timeout(60)
class ExamplesTest {

    private static Sim sim(String id) {
        Netlist n = Compiler.compile(Examples.get(id), Examples.SOURCE);
        assertEquals(List.of(), n.issues, id);
        return new Sim(n);
    }

    private static Sim.Cell label(Sim s, String label) {
        return s.cells().stream().filter(c -> c.top() >= 0 && c.part().label.equals(label)).findFirst().orElseThrow();
    }

    private static List<Sim.Cell> all(Sim s, String type) {
        return s.cells().stream().filter(c -> c.top() >= 0 && c.type().equals(type)).toList();
    }

    private static Sim.Cell only(Sim s, String type) {
        List<Sim.Cell> found = all(s, type);
        assertEquals(1, found.size(), type);
        return found.getFirst();
    }

    private static void ticks(Sim s, int n) {
        for (int i = 0; i < n; i++) {
            s.tick();
        }
    }

    private static void drive(Sim s, String label, int value) {
        label(s, label).drive(0, value);
        s.settle();
    }

    private static int get(Sim s, String label) {
        return label(s, label).in(0);
    }

    private static void clock(Sim s) {
        drive(s, "CLK", 1);
        drive(s, "CLK", 0);
    }

    // all of them

    @Test
    void nothingOverlapsOrLeavesTheBoard() {
        for (String id : Examples.ids()) {
            Design d = Examples.get(id);
            for (Part p : d.parts) {
                PartSpec spec = Parts.resolve(p, Examples.SOURCE);
                assertTrue(p.x + spec.width(p.rot) <= d.width && p.y + spec.height(p.rot) <= d.height, id + " " + p.type);
                for (Part q : d.parts) {
                    PartSpec other = Parts.resolve(q, Examples.SOURCE);
                    assertTrue(p == q || p.x >= q.x + other.width(q.rot) || q.x >= p.x + spec.width(p.rot)
                            || p.y >= q.y + other.height(q.rot) || q.y >= p.y + spec.height(p.rot), id + " " + p.type + "/" + q.type);
                }
                // the top layer runs around the parts, only their own pins are touched
                for (int y = p.y; y < p.y + spec.height(p.rot); y++) {
                    for (int x = p.x; x < p.x + spec.width(p.rot); x++) {
                        int cx = x - p.x;
                        int cy = y - p.y;
                        boolean pin = spec.ports().stream()
                                .anyMatch(o -> spec.portX(o, p.rot) == cx && spec.portY(o, p.rot) == cy);
                        assertTrue(pin || d.copper[Design.TOP][d.index(x, y)] == 0, id + " " + p.type + " covers copper");
                    }
                }
            }
        }
    }

    @Test
    void allRunWithoutTrouble() {
        for (String id : Examples.ids()) {
            Sim s = sim(id);
            for (int i = 0; i < 200; i++) {
                s.tick();
                assertFalse(s.overloaded() || s.oscillating(), id + " at tick " + i);
            }
        }
    }

    // first steps

    @Test
    void doorStaysOpenForFiveSeconds() {
        Sim s = sim("door_timer");
        s.tick();
        drive(s, "button", 1);
        s.tick();
        drive(s, "button", 0);
        int open = 1;
        assertEquals(1, get(s, "door"));
        while (get(s, "door") != 0 && open < 500) {
            s.tick();
            open++;
        }
        assertEquals(100, open, 1);
    }

    @Test
    void onlyOneRoadHasRightOfWay() {
        Sim s = sim("traffic_light");
        List<Sim.Cell> lamps = all(s, "led"); // green, yellow, red of the main road, then of the side road
        int mainGreen = 0;
        int sideGreen = 0;
        for (int i = 0; i < 640; i++) {
            s.tick();
            int main = lamps.get(0).in(0) + lamps.get(1).in(0) + lamps.get(2).in(0);
            int side = lamps.get(3).in(0) + lamps.get(4).in(0) + lamps.get(5).in(0);
            assertEquals(1, main);
            assertEquals(1, side);
            assertEquals(1, lamps.get(2).in(0) + lamps.get(5).in(0), "exactly one road has to wait");
            mainGreen += lamps.get(0).in(0);
            sideGreen += lamps.get(3).in(0);
        }
        assertTrue(mainGreen > 200 && sideGreen > 200, mainGreen + " / " + sideGreen);
    }

    @Test
    void lockOpensOnlyWithBothNumbers() {
        Sim s = sim("combination_lock");
        Sim.Cell buzzer = only(s, "buzzer");
        for (int a = 0; a < 256; a += 16) {
            for (int b = 0; b < 256; b += 16) {
                s.reset();
                s.set(label(s, "first"), a);
                s.set(label(s, "second"), b);
                ticks(s, 1);
                assertEquals(0, get(s, "door"));
                s.use(label(s, "open"), 0);
                s.tick();
                boolean right = a == 0x30 && b == 0x70;
                assertEquals(right ? 1 : 0, get(s, "door"), a + " " + b);
                assertEquals(right ? 0 : 1, buzzer.in(0), a + " " + b);
            }
        }
        s.set(label(s, "first"), 0x30);
        s.set(label(s, "second"), 0x70);
        ticks(s, 20);
        s.use(label(s, "open"), 0);
        ticks(s, 50);
        assertEquals(1, get(s, "door"));
        ticks(s, 20);
        assertEquals(0, get(s, "door"));
    }

    // automation

    @Test
    void farmHarvestsEveryMinuteAndOnDemand() {
        Sim s = sim("farm_timer");
        ticks(s, 1300);
        assertEquals(0, get(s, "harvest"), "switched off");
        s.use(label(s, "on"), 0);
        int starts = 0;
        int last = 0;
        for (int i = 0; i < 3600; i++) {
            s.tick();
            starts += get(s, "harvest") > last ? 1 : 0;
            last = get(s, "harvest");
        }
        assertEquals(3, starts);
        s.reset();
        s.tick();
        s.use(label(s, "now"), 0);
        s.tick();
        assertEquals(1, get(s, "harvest"));
    }

    @Test
    void alarmBlinksWhileTheStoreIsLow() {
        Sim s = sim("stock_alarm");
        drive(s, "store", 80);
        Sim.Cell buzzer = only(s, "buzzer");
        for (int i = 0; i < 60; i++) {
            s.tick();
            assertEquals(0, buzzer.in(0) + get(s, "refill"));
        }
        drive(s, "store", 24);
        int loud = 0;
        for (int i = 0; i < 64; i++) {
            s.tick();
            loud += buzzer.in(0);
            assertEquals(1, get(s, "refill"));
        }
        assertEquals(32, loud);
        drive(s, "store", 25);
        assertEquals(0, get(s, "refill"));
    }

    @Test
    void liftRemembersEveryCall() {
        Sim s = sim("elevator_call");
        for (int f : new int[]{1, 3}) {
            drive(s, "call " + f, 1);
            drive(s, "call " + f, 0);
        }
        assertEquals("1 0 1 1", get(s, "go 1") + " " + get(s, "go 2") + " " + get(s, "go 3") + " " + get(s, "motor"));
        drive(s, "floor 3", 1);
        drive(s, "floor 3", 0);
        assertEquals("1 0 0 1", get(s, "go 1") + " " + get(s, "go 2") + " " + get(s, "go 3") + " " + get(s, "motor"));
        drive(s, "floor 1", 1);
        assertEquals(0, get(s, "motor") + get(s, "go 1"));
    }

    // gates

    @Test
    void counterOfFlipFlopsCountsToFifteen() {
        Sim s = sim("counter4");
        ticks(s, 50);
        assertEquals(0, only(s, "hex").in(0));
        s.use(label(s, "run"), 0);
        for (int i = 0; i < 40; i++) {
            assertEquals(i & 15, only(s, "hex").in(0));
            ticks(s, 10);
        }
    }

    @Test
    void bitRegisterChangesOnlyOnTheRisingEdge() {
        Sim s = sim("bit_register");
        assertTrue(s.cells().stream().allMatch(c -> c.type().matches("nand|not|pin_in|pin_out")));
        drive(s, "D", 0);
        drive(s, "EN", 1);
        clock(s);
        Random random = new Random(4);
        int stored = 0;
        int level = 0;
        for (int i = 0; i < 4000; i++) {
            int d = label(s, "D").out(0);
            int en = label(s, "EN").out(0);
            switch (random.nextInt(3)) {
                case 0 -> drive(s, "D", d ^ 1);
                case 1 -> drive(s, "EN", en ^ 1);
                default -> {
                    level ^= 1;
                    if (level == 1 && en == 1) {
                        stored = d;
                    }
                    drive(s, "CLK", level);
                }
            }
            assertEquals(stored, get(s, "Q"), "step " + i);
        }
    }

    @Test
    void registerHoldsAByte() {
        Sim s = sim("register8");
        Random random = new Random(5);
        int stored = -1;
        for (int i = 0; i < 500; i++) {
            int value = random.nextInt(256);
            boolean write = i == 0 || random.nextBoolean();
            drive(s, "D", value);
            drive(s, "EN", write ? 1 : 0);
            clock(s);
            stored = write ? value : stored;
            assertEquals(stored, get(s, "Q"));
        }
    }

    @Test
    void aluSliceFollowsItsTable() {
        Sim s = sim("alu_slice");
        for (int v = 0; v < 32; v++) {
            int a = v & 1;
            int b = v >> 1 & 1;
            int c = v >> 2 & 1;
            int op = v >> 3;
            drive(s, "A", a);
            drive(s, "B", b);
            drive(s, "CI", c);
            drive(s, "S0", op & 1);
            drive(s, "S1", op >> 1);
            int sum = a + (b ^ op & 1) + c;
            assertEquals(op == 2 ? a & b : op == 3 ? a | b : sum & 1, get(s, "Y"), "case " + v);
            if (op < 2) {
                assertEquals(sum >> 1, get(s, "CO"), "case " + v);
            }
        }
    }

    @Test
    void aluFromSlicesCalculates() {
        Sim s = sim("gate_alu");
        Random random = new Random(6);
        for (int i = 0; i < 2000; i++) {
            int a = random.nextInt(256);
            int b = random.nextInt(256);
            int op = i & 3;
            s.tick(); // starts a new work budget
            drive(s, "A", a);
            drive(s, "B", b);
            drive(s, "S0", op & 1);
            drive(s, "S1", op >> 1);
            int expected = switch (op) {
                case 0 -> a + b;
                case 1 -> a - b;
                case 2 -> a & b;
                default -> a | b;
            };
            assertEquals(expected & 255, get(s, "Y"), a + " " + op + " " + b);
            if (op == 0) {
                assertEquals(expected >> 8, get(s, "CO"));
            }
        }
    }

    @Test
    void decoderPicksOneLine() {
        Sim s = sim("decoder3");
        for (int a = 0; a < 16; a++) {
            drive(s, "A", a);
            for (int i = 0; i < 8; i++) {
                assertEquals(i == (a & 7) ? 1 : 0, get(s, "" + i));
            }
        }
    }

    @Test
    void programCounterStepsAndJumps() {
        Sim s = sim("gate_counter");
        drive(s, "RST", 1);
        clock(s);
        drive(s, "RST", 0);
        for (int i = 0; i < 40; i++) {
            assertEquals(i & 15, get(s, "PC"));
            clock(s);
        }
        for (int i = 15; i >= 0; i--) {
            drive(s, "TO", i);
            drive(s, "JUMP", 1);
            clock(s);
            assertEquals(i, get(s, "PC"));
            drive(s, "JUMP", 0);
            clock(s);
            assertEquals(i + 1 & 15, get(s, "PC"));
        }
    }

    /** The show piece: nothing but gates, constants, timers and panel parts, and it runs a program. */
    @Test
    void processorFromGatesCountsFibonacci() {
        Sim s = sim("gate_cpu");
        assertTrue(s.cells().stream().map(c -> Parts.get(c.type()).category()).allMatch(c -> switch (c) {
            case LOGIC, WIRING, PANEL, WORLD, TIME -> true;
            default -> false;
        }));
        List<Integer> shown = new ArrayList<>();
        int signals = 0;
        int last = 0;
        int most = 0;
        for (int i = 0; i < 1500; i++) {
            s.tick();
            most = Math.max(most, s.evals());
            int v = get(s, "result");
            if (i > 20 && (shown.isEmpty() || shown.getLast() != v)) {
                shown.add(v);
            }
            signals += get(s, "signal") > last ? 1 : 0;
            last = get(s, "signal");
        }
        // 1 appears twice in the sequence, which looks like one long 1 on the display
        // and until the first number is stored the registers hold whatever they woke up with
        while (shown.getFirst() != 1) {
            shown.removeFirst();
        }
        assertEquals(List.of(1, 2, 3, 5, 8, 13, 21, 34, 55, 89, 144, 233, 1, 2, 3), shown.stream().filter(v -> v != 0).toList().subList(0, 15));
        assertTrue(signals >= 2, signals + " signals");
        assertTrue(most < 5000, most + " evaluations in one tick");

        s.use(label(s, "restart"), 0);
        ticks(s, 40);
        assertEquals(1, get(s, "result"));
        s.use(label(s, "stop"), 0);
        s.tick();
        int held = get(s, "B");
        ticks(s, 100);
        assertEquals(held, get(s, "B"));
    }

    @Test
    void switchLockOnlyOpensForOneZeroOne() {
        Sim s = sim("switch_lock");
        Sim.Cell k1 = label(s, "key 1");
        Sim.Cell k2 = label(s, "key 2");
        Sim.Cell k3 = label(s, "key 3");
        Sim.Cell lock = label(s, "lock");
        for (int a = 0; a < 2; a++) {
            for (int b = 0; b < 2; b++) {
                for (int c = 0; c < 2; c++) {
                    setSwitch(s, k1, a);
                    setSwitch(s, k2, b);
                    setSwitch(s, k3, c);
                    s.tick();
                    int expected = (a == 1 && b == 0 && c == 1) ? 1 : 0;
                    assertEquals(expected, lock.in(0), "keys " + a + b + c);
                }
            }
        }
    }

    @Test
    void nandReg1StoresAndHoldsOneBit() {
        Design d = Examples.get("nand_reg1");
        assertEquals(5, d.parts.stream().filter(p -> p.type.equals("nand")).count());
        Sim s = sim("nand_reg1");
        Sim.Cell data = label(s, "data");
        Sim.Cell write = label(s, "write");
        Sim.Cell q = label(s, "Q");

        // Write 1
        setSwitch(s, data, 1);
        setSwitch(s, write, 1);
        s.tick();
        assertEquals(1, q.in(0));

        // Disable write, change data to 0 -> Q must stay 1
        setSwitch(s, write, 0);
        s.tick();
        setSwitch(s, data, 0);
        s.tick();
        assertEquals(1, q.in(0));

        // Enable write -> Q becomes 0
        setSwitch(s, write, 1);
        s.tick();
        assertEquals(0, q.in(0));

        // Disable write, change data to 1 -> Q must stay 0
        setSwitch(s, write, 0);
        s.tick();
        setSwitch(s, data, 1);
        s.tick();
        assertEquals(0, q.in(0));
    }

    private static void setSwitch(Sim s, Sim.Cell sw, int value) {
        if ((sw.out(0) & 1) != (value & 1)) {
            s.use(sw, 1);
        }
    }
}
