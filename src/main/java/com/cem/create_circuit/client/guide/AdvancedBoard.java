package com.cem.create_circuit.client.guide;

import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.Draft;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.Lessons;
import com.cem.create_circuit.logic.Part;

import java.util.List;

import static com.cem.create_circuit.client.guide.Stage.*;

/** The drawing board itself: copper, layers, values on a trace, trying, checking, chips and sharing. */
final class AdvancedBoard {

    private static final int GREEN_BOARD = 0xFF16352B, GRID = 0xFF265748, EDGE = 0xFF0E231C, BODY = 0xFF3C423E, RIM = 0xFF7A857E,
            BRASS = 0xFFC79A4B, WHITE = 0xFFFFFFFF, WARN = 0xFFE3A438, DARK = 0xFF121412;

    private AdvancedBoard() {
    }

    static List<Topic> topics() {
        Topic grid = grid(), parts = parts(), trace = trace(), route = route(), junction = junction(), bits = bits(), width = width(),
                layers = layers(), via = via(), shorted = shorted(), shared = shared(), open = open(), volts = volts(), speed = speed(),
                loop = loop(), test = test(), checker = checker(), chip = chip(), text = text(), cost = cost(), saving = saving(), keys = keys();
        grid.heading("#see").see(parts).see(cost).see(saving);
        trace.heading("#see").see(route).see(junction);
        route.heading("#see").see(layers).see(via);
        junction.heading("#see").see(via).see(shorted);
        width.heading("#see").see(bits);
        layers.heading("#see").see(via);
        shorted.heading("#see").see(shared).see(checker);
        speed.heading("#see").see(loop).see(test);
        checker.heading("#see").see(shorted).see(width).see(open);
        chip.heading("#see").see(text);
        return List.of(grid, parts, trace, route, junction, bits, width, layers, via, shorted, shared, open, volts, speed, loop, test,
                checker, chip, text, cost, saving, keys);
    }

    // drawing on the stage: 17 columns and 9 rows of cells

    private static double x(double column) {
        return 12 + 8 * column;
    }

    private static double y(double row) {
        return 10 + 8 * row;
    }

    private static double[] at(double... cells) {
        double[] out = new double[cells.length];
        for (int i = 0; i < cells.length; i += 2) {
            out[i] = x(cells[i]);
            out[i + 1] = y(cells[i + 1]);
        }
        return out;
    }

    private static void board(Stage s) {
        s.box(7, 5, 138, 74, EDGE);
        s.box(8, 6, 136, 72, GREEN_BOARD);
        for (int i = 1; i < 17; i++) {
            s.box(8 + 8 * i, 6, 0.5, 72, GRID);
        }
        for (int i = 1; i < 9; i++) {
            s.box(8, 6 + 8 * i, 136, 0.5, GRID);
        }
    }

    private static void line(Stage s, boolean on, double... cells) {
        s.wire(on ? LIVE : COPPER, at(cells));
    }

    private static void flow(Stage s, double... cells) {
        s.flow(26, at(cells));
    }

    /** A trace that is only drawn up to a share of its length; returns where it ends. */
    private static double[] grow(Stage s, int color, double share, double... cells) {
        double[] p = at(cells);
        double left = 0;
        for (int i = 0; i + 3 < p.length; i += 2) {
            left += Math.abs(p[i + 2] - p[i]) + Math.abs(p[i + 3] - p[i + 1]);
        }
        left *= share;
        for (int i = 0; i + 3 < p.length; i += 2) {
            double part = Math.abs(p[i + 2] - p[i]) + Math.abs(p[i + 3] - p[i + 1]);
            double v = part == 0 ? 1 : Math.min(1, left / part);
            double ex = mix(p[i], p[i + 2], v), ey = mix(p[i + 1], p[i + 3], v);
            if (left > 0) {
                s.wire(color, p[i], p[i + 1], ex, ey);
            }
            left -= part;
            if (left <= 0) {
                return new double[]{ex, ey};
            }
        }
        return new double[]{p[p.length - 2], p[p.length - 1]};
    }

    /** A trace for 4 or 8 bits. */
    private static void thick(Stage s, int color, double column0, double row, double column1) {
        s.box(x(column0), y(row) - 2.5, x(column1) - x(column0), 5, color);
    }

    private static void hole(Stage s, double column, double row, boolean on) {
        s.box(x(column) - 3.5, y(row) - 3.5, 7, 7, on ? LIVE : BRASS);
        s.box(x(column) - 1.5, y(row) - 1.5, 3, 3, EDGE);
    }

    private static void toggle(Stage s, boolean on, double column, double row) {
        s.pic(on ? "switch_on" : "switch", x(column), y(row), 0.7, 0);
    }

    private static void bulb(Stage s, boolean on, double column, double row) {
        s.pic(on ? "lamp_on" : "lamp", x(column), y(row), 0.65, 0);
    }

    /** The body of a part, from one cell to another, with a word on it. */
    private static void body(Stage s, String name, double column0, double row0, double column1, double row1, int rim) {
        double left = x(column0) - 4, top = y(row0) - 4, w = x(column1) - x(column0) + 8, h = y(row1) - y(row0) + 8;
        s.box(left, top, w, h, rim);
        s.box(left + 1, top + 1, w - 2, h - 2, BODY);
        s.text(name, left + w / 2, top + h / 2, TEXT, 0.7);
    }

    /** The sign of the checker above a cell. */
    private static void sign(Stage s, boolean error, double column, double row) {
        s.box(x(column) - 5, y(row) - 5, 10, 10, DARK);
        s.box(x(column) - 4, y(row) - 4, 8, 8, error ? RED : WARN);
        s.text(error ? "!" : "?", x(column) + 0.5, y(row), DARK, 0.8);
    }

    private static void frame(Stage s, double left, double top, double w, double h, int color) {
        s.box(left, top, w, 1, color);
        s.box(left, top + h - 1, w, 1, color);
        s.box(left, top, 1, h, color);
        s.box(left + w - 1, top, 1, h, color);
    }

    /** A key of the keyboard, or a button with a word. */
    private static void cap(Stage s, String word, double px, double py, boolean down) {
        double w = s.font.width(word) * 0.7 + 8, d = down ? 1 : 0;
        s.box(px - w / 2, py - 6, w, 13, DARK);
        s.box(px - w / 2 + 1, py - 5 + d, w - 2, 10 - d, down ? BRASS : RIM);
        s.text(word, px + 0.5, py + d, down ? DARK : WHITE, 0.7);
    }

    /** A small sign with a value beside the mouse. */
    private static void tip(Stage s, String word, double px, double py) {
        double w = s.font.width(word) * 0.7 + 6;
        s.box(px, py - 5, w, 11, 0xFF6B4FA0);
        s.box(px + 1, py - 4, w - 2, 9, 0xFF1A1022);
        s.text(word, px + w / 2, py + 0.5, WHITE, 0.7);
    }

    private static void drag(Stage s, double[] tip) {
        s.pic("hand", tip[0] + 4, tip[1] + 7);
    }

    // boards

    /** Copper through corners, drawn cell by cell as with the trace tool. */
    private static void copper(Design d, int layer, int... corners) {
        for (int i = 0; i + 3 < corners.length; i += 2) {
            int cx = corners[i], cy = corners[i + 1];
            while (cx != corners[i + 2] || cy != corners[i + 3]) {
                int dx = Integer.signum(corners[i + 2] - cx), dy = Integer.signum(corners[i + 3] - cy);
                d.connect(layer, cx, cy, dx > 0 ? 1 : dx < 0 ? 3 : dy > 0 ? 2 : 0);
                cx += dx;
                cy += dy;
            }
        }
    }

    private static Draft draft(String name) {
        return new Draft(name, 0, Examples.SOURCE);
    }

    private static Design branches() {
        Draft d = draft("Branches");
        d.add("switch", 4, 9).label("A");
        for (int i = 0; i < 3; i++) {
            d.add("led", 22, 5 + i * 4).param(i).label("" + (char) ('X' + i));
        }
        copper(d.design, Design.TOP, 6, 9, 22, 9);
        copper(d.design, Design.TOP, 14, 9, 14, 5, 22, 5);
        copper(d.design, Design.TOP, 14, 9, 14, 13, 22, 13);
        return d.design;
    }

    private static Design crossing() {
        Draft d = draft("Crossing");
        d.add("switch", 4, 4).label("A");
        d.add("switch", 4, 12).label("B");
        d.add("led", 22, 4).label("X");
        d.add("led", 22, 12).param(2).label("Y");
        copper(d.design, Design.TOP, 6, 4, 16, 4, 16, 12, 22, 12);
        copper(d.design, Design.TOP, 6, 12, 12, 12, 12, 8, 14, 8);
        copper(d.design, Design.BOTTOM, 14, 8, 18, 8);
        copper(d.design, Design.TOP, 18, 8, 20, 8, 20, 4, 22, 4);
        d.design.addVia(14, 8);
        d.design.addVia(18, 8);
        return d.design;
    }

    private static Design under() {
        Draft d = draft("Under a part");
        d.add("switch", 4, 9).label("A");
        d.add("led", 22, 9).label("X");
        d.add("hex", 12, 8);
        copper(d.design, Design.TOP, 6, 9, 9, 9);
        copper(d.design, Design.BOTTOM, 9, 9, 9, 10, 18, 10, 18, 9);
        copper(d.design, Design.TOP, 18, 9, 22, 9);
        d.design.addVia(9, 9);
        d.design.addVia(18, 9);
        return d.design;
    }

    private static Design toBits() {
        Draft d = draft("Number to bits");
        Part dial = d.add("dial", 2, 9).label("N"), split = d.add("split8", 10, 2);
        d.wire(dial, "Y", split, "D");
        for (int i = 0; i < 8; i++) {
            d.wire(split, "" + i, d.add("led", 22, 2 + 2 * i).param(1).label("" + (1 << i)), "A");
        }
        return d.design;
    }

    private static Design fromBits() {
        Draft d = draft("Bits to number");
        Part merge = d.add("merge8", 12, 2), number = d.add("probe", 23, 8).label("N");
        for (int i = 0; i < 8; i++) {
            d.wire(d.add("switch", 3, 2 + 2 * i).label("" + (1 << i)), "Y", merge, "" + i);
        }
        d.wire(merge, "D", number, "A");
        return d.design;
    }

    private static Design conflict() {
        Draft d = draft("Two on one line");
        Part a = d.add("switch", 2, 3).label("A"), first = d.add("switch", 2, 7).label("EN1");
        Part b = d.add("switch", 2, 12).label("B"), second = d.add("switch", 2, 16).label("EN2");
        Part one = d.add("tri", 11, 4), two = d.add("tri", 11, 13), lamp = d.add("led", 24, 9).label("Y");
        d.wire(a, "Y", one, "A").wire(first, "Y", one, "EN").wire(b, "Y", two, "A").wire(second, "Y", two, "EN");
        d.wire(one, "Y", lamp, "A").wire(two, "Y", lamp, "A");
        return d.design;
    }

    private static Design eitherOf() {
        Draft d = draft("Either of two");
        Part a = d.add("switch", 3, 6).label("A"), b = d.add("switch", 3, 12).label("B"), or = d.add("or", 13, 8), lamp = d.add("led", 23, 9).label("Y");
        d.wire(a, "Y", or, "A").wire(b, "Y", or, "B").wire(or, "Y", lamp, "A");
        return d.design;
    }

    private static Design opened() {
        Draft d = draft("Open inputs");
        Part a = d.add("switch", 3, 9).label("A"), tri = d.add("tri", 13, 4), and = d.add("and", 13, 12);
        Part x = d.add("led", 23, 5).param(2).label("X"), y = d.add("led", 23, 13).label("Y");
        d.wire(a, "Y", tri, "A").wire(a, "Y", and, "A").wire(tri, "Y", x, "A").wire(and, "Y", y, "A");
        return d.design;
    }

    private static Design race() {
        Draft d = draft("Gates and a delay");
        Part a = d.add("switch", 2, 9).label("A"), n1 = d.add("not", 9, 4), n2 = d.add("not", 17, 4), wait = d.add("delay", 13, 12);
        Part x = d.add("led", 26, 5).param(2).label("X"), y = d.add("led", 26, 13).label("Y");
        d.wire(a, "Y", n1, "A").wire(n1, "Y", n2, "A").wire(n2, "Y", x, "A").wire(a, "Y", wait, "A").wire(wait, "Y", y, "A");
        return d.design;
    }

    private static Design hold() {
        Draft d = draft("Holds itself");
        Part a = d.add("button", 3, 8).label("A"), or = d.add("or", 12, 8), lamp = d.add("led", 23, 9).label("Y");
        d.wire(a, "Y", or, "A").wire(or, "Y", lamp, "A").wire(or, "Y", or, "B");
        return d.design;
    }

    private static Design swing() {
        Draft d = draft("Swings by itself");
        Part not = d.add("not", 6, 8), wait = d.add("delay", 14, 8).param(10), lamp = d.add("led", 24, 9).param(1).label("Y");
        d.wire(not, "Y", wait, "A").wire(wait, "Y", lamp, "A").wire(wait, "Y", not, "A");
        return d.design;
    }

    // topics

    private static Topic grid() {
        return Topic.of("board_grid", "examples")
                .scene("scene", s -> {
                    board(s);
                    int c = 2 + (int) (s.loop(5) * 2);
                    s.box(x(c) - 4, y(3) - 4, 8, 8, LIVE);
                    s.pic("hand", x(c) + 4, y(3) + 7);
                    s.text("(" + c + ",3)", x(c), y(1.5), WHITE, 0.8);
                }, s -> {
                    int[][] sizes = {{96, 64}, {56, 36}, {32, 20}};
                    for (int i = 0; i < 3; i++) {
                        double v = s.go(2.2 - i, 0.5);
                        if (v > 0) {
                            s.box(28, 10, sizes[i][0] * v, sizes[i][1] * v, BRASS);
                            s.box(29, 11, Math.max(0, sizes[i][0] * v - 2), Math.max(0, sizes[i][1] * v - 2), GREEN_BOARD);
                            if (v == 1) {
                                s.text(sizes[i][0] + "x" + sizes[i][1], 28 + sizes[i][0] - 16, 10 + sizes[i][1] - 7, TEXT, 0.6);
                            }
                        }
                    }
                }, s -> {
                    board(s);
                    double fall = 3 * (1 - s.go(0.3, 0.4));
                    body(s, "1", 2, 3 - fall, 4, 3 - fall, RIM);
                    if (s.t > 1) {
                        double f = 3 * (1 - s.go(1, 0.4));
                        body(s, "AND", 8, 4 - f, 11, 6 - f, RIM);
                    }
                    if (s.t > 1.6 && s.blink(1)) {
                        for (int i = 0; i < 12; i++) {
                            frame(s, x(8 + i % 4) - 4, y(4 + i / 4) - 4, 8.5, 8.5, LIVE);
                        }
                    }
                })
                .text("what")
                .heading("sizes").table("@size | @cells | @good", "32x20 | 640 | @s.small", "56x36 | 2016 | @s.middle", "96x64 | 6144 | @s.large")
                .text("choose")
                .note("bigger")
                .heading("limits").text("limit")
                .heading("read").text("where");
    }

    private static Topic parts() {
        return Topic.of("board_parts", "and")
                .scene("scene", s -> {
                    board(s);
                    double v = s.go(0.3, 1.2);
                    boolean down = s.t > 2;
                    double c = mix(1, 7, v), r = mix(1, 4, v);
                    body(s, "AND", c, r, c + 3, r + 2, down ? RIM : GREEN);
                    if (s.t < 2.5) {
                        s.pic("hand", x(c) + 4, y(r) + 7 - (down ? 2 : 0));
                    }
                }, s -> {
                    board(s);
                    body(s, "OR", 7, 3, 10, 5, RIM);
                    double c = 1 + 4 * s.go(0.3, 1);
                    boolean hits = c + 3 >= 6.6;
                    body(s, "AND", c, 4, c + 3, 6, hits ? RED : GREEN);
                    if (s.t > 1.5) {
                        s.pic("cross", x(c + 1.5), y(7.5), 0.8, 0);
                    }
                }, s -> {
                    board(s);
                    int turn = (int) s.loop(4);
                    boolean flat = turn % 2 == 0;
                    double w = flat ? 3 : 2, h = flat ? 2 : 3;
                    body(s, "NOT", 7, 3, 7 + w, 3 + h, RIM);
                    double[][] in = {{7, 4}, {8, 3}, {10, 4}, {8, 6}}, out = {{10, 4}, {8, 6}, {7, 4}, {8, 3}};
                    s.box(x(in[turn][0]) - 2, y(in[turn][1]) - 2, 4, 4, COPPER);
                    s.box(x(out[turn][0]) - 2, y(out[turn][1]) - 2, 4, 4, LIVE);
                    cap(s, "R", x(3), y(4), s.loop(1) < 0.25);
                }, s -> {
                    board(s);
                    line(s, false, 5, 2, 13, 2);
                    bulb(s, false, 14, 2);
                    double r = 2 + 4 * s.go(0.6, 1);
                    toggle(s, false, 3.4, r);
                    if (s.t > 2) {
                        s.pic("cross", x(5), y(2), 0.6, 0);
                    }
                })
                .text("what")
                .heading("put").text("puts")
                .heading("space").text("spaces")
                .heading("turn").text("turns")
                .heading("move").text("moves")
                .note("wrong");
    }

    private static Topic trace() {
        return Topic.of("copper_trace", "wiring")
                .scene("scene", s -> {
                    board(s);
                    double[] end = grow(s, COPPER, s.go(0.7, 1.4), 4, 4, 12, 4);
                    toggle(s, false, 2.4, 4);
                    bulb(s, false, 13.4, 4);
                    if (s.t < 2.8) {
                        drag(s, end);
                    }
                }, s -> {
                    board(s);
                    boolean on = s.t > 1;
                    line(s, on, 4, 4, 12, 4);
                    if (on) {
                        s.at(s.t - 1).flow(26, at(4, 4, 12, 4));
                    }
                    toggle(s, on, 2.4, 4);
                    bulb(s, on, 13.4, 4);
                    s.text(on ? "1" : "0", x(8), y(2.5), on ? LIVE : MUTED);
                    s.hand(x(2.4), y(4), 1);
                }, s -> {
                    board(s);
                    boolean on = s.loop(3) > 1;
                    line(s, on, 4, 4, 12, 4);
                    line(s, on, 8, 4, 8, 1, 12, 1);
                    line(s, on, 8, 4, 8, 7, 12, 7);
                    toggle(s, on, 2.4, 4);
                    for (int r = 1; r < 8; r += 3) {
                        bulb(s, on, 13.4, r);
                        s.text(on ? "1" : "0", x(10.5), y(r) - 6, on ? LIVE : MUTED, 0.7);
                    }
                }, s -> {
                    board(s);
                    if (s.t < 2.8) {
                        s.wire(s.t > 0.9 ? WHITE : COPPER, at(4, 3, 12, 3));
                    }
                    toggle(s, false, 2.4, 3);
                    bulb(s, false, 13.4, 3);
                    if (s.t > 1 && s.t < 2.8) {
                        cap(s, "DEL", x(8), y(6), s.t > 2.5);
                    }
                    if (s.t < 2) {
                        s.hand(x(8), y(3), 0.9);
                    }
                })
                .text("what")
                .heading("draw").text("drawn")
                .heading("erase").text("erased")
                .heading("#value").text("value")
                .board("board", AdvancedBoard::branches)
                .tried(AdvancedBoard::branches, "X Y Z", "A=0", "A=1")
                .heading("colour").table("@look | #meaning", "@l.top | @c.top", "@l.bottom | @c.bottom", "@l.live | @c.live", "@l.thick | @c.thick", "@l.red | @c.red")
                .heading("hand").text("tool")
                .note("wrong");
    }

    private static Topic route() {
        return Topic.of("auto_route", "wiring")
                .scene("scene", s -> {
                    board(s);
                    body(s, "RAM", 7, 3, 9, 7, RIM);
                    double[] end = grow(s, COPPER, s.go(0.5, 1.8), 4, 4, 5, 4, 5, 1, 11, 1, 11, 4, 12, 4);
                    toggle(s, false, 2.4, 4);
                    bulb(s, false, 13.4, 4);
                    if (s.t < 2.6) {
                        drag(s, end);
                    }
                }, s -> {
                    board(s);
                    line(s, false, 8, 0, 8, 8);
                    grow(s, COPPER, s.go(0.4, 0.5), 4, 4, 6, 4);
                    if (s.t > 0.9) {
                        grow(s, BLUE, s.go(0.9, 0.7), 6, 4, 10, 4);
                        hole(s, 6, 4, false);
                    }
                    if (s.t > 1.6) {
                        grow(s, COPPER, s.go(1.6, 0.5), 10, 4, 12, 4);
                        hole(s, 10, 4, false);
                    }
                    toggle(s, false, 2.4, 4);
                    bulb(s, false, 13.4, 4);
                }, s -> {
                    board(s);
                    s.wire(COPPER, at(8, 0, 8, 8));
                    s.wire(BLUE, at(9, 0, 9, 8));
                    toggle(s, false, 2.4, 4);
                    bulb(s, false, 13.4, 4);
                    grow(s, COPPER, s.go(0.4, 0.8), 4, 4, 6.5, 4);
                    if (s.t > 1.3) {
                        s.pic("cross", x(6.5), y(4), 0.8, 0);
                    }
                })
                .text("what")
                .heading("begin").text("begins")
                .heading("#how").text("how")
                .table("@step | @price", "@p.straight | 10", "@p.bend | 14", "@p.via | 60", "@p.own | 1")
                .text("prices")
                .heading("fail").text("fails")
                .note("wrong");
    }

    private static Topic junction() {
        return Topic.of("trace_junction", "wiring")
                .scene("scene", s -> {
                    board(s);
                    boolean on = s.t > 2.4;
                    line(s, on, 4, 2, 12, 2);
                    double[] end = grow(s, on ? LIVE : COPPER, s.go(0.6, 1.3), 12, 6, 8, 6, 8, 2);
                    toggle(s, on, 2.4, 2);
                    bulb(s, on, 13.4, 2);
                    bulb(s, on, 13.4, 6);
                    if (s.t < 2.2) {
                        drag(s, end);
                    }
                }, s -> {
                    board(s);
                    boolean on = s.t > 1;
                    line(s, on, 4, 4, 12, 4);
                    line(s, on, 8, 0, 8, 8);
                    toggle(s, on, 2.4, 4);
                    bulb(s, on, 13.4, 4);
                    if (on) {
                        s.flow(26, at(8, 4, 8, 8));
                        s.flow(26, at(8, 4, 8, 0));
                        s.text("+", x(9), y(3), WHITE, 1);
                    }
                }, s -> {
                    board(s);
                    line(s, true, 4, 3, 12, 3);
                    line(s, false, 4, 4, 12, 4);
                    flow(s, 4, 3, 12, 3);
                    toggle(s, true, 2.4, 2.4);
                    toggle(s, false, 2.4, 4.7);
                    bulb(s, true, 13.6, 2.2);
                    bulb(s, false, 13.6, 4.9);
                }, s -> {
                    board(s);
                    s.wire(BLUE, at(6, 4, 10, 4));
                    line(s, false, 8, 0, 8, 8);
                    line(s, true, 4, 4, 6, 4);
                    line(s, true, 10, 4, 12, 4);
                    hole(s, 6, 4, true);
                    hole(s, 10, 4, true);
                    flow(s, 4, 4, 6, 4);
                    flow(s, 10, 4, 12, 4);
                    toggle(s, true, 2.4, 4);
                    bulb(s, true, 13.4, 4);
                })
                .text("what")
                .heading("join").text("joins")
                .heading("cross").text("crosses")
                .heading("beside").text("besides")
                .board("board", AdvancedBoard::crossing)
                .tried(AdvancedBoard::crossing, "X Y", "A=0 B=0", "A=1 B=0", "A=0 B=1", "A=1 B=1")
                .note("wrong");
    }

    private static Topic bits() {
        return Topic.of("board_bits", "math")
                .scene("scene", s -> {
                    boolean on = s.loop(2) > 1;
                    s.wire(on ? LIVE : COPPER, 44, 42, 92, 42);
                    s.pic(on ? "switch_on" : "switch", 32, 42);
                    s.pic(on ? "lamp_on" : "lamp", 106, 41);
                    s.text(on ? "1" : "0", 68, 28, on ? LIVE : MUTED, 1.4);
                }, s -> {
                    int n = (int) (s.loop(12.8) / 0.8);
                    s.text(Integer.toString(n), 76, 20, WHITE, 1.6);
                    Draw.bits(s, n, 76, 50);
                }, s -> {
                    int[] steps = {64, 8, 2, 1};
                    int n = 0;
                    StringBuilder sum = new StringBuilder();
                    for (int i = 0; i < steps.length; i++) {
                        if (s.t > 0.6 + i * 0.9) {
                            n += steps[i];
                            sum.append(i == 0 ? "" : "+").append(steps[i]);
                        }
                    }
                    s.text(sum + (n == 75 ? "=75" : ""), 76, 20, LIVE, 1);
                    Draw.bits(s, n, 76, 50);
                }, s -> {
                    Draw.bits(s, 75, 76, 44);
                    if (s.t > 0.8) {
                        frame(s, 12, 34, 63, 28, BLUE);
                        frame(s, 77, 34, 63, 28, GREEN);
                    }
                    if (s.t > 1.5) {
                        s.text("4", 43, 70, BLUE, 1);
                        s.text("B", 108, 70, GREEN, 1);
                        s.text("75 = 0x4B", 76, 20, WHITE, 0.9);
                    }
                })
                .text("what")
                .heading("count").text("counts")
                .board("board1", AdvancedBoard::fromBits)
                .tried(AdvancedBoard::fromBits, "N", "8=0 4=0 2=0 1=1", "8=0 4=0 2=1 1=0", "8=0 4=0 2=1 1=1", "8=0 4=1 2=0 1=1", "8=1 4=0 2=0 1=0", "8=1 4=1 2=1 1=1")
                .heading("back").text("backs")
                .board("board2", AdvancedBoard::toBits)
                .tried(AdvancedBoard::toBits, "128 64 32 16 8 4 2 1", "N=5", "N=75", "N=128", "N=200", "N=255")
                .heading("size").table("@bits | @values | @range", "1 | 2 | 0 - 1", "4 | 16 | 0 - 15", "8 | 256 | 0 - 255")
                .heading("hex").text("hexes")
                .table("@number | @hexname", "9 | 9", "10 | A", "11 | B", "12 | C", "13 | D", "14 | E", "15 | F", "16 | 10", "255 | FF")
                .note("wrong");
    }

    private static Topic width() {
        return Topic.of("trace_width", "wiring")
                .scene("scene", s -> {
                    boolean on = s.loop(2) > 1;
                    s.wire(on ? LIVE : COPPER, 28, 26, 120, 26);
                    s.text(on ? "1" : "0", 74, 16, on ? LIVE : MUTED);
                    s.text("1", 16, 26, WHITE, 0.9);
                    s.box(28, 53, 92, 6, LIVE);
                    int n = 40 + 35 * (int) (s.loop(6));
                    s.text(Integer.toString(n), 74, 44, LIVE);
                    s.text("8", 16, 56, WHITE, 0.9);
                    s.pic(on ? "lamp_on" : "lamp", 134, 25, 0.8, 0);
                    s.box(121, 49, 26, 14, DARK);
                    s.text(Integer.toString(n), 134, 56, GREEN, 0.8);
                }, s -> {
                    s.box(20, 39, 60, 6, LIVE);
                    s.text("200", 34, 30, LIVE, 0.9);
                    s.box(78, 10, 26, 64, RIM);
                    s.box(79, 11, 24, 62, BODY);
                    for (int i = 0; i < 8; i++) {
                        boolean on = (200 >> i & 1) == 1;
                        double py = 15 + i * 7.7;
                        s.wire(on ? LIVE : COPPER, 104, py, 128, py);
                        s.text(Integer.toString(1 << i), 137, py, on ? LIVE : MUTED, 0.6);
                    }
                    s.dots("dot", s.t * 26, 13, 20, 42, 76, 42);
                }, s -> {
                    s.box(30, 39, 46 * s.go(0.3, 0.8), 6, COPPER);
                    s.box(6, 32, 25, 20, RIM);
                    s.box(7, 33, 23, 18, BODY);
                    s.text("200", 18.5, 42, LIVE, 0.7);
                    s.wire(COPPER, 76, 42, 112, 42);
                    s.pic("lamp", 126, 41);
                    if (s.t > 1.3) {
                        s.box(107, 24, 10, 10, RED);
                        s.text("!", 112.5, 29, DARK, 0.8);
                        s.text("1 / 8", 76, 62, RED, 0.9);
                    }
                })
                .text("what")
                .heading("choose").text("chooses")
                .table("@bits | @look | @holds", "1 | @w.thin | @w.one", "4 | @w.middle | @w.four", "8 | @w.thick | @w.eight")
                .heading("change").text("changes")
                .table("@part | @does", "split8 | @p.split8", "merge8 | @p.merge8", "split4 | @p.split4", "merge4 | @p.merge4", "nibbles | @p.nibbles", "byte | @p.byte")
                .note("wrong");
    }

    private static Topic layers() {
        return Topic.of("board_layers", "wiring")
                .scene("scene", s -> {
                    board(s);
                    body(s, "RAM", 6, 3, 10, 5, RIM);
                    grow(s, COPPER, s.go(0.4, 0.8), 1, 4, 5, 4);
                    if (s.t > 1.3) {
                        s.pic("cross", x(5), y(4), 0.7, 0);
                    }
                }, s -> {
                    board(s);
                    body(s, "RAM", 6, 3, 10, 5, RIM);
                    double[] end = grow(s, BLUE, s.go(0.4, 1.6), 1, 4, 15, 4);
                    frame(s, x(6) - 4, y(3) - 4, 40, 24, RIM);
                    if (s.t < 2.2) {
                        drag(s, end);
                    }
                }, s -> {
                    board(s);
                    s.wire(BLUE, at(1, 4, 15, 4));
                    s.wire(COPPER, at(8, 0, 8, 8));
                    s.dots("dot_blue", s.t * 24, 13, at(1, 4, 7, 4));
                    s.dots("dot_blue", s.t * 24, 13, at(9, 4, 15, 4));
                    s.dots("dot", s.t * 24, 13, at(8, 0, 8, 8));
                }, s -> {
                    board(s);
                    boolean top = s.loop(3) < 1.5;
                    s.wire(top ? 0x664C86A8 : BLUE, at(2, 5, 14, 5));
                    s.wire(top ? COPPER : 0x66C9743A, at(2, 3, 14, 3));
                    cap(s, "L", x(8), y(7.2), s.loop(1.5) < 0.25);
                })
                .text("what")
                .heading("differ").table("@layer | @colour | @rule", "@top | @orange | @r.top", "@bottom | @blue | @r.bottom")
                .heading("usage").text("use")
                .board("board", AdvancedBoard::under)
                .note("wrong");
    }

    private static Topic via() {
        return Topic.of("board_via", "wiring")
                .scene("scene", s -> {
                    board(s);
                    line(s, false, 2, 4, 7, 4);
                    s.wire(BLUE, at(7, 4, 14, 4));
                    if (s.t > 1) {
                        hole(s, 7, 4, false);
                    }
                    s.hand(x(7), y(4), 1);
                }, s -> {
                    board(s);
                    s.wire(BLUE, at(6, 4, 10, 4));
                    line(s, false, 8, 0, 8, 8);
                    line(s, true, 4, 4, 6, 4);
                    line(s, true, 10, 4, 12, 4);
                    hole(s, 6, 4, true);
                    hole(s, 10, 4, true);
                    double c = 4 + s.loop(2.4) / 2.4 * 8;
                    if (c < 6 || c > 10) {
                        s.pic("dot", x(c), y(4));
                    } else if (Math.abs(c - 8) > 0.7) {
                        s.pic("dot_blue", x(c), y(4));
                    }
                    toggle(s, true, 2.4, 4);
                    bulb(s, true, 13.4, 4);
                }, s -> {
                    s.box(14, 32, 124, 20, GREEN_BOARD);
                    s.box(14, 28, 40, 4, COPPER);
                    s.box(98, 28, 40, 4, COPPER);
                    s.box(66, 28, 20, 4, COPPER);
                    s.box(46, 52, 60, 4, BLUE);
                    for (int px : new int[]{46, 98}) {
                        s.box(px, 28, 8, 28, BRASS);
                        s.box(px + 2.5, 28, 3, 28, EDGE);
                    }
                    double[] way = {16, 26, 50, 26, 50, 58, 102, 58, 102, 26, 136, 26};
                    s.flow(26, way);
                })
                .text("what")
                .heading("put").text("puts")
                .heading("need").text("needs")
                .heading("remove").text("removes")
                .board("board", AdvancedBoard::crossing)
                .note("wrong");
    }

    /** Two sources with a trace to the same lamp; the middle turns red when they disagree. */
    private static void pair(Stage s, boolean a, boolean b) {
        boolean clash = a != b;
        int middle = clash ? RED : a ? LIVE : COPPER;
        s.wire(middle, at(4, 2, 8, 2, 8, 6, 4, 6));
        s.wire(middle, at(8, 4, 12, 4));
        toggle(s, a, 2.4, 2);
        toggle(s, b, 2.4, 6);
        s.text(a ? "1" : "0", x(5.5), y(1), a ? LIVE : MUTED, 0.8);
        s.text(b ? "1" : "0", x(5.5), y(7.2), b ? LIVE : MUTED, 0.8);
        if (clash && s.blink(0.5)) {
            s.pic("spark", x(8), y(4), 1, 0);
        }
    }

    private static Topic shorted() {
        return Topic.of("board_short", "wiring")
                .scene("scene", s -> {
                    board(s);
                    pair(s, s.t > 1, false);
                    s.text("?", x(13.4), y(4), WHITE, 1.6);
                    s.hand(x(2.4), y(2), 1);
                }, s -> {
                    board(s);
                    s.wire(COPPER, at(4, 2, 8, 2, 8, 6, 4, 6));
                    line(s, false, 8, 4, 12, 4);
                    toggle(s, false, 2.4, 2);
                    toggle(s, false, 2.4, 6);
                    bulb(s, false, 13.4, 4);
                    if (s.t > 0.8) {
                        sign(s, true, 4.6, 0.6);
                    }
                }, s -> {
                    board(s);
                    boolean a = s.loop(4) > 1 && s.loop(4) < 3, b = s.loop(4) > 2;
                    line(s, a, 4, 2, 6, 2, 6, 3, 7, 3);
                    line(s, b, 4, 6, 6, 6, 6, 5, 7, 5);
                    line(s, a || b, 10, 4, 12, 4);
                    body(s, "OR", 7, 3, 10, 5, RIM);
                    toggle(s, a, 2.4, 2);
                    toggle(s, b, 2.4, 6);
                    bulb(s, a || b, 13.4, 4);
                })
                .text("what")
                .heading("why").text("whys")
                .heading("shows").text("seen")
                .heading("fix").text("fixes")
                .board("board", AdvancedBoard::eitherOf)
                .tried(AdvancedBoard::eitherOf, "Y", "A=0 B=0", "A=1 B=0", "A=0 B=1", "A=1 B=1")
                .note("wrong");
    }

    /** Two gates that can let go of the line they share. */
    private static void line3(Stage s, boolean a, boolean first, boolean b, boolean second) {
        board(s);
        boolean clash = first && second && a != b, on = first && a || second && b;
        int color = clash ? RED : on ? LIVE : COPPER;
        s.wire(color, at(9, 2, 11, 2, 11, 6, 9, 6));
        s.wire(color, at(11, 4, 12.5, 4));
        for (int i = 0; i < 2; i++) {
            boolean value = i == 0 ? a : b, open = i == 0 ? first : second;
            double r = 2 + 4 * i;
            line(s, value, 3, r, 6, r);
            s.text(value ? "1" : "0", x(2), y(r), value ? LIVE : MUTED);
            body(s, "", 6, r - 1, 9, r + 1, open ? LIVE : RIM);
            s.wire(open ? LIVE : DIM, x(6), y(r), x(7), y(r));
            s.wire(open ? LIVE : DIM, x(8), y(r), x(9), y(r));
            if (open) {
                s.wire(LIVE, x(7), y(r), x(8), y(r));
            } else {
                s.box(x(7), y(r) - 5, 2, 5, DIM);
            }
            s.text("EN=" + (open ? 1 : 0), x(7.5), y(r) + 8, open ? LIVE : MUTED, 0.6);
        }
        if (clash && s.blink(0.5)) {
            s.pic("spark", x(11), y(4), 1, 0);
        }
        bulb(s, on, 13.8, 4);
    }

    private static Topic shared() {
        return Topic.of("board_shared", "wiring")
                .scene("scene", s -> {
                    line3(s, s.loop(2) > 1, true, false, false);
                }, s -> {
                    line3(s, true, false, s.loop(2) > 1, true);
                }, s -> {
                    line3(s, true, false, true, false);
                    s.text("0", x(12), y(2.5), s.blink(1) ? WHITE : MUTED, 0.9);
                }, s -> {
                    line3(s, true, true, false, s.t > 1);
                })
                .text("what")
                .heading("#how").text("how")
                .board("board1", () -> Examples.get(Lessons.PREFIX + "tri"))
                .tried(() -> Examples.get(Lessons.PREFIX + "tri"), "Y", "EN=1 A=1 B=0", "EN=1 A=0 B=1", "EN=0 A=1 B=0", "EN=0 A=0 B=1")
                .heading("both").text("boths")
                .board("board2", AdvancedBoard::conflict)
                .tried(AdvancedBoard::conflict, "Y", "A=1 EN1=0 B=1 EN2=0", "A=1 EN1=1 B=0 EN2=0", "A=1 EN1=0 B=0 EN2=1", "A=1 EN1=1 B=0 EN2=1")
                .note("wrong");
    }

    private static Topic open() {
        return Topic.of("board_open", "and")
                .scene("scene", s -> {
                    boolean on = s.loop(2) > 1;
                    s.wire(on ? LIVE : COPPER, 30, 30, 56, 30);
                    s.pic(on ? "switch_on" : "switch", 20, 30, 0.9, 0);
                    s.box(56, 20, 36, 44, RIM);
                    s.box(57, 21, 34, 42, BODY);
                    s.text("AND", 74, 42, TEXT, 0.8);
                    s.text("?", 48, 54, s.blink(1) ? WARN : MUTED, 1.2);
                    s.text("0", 36, 54, MUTED, 0.9);
                    s.wire(COPPER, 92, 42, 112, 42);
                    s.pic("lamp", 126, 41);
                }, s -> {
                    boolean on = s.loop(1) > 0.5;
                    s.box(52, 24, 40, 36, RIM);
                    s.box(53, 25, 38, 34, BODY);
                    s.pic("clock", 74, 38);
                    s.text("EN", 60, 52, MUTED, 0.6);
                    s.text("1", 42, 52, LIVE, 1);
                    s.wire(on ? LIVE : COPPER, 92, 42, 112, 42);
                    s.pic(on ? "lamp_on" : "lamp", 126, 41);
                }, s -> {
                    boolean go = s.t > 1.5, on = go && (s.t - 1.5) % 1 < 0.5;
                    s.wire(go ? LIVE : COPPER, 30, 52, 52, 52);
                    s.pic(go ? "switch_on" : "switch", 20, 52, 0.9, 0);
                    s.box(52, 24, 40, 36, RIM);
                    s.box(53, 25, 38, 34, BODY);
                    s.pic("clock", 74, 38);
                    s.text("EN", 60, 52, MUTED, 0.6);
                    s.wire(on ? LIVE : COPPER, 92, 42, 112, 42);
                    s.pic(on ? "lamp_on" : "lamp", 126, 41);
                    s.hand(20, 52, 1.5);
                })
                .text("what")
                .heading("reads").table("@pin | @value | @why", "EN, RUN, ON | 1 | @w.on", "@others | 0 | @w.off")
                .board("board", AdvancedBoard::opened)
                .tried(AdvancedBoard::opened, "X Y", "A=0", "A=1")
                .text("result")
                .heading("warn").text("warns")
                .heading("pull").text("pulls")
                .note("wrong");
    }

    private static Topic volts() {
        return Topic.of("board_volts", "battery")
                .scene("scene", s -> {
                    boolean on = s.loop(3) > 1.5;
                    s.text(on ? "1" : "0", 34, 42, on ? LIVE : MUTED, 2.4);
                    s.text("=", 66, 42, TEXT, 1.4);
                    s.box(93, 13, 18, 58, DARK);
                    s.column(94, 14, 16, 56, on ? 1 : 0.02, LIVE);
                    s.text(on ? "5 V" : "0 V", 128, 42, on ? LIVE : MUTED, 1);
                }, s -> {
                    double p = s.loop(8), v = p < 4 ? p * 1.25 : 10 - p * 1.25;
                    boolean one = p < 4 ? v >= 3 : v > 2;
                    s.box(29, 11, 18, 62, DARK);
                    s.column(30, 12, 16, 60, v / 5, COPPER);
                    s.box(24, 36, 28, 1, LIVE);
                    s.box(24, 48, 28, 1, BLUE);
                    s.line("3 V", 54, 35, LIVE, 0.7);
                    s.line("2 V", 54, 49, BLUE, 0.7);
                    s.text(one ? "1" : "0", 90, 42, one ? LIVE : MUTED, 2);
                    s.pic(one ? "lamp_on" : "lamp", 126, 41);
                }, s -> {
                    boolean on = s.loop(3) > 1;
                    s.wire(on ? LIVE : COPPER, 28, 36, 132, 36);
                    s.pic(on ? "switch_on" : "switch", 22, 36);
                    s.box(66, 26, 24, 20, GREEN_BOARD);
                    s.pic("resistor", 78, 36);
                    s.pic("diode_led", 126, 36, 1.4, 0);
                    s.text(on ? "5 V" : "0 V", 50, 26, on ? LIVE : MUTED, 0.7);
                    if (on) {
                        s.flow(26, 38, 36, 62, 36);
                        s.flow(26, 94, 36, 112, 36);
                    }
                })
                .text("what")
                .heading("read").table("@volt | #meaning", "@v.high | @m.high", "@v.mid | @m.mid", "@v.low | @m.low")
                .heading("give").text("gives")
                .heading("see").text("seen")
                .example("first_led")
                .note("wrong");
    }

    private static Topic speed() {
        return Topic.of("board_speed", "clock")
                .scene("scene", s -> {
                    int tick = (int) (s.loop(4) * 20);
                    s.text(Integer.toString(tick), 76, 26, WHITE, 1.8);
                    for (int i = 0; i < 20; i++) {
                        s.box(17 + i * 6, 50, 4, 12, i <= tick % 20 ? LIVE : DIM);
                    }
                    s.text("20 = 1 s", 76, 71, MUTED, 0.7);
                }, s -> {
                    board(s);
                    boolean on = s.t > 1;
                    line(s, on, 3, 4, 13, 4);
                    toggle(s, on, 1.8, 4);
                    for (int i = 0; i < 3; i++) {
                        body(s, "&", 4.5 + i * 3, 3, 6 + i * 3, 5, on ? LIVE : RIM);
                    }
                    bulb(s, on, 14.4, 4);
                    s.hand(x(1.8), y(4), 1);
                }, s -> {
                    board(s);
                    boolean on = s.t > 1, late = s.t > 2;
                    line(s, on, 3, 4, 6, 4);
                    line(s, late, 10, 4, 13, 4);
                    toggle(s, on, 1.8, 4);
                    body(s, "", 6, 2, 10, 6, RIM);
                    s.pic("delay", x(8), y(3.3));
                    s.bar(x(6.5), y(5.2), 24, 4, Math.clamp(s.t - 1, 0, 1), LIVE);
                    bulb(s, late, 14.4, 4);
                    s.hand(x(1.8), y(4), 1);
                }, s -> {
                    Draw.wave(s, "CLK", 20, t -> Math.floorMod((int) Math.floor(t), 2));
                    Draw.wave(s, "A", 42, t -> Math.floorMod((int) Math.floor(t / 2), 2));
                    Draw.wave(s, "Y", 64, t -> Math.floorMod((int) Math.floor(t / 2), 2));
                })
                .text("what")
                .heading("#how").text("how")
                .board("board", AdvancedBoard::race)
                .text("wait")
                .tried(AdvancedBoard::race, "X Y", "A=1", "A=1 ~19", "A=1 ~20")
                .heading("order").text("orders")
                .heading("times").table("@thing | @time", "@t.gate | 0", "@t.wire | 0", "delay | @t.delay", "button | @t.button", "clock | @t.clock", "sensor | @t.sensor", "@t.bus | @t.bus1")
                .note("wrong");
    }

    private static Topic loop() {
        return Topic.of("board_loop", "latch")
                .scene("scene", s -> {
                    board(s);
                    boolean on = s.loop(0.6) > 0.3;
                    line(s, on, 9, 4, 11, 4, 11, 1, 4, 1, 4, 4, 6, 4);
                    line(s, on, 11, 4, 12.5, 4);
                    body(s, "NOT", 6, 3, 9, 5, RIM);
                    bulb(s, on, 13.8, 4);
                    s.text(on ? "1" : "0", x(7.5), y(7), on ? LIVE : MUTED, 1);
                }, s -> {
                    board(s);
                    boolean on = s.loop(2) > 1;
                    line(s, on, 11, 4, 12.5, 4);
                    line(s, on, 11, 4, 11, 1, 1, 1, 1, 4, 2, 4);
                    line(s, !on, 5, 4, 7, 4);
                    body(s, "NOT", 2, 3, 5, 5, RIM);
                    body(s, "", 7, 3, 10, 5, RIM);
                    line(s, on, 10, 4, 11, 4);
                    s.pic("delay", x(8.5), y(4));
                    bulb(s, on, 13.8, 4);
                }, s -> {
                    board(s);
                    boolean pressed = s.t > 1 && s.t < 1.5, on = s.t > 1;
                    line(s, pressed, 3, 3, 6, 3);
                    line(s, on, 9, 4, 12.5, 4);
                    line(s, on, 11, 4, 11, 7, 5, 7, 5, 5, 6, 5);
                    body(s, "OR", 6, 3, 9, 5, RIM);
                    s.pic("button", x(2), y(3));
                    bulb(s, on, 13.8, 4);
                    if (s.t < 2.4) {
                        s.hand(x(2), y(3), 1);
                    }
                    if (on) {
                        flow(s, 11, 4, 11, 7, 5, 7, 5, 5);
                    }
                })
                .text("what")
                .heading("bad").text("bads")
                .heading("calm").text("calms")
                .board("board1", AdvancedBoard::swing)
                .heading("good").text("goods")
                .board("board2", AdvancedBoard::hold)
                .tried(AdvancedBoard::hold, "Y", "~5", "A! ~5", "A! ~100")
                .note("wrong");
    }

    private static Topic test() {
        return Topic.of("board_test", "switch")
                .scene("scene", s -> {
                    board(s);
                    boolean on = s.t > 1 && s.t < 2.5;
                    line(s, on, 4, 4, 12, 4);
                    toggle(s, on, 2.4, 4);
                    bulb(s, on, 13.4, 4);
                    s.hand(x(2.4), y(4), s.t < 2.2 ? 1 : 2.5);
                }, s -> {
                    board(s);
                    int n = Math.clamp((int) ((s.loop(5) - 0.8) * 4), 0, 12);
                    thick(s, n > 0 ? LIVE : COPPER, 5, 4, 11);
                    body(s, "", 2, 3, 5, 5, RIM);
                    s.pic("dial", x(3.5), y(4));
                    body(s, Integer.toString(n), 11, 3, 14, 5, RIM);
                    s.pic("hand", x(3.5) + 4, y(4) + 9);
                    s.text("+1", x(3.5), y(1.5), WHITE, 0.8);
                }, s -> {
                    board(s);
                    boolean on = s.loop(3) > 1.5;
                    line(s, on, 4, 5, 12, 5);
                    toggle(s, on, 2.4, 5);
                    bulb(s, on, 13.4, 5);
                    s.pic("hand", x(8) + 4, y(5) + 7);
                    tip(s, on ? "1" : "0", x(8) + 12, y(3.4));
                }, s -> {
                    board(s);
                    boolean on = (int) (s.loop(4)) % 2 == 1;
                    line(s, on, 7, 3, 12, 3);
                    body(s, "", 3, 2, 7, 4, RIM);
                    s.pic("clock", x(5), y(3));
                    bulb(s, on, 13.4, 3);
                    s.box(x(5) - 5, y(6.5) - 5, 3, 10, WHITE);
                    s.box(x(5) + 1, y(6.5) - 5, 3, 10, WHITE);
                    s.pic("arrow", x(9), y(6.5), s.loop(1) < 0.25 ? 0.8 : 1, 0);
                })
                .text("what")
                .heading("click").table("@part | @how", "@p.switch | @h.switch", "@p.button | @h.button", "@p.dial | @h.dial")
                .heading("probe").text("probes")
                .heading("pause").text("pauses")
                .heading("again").text("agains")
                .heading("world").text("worlds")
                .note("wrong");
    }

    private static Topic checker() {
        return Topic.of("board_checker", "examples")
                .scene("scene", s -> {
                    board(s);
                    line(s, false, 3, 4, 6, 4);
                    toggle(s, false, 1.8, 4);
                    body(s, "AND", 6, 4, 9, 6, RIM);
                    line(s, false, 9, 5, 13, 5);
                    bulb(s, false, 14.2, 5);
                    if (s.t > 0.8) {
                        sign(s, false, 5, 6);
                    }
                    if (s.t > 1.6) {
                        sign(s, true, 11, 3.6);
                    }
                }, s -> {
                    board(s);
                    s.box(12, 54, 84, 20, DARK);
                    s.box(13, 55, 82, 18, BODY);
                    sign(s, true, 1.4, 6.8);
                    s.box(32, 62, 56, 3, RED);
                    body(s, "", 11, 1, 14, 3, RIM);
                    if (s.t > 1.2) {
                        double r = 9 + 2 * Math.sin(s.t * 8);
                        frame(s, x(11) - r, y(2) - r, 2 * r, 2 * r, LIVE);
                    }
                    s.hand(50, 62, 1.2);
                }, s -> {
                    for (int i = 0; i < 2; i++) {
                        double px = 42 + i * 68;
                        s.pic("sheet", px, 30);
                        s.box(px - 5, 54, 10, 10, i == 0 ? RED : WARN);
                        s.text(i == 0 ? "!" : "?", px + 0.5, 59, DARK, 0.8);
                        if (s.t > 0.8 + i * 0.8) {
                            s.pic(i == 0 ? "cross" : "check", px + 12, 40);
                        }
                    }
                })
                .text("what")
                .heading("errors").text("error")
                .table("@says | @do", "@n.short | @f.short", "@n.width | @f.width", "@n.chip | @f.chip", "@n.inner | @f.inner", "@n.big | @f.big", "@n.analog | @f.analog")
                .heading("warnings").text("warning")
                .table("@says | @do", "@n.open | @f.open", "@n.end | @f.end")
                .heading("numbers").text("number")
                .heading("unseen").text("unseens")
                .note("wrong");
    }

    private static Topic chip() {
        return Topic.of("board_chip", "chip")
                .scene("scene", s -> {
                    double v = s.go(1, 0.9);
                    if (v < 1) {
                        double w = mix(110, 30, v), h = mix(64, 22, v);
                        s.box(76 - w / 2, 42 - h / 2, w, h, BRASS);
                        s.box(77 - w / 2, 43 - h / 2, w - 2, h - 2, GREEN_BOARD);
                        if (v == 0) {
                            s.wire(COPPER, 36, 34, 64, 34);
                            s.wire(COPPER, 36, 50, 64, 50);
                            s.wire(COPPER, 88, 42, 116, 42);
                            body(s, "AND", 6.7, 2.9, 9.3, 5.1, RIM);
                            s.text("A", 30, 34, LIVE, 0.8);
                            s.text("B", 30, 50, LIVE, 0.8);
                            s.text("Y", 122, 42, LIVE, 0.8);
                        }
                    } else {
                        s.pic("chip", 76, 42, 1.6, 0);
                    }
                }, s -> {
                    boolean on = s.loop(2) > 1;
                    for (int i = 0; i < 2; i++) {
                        double cy = 24 + 36 * i;
                        boolean lit = on == (i == 0);
                        Draw.block(s, "MY", null, 66, cy, 40, 26, "A B", "Y", 1, lit ? 1 : 0, lit ? 1 : 0);
                        s.pic(lit ? "lamp_on" : "lamp", 122, cy, 0.8, 0);
                    }
                }, s -> {
                    int[] colors = {BRASS, BLUE, GREEN};
                    for (int i = 0; i < 3; i++) {
                        double v = s.go(0.3 + i * 0.7, 0.5), w = (124 - 38 * i) * v, h = (68 - 20 * i) * v;
                        if (v > 0) {
                            s.box(76 - w / 2, 42 - h / 2, w, h, colors[i]);
                            s.box(77 - w / 2, 43 - h / 2, Math.max(0, w - 2), Math.max(0, h - 2), BODY);
                        }
                    }
                    if (s.t > 2.4) {
                        s.pic("and", 76, 42);
                    }
                })
                .text("what")
                .heading("make").text("makes")
                .heading("order").text("orders")
                .heading("place").text("places")
                .board("board", () -> Examples.get(Lessons.PREFIX + "pin_in"))
                .heading("change").text("changes")
                .heading("nest").text("nests")
                .example("full_adder").example("adder4").example("gate_cpu")
                .note("wrong");
    }

    private static Topic text() {
        return Topic.of("board_text", "examples")
                .scene("scene", s -> {
                    s.pic("board", 34, 42, 1.1, 0);
                    s.pic("arrow", 72, 42, s.go(0.4, 0.4), 0);
                    String all = "CC3:eJxjPMv0";
                    s.line(all.substring(0, Math.clamp((int) ((s.t - 0.8) * 9), 0, all.length())), 86, 42, LIVE, 0.8);
                }, s -> {
                    s.text("CC3:eJxjPMv0", 40, 42, LIVE, 0.8);
                    s.pic("arrow", 88, 42, s.go(0.6, 0.4), 0);
                    s.pic("board", 122, 42, s.go(1.1, 0.4), 0);
                }, s -> {
                    s.pic("board", 40, 42, 1.4, 0);
                    s.pic("chip", 40, 42, 0.6, 0);
                    s.pic("arrow", 82, 42);
                    s.pic("board", 120, 42, 1.2, 0);
                    if (s.t > 0.8 && s.blink(1)) {
                        s.box(114, 36, 12, 12, RED);
                        s.text("!", 120.5, 42, DARK, 1);
                    }
                })
                .text("what")
                .heading("send").text("sends")
                .heading("get").text("gets")
                .heading("inside").table("@yes | @no", "@y.1 | @n.1", "@y.2 | @n.2", "@y.3 | @n.3")
                .heading("chips").text("chip")
                .note("wrong");
    }

    private static Topic cost() {
        return Topic.of("board_cost", "battery")
                .scene("scene", s -> {
                    String[] pics = {"switch", "clock", "led", "rs_out"};
                    int[] costs = {1, 4, 1, 2};
                    int sum = 0;
                    for (int i = 0; i < 4; i++) {
                        double px = 28 + i * 32;
                        if (s.t > 0.4 + i * 0.8) {
                            sum += costs[i];
                            s.box(px - 11, 18, 22, 22, RIM);
                            s.box(px - 10, 19, 20, 20, BODY);
                            s.box(px - 8, 21, 16, 16, DARK);
                            s.pic(pics[i], px, 29, i == 0 ? 0.6 : 1, 0);
                            s.text("+" + costs[i], px, 48, MUTED, 0.8);
                        }
                    }
                    s.text(Integer.toString(sum), 76, 67, LIVE, 1.6);
                }, s -> {
                    int n = (int) (64 * s.go(0.3, 2));
                    s.bar(20, 38, 100, 10, n / 100.0, GREEN);
                    s.box(84, 32, 1, 22, WHITE);
                    s.text("64", 84, 26, WHITE, 0.8);
                    s.text(n + "", 136, 43, GREEN, 0.9);
                    s.text("0 FE/t", 70, 66, GREEN, 0.9);
                }, s -> {
                    int n = 64 + (int) (36 * s.go(0.3, 1.5));
                    s.bar(20, 38, 100, 10, n / 100.0, n > 64 ? LIVE : GREEN);
                    s.box(84, 32, 1, 22, WHITE);
                    s.text("64", 84, 26, WHITE, 0.8);
                    s.text(n + "", 136, 43, LIVE, 0.9);
                    s.text((n > 64 ? (n + 31) / 32 : 0) + " FE/t", 70, 66, LIVE, 0.9);
                })
                .text("what")
                .heading("free").text("frees")
                .heading("energy").text("energies")
                .table("@cost | @fe", "64 | 0", "65 | 3", "96 | 3", "100 | 4", "320 | 10")
                .heading("some").table("@part | @cost", "NAND, NOT | 1", "AND, OR, XOR | 2", "clock | 4", "reg8 | 24", "ram | 48", "mcu | 96")
                .note("wrong");
    }

    private static Topic saving() {
        return Topic.of("board_saving", "examples")
                .scene("scene", s -> {
                    s.pic("board", 44, 42, 1.3, 0);
                    double v = s.go(1.2, 0.8);
                    for (int i = 0; i < 3; i++) {
                        s.box(96, 18 + i * 17, 42, 14, RIM);
                        s.box(97, 19 + i * 17, 40, 12, i < 2 || v == 1 ? BODY : GREEN_BOARD);
                    }
                    if (v > 0) {
                        s.pic("board", mix(44, 117, v), mix(42, 59, v), mix(1.3, 0.3, v), 0);
                    }
                    cap(s, "Ctrl+S", 44, 73, s.t > 1 && s.t < 1.4);
                }, s -> {
                    board(s);
                    boolean there = s.loop(3) < 1.2 || s.loop(3) > 2.2;
                    body(s, "OR", 3, 2, 6, 4, RIM);
                    if (there) {
                        body(s, "AND", 9, 2, 12, 4, RIM);
                    }
                    boolean back = s.loop(3) > 2;
                    cap(s, back ? "Ctrl+Z" : "DEL", x(8), y(6.8), back ? s.loop(3) < 2.4 : s.loop(3) > 1.1 && s.loop(3) < 1.5);
                })
                .text("what")
                .heading("save").text("saves")
                .heading("self").text("selfs")
                .heading("undo").text("undos")
                .note("wrong");
    }

    private static Topic keys() {
        return Topic.of("board_keys", "keyboard")
                .scene("scene", s -> {
                    double size = 1 + 0.8 * (0.5 - 0.5 * Math.cos(s.t * 1.5));
                    s.pic("board", 76, 42, size, 0);
                    s.pic("hand", 80, 49);
                }, s -> {
                    double dx = 22 * Math.sin(s.t * 1.5);
                    s.pic("board", 76 + dx, 40, 1.4, 0);
                    s.pic("hand", 80 + dx, 47);
                }, s -> {
                    board(s);
                    double v = s.go(0.4, 1.2);
                    boolean in = v > 0.95;
                    body(s, "OR", 3, 2, 6, 4, in ? LIVE : RIM);
                    body(s, "AND", 8, 3, 11, 5, in ? LIVE : RIM);
                    double w = 92 * v, h = 48 * v;
                    if (s.t < 2.2 && w > 2) {
                        frame(s, 24, 14, w, h, WHITE);
                        s.pic("hand", 28 + w, 21 + h);
                    }
                    if (s.t > 2.4) {
                        cap(s, "Ctrl+C", x(5), y(7.4), s.t < 2.8);
                    }
                })
                .text("what")
                .heading("mouse").table("@action | @does", "@m.left | @d.left", "@m.right | @d.right", "@m.wheel | @d.wheel", "@m.space | @d.space", "@m.box | @d.box", "@m.shift | @d.shift", "@m.keep | @d.keep")
                .heading("always").table("@key | @does", "R | @k.r", "Del | @k.del", "Esc | @k.esc", "F | @k.f", "F1 | @k.f1", "Ctrl+A | @k.a", "Ctrl+C | @k.c", "Ctrl+X | @k.x",
                        "Ctrl+V | @k.v", "Ctrl+Z | @k.z", "Ctrl+Y | @k.y", "Ctrl+S | @k.s")
                .heading("more").text("mores")
                .table("@key | @does", "1 | @k.1", "2, W | @k.2", "3 | @k.3", "4 | @k.4", "5, E | @k.5", "L | @k.l")
                .heading("copy").text("copies")
                .note("wrong");
    }
}
