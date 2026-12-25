package com.cem.create_circuit.client.guide;

import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.Draft;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.Part;
import com.cem.create_circuit.logic.Parts;

import java.util.List;

import static com.cem.create_circuit.client.guide.Stage.*;

final class AdvancedWiring {

    private static final int DARK = 0xFF121412, WELL = 0xFF24322C, PLATE = 0xFF1F4A38;

    private AdvancedWiring() {
    }

    static List<Topic> topics() {
        Topic tag = tag(), tag4 = tag4(), tag8 = tag8(), split8 = split8(), merge8 = merge8(), split4 = split4(), merge4 = merge4();
        Topic nibbles = nibbles(), whole = whole();
        Topic in = pinIn(), in4 = pinIn4(), in8 = pinIn8(), out = pinOut(), out4 = pinOut4(), out8 = pinOut8();
        also(tag, tag4, tag8);
        also(tag4, tag, merge4);
        also(tag8, tag, split8);
        also(split8, merge8, nibbles);
        also(merge8, split8, whole);
        also(split4, merge4, nibbles);
        also(merge4, split4, whole);
        also(nibbles, whole, split8);
        also(whole, nibbles, merge8);
        also(in, out, in4, in8);
        also(in4, in, split4);
        also(in8, in, split8);
        also(out, in, out4, out8);
        also(out4, out, whole);
        also(out8, out, merge8);
        return List.of(tag, tag4, tag8, split8, merge8, split4, merge4, nibbles, whole, in, in4, in8, out, out4, out8);
    }

    private static void also(Topic topic, Topic... others) {
        topic.heading("#see");
        for (Topic o : others) {
            topic.see(o);
        }
    }

    // ---- tags

    private static Topic tag() {
        return Topic.part("tag", "wiring")
                .scene("scene", AdvancedWiring::tagJump, AdvancedWiring::tagMany, AdvancedWiring::tagSpelling, AdvancedWiring::tagShort)
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how").text("how2")
                .heading("#table").tried("Y", "A=0", "A=1")
                .heading("#setting").text("setting")
                .table("@names | @joined", "go, go | @same", "go, Go | @case", "go, go 1 | @other", "@empty | @none")
                .practice()
                .heading("#use").text("use")
                .board("board", AdvancedWiring::threeLamps)
                .note("wrong");
    }

    private static void tagJump(Stage s) {
        boolean on = s.t > 1;
        line(s, on, 33, 24, 46, 24);
        s.pic(on ? "switch_on" : "switch", 20, 24);
        flag(s, "go", 60, 24, on);
        line(s, on, 106, 60, 118, 60);
        flag(s, "go", 92, 60, on);
        s.pic(on ? "lamp_on" : "lamp", 132, 60);
        s.hand(20, 24, 1);
    }

    private static void tagMany(Stage s) {
        boolean on = s.loop(3) < 1.8;
        line(s, on, 33, 42, 42, 42);
        s.pic(on ? "switch_on" : "switch", 20, 42);
        flag(s, "go", 56, 42, on);
        for (int i = 0; i < 3; i++) {
            double y = 16 + 26 * i;
            line(s, on, 112, y, 124, y);
            flag(s, "go", 98, y, on);
            s.pic(on ? "lamp_on" : "lamp", 133, y, 0.65, 0);
        }
    }

    private static void tagSpelling(Stage s) {
        boolean on = s.blink(2);
        line(s, on, 33, 42, 42, 42);
        s.pic(on ? "switch_on" : "switch", 20, 42);
        flag(s, "go", 56, 42, on);
        flag(s, "Go", 100, 42, false);
        line(s, false, 114, 42, 118, 42);
        s.pic("lamp", 132, 42);
        s.pic("cross", 78, 42, 0.9, 0);
    }

    private static void tagShort(Stage s) {
        for (int i = 0; i < 2; i++) {
            double y = 22 + 40 * i;
            line(s, i == 0, 33, y, 46, y);
            s.pic(i == 0 ? "switch_on" : "switch", 20, y);
            flag(s, "go", 60, y, i == 0);
        }
        s.text("1", 84, 22, LIVE);
        s.text("0", 84, 62, MUTED);
        s.text("?", 112, 42, RED, 2);
        if (s.blink(0.8)) {
            s.pic("spark", 88, 42);
        }
    }

    private static Topic tag4() {
        return Topic.part("tag4", "wiring")
                .scene("scene", s -> jump(s, (int) (s.loop(12) / 0.75), "x"), AdvancedWiring::tagBundle, s -> widths(s, "4", "8"))
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .heading("#table").tried("Y", "A=0", "A=16", "A=80", "A=240")
                .heading("#setting").text("setting")
                .practice()
                .heading("#use").text("use")
                .note("wrong");
    }

    private static void jump(Stage s, int value, String name) {
        thick(s, value > 0, 30, 24, 46, 24);
        number(s, value, 18, 24);
        flag(s, name, 60, 24, value > 0);
        thick(s, value > 0, 106, 60, 122, 60);
        flag(s, name, 92, 60, value > 0);
        number(s, value, 134, 60);
    }

    private static void tagBundle(Stage s) {
        int value = (int) (s.loop(12) / 0.75);
        Draw.block(s, null, "wiring", 58, 42, 36, 68, "0 1 2 3", "D", value & 1, value >> 1 & 1, value >> 2 & 1, value >> 3, -1);
        thick(s, value > 0, 77, 42, 104, 42);
        flag(s, "x", 118, 42, value > 0);
        s.text(Integer.toString(value), 118, 24, LIVE);
    }

    /** Two pins of different width on one name. */
    private static void widths(Stage s, String left, String right) {
        thick(s, false, 24, 42, 44, 42);
        flag(s, "x", 58, 42, false);
        flag(s, "x", 98, 42, false);
        thick(s, false, 112, 42, 128, 42);
        s.text(left, 15, 42, TEXT, 1.4);
        s.text(right, 137, 42, TEXT, 1.4);
        if (s.t > 0.6) {
            s.pic("cross", 78, 42, 0.8 * s.go(0.6, 0.3) + (s.blink(0.8) ? 0.1 : 0), 0);
        }
    }

    private static Topic tag8() {
        return Topic.part("tag8", "wiring")
                .scene("scene", s -> jump(s, (int) (s.loop(8) * 32), "x"), AdvancedWiring::tagReaders, AdvancedWiring::tagTwoNames)
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .heading("#table").tried("Y", "A=0", "A=77", "A=255")
                .heading("#setting").text("setting")
                .practice()
                .heading("#use").text("use")
                .board("board", AdvancedWiring::sumByTags)
                .tried(AdvancedWiring::sumByTags, "sum", "a=20 b=7", "a=100 b=55")
                .note("wrong");
    }

    private static void tagReaders(Stage s) {
        int value = 40 + (int) (s.loop(6) / 1.5) * 30;
        thick(s, true, 30, 42, 42, 42);
        number(s, value, 18, 42);
        flag(s, "x", 56, 42, true);
        for (int i = 0; i < 3; i++) {
            double y = 16 + 26 * i;
            thick(s, true, 110, y, 122, y);
            flag(s, "x", 96, y, true);
            number(s, value, 134, y);
        }
    }

    private static void tagTwoNames(Stage s) {
        for (int i = 0; i < 2; i++) {
            double y = 22 + 40 * i;
            int value = i == 0 ? 20 + (int) (s.loop(6)) * 5 : 7;
            String name = i == 0 ? "a" : "b";
            thick(s, true, 30, y, 42, y);
            number(s, value, 18, y);
            flag(s, name, 56, y, true);
            flag(s, name, 96, y, true);
            thick(s, true, 110, y, 122, y);
            number(s, value, 134, y);
        }
    }

    // ---- bits

    private static Topic split8() {
        return Topic.part("split8", "wiring")
                .scene("scene", s -> split(s, 8, (int) (s.loop(8))), AdvancedWiring::doubling, s -> sum8(s, 65, "64 + 1 = 65"), s -> split(s, 8, 65))
                .text("what")
                .heading("#pins").pins()
                .heading("bits_h").text("bits")
                .table("@pin | @worth", "0 | 1", "1 | 2", "2 | 4", "3 | 8", "4 | 16", "5 | 32", "6 | 64", "7 | 128")
                .heading("#how").text("how")
                .heading("#table").tried("7 6 5 4 3 2 1 0", "D=1", "D=2", "D=3", "D=16", "D=65", "D=128", "D=255")
                .practice()
                .heading("#use").text("use").text("use2")
                .board("board", AdvancedWiring::slower)
                .example("traffic_light")
                .note("wrong");
    }

    private static void split(Stage s, int count, int value) {
        int[] all = new int[count + 1];
        all[0] = value;
        for (int i = 0; i < count; i++) {
            all[i + 1] = value >> i & 1;
        }
        Draw.block(s, null, "wiring", 76, 42, 44, 74, "D", pins(count), all);
        if (value > 0) {
            s.flow(16, 44, 42, 54, 42);
        }
        for (int i = 0; i < count; i++) {
            if (all[i + 1] == 1) {
                s.flow(16, 98, row(count, i), 109, row(count, i));
            }
        }
    }

    private static void merge(Stage s, int count, int bits, int written) {
        int[] all = new int[count + 1];
        for (int i = 0; i < count; i++) {
            all[i] = (written >> i & 1) == 1 ? bits >> i & 1 : -1;
        }
        all[count] = bits;
        Draw.block(s, null, "wiring", 76, 42, 44, 74, pins(count), "D", all);
        for (int i = 0; i < count; i++) {
            if (all[i] == 1) {
                s.flow(16, 44, row(count, i), 54, row(count, i));
            }
        }
        if (bits > 0) {
            s.flow(16, 98, 42, 109, 42);
        }
    }

    private static String pins(int count) {
        return count == 8 ? "0 1 2 3 4 5 6 7" : "0 1 2 3";
    }

    /** Where {@link Draw#block} puts pin i on the side of a block that is 74 high. */
    private static double row(int count, int i) {
        return 5 + 74 * (i + 0.5) / count;
    }

    private static void doubling(Stage s) {
        int bit = (int) s.loop(8);
        Draw.bits(s, 1 << bit, 76, 28);
        s.text(Integer.toString(1 << bit), 76, 62, LIVE, 1.6);
    }

    private static void sum8(Stage s, int value, String sum) {
        Draw.bits(s, s.t > 0.8 ? value : 0, 76, 28);
        if (s.t > 0.8) {
            s.text(sum, 76, 62, LIVE, 1.2 * s.go(0.8, 0.4));
        }
    }

    private static Topic merge8() {
        return Topic.part("merge8", "wiring")
                .scene("scene", AdvancedWiring::mergeClicks, s -> sum8(s, 65, "64 + 1 = 65"), s -> merge(s, 8, s.blink(2) ? 80 : 16, 0x70))
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .heading("#table").tried("D", "0=1", "1=1", "7=1", "0=1 6=1", "0=1 1=1 2=1 3=1")
                .practice()
                .heading("#use").text("use")
                .board("board", AdvancedWiring::speedSteps)
                .tried(AdvancedWiring::speedSteps, "RPM", "16=1 32=0 64=0", "16=0 32=1 64=0", "16=1 32=1 64=0", "16=1 32=1 64=1")
                .example("adder4")
                .note("wrong");
    }

    private static void mergeClicks(Stage s) {
        merge(s, 8, (s.t > 1 ? 1 : 0) + (s.t > 2.6 ? 64 : 0), 255);
        if (s.t < 1.9) {
            s.hand(20, row(8, 0), 1);
        } else {
            s.hand(20, row(8, 6), 2.6);
        }
    }

    private static Topic split4() {
        return Topic.part("split4", "wiring")
                .scene("scene", s -> split(s, 4, (int) (s.loop(12) / 0.75)), AdvancedWiring::fiveInBits, AdvancedWiring::strongSignal)
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .heading("#table").tried("3 2 1 0", "D=1", "D=2", "D=5", "D=8", "D=15")
                .practice()
                .heading("#use").text("use")
                .board("board", AdvancedWiring::halfPower)
                .note("wrong");
    }

    /** Four lights, 8 on the left and 1 on the right. */
    private static void bits4(Stage s, int value, double x, double y) {
        for (int i = 0; i < 4; i++) {
            boolean on = (value >> 3 - i & 1) == 1;
            double left = x - 40 + i * 20;
            s.box(left + 1, y - 9, 18, 17, DARK);
            s.box(left + 2, y - 8, 16, 15, on ? LIVE : WELL);
            s.text(on ? "1" : "0", left + 10, y, on ? DARK : MUTED);
            s.text(Integer.toString(8 >> i), left + 10, y + 14, on ? LIVE : DIM, 0.7);
        }
    }

    private static void fiveInBits(Stage s) {
        bits4(s, s.t > 0.8 ? 5 : 0, 76, 26);
        if (s.t > 0.8) {
            s.text("4 + 1 = 5", 76, 62, LIVE, 1.2 * s.go(0.8, 0.4));
        }
    }

    private static void strongSignal(Stage s) {
        int value = (int) (s.loop(12) / 0.75);
        bits4(s, value, 50, 40);
        s.text(Integer.toString(value), 50, 16, value > 7 ? LIVE : MUTED, 1.2);
        line(s, value > 7, 20, 60, 20, 72, 124, 72, 124, 56);
        s.pic(value > 7 ? "lamp_on" : "lamp", 124, 42);
    }

    private static Topic merge4() {
        return Topic.part("merge4", "wiring")
                .scene("scene", AdvancedWiring::nineClicks, AdvancedWiring::nineInBits, s -> merge(s, 4, s.blink(2) ? 12 : 8, 12))
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .heading("#table").tried("D", "3=0 2=0 1=0 0=1", "3=0 2=1 1=0 0=1", "3=1 2=0 1=0 0=1", "3=1 2=1 1=1 0=1")
                .practice()
                .heading("#use").text("use")
                .board("board", AdvancedWiring::twoStrengths)
                .tried(AdvancedWiring::twoStrengths, "RS", "8=0 4=1", "8=1 4=0", "8=1 4=1")
                .note("wrong");
    }

    private static void nineClicks(Stage s) {
        merge(s, 4, (s.t > 1 ? 1 : 0) + (s.t > 2.6 ? 8 : 0), 15);
        if (s.t < 1.9) {
            s.hand(20, row(4, 0), 1);
        } else {
            s.hand(20, row(4, 3) - 5, 2.6);
        }
    }

    private static void nineInBits(Stage s) {
        bits4(s, s.t > 0.8 ? 9 : 0, 76, 26);
        if (s.t > 0.8) {
            s.text("8 + 1 = 9", 76, 62, LIVE, 1.2 * s.go(0.8, 0.4));
        }
    }

    private static Topic nibbles() {
        return Topic.part("nibbles", "wiring")
                .scene("scene", s -> halves(s, 53, false), AdvancedWiring::overSixteen, s -> equation(s, "53", "3 x 16 + 5"))
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how").text("hex")
                .heading("#table").tried("HI LO", "D=5", "D=15", "D=16", "D=53", "D=255")
                .practice()
                .heading("#use").text("use")
                .note("wrong");
    }

    /** Eight bits above, their two halves as numbers below. */
    private static void halves(Stage s, int value, boolean up) {
        Draw.bits(s, value, 76, 16);
        for (int i = 0; i < 2; i++) {
            double x = 44 + 64 * i;
            int half = i == 0 ? value >> 4 : value & 15, color = i == 0 ? BLUE : COPPER;
            s.wire(color, x - 30, 36, x + 30, 36);
            s.wire(color, x, 36, x, 52);
            s.flow(up ? -16 : 16, x, 38, x, 52);
            number(s, half, x, 62);
            s.text(i == 0 ? "HI" : "LO", x + 24, 62, color, 0.8);
        }
    }

    private static void overSixteen(Stage s) {
        int value = 13 + (int) (s.loop(7));
        Draw.block(s, null, "wiring", 76, 42, 44, 50, "D", "LO HI", value, value & 15, value >> 4);
        s.flow(16, 44, 42, 54, 42);
        if (value > 15) {
            s.flow(16, 98, 54.5, 109, 54.5);
        }
    }

    private static void equation(Stage s, String number, String parts) {
        s.text(number, 76, 26, TEXT, 1.6 + 0.1 * Math.sin(s.t * 3));
        if (s.t > 0.7) {
            s.text(parts, 76, 56, LIVE, 1.3 * s.go(0.7, 0.4));
        }
    }

    private static Topic whole() {
        return Topic.part("byte", "wiring")
                .scene("scene", s -> halves(s, 53, true), AdvancedWiring::turnUpper, AdvancedWiring::crossed)
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .heading("#table").tried("D", "HI=0 LO=5", "HI=1 LO=0", "HI=3 LO=5", "HI=15 LO=15")
                .practice()
                .heading("#use").text("use")
                .heading("swap_h").text("swap")
                .board("board", AdvancedWiring::swapped)
                .tried(AdvancedWiring::swapped, "Y", "D=5", "D=18", "D=80")
                .note("wrong");
    }

    private static void turnUpper(Stage s) {
        int high = (int) Math.min(3, Math.max(0, s.t - 0.4));
        Draw.block(s, null, "wiring", 76, 42, 44, 50, "LO HI", "D", 5, high, 5 + 16 * high);
        s.flow(16, 44, 29.5, 54, 29.5);
        s.flow(16, 98, 42, 109, 42);
        if (s.t < 3.6) {
            s.at((s.t - 0.4) % 1 + 0.55).hand(18, 54.5, 0.6);
        }
    }

    private static void crossed(Stage s) {
        Draw.block(s, null, null, 40, 42, 22, 40, "D", "LO HI");
        Draw.block(s, null, null, 112, 42, 22, 40, "LO HI", "D");
        double[] low = {65, 32, 69, 32, 69, 42, 83, 42, 83, 52, 87, 52}, high = {65, 52, 76, 52, 76, 32, 87, 32};
        s.wire(BLUE, high);
        s.wire(COPPER, low);
        s.flow(18, low);
        s.dots("dot_blue", s.t * 18, 13, high);
        s.text("18", 15, 30, LIVE);
        s.text("33", 137, 30, LIVE);
        s.text("2", 60, 24, COPPER, 0.8);
        s.text("1", 60, 61, BLUE, 0.8);
    }

    // ---- pins of a chip

    private static Topic pinIn() {
        return Topic.part("pin_in", "wiring")
                .scene("scene", AdvancedWiring::insideAnd, AdvancedWiring::pack, AdvancedWiring::useAnd, AdvancedWiring::order)
                .text("what")
                .heading("#pins").pins()
                .heading("make_h").text("make")
                .heading("sides_h").text("sides")
                .scene("plain", AdvancedWiring::nothingInside, AdvancedWiring::noTestSwitch)
                .heading("plain_h").text("plain_t")
                .heading("#how").text("how").text("open")
                .heading("#table").tried("OUT", "IN=0", "IN=1")
                .heading("#setting").text("setting")
                .practice()
                .heading("#use").text("use")
                .example("full_adder")
                .board("board", AdvancedWiring::adderChip)
                .tried(AdvancedWiring::adderChip, "S CO", "A=0 B=0 CI=0", "A=1 B=0 CI=0", "A=1 B=1 CI=0", "A=1 B=1 CI=1")
                .example("adder4")
                .heading("change_h").text("change")
                .note("wrong");
    }

    /** A board seen from above. */
    private static void plate(Stage s, double x, double y, double w, double h) {
        s.box(x - w / 2, y - h / 2, w, h, DARK);
        s.box(x - w / 2 + 1, y - h / 2 + 1, w - 2, h - 2, PLATE);
    }

    private static void drawing(Stage s, boolean a, boolean b) {
        plate(s, 76, 42, 136, 72);
        line(s, a, 44, 24, 62, 24, 62, 37, 69, 37);
        line(s, b, 44, 60, 62, 60, 62, 47, 69, 47);
        line(s, a && b, 84, 42, 108, 42);
        flag(s, "A", 30, 24, a);
        flag(s, "B", 30, 60, b);
        flag(s, "Y", 122, 42, a && b);
        s.pic("and", 76, 42);
    }

    private static void insideAnd(Stage s) {
        plate(s, 76, 42, 136, 72);
        s.pic("and", 76, 42);
        double wires = s.go(1.8, 0.6);
        if (wires == 1) {
            drawing(s, false, false);
            s.flow(20, 44, 24, 62, 24, 62, 37, 69, 37);
            s.flow(20, 44, 60, 62, 60, 62, 47, 69, 47);
            return;
        }
        String[] names = {"A", "B", "Y"};
        for (int i = 0; i < 3; i++) {
            if (s.t > 0.3 + i * 0.4) {
                flag(s, names[i], i < 2 ? 30 : 122, i == 0 ? 24 : i == 1 ? 60 : 42, false);
            }
        }
    }

    private static void pack(Stage s) {
        double small = s.go(1.3, 0.8);
        if (small < 1) {
            double v = 1 - 0.7 * small;
            plate(s, 76, 42, 136 * v, 72 * v);
            for (int i = 0; i < 2; i++) {
                s.box(76 - 60 * v, 42 + (i * 36 - 23) * v, 28 * v, 10 * v, DIM);
            }
            s.box(76 + 32 * v, 42 - 5 * v, 28 * v, 10 * v, DIM);
            s.pic("and", 76, 42, v, 0);
            s.hand(120, 58, 1);
        } else {
            Draw.block(s, "AND", null, 76, 42, 48, 40, "A B", "Y");
            s.flow(16, 38, 32, 51, 32);
            s.flow(16, 38, 52, 51, 52);
            s.flow(16, 101, 42, 114, 42);
        }
    }

    private static void useAnd(Stage s) {
        boolean a = s.t > 1, b = s.t > 2.4;
        Draw.block(s, "AND", null, 75, 42, 44, 40, "A B", "Y");
        line(s, a, 33, 22, 44, 22, 44, 32, 52, 32);
        line(s, b, 33, 62, 44, 62, 44, 52, 52, 52);
        line(s, a && b, 98, 42, 116, 42);
        s.pic(a ? "switch_on" : "switch", 20, 22);
        s.pic(b ? "switch_on" : "switch", 20, 62);
        s.pic(a && b ? "lamp_on" : "lamp", 130, 42);
        if (s.t < 1.8) {
            s.hand(20, 22, 1);
        } else {
            s.hand(20, 58, 2.4);
        }
    }

    private static void order(Stage s) {
        double v = s.loop(6) < 3 ? s.at(s.loop(6)).go(1, 0.8) : 1 - s.at(s.loop(6)).go(4, 0.8);
        plate(s, 36, 42, 60, 72);
        flag(s, "A", 22 + 22 * Math.sin(v * Math.PI), 24 + 36 * v, true);
        flag(s, "B", 22, 60 - 36 * v, false);
        s.pic("arrow", 79, 42, 0.8, 0);
        Draw.block(s, "CHIP", null, 122, 42, 40, 40, v < 0.5 ? "A B" : "B A", "");
    }

    private static void nothingInside(Stage s) {
        plate(s, 50, 42, 88, 60);
        line(s, false, 38, 42, 70, 42);
        flag(s, "A", 24, 42, false);
        s.pic("lamp", 78, 42, 0.8, 0);
        s.text("0", 54, 32, MUTED);
        double x = 144 - 22 * (s.loop(2) / 2);
        s.text("1", x, 30, LIVE);
        s.pic("cross", 110, 42);
    }

    private static void noTestSwitch(Stage s) {
        plate(s, 76, 42, 136, 72);
        line(s, false, 44, 24, 84, 24, 84, 42, 104, 42);
        line(s, false, 44, 60, 84, 60, 84, 42);
        flag(s, "A", 30, 24, false);
        s.pic("switch_on", 31, 60);
        s.pic("lamp", 118, 42, 0.8, 0);
        if (s.blink(0.8)) {
            s.pic("spark", 84, 42);
        }
    }

    private static Topic pinIn4() {
        return Topic.part("pin_in4", "wiring")
                .scene("scene", s -> through(s, (int) (s.loop(12) / 0.75), 15), AdvancedWiring::inside4, s -> tooWide(s, 8, 4))
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .heading("#table").tried("OUT", "IN=0", "IN=5", "IN=15")
                .heading("#setting").text("setting")
                .practice()
                .heading("#use").text("use")
                .example("decoder3")
                .note("wrong");
    }

    /** A number goes into a chip and comes out upside down. */
    private static void through(Stage s, int value, int most) {
        int out = value ^ most;
        Draw.block(s, "FLIP", null, 76, 42, 46, 36, "IN", "OUT");
        thick(s, value > 0, 30, 42, 54, 42);
        thick(s, out > 0, 98, 42, 122, 42);
        number(s, value, 18, 42);
        number(s, out, 134, 42);
    }

    private static void inside4(Stage s) {
        plate(s, 76, 42, 144, 78);
        int value = (int) (s.loop(12) / 0.75);
        Draw.block(s, null, "wiring", 88, 42, 36, 64, "D", "0 1 2 3", -1, value & 1, value >> 1 & 1, value >> 2 & 1, value >> 3);
        thick(s, value > 0, 36, 42, 66, 42);
        flag(s, "IN", 22, 42, value > 0);
        s.text(Integer.toString(value), 50, 32, LIVE, 0.9);
    }

    private static void tooWide(Stage s, int from, int to) {
        thick(s, false, 26, 42, 88, 42);
        Draw.block(s, "CHIP", null, 112, 42, 44, 36, "IN", "");
        s.text(Integer.toString(from), 16, 42, TEXT, 1.4);
        s.text(Integer.toString(to), 80, 28, TEXT, 1.4);
        s.pic("cross", 52, 42, 0.9 + (s.blink(0.8) ? 0.1 : 0), 0);
    }

    private static Topic pinIn8() {
        return Topic.part("pin_in8", "wiring")
                .scene("scene", s -> through(s, (int) (s.loop(8) * 32), 255), AdvancedWiring::register, s -> tooWide(s, 1, 8))
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .heading("#table").tried("OUT", "IN=0", "IN=16", "IN=255")
                .heading("#setting").text("setting")
                .practice()
                .heading("#use").text("use")
                .example("register8")
                .board("board", () -> registerChip(true))
                .tried(() -> registerChip(true), "Q", "D=77 CLK!", "EN=1 D=77", "EN=1 D=77 CLK!")
                .heading("open_h").text("open")
                .tried(() -> registerChip(false), "Q", "D=77 CLK!")
                .note("wrong");
    }

    private static void register(Stage s) {
        double t = s.loop(4);
        int value = t < 1 ? 20 : 77;
        boolean clock = t > 2.2 && t < 2.8;
        int kept = t > 2.2 ? 77 : 20;
        Draw.block(s, "REG", null, 76, 42, 46, 60, "D EN CLK", "Q", value, 1, clock ? 1 : 0, kept);
        s.flow(16, 43, 22, 53, 22);
        s.flow(16, 43, 42, 53, 42);
        if (clock) {
            s.flow(16, 43, 62, 53, 62);
        }
        s.at(t).hand(20, 58, 2.2);
    }

    private static Topic pinOut() {
        return Topic.part("pin_out", "wiring")
                .scene("scene", AdvancedWiring::leaves, AdvancedWiring::twoOut, AdvancedWiring::turned)
                .text("what")
                .heading("#pins").pins()
                .heading("sides_h").text("sides")
                .table("@drawn | @chip", "A, B, CI | @left", "S, CO | @right", "@unnamed | @auto")
                .heading("size_h").text("size")
                .heading("#how").text("how")
                .heading("plain_h").text("plain")
                .heading("#table").tried("OUT", "IN=0", "IN=1")
                .heading("#setting").text("setting")
                .practice()
                .heading("#use").text("use")
                .example("decoder3")
                .board("board", AdvancedWiring::decoderChip)
                .tried(AdvancedWiring::decoderChip, "0 1 2 3 4 5 6 7", "A=0", "A=1", "A=5", "A=7")
                .note("wrong");
    }

    private static void leaves(Stage s) {
        boolean in = s.loop(3) > 1.5;
        Draw.block(s, "FLIP", null, 75, 42, 46, 36, "IN", "OUT");
        line(s, in, 33, 42, 52, 42);
        line(s, !in, 98, 42, 117, 42);
        s.pic(in ? "switch_on" : "switch", 20, 42);
        s.pic(in ? "lamp" : "lamp_on", 131, 42);
    }

    private static void twoOut(Stage s) {
        plate(s, 36, 42, 60, 72);
        String[] names = {"S", "CO"};
        for (int i = 0; i < 2; i++) {
            if (s.t > 0.3 + i * 0.6) {
                line(s, false, 12, 24 + 36 * i, 34, 24 + 36 * i);
                flag(s, names[i], 48, 24 + 36 * i, false);
                s.flow(16, 12, 24 + 36 * i, 34, 24 + 36 * i);
            }
        }
        s.pic("arrow", 80, 42, 0.8, 0);
        if (s.t > 1.6) {
            Draw.block(s, "CHIP", null, 116, 42, 34, 40, "", "S CO");
        }
    }

    private static void turned(Stage s) {
        boolean turn = s.loop(4) > 2;
        s.box(118, 10, 16, 16, DARK);
        s.box(119, 11, 14, 14, turn && s.loop(4) < 2.4 ? LIVE : WELL);
        s.text("R", 126.5, 18.5, TEXT, 0.9);
        if (!turn) {
            Draw.block(s, "CHIP", null, 70, 42, 44, 36, "A B", "Y");
            return;
        }
        double[] at = {61, 79};
        for (int i = 0; i < 2; i++) {
            s.wire(COPPER, at[i], 10, at[i], 24);
            s.flow(16, at[i], 10, at[i], 24);
        }
        s.wire(COPPER, 70, 60, 70, 74);
        s.flow(16, 70, 60, 70, 74);
        Draw.block(s, "CHIP", null, 70, 42, 36, 36, "", "");
        s.text("B", 61, 29, MUTED, 0.6);
        s.text("A", 79, 29, MUTED, 0.6);
        s.text("Y", 70, 56, MUTED, 0.6);
    }

    private static Topic pinOut4() {
        return Topic.part("pin_out4", "wiring")
                .scene("scene", AdvancedWiring::counts, AdvancedWiring::toDisplay)
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .heading("#table").tried("OUT", "IN=0", "IN=5", "IN=15")
                .heading("#setting").text("setting")
                .practice()
                .heading("#use").text("use")
                .example("gate_counter")
                .board("board", AdvancedWiring::counterChip)
                .tried(AdvancedWiring::counterChip, "PC", "JUMP=0", "CLK!", "CLK! ~12 CLK!", "TO=9 JUMP=1 CLK!")
                .note("wrong");
    }

    private static void counts(Stage s) {
        int value = (int) s.loop(16);
        boolean clock = s.blink(1);
        Draw.block(s, "COUNT", null, 75, 42, 46, 36, "CLK", "PC");
        line(s, clock, 30, 42, 52, 42);
        thick(s, value > 0, 98, 42, 122, 42);
        number(s, clock ? 1 : 0, 18, 42);
        number(s, value, 134, 42);
    }

    private static void toDisplay(Stage s) {
        int value = (int) (s.loop(12) / 0.75);
        Draw.block(s, "CHIP", null, 27, 32, 38, 30, "", "PC");
        Draw.block(s, null, null, 88, 42, 34, 40, "LO HI", "D");
        thick(s, value > 0, 46, 32, 70, 32);
        thick(s, value > 0, 104, 42, 120, 42);
        number(s, value, 134, 42);
        s.text(Integer.toString(value), 58, 20, value > 0 ? LIVE : MUTED, 0.9);
    }

    private static Topic pinOut8() {
        return Topic.part("pin_out8", "wiring")
                .scene("scene", s -> through(s, 255 - (int) (s.loop(8) * 32), 255), AdvancedWiring::adds, AdvancedWiring::lampTooSmall)
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .heading("#table").tried("OUT", "IN=0", "IN=16", "IN=255")
                .heading("#setting").text("setting")
                .practice()
                .heading("#use").text("use")
                .example("gate_alu")
                .board("board", AdvancedWiring::aluChip)
                .tried(AdvancedWiring::aluChip, "Y", "A=20 B=5 S1=0 S0=0", "A=20 B=5 S1=0 S0=1", "A=20 B=5 S1=1 S0=0", "A=20 B=5 S1=1 S0=1")
                .note("wrong");
    }

    private static void adds(Stage s) {
        int a = 20 + 10 * (int) (s.loop(5)), b = 5;
        Draw.block(s, "ALU", null, 76, 42, 46, 46, "A B", "Y", a, b, a + b);
        s.flow(16, 43, 30.5, 53, 30.5);
        s.flow(16, 43, 53.5, 53, 53.5);
        s.flow(16, 99, 42, 110, 42);
    }

    private static void lampTooSmall(Stage s) {
        thick(s, false, 60, 42, 108, 42);
        Draw.block(s, "CHIP", null, 38, 42, 44, 36, "", "OUT");
        s.pic("lamp", 122, 42);
        s.text("8", 68, 28, TEXT, 1.4);
        s.text("1", 102, 28, TEXT, 1.4);
        s.pic("cross", 84, 42, 0.9 + (s.blink(0.8) ? 0.1 : 0), 0);
    }

    // ---- drawing

    /** A tag or a pin with its name on it. */
    private static void flag(Stage s, String name, double x, double y, boolean on) {
        s.box(x - 14, y - 6, 28, 12, on ? LIVE : DIM);
        s.box(x - 13, y - 5, 26, 10, WELL);
        s.text(name, x, y, on ? LIVE : TEXT, 0.8);
    }

    private static void number(Stage s, int value, double x, double y) {
        s.box(x - 13, y - 8, 26, 16, DARK);
        s.text(Integer.toString(value), x, y, value > 0 ? LIVE : MUTED, 0.9);
    }

    private static void line(Stage s, boolean on, double... at) {
        s.wire(on ? LIVE : COPPER, at);
        if (on) {
            s.flow(24, at);
        }
    }

    /** A trace for a number is wider than one for a single bit. */
    private static void thick(Stage s, boolean on, double x0, double y, double x1, double same) {
        s.wire(on ? LIVE : COPPER, x0, y - 1, x1, y - 1);
        s.wire(on ? LIVE : COPPER, x0, same + 1, x1, same + 1);
        if (on) {
            s.flow(24, x0, y, x1, same);
        }
    }

    // ---- boards

    private static Draft draft(String name, int size) {
        return new Draft(name, size, Examples.SOURCE);
    }

    private static Part chip(Draft d, String id, int x, int y, String label) {
        return d.add(Parts.CHIP_PREFIX + Examples.PREFIX + id, x, y).label(label);
    }

    private static Design threeLamps() {
        Draft d = draft("Three lamps", 0);
        d.tag(d.add("switch", 3, 9).label("A"), "Y", "go");
        for (int i = 0; i < 3; i++) {
            d.tag(d.add("led", 22, 4 + i * 5).param(i), "A", "go");
        }
        return d.design;
    }

    private static Design sumByTags() {
        Draft d = draft("Sum by tags", 0);
        Part a = d.add("dial", 2, 4).label("a").param(20), b = d.add("dial", 2, 14).label("b").param(7);
        Part add = d.add("add8", 14, 7), sum = d.add("probe", 27, 15).label("sum");
        d.tag(a, "Y", "a").tag(b, "Y", "b").tag(add, "A", "a").tag(add, "B", "b").tag(add, "S", "s").tag(sum, "A", "s");
        return d.design;
    }

    /** Every bit of a counter blinks half as fast as the one before it. */
    private static Design slower() {
        Draft d = draft("Slower and slower", 0);
        Part clock = d.add("clock", 1, 8).param(5), count = d.add("counter8", 8, 5), split = d.add("split8", 18, 2);
        for (int i = 0; i < 4; i++) {
            d.wire(split, "" + i, d.add("led", 27, 1 + i * 4).param(i).label("" + i), "A");
        }
        d.wire(clock, "CLK", count, "CLK").wire(count, "Q", split, "D");
        return d.design;
    }

    private static Design speedSteps() {
        Draft d = draft("Speed steps", 0);
        Part merge = d.add("merge8", 13, 2), rpm = d.add("probe", 25, 9).label("RPM");
        for (int i = 0; i < 3; i++) {
            d.wire(d.add("switch", 3, 7 + i * 4).label("" + (16 << i)), "Y", merge, "" + (4 + i));
        }
        d.wire(merge, "D", rpm, "A");
        return d.design;
    }

    private static Design halfPower() {
        Draft d = draft("Half power", 0);
        Part in = d.add("rs_ain", 3, 9), split = d.add("split4", 11, 6), led = d.add("led", 23, 12).label("8+");
        d.wire(in, "Y", split, "D").wire(split, "3", led, "A");
        return d.design;
    }

    private static Design twoStrengths() {
        Draft d = draft("Two strengths", 0);
        Part four = d.add("switch", 2, 9).label("4"), eight = d.add("switch", 2, 14).label("8");
        Part merge = d.add("merge4", 9, 6), out = d.add("rs_aout", 20, 4), whole = d.add("byte", 19, 9), show = d.add("probe", 27, 10).label("RS");
        d.wire(four, "Y", merge, "2").wire(eight, "Y", merge, "3").wire(merge, "D", out, "A").wire(merge, "D", whole, "LO").wire(whole, "D", show, "A");
        return d.design;
    }

    private static Design swapped() {
        Draft d = draft("Halves swapped", 0);
        Part dial = d.add("dial", 2, 9).label("D").param(18), half = d.add("nibbles", 8, 8), whole = d.add("byte", 18, 8);
        Part show = d.add("probe", 27, 9).label("Y");
        d.wire(dial, "Y", half, "D").wire(half, "LO", whole, "HI").wire(half, "HI", whole, "LO").wire(whole, "D", show, "A");
        return d.design;
    }

    private static Design adderChip() {
        Draft d = draft("Adder chip", 0);
        Part chip = chip(d, "full_adder", 12, 7, "ADD");
        String[] in = {"A", "B", "CI"}, out = {"S", "CO"};
        for (int i = 0; i < 3; i++) {
            d.wire(d.add("switch", 3, 5 + i * 4).label(in[i]), "Y", chip, in[i]);
        }
        for (int i = 0; i < 2; i++) {
            d.wire(chip, out[i], d.add("led", 25, 7 + i * 4).param(i).label(out[i]), "A");
        }
        return d.design;
    }

    private static Design decoderChip() {
        Draft d = draft("Decoder chip", 0);
        Part dial = d.add("dial", 1, 9).label("A x16"), half = d.add("nibbles", 6, 8), chip = chip(d, "decoder3", 14, 2, "DEC");
        d.wire(dial, "Y", half, "D").wire(half, "HI", chip, "A");
        for (int i = 0; i < 8; i++) {
            d.wire(chip, "" + i, d.add("led", 27, 2 + i * 2).param(i % 6).label("" + i), "A");
        }
        return d.design;
    }

    private static Design registerChip(boolean enable) {
        Draft d = draft("Register chip", 0);
        Part dial = d.add("dial", 2, 5).label("D").param(77), clock = d.add("button", 2, 13).label("CLK");
        Part chip = chip(d, "register8", 13, 7, "REG"), show = d.add("probe", 26, 9).label("Q");
        d.wire(dial, "Y", chip, "D").wire(clock, "Y", chip, "CLK").wire(chip, "Q", show, "A");
        if (enable) {
            d.wire(d.add("switch", 2, 9).label("EN"), "Y", chip, "EN");
        }
        return d.design;
    }

    private static Design counterChip() {
        Draft d = draft("Counter chip", 0);
        Part to = d.add("dial", 1, 3).label("TO x16"), half = d.add("nibbles", 5, 2), jump = d.add("switch", 1, 8).label("JUMP");
        Part reset = d.add("button", 1, 12).label("RST"), clock = d.add("button", 1, 16).label("CLK");
        Part chip = chip(d, "gate_counter", 13, 6, "COUNT"), whole = d.add("byte", 21, 8), show = d.add("probe", 28, 9).label("PC");
        d.wire(to, "Y", half, "D").wire(half, "HI", chip, "TO").wire(jump, "Y", chip, "JUMP").wire(reset, "Y", chip, "RST")
                .wire(clock, "Y", chip, "CLK").wire(chip, "PC", whole, "LO").wire(whole, "D", show, "A");
        return d.design;
    }

    private static Design aluChip() {
        Draft d = draft("ALU chip", 0);
        Part a = d.add("dial", 2, 3).label("A").param(20), b = d.add("dial", 2, 7).label("B").param(5);
        Part s0 = d.add("switch", 2, 11).label("S0"), s1 = d.add("switch", 2, 15).label("S1");
        Part chip = chip(d, "gate_alu", 13, 6, "ALU"), show = d.add("probe", 26, 7).label("Y"), carry = d.add("led", 26, 12).label("CO");
        d.wire(a, "Y", chip, "A").wire(b, "Y", chip, "B").wire(s0, "Y", chip, "S0").wire(s1, "Y", chip, "S1")
                .wire(chip, "Y", show, "A").wire(chip, "CO", carry, "A");
        return d.design;
    }
}
