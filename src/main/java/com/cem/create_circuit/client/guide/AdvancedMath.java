package com.cem.create_circuit.client.guide;

import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.Draft;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.Part;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.DoubleUnaryOperator;

import static com.cem.create_circuit.client.guide.Stage.*;

final class AdvancedMath {

    private static final int EMPTY = 0xFF3C423E, EDGE = 0xFF121412;
    /** One round of the level in the picture that compares both kinds of limits, in seconds. */
    private static final double ROUND = 8;
    private static final boolean[] TWO_LIMITS = twoLimits(30, 70);

    private AdvancedMath() {
    }

    static List<Topic> topics() {
        return List.of(add8(), alu8(), alu8Pro(), cmp8(), dec4(), threshold(), hysteresis());
    }

    // ---- adder

    private static Topic add8() {
        return Topic.part("add8", "math")
                .scene("scene",
                        s -> {
                            int n = clicks(s, 1.4, 1.2, 3), a = 48 + n * 16;
                            adder(s, a, 32, 0);
                            s.text(a + " + 32 = " + (a + 32), 76, 74, TEXT, 0.9);
                            press(s, 13, 24, 1.4, 1.2, 3);
                        },
                        AdvancedMath::overflow,
                        s -> {
                            s.text("200 + 100 = 300", 76, 12, TEXT);
                            if (s.t > 1) {
                                s.text("1 x 256", 42, 30, LIVE);
                                s.text("CO", 42, 41, MUTED, 0.7);
                            }
                            if (s.t > 1.8) {
                                s.text("+", 76, 30, TEXT);
                                s.text("44", 108, 30, LIVE);
                                s.text("S", 108, 41, MUTED, 0.7);
                                Draw.bits(s, 44, 76, 60);
                            }
                        },
                        s -> {
                            int ci = clicks(s, 1.4, 1.4, 99) & 1;
                            adder(s, 48, 32, ci);
                            s.pic(ci == 1 ? "switch_on" : "switch", 15, 56, 0.7, 0);
                            s.text("48 + 32 + " + ci + " = " + (80 + ci), 76, 74, TEXT, 0.9);
                            press(s, 15, 56, 1.4, 1.4, 99);
                        })
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .tried("S CO", "A=48 B=32 CI=0", "A=48 B=32 CI=1", "A=200 B=55 CI=0", "A=200 B=56 CI=0", "A=200 B=100 CI=0", "A=255 B=255 CI=1")
                .heading("carry").scene("carry",
                        s -> column(s, 10, new int[]{4, 7}, new int[]{3, 8}, "47", "38", "85"),
                        s -> column(s, 2, new int[]{0, 1, 1, 0}, new int[]{0, 1, 1, 1}, "6", "7", "13"))
                .text("carry.text")
                .practice()
                .heading("wide").scene("wide", s -> chain(s, false), s -> chain(s, true))
                .text("wide.text")
                .board("wide.board", AdvancedMath::sixteen)
                .tried(AdvancedMath::sixteen, "SH SL CO", "AH=0 AL=200 BH=0 BL=100", "AH=3 AL=232 BH=1 BL=244", "AH=255 AL=255 BH=0 BL=1")
                .text("wide.read")
                .heading("minus").text("minus.text")
                .board("minus.board", AdvancedMath::minus)
                .tried(AdvancedMath::minus, "S CO", "A=80 B=48", "A=48 B=48", "A=48 B=80")
                .heading("#use").text("use")
                .example("full_adder").example("adder4")
                .note("wrong");
    }

    private static void adder(Stage s, int a, int b, int ci) {
        int sum = a + b + ci;
        Draw.block(s, null, null, 76, 40, 40, 48, "A B CI", "S CO", a, b, ci, sum & 255, sum >> 8);
        s.text("+", 76, 40, TEXT, 1.6);
        dial(s, 24, a);
        dial(s, 40, b);
        s.flow(16, 42, 24, 56, 24);
        s.flow(16, 42, 40, 56, 40);
        s.flow(16, 96, 28, 110, 28);
    }

    /** The bar is as long as a byte is large; what does not fit starts again at 0. */
    private static void overflow(Stage s) {
        int more = (int) Math.round(100 * s.go(1, 3)), sum = 200 + more;
        boolean over = sum > 255;
        s.text("200 + " + more + " = " + sum, 76, 11, TEXT, 0.9);
        s.bar(16, 22, 120, 12, (sum & 255) / 255.0, over ? LIVE : GREEN);
        s.text("0", 17, 41, MUTED, 0.7);
        s.text("255", 133, 41, MUTED, 0.7);
        s.text("S = " + (sum & 255), 46, 62, LIVE, 1.1);
        s.text("CO", 100, 62, MUTED, 0.8);
        s.pic(over ? "lamp_on" : "lamp", 122, 62, 0.75, 0);
    }

    /** Adding on paper, column by column from the right; the carry flies to the next one. */
    private static void column(Stage s, int base, int[] a, int[] b, String first, String second, String sum) {
        double t = s.loop(a.length * 1.1 + 3);
        Stage l = s.at(t);
        int carry = 0, n = a.length;
        s.text("+", 22, 40, MUTED);
        s.box(30, 47, 82, 1, MUTED);
        for (int i = 0; i < n; i++) {
            double x = 102 - i * 20, from = 0.8 + i * 1.1;
            int k = n - 1 - i, all = a[k] + b[k] + carry;
            boolean now = t >= from - 0.4 && t < from + 0.7;
            s.text(Integer.toString(a[k]), x, 26, now ? LIVE : TEXT);
            s.text(Integer.toString(b[k]), x, 40, now ? LIVE : TEXT);
            carry = all / base;
            if (t >= from) {
                s.text(Integer.toString(all % base), x, 57, GREEN);
                if (carry > 0) {
                    double go = l.go(from + 0.1, 0.5);
                    s.text("1", mix(x, x - 20, go), mix(48, 12, go), RED, 0.8);
                }
            }
            s.text(Integer.toString((int) Math.pow(base, i)), x, 72, DIM, 0.7);
        }
        s.text(first, 132, 26, MUTED, 0.8);
        s.text(second, 132, 40, MUTED, 0.8);
        if (t >= 0.8 + n * 1.1) {
            s.text(sum, 132, 57, LIVE);
        }
    }

    /** 968 + 356 with two adders. */
    private static void chain(Stage s, boolean both) {
        boolean high = both || s.t > 1.8;
        Draw.block(s, "+", null, 76, 21, 36, 30, "A B CI", "S CO", 200, 100, -1, 44, 1);
        double[] way = {108, 28.5, 108, 41.5, 18, 41.5, 18, 72, 44, 72};
        s.wire(LIVE, way);
        s.flow(30, way);
        Draw.block(s, "+", null, 76, 62, 36, 30, "A B CI", "S CO", 3, 1, -1, high ? 5 : -1, 0);
        s.wire(LIVE, 44, 72, 56, 72);
        s.text("x 1", 137, 13.5, MUTED, 0.6);
        if (high) {
            s.text("x 256", 137, 54.5, MUTED, 0.6);
        }
        if (both) {
            s.text("1324", 134, 34, s.t > 0.8 ? LIVE : DIM, 0.9);
        }
    }

    private static Design sixteen() {
        Draft d = new Draft("16 bit", 1, Examples.SOURCE);
        Part al = d.add("dial", 4, 7).param(200).label("AL"), bl = d.add("dial", 4, 11).param(100).label("BL");
        Part ah = d.add("dial", 4, 21).label("AH"), bh = d.add("dial", 4, 25).label("BH");
        Part low = d.add("add8", 22, 7), high = d.add("add8", 22, 21);
        Part sl = d.add("probe", 44, 8).label("SL"), sh = d.add("probe", 44, 22).label("SH"), co = d.add("led", 44, 27).label("CO");
        d.wire(al, "Y", low, "A").wire(bl, "Y", low, "B").wire(ah, "Y", high, "A").wire(bh, "Y", high, "B")
                .wire(low, "S", sl, "A").wire(high, "S", sh, "A").wire(high, "CO", co, "A").wire(low, "CO", high, "CI");
        return d.design;
    }

    private static Design minus() {
        Draft d = new Draft("Minus", 0, Examples.SOURCE);
        Part a = d.add("dial", 2, 5).param(80).label("A"), b = d.add("dial", 2, 9).param(48).label("B"), one = d.add("const1", 9, 14);
        Part not = d.add("not8", 8, 8), sum = d.add("add8", 16, 6);
        Part s = d.add("probe", 27, 7).label("S"), co = d.add("led", 27, 11).label("CO");
        d.wire(a, "Y", sum, "A").wire(b, "Y", not, "A").wire(not, "Y", sum, "B").wire(one, "Y", sum, "CI").wire(sum, "S", s, "A").wire(sum, "CO", co, "A");
        return d.design;
    }

    // ---- ALU

    private static Topic alu8() {
        String[] ops = {"A + B", "A - B", "A AND B", "A OR B", "A XOR B", "NOT A", "A x 2", "A / 2", "B", "A", "A x B", "A / B", "A mod B", "A + 1", "A - 1", "0"};
        return Topic.part("alu8", "math")
                .scene("scene",
                        s -> {
                            int a = 48 + 16 * clicks(s, 1.4, 1.2, 3);
                            alu(s, a, 32, 0);
                            press(s, 13, 22, 1.4, 1.2, 3);
                        },
                        s -> {
                            alu(s, 48, 32, clicks(s, 1.2, 1.5, 99) % 6);
                            press(s, 13, 58, 1.2, 1.5, 99);
                        },
                        s -> {
                            alu(s, 208 + 16 * clicks(s, 1.6, 1.4, 2), 40, 0);
                            press(s, 13, 22, 1.6, 1.4, 2);
                        },
                        s -> {
                            alu(s, 48, 16 + 16 * clicks(s, 1.4, 1.4, 2), 1);
                            press(s, 13, 40, 1.4, 1.4, 2);
                        })
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .heading("ops").table("OP | Y | #meaning", rows(ops))
                .heading("arith").text("arith.text")
                .tried("Y C Z", "A=48 B=32 OP=0", "A=200 B=100 OP=0", "A=48 B=32 OP=1", "A=32 B=48 OP=1", "A=48 B=48 OP=1", "A=255 B=0 OP=13", "A=48 B=0 OP=13",
                        "A=48 B=0 OP=14", "A=0 B=0 OP=14")
                .heading("times").text("times.text")
                .tried("Y C Z", "A=12 B=10 OP=10", "A=20 B=20 OP=10", "A=47 B=10 OP=11", "A=47 B=10 OP=12", "A=47 B=0 OP=11", "A=47 B=0 OP=12")
                .heading("bitwise").scene("bitwise", bitwise(0), bitwise(1), bitwise(2))
                .text("bitwise.text")
                .tried("Y C Z", "A=204 B=170 OP=2", "A=204 B=170 OP=3", "A=204 B=170 OP=4", "A=204 B=0 OP=5")
                .heading("shift").scene("shift", shift(true, 35, false, false), shift(true, 200, false, false), shift(false, 35, false, false))
                .text("shift.text")
                .tried("Y C Z", "A=35 B=0 OP=6", "A=200 B=0 OP=6", "A=34 B=0 OP=7", "A=35 B=0 OP=7")
                .heading("pass").text("pass.text")
                .tried("Y C Z", "A=48 B=32 OP=8", "A=48 B=32 OP=9", "A=48 B=32 OP=15")
                .heading("flagC").table("OP | @c.when", "0, 13 | @c.add", "1, 14 | @c.sub", "6 | @c.shl", "7 | @c.shr", "10 | @c.mul", "11 | @c.div", "2-5, 8, 9 | @c.never", "12, 15 | @c.never")
                .heading("flagZ").text("flagZ.text")
                .practice()
                .heading("#use").text("use")
                .board("board", AdvancedMath::plusMinus)
                .tried(AdvancedMath::plusMinus, "Y C", "A=80 B=48 OP=0", "A=80 B=48 OP=1")
                .text("choose")
                .example("computer").example("gate_alu")
                .note("wrong");
    }

    /** "n | what comes out | text op.n" for every operation. */
    private static String[] rows(String... names) {
        String[] out = new String[names.length];
        for (int i = 0; i < out.length; i++) {
            out[i] = i + " | " + names[i] + " | @op." + i;
        }
        return out;
    }

    private static void alu(Stage s, int a, int b, int op) {
        String[] signs = {"+", "-", "AND", "OR", "XOR", "NOT"};
        int v = switch (op) {
            case 0 -> a + b;
            case 1 -> a - b;
            case 2 -> a & b;
            case 3 -> a | b;
            case 4 -> a ^ b;
            default -> a ^ 255;
        };
        int y = v & 255;
        Draw.block(s, null, null, 76, 40, 40, 54, "A B OP", "Y C Z", a, b, op, y, v == y ? 0 : 1, y == 0 ? 1 : 0);
        s.text(signs[op], 77, 40, TEXT, op < 2 ? 1.6 : 0.8);
        dial(s, 22, a);
        dial(s, 40, b);
        dial(s, 58, op * 16);
        s.flow(16, 42, 22, 56, 22);
        if (op != 5) {
            s.flow(16, 42, 40, 56, 40);
        }
        s.flow(16, 96, 22, 110, 22);
        s.text(op == 5 ? "NOT " + a + " = " + y : a + " " + signs[op] + " " + b + " = " + v, 76, 75, TEXT, 0.8);
    }

    /** 0 AND, 1 OR, 2 XOR of two bytes, one bit after the other. */
    private static Consumer<Stage> bitwise(int kind) {
        int a = 204, b = 170, y = kind == 0 ? a & b : kind == 1 ? a | b : a ^ b;
        return s -> {
            int done = (int) Math.clamp((s.loop(6.5) - 0.6) / 0.5, 0, 8);
            if (done < 8) {
                s.box(24 + done * 12, 9, 12, 62, 0xFF52604F);
            }
            cells(s, "A", a, 8, 18);
            cells(s, "B", b, 8, 36);
            s.text(new String[]{"AND", "OR", "XOR"}[kind], 136, 49, TEXT, 0.7);
            cells(s, "Y", y, done, 62);
        };
    }

    private static void cells(Stage s, String name, int value, int shown, double y) {
        s.text(name, 13, y, TEXT, 0.9);
        for (int i = 0; i < 8; i++) {
            boolean on = i < shown && (value >> 7 - i & 1) == 1;
            s.box(25 + i * 12, y - 6, 10, 12, EDGE);
            s.box(26 + i * 12, y - 5, 8, 10, on ? LIVE : EMPTY);
            if (i < shown) {
                s.text(on ? "1" : "0", 30.5 + i * 12, y, on ? EDGE : MUTED, 0.7);
            }
        }
        if (shown == 8) {
            s.text(Integer.toString(value), 136, y, LIVE, 0.8);
        }
    }

    /**
     * The lit bits move by one place, the one at the end falls into C.
     *
     * @param in   a 1 comes in at the free end
     * @param keep the bit worth 128 also stays where it is
     */
    private static Consumer<Stage> shift(boolean left, int value, boolean in, boolean keep) {
        int out = left ? value >> 7 & 1 : value & 1;
        int after = left ? value << 1 & 255 | (in ? 1 : 0) : value >> 1 | (keep ? value & 128 : 0);
        return s -> {
            Stage l = s.at(s.loop(4));
            double go = l.go(1, 1), x0 = left ? 36 : 12, end = left ? 14 : 126, way = left ? -13 : 13;
            for (int i = 0; i < 8; i++) {
                s.box(x0 + i * 13, 35, 12, 14, EDGE);
                s.box(x0 + 1 + i * 13, 36, 10, 12, EMPTY);
                s.text(Integer.toString(128 >> i), x0 + 6 + i * 13, 56, DIM, 0.5);
            }
            s.box(end, 35, 12, 14, RED);
            s.box(end + 1, 36, 10, 12, EMPTY);
            s.text("C", end + 6, 56, TEXT, 0.7);
            for (int i = 0; i < 8; i++) {
                if ((value >> 7 - i & 1) == 1) {
                    boolean falls = i == (left ? 0 : 7);
                    s.box(mix(x0 + 1 + i * 13, falls ? end + 1 : x0 + 1 + i * 13 + way, go), 36, 10, 12, LIVE);
                    if (keep && i == 0) {
                        s.box(x0 + 1, 36, 10, 12, LIVE);
                    }
                }
            }
            if (in && go > 0) {
                s.box(mix(x0 + 1 + 8 * 13, x0 + 1 + 7 * 13, go), 36, 10, 12, GREEN);
            }
            s.text(Integer.toString(value), 46, 18, go < 0.5 ? LIVE : MUTED, 1.2);
            s.pic("arrow", 76, 18, 0.7, 0);
            if (go >= 0.5) {
                s.text(Integer.toString(after), 106, 18, LIVE, 1.2);
                s.text("C = " + out, 76, 71, TEXT, 0.8);
            }
        };
    }

    /** One switch at OP chooses between 0 and 1. */
    private static Design plusMinus() {
        Draft d = new Draft("Plus or minus", 0, Examples.SOURCE);
        Part a = d.add("dial", 2, 5).param(80).label("A"), b = d.add("dial", 2, 9).param(48).label("B"), op = d.add("switch", 1, 13).label("OP");
        Part four = d.add("merge4", 7, 12), alu = d.add("alu8", 17, 6), y = d.add("probe", 27, 6).label("Y"), c = d.add("led", 27, 10).label("C");
        d.wire(a, "Y", alu, "A").wire(b, "Y", alu, "B").wire(op, "Y", four, "0").wire(four, "D", alu, "OP").wire(alu, "Y", y, "A").wire(alu, "C", c, "A");
        return d.design;
    }

    // ---- ALU+

    private static Topic alu8Pro() {
        String[] ops = {"A + B", "A + B + CI", "A - B", "A - B - CI", "A AND B", "A OR B", "A XOR B", "NOT A", "A << 1", "A >> 1", "A >> 1", "A << 1", "A + 1", "A - 1", "B", "A - B"};
        return Topic.part("alu8_pro", "math")
                .scene("scene",
                        s -> {
                            pro(s, 48 + 16 * clicks(s, 1.4, 1.4, 1), 32, 0, 0);
                            press(s, 13, 15.5, 1.4, 1.4, 1);
                        },
                        s -> {
                            pro(s, 48, 32 + 16 * clicks(s, 1.4, 1.6, 2), 2, 0);
                            press(s, 13, 30.5, 1.4, 1.6, 2);
                        },
                        s -> {
                            pro(s, 80 + 16 * clicks(s, 1.6, 1.4, 1), 32, 0, 0);
                            press(s, 13, 15.5, 1.6, 1.4, 1);
                        },
                        s -> {
                            int ci = clicks(s, 1.4, 1.4, 99) & 1;
                            pro(s, 48, 32, 1, ci);
                            press(s, 15, 60.5, 1.4, 1.4, 99);
                        })
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .heading("ops").table("OP | Y | #meaning", rows(ops))
                .heading("signed").scene("signed",
                        s -> {
                            int v = 3 - (int) (s.t / 0.9) % 7;
                            s.text("0..255", 44, 11, MUTED, 0.7);
                            s.text("-128..127", 108, 11, MUTED, 0.7);
                            s.text(Integer.toString(v & 255), 44, 27, LIVE, 1.5);
                            s.text(Integer.toString(v), 108, 27, v < 0 ? RED : LIVE, 1.5);
                            Draw.bits(s, v & 255, 76, 56);
                        },
                        s -> {
                            Draw.bits(s, 250, 76, 20);
                            String[] sum = {"-128", "-128 + 64", "-128 + 64 + 32", "-128 + 64 + 32 + 16", "-128 + 64 + 32 + 16 + 8", "-128 + 64 + 32 + 16 + 8 + 2"};
                            int n = (int) (s.t / 0.8);
                            if (n > 0) {
                                s.text(sum[Math.min(n, 6) - 1], 76, 50, TEXT, 0.75);
                            }
                            if (n > 6) {
                                s.text("= -6", 76, 67, LIVE, 1.2);
                            }
                        },
                        s -> {
                            int n = (int) (s.loop(7.5) / 1.8), v = n == 0 ? 6 : n == 1 ? 249 : 250;
                            Draw.bits(s, v, 76, 24);
                            s.text(n == 0 ? "6" : n == 1 ? "NOT 6 = 249" : "249 + 1 = 250", 76, 52, TEXT);
                            if (n > 2) {
                                s.text("250 = -6", 76, 69, LIVE);
                            }
                        })
                .text("signed.text")
                .table("0..255 | -128..127 | N", "0 | 0 | 0", "1 | 1 | 0", "127 | 127 | 0", "128 | -128 | 1", "250 | -6 | 1", "255 | -1 | 1")
                .heading("flags").table("#pin | @flag.when", "Z | @flag.Z", "C | @flag.C", "N | @flag.N", "V | @flag.V")
                .text("flags.text")
                .heading("arith").text("arith.text")
                .tried("Y Z C N V", "A=48 B=32 OP=0", "A=200 B=56 OP=0", "A=100 B=50 OP=0", "A=200 B=200 OP=0", "A=48 B=32 OP=2", "A=48 B=48 OP=2", "A=32 B=48 OP=2", "A=128 B=1 OP=2")
                .heading("ci").text("ci.text")
                .tried("Y Z C N V", "A=48 B=32 OP=1 CI=0", "A=48 B=32 OP=1 CI=1", "A=255 B=0 OP=1 CI=1", "A=48 B=32 OP=3 CI=0", "A=48 B=32 OP=3 CI=1", "A=32 B=32 OP=3 CI=1")
                .heading("logic").text("logic.text")
                .tried("Y Z C N V", "A=204 B=170 OP=4", "A=204 B=170 OP=5", "A=204 B=170 OP=6", "A=204 B=170 OP=7", "A=204 B=51 OP=4")
                .heading("shift").scene("shift", shift(true, 200, false, false), shift(false, 244, false, false), shift(false, 244, false, true), shift(true, 200, true, false))
                .text("shift.text")
                .tried("Y Z C N V", "A=200 B=0 OP=8 CI=0", "A=35 B=0 OP=9 CI=0", "A=244 B=0 OP=9 CI=0", "A=244 B=0 OP=10 CI=0", "A=200 B=0 OP=11 CI=0", "A=200 B=0 OP=11 CI=1")
                .heading("rest").text("rest.text")
                .tried("Y Z C N V", "A=48 B=32 OP=12", "A=255 B=0 OP=12", "A=127 B=0 OP=12", "A=48 B=32 OP=13", "A=0 B=0 OP=13", "A=128 B=0 OP=13", "A=48 B=32 OP=14",
                        "A=48 B=32 OP=15", "A=48 B=48 OP=15", "A=32 B=48 OP=15")
                .practice()
                .heading("compare").text("compare.text")
                .table("@rule | @rule.plain | @rule.signed", "A = B | Z = 1 | @rule.eq", "A < B | C = 1 | @rule.lt", "A >= B | C = 0 | @rule.ge")
                .board("compare.board", AdvancedMath::signedLess)
                .tried(AdvancedMath::signedLess, "N V LESS", "A=5 B=10", "A=250 B=5", "A=100 B=200", "A=5 B=5")
                .heading("#use").text("use")
                .example("modular_cpu")
                .note("wrong");
    }

    private static void pro(Stage s, int a, int b, int op, int ci) {
        int v = op == 2 ? a - b : a + b + (op == 1 ? ci : 0), y = v & 255;
        int over = op == 2 ? (a ^ b) & (a ^ v) : ~(a ^ b) & (a ^ v);
        Draw.block(s, null, null, 76, 38, 40, 60, "A B OP CI", "Y Z C N V", a, b, op, ci, y, y == 0 ? 1 : 0, v == y ? 0 : 1, y >> 7, over >> 7 & 1);
        s.text(op == 2 ? "-" : "+", 78, 38, TEXT, 1.6);
        dial(s, 15.5, a);
        dial(s, 30.5, b);
        dial(s, 45.5, op * 16);
        s.pic(ci == 1 ? "switch_on" : "switch", 15, 60.5, 0.6, 0);
        s.flow(16, 42, 15.5, 56, 15.5);
        s.flow(16, 42, 30.5, 56, 30.5);
        s.flow(16, 96, 14, 110, 14);
        s.text(a + (op == 2 ? " - " : " + ") + b + (op == 1 ? " + " + ci : "") + " = " + v, 76, 75, TEXT, 0.8);
    }

    private static Design signedLess() {
        Draft d = new Draft("Less than, with a sign", 1, Examples.SOURCE);
        Part a = d.add("dial", 4, 8).param(250).label("A"), b = d.add("dial", 4, 12).param(5).label("B"), op = d.add("const8", 4, 18).param(15).label("CMP");
        Part half = d.add("nibbles", 12, 17), alu = d.add("alu8_pro", 23, 9);
        Part n = d.add("led", 47, 7).param(1).label("N"), v = d.add("led", 47, 23).param(3).label("V");
        Part xor = d.add("xor", 38, 14), less = d.add("led", 47, 15).param(2).label("LESS");
        d.wire(a, "Y", alu, "A").wire(b, "Y", alu, "B").wire(op, "Y", half, "D").wire(half, "LO", alu, "OP")
                .wire(alu, "N", xor, "A").wire(alu, "V", xor, "B").wire(xor, "Y", less, "A").wire(alu, "N", n, "A").wire(alu, "V", v, "A");
        return d.design;
    }

    // ---- comparator

    private static Topic cmp8() {
        return Topic.part("cmp8", "math")
                .scene("scene", compared(16, 2), compared(48, 1), compared(64, 2),
                        s -> {
                            int a = 48 + 16 * ((int) (s.t / 1.3) % 3);
                            boolean on = a >= 64;
                            Draw.block(s, null, null, 58, 40, 34, 48, "A B", "< = >", a, 64);
                            int eq = a == 64 ? LIVE : COPPER, gt = a > 64 ? LIVE : COPPER;
                            s.wire(eq, 75, 40, 104, 40);
                            s.wire(gt, 75, 56, 96, 56, 96, 45, 104, 45);
                            s.pic("or", 110, 42, 1.2, 0);
                            s.wire(on ? LIVE : COPPER, 119, 42, 128, 42);
                            s.pic(on ? "lamp_on" : "lamp", 137, 40, 0.75, 0);
                            s.text(">=", 137, 58, on ? LIVE : MUTED, 0.8);
                        })
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .tried("< = >", "A=0 B=0", "A=48 B=64", "A=64 B=64", "A=80 B=64", "A=250 B=5")
                .practice()
                .heading("six").text("six.text")
                .table("@six.ask | @six.how", "A < B | @six.lt", "A = B | @six.eq", "A > B | @six.gt", "A <= B | @six.le", "A >= B | @six.ge", "A != B | @six.ne")
                .board("six.board", AdvancedMath::atLeast)
                .tried(AdvancedMath::atLeast, "GE NE", "A=48 B=64", "A=64 B=64", "A=80 B=64")
                .heading("#use").text("use")
                .example("combination_lock")
                .text("limit")
                .note("wrong");
    }

    private static Consumer<Stage> compared(int start, int most) {
        return s -> {
            int a = start + 16 * clicks(s, 1.4, 1.3, most), b = 64;
            Draw.block(s, null, null, 76, 32, 40, 48, "A B", "< = >", a, b, a < b ? 1 : 0, a == b ? 1 : 0, a > b ? 1 : 0);
            s.text(a + (a < b ? " < " : a == b ? " = " : " > ") + b, 75, 32, TEXT, 0.6);
            double lit = a < b ? 16 : a == b ? 32 : 48;
            s.flow(16, 96, lit, 110, lit);
            dial(s, 20, a);
            dial(s, 44, b);
            s.text("A", 20, 65, MUTED, 0.7);
            s.bar(28, 62, 96, 5, a / 112.0, LIVE);
            s.text("B", 20, 75, MUTED, 0.7);
            s.bar(28, 72, 96, 5, b / 112.0, BLUE);
            press(s, 13, 20, 1.4, 1.3, most);
        };
    }

    private static Design atLeast() {
        Draft d = new Draft("At least", 0, Examples.SOURCE);
        Part a = d.add("dial", 2, 7).param(48).label("A"), b = d.add("dial", 2, 11).param(64).label("B"), cmp = d.add("cmp8", 9, 7);
        Part or = d.add("or", 19, 12), not = d.add("not", 19, 4);
        Part ne = d.add("led", 27, 5).param(1).label("NE"), ge = d.add("led", 27, 13).param(2).label("GE");
        d.wire(a, "Y", cmp, "A").wire(b, "Y", cmp, "B").wire(cmp, "=", not, "A").wire(cmp, "=", or, "A").wire(cmp, ">", or, "B")
                .wire(not, "Y", ne, "A").wire(or, "Y", ge, "A");
        return d.design;
    }

    // ---- decoder

    private static Topic dec4() {
        return Topic.part("dec4", "math")
                .scene("scene",
                        s -> decoder(s, (int) (s.t / 0.8) % 16, 1),
                        s -> {
                            int en = 1 - (clicks(s, 1.4, 1.5, 99) & 1);
                            decoder(s, 5, en);
                            s.pic(en == 1 ? "switch_on" : "switch", 15, 33, 0.7, 0);
                            press(s, 15, 33, 1.4, 1.5, 99);
                        },
                        s -> {
                            int a = (int) (s.t / 1.1) % 8;
                            s.text("A = " + a, 76, 16, TEXT, 1.1);
                            Draw.bits(s, 1 << a, 76, 40);
                            s.text("LO = " + (1 << a), 76, 69, LIVE, 1.1);
                        })
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .tried("LO HI", "A=0 EN=1", "A=1 EN=1", "A=2 EN=1", "A=3 EN=1", "A=4 EN=1", "A=5 EN=1", "A=6 EN=1", "A=7 EN=1", "A=8 EN=1", "A=9 EN=1", "A=15 EN=1", "A=5 EN=0")
                .text("hi")
                .practice()
                .heading("lamps").text("lamps.text")
                .board("lamps.board", AdvancedMath::lamps)
                .heading("#use").text("use")
                .example("running_light").example("computer")
                .note("wrong");
    }

    private static void decoder(Stage s, int a, int en) {
        int v = en << a;
        Draw.block(s, null, null, 76, 24, 40, 36, "A EN", "LO HI", a, en, v & 255, v >> 8);
        s.text("1/16", 76, 24, TEXT, 0.7);
        if (v > 0) {
            double y = a < 8 ? 15 : 33;
            s.flow(16, 96, y, 110, y);
        }
        for (int i = 0; i < 16; i++) {
            double x = 7 + i * 8.4 + (i > 7 ? 4 : 0);
            boolean on = (v >> i & 1) == 1;
            s.box(x, 54, 7, 10, EDGE);
            s.box(x + 1, 55, 5, 8, on ? LIVE : EMPTY);
            s.text(Integer.toString(i), x + 3.5, 69, on ? LIVE : DIM, 0.5);
        }
        s.text("LO", 40, 77, MUTED, 0.6);
        s.text("HI", 111, 77, MUTED, 0.6);
    }

    private static Design lamps() {
        Draft d = new Draft("One of eight", 0, Examples.SOURCE);
        Part a = d.add("dial", 1, 8).label("A x16"), half = d.add("nibbles", 6, 7), dec = d.add("dec4", 12, 7), split = d.add("split8", 18, 2);
        d.wire(a, "Y", half, "D").wire(half, "HI", dec, "A").wire(dec, "LO", split, "D");
        for (int i = 0; i < 8; i++) {
            d.wire(split, "" + i, d.add("led", 28, 2 + i * 2).param(i % 6).label("" + i), "A");
        }
        return d.design;
    }

    // ---- one limit

    private static Topic threshold() {
        return Topic.part("threshold", "threshold")
                .scene("scene",
                        s -> level(s, 20 + 45 * s.go(0.6, 3.5), 50),
                        s -> level(s, 65 - 40 * s.go(0.6, 3.5), 50),
                        s -> level(s, 65, 50 + (int) Math.round(30 * s.go(1.2, 2))),
                        s -> level(s, 50 + Math.round(1.2 * Math.sin(s.t * 6)), 50))
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .tried(">=", "A=0", "A=49", "A=50", "A=51", "A=255")
                .heading("#setting").text("setting")
                .table("@limit | #meaning", "0 | @limit.0", "1 | @limit.1", "50 | @limit.50", "255 | @limit.255")
                .practice()
                .heading("flicker").text("flicker.text")
                .heading("below").text("below.text")
                .board("below.board", AdvancedMath::below)
                .tried(AdvancedMath::below, "LOW", "A=16", "A=24", "A=25", "A=48")
                .heading("#use").text("use")
                .example("stock_alarm")
                .note("wrong");
    }

    private static void level(Stage s, double percent, int limit) {
        lamp(s, (int) percent, percent >= limit, ">= " + limit, limit);
    }

    /** A tank with its limits drawn on it, the part that watches it and a lamp. */
    private static void lamp(Stage s, int v, boolean on, String name, int... limits) {
        tank(s, v, limits);
        watcher(s, v, name);
        s.wire(on ? LIVE : COPPER, 103, 42, 120, 42);
        if (on) {
            s.flow(26, 103, 42, 120, 42);
        }
        s.pic(on ? "lamp_on" : "lamp", 133, 40, 0.95, 0);
    }

    private static void tank(Stage s, int v, int... limits) {
        s.pic("tank", 30, 42, 1.4, 0);
        s.column(15, 22, 30, 39, v / 100.0, BLUE);
        for (int limit : limits) {
            s.box(12, 22 + 39 * (1 - limit / 100.0), 38, 1.5, RED);
            s.text(Integer.toString(limit), 57, 22 + 39 * (1 - limit / 100.0), RED, 0.6);
        }
    }

    private static void watcher(Stage s, int v, String name) {
        s.wire(COPPER, 64, 42, 79, 42);
        s.flow(26, 64, 42, 79, 42);
        s.text(Integer.toString(v), 71, 31, LIVE, 0.9);
        s.pic("threshold", 91, 42, 1.5, 0);
        s.text(name, 91, 61, TEXT, 0.7);
    }

    private static Design below() {
        Draft d = new Draft("Too low", 0, Examples.SOURCE);
        Part a = d.add("dial", 3, 9).param(48).label("A"), limit = d.add("threshold", 10, 8).param(25), not = d.add("not", 18, 8), low = d.add("led", 27, 9).label("LOW");
        d.wire(a, "Y", limit, "A").wire(limit, ">=", not, "A").wire(not, "Y", low, "A");
        return d.design;
    }

    // ---- two limits

    private static Topic hysteresis() {
        return Topic.part("hysteresis", "threshold")
                .scene("scene",
                        s -> {
                            int v = (int) (10 + 76 * s.go(0.5, 4));
                            lamp(s, v, v >= 80, "HYS", 20, 80);
                        },
                        s -> lamp(s, (int) (86 - 36 * s.go(0.5, 3)), true, "HYS", 20, 80),
                        s -> {
                            int v = (int) Math.ceil(50 - 38 * s.go(0.5, 3));
                            lamp(s, v, v > 20, "HYS", 20, 80);
                        },
                        s -> lamp(s, (int) (12 + 38 * s.go(0.5, 3)), false, "HYS", 20, 80))
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .tried("Y", "A=50", "A=79", "A=80", "A=80 A=50", "A=80 A=21", "A=80 A=20", "A=80 A=0 A=50")
                .text("memory")
                .heading("#setting").text("setting")
                .practice()
                .heading("flicker").scene("flicker", s -> waves(s, false), s -> waves(s, true))
                .text("flicker.text")
                .board("flicker.board", AdvancedMath::both)
                .tried(AdvancedMath::both, "T H", "A=48", "A=48 A=52", "A=52 A=48", "A=48 A=60", "A=60 A=48", "A=60 A=40")
                .heading("#use").scene("pump", s -> pump(s, true), s -> pump(s, false))
                .text("use")
                .example("tank_keeper")
                .text("choose")
                .note("wrong");
    }

    /** It fills up to 90 while the pump runs and is emptied down to 30 while it stands. */
    private static void pump(Stage s, boolean runs) {
        double go = s.go(0.5, 5);
        int v = (int) Math.round(runs ? mix(30, 90, go) : mix(90, 30, go));
        boolean on = runs ? v < 90 : v <= 30;
        tank(s, v, 30, 90);
        watcher(s, v, "HYS");
        s.wire(on ? COPPER : LIVE, 103, 42, 108, 42);
        s.pic("not", 114, 42, 0.8, 0);
        s.wire(on ? LIVE : COPPER, 121, 42, 124, 42);
        s.pic("gear", 137, 42, 0.7, on ? s.t * 120 : 0);
        if (on) {
            for (int i = 0; i < 2; i++) {
                double f = (s.t * 1.2 + i * 0.5) % 1;
                s.pic("drop", 26 + i * 8, 9 + 10 * f, 0.8, 0);
            }
        } else {
            double f = s.t * 1.2 % 1;
            s.pic("drop", 30, 70 + 6 * f, 0.6, 0);
        }
    }

    /** A level that sways while it rises and falls. */
    private static double sway(double t) {
        return 50 + 38 * Math.sin(2 * Math.PI * t / ROUND) + 6 * Math.sin(2 * Math.PI * t * 1.5);
    }

    private static boolean[] twoLimits(int low, int high) {
        boolean[] out = new boolean[400];
        boolean on = false;
        for (int i = 0; i < 2 * out.length; i++) {
            double v = sway(i * ROUND / out.length);
            on = v >= high || on && v > low;
            out[i % out.length] = on;
        }
        return out;
    }

    private static void waves(Stage s, boolean two) {
        s.line("A", 4, 23, TEXT, 0.7);
        if (two) {
            limit(s, 70);
            limit(s, 30);
        } else {
            limit(s, 50);
        }
        for (double x = 34; x < 146; x++) {
            s.box(x, 38 - 32 * sway(s.t - (146 - x) / 28) / 100, 1.5, 1.5, BLUE);
        }
        DoubleUnaryOperator one = t -> sway(t) >= 50 ? 1 : 0;
        Draw.wave(s, ">= 50", 52, one);
        if (two) {
            Draw.wave(s, "HYS", 70, t -> TWO_LIMITS[Math.floorMod((int) Math.floor(t / ROUND * TWO_LIMITS.length), TWO_LIMITS.length)] ? 1 : 0);
        }
    }

    private static void limit(Stage s, int at) {
        double y = 38 - 32 * at / 100.0;
        s.box(34, y, 112, 0.6, RED);
        s.text(Integer.toString(at), 26, y, RED, 0.6);
    }

    /** The same number at one limit and at two. */
    private static Design both() {
        Draft d = new Draft("One limit, two limits", 0, Examples.SOURCE);
        Part a = d.add("dial", 3, 9).param(48).label("A");
        Part one = d.add("threshold", 13, 4).param(50), two = d.add("hysteresis", 13, 13).param(40 | 60 << 8);
        Part t = d.add("led", 25, 5).label("T"), h = d.add("led", 25, 14).param(2).label("H");
        d.wire(a, "Y", one, "A").wire(a, "Y", two, "A").wire(one, ">=", t, "A").wire(two, "Y", h, "A");
        return d.design;
    }

    // ---- small helpers of the pictures

    private static void dial(Stage s, double y, int value) {
        s.pic("dial", 13, y, 0.85, value * 270 / 255.0 - 135);
    }

    /** How often the hand has clicked by now. */
    private static int clicks(Stage s, double first, double every, int most) {
        return s.t < first ? 0 : (int) Math.min(most, 1 + (s.t - first) / every);
    }

    /** The hand that belongs to {@link #clicks}; drawn last, so that it is in front. */
    private static void press(Stage s, double x, double y, double first, double every, int most) {
        int n = clicks(s, first, every, most);
        if (n == 0) {
            s.hand(x, y, first);
        } else {
            s.pic("hand", x + 4, y + 7 - (s.t - first - every * (n - 1) < 0.18 ? 2 : 0));
        }
    }
}
