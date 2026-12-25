package com.cem.create_circuit.client.guide;

import com.cem.create_circuit.logic.Assembler;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.Draft;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.Part;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.DoubleToIntFunction;
import java.util.function.DoubleUnaryOperator;

import static com.cem.create_circuit.client.guide.Stage.*;

final class AdvancedMemory {

    private static final int DARK = 0xFF121412, FACE = 0xFF3C423E, WARM = 0xFF5A4520;
    /** Eight patterns of light, in the picture and on the board. */
    private static final int[] LIGHTS = {129, 66, 36, 24, 24, 36, 66, 129};

    private AdvancedMemory() {
    }

    static List<Topic> topics() {
        Topic edge = clockEdge(), latch = latch(), dff = dff(), toggle = toggle(), reg = reg8(), counter = counter8(),
                rom = rom(), ram = ram(), flags = flagReg(), file = regFile(), stack = stack8();
        edge.heading("#see").see(dff).see(reg).see(counter);
        latch.heading("#see").see(toggle).see(dff);
        dff.heading("#see").see(edge).see(reg);
        reg.heading("#see").see(edge).see(file);
        rom.heading("#see").see(counter).see(ram);
        ram.heading("#see").see(rom).see(reg);
        stack.heading("#see").see(ram).see(counter);
        return List.of(edge, latch, dff, toggle, reg, counter, rom, ram, flags, file, stack);
    }

    // ---- pictures

    /** The time inside a story that repeats, also for moments before it began. */
    private static double within(double t, double seconds) {
        return t - Math.floor(t / seconds) * seconds;
    }

    private static DoubleUnaryOperator during(double seconds, double from, double to) {
        return t -> {
            double at = within(t, seconds);
            return at >= from && at < to ? 1 : 0;
        };
    }

    /** A clock that rises at 0, {@code period}, and so on. */
    private static DoubleUnaryOperator clock(double period) {
        return during(period, 0, period / 2);
    }

    /** What a flip-flop on that clock makes of a signal. */
    private static DoubleUnaryOperator kept(DoubleUnaryOperator signal, double period) {
        return t -> signal.applyAsDouble(Math.floor(t / period) * period - 0.01);
    }

    /** A line with an arrow at every moment at which the clock rises; as wide as {@link Draw#wave}. */
    private static void edges(Stage s, double period, double top, double bottom) {
        for (double e = Math.floor(s.t / period) * period; s.t - e < 3.9; e -= period) {
            double x = 146 - (s.t - e) * 28;
            s.box(x, top, 1, bottom - top, GREEN);
            s.box(x, top - 3, 1, 1, GREEN);
            s.box(x - 1, top - 2, 3, 1, GREEN);
            s.box(x - 2, top - 1, 5, 1, GREEN);
        }
    }

    /** The same as {@link Draw#wave} for a number. */
    private static void lane(Stage s, String name, double y, DoubleToIntFunction value) {
        s.line(name, 4, y, TEXT, 0.7);
        double from = 34;
        int now = value.applyAsInt(s.t - 4);
        for (double x = 35; x <= 146; x++) {
            int next = value.applyAsInt(s.t - (146 - x) / 28);
            if (next == now && x < 146) {
                continue;
            }
            double wide = x - from;
            s.box(from, y - 6, wide, 12, DARK);
            if (wide > 2) {
                s.box(from + 0.7, y - 5, wide - 1.4, 10, now > 0 ? WARM : FACE);
            }
            String text = Integer.toString(now);
            if (s.font.width(text) * 0.7 + 3 < wide) {
                s.text(text, (from + x) / 2, y, now > 0 ? LIVE : MUTED, 0.7);
            }
            from = x;
            now = next;
        }
    }

    /** A row of memory cells with their addresses above; {@code hot} is the chosen one. */
    private static void cells(Stage s, double x, double y, int first, int hot, int... values) {
        for (int i = 0; i < values.length; i++) {
            double left = x + i * 16;
            s.box(left, y - 7, 16, 14, i == hot ? LIVE : DARK);
            s.box(left + 1, y - 6, 14, 12, i == hot ? WARM : FACE);
            if (values[i] >= 0) {
                s.text(Integer.toString(values[i]), left + 8, y, i == hot ? LIVE : TEXT, 0.65);
            }
            s.text(Integer.toString(first + i), left + 8, y - 12, i == hot ? LIVE : MUTED, 0.55);
        }
    }

    /** A part of this chapter in the middle; the things that work it stand on its left. */
    private static void unit(Stage s, String name, double h, String in, String out, int... values) {
        Draw.block(s, name, null, 80, 42, 40, h, in, out, values);
    }

    private static double pin(double h, int count, int k) {
        return 42 - h / 2 + h * (k + 0.5) / count;
    }

    private static void knob(Stage s, String kind, double y) {
        s.pic(kind, 15, y, kind.startsWith("switch") ? 0.8 : 0.85, 0);
    }

    private static String sw(int on) {
        return on == 1 ? "switch_on" : "switch";
    }

    private static void lamp(Stage s, boolean on, double y) {
        if (on) {
            s.flow(26, 100, y, 114, y);
        }
        s.pic(on ? "lamp_on" : "lamp", 137, y, 0.75, 0);
    }

    /** An outage: the battery is crossed out. */
    private static void battery(Stage s, boolean empty, double x, double y) {
        s.pic("battery", x, y, 0.75, 0);
        if (empty) {
            s.pic("cross", x, y);
        }
    }

    // ---- the moment that counts

    private static Topic clockEdge() {
        DoubleUnaryOperator wild = t -> {
            double at = within(t, 4);
            return at > 0.3 && at < 0.5 || at > 0.8 && at < 1.0 || at > 1.3 && at < 2.3 || at > 2.8 && at < 3.1 ? 1 : 0;
        };
        DoubleUnaryOperator key = during(4, 1, 2.4);
        return Topic.of("clock_edge", "clock")
                .scene("scene",
                        s -> {
                            int level = (int) clock(2).applyAsDouble(s.t);
                            s.pic("clock", 60, 18, 1.4, 0);
                            s.wire(level == 1 ? LIVE : COPPER, 73, 18, 90, 18);
                            s.text(Integer.toString(level), 100, 18, level == 1 ? LIVE : MUTED, 1.6);
                            Draw.wave(s, "CLK", 52, clock(2));
                        },
                        s -> {
                            edges(s, 2, 24, 66);
                            Draw.wave(s, "CLK", 46, clock(2));
                        },
                        s -> {
                            edges(s, 2, 9, 76);
                            Draw.wave(s, "CLK", 20, clock(2));
                            Draw.wave(s, "D", 44, key);
                            Draw.wave(s, "Q", 68, kept(key, 2));
                        },
                        s -> {
                            edges(s, 2, 9, 76);
                            Draw.wave(s, "CLK", 20, clock(2));
                            Draw.wave(s, "D", 44, wild);
                            Draw.wave(s, "Q", 68, kept(wild, 2));
                        })
                .text("what").text("camera")
                .heading("#how").text("how")
                .scene("order", march(false), march(true))
                .text("order")
                .heading("who.h").table("@w.part | @w.when", "S, R, RST | @w.now", "T | @w.t", "CLK | @w.clk", "rom | @w.rom")
                .heading("from.h").text("from")
                .heading("#example").text("example").board("board", AdvancedMemory::edgeBoard)
                .heading("tables.h").text("tables")
                .note("wrong");
    }

    /** Numbers that move on by one register at every edge. */
    private static Consumer<Stage> march(boolean all) {
        return s -> {
            int k = (int) (s.t / 1.4);
            double at = within(s.t, 1.4);
            int[] numbers = {5, 8, 3, 7};
            for (int i = 0; i < 3; i++) {
                double x = 36 + i * 40;
                s.wire(at < 0.25 ? LIVE : COPPER, x - 28, 32, x - 12, 32);
                s.box(x - 12, 20, 24, 24, DARK);
                s.box(x - 11, 21, 22, 22, FACE);
                int value = all || i == 0 ? numbers[Math.floorMod(k - i, 4)] : 0;
                s.text(Integer.toString(value), x, 32, value > 0 ? LIVE : MUTED, 1.3);
                s.wire(at < 0.7 ? LIVE : COPPER, x, 45, x, 60);
                if (!all) {
                    break;
                }
            }
            s.wire(at < 0.7 ? LIVE : COPPER, 24, 60, all ? 116 : 36, 60);
            s.line("CLK", 6, 60, at < 0.7 ? LIVE : MUTED, 0.8);
        };
    }

    private static Draft draft(String name, int size) {
        return new Draft(name, size, Examples.SOURCE);
    }

    private static Design edgeBoard() {
        Draft d = draft("Clock edge", 0);
        Part in = d.add("switch", 2, 5).label("D"), clk = d.add("clock", 2, 12).param(20);
        Part dff = d.add("dff", 13, 8);
        Part now = d.add("led", 26, 3).param(1).label("D"), q = d.add("led", 26, 8).param(2).label("Q"), beat = d.add("led", 26, 15).label("CLK");
        d.wire(in, "Y", dff, "D").wire(clk, "CLK", dff, "CLK").wire(in, "Y", now, "A").wire(dff, "Q", q, "A").wire(clk, "CLK", beat, "A");
        return d.design;
    }

    // ---- one bit

    private static Topic latch() {
        DoubleUnaryOperator set = t -> Math.max(during(6, 0.6, 1).applyAsDouble(t), during(6, 1.8, 2.2).applyAsDouble(t));
        return Topic.part("latch", "latch")
                .scene("scene",
                        s -> {
                            double t = s.loop(4);
                            keep(s, t > 1 && t < 1.6, false, t > 1);
                            s.at(t).hand(15, 31, 1);
                        },
                        s -> {
                            double t = s.loop(4);
                            keep(s, false, t > 1 && t < 1.6, t < 1);
                            s.at(t).hand(15, 53, 1);
                        },
                        s -> {
                            double t = s.loop(4);
                            keep(s, true, t > 1 && t < 2.6, t < 1 || t > 2.6);
                            s.at(t).hand(15, 53, 1);
                        },
                        s -> {
                            Draw.wave(s, "S", 18, set);
                            Draw.wave(s, "R", 42, during(6, 3.4, 3.8));
                            Draw.wave(s, "Q", 66, during(6, 0.6, 3.4));
                        })
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .heading("#table").table("S | R | #meaning", "0 | 0 | @t.keep", "1 | 0 | @t.set", "0 | 1 | @t.reset", "1 | 1 | @t.both")
                .text("tried").tried("Q", "S!", "S! ~12", "S! ~12 R!", "S! R!")
                .practice()
                .heading("#use").text("use").board("board", AdvancedMemory::alarmBoard)
                .heading("#boards").example("elevator_call").example("nand_latch")
                .note("wrong");
    }

    private static void keep(Stage s, boolean set, boolean reset, boolean q) {
        unit(s, "LATCH", 44, "S R", "Q", set ? 1 : 0, reset ? 1 : 0, q ? 1 : 0);
        knob(s, "button", 31);
        knob(s, "button", 53);
        lamp(s, q, 42);
    }

    private static Design alarmBoard() {
        Draft d = draft("Alarm", 0);
        Part in = d.add("button", 2, 6).label("S"), done = d.add("button", 2, 13).label("R");
        Part latch = d.add("latch", 11, 8);
        Part led = d.add("led", 25, 6).label("Q"), out = d.add("rs_out", 25, 12);
        d.wire(in, "Y", latch, "S").wire(done, "Y", latch, "R").wire(latch, "Q", led, "A").wire(latch, "Q", out, "A");
        return d.design;
    }

    private static Topic dff() {
        DoubleUnaryOperator data = t -> Math.max(during(8, 0.7, 2.6).applyAsDouble(t), during(8, 4.4, 5.3).applyAsDouble(t));
        return Topic.part("dff", "ram")
                .scene("scene",
                        s -> {
                            int d = s.loop(4) > 1 ? 1 : 0;
                            bit(s, d, 0, 0);
                            s.at(s.loop(4)).hand(15, 31, 1);
                        },
                        s -> {
                            double t = s.loop(4);
                            bit(s, 1, t > 1 && t < 1.6 ? 1 : 0, t > 1 ? 1 : 0);
                            s.at(t).hand(15, 53, 1);
                        },
                        s -> {
                            double t = s.loop(4);
                            bit(s, t > 1 ? 0 : 1, 0, 1);
                            s.at(t).hand(15, 31, 1);
                        },
                        s -> {
                            edges(s, 2, 9, 76);
                            Draw.wave(s, "CLK", 20, clock(2));
                            Draw.wave(s, "D", 44, data);
                            Draw.wave(s, "Q", 68, kept(data, 2));
                        })
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .heading("#table").text("tried")
                .tried("Q /Q", "D=1", "D=1 CLK!", "D=1 CLK! D=0", "D=0 CLK! D=1")
                .practice()
                .heading("chain.h").text("chain")
                .scene("chain", s -> {
                    int k = (int) (s.t / 1.1);
                    double at = within(s.t, 1.1);
                    int in = Math.floorMod(k, 5) == 4 ? 1 : 0;
                    s.text("D", 9, 24, MUTED, 0.8);
                    s.text(Integer.toString(in), 9, 36, in == 1 ? LIVE : MUTED);
                    s.wire(in == 1 ? LIVE : COPPER, 16, 36, 28, 36);
                    for (int i = 0; i < 3; i++) {
                        double x = 41 + i * 42;
                        boolean on = Math.floorMod(k - i, 5) == 0 && k - i >= 0;
                        s.box(x - 12, 24, 24, 24, DARK);
                        s.box(x - 11, 25, 22, 22, on ? WARM : FACE);
                        s.text(on ? "1" : "0", x, 36, on ? LIVE : MUTED, 1.3);
                        s.wire(on ? LIVE : COPPER, x + 13, 36, x + (i < 2 ? 28 : 20), 36);
                        s.wire(at < 0.5 ? LIVE : COPPER, x, 49, x, 64);
                    }
                    s.wire(at < 0.5 ? LIVE : COPPER, 26, 64, 125, 64);
                    s.line("CLK", 6, 64, at < 0.5 ? LIVE : MUTED, 0.8);
                })
                .board("board", AdvancedMemory::shiftBoard)
                .heading("#use").text("use")
                .heading("#boards").example("counter4").example("bit_register")
                .note("wrong");
    }

    private static void bit(Stage s, int d, int clk, int q) {
        unit(s, "DFF", 44, "D CLK", "Q /Q", d, clk, q, 1 - q);
        knob(s, sw(d), 31);
        knob(s, "button", 53);
        lamp(s, q == 1, 31);
    }

    private static Design shiftBoard() {
        Draft d = draft("Shift register", 0);
        Part before = d.add("switch", 1, 3).label("D"), clk = d.add("button", 1, 15).label("CLK");
        for (int i = 0; i < 3; i++) {
            Part bit = d.add("dff", 7 + i * 8, 4), led = d.add("led", 9 + i * 8, 11).param(i).label("Q" + (i + 1));
            d.wire(before, i == 0 ? "Y" : "Q", bit, "D").wire(clk, "Y", bit, "CLK").wire(bit, "Q", led, "A");
            before = bit;
        }
        return d.design;
    }

    private static Topic toggle() {
        DoubleUnaryOperator press = during(1.6, 0, 0.4);
        return Topic.part("toggle", "toggle")
                .scene("scene",
                        s -> {
                            double t = s.loop(4);
                            flip(s, t > 1 && t < 1.6, false, t > 1);
                            s.at(t).hand(15, 31, 1);
                        },
                        s -> {
                            double t = s.loop(4);
                            flip(s, t > 1 && t < 1.6, false, t < 1);
                            s.at(t).hand(15, 31, 1);
                        },
                        s -> {
                            double t = s.loop(5);
                            flip(s, t > 1 && t < 4, false, t > 1);
                            s.at(t).hand(15, 31, 1);
                        },
                        s -> {
                            edges(s, 1.6, 19, 66);
                            Draw.wave(s, "T", 30, press);
                            Draw.wave(s, "Q", 58, during(3.2, 0, 1.6));
                        })
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .heading("#table").text("tried")
                .tried("Q", "T!", "T! ~12", "T! ~12 T!", "T! ~12 R!", "R! T!")
                .practice()
                .heading("#use").text("use").example("remote_toggle")
                .heading("half.h").text("half").board("board", AdvancedMemory::halfBoard)
                .note("wrong");
    }

    private static void flip(Stage s, boolean t, boolean r, boolean q) {
        unit(s, "T-FF", 44, "T R", "Q", t ? 1 : 0, r ? 1 : 0, q ? 1 : 0);
        knob(s, "button", 31);
        knob(s, "button", 53);
        lamp(s, q, 42);
    }

    private static Design halfBoard() {
        Draft d = draft("Halves", 0);
        Part clk = d.add("clock", 2, 8).param(10), first = d.add("toggle", 10, 8), second = d.add("toggle", 18, 8);
        Part a = d.add("led", 27, 3).label("T"), b = d.add("led", 27, 9).param(1).label("Q1"), c = d.add("led", 27, 15).param(2).label("Q2");
        d.wire(clk, "CLK", first, "T").wire(first, "Q", second, "T").wire(clk, "CLK", a, "A").wire(first, "Q", b, "A").wire(second, "Q", c, "A");
        return d.design;
    }

    // ---- one byte

    private static Topic reg8() {
        DoubleToIntFunction data = t -> {
            double at = within(t, 6);
            return at < 1.3 ? 16 : at < 2.6 ? 80 : at < 4.5 ? 48 : 200;
        };
        return Topic.part("reg8", "ram")
                .scene("scene",
                        s -> {
                            double t = s.loop(4);
                            register(s, 48, 1, t > 1 && t < 1.6 ? 1 : 0, 0, t > 1 ? 48 : 0);
                            s.at(t).hand(15, 50, 1);
                        },
                        s -> {
                            double t = s.loop(4);
                            register(s, t < 1 ? 48 : t < 2 ? 80 : 112, 1, 0, 0, 48);
                            s.at(t < 1.6 ? t : t - 1).hand(15, 18, 1);
                        },
                        s -> {
                            double t = s.loop(4);
                            register(s, 112, 0, t > 1 && t < 1.6 ? 1 : 0, 0, 48);
                            s.at(t).hand(15, 50, 1);
                        },
                        s -> {
                            double t = s.loop(4);
                            register(s, 112, 1, 0, t > 1 && t < 1.6 ? 1 : 0, t > 1 ? 0 : 48);
                            s.at(t).hand(15, 66, 1);
                        },
                        s -> {
                            edges(s, 2, 9, 76);
                            Draw.wave(s, "CLK", 20, clock(2));
                            lane(s, "D", 44, data);
                            lane(s, "Q", 68, t -> data.applyAsInt(Math.floor(t / 2) * 2 - 0.01));
                        })
                .text("what")
                .heading("#pins").pins()
                .heading("bits.h").text("bits")
                .scene("bits", s -> {
                    double t = s.loop(5);
                    int in = t < 2.5 ? 77 : 178, out = t < 1.2 ? 178 : t < 3.7 ? 77 : 178;
                    boolean now = t > 1.2 && t < 1.7 || t > 3.7 && t < 4.2;
                    s.line("D", 4, 16, MUTED, 0.8);
                    s.line("Q", 4, 58, MUTED, 0.8);
                    for (int i = 0; i < 8; i++) {
                        s.wire(now ? LIVE : DIM, 21 + i * 16, 34, 21 + i * 16, 47);
                    }
                    Draw.bits(s, in, 77, 16);
                    Draw.bits(s, out, 77, 58);
                })
                .heading("#how").text("how").text("how2")
                .heading("#table").text("tried")
                .tried("Q", "D=48 EN=1 CLK!", "D=48 EN=0 CLK!", "EN=1 CLK! D=48", "EN=1 D=9 CLK! RST!")
                .practice()
                .heading("#use").text("use").board("board", AdvancedMemory::beforeBoard).text("board.how")
                .heading("#boards").example("register8")
                .note("wrong");
    }

    private static void register(Stage s, int d, int en, int clk, int rst, int q) {
        unit(s, "REG", 64, "D EN CLK RST", "Q", d, en, clk, rst, q);
        knob(s, "dial", 18);
        knob(s, sw(en), 34);
        knob(s, "button", 50);
        knob(s, "button", 66);
    }

    private static Design beforeBoard() {
        Draft d = draft("Now and before", 0);
        Part in = d.add("dial", 1, 5).label("D"), clk = d.add("button", 1, 15).label("CLK");
        Part first = d.add("reg8", 8, 5), second = d.add("reg8", 18, 5);
        Part now = d.add("probe", 27, 3).label("1"), before = d.add("probe", 27, 9).label("2");
        d.wire(in, "Y", first, "D").wire(first, "Q", second, "D").wire(clk, "Y", first, "CLK").wire(clk, "Y", second, "CLK");
        d.wire(first, "Q", now, "A").wire(second, "Q", before, "A");
        return d.design;
    }

    private static Topic counter8() {
        return Topic.part("counter8", "ram")
                .scene("scene",
                        s -> {
                            double t = s.loop(6);
                            int k = (int) Math.min(5, t);
                            count(s, 0, 1, t % 1 < 0.4 && k > 0 ? 1 : 0, 0, 0, k);
                            s.at(k > 0 ? 1 + t % 1 : t).hand(15, 42, 1);
                        },
                        s -> {
                            double t = s.loop(4);
                            count(s, 48, 1, t > 1 && t < 1.6 ? 1 : 0, 1, 0, t > 1 ? 48 : 5);
                            s.at(t).hand(15, 42, 1);
                        },
                        s -> {
                            double t = s.loop(5);
                            count(s, 0, 1, t > 1 && t < 1.5 || t > 3 && t < 3.5 ? 1 : 0, 0, 0, t < 1 ? 254 : t < 3 ? 255 : 0);
                            s.at(t < 2.4 ? t : t - 2).hand(15, 42, 1);
                        },
                        s -> {
                            double t = s.loop(4);
                            count(s, 0, 1, 0, 0, t > 1 && t < 1.6 ? 1 : 0, t > 1 ? 0 : 37);
                            s.at(t).hand(15, 70, 1);
                        },
                        s -> {
                            edges(s, 1, 19, 66);
                            Draw.wave(s, "CLK", 30, clock(1));
                            lane(s, "Q", 58, t -> Math.max(0, (int) Math.floor(t) + 5) % 256);
                        })
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .heading("order.h").table("#value | #meaning", "RST=1 | @o.rst", "LD=1 | @o.ld", "EN=1 | @o.en", "EN=0 | @o.off")
                .heading("#table").text("tried")
                .tried("Q CO", "CLK!", "EN=1 CLK!", "D=48 LD=1 CLK!", "D=255 LD=1 CLK!", "EN=1 CLK! RST!")
                .practice()
                .heading("limit.h").text("limit").board("board", AdvancedMemory::fiveBoard)
                .heading("chain.h").text("chain")
                .scene("chain", s -> {
                    int n = 253 + (int) s.loop(6);
                    tile(s, "1", n & 255, 40);
                    tile(s, "2", n >> 8, 112);
                    boolean full = (n & 255) == 255;
                    s.wire(full ? LIVE : COPPER, 61, 26, 91, 26);
                    s.text("CO", 76, 17, full ? LIVE : MUTED, 0.7);
                    if (full) {
                        s.flow(26, 61, 26, 91, 26);
                    }
                    s.text((n >> 8) + " x 256 + " + (n & 255) + " = " + n, 76, 66, TEXT, 0.85);
                })
                .board("wide", AdvancedMemory::wideBoard)
                .heading("#use").text("use")
                .heading("#boards").example("traffic_light").example("running_light")
                .note("wrong");
    }

    private static void tile(Stage s, String name, int value, double x) {
        s.box(x - 20, 10, 40, 38, DARK);
        s.box(x - 19, 11, 38, 36, FACE);
        s.text(name, x, 18, MUTED, 0.7);
        s.text(Integer.toString(value), x, 33, value > 0 ? LIVE : MUTED, 1.4);
    }

    private static void count(Stage s, int d, int en, int clk, int ld, int rst, int q) {
        unit(s, "CNT", 70, "D EN CLK LD RST", "Q CO", d, en, clk, ld, rst, q, q == 255 ? 1 : 0);
        s.pic("dial", 15, 14, 0.8, 0);
        s.pic(sw(en), 15, 28, 0.7, 0);
        s.pic("button", 15, 42, 0.8, 0);
        s.pic(sw(ld), 15, 56, 0.7, 0);
        s.pic("button", 15, 70, 0.8, 0);
        lamp(s, q == 255, pin(70, 2, 1));
    }

    private static Design fiveBoard() {
        Draft d = draft("Count to five", 0);
        Part clk = d.add("button", 1, 6).label("CLK"), five = d.add("const8", 9, 16).param(5);
        Part count = d.add("counter8", 8, 3), same = d.add("cmp8", 18, 10);
        Part show = d.add("probe", 27, 3).label("Q");
        d.wire(clk, "Y", count, "CLK").wire(count, "Q", show, "A").wire(count, "Q", same, "A").wire(five, "Y", same, "B");
        d.wire(same, "=", count, "RST");
        return d.design;
    }

    private static Design wideBoard() {
        Draft d = draft("Count to 65535", 1);
        Part in = d.add("dial", 2, 4).param(250).label("D"), clk = d.add("button", 2, 10).label("CLK"), ld = d.add("switch", 2, 16).label("LD");
        Part low = d.add("counter8", 12, 4), high = d.add("counter8", 28, 4);
        Part q1 = d.add("probe", 42, 3).label("Q1"), q2 = d.add("probe", 42, 9).label("Q2");
        d.wire(in, "Y", low, "D").wire(clk, "Y", low, "CLK").wire(ld, "Y", low, "LD").wire(low, "CO", high, "EN").wire(clk, "Y", high, "CLK");
        d.wire(low, "Q", q1, "A").wire(high, "Q", q2, "A");
        return d.design;
    }

    // ---- many bytes

    private static Topic rom() {
        int[] squares = {0, 1, 4, 9, 16, 25, 36, 49};
        return Topic.part("rom", "ram")
                .scene("scene",
                        s -> {
                            int a = (int) (s.t / 1.2) % 8;
                            cells(s, 12, 34, 0, a, squares);
                            s.text(a + " : " + squares[a], 76, 62, LIVE, 1.2);
                        },
                        s -> look(s, (int) (s.t / 1.5) % 8, within(s.t, 1.5), squares),
                        s -> {
                            int a = (int) (s.t / 1.5) % 8;
                            look(s, a, within(s.t, 1.5), 7, 9, 5, 0, 0, 0, 0, 0);
                        },
                        s -> {
                            double t = s.loop(5);
                            boolean off = t > 1.5 && t < 3.5;
                            cells(s, 12, 30, 0, off ? -1 : 3, squares);
                            battery(s, off, 40, 62);
                            s.text("Q " + (off ? 0 : 9), 100, 62, off ? MUTED : LIVE, 1.2);
                        })
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .heading("#table").tried("Q", "A=0", "A=16", "A=32", "A=48", "A=64", "A=255")
                .practice()
                .heading("hex.h").text("hex")
                .table("@h.dec | Hex", "0 | 00", "9 | 09", "10 | 0A", "15 | 0F", "16 | 10", "32 | 20", "100 | 64", "255 | FF")
                .text("hex.how")
                .heading("fill.h")
                .scene("fill",
                        s -> typed(s, "00 01 04 09 10", new int[]{2, 5, 8, 11, 14}, 0, 1, 4, 9, 16),
                        s -> typed(s, "\"HI\", 0A", new int[]{2, 3, 8}, 72, 73, 10),
                        s -> typed(s, "10 0A ; abc", new int[]{2, 5}, 16, 10))
                .text("fill")
                .code("; 8 x 8", "81 42 24 18", "18 24 42 81", "\"HELLO\", 0A, 00")
                .table("@f.write | #meaning", "0A | @f.byte", "A | @f.one", "0A1B2C | @f.long", "\"HI\" | @f.text", "; ... | @f.note",
                        "0x0A | @f.zero", "123 | @f.three")
                .text("fill2")
                .heading("pages.h")
                .scene("pages",
                        s -> {
                            int page = (int) (s.t / 1.3) % 16;
                            for (int i = 0; i < 16; i++) {
                                boolean on = i == page;
                                s.box(12 + i * 8, on ? 8 : 13, 7, 18, on ? LIVE : DIM);
                                s.box(13 + i * 8, on ? 9 : 14, 5, 16, on ? WARM : FACE);
                            }
                            s.text("PG " + page, 76, 39, LIVE, 0.8);
                            int[] values = new int[8];
                            for (int i = 0; i < 8; i++) {
                                values[i] = (page * 37 + i * 11) & 255;
                            }
                            cells(s, 12, 66, page * 256, -1, values);
                        },
                        s -> {
                            s.text("PG 2", 40, 20, TEXT);
                            s.text("A 5", 112, 20, TEXT);
                            if (s.t > 0.8) {
                                s.text("2 x 256 + 5", 76, 42, MUTED);
                            }
                            if (s.t > 1.8) {
                                s.text("517", 76, 64, LIVE, 1.2 + 0.3 * s.go(1.8, 0.4));
                            }
                        })
                .text("pages")
                .table("PG | @p.range", "0 | 0 - 255", "1 | 256 - 511", "2 | 512 - 767", "15 | 3840 - 4095")
                .text("pages2")
                .heading("stays.h").text("stays")
                .heading("#use").text("use")
                .scene("player", s -> {
                    int a = (int) (s.t / 0.7) % 8;
                    cells(s, 12, 26, 0, a, LIGHTS);
                    Draw.bits(s, LIGHTS[a], 76, 54);
                })
                .board("lights", AdvancedMemory::lightsBoard).text("lights.how")
                .board("letters", AdvancedMemory::lettersBoard).text("letters.how")
                .note("wrong");
    }

    /** The dial picks a cell and its number falls down to Q. */
    private static void look(Stage s, int a, double at, int... values) {
        double x = 20 + a * 16;
        cells(s, 12, 26, 0, a, values);
        s.wire(BLUE, 46, 62, 46, 46, x, 46, x, 35);
        s.pic("dial", 14, 62, 0.85, 0);
        s.line("A " + a, 26, 62, TEXT, 0.8);
        double v = s.at(at).go(0.2, 0.6);
        s.text("Q", 108, 64, MUTED, 0.9);
        s.text(Integer.toString(values[a]), mix(x, 126, v), mix(26, 64, v), LIVE, 0.65 + 0.55 * v);
    }

    /** Text appears letter by letter; a cell is filled when so many letters are there. */
    private static void typed(Stage s, String text, int[] when, int... values) {
        int n = (int) Math.min(text.length(), Math.max(0, (s.loop(text.length() * 0.3 + 3) - 0.4) / 0.3));
        s.box(8, 6, 136, 30, 0xFF56605A);
        s.box(9, 7, 134, 28, DARK);
        s.line("1", 12, 20, DIM, 0.9);
        String shown = text.substring(0, n);
        int note = shown.indexOf(';');
        String code = note < 0 ? shown : shown.substring(0, note);
        s.line(code, 24, 20, TEXT, 0.9);
        double end = 24 + s.font.width(code) * 0.9;
        if (note >= 0) {
            s.line(shown.substring(note), end, 20, DIM, 0.9);
            end += s.font.width(shown.substring(note)) * 0.9;
        }
        if (s.blink(0.8)) {
            s.box(end + 1, 15, 1, 9, LIVE);
        }
        int[] cells = new int[8];
        int last = -1;
        for (int i = 0; i < 8; i++) {
            cells[i] = i < values.length && n >= when[i] ? values[i] : 0;
            last = i < values.length && n >= when[i] ? i : last;
        }
        cells(s, 12, 66, 0, last, cells);
    }

    private static Part program(Part rom, String text) {
        rom.text = text;
        rom.data = Assembler.hex(text).code();
        return rom;
    }

    private static Design lightsBoard() {
        Draft d = draft("Light show", 1);
        Part clk = d.add("clock", 2, 8).param(4), count = d.add("counter8", 10, 5), bits = d.add("split8", 20, 18);
        Part rom = program(d.add("rom", 26, 5), "01 02 04 08 10 20 40 80\n81 42 24 18 18 24 42 81"), split = d.add("split8", 36, 3);
        d.wire(clk, "CLK", count, "CLK").wire(count, "Q", rom, "A").wire(rom, "Q", split, "D").wire(count, "Q", bits, "D");
        d.tag(bits, "4", "end").tag(count, "RST", "end");
        for (int i = 0; i < 8; i++) {
            d.wire(split, "" + i, d.add("led", 48, 3 + i * 2).param(i % 4), "A");
        }
        return d.design;
    }

    private static Design lettersBoard() {
        Draft d = draft("Letters", 1);
        Part clk = d.add("clock", 2, 6).param(3), count = d.add("counter8", 11, 3), rom = program(d.add("rom", 24, 3), "00 \"HELLO\"");
        Part not = d.add("not", 11, 16), screen = d.add("terminal", 36, 6);
        d.wire(clk, "CLK", count, "CLK").wire(clk, "CLK", not, "A").wire(count, "Q", rom, "A").wire(rom, "Q", screen, "D").wire(not, "Y", screen, "WR");
        return d.design;
    }

    private static Topic ram() {
        return Topic.part("ram", "ram")
                .scene("scene",
                        s -> {
                            double t = s.loop(4.5), fly = s.at(t).go(1.5, 0.5);
                            memory(s, 2, 80, 1, t > 1.5 && t < 2.1, fly == 1 ? new int[]{0, 0, 80, 0, 0, 0, 0, 0} : new int[8]);
                            if (fly > 0 && fly < 1) {
                                s.text("80", mix(50, 52, fly), mix(48, 24, fly), LIVE, 0.8);
                            }
                            s.at(t).hand(126, 56, 1.5);
                        },
                        s -> {
                            double t = s.loop(6);
                            memory(s, t < 1.2 ? 2 : t < 3.6 ? 5 : 2, 80, 0, false, 0, 0, 80, 0, 0, 33, 0, 0);
                        },
                        s -> {
                            double t = s.loop(4);
                            memory(s, 2, 200, 0, t > 1 && t < 1.6, 0, 0, 80, 0, 0, 33, 0, 0);
                            if (t > 1 && t < 2.4) {
                                s.pic("cross", 52, 48, 0.8, 0);
                            }
                            s.at(t).hand(126, 56, 1);
                        },
                        s -> {
                            double t = s.loop(6);
                            boolean off = t > 1.5 && t < 3.5;
                            cells(s, 12, 30, 0, off ? -1 : 2, t < 1.5 ? new int[]{12, 7, 80, 5, 64, 33, 1, 90} : new int[8]);
                            battery(s, off, 40, 62);
                            s.text("Q " + (t < 1.5 ? 80 : 0), 100, 62, t < 1.5 ? LIVE : MUTED, 1.2);
                        })
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how").text("how2")
                .heading("#table").text("tried")
                .tried("Q", "D=80 WE=1 CLK!", "D=80 WE=0 CLK!", "WE=1 CLK! D=80")
                .practice()
                .heading("address.h").text("address")
                .table("PG | A | @a.cell", "0 | 0 | 0", "0 | 255 | 255", "1 | 0 | 256", "2 | 5 | 517", "15 | 255 | 4095")
                .heading("lives.h").text("lives")
                .table("@l.what | @l.after", "@l.power | @l.gone", "@l.world | @l.kept", "@l.far | @l.wait", "@l.break | @l.gone",
                        "@l.edit | @l.gone", "@l.reset | @l.gone")
                .text("lives2")
                .heading("#use").text("use")
                .scene("log",
                        s -> {
                            int k = (int) s.loop(9);
                            int[] values = {12, 30, 55, 90, 84, 61, 40, 22}, now = new int[8];
                            System.arraycopy(values, 0, now, 0, Math.min(8, k));
                            tape(s, Math.min(7, k), 1, now, "D " + values[Math.min(7, k)]);
                        },
                        s -> {
                            int k = (int) s.loop(8);
                            int[] values = {12, 30, 55, 90, 84, 61, 40, 22};
                            tape(s, k, 0, values, "Q " + values[k]);
                        })
                .board("board", AdvancedMemory::recorderBoard).text("board.how")
                .heading("#boards").example("computer")
                .note("wrong");
    }

    private static void memory(Stage s, int a, int d, int we, boolean clk, int... values) {
        cells(s, 12, 24, 0, a, values);
        s.line("A " + a, 8, 48, TEXT, 0.8);
        s.line("D " + d, 40, 48, TEXT, 0.8);
        s.line("WE " + we, 78, 48, we == 1 ? LIVE : MUTED, 0.8);
        s.line("Q " + values[a], 8, 68, values[a] > 0 ? LIVE : MUTED, 1.1);
        s.pic("button", 126, 56);
        s.text("CLK", 126, 71, clk ? LIVE : MUTED, 0.7);
    }

    /** A counter leads through the cells, one step with every clock. */
    private static void tape(Stage s, int at, int we, int[] values, String number) {
        cells(s, 12, 24, 0, at, values);
        double x = 20 + at * 16;
        s.wire(we == 1 ? RED : GREEN, x, 34, x, 42);
        s.text(number, Math.clamp(x, 24, 128), 50, we == 1 ? RED : GREEN, 0.9);
        s.text("WE " + we, 76, 70, we == 1 ? LIVE : MUTED, 0.9);
    }

    private static Design recorderBoard() {
        Draft d = draft("Recorder", 1);
        Part in = d.add("dial", 2, 14).label("D"), we = d.add("switch", 2, 19).label("WE");
        Part clk = d.add("button", 2, 5).label("CLK"), rst = d.add("button", 2, 9).label("RST");
        Part count = d.add("counter8", 12, 2), ram = d.add("ram", 26, 8);
        Part at = d.add("probe", 42, 3).label("A"), q = d.add("probe", 42, 12).label("Q");
        d.wire(clk, "Y", count, "CLK").wire(rst, "Y", count, "RST").wire(count, "Q", ram, "A").wire(count, "Q", at, "A");
        d.wire(in, "Y", ram, "D").wire(we, "Y", ram, "WE").wire(clk, "Y", ram, "CLK").wire(ram, "Q", q, "A");
        return d.design;
    }

    // ---- inside a processor

    private static Topic flagReg() {
        return Topic.part("flag_reg", "ram")
                .scene("scene",
                        s -> {
                            double t = s.loop(4);
                            flags(s, 3, t > 1 ? 3 : 0, 1, t > 1 && t < 1.6);
                            s.at(t).hand(134, 24, 1);
                        },
                        s -> flags(s, new int[]{3, 0, 4, 9}[(int) (s.t / 0.9) % 4], 3, 1, false),
                        s -> {
                            double t = s.loop(4);
                            flags(s, 12, 3, 0, t > 1 && t < 1.6);
                            s.at(t).hand(134, 24, 1);
                        })
                .text("what")
                .heading("#pins").pins()
                .heading("names.h").text("names")
                .table("#pin | @n.worth | #meaning", "Z | 1 | @n.z", "C | 2 | @n.c", "N | 4 | @n.n", "V | 8 | @n.v")
                .heading("#how").text("how")
                .heading("#table").text("tried")
                .tried("F", "Z=1 WE=1 CLK!", "C=1 WE=1 CLK!", "N=1 WE=1 CLK!", "V=1 WE=1 CLK!", "Z=1 WE=0 CLK!")
                .practice()
                .heading("why.h").text("why")
                .heading("#use").text("use").board("board", AdvancedMemory::flagBoard).text("board.how")
                .heading("#boards").example("modular_cpu")
                .note("wrong");
    }

    private static void flags(Stage s, int in, int f, int we, boolean clk) {
        String[] names = {"Z", "C", "N", "V"};
        for (int i = 0; i < 4; i++) {
            double x = 22 + i * 26;
            boolean from = (in >> i & 1) == 1, now = (f >> i & 1) == 1;
            s.text(names[i], x, 10, MUTED, 0.8);
            s.text(from ? "1" : "0", x, 21, from ? LIVE : MUTED);
            s.wire(clk && we == 1 ? LIVE : COPPER, x, 28, x, 36);
            s.box(x - 9, 38, 18, 16, DARK);
            s.box(x - 8, 39, 16, 14, now ? LIVE : FACE);
            s.text(now ? "1" : "0", x, 46, now ? DARK : MUTED);
            s.text(Integer.toString(1 << i), x, 60, now ? LIVE : DIM, 0.7);
        }
        s.text("F = " + f, 61, 73, f > 0 ? LIVE : MUTED, 0.9);
        s.pic("button", 134, 24);
        s.text("CLK", 134, 39, clk ? LIVE : MUTED, 0.6);
        s.text("WE " + we, 134, 54, we == 1 ? LIVE : MUTED, 0.7);
    }

    private static Design flagBoard() {
        Draft d = draft("Flags", 1);
        Part a = d.add("dial", 1, 3).param(16).label("A"), b = d.add("dial", 1, 8).param(32).label("B"), op = d.add("const8", 1, 13).param(2);
        Part half = d.add("nibbles", 6, 12), alu = d.add("alu8_pro", 14, 3);
        Part reg = d.add("flag_reg", 28, 4), one = d.add("const1", 21, 19), clk = d.add("button", 21, 23).label("CLK");
        Part split = d.add("split4", 38, 6), y = d.add("probe", 28, 1).label("Y");
        d.wire(a, "Y", alu, "A").wire(b, "Y", alu, "B").wire(op, "Y", half, "D").wire(half, "LO", alu, "OP").wire(alu, "Y", y, "A");
        String[] names = {"Z", "C", "N", "V"};
        for (String n : names) {
            d.wire(alu, n, reg, n);
        }
        d.wire(one, "Y", reg, "WE").wire(clk, "Y", reg, "CLK").wire(reg, "F", split, "D");
        for (int i = 0; i < 4; i++) {
            d.wire(split, "" + i, d.add("led", 49, 4 + i * 4).param(i).label(names[i]), "A");
        }
        return d.design;
    }

    private static Topic regFile() {
        return Topic.part("reg_file", "ram")
                .scene("scene",
                        s -> {
                            double t = s.loop(4);
                            drawers(s, 80, 1, 0, 0, t > 1 && t < 1.6, 5, t > 1 ? 80 : 0, 0, 32);
                            s.at(t).hand(16, 70, 1);
                        },
                        s -> {
                            int k = (int) (s.t / 1.3);
                            drawers(s, 0, -1, k % 4, (k / 2 + 1) % 4, false, 5, 80, 17, 32);
                        },
                        s -> {
                            int k = (int) s.loop(6), r0 = 5 + k * 10;
                            drawers(s, r0 + 10, 0, 0, 1, s.t % 1 < 0.4 && k > 0, r0, 10, 0, 0);
                            s.text("+", 128, 41, TEXT);
                        })
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how").text("how2")
                .heading("#table").text("steps")
                .table("RD | D | RS1 | RS2 | A | B", "1 | 80 | 1 | 0 | 80 | 0", "2 | 16 | 1 | 2 | 80 | 16", "1 | 48 | 1 | 2 | 48 | 16",
                        "5 | 32 | 1 | 2 | 32 | 16")
                .text("steps2")
                .practice()
                .heading("number.h").text("number")
                .table("RD, RS1, RS2 | @n.reg", "0, 4, 8, 12 | R0", "1, 5, 9, 13 | R1", "2, 6, 10, 14 | R2", "3, 7, 11, 15 | R3")
                .heading("add.h").text("add").board("board", AdvancedMemory::sumBoard).text("board.how")
                .heading("#use").text("use")
                .heading("#boards").example("modular_cpu")
                .note("wrong");
    }

    /** Four drawers: D goes in on the left, A and B come out on the right. */
    private static void drawers(Stage s, int d, int rd, int rs1, int rs2, boolean clk, int... values) {
        if (rd >= 0) {
            double y = 14 + rd * 18;
            s.wire(clk ? LIVE : COPPER, 34, 30, 44, 30, 44, y, 54, y);
            s.line("D " + d, 6, 30, TEXT, 0.8);
            s.line("RD " + rd, 6, 45, MUTED, 0.7);
            s.pic("button", 16, 70, 0.9, 0);
            s.text("CLK", 34, 70, clk ? LIVE : MUTED, 0.6);
        }
        double a = 14 + rs1 * 18, b = 14 + rs2 * 18;
        s.wire(BLUE, 98, a, 104, a, 104, 18, 112, 18);
        s.wire(GREEN, 98, b + 3, 108, b + 3, 108, 58, 112, 58);
        for (int i = 0; i < 4; i++) {
            double y = 14 + i * 18;
            s.box(54, y - 8, 44, 16, DARK);
            s.box(55, y - 7, 42, 14, FACE);
            s.line("R" + i, 58, y, MUTED, 0.7);
            s.text(Integer.toString(values[i]), 84, y, values[i] > 0 ? LIVE : MUTED, 0.9);
        }
        s.line("A " + values[rs1], 115, 18, BLUE, 0.9);
        s.line("RS1 " + rs1, 115, 28, MUTED, 0.6);
        s.line("B " + values[rs2], 115, 58, GREEN, 0.9);
        s.line("RS2 " + rs2, 115, 68, MUTED, 0.6);
    }

    private static Design sumBoard() {
        Draft d = draft("Adding machine", 1);
        Part in = d.add("dial", 2, 4).label("D"), load = d.add("switch", 2, 9).label("S"), clk = d.add("button", 2, 26).label("CLK");
        Part mux = d.add("mux8", 10, 5), rd = d.add("merge4", 10, 14);
        Part zero = d.add("const8", 17, 1).param(0), one = d.add("const8", 17, 4).param(1), r0 = d.add("nibbles", 22, 0), r1 = d.add("nibbles", 22, 4);
        Part we = d.add("const1", 20, 22), file = d.add("reg_file", 30, 8), add = d.add("add8", 40, 9);
        Part show = d.add("probe", 50, 5).label("R0"), other = d.add("probe", 50, 18).label("R1");
        d.wire(in, "Y", mux, "B").wire(load, "Y", mux, "S").wire(load, "Y", rd, "0");
        d.wire(zero, "Y", r0, "D").wire(one, "Y", r1, "D").wire(r0, "LO", file, "RS1").wire(r1, "LO", file, "RS2");
        d.wire(rd, "D", file, "RD").wire(mux, "Y", file, "D").wire(we, "Y", file, "WE").wire(clk, "Y", file, "CLK");
        d.wire(file, "A", add, "A").wire(file, "B", add, "B").wire(file, "A", show, "A").wire(file, "B", other, "A");
        d.tag(add, "S", "sum").tag(mux, "A", "sum");
        return d.design;
    }

    private static Topic stack8() {
        return Topic.part("stack8", "ram")
                .scene("scene",
                        s -> {
                            double t = s.loop(5);
                            int n = (int) Math.min(3, t / 1.3);
                            pile(s, n, 16, 32, 48);
                            if (n < 3) {
                                double v = s.at(t % 1.3).go(0.2, 1.05);
                                plate(s, mix(28, 76, Math.min(1, v * 2)), mix(18, 66 - n * 10, Math.max(0, v * 2 - 1)), 16 * (n + 1));
                            }
                            s.line("PUSH", 8, 44, LIVE, 0.8);
                        },
                        s -> {
                            double t = s.loop(5);
                            int n = 3 - (int) Math.min(3, (t + 0.5) / 1.3);
                            pile(s, n, 16, 32, 48);
                            double v = s.at((t + 0.5) % 1.3).go(0, 1);
                            if (n < 3 && t + 0.5 < 3.9 + 1.2 && v < 1) {
                                plate(s, mix(76, 28, Math.max(0, v * 2 - 1)), mix(66 - n * 10, 18, Math.min(1, v * 2)), 16 * (n + 1));
                            }
                            s.line("POP", 8, 44, LIVE, 0.8);
                        },
                        s -> {
                            double t = s.loop(4);
                            for (int i = 0; i < 16; i++) {
                                s.box(54, 72 - i * 3.4, 44, 2.6, i % 2 == 0 ? COPPER : LIVE);
                            }
                            double v = s.at(t).go(0.5, 0.8);
                            plate(s, 76, mix(6, 12, v), 99);
                            if (t > 1.3) {
                                s.pic("cross", 76, 12);
                            }
                            s.line("16", 104, 48, TEXT, 1);
                            s.line("FULL 1", 104, 64, LIVE, 0.8);
                        })
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how").text("how2")
                .heading("#table").text("steps")
                .table("PUSH | POP | D | Q | @s.pile", "1 | 0 | 16 | 16 | 16", "1 | 0 | 32 | 32 | 16 32", "1 | 0 | 48 | 48 | 16 32 48",
                        "0 | 1 | 48 | 32 | 16 32", "0 | 1 | 48 | 16 | 16", "0 | 1 | 48 | 0 | @s.none")
                .tried("Q EMPTY FULL", "D=9", "D=9 PUSH=1 CLK!", "D=9 POP=1 CLK!")
                .practice()
                .heading("rules.h").table("#value | #meaning", "PUSH, POP | @r.both", "FULL | @r.full", "EMPTY | @r.empty", "RST | @r.rst")
                .heading("call.h").text("call")
                .scene("call", s -> {
                    int[] line = {0, 1, 2, 32, 33, 34, 2, 3};
                    int k = (int) (s.t / 1.1) % line.length;
                    boolean away = k > 2 && k < 6;
                    s.box(8, 14, 52, 44, DARK);
                    s.box(9, 15, 50, 42, FACE);
                    s.text(Integer.toString(line[k]), 34, 36, LIVE, 2);
                    s.text("CNT", 34, 66, MUTED, 0.7);
                    s.box(88, 64, 48, 2, DIM);
                    if (away) {
                        plate(s, 112, 58, 2);
                    }
                    s.text("STACK", 112, 74, MUTED, 0.7);
                    if (k == 3) {
                        s.flow(26, 62, 24, 112, 24, 112, 48);
                        s.text("PUSH", 90, 14, LIVE, 0.8);
                    } else if (k == 6) {
                        s.flow(-26, 62, 24, 112, 24, 112, 48);
                        s.text("POP", 90, 14, LIVE, 0.8);
                    }
                })
                .board("board", AdvancedMemory::callBoard).text("board.how")
                .heading("lives.h").text("lives")
                .heading("#use").text("use")
                .note("wrong");
    }

    private static void plate(Stage s, double x, double y, int value) {
        s.box(x - 22, y - 4.5, 44, 9, DARK);
        s.box(x - 21, y - 3.5, 42, 7, COPPER);
        s.text(Integer.toString(value), x, y, TEXT, 0.7);
    }

    private static void pile(Stage s, int count, int... values) {
        s.box(50, 72, 52, 2, DIM);
        for (int i = 0; i < count; i++) {
            plate(s, 76, 66 - i * 10, values[i]);
        }
        s.line("Q " + (count > 0 ? values[count - 1] : 0), 108, 48, count > 0 ? LIVE : MUTED, 1);
        s.line("EMPTY " + (count == 0 ? 1 : 0), 108, 64, count == 0 ? LIVE : MUTED, 0.7);
    }

    private static Design callBoard() {
        Draft d = draft("Call and return", 1);
        Part to = d.add("dial", 2, 4).param(32).label("D"), clk = d.add("button", 2, 10).label("CLK");
        Part call = d.add("switch", 2, 17).label("PUSH"), ret = d.add("switch", 2, 23).label("POP");
        Part mux = d.add("mux8", 12, 3), or = d.add("or", 12, 20), count = d.add("counter8", 24, 3), stack = d.add("stack8", 38, 14);
        Part line = d.add("probe", 50, 3).label("CNT"), top = d.add("probe", 50, 16).label("Q");
        d.wire(to, "Y", mux, "A").wire(ret, "Y", mux, "S").wire(call, "Y", or, "A").wire(ret, "Y", or, "B");
        d.wire(mux, "Y", count, "D").wire(or, "Y", count, "LD").wire(clk, "Y", count, "CLK").wire(count, "Q", line, "A");
        d.wire(count, "Q", stack, "D").wire(call, "Y", stack, "PUSH").wire(ret, "Y", stack, "POP").wire(clk, "Y", stack, "CLK");
        d.wire(stack, "Q", top, "A").wire(stack, "Q", mux, "B");
        return d.design;
    }
}
