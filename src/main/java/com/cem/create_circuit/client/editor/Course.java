package com.cem.create_circuit.client.editor;

import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.DesignSource;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.Lessons;
import com.cem.create_circuit.logic.Netlist;
import com.cem.create_circuit.logic.Part;
import com.cem.create_circuit.logic.PartSpec;
import com.cem.create_circuit.logic.Parts;
import com.cem.create_circuit.logic.Port;
import com.cem.create_circuit.logic.Sim;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * The live lessons of the circuit editor: first thirty things to build, then every other part on a board that is ready
 * to try, and at last the language Wrench. What a step wants is looked up on the board itself, so it does not matter
 * where the player puts the parts or in which order they are joined.
 */
public final class Course {

    /** What the player does in a step besides placing and wiring. */
    public enum Act { BUILD, PRESS, SETTINGS, MOVE, UNDO, CUT, PRINT, TRIAL, CODE }

    /** The board as it is now, and as it was when the step began. */
    public record Lab(Design design, Netlist netlist, Sim sim, Design before, boolean printing) {

        List<Integer> all(String type) {
            List<Integer> out = new ArrayList<>();
            for (int i = 0; i < design.parts.size(); i++) {
                if (design.parts.get(i).type.equals(type)) {
                    out.add(i);
                }
            }
            return out;
        }

        int net(int part, String port) {
            return netlist.portNet[part][port(design.parts.get(part).type, port)];
        }

        boolean joined(int a, String from, int b, String to) {
            int net = net(a, from);
            return net >= 0 && net == net(b, to);
        }

        /** Whether anything else hangs on this pin. */
        boolean used(int part, String port) {
            int net = net(part, port);
            int pins = 0;
            for (int[] nets : netlist.portNet) {
                for (int n : nets) {
                    pins += n == net ? 1 : 0;
                }
            }
            return net >= 0 && pins > 1;
        }

        /** The control, lamp or display with this name; without one the first part of this kind. */
        public int find(String name) {
            for (int i = 0; i < design.parts.size(); i++) {
                String label = design.parts.get(i).label;
                if (label.equals(name) || label.equals(name + " x16")) {
                    return i;
                }
            }
            return first(design, name);
        }

        /** What a control gives, or what a lamp or display shows; -1 if it is gone. */
        public int read(String name) {
            int i = find(name);
            Sim.Cell c = i < 0 ? null : sim.cell(i);
            if (c == null) {
                return -1;
            }
            return switch (c.type()) {
                case "switch", "button" -> c.out(0);
                case "pot" -> sim.look(c); // it has no output, only a voltage
                case "dial" -> design.parts.get(i).label.endsWith("x16") ? c.out(0) / 16 : c.out(0);
                case "diode_led" -> Math.min(1, sim.look(c));
                case "terminal", "pixels" -> {
                    int marks = 0;
                    for (byte b : c.memory()) {
                        marks += b == 0 ? 0 : 1;
                    }
                    yield marks;
                }
                default -> feeds(c.type()) ? c.out(0) : c.in(0);
            };
        }

        /** Whether a setting of this part is another one than at the start of the step. */
        boolean set(String name) {
            int now = find(name);
            if (now < 0 || now >= before.parts.size()) {
                return false;
            }
            Part a = design.parts.get(now), b = before.parts.get(now);
            return a.type.equals(b.type) && (a.param != b.param || !a.text.equals(b.text));
        }

        /** {@code A=1} sets a control, {@code CLK!} presses one, {@code sensor@40} lets the world give a number, {@code ~20} waits. */
        void act(String step) {
            if (step.startsWith("~")) {
                for (int i = Integer.parseInt(step.substring(1)); i > 0; i--) {
                    sim.tick();
                }
                return;
            }
            if (step.contains("#")) {
                return; // a setting, already done on the drawing
            }
            int at = step.endsWith("!") ? step.length() - 1 : Math.max(step.lastIndexOf('='), step.lastIndexOf('@'));
            int i = find(step.substring(0, at));
            Sim.Cell c = sim.cell(i);
            if (step.endsWith("!")) {
                sim.use(c, 1);
            } else {
                int value = Integer.parseInt(step.substring(at + 1));
                if (step.charAt(at) == '@') {
                    give(sim, c, value);
                } else if (Parts.turns(c.type())) {
                    sim.set(c, design.parts.get(i).label.endsWith("x16") ? value * 16 : value);
                } else if (c.out(0) != value) {
                    sim.use(c, 1);
                }
            }
            sim.settle();
        }

        /** Whether what {@link #act} would do is done; the arrow then moves on to the next one. */
        public boolean acted(String step) {
            if (step.startsWith("~")) {
                return true;
            }
            if (step.contains("#")) {
                return set(step.substring(0, step.indexOf('#')));
            }
            if (step.endsWith("!")) {
                return read(step.substring(0, step.length() - 1)) > 0;
            }
            int at = Math.max(step.lastIndexOf('='), step.lastIndexOf('@'));
            int is = read(step.substring(0, at));
            return step.charAt(at) == '@' ? is >= Integer.parseInt(step.substring(at + 1)) : is == Integer.parseInt(step.substring(at + 1));
        }

        boolean lit(String type) {
            return all(type).stream().anyMatch(i -> sim.cell(i) != null && sim.cell(i).in(0) != 0);
        }

        /** The first part of this kind has another setting than at the start of the step. */
        boolean changed(String type) {
            int now = first(design, type), then = first(before, type);
            return now >= 0 && then >= 0 && design.parts.get(now).param != before.parts.get(then).param;
        }

        boolean moved(String type) {
            int now = first(design, type), then = first(before, type);
            return now >= 0 && then >= 0
                    && (design.parts.get(now).x != before.parts.get(then).x || design.parts.get(now).y != before.parts.get(then).y);
        }

        void press(int... switches) {
            for (int i : switches) {
                sim.use(sim.cell(i), 1);
            }
        }
    }

    /** The {@code count}th part of a kind, with the place where it fits well. */
    public record Put(String type, int count, int x, int y) {
        boolean met(Lab lab) {
            return lab.all(type).size() >= count;
        }
    }

    public record Wire(String a, String from, String b, String to) {
        boolean met(Lab lab) {
            return lab.all(a).stream().anyMatch(i -> lab.all(b).stream().anyMatch(j -> lab.joined(i, from, j, to)));
        }

        /** The two parts to join; those without a wire go first. Null when one is missing. */
        int[] ends(Lab lab) {
            int i = free(lab, a, from), j = free(lab, b, to);
            return i < 0 || j < 0 ? null : new int[]{i, j};
        }

        private static int free(Lab lab, String type, String port) {
            List<Integer> all = lab.all(type);
            return all.stream().filter(i -> !lab.used(i, port)).findFirst().orElse(all.isEmpty() ? -1 : all.getFirst());
        }
    }

    /**
     * @param part  what the arrow points at when all parts are there and joined
     * @param first has to be true once before {@code goal} counts, null for nothing
     * @param solve does the step for the player, after its parts and wires
     */
    public record Step(int chapter, Act act, String part, List<Put> puts, List<Wire> wires, Predicate<Lab> first, Predicate<Lab> goal,
                Consumer<EditorModel> solve, Consumer<Lab> press, Trial trial, WrenchTask task) {

        /** The built-in board the step brings along; null when it goes on with the one of the step before. */
        public String board() {
            return act == Act.TRIAL ? Lessons.PREFIX + part : act == Act.CODE ? Lessons.PREFIX + "wrench" : null;
        }

        boolean met(Lab lab) {
            return puts.stream().allMatch(p -> p.met(lab)) && wires.stream().allMatch(w -> w.met(lab)) && goal.test(lab);
        }
    }

    /**
     * Trying a part on its practice board.
     *
     * @param how  what to do, in the words of {@link Lab#act}
     * @param goal what has to be seen, one thing after the other
     */
    public record Trial(List<String> how, List<List<Look>> goal) {

        /** How far the player is, given how far he was. */
        int stage(int from, Lab lab) {
            int at = from;
            while (at < goal.size() && goal.get(at).stream().allMatch(l -> l.met(lab))) {
                at++;
            }
            return at;
        }
    }

    /** {@code Y?1} a value, {@code Y?48+} at least so much, {@code battery#} another setting than before. */
    record Look(String name, int least, int most) {
        static Look of(String text) {
            if (text.endsWith("#")) {
                return new Look(text, 0, 0);
            }
            int at = text.lastIndexOf('?');
            boolean open = text.endsWith("+");
            int value = Integer.parseInt(text.substring(at + 1, text.length() - (open ? 1 : 0)));
            return new Look(text.substring(0, at), value, open ? Integer.MAX_VALUE : value);
        }

        boolean met(Lab lab) {
            if (name.endsWith("#")) {
                return lab.set(name.substring(0, name.length() - 1));
            }
            int is = lab.read(name);
            return is >= least && is <= most;
        }
    }

    public static final int CHAPTERS = 18;
    /** Steps that build something; the ones after them bring their own boards. */
    static final int BASICS = 30;
    public static final List<Step> STEPS = new ArrayList<>();

    private static final Consumer<EditorModel> NOTHING = m -> {
    };
    private static final Consumer<Lab> NO_PRESS = l -> {
    };

    static {
        // light
        build(0, List.of(new Put("switch", 1, 6, 9)));
        build(0, List.of(new Put("led", 1, 22, 9)));
        build(0, List.of(), new Wire("switch", "Y", "led", "A"));
        press(0, "switch", null, l -> l.lit("led"), l -> l.press(0));
        press(0, "switch", l -> l.lit("led"), l -> !l.lit("led"), l -> l.press(0, 0));
        // the board
        act(1, Act.SETTINGS, "led", l -> l.changed("led"), m -> m.design().parts.get(first(m.design(), "led")).param = 1);
        act(1, Act.MOVE, "led", l -> l.moved("led"), m -> {
            m.selectSingle(first(m.design(), "led"), false);
            m.moveSelected(0, 4);
        });
        act(1, Act.UNDO, null, l -> new Wire("switch", "Y", "led", "A").met(l), m -> {
            m.selectSingle(first(m.design(), "led"), false);
            m.moveSelected(0, -4);
        });
        act(1, Act.CUT, null, l -> !new Wire("switch", "Y", "led", "A").met(l), m -> {
            int[] pin = pin(m.design(), first(m.design(), "led"), "A");
            m.removeWire(m.wireAt(pin[0], pin[1]));
        });
        // gates
        build(2, List.of(new Put("and", 1, 13, 8)));
        wires(2, l -> l.all("and").stream().anyMatch(i -> l.net(i, "A") != l.net(i, "B") && l.all("switch").stream().anyMatch(s -> l.joined(s, "Y", i, "A"))
                && l.all("switch").stream().anyMatch(s -> l.joined(s, "Y", i, "B"))), new Wire("switch", "Y", "and", "A"), new Wire("switch", "Y", "and", "B"));
        build(2, List.of(), new Wire("and", "Y", "led", "A"));
        press(2, "switch", null, l -> l.all("and").stream().anyMatch(i -> l.sim.cell(i).in(0) != l.sim.cell(i).in(1)), l -> l.press(0));
        press(2, "switch", null, l -> l.all("and").stream().anyMatch(i -> l.sim.cell(i).out(0) != 0), l -> l.press(0, 1));
        build(2, List.of(new Put("not", 1, 17, 14)));
        build(2, List.of(), new Wire("and", "Y", "not", "A"));
        build(2, List.of(new Put("led", 2, 26, 14)), new Wire("not", "Y", "led", "A"));
        // memory
        build(3, List.of(new Put("toggle", 1, 13, 8)));
        build(3, List.of(), new Wire("button", "Y", "toggle", "T"), new Wire("toggle", "Q", "led", "A"));
        press(3, "button", null, l -> l.lit("led"), l -> l.press(0));
        press(3, "button", l -> l.lit("led"), l -> !l.lit("led"), l -> l.press(0));
        // numbers
        build(4, List.of(new Put("clock", 1, 2, 5)));
        build(4, List.of(new Put("counter8", 1, 10, 4)), new Wire("clock", "CLK", "counter8", "CLK"));
        build(4, List.of(new Put("hex", 1, 24, 3)), new Wire("counter8", "Q", "hex", "A"));
        act(4, Act.SETTINGS, "clock", l -> l.changed("clock"), m -> m.design().parts.get(first(m.design(), "clock")).param = 4);
        build(4, List.of(new Put("threshold", 1, 17, 14), new Put("led", 1, 26, 14)),
                new Wire("counter8", "Q", "threshold", "A"), new Wire("threshold", ">=", "led", "A"));
        act(4, Act.SETTINGS, "threshold", l -> l.changed("threshold") && l.lit("led"),
                m -> m.design().parts.get(first(m.design(), "threshold")).param = 10);
        // into the world
        build(5, List.of(new Put("rs_in", 1, 6, 9), new Put("rs_out", 1, 22, 9)), new Wire("rs_in", "Y", "rs_out", "A"));
        act(5, Act.SETTINGS, "rs_out", l -> l.changed("rs_out"), m -> {
            Part p = m.design().parts.get(first(m.design(), "rs_out"));
            p.param = p.param == 1 ? 2 : 1;
        });
        act(5, Act.PRINT, null, Lab::printing, NOTHING);

        // front panel
        trial(6, "dial", "dial=64", "Y?64+");
        trial(6, "probe", "A=48", "A?48+");
        trial(6, "buzzer", "A=1 ~2 A=0", "A?1 > A?0");
        trial(6, "const1", "const1#0", "const1# Y?0");
        trial(6, "const8", "const8#10", "const8# Y?1+");
        // more gates
        trial(7, "or", "A=1", "Y?1");
        trial(7, "nand", "A=1 B=1", "Y?0");
        trial(7, "nor", "A=1", "Y?0");
        trial(7, "xor", "A=1 B=1", "Y?1 > A?1 B?1 Y?0");
        trial(7, "xnor", "A=1", "Y?0");
        trial(7, "tri", "B=1 EN=1", "B?1 EN?0 Y?1 > B?1 EN?1 Y?0");
        trial(7, "mux", "A=1 S=1", "A?1 S?0 Y?1 > A?1 S?1 Y?0");
        trial(7, "not8", "A=16", "Y?239");
        trial(7, "and8", "A=48 B=16", "A?48 B?16 Y?16");
        trial(7, "or8", "A=32 B=16", "A?32 B?16 Y?48");
        trial(7, "xor8", "A=48 B=16", "A?48 B?16 Y?32");
        trial(7, "tri8", "EN=1", "EN?1 Y?32");
        trial(7, "mux8", "S=1", "S?1 Y?128");
        // wiring
        trial(8, "tag", "A=1", "Y?1");
        trial(8, "tag4", "A=80", "Y?5");
        trial(8, "tag8", "A=80", "Y?80");
        trial(8, "split8", "D=48", "4?1 5?1");
        trial(8, "merge8", "0=1 6=1", "D?65");
        trial(8, "split4", "D=5", "0?1 1?0 2?1 3?0");
        trial(8, "merge4", "0=1 3=1", "D?9");
        trial(8, "nibbles", "D=48", "HI?3");
        trial(8, "byte", "LO=5 HI=3", "D?53");
        trial(8, "pin_in", "IN=1", "OUT?0");
        trial(8, "pin_in4", "IN=5", "OUT?10");
        trial(8, "pin_in8", "IN=16", "OUT?239");
        trial(8, "pin_out", "IN=1 IN=0", "IN?1 OUT?0 > IN?0 OUT?1");
        trial(8, "pin_out4", "IN=5", "OUT?10");
        trial(8, "pin_out8", "IN=16", "OUT?239");
        // memory
        trial(9, "latch", "S! ~12 R!", "S?0 Q?1 > Q?0");
        trial(9, "dff", "D=1 CLK!", "D?1 Q?0 > Q?1");
        trial(9, "reg8", "D=48 EN=1 CLK! ~12 D=96", "Q?48 > D?64+ Q?48");
        trial(9, "rom", "A=48", "Q?9+");
        trial(9, "ram", "D=80 WE=1 CLK! ~12 A=16 A=0", "A?0 Q?80 > A?16+ > A?0 Q?80");
        trial(9, "flag_reg", "Z=1 WE=1 CLK! ~12 Z=0", "F?1 > Z?0 F?1");
        trial(9, "reg_file", "D=80 RD=1 WE=1 CLK! RS1=1", "A?80");
        trial(9, "stack8", "PUSH=1 D=16 CLK! ~12 D=32 CLK! ~12 PUSH=0 POP=1 CLK!", "Q?16 > Q?32 > Q?16");
        // arithmetic and time
        trial(10, "add8", "A=224", "CO?1");
        trial(10, "alu8", "OP=1", "OP?1 Y?16");
        trial(10, "alu8_pro", "OP=2 A=16", "OP?2 N?1");
        trial(10, "cmp8", "A=16 B=32", ">?1 > <?1");
        trial(10, "dec4", "EN=1 A=3", "LO?8");
        trial(10, "hysteresis", "A=80 A=48 A=16", "Y?1 > A?48 Y?1 > Y?0");
        trial(10, "delay", "A=1 ~25", "A?1 Y?0 > Y?1");
        trial(10, "pulse", "A=1 ~15", "Y?1 > A?1 Y?0");
        // volts and amps
        trial(11, "battery", "battery#9", "battery# Y?1");
        trial(11, "ground", "A=1", "Y?1");
        trial(11, "resistor", "A=1", "X?1 Y?1 Z?1");
        trial(11, "pot", "W=240", "Y?200+");
        trial(11, "capacitor", "T! ~60", "T?0 Y?1 > Y?0");
        trial(11, "diode", "A=1 A=0 B=1", "A?1 B?0 Y?1 > A?0 B?1 Y?1");
        trial(11, "diode_led", "A=1", "Y?1 Z?0");
        trial(11, "npn", "A=1", "Y?1");
        trial(11, "pnp", "~2 A=1", "A?0 Y?1 > A?1 Y?0");
        trial(11, "adc8", "W=240", "Y?200+");
        trial(11, "dac8", "D=112", "Y?1");
        // the world around the board
        trial(12, "rs_ain", "rs_ain@8", "Y?8+");
        trial(12, "rs_aout", "A=5", "A?5+");
        trial(12, "link_in", "link_in#minecraft:apple|minecraft:book link_in@1", "link_in# Y?1");
        trial(12, "link_out", "link_out#minecraft:apple|minecraft:book A=1", "link_out# A?1");
        trial(12, "link_aout", "A=5", "A?5+");
        trial(12, "sensor", "sensor#8 sensor@40", "sensor# Y?40+");
        trial(12, "speed_out", "RPM=64 REV=1", "RPM?64+ REV?1");
        trial(12, "bus_out", "A=48", "A?48+");
        trial(12, "bus_in", "bus_in@25", "Y?25+");
        trial(12, "data_in", "data_in@25", "Y?25+");
        // boards that talk
        trial(13, "msg_out", "SEND! ~4", "Y?1+");
        trial(13, "msg_in", "SEND! ~12 A=2 SEND! ~4", "Y?5 > Y?16+");
        trial(13, "code_out", "SEND! ~2", "OK?1");
        trial(13, "code_in", "~50 SEND! ~2", "OUT0?2+ > OK?1 OUT0?1");
        // computers
        trial(14, "mcu", "IN0=48", "IN0?48 OUT0?80 OUT1?1");
        trial(14, "terminal", "WR!", "terminal?1+");
        trial(14, "pixels", "ON=1 WR!", "pixels?1+");
        trial(14, "keyboard", "keyboard@65 ~3", "K?65+");
        trial(14, "control_unit", "OP=16", "RWE?1 IMM?1");

        // Wrench: the first program
        code(15, WrenchTask.Kind.OPEN, "", "", "", "");
        code(15, "", "output 0 = 5", "", "~5 out0?5");
        code(15, "", "x = 20\noutput 0 = x + 5", "x", "~5 out0?25");
        code(15, "", "output 0 = input 0", "input", "in0=9 ~5 out0?9 | in0=70 ~5 out0?70");
        code(15, "output 0 = input 0", "forever\n  output 0 = input 0\nend", "forever", "in0=9 ~5 out0?9 in0=70 ~5 out0?70");
        code(15, WrenchTask.Kind.TRY, "n = 0\nforever\n  n = n + 1\n  output 0 = n\nend", "", "", "");
        String follow = "forever\n  output 0 = input 0\nend";
        code(15, WrenchTask.Kind.APPLY, follow, follow, "", "in0=9 ~5 out0?9 in0=70 ~5 out0?70");
        // decisions and loops
        code(16, "forever\n  \nend", "forever\n  if input 0 > 50\n    output 0 = 1\n  else\n    output 0 = 0\n  end\nend", "else",
                "in0=80 ~5 out0?1 in0=50 ~5 out0?0 in0=51 ~5 out0?1");
        code(16, "forever\n  if input 0 > 10\n    output 0 = 1\n  else\n    output 0 = 0\n  end\nend",
                "forever\n  if input 0 > 10 and input 0 < 20\n    output 0 = 1\n  else\n    output 0 = 0\n  end\nend", "and",
                "in0=5 ~5 out0?0 in0=15 ~5 out0?1 in0=20 ~5 out0?0 in0=99 ~5 out0?0");
        code(16, "forever\n  output 0 = 1\n  \nend", "forever\n  output 0 = 1\n  wait 10 ticks\n  output 0 = 0\n  wait 10 ticks\nend", "wait",
                "~5 out0?1 ~10 out0?0 ~10 out0?1 ~10 out0?0");
        code(16, "n = 0\nforever\n  \n  output 0 = n\n  wait 1 second\nend", "n = 0\nforever\n  n = n + 1\n  output 0 = n\n  wait 1 second\nend", "",
                "~30 out0?1..2 ~20 out0?2..3 ~20 out0?3..4");
        code(16, "total = 0\n\noutput 0 = total", "total = 0\nrepeat 4 times\n  total = total + 3\nend\noutput 0 = total", "repeat", "~10 out0?12");
        code(16, "total = 0\n\noutput 0 = total", "total = 0\nfor i = 1 to 10\n  total = total + i\nend\noutput 0 = total", "for", "~10 out0?55");
        code(16, "n = 1\n\noutput 0 = n", "n = 1\nwhile n < 100\n  n = n * 2\nend\noutput 0 = n", "while", "~10 out0?128");
        // text, lists and own commands
        code(17, "", "print \"HELLO\"", "print", "~10 text?HELLO");
        code(17, "forever\n  k = key\n  \nend", "forever\n  k = key\n  if k == 65\n    output 0 = 1\n  end\nend", "key",
                "~5 out0?0 key=B ~5 out0?0 key=A ~5 out0?1");
        code(17, "\noutput 0 = double(input 0)", "define double x\n  return x * 2\nend\noutput 0 = double(input 0)", "define",
                "in0=21 ~5 out0?42 | in0=4 ~5 out0?8");
        code(17, "list a 4\n", "list a 4\na[0] = 10\na[1] = 20\noutput 0 = a[0] + a[1]", "a", "~5 out0?30");
        code(17, "table t = 3, 1, 4, 1, 5\n", "table t = 3, 1, 4, 1, 5\noutput 0 = t[input 0]", "t", "in0=0 ~5 out0?3 | in0=2 ~5 out0?4 | in0=4 ~5 out0?5");
        code(17, "", "output 0 = random mod 6 + 1", "random", "~5 out0?1..6");
        code(17, "forever\n  \nend", "forever\n  if input 0 < 20\n    output 0 = 1\n  else if input 0 > 90\n    output 0 = 0\n  end\nend", "",
                "in0=50 ~5 out0?0 in0=10 ~5 out0?1 in0=50 ~5 out0?1 in0=95 ~5 out0?0 in0=50 ~5 out0?0");
    }

    private Course() {
    }

    private static void build(int chapter, List<Put> puts, Wire... wires) {
        STEPS.add(new Step(chapter, Act.BUILD, null, puts, List.of(wires), null, l -> true, NOTHING, NO_PRESS, null, null));
    }

    private static void wires(int chapter, Predicate<Lab> goal, Wire... wires) {
        STEPS.add(new Step(chapter, Act.BUILD, null, List.of(), List.of(wires), null, goal, NOTHING, NO_PRESS, null, null));
    }

    private static void press(int chapter, String part, Predicate<Lab> first, Predicate<Lab> goal, Consumer<Lab> press) {
        STEPS.add(new Step(chapter, Act.PRESS, part, List.of(), List.of(), first, goal, NOTHING, press, null, null));
    }

    private static void act(int chapter, Act act, String part, Predicate<Lab> goal, Consumer<EditorModel> solve) {
        STEPS.add(new Step(chapter, act, part, List.of(), List.of(), null, goal, solve, NO_PRESS, null, null));
    }

    private static void trial(int chapter, String part, String how, String goal) {
        List<String> acts = List.of(how.split(" "));
        List<List<Look>> stages = Arrays.stream(goal.split(" > ")).map(s -> Arrays.stream(s.split(" ")).map(Look::of).toList()).toList();
        STEPS.add(new Step(chapter, Act.TRIAL, part, List.of(), List.of(), null, l -> false, m -> {
            for (String act : acts) {
                int at = act.indexOf('#');
                if (at > 0) {
                    Part p = m.design().parts.get(first(m.design(), act.substring(0, at)));
                    String value = act.substring(at + 1);
                    if (value.contains(":")) {
                        p.text = value;
                    } else {
                        p.param = Integer.parseInt(value);
                    }
                }
            }
        }, l -> acts.forEach(l::act), new Trial(acts, stages), null));
    }

    private static void code(int chapter, String start, String answer, String word, String cases) {
        code(chapter, WrenchTask.Kind.WRITE, start, answer, word, cases);
    }

    private static void code(int chapter, WrenchTask.Kind kind, String start, String answer, String word, String cases) {
        STEPS.add(new Step(chapter, Act.CODE, "mcu", List.of(), List.of(), null, l -> false, NOTHING, NO_PRESS, null,
                new WrenchTask(kind, start, answer, word, cases)));
    }

    /** Parts that get their numbers from the world; in the lessons a click on them plays the world. */
    static boolean feeds(String type) {
        return Set.of("rs_ain", "link_in", "sensor", "bus_in", "data_in", "keyboard").contains(type);
    }

    /** A little more with every click, and from the top back to nothing. */
    static void feed(Sim sim, Sim.Cell c) {
        int step = c.type().equals("rs_ain") ? 4 : c.type().equals("sensor") ? 20 : 25;
        int most = c.type().equals("rs_ain") ? 12 : c.type().equals("sensor") ? 100 : 250;
        give(sim, c, switch (c.type()) {
            case "keyboard" -> 'A' + (c.out(0) + 1 - 'A' + 26) % 26;
            case "link_in" -> 1 - c.out(0);
            default -> c.out(0) >= most ? 0 : c.out(0) + step;
        });
        sim.settle();
    }

    private static void give(Sim sim, Sim.Cell c, int value) {
        if (c.type().equals("keyboard")) {
            sim.type(value);
            return;
        }
        c.drive(0, value);
        if (c.type().equals("link_in")) {
            c.drive(1, value * 15);
        }
    }

    /** Steps have the numbers from 1 on, as the player reads them. */
    public static Step step(int number) {
        return STEPS.get(number - 1);
    }

    static int firstOf(int chapter) {
        int i = 0;
        while (STEPS.get(i).chapter != chapter) {
            i++;
        }
        return i + 1;
    }

    /** The board on which a chapter begins. */
    static Design start(int chapter, DesignSource source) {
        Design d = new Design(0);
        d.name = "Design";
        EditorModel m = new EditorModel(d, source);
        switch (chapter) {
            case 1 -> {
                m.placePart("switch", 6, 9, 0);
                m.placePart("led", 22, 9, 0);
                join(m, 0, "Y", 1, "A");
            }
            case 2 -> {
                m.placePart("switch", 3, 5, 0);
                m.placePart("switch", 3, 12, 0);
                m.placePart("led", 26, 8, 0);
            }
            case 3 -> {
                m.placePart("button", 4, 8, 0);
                m.placePart("led", 25, 8, 0);
            }
            default -> {
            }
        }
        return m.design();
    }

    /** Whether the player can go on with the board of the chapter before. */
    static boolean goesOn(int chapter, Lab lab) {
        return chapter == 1 && new Wire("switch", "Y", "led", "A").met(lab);
    }

    /** How many parts the lessons have put on the board after a step; more than that is the player's own work. */
    static int partsAfter(int number, DesignSource source) {
        if (step(number).board() != null) {
            return Examples.get(step(number).board()).parts.size();
        }
        int chapter = step(number).chapter, count = start(chapter, source).parts.size();
        for (int i = firstOf(chapter); i <= number; i++) {
            count += step(i).puts.size();
        }
        return count;
    }

    /** Draws everything of the chapter up to this step. */
    public static void draw(EditorModel m, int number) {
        for (int i = step(number).board() != null ? number : firstOf(step(number).chapter); i <= number; i++) {
            solve(m, step(i));
        }
        m.clearSelection();
    }

    static void solve(EditorModel m, Step s) {
        for (Put p : s.puts) {
            m.placePart(p.type, p.x, p.y, 0);
        }
        List<Integer> taken = new ArrayList<>();
        for (Wire w : s.wires) {
            // a second wire from the same kind of part starts at the next one of them, and lamps are used from the last to the first
            List<Integer> from = all(m.design(), w.a), to = all(m.design(), w.b);
            if (from.size() > 1) {
                from.removeAll(taken);
            }
            Collections.reverse(to);
            taken.add(from.getFirst());
            join(m, from.getFirst(), w.from, to.getFirst(), w.to);
        }
        s.solve.accept(m);
    }

    private static void join(EditorModel m, int a, String from, int b, String to) {
        int[] p = pin(m.design(), a, from), q = pin(m.design(), b, to);
        if (!m.routeWire(p[0], p[1], q[0], q[1])) {
            throw new IllegalStateException("no way from " + m.design().parts.get(a).type + " to " + m.design().parts.get(b).type);
        }
    }

    private static List<Integer> all(Design d, String type) {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < d.parts.size(); i++) {
            if (d.parts.get(i).type.equals(type)) {
                out.add(i);
            }
        }
        return out;
    }

    public static int first(Design d, String type) {
        List<Integer> all = all(d, type);
        return all.isEmpty() ? -1 : all.getFirst();
    }

    private static int port(String type, String name) {
        List<Port> ports = Parts.get(type).ports();
        for (int k = 0; k < ports.size(); k++) {
            if (ports.get(k).name().equals(name)) {
                return k;
            }
        }
        throw new IllegalArgumentException(type + " has no pin " + name);
    }

    /** The cell of a pin on the board. */
    public static int[] pin(Design d, int part, String port) {
        Part p = d.parts.get(part);
        PartSpec spec = Parts.get(p.type);
        Port q = spec.ports().get(port(p.type, port));
        return new int[]{p.x + spec.portX(q, p.rot), p.y + spec.portY(q, p.rot)};
    }
}
