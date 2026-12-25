package com.cem.create_circuit.client.guide;

import com.cem.create_circuit.logic.Draft;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.Part;
import com.cem.create_circuit.logic.Sim;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.cem.create_circuit.client.guide.AdvancedFactsTest.cells;
import static com.cem.create_circuit.client.guide.AdvancedFactsTest.sim;
import static com.cem.create_circuit.client.guide.AdvancedFactsTest.table;
import static com.cem.create_circuit.client.guide.AdvancedFactsTest.ticks;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Every number about volts, amps and ohms in the handbook, measured on a small circuit. */
final class AdvancedVoltsTest {

    private final Draft d = new Draft("test", 2, Examples.SOURCE);
    private Sim sim;

    private Part add(String type, int x, int y, int param) {
        return d.add(type, x, y).param(param);
    }

    private void run() {
        sim = sim(d.design);
        sim.settle();
    }

    private Sim.Cell cell(Part p) {
        return sim.cells().stream().filter(c -> c.part() == p).findFirst().orElseThrow();
    }

    private double mA(Part p) {
        return Math.abs(sim.amps(cell(p))) * 1000;
    }

    /** Volts at a pin, counted from Ground. */
    private double volts(Part p, String port) {
        int part = d.design.parts.indexOf(p);
        var ports = com.cem.create_circuit.logic.Parts.get(p.type).ports();
        for (int k = 0; k < ports.size(); k++) {
            if (ports.get(k).name().equals(port)) {
                return sim.volts(sim.netlist().portNet[part][k]);
            }
        }
        throw new IllegalArgumentException(port);
    }

    /** The number as it is printed in the book: as many digits as there. */
    private static void near(String printed, double measured, String what) {
        double value = Double.parseDouble(printed.replaceAll("[^0-9.]", ""));
        int dot = printed.replaceAll("[^0-9.]", "").indexOf('.');
        double half = dot < 0 ? 0.5 : 0.5 * Math.pow(10, dot + 1 - printed.replaceAll("[^0-9.]", "").length());
        assertEquals(value, measured, half * 1.02, what);
    }

    /** Battery, resistors one after the other, LEDs one after the other. */
    private static AdvancedVoltsTest ring(int volts, int[] ohms, int... colours) {
        AdvancedVoltsTest t = new AdvancedVoltsTest();
        Part battery = t.add("battery", 2, 2, volts), ground = t.d.add("ground", 2, 30), last = battery;
        String port = "+";
        int x = 14;
        for (int o : ohms) {
            Part r = t.add("resistor", x, 2, o);
            t.d.wire(last, port, r, "A");
            last = r;
            port = "B";
            x += 12;
        }
        for (int c : colours) {
            Part led = t.add("diode_led", x, 2, c);
            t.d.wire(last, port, led, "A");
            last = led;
            port = "K";
            x += 12;
        }
        t.d.wire(last, port, ground, "0V").wire(battery, "-", ground, "0V");
        t.run();
        return t;
    }

    private double current() {
        return mA(d.design.parts.get(2));
    }

    private Part led() {
        return d.design.parts.getLast();
    }

    private boolean burns() {
        ticks(sim, 5);
        return Sim.burnt(cell(led()));
    }

    private static int ohms(String s) {
        return (int) (Double.parseDouble(s.replaceAll("[^0-9.]", "")) * (s.contains("k") ? 1000 : 1));
    }

    @Test
    void ohmsLaw() {
        for (List<String> r : table("volts", "V")) {
            assertEquals(Double.parseDouble(r.get(2)), 1000 * Double.parseDouble(r.get(0)) / Double.parseDouble(r.get(1)), 0.2, r.toString());
            near(r.get(2), ring(Integer.parseInt(r.get(0)), new int[]{Integer.parseInt(r.get(1))}).current(), r.toString());
        }
    }

    @Test
    void batteriesResistorsAndLeds() {
        for (List<String> r : table("battery", "V")) {
            AdvancedVoltsTest t = ring(Integer.parseInt(r.get(0)), new int[]{330}, 0);
            near(r.get(1), t.current(), "battery " + r);
            assertEquals(r.get(2).endsWith("r.burns"), t.burns(), "battery " + r);
        }
        for (List<String> r : table("resistor", "\u03A9")) {
            AdvancedVoltsTest t = ring(5, new int[]{Integer.parseInt(r.get(0))}, 0);
            near(r.get(1), t.current(), "resistor " + r);
            assertEquals(r.get(2).endsWith("r.burns"), t.burns(), "resistor " + r);
            if (!r.get(2).endsWith("r.burns")) {
                assertEquals(r.get(2).endsWith("r.off"), t.sim.look(t.cell(t.led())) == 0, "resistor " + r);
            }
        }
        for (String id : List.of("resistor", "diode_led")) {
            for (List<String> r : topicTable(id, "V", "\u03A9")) {
                near(r.get(2), ring(Integer.parseInt(r.get(0)), new int[]{Integer.parseInt(r.get(1))}, 0).current(), id + r);
            }
        }
        for (List<String> r : topicTable("diode_led", "V", "mA")) {
            AdvancedVoltsTest t = ring(5, new int[]{330}, Integer.parseInt(r.get(2).substring(r.get(2).length() - 1)));
            near(r.get(0), t.volts(t.led(), "A"), r.toString());
            near(r.get(1), t.current(), r.toString());
        }
        near("476", ring(5, new int[]{10}).current(), "10 ohms from + to -");
        AdvancedVoltsTest heavy = ring(5, new int[]{10});
        near("4.76", heavy.volts(heavy.d.design.parts.getFirst(), "+"), "10 ohms from + to -");
        near("7.9", mA(sim("battery", 1), "diode_led"), "two batteries");
        near("89", ring(5, new int[]{33}, 0).current(), "33 ohms");
        near("7.6", ring(5, new int[]{330, 330}).current(), "in a row");
        near("11.8", ring(5, new int[]{100}, 0, 0).current(), "two in a row");
        AdvancedVoltsTest three = ring(5, new int[]{100}, 0, 0, 0);
        assertEquals(0, three.sim.look(three.cell(three.led())), "three stay dark");
        AdvancedVoltsTest nine = ring(9, new int[]{100}, 0, 0, 0);
        assertTrue(nine.sim.look(nine.cell(nine.led())) > 0, "9 V are enough for three");
        assertFalse(nine.burns());
        near("85", mA(on(sim("diode_led", 0)), "diode_led"), "10 ohms behind a switch");
        // glows from 0.2 mA, half at 5, brightest from 20
        assertEquals(0, Sim.brightness(0.00019));
        assertTrue(Sim.brightness(0.0002) > 0);
        assertEquals(Sim.brightness(0.02), Sim.brightness(0.05));
        assertTrue(Sim.brightness(0.018) < Sim.brightness(0.02));
        assertEquals(0.5, (double) Sim.brightness(0.005) / Sim.brightness(0.02), 0.05);
        for (int blue : new int[]{3, 4, 5}) {
            AdvancedVoltsTest weak = ring(3, new int[]{330}, blue);
            assertTrue(weak.current() < 0.5, "a 3 V battery is not enough for colour " + blue);
        }
        // side by side: 165 ohms
        Part battery = add("battery", 2, 2, 5), a = add("resistor", 14, 2, 330), b = add("resistor", 14, 8, 330), ground = d.add("ground", 30, 20);
        d.wire(battery, "+", a, "A").wire(battery, "+", b, "A").wire(a, "B", ground, "0V").wire(b, "B", ground, "0V").wire(battery, "-", ground, "0V");
        run();
        near("30", mA(a) + mA(b), "side by side");
    }

    private static List<List<String>> topicTable(String id, String first, String second) {
        return AdvancedFactsTest.topic(id).elements.stream().filter(GuidePage.Table.class::isInstance).map(GuidePage.Table.class::cast)
                .filter(t -> t.headers().get(0).equals(first) && t.headers().get(1).equals(second)).findFirst().orElseThrow().rows();
    }

    private static double mA(Sim s, String type) {
        return Math.abs(s.amps(cells(s, type).getFirst())) * 1000;
    }

    private static Sim on(Sim s) {
        s.use(cells(s, "switch").getFirst(), 1);
        s.settle();
        return s;
    }

    @Test
    void slidersAndDividers() {
        for (List<String> r : table("pot", "t.load")) {
            AdvancedVoltsTest t = new AdvancedVoltsTest();
            Part battery = t.add("battery", 2, 2, 5), pot = t.add("pot", 14, 2, 10_000), ground = t.d.add("ground", 40, 20);
            t.d.wire(battery, "+", pot, "A").wire(pot, "B", ground, "0V").wire(battery, "-", ground, "0V");
            if (!r.get(0).equals("-")) {
                Part load = t.add("resistor", 28, 8, ohms(r.get(0)));
                t.d.wire(pot, "W", load, "A").wire(load, "B", ground, "0V");
            }
            t.run();
            near(r.get(1), t.volts(pot, "W"), r.toString());
        }
        for (List<String> r : table("pot", "W")) {
            Sim s = sim("pot", 1);
            s.set(cells(s, "pot").getFirst(), Integer.parseInt(r.get(0)));
            s.settle();
            near(r.get(1), mA(s, "diode_led"), "dimmer " + r);
        }
        Sim direct = sim("pot", 0);
        near("0.5", mA(direct, "pot"), "through the track");
        // 12 V, 10 k and 6.8 k
        Part battery = add("battery", 2, 2, 12), up = add("resistor", 14, 2, 10_000), down = add("resistor", 26, 2, 6_800), ground = d.add("ground", 50, 20), adc = d.add("adc8", 40, 8);
        d.wire(battery, "+", up, "A").wire(up, "B", down, "A").wire(down, "B", ground, "0V").wire(battery, "-", ground, "0V").wire(up, "B", adc, "A");
        run();
        near("4.86", volts(up, "B"), "divider");
        assertEquals(248, cell(adc).out(0));
        assertEquals(20.6, 248 / 12.0, 0.1);
    }

    /** Switch, resistor, capacitor and a lamp that reads the volts. */
    private Part[] late(int ohms, int microfarads) {
        Part sw = d.add("switch", 2, 2), r = add("resistor", 14, 2, ohms), c = add("capacitor", 28, 8, microfarads), g = d.add("ground", 50, 20), lamp = d.add("led", 40, 2);
        d.wire(sw, "Y", r, "A").wire(r, "B", c, "A").wire(c, "B", g, "0V").wire(r, "B", lamp, "A");
        run();
        return new Part[]{sw, c, lamp};
    }

    private static int untilLamp(int ohms, int microfarads, int wanted) {
        AdvancedVoltsTest t = new AdvancedVoltsTest();
        Part[] p = t.late(ohms, microfarads);
        t.sim.use(t.cell(p[0]), 1);
        t.sim.settle();
        if (wanted == 0) {
            ticks(t.sim, 99);
            t.sim.use(t.cell(p[0]), 1);
        }
        int n = 0;
        while (t.cell(p[2]).in(0) != wanted) {
            t.sim.tick();
            assertTrue(++n < 1000);
        }
        return n;
    }

    @Test
    void capacitorsTakeTheirTime() {
        Part[] p = late(10_000, 100);
        sim.use(cell(p[0]), 1);
        int at = 0;
        for (List<String> r : table("capacitor", "t.second")) {
            int then = (int) (20 * Double.parseDouble(r.get(0)));
            ticks(sim, then - at);
            at = then;
            near(r.get(1), volts(p[1], "A"), r.toString());
            String text = java.util.Map.of("p.40", "39", "p.63", "63", "p.86", "86", "p.95", "95", "p.99", "99").get(r.get(2).substring(r.get(2).length() - 4));
            near(text, volts(p[1], "A") * 20, r.toString());
        }
        sim.reset();
        assertEquals(0, volts(p[1], "A"), 0.01, "a restart empties it");
        for (List<String> r : table("capacitor", "\u03A9")) {
            int expected = Integer.parseInt(r.get(3).substring(r.get(3).lastIndexOf('.') + 1));
            assertEquals(expected, untilLamp(ohms(r.get(0)), Integer.parseInt(r.get(1)), 1), r.toString());
        }
        assertEquals(19, untilLamp(10_000, 100, 0), "on the way down");

        Sim fade = sim("capacitor", 0);
        AdvancedFactsTest.press(fade, "T");
        ticks(fade, 63);
        assertTrue(fade.look(cells(fade, "diode_led").getFirst()) > 0);
        ticks(fade, 1);
        assertEquals(0, fade.look(cells(fade, "diode_led").getFirst()), "after 64 ticks");
    }

    @Test
    void capacitorsWithoutAResistorAndSideBySide() {
        Part sw = d.add("switch", 2, 2), c = add("capacitor", 28, 8, 100), g = d.add("ground", 50, 20);
        d.wire(sw, "Y", c, "A").wire(c, "B", g, "0V");
        run();
        sim.use(cell(sw), 1);
        sim.tick();
        assertEquals(5, volts(c, "A"), 0.05, "full after one tick");

        AdvancedVoltsTest two = new AdvancedVoltsTest(), one = new AdvancedVoltsTest();
        Part[] p = one.late(10_000, 200);
        Part extra = two.add("capacitor", 28, 16, 100);
        Part s2 = two.d.add("switch", 2, 2), r = two.add("resistor", 14, 2, 10_000), c2 = two.add("capacitor", 28, 8, 100), g2 = two.d.add("ground", 50, 20);
        two.d.wire(s2, "Y", r, "A").wire(r, "B", c2, "A").wire(c2, "B", g2, "0V").wire(r, "B", extra, "A").wire(extra, "B", g2, "0V");
        two.run();
        two.sim.use(two.cell(s2), 1);
        ticks(two.sim, 40); // RC is now two seconds
        near("63", two.volts(c2, "A") * 20, "100 and 100 make 200");
        assertEquals(200, p[1].param);
    }

    @Test
    void aNotGateBlinksWithACapacitor() {
        Part not = d.add("not", 10, 4), r = add("resistor", 10, 10, 10_000), c = add("capacitor", 28, 14, 100), g = d.add("ground", 50, 20), lamp = d.add("led", 40, 2);
        d.wire(not, "Y", r, "B").wire(r, "A", not, "A").wire(r, "A", c, "A").wire(c, "B", g, "0V").wire(not, "Y", lamp, "A");
        run();
        ticks(sim, 60);
        int ups = 0, first = 0, last = 0, before = cell(lamp).in(0);
        for (int i = 0; i < 400; i++) {
            sim.tick();
            int now = cell(lamp).in(0);
            if (now > before) {
                ups++;
                first = first == 0 ? i : first;
                last = i;
            }
            before = now;
            double v = volts(c, "A");
            assertTrue(v > 1.7 && v < 3.3, "between 2 and 3 volts: " + v);
        }
        assertEquals(17, (double) (last - first) / (ups - 1), 1);
    }

    @Test
    void diodesTakeTheirToll() {
        double before = 0;
        for (List<String> r : table("diode", "mA")) {
            double wanted = Double.parseDouble(r.get(0));
            int ohms = wanted < 0.1 ? 100_000 : wanted < 1 ? 10_000 : wanted < 10 ? 1_000 : wanted < 20 ? 330 : 100;
            AdvancedVoltsTest t = new AdvancedVoltsTest();
            Part battery = t.add("battery", 2, 2, 5), res = t.add("resistor", 14, 2, ohms), diode = t.d.add("diode", 28, 2), g = t.d.add("ground", 50, 20);
            t.d.wire(battery, "+", res, "A").wire(res, "B", diode, "A").wire(diode, "K", g, "0V").wire(battery, "-", g, "0V");
            t.run();
            near(r.get(0), t.mA(res), r.toString());
            near(r.get(1), t.volts(diode, "A"), r.toString());
            assertTrue(t.volts(diode, "A") > before);
            before = t.volts(diode, "A");
        }
        // the wrong way round nothing flows
        Part battery = add("battery", 2, 2, 24), diode = d.add("diode", 14, 2), res = add("resistor", 28, 2, 330), g = d.add("ground", 50, 20);
        d.wire(battery, "+", diode, "K").wire(diode, "A", res, "A").wire(res, "B", g, "0V").wire(battery, "-", g, "0V");
        run();
        assertEquals(0, mA(res), 0.001);
    }

    @Test
    void transistorsOpenAndShut() {
        Sim npn = on(sim("npn", 0));
        near("9.2", mA(npn, "diode_led"), "LED of the NPN");
        near("0.43", Math.abs(npn.amps(cells(npn, "resistor").stream().filter(c -> c.part().param == 10_000).findFirst().orElseThrow())) * 1000, "into B");
        near("9.2", mA(sim("pnp", 0), "diode_led"), "LED of the PNP");
        assertEquals(0, mA(on(sim("pnp", 0)), "diode_led"), 0.01);
        near("10", mA(on(sim("pnp", 1)), "diode_led"), "12 V");
        assertEquals(0, mA(sim("pnp", 1), "diode_led"), 0.01);
        // the base resistor and what the transistor lets through at most
        for (List<String> r : table("npn", "R (\u03A9)")) {
            AdvancedVoltsTest t = new AdvancedVoltsTest();
            Part sw = t.d.add("switch", 2, 14), base = t.add("resistor", 12, 14, ohms(r.get(0))), tr = t.d.add("npn", 28, 12), g = t.d.add("ground", 50, 30);
            Part battery = t.add("battery", 2, 2, 24), load = t.add("resistor", 14, 2, 10);
            t.d.wire(sw, "Y", base, "A").wire(base, "B", tr, "B").wire(tr, "E", g, "0V").wire(battery, "+", load, "A").wire(load, "B", tr, "C").wire(battery, "-", g, "0V");
            t.run();
            t.sim.use(t.cell(sw), 1);
            t.sim.settle();
            // the book counts with 0.7 V at B and an output without resistance
            assertEquals(4.3 / ohms(r.get(0)) * 1000, t.mA(base), 0.06 * t.mA(base), r.toString());
            assertEquals(4.3 / ohms(r.get(0)) * 1000, Double.parseDouble(r.get(1).replaceAll("[^0-9.]", "")), 0.005, r.toString());
            double gain = t.mA(load) / t.mA(base);
            assertTrue(gain > 99 && gain < 107, r + " gain " + gain);
            assertEquals(Double.parseDouble(r.get(2).replaceAll("[^0-9]", "")), t.mA(load), Double.parseDouble(r.get(2).replaceAll("[^0-9]", "")) * 0.15, r.toString());
        }
    }

    @Test
    void transistorsWithoutTheRightNeighbours() {
        // no resistor at the base: the switch is pulled down to about 0.8 V
        Part sw = d.add("switch", 2, 14), tr = d.add("npn", 28, 12), g = d.add("ground", 50, 30), battery = add("battery", 2, 2, 5), load = add("resistor", 14, 2, 470);
        d.wire(sw, "Y", tr, "B").wire(tr, "E", g, "0V").wire(battery, "+", load, "A").wire(load, "B", tr, "C").wire(battery, "-", g, "0V");
        run();
        assertEquals(5, volts(tr, "C"), 0.05, "shut");
        sim.use(cell(sw), 1);
        sim.settle();
        assertEquals(0.8, volts(tr, "B"), 0.1);
        assertEquals(10, mA(load), 1);
        assertTrue(volts(tr, "C") < 0.1, "fully open: " + volts(tr, "C"));

        // a PNP at 12 V with 5 V or 0 V at its base: 10 mA both times
        AdvancedVoltsTest t = new AdvancedVoltsTest();
        Part key = t.d.add("switch", 2, 14), base = t.add("resistor", 12, 14, 10_000), pnp = t.d.add("pnp", 28, 12), ground = t.d.add("ground", 50, 30);
        Part twelve = t.add("battery", 2, 2, 12), res = t.add("resistor", 40, 20, 1000), led = t.d.add("diode_led", 52, 20);
        t.d.wire(key, "Y", base, "A").wire(base, "B", pnp, "B").wire(twelve, "+", pnp, "E").wire(twelve, "-", ground, "0V")
                .wire(pnp, "C", res, "A").wire(res, "B", led, "A").wire(led, "K", ground, "0V");
        t.run();
        near("10", t.mA(led), "switch off");
        t.sim.use(t.cell(key), 1);
        t.sim.settle();
        near("10", t.mA(led), "switch on");
    }

    @Test
    void numbersBecomeVoltsAndBack() {
        for (List<String> r : table("adc8", "V")) {
            AdvancedVoltsTest t = new AdvancedVoltsTest();
            double v = Double.parseDouble(r.get(0));
            Part battery = t.add("battery", 2, 2, v > 5 ? 12 : 5), pot = t.add("pot", 14, 2, 10_000), g = t.d.add("ground", 50, 30), adc = t.d.add("adc8", 40, 8);
            t.d.wire(battery, "+", pot, "A").wire(pot, "B", g, "0V").wire(battery, "-", g, "0V").wire(v > 5 ? battery : pot, v > 5 ? "+" : "W", adc, "A");
            t.run();
            t.sim.set(t.cell(pot), (int) Math.round(v * 51));
            t.sim.settle();
            assertEquals(Integer.parseInt(r.get(1)), t.cell(adc).out(0), 1, r.toString());
            assertEquals(Math.min(255, v * 51), Integer.parseInt(r.get(1)), 0.5, r.toString());
        }
        Sim s = sim("dac8", 0);
        for (List<String> r : topicTable("dac8", "D", "mA")) {
            s.set(cells(s, "dial").getFirst(), Integer.parseInt(r.get(0)));
            s.settle();
            near(r.get(1), mA(s, "diode_led"), r.toString());
        }
        int dac = s.netlist().nodes.stream().filter(n -> n.part().type.equals("dac8")).map(n -> n.top()).findFirst().orElseThrow();
        double top = 0;
        for (int net : s.netlist().portNet[dac]) {
            top = Math.max(top, s.netlist().analog[net] ? s.volts(net) : 0);
        }
        near("4.8", top, "255 with an LED at it");
        for (List<String> r : topicTable("dac8", "D", "V")) {
            AdvancedVoltsTest t = new AdvancedVoltsTest();
            Part number = t.add("const8", 2, 2, Integer.parseInt(r.get(0))), out = t.d.add("dac8", 12, 2), res = t.add("resistor", 28, 2, 1_000_000), g = t.d.add("ground", 50, 30);
            t.d.wire(number, "Y", out, "D").wire(out, "A", res, "A").wire(res, "B", g, "0V");
            t.run();
            near(r.get(1), t.volts(res, "A"), r.toString());
        }
    }

    @Test
    void groundStaysAtZero() {
        Part sw = d.add("switch", 2, 2), lamp = d.add("led", 30, 2), g = d.add("ground", 20, 12);
        d.wire(sw, "Y", lamp, "A").wire(sw, "Y", g, "0V");
        run();
        sim.use(cell(sw), 1);
        sim.settle();
        assertEquals(0, cell(lamp).in(0));
        Sim two = sim("ground", 1);
        assertTrue(two.look(cells(two, "diode_led").getFirst()) > 0, "all Grounds are one");
    }

    /** Between 2 and 3 V an input keeps what it had. */
    @Test
    void aGateRemembersBetweenTwoAndThreeVolts() {
        Sim s = sim("volts", 0);
        Sim.Cell pot = cells(s, "pot").getFirst(), lamp = cells(s, "led").getFirst();
        for (int w = 0; w <= 255; w++) {
            s.set(pot, w);
            s.settle();
            assertEquals(w > 153 ? 1 : 0, lamp.in(0), "up " + w);
        }
        for (int w = 255; w >= 0; w--) {
            s.set(pot, w);
            s.settle();
            assertEquals(w > 102 ? 1 : 0, lamp.in(0), "down " + w);
        }
    }
}
