package com.cem.create_circuit.client.guide;

import com.cem.create_circuit.logic.ColorCode;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.Draft;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.Part;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import static com.cem.create_circuit.client.guide.Stage.*;

/** The parts with volts and amps. The numbers in the tables were worked out with the simulator. */
final class AdvancedAnalog {

    private static final String OHM = " \u03A9", KILO = " k\u03A9";
    private static final int DARK = 0xFF121412, EMPTY = 0xFF24322C, BLUE_LIGHT = 0xFF7FB4FF;

    private AdvancedAnalog() {
    }

    static List<Topic> topics() {
        Topic resistor = resistor(), led = led(), pot = pot(), adc = adc();
        return List.of(volts(resistor, adc), battery(resistor), ground(), resistor, pot, capacitor(), diode(), led, npn(), pnp(), adc, dac(led));
    }

    // ---- the topics

    private static Topic volts(Topic resistor, Topic adc) {
        return Topic.of("volts", "battery")
                .scene("scene",
                        s -> {
                            fall(s, 40, 0.2, 6, "1 V");
                            fall(s, 112, 1, 34, "5 V");
                        },
                        s -> {
                            pipe(s, 26, 3, 40, "50 mA");
                            pipe(s, 60, 1, 14, "5 mA");
                        },
                        s -> {
                            pipe(s, 26, 1, 40, "100" + OHM);
                            pipe(s, 60, 1, 7, "1" + KILO);
                            narrow(s, 26, 8);
                            narrow(s, 60, 3.5);
                        },
                        s -> law(s, "1" + KILO, "5 V / 1000" + OHM, "= 5 mA", 30),
                        s -> law(s, "10" + KILO, "5 V / 10000" + OHM, "= 0.5 mA", 4))
                .text("what")
                .table("@t.word | @t.unit | @t.water",
                        "@w.volt | V | @w.volt.is", "@w.amp | A, mA | @w.amp.is", "@w.ohm | \u03A9, k\u03A9 | @w.ohm.is")
                .text("small")
                .heading("ring").text("ring.text")
                .heading("law").text("law.text")
                .table("V | \u03A9 | mA | @t.calc",
                        "5 | 1000 | 5 | 5 / 1000 = 0.005 A", "5 | 330 | 15 | 5 / 330 = 0.015 A", "5 | 10000 | 0.5 | 5 / 10000 = 0.0005 A",
                        "12 | 1000 | 12 | 12 / 1000 = 0.012 A")
                .note("law.trick")
                .heading("gate")
                .scene("level",
                        s -> {
                            double t = s.loop(4);
                            boolean on = t > 1.2 && t < 3.2;
                            s.wire(on ? LIVE : COPPER, 42, 42, 88, 42);
                            s.pic(on ? "switch_on" : "switch", 28, 42);
                            if (on) {
                                s.flow(30, 44, 42, 86, 42);
                            }
                            meter(s, 96, 17, 50, on ? 5 : 0);
                            s.text(on ? "5 V" : "0 V", 124, 42, on ? LIVE : MUTED);
                            s.at(t).hand(28, 42, t < 2.4 ? 1.2 : 3.2);
                        },
                        s -> {
                            double v = 5 * s.at(s.loop(6)).go(0.4, 4);
                            reads(s, v, v >= 3);
                        },
                        s -> {
                            double v = 5 - 5 * s.at(s.loop(6)).go(0.4, 4);
                            reads(s, v, v > 2);
                        })
                .text("gate.text")
                .tried(AdvancedAnalog::levels, "Y L", "W=0", "W=102", "W=128", "W=153", "W=154", "W=255")
                .text("gate.keep")
                .tried(AdvancedAnalog::levels, "Y L", "W=100 W=128", "W=200 W=128")
                .board("b.levels", AdvancedAnalog::levels)
                .heading("measure").text("measure.text")
                .heading("limits").text("limits.text")
                .example("first_led")
                .note("wrong")
                .see(resistor).see(adc);
    }

    private static Topic battery(Topic resistor) {
        return Topic.part("battery", "battery")
                .scene("scene",
                        s -> {
                            ring(s, "5 V", 330 + OHM, 0, 62, 90);
                            s.pic("lamp", 124, 42);
                            s.pic("cross", 76, 74 + Math.sin(s.t * 4), 0.7, 0);
                        },
                        s -> {
                            double t = s.loop(4.5);
                            boolean on = t > 1.2;
                            ring(s, "5 V", 330 + OHM, on ? 30 : 0, 62, 90);
                            s.box(61, 73 - 22 * (1 - s.at(t).go(0.5, 0.7)), 30, 2, COPPER);
                            if (on) {
                                s.flow(30, 124, 74, 22, 74);
                            }
                            s.pic(on ? "lamp_on" : "lamp", 124, 42);
                        },
                        s -> {
                            int i = (int) (s.loop(6) / 2);
                            ring(s, new String[]{"3 V", "5 V", "12 V"}[i], 330 + OHM, new double[]{10, 26, 70}[i]);
                            glow(s, 124, 42, new double[]{0.2, 0.55, 1}[i]);
                            s.text(new String[]{"3.5 mA", "9.4 mA", "30 mA"}[i], 82, 56, LIVE, 0.8);
                        },
                        s -> {
                            s.wire(COPPER, 22, 24, 22, 12, 124, 12, 124, 30);
                            s.wire(COPPER, 124, 54, 124, 74, 22, 74, 22, 60);
                            s.pic("resistor", 76, 12, 1.4, 0);
                            s.pic("battery", 22, 42, 1, 180);
                            s.column(14, 29, 16, 23, 0.8, GREEN);
                            s.pic("lamp", 124, 42);
                            s.pic("cross", 82, 42, 1 + 0.1 * Math.sin(s.t * 4), 0);
                        })
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how").text("how.inner")
                .heading("#table").text("table.text")
                .table("V | mA | @t.led", "1 | 0 | @r.off", "3 | 3.5 | @r.dim", "5 | 9.4 | @r.good", "12 | 30 | @r.full", "24 | 67 | @r.burns")
                .heading("#setting").text("setting")
                .practice()
                .heading("two").text("two.text")
                .board("b.two", AdvancedAnalog::twoBatteries)
                .heading("#use").text("use")
                .example("first_led")
                .note("wrong")
                .see(resistor);
    }

    private static Topic ground() {
        return Topic.part("ground", "ground")
                .scene("scene",
                        s -> {
                            double up = s.at(s.loop(4)).go(0.4, 1.6);
                            s.wire(COPPER, 40, 24, 40, 12, 90, 12);
                            s.wire(COPPER, 40, 60, 40, 66, 98, 66);
                            cell(s, 40, 42);
                            s.pic("ground", 98, 70);
                            s.text("0 V", 124, 68, GREEN);
                            s.box(75, 14, 8, 50, EMPTY);
                            s.column(75, 14, 8, 50, up, LIVE);
                            s.text(f("%.0f V", 5 * up), 110, 12, LIVE);
                        },
                        s -> {
                            s.wire(COPPER, 24, 24, 24, 12, 120, 12, 120, 28);
                            s.wire(COPPER, 24, 58, 24, 64);
                            s.wire(COPPER, 120, 54, 120, 64);
                            for (int x = 38; x < 108; x += 8) {
                                s.box(x, 71, 4, 1, DIM);
                            }
                            s.flow(26, 24, 24, 24, 12, 120, 12, 120, 28);
                            s.flow(26, 110, 71, 34, 71);
                            cell(s, 24, 41);
                            s.pic("resistor", 72, 12);
                            s.pic("lamp_on", 120, 41);
                            s.pic("ground", 24, 70);
                            s.pic("ground", 120, 70);
                        },
                        s -> toGround(s, true),
                        s -> toGround(s, false))
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how").text("without")
                .heading("#table").tried("Y", "A=0", "A=1")
                .practice()
                .heading("#use").text("use")
                .board("b.two", AdvancedAnalog::twoGrounds)
                .note("wrong");
    }

    private static Topic resistor() {
        return Topic.part("resistor", "resistor")
                .scene("scene",
                        s -> brakes(s, 330 + OHM, 34, 0.7, "9.4 mA"),
                        s -> brakes(s, "2.2" + KILO, 10, 0.25, "1.5 mA"),
                        s -> brakes(s, "10" + KILO, 4, 0.05, "0.3 mA"))
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .heading("calc")
                .scene("calc",
                        s -> shares(s, 0, false),
                        s -> shares(s, s.at(s.loop(5)).go(0.6, 1.2), false),
                        s -> shares(s, 1, true))
                .text("calc.text").text("calc.nine")
                .table("V | \u03A9 | mA", "5 | 330 | 9.4", "9 | 680 | 10", "12 | 1000 | 10", "24 | 2200 | 10")
                .heading("#table").text("table.text")
                .table("\u03A9 | mA | @t.led", "10 | 279 | @r.burns", "47 | 63 | @r.burns", "68 | 44 | @r.edge", "100 | 30 | @r.full", "330 | 9.4 | @r.good",
                        "1000 | 3.2 | @r.dim", "10000 | 0.3 | @r.faint", "100000 | 0.03 | @r.off")
                .heading("#setting").text("setting")
                .heading("code")
                .scene("code",
                        s -> rings(s, 330, "330" + OHM),
                        s -> rings(s, 4700, "4.7" + KILO),
                        s -> rings(s, 10_000, "10" + KILO))
                .text("code.text")
                .table("#value | @t.colour", "0 | @c.0", "1 | @c.1", "2 | @c.2", "3 | @c.3", "4 | @c.4", "5 | @c.5", "6 | @c.6", "7 | @c.7", "8 | @c.8", "9 | @c.9")
                .practice()
                .tried("X Y Z", "A=0", "A=1")
                .heading("several").text("several.text")
                .heading("#use").text("use")
                .note("wrong");
    }

    private static Topic pot() {
        return Topic.part("pot", "pot")
                .scene("scene",
                        s -> slider(s, 128 - 128 * s.at(s.loop(4)).go(0.6, 1.4)),
                        s -> slider(s, 128 + 127 * s.at(s.loop(4)).go(0.6, 1.4)),
                        s -> slider(s, 127.5 - 127.5 * Math.cos(s.t)))
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .heading("#table").text("table.text")
                .tried("Y", "W=0", "W=51", "W=102", "W=128", "W=153", "W=204", "W=255")
                .heading("divider")
                .scene("divider",
                        s -> divider(s, "5 V", "10" + KILO, "10" + KILO, "2.5 V", false),
                        s -> divider(s, "12 V", "10" + KILO, "6.8" + KILO, "4.9 V", false),
                        s -> divider(s, "5 V", "10" + KILO, "10" + KILO, "1.7 V", true))
                .text("divider.text").text("divider.load")
                .table("@t.load | W | #meaning", "- | 2.5 V | @l.none", "100 k\u03A9 | 2.4 V | @l.little", "10 k\u03A9 | 2.0 V | @l.some", "1 k\u03A9 | 0.7 V | @l.much")
                .heading("#setting").text("setting").text("turn")
                .practice()
                .heading("#use").text("use")
                .board("b.dimmer", AdvancedAnalog::dimmer)
                .table("W | mA | @t.led", "0 | 0 | @r.off", "64 | 0 | @r.off", "128 | 1.1 | @r.dim", "192 | 3.5 | @r.half", "255 | 9.0 | @r.good")
                .note("wrong");
    }

    private static Topic capacitor() {
        return Topic.part("capacitor", "capacitor")
                .scene("scene",
                        s -> {
                            double t = s.loop(4.5), e = Math.exp(-t * 1.2);
                            s.wire(COPPER, 34, 42, 96, 42);
                            s.dots("dot", 45 * (1 - e), 13, 34, 42, 96, 42);
                            cell(s, 22, 42);
                            s.pic("resistor", 64, 42, 1.4, 0);
                            store(s, 114, 1 - e);
                        },
                        s -> {
                            s.wire(COPPER, 34, 42, 58, 42);
                            s.wire(COPPER, 72, 42, 96, 42);
                            s.pic("cross", 65, 42 + Math.sin(s.t * 3), 0.7, 0);
                            cell(s, 22, 42);
                            store(s, 114, 1);
                        },
                        s -> {
                            double e = Math.exp(-s.loop(4.5));
                            s.wire(COPPER, 42, 42, 112, 42);
                            s.dots("dot", 60 * (1 - e), 13, 42, 42, 112, 42);
                            store(s, 28, e);
                            s.pic("resistor", 76, 42, 1.4, 0);
                            glow(s, 124, 42, e > 0.36 ? e : 0);
                        })
                .text("what")
                .heading("#pins").pins()
                .heading("inside")
                .scene("inside",
                        s -> plates(s, s.loop(5), true),
                        s -> {
                            plates(s, 9, true);
                            double x = 14 + 30 * Math.abs(Math.sin(s.t * 1.5));
                            s.pic("dot_blue", x, 39);
                            s.pic("dot", W - x, 39);
                        },
                        s -> plates(s, s.loop(5), false))
                .text("inside.text")
                .heading("time")
                .scene("time",
                        s -> {
                            graph(s);
                            curve(s, 1, LIVE);
                            s.box(52, 15, 0.6, 50, GREEN);
                            s.text("1 s", 52, 72, GREEN, 0.7);
                            if (s.loop(6) > 1) {
                                s.text("3.2 V", 72, 40, GREEN, 0.8);
                            }
                        },
                        s -> {
                            graph(s);
                            curve(s, 1, LIVE);
                            s.box(30, 35, 110, 0.6, GREEN);
                            s.text("3 V", 16, 35, GREEN, 0.7);
                            s.pic(s.loop(6) > 0.92 ? "lamp_on" : "lamp", 124, 50, 0.8, 0);
                        },
                        s -> {
                            graph(s);
                            curve(s, 1, LIVE);
                            curve(s, 2.2, BLUE_LIGHT);
                            s.text("100 \u00B5F", 72, 10, LIVE, 0.7);
                            s.text("220 \u00B5F", 116, 50, BLUE_LIGHT, 0.7);
                        })
                .text("time.text")
                .table("@t.second | V | @t.full", "0.5 | 2.0 | @p.40", "1 | 3.1 | @p.63", "2 | 4.3 | @p.86", "3 | 4.7 | @p.95", "5 | 5.0 | @p.99")
                .text("time.lamp")
                .table("\u03A9 | \u00B5F | R x C | @t.lamp", "1 k | 100 | 0.1 s | @d.2", "10 k | 10 | 0.1 s | @d.2", "10 k | 100 | 1 s | @d.19", "100 k | 100 | 10 s | @d.184",
                        "10 k | 1000 | 10 s | @d.184")
                .heading("#how").text("how")
                .heading("#setting").text("setting")
                .practice()
                .text("fade")
                .tried("Y", "T! ~5", "T! ~30", "T! ~60", "T! ~70")
                .heading("#use").text("use")
                .board("b.slow", AdvancedAnalog::slowLamp)
                .text("slow.text")
                .tried(AdvancedAnalog::slowLamp, "L", "A=1", "A=1 ~18", "A=1 ~19", "A=1 ~99 A=0 ~18", "A=1 ~99 A=0 ~19")
                .text("blink")
                .example("rc_blinker").example("transistor_blinker")
                .note("wrong");
    }

    private static Topic diode() {
        return Topic.part("diode", "diode")
                .scene("scene",
                        s -> {
                            s.wire(LIVE, 14, 42, 138, 42);
                            s.flow(30, 14, 42, 138, 42);
                            s.pic("diode", 76, 42, 2, 0);
                            s.text("A", 50, 28, TEXT, 0.8);
                            s.text("K", 102, 28, TEXT, 0.8);
                            s.pic("check", 76, 66);
                        },
                        s -> {
                            s.wire(COPPER, 14, 42, 138, 42);
                            for (int i = 0; i < 4; i++) {
                                s.pic("dot", 16 + i * 11 + 2 * Math.sin(s.t * 5), 42);
                            }
                            s.pic("diode", 76, 42, 2, 180);
                            s.text("K", 50, 28, TEXT, 0.8);
                            s.text("A", 102, 28, TEXT, 0.8);
                            s.pic("cross", 76, 66);
                        },
                        s -> either(s, true),
                        s -> either(s, false))
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .scene("drop",
                        s -> toll(s, 1, "4.3 V", 4.3),
                        s -> toll(s, 2, "3.7 V", 3.7))
                .text("drop.text")
                .table("mA | @t.drop", "0.04 | 0.52 V", "0.4 | 0.57 V", "4 | 0.63 V", "13 | 0.66 V", "43 | 0.69 V")
                .heading("#table").tried("Y", "A=0 B=0", "A=1 B=0", "A=0 B=1", "A=1 B=1")
                .practice()
                .text("without")
                .heading("#use").text("use")
                .note("wrong");
    }

    private static Topic led() {
        return Topic.part("diode_led", "diode_led")
                .scene("scene",
                        s -> {
                            row(s, true, true, 0.6, 30);
                            s.text("9.4 mA", 48, 66, LIVE, 0.8);
                        },
                        s -> {
                            row(s, true, false, 0, 0);
                            s.pic("cross", 100, 18);
                            s.text("0 mA", 48, 66, MUTED, 0.8);
                        },
                        s -> {
                            double t = s.loop(4);
                            boolean burnt = t > 1.4;
                            row(s, false, true, burnt ? 0 : 1, burnt ? 0 : 90);
                            if (burnt) {
                                s.pic("cross", 100, 42);
                                s.pic("smoke", 100, 26 - 4 * Math.min(2, t - 1.4), 1, 0);
                            }
                            s.text(burnt ? "0 mA" : "> 50 mA", 50, 66, RED, 0.8);
                        },
                        s -> {
                            int i = (int) (s.loop(6) / 2);
                            row(s, true, true, new double[]{0.22, 0.5, 1}[i], new double[]{6, 18, 60}[i]);
                            s.text(new String[]{"1 mA", "5 mA", "20 mA"}[i], 48, 66, LIVE, 0.8);
                        })
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how").text("light")
                .heading("colours").text("colours.text")
                .table("V | mA | @t.colour", "1.9 | 9.4 | @k.0", "2.0 | 9.1 | @k.1", "2.1 | 8.8 | @k.2", "3.0 | 6.1 | @k.3", "3.0 | 6.1 | @k.4", "3.1 | 5.8 | @k.5")
                .heading("size").text("size.text")
                .table("V | \u03A9 | mA", "5 | 330 | 9.4", "9 | 680 | 10", "12 | 1000 | 10", "24 | 2200 | 10")
                .heading("burn").text("burn.text")
                .tried(AdvancedAnalog::burning, "Y", "A=1", "A=1 ~4", "A=1 ~5")
                .board("b.burn", AdvancedAnalog::burning)
                .text("repair")
                .heading("#setting").text("setting")
                .practice()
                .tried("Y Z", "A=0", "A=1")
                .heading("row").text("row.text")
                .heading("#use").text("use")
                .example("first_led")
                .note("wrong");
    }

    private static Topic npn() {
        return Topic.part("npn", "npn")
                .scene("scene",
                        s -> below(s, false),
                        s -> {
                            double t = s.loop(4.5);
                            below(s, t > 1.2);
                            s.at(t).hand(20, 46, 1.2);
                        },
                        s -> below(s, s.blink(2)))
                .text("what")
                .heading("#pins").pins()
                .heading("inside")
                .scene("inside",
                        s -> valve(s, 0, 0, "0 V", "", "C", "E"),
                        s -> valve(s, 0, 0, f("%.1f V", 0.5 * s.at(s.loop(4)).go(0.5, 2)), "0 mA", "C", "E"),
                        s -> valve(s, 0.35, 10, "0.7 V", "1 : 100", "C", "E"),
                        s -> valve(s, 0.95, 24, "0.75 V", "", "C", "E"))
                .text("inside.text")
                .text("states")
                .table("B | C-E | @t.state", "0 V | 5 V | @s.off", "0.6 V | 5 V | @s.begin", "0.7 V | 1-4 V | @s.half", "0.75 V | 0.1 V | @s.on")
                .heading("base").text("base.why").text("base.text")
                .table("R (\u03A9) | B | @t.most", "1 k | 4.3 mA | 430 mA", "10 k | 0.43 mA | 43 mA", "47 k | 0.09 mA | 9 mA", "100 k | 0.04 mA | 4 mA")
                .heading("#how").text("how")
                .practice()
                .tried("Y", "A=0", "A=1")
                .text("numbers")
                .heading("not")
                .scene("not",
                        s -> turned(s, false),
                        s -> turned(s, true))
                .text("not.text")
                .board("b.not", AdvancedAnalog::inverter)
                .tried(AdvancedAnalog::inverter, "Y", "A=0", "A=1")
                .heading("#use").text("use")
                .example("transistor_nand").example("transistor_blinker")
                .note("wrong");
    }

    private static Topic pnp() {
        return Topic.part("pnp", "pnp")
                .scene("scene",
                        s -> above(s, false, "5 V", true),
                        s -> {
                            double t = s.loop(4.5);
                            above(s, t > 1.2, "5 V", t <= 1.2);
                            s.at(t).hand(20, 34, 1.2);
                        },
                        s -> above(s, s.blink(2), "5 V", !s.blink(2)))
                .text("what")
                .heading("#pins").pins()
                .heading("inside")
                .scene("inside",
                        s -> valve(s, 0, 0, "5 V", "", "E  5 V", "C"),
                        s -> valve(s, 0.35, -10, "4.3 V", "1 : 100", "E  5 V", "C"),
                        s -> valve(s, 0.95, -24, "4.25 V", "", "E  5 V", "C"),
                        s -> valve(s, 0.35, -10, "11.3 V", "", "E 12 V", "C"))
                .text("inside.text")
                .table("E | B | @t.state", "5 V | 5 V | @s.off", "5 V | 4.3 V | @s.on", "12 V | 12 V | @s.off", "12 V | 5 V | @s.on")
                .heading("compare").text("compare.text")
                .table("- | NPN | PNP", "@m.opens | B: 0.7 V | B: E - 0.7 V", "@m.e | 0 V | +", "@m.load | + ... C | C ... 0 V")
                .practice()
                .tried("Y", "A=0", "A=1")
                .text("numbers")
                .heading("twelve")
                .scene("twelve",
                        s -> {
                            double t = s.loop(4.5);
                            above(s, t > 1.2, "12 V", true);
                            s.at(t).hand(20, 34, 1.2);
                            if (t > 1.6) {
                                s.pic("cross", 134, 58);
                            }
                        },
                        s -> helped(s, false),
                        s -> {
                            double t = s.loop(4.5);
                            helped(s, t > 1.2);
                            s.at(t).hand(20, 62, 1.2);
                        })
                .text("twelve.text")
                .board("b.high", AdvancedAnalog::highSide)
                .tried(AdvancedAnalog::highSide, "Y", "A=0", "A=1")
                .heading("#use").text("use")
                .note("wrong");
    }

    private static Topic adc() {
        return Topic.part("adc8", "chip")
                .scene("scene",
                        s -> {
                            double v = 2.5 - 2.5 * Math.cos(s.t * 0.9);
                            measured(s, v, f("%.1f V", v));
                        },
                        s -> {
                            s.text("3 V x 51 = 153", 76, 22, TEXT);
                            Draw.bits(s, (int) (153 * s.at(s.loop(4)).go(0.3, 1.5)), 76, 52);
                        },
                        s -> measured(s, 5, f("%.0f V", 5 + 7 * s.at(s.loop(4)).go(0.5, 1.5))))
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how").text("how.when")
                .heading("#table")
                .table("V | D | @t.calc", "0 | 0 | 0 x 51", "1 | 51 | 1 x 51", "2 | 102 | 2 x 51", "2.5 | 128 | 2.5 x 51 = 127.5", "3 | 153 | 3 x 51", "4 | 204 | 4 x 51",
                        "5 | 255 | 5 x 51", "12 | 255 | @t.most")
                .text("back")
                .practice()
                .tried("Y", "W=0", "W=64", "W=128", "W=192", "W=255")
                .heading("more").text("more.text")
                .heading("#use").text("use")
                .board("b.alarm", AdvancedAnalog::alarm)
                .tried(AdvancedAnalog::alarm, "Y L", "W=100", "W=179", "W=181", "W=255")
                .text("speed")
                .note("wrong");
    }

    private static Topic dac(Topic led) {
        return Topic.part("dac8", "chip")
                .scene("scene",
                        s -> {
                            int n = (int) Math.round(127.5 - 127.5 * Math.cos(s.t * 0.9));
                            Draw.block(s, "/ 51", null, 62, 40, 44, 30, "D", "A", n);
                            meter(s, 104, 15, 50, n / 51.0);
                            s.text(f("%.1f V", n / 51.0), 130, 40, LIVE, 0.9);
                        },
                        s -> {
                            int n = new int[]{128, 192, 255}[(int) (s.loop(6) / 2)];
                            Draw.bits(s, n, 76, 24);
                            s.text(n + " / 51 = " + f("%.1f V", n / 51.0), 76, 60, LIVE);
                        },
                        s -> {
                            int n = (int) (s.loop(5) / 5 * 256);
                            Draw.block(s, "/ 51", null, 60, 40, 40, 30, "D", "A", n);
                            s.wire(n > 90 ? LIVE : COPPER, 94, 40, 118, 40);
                            s.pic("resistor", 104, 40);
                            glow(s, 130, 40, n > 90 ? (n - 80) / 175.0 : 0);
                        })
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how").text("load")
                .heading("#table")
                .table("D | V | @t.calc", "0 | 0 | 0 / 51", "51 | 1 | 51 / 51", "102 | 2 | 102 / 51", "128 | 2.5 | 128 / 51 = 2.51", "153 | 3 | 153 / 51", "204 | 4 | 204 / 51",
                        "255 | 5 | 255 / 51")
                .practice()
                .text("glow")
                .tried("Y", "D=0", "D=90", "D=91", "D=128", "D=255")
                .table("D | mA | @t.led", "100 | 0.6 | @r.faint", "128 | 2.0 | @r.dim", "192 | 5.3 | @r.half", "255 | 8.8 | @r.good")
                .heading("round").text("round.text")
                .board("b.round", AdvancedAnalog::roundTrip)
                .tried(AdvancedAnalog::roundTrip, "Y L", "D=0", "D=100", "D=153", "D=154", "D=255")
                .heading("#use").text("use")
                .note("wrong")
                .see(led);
    }

    // ---- the boards

    private static Draft draft(String name, int size) {
        return new Draft(name, size, Examples.SOURCE);
    }

    /** A slider makes the voltage, a lamp shows what a gate reads. */
    private static Design levels() {
        Draft d = draft("What a gate reads", 0);
        Part battery = d.add("battery", 3, 4).rot(1), pot = d.add("pot", 11, 3).label("W"), adc = d.add("adc8", 17, 14);
        Part number = d.add("probe", 27, 14).label("Y"), lamp = d.add("led", 27, 7).param(1).label("L");
        d.wire(battery, "+", pot, "A").wire(pot, "B", battery, "-").wire(pot, "W", adc, "A").wire(adc, "D", number, "A").wire(pot, "W", lamp, "A");
        return d.design;
    }

    private static Design twoBatteries() {
        Draft d = draft("Two batteries in a row", 0);
        Part upper = d.add("battery", 3, 3).rot(1), lower = d.add("battery", 3, 11).rot(1);
        Part ohms = d.add("resistor", 11, 2).param(1000), led = d.add("diode_led", 23, 8).rot(1).param(2), ground = d.add("ground", 14, 17);
        d.wire(upper, "-", lower, "+").wire(upper, "+", ohms, "A").wire(ohms, "B", led, "A").wire(led, "K", lower, "-").wire(lower, "-", ground, "0V");
        return d.design;
    }

    private static Design twoGrounds() {
        Draft d = draft("Two grounds", 0);
        Part battery = d.add("battery", 3, 5).rot(1), first = d.add("ground", 3, 15);
        Part ohms = d.add("resistor", 11, 4), led = d.add("diode_led", 24, 6).rot(1).param(1), second = d.add("ground", 24, 15);
        d.wire(battery, "-", first, "0V").wire(battery, "+", ohms, "A").wire(ohms, "B", led, "A").wire(led, "K", second, "0V");
        return d.design;
    }

    private static Design dimmer() {
        Draft d = draft("Dimmer", 0);
        Part battery = d.add("battery", 3, 4).rot(1), pot = d.add("pot", 9, 3).param(1000).label("W");
        Part ohms = d.add("resistor", 17, 7), led = d.add("diode_led", 27, 9).rot(1).param(1).label("Y"), ground = d.add("ground", 14, 17);
        d.wire(battery, "+", pot, "A").wire(pot, "B", ground, "0V").wire(battery, "-", ground, "0V").wire(pot, "W", ohms, "A");
        d.wire(ohms, "B", led, "A").wire(led, "K", ground, "0V");
        return d.design;
    }

    /** The lamp follows the switch almost a second later. */
    private static Design slowLamp() {
        Draft d = draft("Late lamp", 0);
        Part sw = d.add("switch", 2, 5).label("A"), ohms = d.add("resistor", 9, 5).param(10_000);
        Part farads = d.add("capacitor", 18, 10).rot(1).param(100), ground = d.add("ground", 21, 18), lamp = d.add("led", 27, 5).param(1).label("L");
        d.wire(sw, "Y", ohms, "A").wire(ohms, "B", farads, "A").wire(farads, "B", ground, "0V").wire(ohms, "B", lamp, "A");
        return d.design;
    }

    private static Design burning() {
        Draft d = draft("Too small a resistor", 0);
        Part sw = d.add("switch", 2, 9).label("A"), ohms = d.add("resistor", 9, 9).param(10);
        Part led = d.add("diode_led", 18, 9).label("Y"), ground = d.add("ground", 27, 16);
        d.wire(sw, "Y", ohms, "A").wire(ohms, "B", led, "A").wire(led, "K", ground, "0V");
        return d.design;
    }

    private static Design inverter() {
        Draft d = draft("NOT from one transistor", 0);
        Part battery = d.add("battery", 3, 3).rot(1), pull = d.add("resistor", 10, 3).param(1000);
        Part sw = d.add("switch", 2, 13).label("A"), base = d.add("resistor", 9, 13).param(10_000), t = d.add("npn", 19, 12);
        Part ground = d.add("ground", 21, 18), lamp = d.add("led", 27, 6).param(2).label("Y");
        d.wire(battery, "+", pull, "A").wire(pull, "B", t, "C").wire(t, "C", lamp, "A").wire(sw, "Y", base, "A").wire(base, "B", t, "B");
        d.wire(t, "E", ground, "0V").wire(battery, "-", ground, "0V");
        return d.design;
    }

    /** 5 V from a gate switch 12 V: an NPN pulls the base of the PNP down. */
    private static Design highSide() {
        Draft d = draft("12 V from a 5 V signal", 1);
        Part battery = d.add("battery", 3, 5).rot(1).param(12), up = d.add("resistor", 13, 8).param(10_000);
        Part high = d.add("pnp", 28, 6), down = d.add("resistor", 22, 14).rot(1).param(10_000);
        Part sw = d.add("switch", 2, 23).label("A"), base = d.add("resistor", 9, 23).param(10_000), low = d.add("npn", 20, 22);
        Part load = d.add("resistor", 34, 15).rot(1).param(1000), led = d.add("diode_led", 34, 22).rot(1).label("Y"), ground = d.add("ground", 26, 29);
        d.wire(battery, "+", high, "E").wire(battery, "+", up, "A").wire(up, "B", high, "B").wire(high, "B", down, "A").wire(down, "B", low, "C");
        d.wire(sw, "Y", base, "A").wire(base, "B", low, "B").wire(low, "E", ground, "0V").wire(battery, "-", ground, "0V");
        d.wire(high, "C", load, "A").wire(load, "B", led, "A").wire(led, "K", ground, "0V");
        return d.design;
    }

    private static Design alarm() {
        Draft d = draft("Alarm at 3.5 V", 0);
        Part battery = d.add("battery", 3, 4).rot(1), pot = d.add("pot", 11, 3).label("W"), adc = d.add("adc8", 10, 12);
        Part watch = d.add("threshold", 19, 7).param(180), lamp = d.add("led", 27, 7).label("L"), number = d.add("probe", 27, 14).label("Y");
        d.wire(battery, "+", pot, "A").wire(pot, "B", battery, "-").wire(pot, "W", adc, "A").wire(adc, "D", number, "A");
        d.wire(adc, "D", watch, "A").wire(watch, ">=", lamp, "A");
        return d.design;
    }

    private static Design roundTrip() {
        Draft d = draft("Number, volts, number", 0);
        Part dial = d.add("dial", 2, 5).label("D"), dac = d.add("dac8", 8, 5), adc = d.add("adc8", 18, 5);
        Part number = d.add("probe", 27, 5).label("Y"), lamp = d.add("led", 27, 13).param(1).label("L");
        d.wire(dial, "Y", dac, "D").wire(dac, "A", adc, "A").wire(adc, "D", number, "A").wire(dac, "A", lamp, "A");
        return d.design;
    }

    // ---- the pictures

    private static String f(String format, Object... values) {
        return String.format(Locale.ROOT, format, values);
    }

    /** A battery that stands, plus on top. */
    private static void cell(Stage s, double x, double y) {
        s.pic("battery", x, y);
        s.column(x - 8, y - 10, 16, 23, 0.8, GREEN);
    }

    /** A lamp that grows with its light. */
    private static void glow(Stage s, double x, double y, double light) {
        s.pic(light <= 0 ? "lamp" : "lamp_on", x, y, light <= 0 ? 0.8 : 0.6 + 0.45 * Math.min(1, light), 0);
    }

    /** A column of 0 to 5 V. */
    private static void meter(Stage s, double x, double y, double h, double volts) {
        s.box(x - 6, y - 1, 12, h + 2, DARK);
        s.box(x - 5, y, 10, h, EMPTY);
        s.column(x - 5, y, 10, h, volts / 5, LIVE);
    }

    /** Battery, resistor on top and room for something at 124, 42; {@code gap} is where the lower wire is cut. */
    private static void ring(Stage s, String volts, String ohms, double speed, double... gap) {
        s.wire(COPPER, 22, 24, 22, 12, 124, 12, 124, 30);
        if (gap.length == 2) {
            s.wire(COPPER, 124, 54, 124, 74, gap[1], 74);
            s.wire(COPPER, gap[0], 74, 22, 74, 22, 60);
        } else {
            s.wire(COPPER, 124, 54, 124, 74, 22, 74, 22, 60);
        }
        if (speed > 0) {
            s.flow(speed, 22, 24, 22, 12, 124, 12, 124, 30);
            if (gap.length == 0) {
                s.flow(speed, 124, 54, 124, 74, 22, 74, 22, 60);
            }
        }
        cell(s, 22, 42);
        s.text(volts, 50, 42, TEXT, 0.8);
        s.pic("resistor", 76, 12, 1.4, 0);
        s.text(ohms, 76, 28, TEXT, 0.8);
    }

    private static void law(Stage s, String ohms, String sum, String result, double speed) {
        ring(s, "5 V", ohms, speed);
        s.wire(COPPER, 124, 30, 124, 54);
        s.flow(speed, 124, 30, 124, 54);
        s.text(sum, 91, 46, TEXT, 0.7);
        s.text(result, 91, 58, LIVE, 0.9);
    }

    private static void brakes(Stage s, String ohms, double speed, double light, String amps) {
        ring(s, "5 V", ohms, speed);
        glow(s, 124, 42, light);
        s.text(amps, 82, 56, LIVE, 0.9);
    }

    /** A tank whose water runs away below. */
    private static void fall(Stage s, double x, double full, double speed, String volts) {
        s.wire(BLUE, x, 50, x, 68, x + 32, 68);
        s.dots("dot_blue", s.t * speed, 11, x, 52, x, 68, x + 32, 68);
        s.pic("tank", x, 30);
        s.column(x - 11, 15, 22, 28, full, BLUE);
        s.text(volts, x, 30, TEXT, 0.8);
    }

    private static void pipe(Stage s, double y, int rows, double speed, String text) {
        s.box(8, y - 12, 100, 24, 0xFF56605A);
        s.box(8, y - 10, 100, 20, DARK);
        for (int i = 0; i < rows; i++) {
            double at = y + (i - (rows - 1) / 2.0) * 6.5;
            s.dots("dot", s.t * speed + i * 5, 14, 12, at, 104, at);
        }
        s.text(text, 129, y, TEXT, 0.8);
    }

    private static void narrow(Stage s, double y, double half) {
        s.box(44, y - 11, 28, 11 - half, COPPER);
        s.box(44, y + half, 28, 11 - half, COPPER);
    }

    /** A gate with its lamp and the two voltages that count. */
    private static void reads(Stage s, double volts, boolean on) {
        meter(s, 22, 12, 50, volts);
        s.box(29, 32, 10, 1, GREEN);
        s.text("3 V", 49, 32, GREEN, 0.7);
        s.box(29, 42, 10, 1, RED);
        s.text("2 V", 49, 42, RED, 0.7);
        s.text(f("%.1f V", volts), 24, 73, TEXT, 0.8);
        s.wire(on ? LIVE : COPPER, 64, 38, 114, 38);
        if (on) {
            s.flow(30, 64, 38, 114, 38);
        }
        s.text(on ? "1" : "0", 88, 24, on ? LIVE : MUTED, 1.2);
        s.pic(on ? "lamp_on" : "lamp", 128, 38);
    }

    private static void toGround(Stage s, boolean joined) {
        double t = s.loop(4.5);
        boolean on = t > 1.2;
        s.wire(on ? LIVE : COPPER, 34, 40, 88, 40);
        s.wire(COPPER, 112, 40, 130, 40, 130, joined ? 62 : 54);
        if (on && joined) {
            s.flow(30, 34, 40, 88, 40);
            s.flow(30, 112, 40, 130, 40, 130, 62);
        }
        s.pic(on ? "switch_on" : "switch", 22, 40);
        s.pic("resistor", 62, 40, 1.2, 0);
        s.pic(on && joined ? "lamp_on" : "lamp", 100, 40);
        if (joined) {
            s.pic("ground", 130, 70);
        } else {
            s.pic("cross", 130, 64);
        }
        s.at(t).hand(22, 40, 1.2);
    }

    /** 5 V as a bar of which the LED takes its part. */
    private static void shares(Stage s, double taken, boolean amps) {
        double w = 45.6 * taken;
        s.box(15, 13, 122, 16, DARK);
        s.box(16, 14, 120, 14, LIVE);
        s.box(16, 14, w, 14, RED);
        s.text(taken > 0.9 ? "3.1 V" : "5 V", taken > 0.9 ? 99 : 76, 21, DARK, 0.9);
        if (taken > 0.9) {
            s.text("1.9 V", 39, 21, TEXT, 0.8);
            symbol(s, 39, 46, 1, true);
            s.pic("resistor", 99, 44, 1.4, 0);
            s.text("330" + OHM, 99, 60, TEXT, 0.7);
        } else {
            cell(s, 76, 57);
        }
        if (amps) {
            s.text("3.1 V / 330" + OHM + " = 9.4 mA", 76, 74, LIVE, 0.8);
        }
    }

    /** A large resistor whose rings appear one after the other. */
    private static void rings(Stage s, int ohms, String text) {
        double t = s.loop(6);
        ColorCode code = ColorCode.of(ohms);
        s.wire(MUTED, 14, 42, 138, 42);
        s.box(37, 28, 78, 28, DARK);
        s.box(38, 29, 76, 26, 0xFFD9C79A);
        String[] below = {"" + code.tens(), "" + code.ones(), "0".repeat(code.zeros())};
        for (int i = 0; i < 4; i++) {
            double x = i == 3 ? 102 : 46 + i * 18;
            if (t > 0.4 + i * 0.7) {
                s.box(x, 29, 7, 26, 0xFF000000 | ColorCode.COLORS[code.ring(i)]);
                if (i < 3) {
                    s.text(below[i], x + 3.5, 66, TEXT, 0.8);
                }
            }
        }
        if (t > 3) {
            s.text(text, 76, 14, LIVE);
        }
    }

    /** The track of a potentiometer from A, 5 V, to B, 0 V. */
    private static void slider(Stage s, double pos) {
        double y = 66 - 50 * pos / 255;
        s.box(35, 15, 10, 52, DARK);
        s.box(36, 16, 8, 50, 0xFFD9C79A);
        s.text("A", 40, 9, TEXT, 0.7);
        s.text("B", 40, 74, TEXT, 0.7);
        s.text("5 V", 18, 16, LIVE, 0.7);
        s.text("0 V", 18, 66, MUTED, 0.7);
        s.wire(COPPER, 48, y, 84, y);
        s.text("W", 92, y, TEXT, 0.7);
        s.box(32, y - 2, 16, 4, 0xFFE3BC6B);
        s.pic("hand", 56, y + 7);
        s.text(f("%.1f V", pos / 51), 124, 36, LIVE);
        s.text(Integer.toString((int) Math.round(pos)), 124, 50, MUTED, 0.8);
    }

    private static void divider(Stage s, String volts, String upper, String lower, String middle, boolean load) {
        s.wire(COPPER, 60, 12, 60, 74);
        s.wire(LIVE, 60, 42, 100, 42);
        s.flow(16, 60, 12, 60, 74);
        s.pic("resistor", 60, 27, 1.4, 90);
        s.pic("resistor", 60, 57, 1.4, 90);
        s.text(upper, 28, 27, TEXT, 0.8);
        s.text(lower, 28, 57, TEXT, 0.8);
        s.text(volts, 80, 11, LIVE, 0.8);
        s.text("0 V", 80, 74, MUTED, 0.8);
        if (load) {
            s.wire(COPPER, 100, 42, 100, 74, 92, 74);
            s.flow(16, 60, 42, 100, 42, 100, 74);
            s.pic("resistor", 100, 57, 1.4, 90);
            s.text("10" + KILO, 128, 57, TEXT, 0.8);
        }
        s.text(middle, 124, 38, load ? RED : LIVE);
    }

    private static void store(Stage s, double x, double full) {
        s.pic("tank", x, 42);
        s.column(x - 11, 27, 22, 28, full, LIVE);
        s.text(f("%.1f V", 5 * full), x, 72, TEXT, 0.8);
    }

    /** Charge gathers on the two plates of a capacitor, or leaves them. */
    private static void plates(Stage s, double t, boolean in) {
        s.wire(COPPER, 10, 39, 66, 39);
        s.wire(COPPER, 86, 39, 142, 39);
        s.box(66, 14, 4, 52, MUTED);
        s.box(82, 14, 4, 52, MUTED);
        double full = 0;
        for (int i = 0; i < 8; i++) {
            double come = s.at(t).go(0.05 + 0.05 * i * i, 1), here = in ? come : 1 - come;
            full += here / 8;
            if (here > 0.01) {
                double x = mix(8, 61, here), y = mix(39, 18 + i * 6, Math.max(0, here * 2 - 1));
                s.pic("dot_blue", x, y);
                s.pic("dot", W - x, y);
            }
        }
        s.text(f("%.1f V", 5 * full), 76, 74, LIVE, 0.8);
    }

    /** Axes of 0 to 5 seconds and 0 to 5 V. */
    private static void graph(Stage s) {
        s.wire(DIM, 30, 14, 30, 65, 142, 65);
        s.text("5 V", 16, 15, MUTED, 0.7);
        s.text("0 V", 16, 65, MUTED, 0.7);
        s.text("5 s", 139, 72, MUTED, 0.7);
    }

    private static void curve(Stage s, double slow, int color) {
        double t = Math.min(5, s.loop(6)), x = 30;
        for (; x < 30 + 22 * t; x += 0.8) {
            s.box(x, 64 - 50 * (1 - Math.exp(-(x - 30) / 22 / slow)), 1.6, 1.6, color);
        }
        s.pic("dot", x, 64.8 - 50 * (1 - Math.exp(-t / slow)));
    }

    /** Two switches and one lamp, with and without diodes. */
    private static void either(Stage s, boolean diodes) {
        boolean a = !diodes || s.blink(4), b = diodes && !a;
        s.wire(COPPER, 88, 20, 88, 64);
        s.wire(COPPER, 88, 42, 112, 42);
        s.wire(a ? LIVE : COPPER, 34, 20, 88, 20);
        s.wire(b ? LIVE : COPPER, 34, 64, 88, 64);
        s.pic(a ? "switch_on" : "switch", 22, 20);
        s.pic(b ? "switch_on" : "switch", 22, 64);
        if (diodes) {
            s.flow(30, 34, a ? 20 : 64, 88, a ? 20 : 64, 88, 42, 112, 42);
            s.pic("diode", 60, 20, 1.3, 0);
            s.pic("diode", 60, 64, 1.3, 0);
            s.pic("lamp_on", 124, 42);
        } else {
            s.flow(50, 34, 20, 88, 20, 88, 64, 34, 64);
            s.pic("cross", 58, 42);
            s.pic("lamp", 124, 42);
        }
    }

    /** What is left of 5 V behind some diodes. */
    private static void toll(Stage s, int diodes, String left, double volts) {
        meter(s, 18, 14, 48, 5);
        meter(s, 134, 14, 48, volts);
        s.text("5 V", 18, 73, TEXT, 0.8);
        s.text(left, 130, 73, LIVE, 0.8);
        s.wire(LIVE, 26, 38, 126, 38);
        s.flow(30, 26, 38, 126, 38);
        for (int i = 0; i < diodes; i++) {
            double x = diodes == 1 ? 76 : 54 + i * 44;
            s.pic("diode", x, 38, 1.7, 0);
            s.text("0.7 V", x, 58, RED, 0.7);
        }
    }

    /** From 5 V on the left through resistor and LED to 0 V on the right; the LED is drawn as in the editor. */
    private static void row(Stage s, boolean resistor, boolean right, double light, double speed) {
        s.wire(COPPER, 12, 42, 140, 42);
        if (speed > 0) {
            s.flow(speed, 12, 42, 140, 42);
        }
        s.text("5 V", 14, 28, LIVE, 0.8);
        s.text("0 V", 137, 28, MUTED, 0.8);
        if (resistor) {
            s.pic("resistor", 48, 42, 1.4, 0);
        }
        if (light > 0) {
            double r = 12 + 5 * light;
            s.box(100 - r, 42 - r, 2 * r, 2 * r, (int) (40 + 100 * light) << 24 | 0xE5483B);
        }
        symbol(s, 100, 42, right ? 1 : -1, light > 0);
        s.text(right ? "A" : "K", 84, 66, TEXT, 0.7);
        s.text(right ? "K" : "A", 116, 66, TEXT, 0.7);
    }

    /** An LED as the editor draws it; {@code side} is 1 if K is on the right, else -1. */
    private static void symbol(Stage s, double x, double y, int side, boolean lit) {
        for (int i = 0; i < 16; i++) {
            double half = (16 - i) * 0.55;
            s.box(x + side * (i - 8) - (side > 0 ? 0 : 1), y - half, 1.1, 2 * half, lit ? 0xFFFF7A66 : 0xFF8A3A34);
        }
        s.box(x + side * 8 - 1, y - 9, 2.5, 18, TEXT);
    }

    /** An NPN with the lamp between plus and C. */
    private static void below(Stage s, boolean on) {
        s.wire(on ? LIVE : COPPER, 34, 46, 78, 46);
        s.wire(COPPER, 96, 6, 110, 6);
        s.wire(COPPER, 96, 6, 96, 38, 79, 38);
        s.wire(COPPER, 79, 54, 96, 54, 96, 64);
        s.box(76, 32, 4, 28, TEXT);
        if (on) {
            s.dots("dot", s.t * 12, 20, 34, 46, 78, 46);
            s.flow(46, 96, 30, 96, 38, 79, 38, 79, 54, 96, 54, 96, 64);
        }
        s.pic(on ? "switch_on" : "switch", 20, 46);
        s.pic("resistor", 54, 46, 1.2, 0);
        s.pic("ground", 96, 70);
        s.pic(on ? "lamp_on" : "lamp", 96, 20, 0.8, 0);
        s.text("5 V", 122, 7, LIVE, 0.8);
        s.text("B", 70, 37, MUTED, 0.7);
        s.text("C", 104, 38, MUTED, 0.7);
        s.text("E", 104, 54, MUTED, 0.7);
        s.text(on ? "0.4 mA" : "0 mA", 50, 64, on ? LIVE : MUTED, 0.7);
        s.text(on ? "9 mA" : "0 mA", 128, 46, on ? LIVE : MUTED, 0.9);
    }

    /** A PNP with E at plus and the lamp between C and 0 V. */
    private static void above(Stage s, boolean pressed, String volts, boolean lit) {
        s.wire(pressed ? LIVE : COPPER, 34, 34, 78, 34);
        s.wire(COPPER, 110, 8, 96, 8, 96, 26, 79, 26);
        s.wire(COPPER, 79, 42, 96, 42, 96, 76, 110, 76);
        s.box(76, 20, 4, 28, TEXT);
        if (lit) {
            s.dots("dot", s.t * 12, 20, 78, 34, 34, 34);
            s.flow(46, 110, 8, 96, 8, 96, 26, 79, 26, 79, 42, 96, 42, 96, 48);
        }
        s.pic(pressed ? "switch_on" : "switch", 20, 34);
        s.pic("resistor", 54, 34, 1.2, 0);
        s.pic(lit ? "lamp_on" : "lamp", 96, 59, 0.8, 0);
        s.text(volts, 124, 9, LIVE, 0.8);
        s.text("0 V", 122, 75, MUTED, 0.8);
        s.text("B", 70, 25, MUTED, 0.7);
        s.text("E", 104, 26, MUTED, 0.7);
        s.text("C", 104, 42, MUTED, 0.7);
        s.text(pressed ? "5 V" : "0 V", 20, 17, pressed ? LIVE : MUTED, 0.8);
    }

    /**
     * A transistor as a gate in a wide channel, pushed aside by the small stream of the base.
     *
     * @param open  from 0 to 1
     * @param small speed of the small stream; negative if it runs out of the base
     */
    private static void valve(Stage s, double open, double small, String base, String ratio, String top, String bottom) {
        double gate = 74 + 30 * open;
        s.box(71, 6, 3, 31, MUTED);
        s.box(71, 47, 3, 31, MUTED);
        s.box(104, 6, 3, 72, MUTED);
        s.box(20, 35, 54, 2, MUTED);
        s.box(20, 47, 54, 2, MUTED);
        for (int i = 0; i < 3; i++) {
            double x = 79 + i * 10;
            if (x + 3 < gate) {
                s.dots("dot", s.t * 40 + i * 5, 13, x, 8, x, 77);
            } else {
                for (int k = 0; k < 3; k++) {
                    s.pic("dot", x, 32 - k * 9 + Math.sin(s.t * 4 + i));
                }
            }
        }
        if (small > 0) {
            s.dots("dot", s.t * small, 18, 22, 42, 79, 42);
        } else if (small < 0) {
            s.dots("dot", s.t * small, 18, 22, 42, 79, 42);
        }
        s.box(gate, 38, 104 - gate, 8, RED);
        s.text("B", 11, 42, TEXT, 0.8);
        s.text(base, 44, 25, LIVE, 0.9);
        s.text(ratio, 40, 62, TEXT, 0.8);
        s.text(top, 128, 11, TEXT, 0.8);
        s.text(bottom, 118, 73, TEXT, 0.8);
    }

    /** NOT from one transistor: the lamp hangs on C and is lit while the transistor is closed. */
    private static void turned(Stage s, boolean on) {
        s.wire(on ? LIVE : COPPER, 34, 50, 74, 50);
        s.wire(LIVE, 90, 9, 90, 34);
        s.wire(on ? COPPER : LIVE, 90, 34, 116, 34);
        s.wire(on ? COPPER : LIVE, 90, 34, 90, 42, 75, 42);
        s.wire(COPPER, 75, 58, 90, 58, 90, 64);
        s.box(72, 36, 4, 28, TEXT);
        if (on) {
            s.dots("dot", s.t * 12, 20, 34, 50, 74, 50);
            s.flow(36, 90, 9, 90, 42, 75, 42, 75, 58, 90, 58, 90, 64);
        } else {
            s.flow(8, 90, 9, 90, 34, 116, 34);
        }
        s.pic(on ? "switch_on" : "switch", 20, 50);
        s.pic("resistor", 52, 50);
        s.pic("resistor", 90, 21, 1, 90);
        s.pic("ground", 90, 71);
        s.pic(on ? "lamp" : "lamp_on", 128, 36, 0.9, 0);
        s.text("5 V", 106, 10, LIVE, 0.8);
        s.text(on ? "0 V" : "5 V", 128, 60, on ? MUTED : LIVE, 0.9);
        s.text(on ? "1" : "0", 20, 32, on ? LIVE : MUTED);
    }

    /** 5 V switch the NPN, which opens the PNP at 12 V. */
    private static void helped(Stage s, boolean on) {
        s.wire(on ? LIVE : COPPER, 34, 62, 60, 62);
        s.wire(COPPER, 66, 52, 66, 32, 82, 32);
        s.wire(COPPER, 90, 12, 90, 24);
        s.wire(on ? LIVE : COPPER, 100, 32, 116, 32);
        if (on) {
            s.dots("dot", s.t * 12, 20, 34, 62, 58, 62);
            s.dots("dot", s.t * 12, 20, 82, 32, 66, 32, 66, 52);
            s.flow(46, 90, 12, 90, 32, 116, 32);
        }
        s.pic(on ? "switch_on" : "switch", 20, 62);
        s.pic("npn", 66, 62, 1.4, 0);
        s.pic("pnp", 90, 32, 1.4, 0);
        s.pic(on ? "lamp_on" : "lamp", 128, 32, 0.9, 0);
        s.text("NPN", 66, 77, MUTED, 0.6);
        s.text("PNP", 92, 48, MUTED, 0.6);
        s.text("12 V", 108, 12, LIVE, 0.8);
        s.text(on ? "5 V" : "0 V", 20, 46, on ? LIVE : MUTED, 0.8);
    }

    private static void measured(Stage s, double volts, String shown) {
        meter(s, 20, 13, 50, volts);
        s.text(shown, 22, 73, TEXT, 0.8);
        s.wire(COPPER, 27, 38, 40, 38);
        Draw.block(s, "x 51", null, 76, 38, 44, 30, "A", "D", -1, (int) Math.round(volts * 51));
    }
}
