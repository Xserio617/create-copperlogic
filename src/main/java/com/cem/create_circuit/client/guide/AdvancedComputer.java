package com.cem.create_circuit.client.guide;

import com.cem.create_circuit.logic.Assembler;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.Draft;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.Part;
import com.cem.create_circuit.logic.wrench.Wrench;

import java.util.List;
import java.util.function.Consumer;

import static com.cem.create_circuit.client.guide.Stage.*;

/** The processor with its two languages, the screens, the keyboard and the control unit. */
final class AdvancedComputer {

    private static final int DARK = 0xFF101412, FACE = 0xFF3C423E, WELL = 0xFF1D201E, MARK = 0xFF4A3B16;

    private AdvancedComputer() {
    }

    static List<Topic> topics() {
        Topic mcu = mcu(), window = window(), values = values(), flow = flow(), io = io(), own = own(), libraries = libraries(), errors = errors(),
                base = base(), ops = ops(), jumps = jumps(), hex = hex(), speed = speed(), power = power(),
                tank = tank(), counter = counter(), dot = dot(),
                terminal = terminal(), pixels = pixels(), keyboard = keyboard(), unit = controlUnit(), cpu = cpuBoard();
        mcu.heading("#see").see(window).see(values).see(base).see(speed).see(tank).see(counter).see(dot);
        window.heading("#see").see(values).see(libraries).see(errors);
        own.heading("#see").see(libraries);
        libraries.heading("#see").see(window);
        values.heading("#see").see(flow);
        flow.heading("#see").see(io);
        io.heading("#see").see(own).see(terminal).see(keyboard);
        base.heading("#see").see(ops).see(jumps).see(hex);
        terminal.heading("#see").see(counter).see(keyboard);
        pixels.heading("#see").see(dot);
        keyboard.heading("#see").see(io);
        unit.heading("#see").see(cpu).see(hex);
        return List.of(mcu, window, values, flow, io, own, libraries, errors, base, ops, jumps, hex, speed, power, tank, counter, dot,
                terminal, pixels, keyboard, unit, cpu);
    }

    // ---- things the scenes share

    private static void chip(Stage s, double x, int in0, int in1, int out0, int out1, int out2) {
        Draw.block(s, "MCU", "mcu", x, 42, 52, 62, "IN0 IN1 RUN RST", "OUT0 OUT1 OUT2 STB", in0, in1, -1, -1, out0, out1, out2);
    }

    /** A sheet with a program on the left; {@code row} is the line that runs. */
    private static void code(Stage s, double w, int row, String... lines) {
        s.box(4, 4, w, 6 + lines.length * 10, DARK);
        for (int i = 0; i < lines.length; i++) {
            if (i == row) {
                s.box(4, 6 + i * 10, w, 10, MARK);
            }
            s.line(lines[i], 8, 11 + i * 10, i == row ? LIVE : TEXT, 0.7);
        }
    }

    /** A place that keeps one number. */
    private static void slot(Stage s, String name, String value, double x, double y, boolean lit) {
        s.box(x - 14, y - 11, 28, 22, lit ? LIVE : FACE);
        s.box(x - 13, y - 10, 26, 20, WELL);
        s.text(name, x, y - 5, MUTED, 0.6);
        s.text(value, x, y + 4, lit ? LIVE : TEXT, 0.9);
    }

    private static void block(Stage s, String name, double x, double y, double w, boolean lit) {
        s.box(x - w / 2, y - 9, w, 18, lit ? LIVE : FACE);
        s.box(x - w / 2 + 1, y - 8, w - 2, 16, WELL);
        s.text(name, x, y, lit ? LIVE : TEXT, 0.75);
    }

    private static void lamp(Stage s, String name, boolean on, double x, double y) {
        s.box(x, y - 4, 8, 8, DARK);
        s.box(x + 1, y - 3, 6, 6, on ? LIVE : FACE);
        s.line(name, x + 12, y, on ? LIVE : MUTED, 0.7);
    }

    private static void live(Stage s, boolean on, double... at) {
        s.wire(on ? LIVE : COPPER, at);
        if (on) {
            s.flow(26, at);
        }
    }

    /** A screen of 10 x 4 letters with the mark where the next one goes. */
    private static void letters(Stage s, double x, double y, int cursor, String... lines) {
        s.box(x - 1, y - 1, 82, 50, FACE);
        s.box(x, y, 80, 48, DARK);
        for (int row = 0; row < lines.length; row++) {
            for (int i = 0; i < lines[row].length(); i++) {
                s.text(lines[row].substring(i, i + 1), x + 4 + i * 8, y + 6 + row * 12, GREEN, 0.9);
            }
        }
        if (cursor >= 0 && s.blink(0.6)) {
            s.box(x + 1 + cursor % 10 * 8, y + 10 + cursor / 10 * 12, 6, 1.5, LIVE);
        }
    }

    /** The upper left corner of a field of 64 x 64 dots. */
    private static void field(Stage s, double x, double y) {
        s.box(x - 1, y - 1, 66, 66, FACE);
        s.box(x, y, 64, 64, DARK);
    }

    private static Part wrench(Part mcu, String source) {
        Wrench.Result r = Wrench.compile(source);
        if (!r.ok()) {
            throw new IllegalStateException("line " + r.errorLine() + ": " + r.error());
        }
        return mcu.text(Wrench.HEADER + source).data(r.code());
    }

    private static Part assembly(Part mcu, String source) {
        Assembler.Result r = Assembler.assemble(source);
        if (!r.ok()) {
            throw new IllegalStateException("line " + r.errorLine() + ": " + r.error());
        }
        return mcu.text(source).data(r.code());
    }

    private static Draft draft(String name, int size) {
        return new Draft(name, size, Examples.SOURCE);
    }

    private static String[] rows(String program) {
        return program.lines().toArray(String[]::new);
    }

    /** A processor with a dial at each input and a number at each output. */
    private static Design bench(Part[] made, String name, String... outputs) {
        Draft d = draft(name, 0);
        Part mcu = d.add("mcu", 13, 6), a = d.add("dial", 2, 6).label("A").param(20), b = d.add("dial", 2, 9).label("B").param(7);
        made[0] = mcu;
        Part[] shown = new Part[outputs.length];
        for (int i = 0; i < outputs.length; i++) {
            shown[i] = d.add("probe", 27, 6 + i * 3).label(outputs[i]);
        }
        d.wire(a, "Y", mcu, "IN0").wire(b, "Y", mcu, "IN1");
        for (int i = 0; i < outputs.length; i++) {
            d.wire(mcu, "OUT" + i, shown[i], "A");
        }
        return d.design;
    }

    private static Design wrenchBench(String name, String program, String... outputs) {
        Part[] mcu = new Part[1];
        Design d = bench(mcu, name, outputs);
        wrench(mcu[0], program);
        return d;
    }

    private static Design assemblyBench(String name, String program, String... outputs) {
        Part[] mcu = new Part[1];
        Design d = bench(mcu, name, outputs);
        assembly(mcu[0], program);
        return d;
    }

    // ---- the processor

    private static Topic mcu() {
        return Topic.part("mcu", "mcu")
                .scene("scene",
                        s -> {
                            chip(s, 76, 3 + (int) (s.loop(6) / 2), 4, 0, 0, 0);
                            s.flow(22, 36, 18.75, 50, 18.75);
                            s.flow(22, 36, 34.25, 50, 34.25);
                        },
                        s -> {
                            int row = (int) (s.loop(4) / 1.0);
                            code(s, 86, row, "a = input 0", "b = input 1", "c = a + b", "output 0 = c");
                            slot(s, "a", "3", 106, 20, row == 0);
                            slot(s, "b", row < 1 && s.t < 4 ? "0" : "4", 134, 20, row == 1);
                            slot(s, "c", row < 2 && s.t < 4 ? "0" : "7", 120, 50, row == 2);
                        },
                        s -> {
                            chip(s, 62, 3, 4, 7, 0, 0);
                            s.flow(22, 89, 18.75, 101, 18.75);
                            s.wire(LIVE, 112, 18.75, 116, 18.75);
                            slot(s, "HEX", "07", 130, 19, true);
                        },
                        s -> {
                            double t = s.loop(2.4);
                            int letter = 65 + (int) (s.t / 2.4) % 5;
                            chip(s, 54, 0, 0, 0, 0, letter);
                            boolean beat = t > 0.8 && t < 1.1;
                            live(s, beat, 81, 65.25, 128, 65.25, 128, 50);
                            s.pic("screen", 128, 34, 0.75, 0);
                            if (t > 0.9) {
                                s.text(Character.toString(letter), 128, 33, GREEN, 1.3);
                            }
                        })
                .text("what").text("what2")
                .heading("#pins").pins()
                .scene("inside",
                        s -> {
                            int row = (int) (s.loop(4) / 1.0);
                            code(s, 74, row, "in  r0, 0", "in  r1, 1", "add r0, r1", "out 0, r0", "jmp loop");
                            slot(s, "PC", Integer.toString(row), 114, 30, true);
                            s.text("0 .. 2047", 114, 54, MUTED, 0.7);
                        },
                        s -> {
                            int n = (int) (s.loop(5) / 1.0);
                            for (int i = 0; i < 8; i++) {
                                slot(s, "r" + i, i == 2 ? Integer.toString(n * 10) : "0", 23 + i % 4 * 35, 26 + i / 4 * 32, i == 2);
                            }
                        },
                        s -> {
                            int at = (int) (s.loop(6.4) / 0.8);
                            for (int i = 0; i < 8; i++) {
                                slot(s, "[" + i + "]", Integer.toString(i <= at ? i * 3 : 0), 23 + i % 4 * 35, 22 + i / 4 * 28, i == at);
                            }
                            s.text("RAM  0 .. 255", 76, 72, MUTED, 0.8);
                        })
                .heading("#how").text("how").text("how2")
                .table("#value | #meaning", "8 | @n.reg", "256 | @n.ram", "2048 | @n.steps", "256 | @n.data", "16 | @n.stack", "2 | @n.flags")
                .heading("#table").tried("OUT0 OUT1", "IN0=16 IN1=32 ~2", "IN0=40 IN1=2 ~2", "IN0=250 IN1=10 ~2")
                .text("tried")
                .heading("#setting").text("setting").text("setting2")
                .practice()
                .heading("order").text("tick")
                .table("#steps | #does", "RUN = 0 | @s.run", "RST = 1 | @s.rst", "RUN 0 -> 1 | @s.again", "FE = 0 | @s.power")
                .heading("#use").text("use")
                .heading("#boards").example("tank_program").example("hello").example("password_door").example("reaction_game").example("factory_brain")
                .note("wrong");
    }

    private static Topic window() {
        return Topic.of("mcu_window", "mcu")
                .scene("scene",
                        s -> {
                            s.pic("board", 42, 42, 1.7, 0);
                            s.pic("mcu", 42, 42, 1.6, 0);
                            s.hand(46, 44, 0.9);
                            double open = s.go(1.3, 0.4);
                            if (open > 0) {
                                s.box(114 - 30 * open, 42 - 30 * open, 60 * open, 60 * open, DARK);
                            }
                            if (open == 1) {
                                s.line("forever", 88, 22, TEXT, 0.7);
                                s.line("  output 0 = 1", 88, 33, TEXT, 0.6);
                                s.line("end", 88, 44, TEXT, 0.7);
                            }
                        },
                        s -> {
                            String all = "output 0 = 7";
                            int n = Math.min(all.length(), (int) (s.loop(4) / 0.2));
                            code(s, 144, 1, "forever", "  " + all.substring(0, n) + (s.blink(0.5) ? "_" : ""), "end");
                            boolean done = n == all.length();
                            s.pic(done ? "check" : "cross", 128, 64, 1, 0);
                        },
                        s -> {
                            boolean asm = s.loop(4) > 2;
                            code(s, 144, -1, asm ? new String[]{"", "", "L1:", "  mov  r1, 7", "  out  0, r1", "  jmp  L1"}
                                    : new String[]{"", "", "forever", "  output 0 = 7", "end"});
                            s.box(8, 7, 50, 12, asm ? FACE : BLUE);
                            s.text("Wrench", 33, 13, TEXT, 0.7);
                            s.box(62, 7, 50, 12, asm ? BLUE : FACE);
                            s.text("Assembly", 87, 13, TEXT, 0.7);
                            s.hand(asm ? 84 : 30, 13, asm ? 0.1 : 0.4);
                        },
                        s -> {
                            int turn = (int) (s.t / 1.2), row = turn % 2 + 2, x = (turn + 1) / 2 % 50;
                            code(s, 90, row, "x = 0", "forever", "  x = x + 1", "  output 0 = x", "end");
                            slot(s, "x", Integer.toString(x), 122, 24, row == 3);
                            slot(s, "OUT0", Integer.toString(Math.max(0, turn / 2)), 122, 56, row == 2 && turn > 0);
                        })
                .text("what")
                .heading("h.open").text("open")
                .heading("pages").table("@button | #does", "Wrench | @p.wrench", "Assembly | @p.asm", "@p.try.n | @p.try", "@p.help.n | @p.help", "@p.apply.n | @p.apply", "@p.cancel.n | @p.cancel")
                .heading("h.try").text("try").text("try2")
                .heading("h.convert").text("convert")
                .heading("keys").table("@button | #does", "Ctrl+Z | @k.undo", "Ctrl+Y | @k.redo", "Ctrl+A | @k.all", "Ctrl+X C V | @k.copy", "Ctrl+S | @k.save", "Tab | @k.tab", "Esc | @k.esc")
                .note("wrong");
    }

    // ---- Wrench

    private static final String SUMS = """
            forever
              output 0 = input 0 + input 1
              output 1 = input 0 - input 1
              output 2 = input 0 * input 1
            end
            """;
    private static final String PARTS = """
            forever
              output 0 = input 0 / input 1
              output 1 = input 0 mod input 1
              output 2 = input 0 > input 1
            end
            """;

    private static Topic values() {
        return Topic.of("wr_values", "mcu")
                .scene("scene",
                        s -> {
                            code(s, 84, 0, "x = 5");
                            double f = s.go(0.6, 0.8);
                            slot(s, "x", f == 1 ? "5" : "", 120, 42, f == 1);
                            if (f < 1) {
                                s.text("5", mix(34, 120, f), mix(12, 46, f), LIVE);
                            }
                        },
                        s -> {
                            int n = (int) (s.loop(8) / 1.0);
                            code(s, 84, 1, "x = 5", "x = x + 1");
                            slot(s, "x", Integer.toString(5 + n), 120, 42, true);
                            s.text("+1", 120, 24 - 4 * s.at(s.loop(1)).go(0, 0.5), GREEN);
                        },
                        s -> {
                            int n = 250 + (int) (s.loop(6) / 0.5), v = Math.min(n, 260) & 255;
                            s.text("250 + 10", 76, 14, TEXT);
                            s.box(12, 46, 128, 8, DARK);
                            s.box(12, 46, 128 * v / 255.0, 8, n > 255 ? RED : LIVE);
                            s.text(Integer.toString(v), 76, 32, n > 255 ? RED : LIVE, 1.3);
                            s.line("0", 12, 64, MUTED, 0.8);
                            s.line("255", 124, 64, MUTED, 0.8);
                        },
                        s -> {
                            int n = (int) (s.loop(8) / 1.0);
                            code(s, 78, 0, "output 0 = x");
                            slot(s, "x", Integer.toString(n), 26, 50, true);
                            live(s, true, 42, 50, 102, 50);
                            slot(s, "OUT0", Integer.toString(n), 118, 50, true);
                        })
                .text("what").code("x = 5", "x = x + 1", "output 0 = x")
                .heading("h.names").text("names")
                .heading("h.numbers").text("numbers")
                .table("#value | #meaning", "65 | @num.dec", "0x41 | @num.hex", "0b1000001 | @num.bin", "'A' | @num.char")
                .heading("h.in").text("in").code("forever", "  output 0 = input 0", "  output 1 = input 1", "end")
                .heading("h.math").text("math")
                .table("@sign | #does", "a + b | @m.add", "a - b | @m.sub", "a * b | @m.mul", "a / b | @m.div", "a mod b | @m.mod")
                .board("board1", () -> wrenchBench("Sums", SUMS, "+", "-", "*"))
                .tried(() -> wrenchBench("Sums", SUMS, "+", "-", "*"), "+ - *", "A=20 B=7 ~2", "A=7 B=20 ~2", "A=250 B=10 ~2")
                .tried(() -> wrenchBench("Parts", PARTS, "/", "mod", ">"), "/ mod >", "A=20 B=7 ~2", "A=7 B=20 ~2", "A=9 B=0 ~2")
                .heading("h.compare").text("compare")
                .table("@sign | #does", "a == b | @c.eq", "a != b | @c.ne", "a < b | @c.lt", "a > b | @c.gt", "a <= b | @c.le", "a >= b | @c.ge", "a and b | @c.and", "a or b | @c.or", "not a | @c.not")
                .heading("h.first").text("first")
                .code("a = 2 + 3 * 4", "b = (2 + 3) * 4", "output 0 = a", "output 1 = b")
                .note("wrong");
    }

    private static final String RUNNING = """
            forever
              x = 1
              repeat 8 times
                output 0 = x
                wait 5 ticks
                x = x * 2
              end
            end
            """;

    private static Design running() {
        Draft d = draft("Running light", 1);
        Part mcu = wrench(d.add("mcu", 4, 12), RUNNING), bits = d.add("split8", 18, 8);
        d.wire(mcu, "OUT0", bits, "D");
        for (int i = 0; i < 8; i++) {
            d.wire(bits, "" + i, d.add("led", 32, 8 + i * 2).param(i % 6), "A");
        }
        return d.design;
    }

    private static Topic flow() {
        return Topic.of("wr_flow", "mcu")
                .scene("scene",
                        s -> {
                            int v = (int) (50 - 45 * Math.sin(s.t));
                            boolean low = v < 30;
                            code(s, 88, low ? 1 : 3, "if x < 30", "  output 0 = 1", "else", "  output 0 = 0", "end");
                            slot(s, "x", Integer.toString(v), 120, 20, low);
                            s.pic(low ? "lamp_on" : "lamp", 120, 56, 1, 0);
                        },
                        s -> {
                            double t = s.loop(2);
                            code(s, 88, new int[]{1, 2, 3, 4}[(int) (t / 0.5)], "forever", "  output 0 = 1", "  wait 5 ticks", "  output 0 = 0", "  wait 5 ticks", "end");
                            s.pic(t < 1 ? "lamp_on" : "lamp", 122, 34, 1, 0);
                            s.text((int) (s.t / 2) + 1 + "x", 122, 64, LIVE);
                        },
                        s -> {
                            double t = s.loop(6);
                            int n = (int) (t / 1.4);
                            boolean over = n >= 3;
                            code(s, 88, over ? 3 : 1, "repeat 3 times", "  print \"*\"", "end", "print \"OK\"");
                            s.pic("screen", 122, 42, 1, 0);
                            s.text("***".substring(0, Math.min(3, n + 1)) + (over ? "OK" : ""), 122, 42, GREEN);
                        },
                        s -> {
                            int i = Math.min(5, (int) (s.loop(6) / 0.9) + 1);
                            code(s, 88, 1, "for i = 1 to 5", "  output 0 = i", "  wait 1 second", "end");
                            slot(s, "i", Integer.toString(i), 122, 24, true);
                            s.bar(102, 56, 40, 6, i / 5.0, LIVE);
                        },
                        s -> {
                            double t = s.loop(5);
                            int n = Math.min(4, (int) (t / 0.8));
                            boolean out = n == 4;
                            code(s, 88, out ? 6 : 1, "forever", "  n = n + 1", "  if n == 4", "    break", "  end", "end", "print n");
                            slot(s, "n", Integer.toString(n), 122, 24, true);
                            if (out) {
                                s.pic("arrow", 122, 56, 1.2, 0);
                            }
                        })
                .text("what")
                .heading("h.if").text("if").code("x = input 0", "if x < 20", "  output 0 = 1", "else if x < 50", "  output 0 = 2", "else", "  output 0 = 3", "end")
                .heading("h.forever").text("forever")
                .heading("h.while").text("while").code("x = 1", "while x < 100", "  x = x * 2", "end", "output 0 = x")
                .heading("h.repeat").text("repeat").code(rows(RUNNING))
                .board("board", AdvancedComputer::running)
                .heading("h.for").text("for").code("for i = 10 down to 0 step 2", "  output 0 = i", "  wait 1 second", "end")
                .text("for2")
                .heading("h.break").text("break").code("n = 0", "forever", "  n = n + 1", "  if n == 4", "    break", "  end", "end", "output 0 = n")
                .heading("h.wait").text("wait").code("output 0 = 1", "wait 2 seconds", "output 0 = 2", "wait 10 ticks", "output 0 = 3", "stop")
                .heading("h.stop").text("stop")
                .note("wrong");
    }

    private static final String TYPE = """
            forever
              k = key
              if k > 0
                print letter k
                output 0 = k
              end
              wait 1 tick
            end
            """;

    private static Design typing() {
        Draft d = draft("Typing", 1);
        Part kb = d.add("keyboard", 2, 6), strobe = d.add("merge8", 10, 12), mcu = wrench(d.add("mcu", 22, 6), TYPE);
        Part term = d.add("terminal", 38, 8), code = d.add("probe", 38, 4).label("K");
        d.wire(kb, "K", mcu, "IN0").wire(kb, "STB", strobe, "0").wire(strobe, "D", mcu, "IN1")
                .wire(mcu, "OUT0", code, "A").wire(mcu, "OUT2", term, "D").wire(mcu, "STB", term, "WR");
        return d.design;
    }

    private static Topic io() {
        return Topic.of("wr_io", "terminal")
                .scene("scene",
                        s -> {
                            String word = "N = 42";
                            int n = Math.min(word.length(), (int) (s.loop(4) / 0.3));
                            code(s, 84, 1, "n = 42", "print \"N = \", n");
                            s.pic("screen", 120, 42, 1.05, 0);
                            s.line(word.substring(0, n), 100, 38, GREEN, 0.9);
                        },
                        s -> {
                            boolean second = s.loop(4) > 1.2;
                            code(s, 84, 0, "print \"A\", line, \"B\"");
                            letters(s, 62, 24, second ? 11 : 1, "A", second ? "B" : "");
                        },
                        s -> {
                            double t = s.loop(2.4);
                            int k = (int) (s.t / 2.4) % 4;
                            String l = "KART".substring(k, k + 1);
                            s.pic("keyboard", 30, 60, 1, 0);
                            s.at(t).hand(24 + k * 4, 58, 0.7);
                            live(s, t > 0.8 && t < 1.3, 54, 60, 74, 60, 74, 40, 88, 40);
                            slot(s, "key", t > 0.8 && t < 1.3 ? Integer.toString(l.charAt(0)) : "0", 104, 40, t > 0.8 && t < 1.3);
                            s.text(t > 0.8 ? l : "", 134, 40, GREEN, 1.4);
                        },
                        s -> {
                            int n = (int) (s.t / 0.8);
                            int[] v = {93, 7, 201, 154, 38, 240};
                            code(s, 78, 0, "x = random");
                            slot(s, "x", Integer.toString(v[n % 6]), 116, 42, true);
                        })
                .text("what")
                .heading("h.print").text("print")
                .table("@sign | #does", "\"HI\" | @p.text", "n | @p.num", "line | @p.line", "letter n | @p.letter")
                .code("n = 42", "print \"N = \", n, line", "print letter 65, line", "print letter 12, \"NEW\"")
                .text("print2")
                .heading("h.wire").text("wire")
                .heading("h.key").text("key").code(rows(TYPE)).board("board", AdvancedComputer::typing)
                .text("key2")
                .heading("h.random").text("random").code("forever", "  dice = random mod 6 + 1", "  output 0 = dice", "  wait 1 second", "end")
                .text("random2")
                .example("reaction_game")
                .note("wrong");
    }

    private static final String DICE = """
            table lamps = 1, 3, 7, 15, 31, 63

            forever
              while input 0 == 0
                wait 1 tick
              end
              n = roll()
              output 1 = n
              output 0 = lamps[n - 1]
              wait 10 ticks
            end

            define roll
              return random mod 6 + 1
            end
            """;

    private static Design dice() {
        Draft d = draft("Dice", 1);
        Part press = d.add("button", 2, 6).label("GO"), wide = d.add("merge8", 8, 6), mcu = wrench(d.add("mcu", 19, 6), DICE);
        Part bits = d.add("split8", 32, 2), number = d.add("probe", 32, 22).label("n");
        d.wire(press, "Y", wide, "0").wire(wide, "D", mcu, "IN0").wire(mcu, "OUT0", bits, "D").wire(mcu, "OUT1", number, "A");
        for (int i = 0; i < 6; i++) {
            d.wire(bits, "" + i, d.add("led", 44, 2 + i * 2).param(i), "A");
        }
        return d.design;
    }

    private static Topic own() {
        return Topic.of("wr_own", "chip")
                .scene("scene",
                        s -> {
                            double t = s.loop(4);
                            boolean in = t > 1 && t < 3;
                            code(s, 84, in ? 4 + (int) (t - 1) : t < 1 ? 0 : 1, "beep", "wait 1 second", "", "define beep", "  output 0 = 1", "  output 0 = 0", "end");
                            s.pic(in && t < 2 ? "lamp_on" : "lamp", 122, 34, 1, 0);
                            s.pic("arrow", 122, 64, 1, in ? 90 : -90);
                        },
                        s -> {
                            double f = s.go(0.4, 0.8), b = s.go(1.8, 0.8);
                            s.text("n = add(2, 3)", 76, 12, TEXT, 0.9);
                            block(s, "add", 76, 46, 44, f == 1 && b < 1);
                            if (f < 1) {
                                s.text("2", mix(20, 50, f), 40, LIVE);
                                s.text("3", mix(20, 50, f), 54, LIVE);
                            }
                            if (b > 0) {
                                s.text("5", mix(98, 132, b), 46, GREEN, 1.3);
                            }
                        },
                        s -> {
                            int at = (int) (s.loop(5) / 1.0);
                            s.text("a[" + at + "] = " + at * 5, 76, 14, TEXT);
                            for (int i = 0; i < 5; i++) {
                                slot(s, "a[" + i + "]", i <= at ? Integer.toString(i * 5) : "0", 18 + i * 29, 48, i == at);
                            }
                        },
                        s -> {
                            int at = (int) (s.loop(4) / 1.0);
                            int[] v = {5, 20, 72, 73};
                            s.text("table t = 5, 20, \"HI\"", 76, 14, TEXT, 0.9);
                            for (int i = 0; i < 4; i++) {
                                slot(s, "t[" + i + "]", Integer.toString(v[i]), 28 + i * 32, 44, i == at);
                            }
                            s.text(Integer.toString(v[at]), 28 + at * 32, 68, GREEN);
                        })
                .text("what")
                .heading("h.define").text("define").code("forever", "  blink 5", "  blink 20", "end", "", "define blink long", "  output 0 = 1", "  wait long ticks", "  output 0 = 0", "  wait long ticks", "end")
                .heading("h.return").text("return").code("output 0 = bigger(7, 12)", "", "define bigger a, b", "  if a > b", "    return a", "  end", "  return b", "end")
                .text("shared")
                .heading("h.list").text("list").code("list a 8", "for i = 0 to 7", "  a[i] = i * i", "end", "output 0 = a[5]")
                .text("list2")
                .heading("h.table").text("table")
                .heading("h.dice").text("dice").code(rows(DICE)).board("board", AdvancedComputer::dice)
                .example("password_door")
                .note("wrong");
    }

    /** A library, and a program that uses it. */
    static final String LIBRARY = """
            # Counts and limits
            top = 100
            define more x
              if x < top
                return x + 1
              end
              return top
            end""";
    static final String IMPORTING = """
            import "counter"
            n = 99
            forever
              n = counter.more(n)
              output 0 = n
              wait 1 second
            end""";

    private static Topic libraries() {
        return Topic.of("wr_libraries", "chip")
                .scene("scene",
                        s -> {
                            double f = s.go(0.8, 0.8);
                            block(s, "counter", 38, 40, 56, f == 1);
                            s.text("define more x", 76, 12, TEXT, 0.9);
                            s.pic("arrow", 76, 40, 1, 0);
                            s.text("counter.more", 114, 40, f == 1 ? GREEN : LIVE, 0.8);
                        },
                        s -> {
                            double f = s.go(0.6, 0.9);
                            block(s, "GitHub", 34, 40, 48, true);
                            block(s, "RPM", 118, 40, 48, f == 1);
                            s.text("rpm bolt xserio/math", 76, 12, TEXT, 0.9);
                            if (f < 1) {
                                s.pic("chip", mix(34, 118, f), 64, 1, 0);
                            } else {
                                s.pic("check", 118, 66, 1, 0);
                            }
                        })
                .text("what")
                .heading("h.make").text("make").code(rows(LIBRARY))
                .heading("h.use").text("use").code(rows(IMPORTING))
                .text("rules")
                .heading("h.rpm").text("rpm")
                .table("@code | #meaning", "rpm search math | @c.search", "rpm bolt xserio/math | @c.bolt", "rpm bolt xserio/math 1.0 | @c.fixed",
                        "rpm unbolt xserio/math | @c.unbolt", "rpm update | @c.update", "rpm list | @c.list", "rpm save counter | @c.save")
                .heading("h.version").text("version").code("import \"xserio/math\" 1.0 as m", "x = m.root(200)", "output 0 = x")
                .note("wrong");
    }

    private static Topic errors() {
        return Topic.of("wr_errors", "mcu")
                .scene("scene",
                        s -> {
                            code(s, 144, -1, "forever", "  prnt \"HI\"", "end");
                            s.box(4, 16, 144, 10, 0x55D9483B);
                            s.pic("cross", 128, 60, 1 + 0.1 * Math.sin(s.t * 5), 0);
                            s.text("2", 108, 60, RED, 1.4);
                        },
                        s -> {
                            double f = s.go(0.6, 0.6);
                            code(s, 144, 1, "forever", f < 0.5 ? "  prnt \"HI\"" : "  print \"HI\"", "end");
                            s.pic("check", 128, 60, f, 0);
                        })
                .text("what")
                .heading("limits").table("#value | #meaning", "0..255 | @l.num", "1920 | @l.steps", "256 | @l.names", "256 | @l.text", "255 | @l.list", "15 | @l.calls", "31 | @l.nest", "24000 | @l.size")
                .heading("messages").table("@code | @why", "x = -1 | @e.negative", "x = 300 | @e.range", "x = y | @e.name", "output 3 = 1 | @e.port", "wait 5 | @e.unit", "a[3] = 1 | @e.index",
                        "x = \"A\" | @e.text", "forever | @e.end", "end | @e.extra", "key = 1 | @e.reserved")
                .heading("h.words").text("words")
                .code("# if then else end while do", "# forever repeat time times", "# wait tick ticks second", "# seconds print letter line", "# stop define output power", "# on off input key random", "# volts battery watts and", "# or not mod")
                .text("words2")
                .note("wrong");
    }

    // ---- assembly

    private static final String FLAGS = """
            loop: in   r0, 0
                  in   r1, 1
                  mov  r2, 0
                  mov  r3, 0
                  cmp  r0, r1
                  jne  one
                  mov  r2, 1
            one:  jae  two
                  mov  r3, 1
            two:  out  0, r2
                  out  1, r3
                  jmp  loop
            """;

    private static Topic base() {
        return Topic.of("asm_base", "chip")
                .scene("scene",
                        s -> {
                            int row = (int) (s.loop(4.5) / 1.5);
                            code(s, 70, row, "mov r0, 5", "mov r1, 3", "add r0, r1");
                            slot(s, "r0", s.t < 4.5 && row < 2 ? "5" : row == 2 ? "8" : "5", 96, 42, row != 1);
                            slot(s, "r1", s.t < 1.5 ? "0" : "3", 130, 42, row == 1);
                        },
                        s -> {
                            double t = s.loop(4), out = s.at(t).go(0.3, 0.8), in = s.at(t).go(2.2, 0.8);
                            s.text(t < 2 ? "st [9], r0" : "ld r1, [9]", 76, 12, LIVE, 0.9);
                            slot(s, "r0", "42", 24, 48, t < 2);
                            slot(s, "[9]", out == 1 ? "42" : "0", 76, 48, out == 1);
                            slot(s, "r1", in == 1 ? "42" : "0", 128, 48, in == 1);
                            if (out > 0 && out < 1) {
                                s.text("42", mix(24, 76, out), 30, LIVE);
                            }
                            if (in > 0 && in < 1) {
                                s.text("42", mix(76, 128, in), 30, LIVE);
                            }
                        },
                        s -> {
                            int k = (int) (s.loop(6) / 2), b = new int[]{3, 5, 9}[k];
                            s.text("cmp r0, r1", 76, 12, TEXT, 0.9);
                            slot(s, "r0", "5", 24, 48, false);
                            slot(s, "r1", Integer.toString(b), 58, 48, true);
                            lamp(s, "Z", b == 5, 92, 42);
                            lamp(s, "C", b == 9, 92, 58);
                            s.text(b < 5 ? "5 > 3" : b == 5 ? "5 = 5" : "5 < 9", 130, 49, LIVE, 0.9);
                        })
                .text("what")
                .heading("h.write").text("write")
                .table("@sign | #does", "; | @w.note", "loop: | @w.label", ".const N 5 | @w.const", ".data | @w.data", "0xFF | @w.hex", "0b101 | @w.bin", "'A' | @w.char", "-1 | @w.neg")
                .heading("h.registers").text("registers")
                .heading("memory").table("@place | #meaning", "r0 - r7 | @mem.reg", "[0] - [255] | @mem.ram", "0 - 2047 | @mem.rom", "0xF00 | @mem.data", "PC | @mem.pc", "Z, C | @mem.flags")
                .text("ram")
                .heading("h.flags").text("flags").code(rows(FLAGS))
                .board("board", () -> assemblyBench("Flags", FLAGS, "Z", "C"))
                .tried(() -> assemblyBench("Flags", FLAGS, "Z", "C"), "Z C", "A=5 B=3 ~2", "A=5 B=5 ~2", "A=5 B=9 ~2")
                .heading("h.ports").text("ports")
                .note("wrong");
    }

    private static Topic ops() {
        return Topic.of("asm_ops", "math")
                .scene("scene",
                        s -> {
                            double f = s.at(s.loop(3)).go(0.5, 0.8);
                            s.text("mov r0, r1", 76, 12, LIVE, 0.9);
                            slot(s, "r0", f == 1 ? "9" : "2", 44, 48, f == 1);
                            slot(s, "r1", "9", 108, 48, false);
                            if (f > 0 && f < 1) {
                                s.text("9", mix(108, 44, f), 30, LIVE);
                            }
                        },
                        s -> {
                            boolean after = s.loop(3) > 1.2;
                            s.text("shl r0", 76, 12, LIVE, 0.9);
                            Draw.bits(s, after ? 74 : 37, 76, 40);
                            s.text(after ? "74" : "37", 76, 68, LIVE);
                        },
                        s -> {
                            int k = (int) (s.loop(4.5) / 1.5);
                            s.text(new String[]{"r0 = 0x5A", "and r0, 0x0F", "r0 = 0x0A"}[k], 76, 12, LIVE, 0.9);
                            Draw.bits(s, new int[]{0x5A, 0x0F, 0x0A}[k], 76, 40);
                            s.text(new String[]{"90", "15", "10"}[k], 76, 68, TEXT);
                        },
                        s -> {
                            int n = (int) (s.loop(6) / 1.0);
                            boolean over = n > 3;
                            s.text("inc r0", 76, 12, LIVE, 0.9);
                            slot(s, "r0", Integer.toString(252 + n & 255), 54, 48, true);
                            lamp(s, "Z", n == 4, 86, 42);
                            lamp(s, "C", n == 4, 86, 58);
                            s.text(over ? "255 + 1 = 0" : "", 116, 28, RED, 0.7);
                        })
                .text("what")
                .heading("move").table("@code | #does", "mov r, 5 | @o.movi", "mov r, s | @o.mov", "ld r, [9] | @o.ld", "ld r, [s] | @o.ldx", "st [9], r | @o.st", "st [s], r | @o.stx", "lpm r, [s] | @o.lpm")
                .heading("h.math").text("math").table("@code | #does", "add r, 5 | @o.add", "adc r, s | @o.adc", "sub r, 5 | @o.sub", "cmp r, 5 | @o.cmp", "mul r, s | @o.mul", "div r, s | @o.div", "mod r, s | @o.mod", "inc r | @o.inc", "dec r | @o.dec")
                .heading("bits").table("@code | #does", "and r, 5 | @o.and", "or r, 5 | @o.or", "xor r, 5 | @o.xor", "not r | @o.not", "shl r | @o.shl", "shr r | @o.shr")
                .heading("jump").table("@code | #does", "jmp x | @o.jmp", "jz x, je x | @o.jz", "jnz x, jne x | @o.jnz", "jc x, jb x | @o.jc", "jnc x, jae x | @o.jnc", "call x | @o.call", "ret | @o.ret")
                .heading("world").table("@code | #does", "in r, 0 | @o.in", "out 0, r | @o.out", "putc r | @o.putc", "getc r | @o.getc", "wait 20 | @o.wait", "rnd r | @o.rnd", "nop | @o.nop", "hlt | @o.hlt", "pwrv r | @o.pwrv", "pwrl r | @o.pwrl", "pwro r | @o.pwro", "pact r | @o.pact")
                .heading("h.wide").text("wide").code("mov r0, 200", "mov r1, 0", "mov r2, 100", "mov r3, 0", "add r0, r2   ; 44, C=1", "adc r1, r3   ; 1", "out 0, r0", "out 1, r1", "hlt")
                .note("wrong");
    }

    private static final String HELLO = """
            start: mov  r7, msg
                   call print
                   hlt

            print: lpm  r6, [r7]
                   cmp  r6, 0
                   jz   done
                   putc r6
                   inc  r7
                   jmp  print
            done:  ret

            msg:   .data "HELLO", 0
            """;

    private static Design hello() {
        Draft d = draft("Text", 0);
        Part mcu = assembly(d.add("mcu", 5, 6), HELLO), term = d.add("terminal", 20, 8);
        d.wire(mcu, "OUT2", term, "D").wire(mcu, "STB", term, "WR");
        return d.design;
    }

    private static Topic jumps() {
        return Topic.of("asm_jump", "chip")
                .scene("scene",
                        s -> {
                            int row = (int) (s.loop(3.2) / 0.8);
                            code(s, 84, row, "loop: inc r0", "  out 0, r0", "  wait 20", "  jmp loop");
                            s.pic("arrow", 120, 42, 1.2, row == 3 ? -90 : 90);
                        },
                        s -> {
                            int n = (int) (s.loop(5) / 1.0), left = Math.max(0, 3 - n);
                            code(s, 84, left > 0 ? 2 : 3, "mov r0, 3", "loop: dec r0", "  jnz loop", "hlt");
                            slot(s, "r0", Integer.toString(left), 120, 26, true);
                            lamp(s, "Z", left == 0, 110, 58);
                        },
                        s -> {
                            double t = s.loop(4);
                            boolean in = t > 1 && t < 3;
                            code(s, 74, t < 1 ? 0 : in ? 3 + (int) (t - 1) : 1, "call beep", "hlt", "", "beep: out 0, r1", "  ret");
                            s.box(96, 14, 36, 54, FACE);
                            for (int i = 0; i < 4; i++) {
                                s.box(98, 16 + i * 13, 32, 11, WELL);
                            }
                            if (in) {
                                s.text("1", 114, 61, LIVE);
                            }
                        },
                        s -> {
                            String word = "HELLO";
                            int n = (int) (s.loop(6) / 0.9);
                            for (int i = 0; i < 6; i++) {
                                slot(s, Integer.toString(i), i < 5 ? word.substring(i, i + 1) : "0", 16 + i * 24, 24, i == n);
                            }
                            s.pic("arrow", 16 + Math.min(n, 5) * 24, 44, 0.6, -90);
                            s.pic("screen", 76, 66, 0.75, 0);
                            s.text(word.substring(0, Math.min(5, n + 1)), 76, 65, GREEN, 0.9);
                        })
                .text("what")
                .heading("h.jump").text("jump").code("        mov  r0, 3", "loop:   out  0, r0", "        wait 20", "        dec  r0", "        jnz  loop", "        out  0, r0", "        hlt")
                .heading("h.compare").text("compare")
                .table("@after | #meaning", "je x | @j.e", "jne x | @j.ne", "jb x | @j.b", "jae x | @j.ae")
                .text("above").code("loop:   in   r0, 0", "        mov  r1, 90", "        mov  r2, 0", "        cmp  r1, r0", "        jae  low", "        mov  r2, 1", "low:    out  0, r2", "        jmp  loop")
                .heading("h.call").text("call").text("stack")
                .heading("h.data").text("data").code(rows(HELLO))
                .table("@code | #does", "mov r7, msg | @h.1", "call print | @h.2", "lpm r6, [r7] | @h.3", "cmp r6, 0 | @h.4", "jz done | @h.5", "putc r6 | @h.6", "inc r7 | @h.7", "jmp print | @h.8", "ret | @h.9", ".data | @h.10")
                .board("board", AdvancedComputer::hello)
                .heading("h.table").text("table").code("loop:   in   r0, 0", "        and  r0, 3", "        lpm  r1, [r0]", "        out  0, r1", "        jmp  loop", "", "        .data 0, 10, 50, 200")
                .heading("h.interrupt").text("interrupt")
                .note("wrong");
    }

    private static Topic hex() {
        return Topic.of("mcu_hex", "hex")
                .scene("scene",
                        s -> {
                            int n = (int) (s.t * 3) % 256;
                            Draw.bits(s, n, 76, 24);
                            s.text(String.format("%X", n >> 4), 44, 60, LIVE, 1.6);
                            s.text(String.format("%X", n & 15), 108, 60, LIVE, 1.6);
                            s.wire(MUTED, 14, 45, 74, 45);
                            s.wire(MUTED, 78, 45, 138, 45);
                            s.text(Integer.toString(n), 76, 60, TEXT, 0.8);
                        },
                        s -> {
                            double f = s.go(0.6, 0.8);
                            s.text("mov r1, 5", 76, 12, TEXT);
                            slot(s, "", "11", 76 - 15 - 15 * f, 48, true);
                            slot(s, "", "05", 76 + 15 + 15 * f, 48, true);
                            if (f == 1) {
                                s.text("mov, r1", 46, 68, MUTED, 0.8);
                                s.text("5", 106, 68, MUTED, 0.8);
                            }
                        })
                .text("what")
                .heading("h.digits").text("digits")
                .table("Hex | #value", "9 | 9", "A | 10", "F | 15", "10 | 16", "1E | 30", "80 | 128", "FF | 255")
                .heading("h.word").text("word").code("mov r1, 5   ; 11 05", "add r1, 1   ; 19 01", "out 0, r1   ; 79 00", "jmp 1       ; 88 01")
                .table("@number | #does", "0 | @w.sys", "1 | @w.alu", "2 - 8 | @w.imm", "9 - 13 | @w.mem", "14 - 16 | @w.io", "17 - 22 | @w.jump", "23 - 28 | @w.power")
                .heading("h.rom").text("rom")
                .table("@write | #does", "1E 10 90 F0 | @r.bytes", "1E1090F0 | @r.long", "\"HI\" | @r.text", "; | @r.note", "4096 | @r.most")
                .note("wrong");
    }

    private static Design twoSpeeds() {
        String program = "loop:   inc  r0\n        out  0, r0\n        jmp  loop\n";
        Draft d = draft("Two speeds", 0);
        for (int i = 0; i < 2; i++) {
            Part mcu = assembly(d.add("mcu", 7, 2 + i * 9), program).param(i == 0 ? 3 : 30);
            d.wire(mcu, "OUT0", d.add("probe", 20, 2 + i * 9).label(i == 0 ? "3" : "30"), "A");
        }
        return d.design;
    }

    private static Topic speed() {
        return Topic.of("mcu_speed", "clock")
                .scene("scene",
                        s -> {
                            double t = s.loop(2);
                            int left = 100 - (int) (100 * Math.min(1, t / 1.6));
                            s.text(Integer.toString(left), 76, 24, LIVE, 1.6);
                            s.bar(16, 42, 120, 10, left / 100.0, LIVE);
                            s.text("1 tick", 76, 66, MUTED, 0.9);
                        },
                        s -> {
                            double t = s.loop(4);
                            boolean sleep = t > 0.6 && t < 3.4;
                            code(s, 74, sleep ? 1 : t < 0.6 ? 0 : 2, "output 0 = 1", "wait 20 ticks", "output 0 = 0");
                            int left = sleep ? 20 - (int) ((t - 0.6) / 0.14) : 0;
                            slot(s, "wait", Integer.toString(Math.max(0, left)), 114, 26, sleep);
                            s.pic(sleep ? "lamp_on" : "lamp", 114, 58, 0.9, 0);
                        },
                        s -> {
                            for (int i = 0; i < 2; i++) {
                                int per = i == 0 ? 1 : 10, n = (int) (s.t * 2) * per % 256;
                                s.text(i == 0 ? "3" : "30", 24, 26 + i * 34, MUTED);
                                s.pic("mcu", 50, 26 + i * 34, 1.3, 0);
                                live(s, true, 64, 26 + i * 34, 100, 26 + i * 34);
                                s.text(Integer.toString(n), 122, 26 + i * 34, LIVE, 1.2);
                            }
                        })
                .text("what").text("what2")
                .heading("#setting").text("setting")
                .table("@set | @second", "1 | 20", "100 | 2 000", "1000 | 20 000", "2000 | 40 000")
                .board("board", AdvancedComputer::twoSpeeds)
                .tried(AdvancedComputer::twoSpeeds, "3 30", "~1", "~2", "~10")
                .heading("h.cost").text("cost").table("Wrench | @many", "x = 5 | 2", "x = x + 1 | 3", "output 0 = x | 2", "wait 1 tick | 1", "print \"A\" | 2", "if x < 5 | 3", "power on | 2")
                .heading("h.wait").text("wait").text("wait2")
                .heading("h.order").text("order")
                .heading("h.busy").text("busy")
                .note("wrong");
    }

    private static final String CHARGE = """
            forever
              if battery < 20
                power off
              end
              if battery > 60
                power on
              end
              output 0 = battery
              wait 1 second
            end
            """;

    private static Topic power() {
        return Topic.of("mcu_power", "speed_out")
                .scene("scene",
                        s -> {
                            boolean on = s.loop(3) > 1.5;
                            code(s, 64, on ? 0 : 1, "power on", "power off");
                            s.pic("board", 92, 42, 0.8, 0);
                            live(s, on, 111, 42, 124, 42);
                            s.pic(on ? "lamp_on" : "lamp", 134, 40, 0.8, 0);
                        },
                        s -> {
                            double v = (Math.sin(s.t) + 1) / 2;
                            s.pic("battery", 24, 42, 1.3, 0);
                            s.column(12, 30, 24, 29, v, GREEN);
                            live(s, true, 42, 42, 60, 42);
                            s.pic("board", 80, 42, 0.8, 0);
                            slot(s, "pwrl", Integer.toString((int) (v * 100)), 122, 42, true);
                        },
                        s -> {
                            int v = (int) (127.5 + 127 * Math.sin(s.t));
                            s.text("mov r0, " + v, 76, 14, TEXT, 0.9);
                            s.text("pact r0", 76, 26, LIVE, 0.9);
                            s.bar(20, 50, 112, 6, v / 255.0, LIVE);
                            s.box(18 + 112 * v / 255.0, 44, 5, 18, COPPER);
                            s.line("0", 20, 72, MUTED, 0.8);
                            s.line("255", 118, 72, MUTED, 0.8);
                        })
                .text("what")
                .heading("read").table("Wrench | ASM | #meaning", "volts | pwrv r | @r.volts", "battery | pwrl r | @r.level", "watts | pwro r | @r.watts")
                .text("read2")
                .heading("h.switch").text("switch")
                .table("@block | #does", "@b.bulb.n | @b.bulb", "@b.motor.n | @b.motor", "@b.machine.n | @b.machine", "@b.contactor.n | @b.contactor", "@b.battery.n | @b.battery", "@b.rheostat.n | @b.rheostat")
                .text("last")
                .heading("#example").text("example").code(rows(CHARGE))
                .heading("h.slider").text("slider").code("loop:   in   r0, 0", "        pact r0", "        wait 1", "        jmp  loop")
                .example("power_terminal")
                .note("wrong");
    }

    // ---- three programs

    private static final String TANK = """
            low = 30
            high = 80
            pump = 0
            forever
              level = input 0
              if level < low
                pump = 1
              end
              if level >= high
                pump = 0
              end
              output 0 = pump
              output 1 = level
              wait 5 ticks
            end
            """;

    private static Design tankBoard() {
        Draft d = draft("Tank", 0);
        Part level = d.add("dial", 2, 6).label("level").param(50), mcu = wrench(d.add("mcu", 9, 6), TANK);
        Part bits = d.add("split8", 19, 2), pump = d.add("led", 28, 2).param(2).label("pump"), out = d.add("rs_out", 28, 5), shown = d.add("probe", 28, 18).label("show");
        d.wire(level, "Y", mcu, "IN0").wire(mcu, "OUT0", bits, "D").wire(bits, "0", pump, "A").wire(bits, "0", out, "A").wire(mcu, "OUT1", shown, "A");
        return d.design;
    }

    private static Topic tank() {
        return Topic.of("prog_tank", "examples")
                .scene("scene",
                        s -> tankScene(s, 50 - 22 * s.go(0.2, 3), false),
                        s -> tankScene(s, 28 + 50 * s.go(0.2, 4), true),
                        s -> tankScene(s, 80 - 6 * s.go(0.2, 4), false))
                .text("what")
                .heading("program").code(rows(TANK))
                .heading("lines").table("@code | #does", "low = 30 | @t.1", "high = 80 | @t.2", "pump = 0 | @t.3", "forever | @t.4", "level = input 0 | @t.5", "if level < low | @t.6", "pump = 1 | @t.7", "level >= high | @t.8", "output 0 = pump | @t.9", "output 1 = level | @t.10", "wait 5 ticks | @t.11")
                .board("board", AdvancedComputer::tankBoard)
                .tried(AdvancedComputer::tankBoard, "pump show", "level=50 ~6", "level=20 ~6", "level=20 ~6 level=50 ~6", "level=20 ~6 level=85 ~6")
                .text("between")
                .heading("h.build").text("build")
                .example("tank_program")
                .note("wrong");
    }

    private static void tankScene(Stage s, double level, boolean pump) {
        s.pic("tank", 38, 42, 1.5, 0);
        s.column(22, 21, 32, 41, level / 100, BLUE);
        s.box(18, 62 - 41 * 0.8, 44, 1, RED);
        s.box(18, 62 - 41 * 0.3, 44, 1, RED);
        s.line("80", 66, 62 - 41 * 0.8, RED, 0.7);
        s.line("30", 66, 62 - 41 * 0.3, RED, 0.7);
        s.pic("gear", 114, 26, 1, pump ? s.t * 120 : 0);
        s.text("IN0 = " + (int) level, 114, 54, BLUE, 0.8);
        s.text("OUT0 = " + (pump ? 1 : 0), 114, 66, pump ? LIVE : MUTED, 0.8);
    }

    private static final String COUNTER = """
            .const ZERO '0'
                    mov  r7, 0
            loop:   mov  r0, 12
                    putc r0
                    mov  r0, r7
                    call number
                    wait 20
                    inc  r7
                    jmp  loop

            number: mov  r2, 100
            next:   mov  r1, r0
                    div  r1, r2
                    add  r1, ZERO
                    putc r1
                    mod  r0, r2
                    mov  r3, 10
                    div  r2, r3
                    jnz  next
                    ret
            """;

    private static Design counterBoard() {
        Draft d = draft("Counter", 0);
        Part mcu = assembly(d.add("mcu", 5, 6), COUNTER), term = d.add("terminal", 20, 8);
        d.wire(mcu, "OUT2", term, "D").wire(mcu, "STB", term, "WR");
        return d.design;
    }

    private static Topic counter() {
        return Topic.of("prog_counter", "terminal")
                .scene("scene",
                        s -> {
                            int n = (int) s.t % 256;
                            s.pic("mcu", 26, 42, 1.8, 0);
                            live(s, true, 44, 42, 74, 42);
                            s.pic("screen", 110, 42, 1.2, 0);
                            s.text(s.t % 1 < 0.12 ? "" : String.format("%03d", n), 110, 41, GREEN, 1.3);
                        },
                        s -> {
                            int k = (int) (s.loop(6) / 2);
                            int[] rest = {137, 37, 7}, by = {100, 10, 1}, digit = {1, 3, 7};
                            s.text(rest[k] + " / " + by[k], 40, 24, TEXT);
                            s.pic("arrow", 76, 24, 0.7, 0);
                            s.text(Integer.toString(digit[k]), 112, 24, LIVE, 1.4);
                            s.pic("screen", 76, 60, 1, 0);
                            s.text("137".substring(0, k + 1), 76, 59, GREEN);
                        },
                        s -> {
                            double f = s.at(s.loop(3)).go(0.5, 0.8);
                            slot(s, "r1", "3", 26, 42, false);
                            s.text("+ 48", 60, 42, TEXT);
                            slot(s, "r1", f == 1 ? "51" : "3", 94, 42, f == 1);
                            s.text(f == 1 ? "3" : "", 132, 42, GREEN, 1.6);
                        })
                .text("what")
                .heading("program").code(rows(COUNTER))
                .heading("lines").table("@code | #does", ".const ZERO | @c.1", "mov r7, 0 | @c.2", "mov r0, 12 | @c.3", "putc r0 | @c.4", "call number | @c.5", "wait 20 | @c.6", "inc r7 | @c.7", "jmp loop | @c.8")
                .heading("digits").table("@code | #does", "mov r2, 100 | @d.1", "div r1, r2 | @d.2", "add r1, ZERO | @d.3", "putc r1 | @d.4", "mod r0, r2 | @d.5", "div r2, r3 | @d.6", "jnz next | @d.7", "ret | @d.8")
                .board("board", AdvancedComputer::counterBoard)
                .heading("h.wrench").text("wrench").code("n = 0", "forever", "  print letter 12, n", "  wait 1 second", "  n = n + 1", "end")
                .example("hello")
                .note("wrong");
    }

    private static final String DOT = """
            x = 0
            right = 1
            forever
              output 0 = x
              output 1 = 32
              output 2 = 1
              wait 1 tick
              output 2 = 0

              if right == 1
                x = x + 1
              else
                x = x - 1
              end

              if x == 63
                right = 0
              end
              if x == 0
                right = 1
              end
            end
            """;

    private static Design dotBoard() {
        Draft d = draft("Dot", 0);
        Part mcu = wrench(d.add("mcu", 3, 6), DOT), split = d.add("split8", 13, 2), px = d.add("pixels", 24, 6);
        d.wire(mcu, "OUT0", px, "X").wire(mcu, "OUT1", px, "Y").wire(mcu, "OUT2", split, "D").wire(split, "0", px, "ON").wire(mcu, "STB", px, "WR");
        return d.design;
    }

    private static Topic dot() {
        return Topic.of("prog_dot", "pixels")
                .scene("scene",
                        s -> {
                            double t = s.loop(6.3);
                            int x = (int) (t * 20) % 126;
                            x = x > 63 ? 126 - x : x;
                            field(s, 44, 10);
                            s.box(44 + x, 42, 2, 2, LIVE);
                            s.text("X=" + x, 128, 30, LIVE, 0.8);
                            s.text("Y=32", 128, 46, MUTED, 0.8);
                        },
                        s -> {
                            int k = (int) (s.loop(4) / 1.0);
                            code(s, 80, k, "output 2 = 1", "wait 1 tick", "output 2 = 0", "x = x + 1");
                            s.box(96, 20, 44, 44, FACE);
                            for (int i = 0; i < 16; i++) {
                                s.box(98 + i % 4 * 10.5, 22 + i / 4 * 10.5, 9, 9, i == 5 && k < 2 ? LIVE : DARK);
                            }
                        },
                        s -> {
                            double t = s.loop(3);
                            Draw.block(s, "MCU", "mcu", 32, 42, 56, 60, "", "OUT0 OUT1 OUT2 STB");
                            Draw.block(s, null, "pixels", 122, 42, 44, 60, "X Y ON WR", "");
                            for (int i = 0; i < 4; i++) {
                                live(s, (int) (t / 0.75) == i, 61, 19.5 + i * 15, 99, 19.5 + i * 15);
                            }
                        })
                .text("what")
                .heading("program").code(rows(DOT))
                .heading("lines").table("@code | #does", "x = 0 | @d.1", "right = 1 | @d.2", "output 0 = x | @d.3", "output 1 = 32 | @d.4", "output 2 = 1 | @d.5", "wait 1 tick | @d.6", "output 2 = 0 | @d.7", "x = x + 1 | @d.8", "x = x - 1 | @d.9", "if x == 63 | @d.10", "if x == 0 | @d.11")
                .heading("h.wire").text("wire")
                .board("board", AdvancedComputer::dotBoard)
                .heading("h.more").text("more")
                .example("bouncing_dot")
                .note("wrong");
    }

    // ---- screens and keyboard

    private static Design romText() {
        Draft d = draft("Text from ROM", 1);
        Part clock = d.add("clock", 2, 6).param(5), not = d.add("not", 10, 16), count = d.add("counter8", 10, 4);
        Part rom = d.add("rom", 24, 4), split = d.add("split8", 20, 16), term = d.add("terminal", 40, 8);
        rom.text = "0C \"HELLO\"";
        rom.data = Assembler.hex(rom.text).code();
        d.wire(clock, "CLK", count, "CLK").wire(clock, "CLK", not, "A").wire(count, "Q", rom, "A").wire(count, "Q", split, "D")
                .wire(split, "4", count, "RST").wire(rom, "Q", term, "D").wire(not, "Y", term, "WR");
        return d.design;
    }

    private static Topic terminal() {
        return Topic.part("terminal", "terminal")
                .scene("scene",
                        s -> {
                            double t = s.loop(2);
                            int n = (int) (s.t / 2) % 5;
                            boolean wr = t > 0.8 && t < 1.4;
                            Draw.block(s, null, null, 48, 42, 32, 48, "D WR CLR", "", "HELLO".charAt(n), wr ? 1 : 0, 0);
                            letters(s, 66, 18, n + (t > 0.8 ? 1 : 0), "HELLO".substring(0, n + (t > 0.8 ? 1 : 0)));
                        },
                        s -> {
                            Draw.wave(s, "WR", 24, t -> t > 0 && t % 2 > 1 ? 1 : 0);
                            int n = (int) ((s.t + 1) / 2);
                            s.line("A".repeat(Math.min(12, n)), 36, 56, GREEN, 1);
                            s.text(Integer.toString(n), 20, 56, LIVE);
                        },
                        s -> {
                            double t = s.loop(4);
                            boolean clr = t > 2;
                            Draw.block(s, null, null, 48, 42, 32, 48, "D WR CLR", "", 0, 0, clr ? 1 : 0);
                            letters(s, 66, 18, clr ? 0 : 12, clr ? "" : "HELLO", clr ? "" : "42");
                        })
                .text("what")
                .heading("#pins").pins()
                .scene("cursor",
                        s -> {
                            boolean down = s.loop(3) > 1.4;
                            s.text("10", 28, 42, down ? LIVE : MUTED, 1.4);
                            letters(s, 60, 18, down ? 10 : 3, "ABC");
                        },
                        s -> {
                            int n = 3 - Math.min(2, (int) (s.loop(4) / 1.2));
                            s.text("8", 28, 42, LIVE, 1.4);
                            letters(s, 60, 18, n, "ABC".substring(0, n));
                        },
                        s -> {
                            boolean up = s.loop(4) > 1.6;
                            s.text(up ? "E" : "", 28, 42, LIVE, 1.4);
                            letters(s, 60, 18, up ? 31 : -1, up ? new String[]{"2", "3", "4", "E"} : new String[]{"1", "2", "3", "4"});
                        },
                        s -> {
                            boolean gone = s.loop(3) > 1.4;
                            s.text("12", 28, 42, gone ? LIVE : MUTED, 1.4);
                            letters(s, 60, 18, gone ? 0 : 12, gone ? "" : "ABC", gone ? "" : "DE");
                        })
                .heading("#how").text("how").text("how2")
                .heading("signs").table("D | #does", "0 | @c.0", "8 | @c.8", "10, 13 | @c.10", "12 | @c.12", "32 | @c.32", "33 - 126 | @c.33", "1 - 31 | @c.1", "192 - 255 | @c.192")
                .text("turkish")
                .heading("cursor").text("wrap").text("scroll")
                .practice()
                .heading("#use").text("use")
                .board("board", AdvancedComputer::romText).text("board2")
                .heading("h.world").text("world")
                .heading("#boards").example("typewriter").example("hello").example("computer")
                .note("wrong");
    }

    private static Topic pixels() {
        return Topic.part("pixels", "pixels")
                .scene("scene",
                        s -> {
                            double f = s.go(0.4, 1), v = s.go(1.6, 1);
                            field(s, 74, 10);
                            Draw.block(s, null, null, 45, 42, 26, 62, "X Y ON WR CLR", "", (int) (40 * f), (int) (20 * v), 1, 0, 0);
                            s.box(74 + 40 * f, 10, 1, 64, 0x66FFC24A);
                            s.box(74, 10 + 20 * v, 64, 1, 0x66FFC24A);
                        },
                        s -> {
                            boolean wr = s.loop(2.4) > 1;
                            field(s, 74, 10);
                            Draw.block(s, null, null, 45, 42, 26, 62, "X Y ON WR CLR", "", 40, 20, 1, wr ? 1 : 0, 0);
                            if (wr) {
                                s.box(113, 29, 3, 3, LIVE);
                            }
                        },
                        s -> {
                            boolean wr = s.loop(2.4) > 1.2;
                            field(s, 74, 10);
                            Draw.block(s, null, null, 45, 42, 26, 62, "X Y ON WR CLR", "", 40, 20, 0, wr ? 1 : 0, 0);
                            if (!wr) {
                                s.box(113, 29, 3, 3, LIVE);
                            }
                        },
                        s -> {
                            boolean clr = s.loop(3) > 1.5;
                            field(s, 74, 10);
                            Draw.block(s, null, null, 45, 42, 26, 62, "X Y ON WR CLR", "", 0, 0, 1, 0, clr ? 1 : 0);
                            for (int i = 0; i < 20 && !clr; i++) {
                                s.box(80 + i * 2.6, 42 - 18 * Math.sin(i / 3.0), 2, 2, LIVE);
                            }
                        })
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .heading("h.where").text("where")
                .table("X, Y | @place", "0, 0 | @w.tl", "63, 0 | @w.tr", "0, 63 | @w.bl", "63, 63 | @w.br", "32, 32 | @w.mid", "64, 0 | @w.over", "200, 0 | @w.far")
                .practice()
                .scene("line",
                        s -> line(s, 1, 0),
                        s -> line(s, 0, 1),
                        s -> line(s, 1, 1),
                        s -> {
                            int n = (int) (s.loop(7) * 600);
                            field(s, 44, 10);
                            s.box(44, 10, 64, Math.min(64, n / 64), LIVE);
                            if (n / 64 < 64) {
                                s.box(44, 10 + n / 64, n % 64, 1, LIVE);
                            }
                            s.text("4096", 128, 42, MUTED, 0.8);
                        })
                .heading("h.lines").text("lines")
                .table("X | Y | @drawn", "@q | 10 | @d.flat", "10 | @q | @d.up", "@q | @q | @d.slope", "@q | @nq | @d.back")
                .board("board", AdvancedComputer::diagonalBoard).text("board2")
                .heading("h.wrench").text("wrench").code("for x = 10 to 50", "  output 0 = x", "  output 1 = 10", "  output 2 = 1", "  output 1 = 50", "  output 2 = 1", "end", "for y = 10 to 50", "  output 1 = y", "  output 0 = 10", "  output 2 = 1", "  output 0 = 50", "  output 2 = 1", "end")
                .heading("h.world").text("world")
                .heading("#boards").example("bouncing_dot").example("pong")
                .note("wrong");
    }

    private static void line(Stage s, int dx, int dy) {
        int n = Math.min(63, (int) (s.loop(4.5) * 18));
        field(s, 74, 10);
        slot(s, "X", Integer.toString(dx == 0 ? 10 : n), 24, 42, dx == 1);
        slot(s, "Y", Integer.toString(dy == 0 ? 10 : n), 56, 42, dy == 1);
        for (int i = 0; i <= n; i++) {
            s.box(74 + (dx == 0 ? 10 : i), 10 + (dy == 0 ? 10 : i), 1.5, 1.5, LIVE);
        }
    }

    /** Draws a slope and wipes it again: bit 6 of the counter decides which. */
    private static Design diagonalBoard() {
        Draft d = draft("Diagonal", 1);
        Part clock = d.add("clock", 2, 6).param(1), edge = d.add("not", 10, 24), count = d.add("counter8", 10, 4);
        Part split = d.add("split8", 24, 14), flip = d.add("not", 34, 18), px = d.add("pixels", 44, 6);
        d.wire(clock, "CLK", count, "CLK").wire(clock, "CLK", edge, "A").wire(count, "Q", px, "X").wire(count, "Q", px, "Y")
                .wire(count, "Q", split, "D").wire(split, "6", flip, "A").wire(flip, "Y", px, "ON").wire(edge, "Y", px, "WR");
        return d.design;
    }

    private static Design letterKey() {
        Draft d = draft("Letter key", 1);
        Part kb = d.add("keyboard", 2, 6), code = d.add("const8", 2, 14).param('A'), same = d.add("cmp8", 12, 8), both = d.add("and", 24, 14);
        Part flip = d.add("toggle", 32, 14), lamp = d.add("led", 42, 14).param(1).label("Y");
        d.wire(kb, "K", same, "A").wire(code, "Y", same, "B").wire(same, "=", both, "A").wire(kb, "STB", both, "B").wire(both, "Y", flip, "T").wire(flip, "Q", lamp, "A");
        return d.design;
    }

    private static Topic keyboard() {
        return Topic.part("keyboard", "keyboard")
                .scene("scene",
                        s -> {
                            double t = s.loop(2.6);
                            int k = (int) (s.t / 2.6) % 3;
                            boolean hit = t > 0.8;
                            s.pic("keyboard", 30, 48, 1.1, 0);
                            s.at(t).hand(22 + k * 8, 46, 0.7);
                            int code = "KLM".charAt(k);
                            Draw.block(s, null, null, 90, 42, 34, 40, "", "K STB", hit ? code : k == 0 ? 0 : code - 1, t > 0.8 && t < 1.1 ? 1 : 0);
                            s.text("KLM".substring(k, k + 1), 90, 14, hit ? LIVE : DIM, 1.2);
                        },
                        s -> {
                            Draw.wave(s, "K", 22, t -> t < 1 ? 0 : t % 4 >= 1 && t % 4 < 3 ? 0.4 : 0.9);
                            Draw.wave(s, "STB", 56, t -> t > 0 && (t % 2 > 1 && t % 2 < 1.5) ? 1 : 0);
                        },
                        s -> {
                            double t = s.loop(4);
                            int gone = Math.min(4, (int) (t / 0.9));
                            for (int i = gone; i < 4; i++) {
                                double x = 62 - (i - gone) * 16;
                                s.pic("key", x, 42, 1.1, 0);
                                s.text("KART".substring(i, i + 1), x, 41, DARK, 0.8);
                            }
                            s.pic("arrow", 80, 42, 0.8, 0);
                            block(s, "K", 108, 42, 24, true);
                            s.text(gone == 0 ? "-" : Integer.toString("KART".charAt(gone - 1)), 136, 42, LIVE);
                        })
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .heading("h.queue").text("queue").table("@tick | K | STB | #meaning", "1 | 72 | 1 | @q.1", "2 | 72 | 0 | @q.2", "3 | 73 | 1 | @q.3", "4 | 73 | 0 | @q.4")
                .text("queue2")
                .heading("h.codes").text("codes")
                .table("K | @key", "8 | @k.8", "9 | Tab", "10 | Enter", "32 | @k.32", "33 - 47 | @k.33", "48 - 57 | 0 - 9", "58 - 64 | : ; < = > ? @", "65 - 90 | A - Z", "91 - 96 | [ \\ ] ^ _ `", "97 - 122 | a - z", "123 - 126 | @k.123")
                .text("codes2")
                .table("K | A - Z", "65 - 71 | A B C D E F G", "72 - 78 | H I J K L M N", "79 - 85 | O P Q R S T U", "86 - 90 | V W X Y Z")
                .practice()
                .heading("#use").text("use")
                .board("board", AdvancedComputer::letterKey)
                .heading("h.mcu").text("mcu")
                .heading("h.world").text("world")
                .heading("#boards").example("typewriter").example("password_door").example("reaction_game")
                .note("wrong");
    }

    // ---- control unit

    private static void controls(Stage s, double x, int alu, String on) {
        String[] names = {"ALU", "RWE", "MWE", "PCLD", "IMM", "OUT", "HLT"};
        s.box(x, 7, 12, 9, DARK);
        s.text(Integer.toString(alu), x + 6, 12, LIVE, 0.75);
        s.line("ALU", x + 16, 12, TEXT, 0.7);
        for (int i = 1; i < names.length; i++) {
            lamp(s, names[i], on.contains(names[i]), x + 2, 12 + i * 10.5);
        }
    }

    private static Consumer<Stage> decode(String op, int alu, String on) {
        return s -> {
            double f = s.go(0.4, 0.7);
            block(s, op, 24, 42, 28, f == 0);
            if (f > 0.4) {
                s.text(op.substring(0, 1), 52, mix(42, 26, f), LIVE, 1.3);
                s.text(op.substring(1), 52, mix(42, 58, f), LIVE, 1.3);
            }
            if (f == 1) {
                live(s, true, 60, 26, 74, 26);
                live(s, true, 60, 58, 74, 58);
            }
            s.box(74, 14, 14, 56, FACE);
            s.text("CU", 81, 42, TEXT, 0.7);
            controls(s, 100, f == 1 ? alu : 0, f == 1 ? on : "");
        };
    }

    private static final String WALK = "1E 23 30 90 40";

    /** A counter leads through a small ROM; every press of CLK shows the next order. */
    private static Design walk() {
        Draft d = draft("Orders by hand", 1);
        Part press = d.add("button", 2, 8).label("CLK").param(2), count = d.add("counter8", 9, 4), rom = d.add("rom", 20, 4), op = d.add("hex", 30, 2).label("OP");
        Part unit = d.add("control_unit", 32, 10), pc = d.add("probe", 20, 12).label("PC");
        rom.text = WALK;
        rom.data = Assembler.hex(WALK).code();
        d.tag(unit, "PCLD", "jump").tag(count, "LD", "jump");
        d.wire(press, "Y", count, "CLK").wire(count, "Q", rom, "A").wire(count, "Q", pc, "A").wire(rom, "Q", op, "A").wire(rom, "Q", unit, "OP");
        String[] names = {"RWE", "MWE", "PCLD", "IMM", "OUT"};
        for (int i = 0; i < names.length; i++) {
            d.wire(unit, names[i], d.add("led", 48, 12 + i * 3).param(i).label(names[i]), "A");
        }
        return d.design;
    }

    private static Topic controlUnit() {
        return Topic.part("control_unit", "chip")
                .scene("scene", decode("1E", 14, "RWE IMM"), decode("30", 0, "MWE"),
                        s -> {
                            boolean z = s.loop(4) > 2;
                            block(s, "50", 24, 26, 28, true);
                            lamp(s, "Z", z, 14, 58);
                            s.box(60, 14, 22, 56, FACE);
                            s.text("CU", 71, 42, TEXT, 0.7);
                            live(s, true, 38, 26, 60, 26);
                            live(s, z, 38, 58, 60, 58);
                            controls(s, 100, 0, z ? "PCLD" : "");
                        },
                        s -> {
                            boolean clk = s.loop(4) > 1.6;
                            block(s, "F0", 24, 26, 28, true);
                            lamp(s, "CLK", clk, 10, 58);
                            s.box(60, 14, 22, 56, FACE);
                            s.text("CU", 71, 42, TEXT, 0.7);
                            controls(s, 100, 0, clk ? "HLT" : "");
                        })
                .text("what").text("what2")
                .heading("#pins").pins()
                .heading("#how").text("how").text("how2")
                .heading("codes").table("OP | @lines | #meaning", "0x | - | @k.0", "1x | RWE IMM | @k.1", "2x | RWE | @k.2", "3x | MWE | @k.3", "4x | PCLD | @k.4", "5x | PCLD, Z | @k.5", "6x | PCLD, C | @k.6", "7x | PCLD, N | @k.7", "8x | PCLD, V | @k.8", "9x | OUT | @k.9", "Ax - Ex | - | @k.a", "Fx | HLT | @k.f")
                .text("codes2")
                .heading("#table").tried("ALU RWE IMM MWE", "OP=16 F=0", "OP=30 F=0", "OP=35 F=0", "OP=48 F=0")
                .tried("PCLD OUT", "OP=64 F=0", "OP=80 F=0", "OP=80 F=1", "OP=96 F=2", "OP=112 F=4", "OP=128 F=8", "OP=144 F=0")
                .tried("HLT OUT", "OP=240", "OP=240 CLK!", "OP=240 CLK! OP=144", "OP=240 CLK! ~20 RST! OP=144")
                .heading("h.low").text("low").table("x | ALU | #does", "0 | ADD | A + B", "1 | ADC | A + B + CI", "2 | SUB | A - B", "3 | SBC | A - B - CI", "4 | AND | A AND B", "5 | OR | A OR B", "6 | XOR | A XOR B", "7 | NOT | NOT A",
                        "8 | SHL | @a.shl", "9 | SHR | @a.shr", "A | SAR | @a.sar", "B | ROL | @a.rol", "C | INC | A + 1", "D | DEC | A - 1", "E | B | @a.pass", "F | CMP | @a.cmp")
                .practice()
                .heading("#use").text("use").code(WALK).board("board", AdvancedComputer::walk).text("walk")
                .heading("#boards").example("modular_cpu")
                .note("wrong");
    }

    /** The parts of the ready processor; {@code lit} are the busy ones. */
    private static void machine(Stage s, String lit, String pc, String op, String arg, String r0, String y) {
        String[] names = {"PC", "ROM", "CU", "R0", "ALU"};
        double[] x = {18, 58, 120, 34, 94}, py = {18, 18, 18, 62, 62}, w = {28, 32, 30, 34, 34};
        boolean fetch = lit.contains("PC"), order = lit.contains("CU"), work = lit.contains("ALU"), back = lit.contains("<");
        live(s, fetch, 32, 18, 42, 18);
        live(s, order, 74, 18, 105, 18);
        live(s, work, 51, 58, 77, 58);
        live(s, order || work, 120, 27, 120, 40, 94, 40, 94, 53);
        live(s, back, 94, 71, 94, 77, 34, 77, 34, 71);
        for (int i = 0; i < names.length; i++) {
            block(s, names[i], x[i], py[i], w[i], lit.contains(names[i]));
        }
        s.text(pc, 18, 33, LIVE, 0.8);
        s.text(op + " " + arg, 58, 33, LIVE, 0.8);
        s.text(r0, 34, 47, LIVE, 0.8);
        s.text(y, 126, 62, LIVE, 0.9);
    }

    private static final String LOOP_OP = "1E 90 12 50 40 F0", LOOP_ARG = "03 00 01 05 01 00";

    private static Topic cpuBoard() {
        return Topic.of("cu_cpu", "chip")
                .scene("scene",
                        s -> machine(s, "PC ROM", "0", s.t > 0.8 ? "1E" : "", s.t > 0.8 ? "05" : "", "0", ""),
                        s -> machine(s, "ROM CU", "0", "1E", "05", "0", ""),
                        s -> machine(s, "ALU", "0", "1E", "05", "0", s.t > 0.8 ? "5" : ""),
                        s -> {
                            boolean edge = s.loop(3) > 1.2;
                            machine(s, edge ? "R0 <" : "<", edge ? "1" : "0", edge ? "10" : "1E", edge ? "0A" : "05", edge ? "5" : "0", edge ? "15" : "5");
                            s.text("CLK", 136, 78, edge ? LIVE : MUTED, 0.6);
                        },
                        s -> {
                            int k = (int) (s.loop(7.5) / 1.5);
                            String[] pc = {"0", "1", "2", "3", "4"}, op = {"1E", "10", "90", "F0", "--"}, r = {"0", "5", "15", "15", "15"}, out = {"00", "00", "00", "0F", "0F"};
                            slot(s, "PC", pc[k], 22, 28, true);
                            slot(s, "OP", op[k], 58, 28, false);
                            slot(s, "R0", r[k], 94, 28, k == 1 || k == 2);
                            slot(s, "OUT", out[k], 130, 28, k == 3);
                            lamp(s, "HLT", k == 4, 62, 62);
                        })
                .text("what")
                .heading("parts").table("@part | #does", "PC | @p.pc", "OP, ARG | @p.rom", "CU | @p.cu", "REGS | @p.regs", "B_MUX | @p.mux", "ALU+ | @p.alu", "FLAGS | @p.flags", "OUT, RES | @p.out", "clk | @p.clk")
                .heading("h.steps").text("steps")
                .table("PC | OP ARG | #does", "0 | 1E 05 | @s.0", "1 | 10 0A | @s.1", "2 | 90 00 | @s.2", "3 | F0 00 | @s.3")
                .text("time")
                .example("modular_cpu")
                .heading("h.change").text("change").code("; OP", LOOP_OP, "; ARG", LOOP_ARG)
                .table("PC | OP ARG | #does", "0 | 1E 03 | @l.0", "1 | 90 00 | @l.1", "2 | 12 01 | @l.2", "3 | 50 05 | @l.3", "4 | 40 01 | @l.4", "5 | F0 00 | @l.5")
                .text("change2")
                .heading("h.missing").text("missing")
                .note("wrong");
    }
}
