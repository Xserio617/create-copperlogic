package com.cem.create_circuit.logic;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Checks voltages and currents against what one works out on paper. */
final class AnalogTest {

    private final Draft d = new Draft("analog", 1, DesignSource.NONE);
    private Sim sim;

    private void run() {
        Netlist n = Compiler.compile(d.design, DesignSource.NONE);
        assertFalse(n.hasErrors(), n.issues.toString());
        sim = new Sim(n);
    }

    private void ticks(int count) {
        for (int i = 0; i < count; i++) {
            sim.tick();
        }
    }

    private Sim.Cell cell(Part p) {
        return sim.cell(d.design.parts.indexOf(p));
    }

    private double volts(Part p, String port) {
        PartSpec spec = Parts.get(p.type);
        for (int k = 0; k < spec.ports().size(); k++) {
            if (spec.ports().get(k).name().equals(port)) {
                return sim.volts(sim.netlist().portNet[d.design.parts.indexOf(p)][k]);
            }
        }
        throw new AssertionError(port);
    }

    private double amps(Part p) {
        return sim.amps(cell(p));
    }

    /** Many circuits side by side that never come to rest share the limit, and each of them gets its turn. */
    @Test
    void manyGroupsStopAtTheLimit() {
        Part[] caps = new Part[3];
        for (int i = 0; i < caps.length; i++) {
            int x = 2, y = 2 + i * 11;
            Part b = d.add("battery", x, y), r = d.add("resistor", x + 12, y).param(1000);
            caps[i] = d.add("capacitor", x + 24, y).param(1000);
            d.wire(b, "+", r, "A").wire(r, "B", caps[i], "A").wire(caps[i], "B", b, "-");
        }
        run();
        sim.evalLimit(10);
        ticks(1);
        assertTrue(sim.overloaded());
        assertTrue(sim.evals() < 60, "work " + sim.evals());
        ticks(400);
        for (Part c : caps) {
            assertTrue(volts(c, "A") > 1, "a group never had its turn: " + volts(c, "A"));
        }
    }

    @Test
    void twoEqualResistorsHalveTheVoltage() {
        Part b = d.add("battery", 2, 2).param(9), r1 = d.add("resistor", 14, 2).param(1000), r2 = d.add("resistor", 14, 10).param(1000);
        d.wire(b, "+", r1, "A").wire(r1, "B", r2, "A").wire(r2, "B", b, "-");
        run();
        assertEquals(4.5, volts(r1, "B"), 0.01);
        assertEquals(0.0045, amps(r1), 1e-5);
        assertEquals(0.0045, amps(b), 1e-5);
    }

    @Test
    void anLedNeedsAResistor() {
        Part b = d.add("battery", 2, 2), r = d.add("resistor", 14, 2).param(330), led = d.add("diode_led", 26, 2);
        d.wire(b, "+", r, "A").wire(r, "B", led, "A").wire(led, "K", b, "-");
        run();
        ticks(40);
        assertEquals(1.9, volts(led, "A"), 0.05);
        assertEquals((5 - 1.9) / 330, amps(led), 3e-4);
        assertFalse(Sim.burnt(cell(led)));
        r.param(10);
        run();
        ticks(2);
        assertFalse(Sim.burnt(cell(led)));
        ticks(10);
        assertTrue(Sim.burnt(cell(led)));
        assertEquals(0, sim.look(cell(led)));
        assertEquals(0, amps(r), 1e-6);
        sim.reset();
        assertFalse(Sim.burnt(cell(led)));
    }

    @Test
    void aDiodeIsAOneWayStreet() {
        Part sw = d.add("switch", 2, 2), diode = d.add("diode", 14, 2), r = d.add("resistor", 26, 2).param(1000), gnd = d.add("ground", 40, 2);
        d.wire(sw, "Y", diode, "A").wire(diode, "K", r, "A").wire(r, "B", gnd, "0V");
        run();
        sim.use(cell(sw), 1);
        sim.settle();
        assertEquals(4.3, volts(r, "A"), 0.1);
        Draft back = new Draft("back", 1, DesignSource.NONE);
        Part b = back.add("battery", 2, 2), turned = back.add("diode", 14, 2), load = back.add("resistor", 26, 2).param(1000);
        back.wire(b, "+", turned, "K").wire(turned, "A", load, "A").wire(load, "B", b, "-");
        Sim s = new Sim(Compiler.compile(back.design, DesignSource.NONE));
        assertEquals(0, s.volts(s.netlist().portNet[2][0]), 0.001);
    }

    @Test
    void aCapacitorChargesAtTheRightSpeed() {
        Part sw = d.add("switch", 2, 2), r = d.add("resistor", 14, 2).param(10_000), c = d.add("capacitor", 26, 2).param(100), gnd = d.add("ground", 40, 2);
        d.wire(sw, "Y", r, "A").wire(r, "B", c, "A").wire(c, "B", gnd, "0V");
        run();
        sim.use(cell(sw), 1);
        ticks(20); // one second, which is R times C
        assertEquals(5 * (1 - Math.exp(-1)), volts(c, "A"), 0.03);
        byte[] saved = sim.save();
        double before = volts(c, "A");
        Sim other = new Sim(sim.netlist());
        assertTrue(other.load(saved));
        other.settle();
        assertEquals(before, other.volts(sim.netlist().portNet[2][0]), 0.001);
        other.tick();
        sim.tick();
        assertEquals(sim.volts(sim.netlist().portNet[2][0]), other.volts(sim.netlist().portNet[2][0]), 0.001);
        ticks(300);
        assertEquals(5, volts(c, "A"), 0.01);
    }

    @Test
    void twoTransistorsMakeANand() {
        Sim s = new Sim(Compiler.compile(Examples.get("transistor_nand"), Examples.SOURCE));
        for (int i = 0; i < 4; i++) {
            set(s, "A", i & 1);
            set(s, "B", i >> 1);
            assertEquals(i == 3 ? 0 : 1, named(s, "NAND").in(0), "inputs " + i);
        }
    }

    private static Sim.Cell named(Sim s, String label) {
        return s.cells().stream().filter(c -> c.part().label.equals(label)).findFirst().orElseThrow();
    }

    private static void set(Sim s, String label, int value) {
        if (named(s, label).out(0) != value) {
            s.use(named(s, label), 1);
            s.settle();
        }
    }

    @Test
    void aPnpSwitchesOnWhenItsBaseIsPulledDown() {
        Part b = d.add("battery", 2, 2), t = d.add("pnp", 30, 4), base = d.add("resistor", 18, 12).param(4700), load = d.add("resistor", 40, 12).param(1000);
        Part sw = d.add("switch", 4, 20), gnd = d.add("ground", 40, 20);
        d.wire(b, "+", t, "E").wire(sw, "Y", base, "A").wire(base, "B", t, "B").wire(t, "C", load, "A").wire(load, "B", gnd, "0V").wire(b, "-", gnd, "0V");
        run();
        assertTrue(volts(load, "A") > 4.7, "" + volts(load, "A"));
        sim.use(cell(sw), 1);
        sim.settle();
        assertEquals(0, volts(load, "A"), 0.05);
    }

    @Test
    void aTransistorMultipliesTheBaseCurrentAboutAHundredTimes() {
        Part b = d.add("battery", 2, 2).param(9), base = d.add("resistor", 14, 2).param(1_000_000), t = d.add("npn", 28, 6), load = d.add("resistor", 14, 12).param(1000);
        d.wire(b, "+", base, "A").wire(base, "B", t, "B").wire(b, "+", load, "A").wire(load, "B", t, "C").wire(t, "E", b, "-");
        run();
        assertEquals(104, amps(t) / amps(base), 6);
    }

    @Test
    void convertersTranslateBetweenNumbersAndVolts() {
        Part dial = d.add("dial", 2, 2).param(102), dac = d.add("dac8", 12, 2), adc = d.add("adc8", 26, 2), probe = d.add("probe", 40, 2);
        d.wire(dial, "Y", dac, "D").wire(dac, "A", adc, "A").wire(adc, "D", probe, "A");
        run();
        assertEquals(2, volts(adc, "A"), 0.001);
        assertEquals(102, cell(probe).in(0));
        sim.set(cell(dial), 255);
        sim.settle();
        assertEquals(255, cell(probe).in(0));
    }

    @Test
    void aSliderDividesTheVoltage() {
        Part b = d.add("battery", 2, 2), pot = d.add("pot", 16, 2), adc = d.add("adc8", 30, 8);
        d.wire(b, "+", pot, "A").wire(pot, "B", b, "-").wire(pot, "W", adc, "A");
        run();
        for (int at : new int[]{0, 64, 128, 255}) {
            sim.set(cell(pot), at);
            sim.settle();
            assertEquals(5.0 * at / 255, volts(adc, "A"), 0.02);
        }
    }

    @Test
    void anInverterWithACapacitorBlinks() {
        Sim s = new Sim(Compiler.compile(Examples.get("rc_blinker"), Examples.SOURCE));
        assertEquals(0.81, seconds(s, named(s, "blink")), 0.1);
    }

    @Test
    void twoTransistorsBlinkInTurns() {
        Sim s = new Sim(Compiler.compile(Examples.get("transistor_blinker"), Examples.SOURCE));
        Sim.Cell left = named(s, "left"), right = named(s, "right");
        int swaps = 0, both = 0;
        boolean was = false;
        for (int i = 0; i < 400; i++) {
            s.tick();
            boolean l = s.look(left) > 110, r = s.look(right) > 110;
            both += l == r ? 1 : 0;
            swaps += l != was ? 1 : 0;
            was = l;
            assertFalse(Sim.burnt(left) || Sim.burnt(right));
        }
        assertTrue(swaps >= 10, swaps + " changes");
        assertTrue(both < 60, both + " ticks alike");
    }

    private static double seconds(Sim s, Sim.Cell lamp) {
        int rises = 0, first = 0, last = 0, before = 1;
        for (int i = 0; i < 400; i++) {
            s.tick();
            int now = lamp.in(0);
            if (now == 1 && before == 0) {
                first = rises == 0 ? i : first;
                last = i;
                rises++;
            }
            before = now;
        }
        assertTrue(rises > 3, rises + " flashes");
        return (last - first) / 20.0 / (rises - 1);
    }

    @Test
    void aFloatingEndAndTooManyNetsAreReported() {
        d.add("resistor", 2, 2);
        assertEquals(2, Compiler.compile(d.design, DesignSource.NONE).issues.stream().filter(i -> i.key().equals("open_end")).count());
        Draft big = new Draft("big", 2, DesignSource.NONE);
        Part last = null;
        for (int i = 0; i < Analog.MAX_NETS + 2; i++) {
            Part r = big.add("resistor", 1 + i % 8 * 9, 2 + i / 8 * 5);
            if (last != null) {
                big.wire(last, "B", r, "A");
            }
            last = r;
        }
        Netlist n = Compiler.compile(big.design, DesignSource.NONE);
        assertTrue(n.issues.stream().anyMatch(i -> i.key().equals("analog_big")));
        new Sim(n).tick();
    }

    @Test
    void randomCircuitsStayFinite() {
        java.util.Random random = new java.util.Random(5);
        String[] kinds = {"battery", "resistor", "capacitor", "diode", "diode_led", "npn", "pnp", "pot", "ground", "switch", "not"};
        for (int round = 0; round < 60; round++) {
            Draft r = new Draft("random", 1, DesignSource.NONE);
            for (int i = 0; i < 15; i++) {
                r.add(kinds[random.nextInt(kinds.length)], 2 + i % 5 * 9, 2 + i / 5 * 9);
            }
            for (int i = 0; i < 18; i++) {
                Part a = r.design.parts.get(random.nextInt(15)), b = r.design.parts.get(random.nextInt(15));
                PartSpec p = Parts.get(a.type), q = Parts.get(b.type);
                Port x = p.ports().get(random.nextInt(p.ports().size())), y = q.ports().get(random.nextInt(q.ports().size()));
                Router.connect(r.design, DesignSource.NONE, a.x + x.x(), a.y + x.y(), b.x + y.x(), b.y + y.y());
            }
            Sim s = new Sim(Compiler.compile(r.design, DesignSource.NONE));
            for (int t = 0; t < 30; t++) {
                s.tick();
            }
            for (int[] nets : s.netlist().portNet) {
                assertTrue(Arrays.stream(nets).mapToDouble(s::volts).allMatch(v -> Double.isNaN(v) || Math.abs(v) < 200), "round " + round);
            }
            assertTrue(s.load(s.save()));
        }
    }
}
