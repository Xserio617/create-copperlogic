package com.cem.create_circuit.client.guide;

import com.cem.create_circuit.client.LedColors;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.Draft;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.Part;

import java.util.List;
import java.util.function.Consumer;

import static com.cem.create_circuit.client.guide.Stage.*;

/** Parts that work with time, and those one can touch or read on the board. */
final class AdvancedPanel {

    private static final int EDGE = 0xFF121412, GLASS = 0xFF101311, KEY = 0xFF3C423E;

    private AdvancedPanel() {
    }

    static List<Topic> topics() {
        return List.of(clock(), delay(), pulse(), const1(), const8(), toggle(), button(), dial(), led(), hex(), probe(), buzzer());
    }

    // time

    private static Topic clock() {
        return Topic.part("clock", "clock")
                .scene("scene",
                        s -> {
                            boolean en = s.t >= 1, clk = ticking(s.t - 1, 0.5);
                            line(s, en, false, "clock", clk);
                            s.hand(20, 20, 1);
                            Draw.wave(s, "EN", 52, t -> t >= 1 ? 1 : 0);
                            Draw.wave(s, "CLK", 72, t -> ticking(t - 1, 0.5) ? 1 : 0);
                        },
                        s -> {
                            s.text("5 t = 0.25 s", 90, 10, MUTED, 0.8);
                            Draw.wave(s, "5", 27, t -> ticking(t, 0.25) ? 1 : 0);
                            s.text("20 t = 1 s", 90, 48, MUTED, 0.8);
                            Draw.wave(s, "20", 65, t -> ticking(t, 1) ? 1 : 0);
                        },
                        s -> {
                            Stage l = s.at(s.loop(5));
                            double off = 1.75;
                            line(l, l.t < off, false, "clock", ticking(Math.min(l.t, off), 0.5));
                            l.hand(20, 20, off);
                            Draw.wave(l, "EN", 52, t -> t < off ? 1 : 0);
                            Draw.wave(l, "CLK", 72, t -> ticking(Math.min(t, off), 0.5) ? 1 : 0);
                        },
                        s -> {
                            double now = s.loop(3) / 3;
                            s.text("1 t = 1/20 s", 89, 9, MUTED, 0.8);
                            turns(s, 28, 1, now);
                            turns(s, 49, 2, now);
                            turns(s, 70, 4, now);
                            s.box(34 + 110 * now, 18, 1, 60, TEXT);
                        })
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .text("tried")
                .tried("CLK", "EN=1 ~9", "EN=1 ~10", "EN=1 ~19", "EN=1 ~20", "EN=1 ~30")
                .heading("#setting").text("setting")
                .table("@t.set | @t.on | @t.turn | @t.hz", "1 | 0.05 s | 0.1 s | 10", "2 | 0.1 s | 0.2 s | 5", "5 | 0.25 s | 0.5 s | 2",
                        "10 | 0.5 s | 1 s | 1", "20 | 1 s | 2 s | 0.5", "40 | 2 s | 4 s | 0.25", "100 | 5 s | 10 s | 0.1", "200 | 10 s | 20 s | 0.05")
                .note("long")
                .practice()
                .heading("stop").text("stopping")
                .board("dark", AdvancedPanel::endsDark)
                .tried(AdvancedPanel::endsDark, "CLK Y", "EN=1 ~10", "EN=1 ~10 EN=0", "EN=1 ~20 EN=0")
                .heading("fast").text("inside")
                .table("@t.set | @t.pertick | @t.persec", "-1 | 1 | 20", "-2 | 2 | 40", "-8 | 8 | 160", "-32 | 32 | 640", "-64 | 64 | 1280")
                .board("speeds", AdvancedPanel::twoSpeeds)
                .tried(AdvancedPanel::twoSpeeds, "N1 N2", "EN=1 ~10", "EN=1 ~50", "EN=1 ~100")
                .note("fastlamp")
                .heading("step").text("stepping")
                .heading("#use").text("use")
                .heading("#boards").example("blinker").example("farm_timer").example("running_light").example("traffic_light")
                .note("wrong")
                .see(delay()).see(pulse());
    }

    /** A clock whose output is held at 0 as soon as it is switched off. */
    private static Design endsDark() {
        Draft d = draft("Blinker that ends dark");
        Part en = d.add("switch", 2, 9).label("EN"), clk = d.add("clock", 9, 8).param(10), and = d.add("and", 19, 10);
        Part raw = d.add("led", 28, 5).param(1).label("CLK"), out = d.add("led", 28, 11).param(2).label("Y");
        return d.wire(en, "Y", clk, "EN").wire(clk, "CLK", and, "A").wire(en, "Y", and, "B").wire(clk, "CLK", raw, "A").wire(and, "Y", out, "A").design;
    }

    private static Design twoSpeeds() {
        Draft d = draft("Slow and fast clock");
        Part en = d.add("switch", 1, 9).label("EN");
        for (int i = 0; i < 2; i++) {
            Part clk = d.add("clock", 7, 3 + i * 11).param(i == 0 ? 10 : -1), count = d.add("counter8", 15, i * 11);
            Part n = d.add("probe", 27, 4 + i * 11).label("N" + (i + 1));
            d.wire(en, "Y", clk, "EN").wire(clk, "CLK", count, "CLK").wire(count, "Q", n, "A");
        }
        return d.design;
    }

    private static Topic delay() {
        return Topic.part("delay", "delay")
                .scene("scene",
                        s -> {
                            Stage l = s.at(s.loop(5.5));
                            boolean a = in(l.t, 1, 3), y = in(l.t, 2, 4);
                            line(l, a, false, "delay", y);
                            count(l, a == y ? 0 : l.t - (a ? 1 : 3), 20);
                            clicks(l, 20, 20, 1, 3);
                            Draw.wave(l, "A", 52, t -> in(t, 1, 3) ? 1 : 0);
                            Draw.wave(l, "Y", 72, t -> in(t, 2, 4) ? 1 : 0);
                        },
                        s -> {
                            Stage l = s.at(s.loop(4.5));
                            boolean a = in(l.t, 1, 1.7);
                            line(l, a, false, "delay", false);
                            count(l, a ? l.t - 1 : 0, 20);
                            clicks(l, 20, 20, 1, 1.7);
                            Draw.wave(l, "A", 52, t -> in(t, 1, 1.7) ? 1 : 0);
                            Draw.wave(l, "Y", 72, t -> 0);
                        },
                        s -> {
                            Stage l = s.at(s.loop(6));
                            double[] when = {1, 2, 3};
                            s.pic(l.t > 1 ? "switch_on" : "switch", 18, 56);
                            for (int i = 0; i < 3; i++) {
                                boolean on = l.t > when[i];
                                double x = 42 + i * 44;
                                s.wire(on ? LIVE : COPPER, i == 0 ? 31 : x - 14, 56, x, 56, x, 38);
                                if (i < 2) {
                                    s.wire(on ? LIVE : COPPER, x, 56, x + 14, 56);
                                    s.pic("delay", x + 22, 56);
                                }
                                s.pic(on ? "lamp_on" : "lamp", x, 26, 0.9, 0);
                            }
                            l.hand(18, 56, 1);
                        })
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .text("tried")
                .tried("Y", "A=1 ~19", "A=1 ~20", "A=1 ~30 A=0 ~19", "A=1 ~30 A=0 ~20")
                .heading("short").text("shorter")
                .tried("Y", "A=1 ~19 A=0 ~1", "A=1 ~19 A=0 ~40")
                .heading("#setting").text("setting")
                .table("@t.set | @t.time", "1 | 0.05 s", "2 | 0.1 s", "5 | 0.25 s", "10 | 0.5 s", "20 | 1 s", "40 | 2 s", "100 | 5 s", "200 | 10 s")
                .practice()
                .heading("row").text("inrow")
                .board("three", AdvancedPanel::oneByOne)
                .tried(AdvancedPanel::oneByOne, "L1 L2 L3", "A=1", "A=1 ~25", "A=1 ~45", "A=1 ~45 A=0", "A=1 ~45 A=0 ~25")
                .heading("off").text("offlate")
                .board("late", AdvancedPanel::offLate)
                .tried(AdvancedPanel::offLate, "Y", "A=1", "A=1 ~50 A=0", "A=1 ~50 A=0 ~39", "A=1 ~50 A=0 ~40")
                .heading("#use").text("use")
                .note("wrong")
                .see(pulse());
    }

    private static Design oneByOne() {
        Draft d = draft("One after the other");
        Part a = d.add("switch", 1, 9).label("A"), d1 = d.add("delay", 8, 8).param(20), d2 = d.add("delay", 17, 8).param(20);
        Part l1 = d.add("led", 8, 3).param(2).label("L1"), l2 = d.add("led", 17, 3).param(2).label("L2"), l3 = d.add("led", 27, 9).param(2).label("L3");
        return d.wire(a, "Y", d1, "A").wire(d1, "Y", d2, "A").wire(a, "Y", l1, "A").wire(d1, "Y", l2, "A").wire(d2, "Y", l3, "A").design;
    }

    private static Design offLate() {
        Draft d = draft("On at once, off later");
        Part a = d.add("switch", 2, 9).label("A"), wait = d.add("delay", 10, 11).param(40), or = d.add("or", 19, 8);
        Part y = d.add("led", 27, 9).param(1).label("Y");
        return d.wire(a, "Y", wait, "A").wire(a, "Y", or, "A").wire(wait, "Y", or, "B").wire(or, "Y", y, "A").design;
    }

    private static Topic pulse() {
        return Topic.part("pulse", "pulse")
                .scene("scene",
                        pulsed(false, 1, 1, 3.5),
                        pulsed(true, 1, 1, 1.15),
                        pulsed(true, 1.75, 1, 1.15, 1.75, 1.9))
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .text("tried")
                .tried("Y", "A=1", "A=1 ~9", "A=1 ~10", "A=1 ~50", "A=1 ~2 A=0 ~7", "A=1 ~2 A=0 ~8")
                .heading("#setting").text("setting")
                .table("@t.set | @t.time", "1 | 0.05 s", "2 | 0.1 s", "10 | 0.5 s", "20 | 1 s", "60 | 3 s", "100 | 5 s", "200 | 10 s")
                .practice()
                .heading("again").text("restart")
                .board("press", AdvancedPanel::pressAgain)
                .tried(AdvancedPanel::pressAgain, "Y", "T! ~19", "T! ~20", "T! ~15 T! ~19", "T! ~15 T! ~20")
                .note("start")
                .heading("differ").text("compare")
                .table("@t.part | @t.does", "@t.delay | @t.delay.d", "@t.pulse | @t.pulse.d", "@t.button | @t.button.d")
                .heading("#use").text("use")
                .heading("#boards").example("door_timer").example("farm_timer")
                .note("wrong");
    }

    private static Design pressAgain() {
        Draft d = draft("Press again");
        Part t = d.add("button", 2, 9).param(2).label("T"), hold = d.add("pulse", 12, 8).param(20), y = d.add("led", 25, 9).param(2).label("Y");
        return d.wire(t, "Y", hold, "A").wire(hold, "Y", y, "A").design;
    }

    /** The input goes on and off at the given times; the last start plus one second is the end of the pulse. */
    private static Consumer<Stage> pulsed(boolean press, double last, double... at) {
        return s -> {
            Stage l = s.at(s.loop(4.5));
            boolean y = in(l.t, 1, last + 1);
            line(l, inside(l.t, at), press, "pulse", y);
            double from = l.t >= last ? last : 1;
            count(l, y ? l.t - from : 0, 20);
            if (press) {
                double[] when = new double[at.length / 2];
                for (int i = 0; i < when.length; i++) {
                    when[i] = at[i * 2];
                }
                clicks(l, 20, 20, when);
            } else {
                clicks(l, 20, 20, at);
            }
            Draw.wave(l, "A", 52, t -> inside(t, at) ? 1 : 0);
            Draw.wave(l, "Y", 72, t -> in(t, 1, last + 1) ? 1 : 0);
        };
    }

    // values that never change

    private static Topic const1() {
        return Topic.part("const1", "chip")
                .scene("scene",
                        s -> always(s, 1),
                        s -> {
                            Stage l = s.at(s.loop(4));
                            always(l, l.t < 1.2 ? 1 : 0);
                            l.hand(40, 42, 1.2);
                        })
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .heading("#setting").text("setting")
                .practice()
                .heading("open").text("opened")
                .table("@t.input | @t.reads", "EN, RUN, ON | 1", "@t.rest | 0")
                .heading("#use").text("use")
                .board("flip", AdvancedPanel::flip)
                .tried(AdvancedPanel::flip, "Y", "A=0", "A=1")
                .note("wrong");
    }

    private static void always(Stage s, int value) {
        Draw.block(s, Integer.toString(value), null, 40, 42, 30, 26, "", "Y", value);
        s.wire(value == 1 ? LIVE : COPPER, 84, 42, 109, 42);
        if (value == 1) {
            s.flow(30, 84, 42, 109, 42);
        }
        s.pic(value == 1 ? "lamp_on" : "lamp", 124, 42);
    }

    private static Design flip() {
        Draft d = draft("Upside down");
        Part a = d.add("switch", 2, 6).label("A"), one = d.add("const1", 2, 12).param(1), xor = d.add("xor", 13, 8);
        Part y = d.add("led", 25, 9).param(1).label("Y");
        return d.wire(a, "Y", xor, "A").wire(one, "Y", xor, "B").wire(xor, "Y", y, "A").design;
    }

    private static Topic const8() {
        return Topic.part("const8", "math")
                .scene("scene",
                        s -> {
                            Draw.block(s, "64", null, 34, 42, 30, 26, "", "Y", 64);
                            s.wire(LIVE, 84, 42, 98, 42);
                            s.flow(20, 84, 42, 98, 42);
                            reading(s, 119, 42, "64");
                        },
                        s -> {
                            Stage l = s.at(s.loop(5.5));
                            int value = l.t > 3.8 ? 49 : l.t > 2.6 ? 48 : l.t > 1.7 ? 32 : l.t > 0.8 ? 16 : 0;
                            s.text(Integer.toString(value), 76, 26, LIVE, 2);
                            String[] names = {"--", "-", "+", "++"};
                            for (int i = 0; i < 4; i++) {
                                double x = 40 + i * 24;
                                s.box(x - 10, 50, 20, 13, EDGE);
                                s.box(x - 9, 51, 18, 11, KEY);
                                s.text(names[i], x, 57, TEXT, 0.9);
                            }
                            clicks(l, l.t > 3.2 ? 88 : 112, 57, 0.8, 1.7, 2.6, 3.8);
                        })
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .heading("#setting").text("setting")
                .table("@t.button | @t.step", "-- | -16", "- | -1", "+ | +1", "++ | +16")
                .practice()
                .heading("#use").text("use")
                .board("two", AdvancedPanel::twoValues)
                .tried(AdvancedPanel::twoValues, "Y", "S=0", "S=1")
                .note("wrong");
    }

    private static Design twoValues() {
        Draft d = draft("Two speeds");
        Part slow = d.add("const8", 2, 4).param(32), fast = d.add("const8", 2, 9).param(128), s = d.add("switch", 2, 14).label("S");
        Part mux = d.add("mux8", 13, 7), y = d.add("probe", 27, 9).label("Y");
        return d.wire(slow, "Y", mux, "A").wire(fast, "Y", mux, "B").wire(s, "Y", mux, "S").wire(mux, "Y", y, "A").design;
    }

    // things to touch

    private static Topic toggle() {
        return Topic.part("switch", "switch")
                .scene("scene",
                        s -> {
                            Stage l = s.at(s.loop(5));
                            boolean on = in(l.t, 1, 3);
                            Draw.wave(l, "Y", 72, t -> in(t, 1, 3) ? 1 : 0);
                            control(l, on, false, 34);
                            clicks(l, 24, 34, 1, 3);
                        },
                        s -> {
                            Stage l = s.at(s.loop(5));
                            boolean on = in(l.t, 1, 3);
                            s.pic("board", 76, 42, 2.4, 0);
                            s.wire(on ? LIVE : COPPER, 62, 42, 92, 42);
                            s.pic(on ? "switch_on" : "switch", 50, 42);
                            s.pic(on ? "lamp_on" : "lamp", 104, 42, 0.8, 0);
                            clicks(l, 50, 42, 1, 3);
                        },
                        s -> {
                            Stage l = s.at(s.loop(6));
                            boolean power = l.t < 2.2 || l.t > 3.8, on = l.t < 2.2;
                            s.pic("battery", 22, 42);
                            s.column(14, 32, 16, 23, l.t < 3 ? 1 - l.go(0.8, 1.4) : l.go(3.4, 0.8), GREEN);
                            s.wire(power ? LIVE : COPPER, 35, 42, 52, 42);
                            s.wire(on ? LIVE : COPPER, 79, 42, 109, 42);
                            s.pic(on ? "switch_on" : "switch", 66, 42);
                            s.pic(on ? "lamp_on" : "lamp", 124, 42);
                            if (!on) {
                                s.text("0", 66, 62, MUTED);
                            }
                        })
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .heading("editor").text("ineditor")
                .heading("world").text("inworld")
                .heading("kept").text("keep")
                .table("@t.case | @t.after", "@t.far | @t.far.d", "@t.power | @t.power.d", "@t.break | @t.break.d", "@t.edit | @t.edit.d")
                .practice()
                .heading("#use").text("use")
                .board("stairs", AdvancedPanel::stairs)
                .tried(AdvancedPanel::stairs, "Y", "A=0 B=0", "A=1 B=0", "A=1 B=1", "A=0 B=1")
                .heading("#boards").example("lamp").example("switch_lock")
                .note("wrong")
                .see(button());
    }

    private static Design stairs() {
        Draft d = draft("Stair light");
        Part a = d.add("switch", 2, 6).label("A"), b = d.add("switch", 2, 12).label("B"), xor = d.add("xor", 13, 8);
        Part y = d.add("led", 25, 9).param(1).label("Y");
        return d.wire(a, "Y", xor, "A").wire(b, "Y", xor, "B").wire(xor, "Y", y, "A").design;
    }

    private static Topic button() {
        return Topic.part("button", "button")
                .scene("scene",
                        s -> {
                            Stage l = s.at(s.loop(4));
                            boolean on = in(l.t, 1, 1.5);
                            control(l, on, true, 34);
                            l.hand(24, 34, 1);
                            s.text((on ? (int) ((l.t - 1) * 20) : 0) + " / 10", 72, 48, on ? LIVE : MUTED, 0.8);
                            Draw.wave(l, "Y", 72, t -> in(t, 1, 1.5) ? 1 : 0);
                        },
                        s -> {
                            Stage l = s.at(s.loop(4.5));
                            control(l, in(l.t, 1, 2.75), true, 34);
                            clicks(l, 24, 34, 1, 1.75);
                            s.text((in(l.t, 1, 2.75) ? (int) ((l.t - (l.t < 1.75 ? 1 : 1.75)) * 20) : 0) + " / 20", 72, 48, MUTED, 0.8);
                            Draw.wave(l, "Y", 72, t -> in(t, 1, 2.75) ? 1 : 0);
                        },
                        s -> {
                            Stage l = s.at(s.loop(5));
                            control(l, l.t > 1, false, 22);
                            control(l, in(l.t, 2.2, 2.7), true, 62);
                            if (l.t < 1.6) {
                                l.hand(24, 22, 1);
                            } else {
                                l.hand(24, 62, 2.2);
                            }
                        })
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .text("tried")
                .board("count", AdvancedPanel::visitors)
                .tried(AdvancedPanel::visitors, "Y N", "T!", "T! ~9", "T! ~10", "T! ~5 T! ~9", "T! ~5 T! ~10", "T! ~10 T!")
                .text("held")
                .heading("#setting").text("setting")
                .table("@t.set | @t.time", "1 | 0.05 s", "5 | 0.25 s", "10 | 0.5 s", "20 | 1 s", "60 | 3 s", "200 | 10 s")
                .heading("world").text("inworld")
                .practice()
                .heading("#use").text("use")
                .heading("#boards").example("farm_timer")
                .note("wrong")
                .see(pulse());
    }

    private static Design visitors() {
        Draft d = draft("Counting clicks");
        Part t = d.add("button", 2, 9).param(10).label("T"), count = d.add("counter8", 12, 6);
        Part y = d.add("led", 26, 3).param(1).label("Y"), n = d.add("probe", 26, 11).label("N");
        return d.wire(t, "Y", count, "CLK").wire(t, "Y", y, "A").wire(count, "Q", n, "A").design;
    }

    private static Topic dial() {
        return Topic.part("dial", "dial")
                .scene("scene",
                        turned(64, 16, 16, 16),
                        turned(64, -16, -16, -16),
                        turned(224, 16, 16, 16),
                        turned(100, 1, 1, -1),
                        s -> {
                            double v = 128 - 127 * Math.cos(s.t * 0.8);
                            knob(s, 28, 42, v, 1.8);
                            s.wire(LIVE, 46, 42, 74, 42);
                            s.text(Integer.toString((int) v), 88, 42, LIVE, 1.1);
                            s.pic("gear", 126, 42, 1.3, 0.7 * (128 * s.t - 127 / 0.8 * Math.sin(s.t * 0.8)));
                        })
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .heading("steps").text("turning")
                .table("@t.where | @t.step", "@t.world | @t.world.d", "@t.live | @t.live.d", "@t.editor | @t.editor.d", "@t.book | @t.book.d")
                .note("edge")
                .heading("#setting").text("setting")
                .heading("kept").text("keep")
                .practice()
                .heading("#use").text("use")
                .board("limit", AdvancedPanel::limit)
                .tried(AdvancedPanel::limit, "Y", "D=0", "D=127", "D=128", "D=255")
                .heading("#boards").example("speed_dial")
                .note("wrong");
    }

    /** The hand turns three times; the value stays between 0 and 255. */
    private static Consumer<Stage> turned(int start, int... adds) {
        return s -> {
            Stage l = s.at(s.loop(5));
            int value = start, last = 0;
            boolean stuck = false;
            for (int i = 0; i < adds.length; i++) {
                if (l.t > 1 + i) {
                    int next = Math.clamp(value + adds[i], 0, 255);
                    stuck = next == value;
                    value = next;
                    last = adds[i];
                }
            }
            knob(s, 36, 38, value, 2.2);
            s.wire(LIVE, 58, 38, 84, 38);
            s.flow(24, 58, 38, 84, 38);
            s.text(Integer.toString(value), 112, 38, LIVE, 2);
            if (last != 0) {
                s.text((last > 0 ? "+" : "") + last, 36, 72, TEXT, 0.9);
            }
            if (stuck) {
                s.pic("cross", 112, 64);
            }
            clicks(l, 36, 38, 1, 2, 3);
        };
    }

    private static void knob(Stage s, double x, double y, double value, double size) {
        s.pic("dial", x, y, size, value / 255 * 270 - 135);
    }

    private static Design limit() {
        Draft d = draft("Limit");
        Part dial = d.add("dial", 2, 9).param(64).label("D"), at = d.add("threshold", 12, 4).param(128);
        Part y = d.add("led", 26, 5).param(0).label("Y"), n = d.add("hex", 26, 12);
        return d.wire(dial, "Y", at, "A").wire(at, ">=", y, "A").wire(dial, "Y", n, "A").design;
    }

    // things to read

    private static Topic led() {
        return Topic.part("led", "led")
                .scene("scene",
                        s -> {
                            Stage l = s.at(s.loop(5));
                            boolean on = in(l.t, 1, 3);
                            int color = on ? LIVE : COPPER;
                            s.wire(color, 34, 42, 54, 42);
                            s.wire(color, 54, 24, 54, 60);
                            s.wire(color, 54, 24, 124, 24);
                            s.wire(color, 54, 60, 124, 60);
                            s.pic(on ? "switch_on" : "switch", 20, 42);
                            for (int i = 0; i < 6; i++) {
                                bulb(s, 74 + i % 3 * 26, i < 3 ? 24 : 60, 16, i, on);
                            }
                            clicks(l, 20, 42, 1, 3);
                        },
                        s -> {
                            Stage l = s.at(s.loop(6));
                            int i = (int) l.t;
                            Stage now = s.at(l.t - i);
                            int color = now.t > 0.7 ? i : Math.max(0, i - 1);
                            s.wire(LIVE, 16, 26, 60, 26);
                            s.flow(30, 16, 26, 56, 26);
                            bulb(s, 76, 26, 32, color, true);
                            for (int k = 0; k < 6; k++) {
                                bulb(s, 26 + k * 20, 60, 12, k, true);
                            }
                            now.hand(26 + i * 20, 60, 0.7);
                        },
                        s -> {
                            Stage l = s.at(s.loop(5));
                            boolean on = in(l.t, 1, 3);
                            s.wire(on ? LIVE : COPPER, 34, 42, 50, 42, 50, 22, 112, 22);
                            s.wire(on ? LIVE : COPPER, 50, 42, 50, 62, 68, 62);
                            s.wire(on ? COPPER : LIVE, 84, 62, 112, 62);
                            s.pic(on ? "switch_on" : "switch", 20, 42);
                            s.pic("not", 76, 62);
                            bulb(s, 122, 22, 20, 2, on);
                            bulb(s, 122, 62, 20, 0, !on);
                            clicks(l, 20, 42, 1, 3);
                        })
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .heading("world").text("inworld")
                .heading("#setting").text("setting")
                .table("@t.color | @t.good", "@t.c0 | @t.c0.d", "@t.c1 | @t.c1.d", "@t.c2 | @t.c2.d", "@t.c3 | @t.c3.d", "@t.c4 | @t.c4.d", "@t.c5 | @t.c5.d")
                .practice()
                .heading("#use").text("use")
                .board("status", AdvancedPanel::status)
                .tried(AdvancedPanel::status, "G R", "A=0", "A=1")
                .heading("#boards").example("traffic_light").example("running_light")
                .note("real")
                .note("wrong")
                .see(hex()).see(probe());
    }

    private static Design status() {
        Draft d = draft("Running or stopped");
        Part a = d.add("switch", 2, 9).label("A"), not = d.add("not", 12, 11);
        Part green = d.add("led", 25, 6).param(2).label("G"), red = d.add("led", 25, 12).param(0).label("R");
        return d.wire(a, "Y", green, "A").wire(a, "Y", not, "A").wire(not, "Y", red, "A").design;
    }

    private static Topic hex() {
        return Topic.part("hex", "hex")
                .scene("scene",
                        s -> same(s, (int) (s.loop(16 * 0.7) / 0.7)),
                        s -> same(s, 13 + (int) (s.loop(6) / 1)),
                        s -> {
                            int value = new int[]{160, 47, 255, 9}[(int) (s.loop(8) / 2)];
                            Draw.bits(s, value, 76, 18);
                            s.box(13, 38, 62, 1, MUTED);
                            s.box(77, 38, 62, 1, MUTED);
                            digits(s, 44, 58, String.format("%X", value >> 4));
                            digits(s, 108, 58, String.format("%X", value & 15));
                        },
                        s -> {
                            digits(s, 76, 20, "A5");
                            if (s.t > 1) {
                                s.text("10 x 16 + 5", 76, 46, TEXT);
                            }
                            if (s.t > 2.2) {
                                s.text("= 165", 76, 66, LIVE, 1.4);
                            }
                        })
                .text("what")
                .heading("#pins").pins()
                .heading("why").text("whyhex")
                .table("@t.digit | #value | @t.bits", "0 | 0 | 0000", "1 | 1 | 0001", "2 | 2 | 0010", "3 | 3 | 0011", "4 | 4 | 0100",
                        "5 | 5 | 0101", "6 | 6 | 0110", "7 | 7 | 0111", "8 | 8 | 1000", "9 | 9 | 1001", "A | 10 | 1010", "B | 11 | 1011",
                        "C | 12 | 1100", "D | 13 | 1101", "E | 14 | 1110", "F | 15 | 1111")
                .heading("read").text("reading")
                .table("@t.shown | @t.sum | #value", "0A | 0 x 16 + 10 | 10", "10 | 1 x 16 + 0 | 16", "20 | 2 x 16 + 0 | 32", "40 | 4 x 16 + 0 | 64",
                        "64 | 6 x 16 + 4 | 100", "80 | 8 x 16 + 0 | 128", "A0 | 10 x 16 + 0 | 160", "FF | 15 x 16 + 15 | 255")
                .heading("#how").text("how")
                .heading("world").text("inworld")
                .practice()
                .heading("#use").text("use")
                .board("count", AdvancedPanel::counted)
                .heading("#boards").example("speed_dial").example("stock_alarm").example("counter4")
                .note("wrong")
                .see(probe());
    }

    /** The same number the way people write it and the way the display does. */
    private static void same(Stage s, int value) {
        s.text(Integer.toString(value), 36, 42, TEXT, 2);
        s.pic("arrow", 74, 42);
        digits(s, 114, 42, String.format("%02X", value));
    }

    private static Design counted() {
        Draft d = draft("Count in hex");
        Part t = d.add("button", 2, 9).param(4).label("T"), count = d.add("counter8", 12, 6);
        Part hex = d.add("hex", 26, 7), n = d.add("probe", 26, 13);
        return d.wire(t, "Y", count, "CLK").wire(count, "Q", hex, "A").wire(count, "Q", n, "A").design;
    }

    private static Topic probe() {
        return Topic.part("probe", "chip")
                .scene("scene",
                        s -> {
                            int value = 64 + 16 * (int) (s.loop(5) / 1);
                            knob(s, 26, 42, value, 1.8);
                            s.wire(LIVE, 43, 42, 96, 42);
                            s.flow(30, 43, 42, 96, 42);
                            reading(s, 118, 42, Integer.toString(value));
                        },
                        s -> {
                            int value = 32 + 16 * (int) (s.loop(5) / 1);
                            s.wire(LIVE, 32, 26, 124, 26, 124, 54);
                            s.wire(LIVE, 46, 26, 46, 54);
                            s.flow(30, 32, 26, 60, 26);
                            s.flow(30, 98, 26, 124, 26, 124, 54);
                            knob(s, 18, 26, value, 1.5);
                            s.pic("chip", 80, 26);
                            s.text("+10", 80, 26, TEXT, 0.9);
                            reading(s, 46, 66, Integer.toString(value));
                            reading(s, 124, 66, Integer.toString(value + 10));
                        },
                        s -> {
                            s.text("1b", 14, 22, TEXT, 0.9);
                            s.text("1b", 14, 62, TEXT, 0.9);
                            s.wire(COPPER, 24, 22, 62, 22);
                            s.wire(LIVE, 24, 62, 72, 62);
                            s.flow(30, 24, 62, 72, 62);
                            reading(s, 84, 22, "8b");
                            s.pic("lamp_on", 84, 62, 0.8, 0);
                            if (s.t > 0.8) {
                                s.pic("cross", 128, 22);
                                s.pic("check", 128, 62);
                            }
                        })
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .practice()
                .heading("hunt").text("hunting")
                .board("between", AdvancedPanel::between)
                .tried(AdvancedPanel::between, "P1 P2", "D=0", "D=64", "D=245", "D=246")
                .text("round")
                .heading("bit").text("onebit")
                .board("merged", AdvancedPanel::oneBit)
                .tried(AdvancedPanel::oneBit, "N", "A=0", "A=1")
                .heading("world").text("inworld")
                .table("@t.where | @t.sees", "@t.led | @t.led.d", "@t.hex | @t.hex.d", "@t.probe | @t.probe.d")
                .heading("#use").text("use")
                .note("wrong");
    }

    private static Design between() {
        Draft d = draft("Look in between");
        Part dial = d.add("dial", 2, 6).param(64).label("D"), ten = d.add("const8", 2, 13).param(10), add = d.add("add8", 13, 8);
        Part before = d.add("probe", 26, 3).label("P1"), after = d.add("probe", 26, 11).label("P2");
        return d.wire(dial, "Y", add, "A").wire(ten, "Y", add, "B").wire(dial, "Y", before, "A").wire(add, "S", after, "A").design;
    }

    private static Design oneBit() {
        Draft d = draft("One bit on a probe");
        Part a = d.add("switch", 2, 9).label("A"), merge = d.add("merge8", 11, 2), n = d.add("probe", 26, 9).label("N");
        return d.wire(a, "Y", merge, "0").wire(merge, "D", n, "A").design;
    }

    private static Topic buzzer() {
        return Topic.part("buzzer", "buzzer")
                .scene("scene",
                        s -> {
                            Stage l = s.at(s.loop(5));
                            boolean on = in(l.t, 1, 3.4);
                            s.wire(on ? LIVE : COPPER, 34, 42, 62, 42);
                            if (on) {
                                s.flow(30, 34, 42, 58, 42);
                            }
                            s.pic(on ? "switch_on" : "switch", 20, 42);
                            s.pic("buzzer", 78, 42, 2, 0);
                            sound(s, 110, 42, on ? l.t % 0.4 / 0.4 : -1);
                            clicks(l, 20, 42, 1, 3.4);
                        },
                        s -> {
                            Stage l = s.at(s.loop(6));
                            boolean on = in(l.t, 1, 3);
                            s.pic("buzzer", 76, 16);
                            sound(s, 94, 16, on ? l.t % 0.2 / 0.2 : -1);
                            Draw.wave(l, "A", 42, t -> in(t, 1, 3) ? 1 : 0);
                            s.line("5/s", 4, 66, TEXT, 0.7);
                            for (int i = 0; i < 10; i++) {
                                double at = 1 + i * 0.2, x = 146 - (l.t - at) * 28;
                                if (l.t > at && x > 34) {
                                    s.box(x - 2, 60, 2, 12, LIVE);
                                }
                            }
                        },
                        s -> {
                            int i = (int) (s.loop(6) / 2);
                            double period = new double[]{24, 12, 6}[i];
                            s.pic("buzzer", 30, 32, 2, 0);
                            s.text(Integer.toString(i * 12), 30, 66, LIVE, 1.4);
                            for (int x = 56; x < 144; x++) {
                                s.box(x, 40 - 12 * Math.sin((x - s.t * 30) * 2 * Math.PI / period), 1.4, 1.4, LIVE);
                            }
                        })
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .note("silent")
                .heading("#setting").text("setting")
                .table("@t.set | @t.note", "0 | @t.n0", "6 | @t.n6", "8 | @t.n8", "10 | @t.n10", "11 | @t.n11", "12 | @t.n12", "13 | @t.n13", "15 | @t.n15",
                        "17 | @t.n17", "18 | @t.n18", "24 | @t.n24")
                .text("scale")
                .practice()
                .heading("#use").text("use")
                .board("siren", AdvancedPanel::siren)
                .tried(AdvancedPanel::siren, "H L", "S=0 ~20", "S=1 ~5", "S=1 ~15", "S=1 ~25")
                .heading("#boards").example("stock_alarm")
                .note("wrong")
                .see(clock()).see(led());
    }

    /** Two tones by turns, and silence as soon as the switch is off. */
    private static Design siren() {
        Draft d = draft("Siren");
        Part s = d.add("switch", 1, 9).label("S"), clk = d.add("clock", 7, 8).param(10), not = d.add("not", 14, 13);
        Part high = d.add("and", 21, 3), low = d.add("and", 21, 13);
        Part h = d.add("led", 28, 1).param(0).label("H"), l = d.add("led", 28, 17).param(3).label("L");
        Part up = d.add("buzzer", 28, 6).param(18), down = d.add("buzzer", 28, 12).param(12);
        return d.wire(s, "Y", clk, "EN").wire(clk, "CLK", high, "A").wire(clk, "CLK", not, "A").wire(not, "Y", low, "A")
                .wire(s, "Y", high, "B").wire(s, "Y", low, "B").wire(high, "Y", h, "A").wire(high, "Y", up, "A")
                .wire(low, "Y", l, "A").wire(low, "Y", down, "A").design;
    }

    // drawing

    private static Draft draft(String name) {
        return new Draft(name, 0, Examples.SOURCE);
    }

    private static boolean in(double t, double from, double to) {
        return t >= from && t < to;
    }

    /** Whether the time lies in one of the spans from, to, from, to, … */
    private static boolean inside(double t, double... spans) {
        for (int i = 0; i + 1 < spans.length; i += 2) {
            if (in(t, spans[i], spans[i + 1])) {
                return true;
            }
        }
        return false;
    }

    /** A clock that was switched on at 0 and starts dark. */
    private static boolean ticking(double t, double half) {
        return t >= 0 && (long) (t / half) % 2 == 1;
    }

    /** One hand for several clicks, which lie more than 0.6 seconds apart. */
    private static void clicks(Stage s, double x, double y, double... when) {
        double last = when[0];
        for (double w : when) {
            if (s.t > w - 0.6) {
                last = w;
            }
        }
        s.hand(x, y, last);
    }

    /** Something to click, a part and a lamp in one line at the top. */
    private static void line(Stage s, boolean in, boolean press, String part, boolean out) {
        s.wire(in ? LIVE : COPPER, 32, 20, 52, 20);
        s.wire(out ? LIVE : COPPER, 72, 20, 109, 20);
        if (out) {
            s.flow(30, 74, 20, 109, 20);
        }
        if (press) {
            s.pic("button", 20, 19, 1.5, 0);
        } else {
            s.pic(in ? "switch_on" : "switch", 20, 20);
        }
        s.pic(part, 62, 20, 1.4, 0);
        s.pic(out ? "lamp_on" : "lamp", 124, 20);
    }

    /** How many ticks the part in the middle of {@link #line} has counted. */
    private static void count(Stage s, double seconds, int of) {
        s.text((int) (seconds * 20) + " / " + of, 62, 38, seconds > 0 ? LIVE : MUTED, 0.7);
    }

    /** A switch or a button with a lamp. */
    private static void control(Stage s, boolean on, boolean press, double y) {
        s.wire(on ? LIVE : COPPER, 36, y, 109, y);
        if (on) {
            s.flow(30, 38, y, 109, y);
        }
        if (press) {
            s.pic("button", 24, y - 1, 1.7, 0);
        } else {
            s.pic(on ? "switch_on" : "switch", 24, y);
        }
        s.pic(on ? "lamp_on" : "lamp", 124, y);
    }

    /** Full turns of a fast clock inside one tick; those that are over glow. */
    private static void turns(Stage s, double y, int turns, double now) {
        s.line("-" + turns, 8, y, TEXT, 0.9);
        double half = 110.0 / (turns * 2);
        for (int i = 0; i < turns * 2; i++) {
            double x = 34 + i * half;
            boolean high = i % 2 == 0;
            int color = (i + 1.0) / (turns * 2) <= now ? LIVE : COPPER;
            s.box(x, high ? y - 6 : y + 6, half, 1.4, color);
            s.box(x, y - 6, 1.4, 13, color);
        }
    }

    private static void bulb(Stage s, double x, double y, double size, int color, boolean on) {
        double r = size / 2;
        s.box(x - r - 1, y - r - 1, size + 2, size + 2, EDGE);
        s.box(x - r, y - r, size, size, LedColors.of(color, on));
        if (on) {
            s.box(x - r + 2, y - r + 2, size / 5, size / 5, 0xFFFFFFFF);
        }
    }

    private static void reading(Stage s, double x, double y, String text) {
        s.box(x - 20, y - 11, 40, 22, EDGE);
        s.box(x - 19, y - 10, 38, 20, GLASS);
        s.text(text, x, y, GREEN, 1.4);
    }

    private static void digits(Stage s, double x, double y, String text) {
        double w = 12 + text.length() * 13;
        s.box(x - w / 2 - 1, y - 14, w + 2, 28, EDGE);
        s.box(x - w / 2, y - 13, w, 26, GLASS);
        s.text(text, x + 1, y, LIVE, 2);
    }

    /** Rings of sound that go out; {@code phase} from 0 to 1, below 0 is silence. */
    private static void sound(Stage s, double x, double y, double phase) {
        for (int i = 1; i <= 3; i++) {
            if (phase >= (i - 1) / 4.0) {
                s.pic(i == 1 ? "wave_1" : i == 2 ? "wave_2" : "wave_3", x, y);
            }
        }
    }
}
