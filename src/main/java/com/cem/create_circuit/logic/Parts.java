package com.cem.create_circuit.logic;

import com.cem.create_circuit.logic.PartSpec.Category;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Parts {

    public static final String CHIP_PREFIX = "chip:";
    private static final Map<String, PartSpec> ALL = new LinkedHashMap<>();

    static {
        // ##logic
        part("not", Category.LOGIC, 1).in("A").out("Y").add();
        for (String g : new String[]{"and", "or", "nand", "nor", "xor", "xnor"}) {
            part(g, Category.LOGIC, g.equals("nand") || g.equals("nor") ? 1 : 2).in("A").in("B").out("Y").add();
        }
        part("tri", Category.LOGIC, 1).in("A").in("EN").out("Y").add();
        part("mux", Category.LOGIC, 3).in("A").in("B").in("S").out("Y").add();
        part("not8", Category.LOGIC, 4).in("A", 8).out("Y", 8).add();
        for (String g : new String[]{"and8", "or8", "xor8"}) {
            part(g, Category.LOGIC, 8).in("A", 8).in("B", 8).out("Y", 8).add();
        }
        part("tri8", Category.LOGIC, 4).in("A", 8).in("EN").out("Y", 8).add();
        part("mux8", Category.LOGIC, 10).in("A", 8).in("B", 8).in("S").out("Y", 8).add();
        part("mux16", Category.LOGIC, 20).in("A", 16).in("B", 16).in("S").out("Y", 16).add();

        part("tag", Category.WIRING, 0).in("N").add();
        part("tag4", Category.WIRING, 0).in("N", 4).add();
        part("tag8", Category.WIRING, 0).in("N", 8).add();
        part("tag16", Category.WIRING, 0).in("N", 16).add();
        Builder s8 = part("split8", Category.WIRING, 0).in("D", 8);
        Builder m8 = part("merge8", Category.WIRING, 0);
        for (int i = 0; i < 8; i++) {
            s8.out("" + i);
            m8.in("" + i);
        }
        s8.add();
        m8.out("D", 8).add();
        Builder s4 = part("split4", Category.WIRING, 0).in("D", 4);
        Builder m4 = part("merge4", Category.WIRING, 0);
        for (int i = 0; i < 4; i++) {
            s4.out("" + i);
            m4.in("" + i);
        }
        s4.add();
        m4.out("D", 4).add();
        part("nibbles", Category.WIRING, 0).in("D", 8).out("LO", 4).out("HI", 4).add();
        part("byte", Category.WIRING, 0).in("LO", 4).in("HI", 4).out("D", 8).add();
        part("split16", Category.WIRING, 0).in("D", 16).out("LO", 8).out("HI", 8).add();
        part("merge16", Category.WIRING, 0).in("LO", 8).in("HI", 8).out("D", 16).add();
        part("pin_in", Category.WIRING, 0).out("P").add();
        part("pin_in4", Category.WIRING, 0).out("P", 4).add();
        part("pin_in8", Category.WIRING, 0).out("P", 8).add();
        part("pin_in16", Category.WIRING, 0).out("P", 16).add();
        part("pin_out", Category.WIRING, 0).in("P").add();
        part("pin_out4", Category.WIRING, 0).in("P", 4).add();
        part("pin_out8", Category.WIRING, 0).in("P", 8).add();
        part("pin_out16", Category.WIRING, 0).in("P", 16).add();

        // ##memory
        part("latch", Category.MEMORY, 2).in("S").in("R").out("Q").add();
        part("dff", Category.MEMORY, 6).in("D").in("CLK").out("Q").out("/Q").add();
        part("toggle", Category.MEMORY, 6).in("T").in("R").out("Q").add();
        part("reg8", Category.MEMORY, 24).in("D", 8).in("EN").in("CLK").in("RST").out("Q", 8).add();
        part("counter8", Category.MEMORY, 30).in("D", 8).in("EN").in("CLK").in("LD").in("RST").out("Q", 8).out("CO").add();
        part("reg16", Category.MEMORY, 48).in("D", 16).in("EN").in("CLK").in("RST").out("Q", 16).add();
        part("counter16", Category.MEMORY, 60).in("D", 16).in("EN").in("CLK").in("LD").in("RST").out("Q", 16).out("CO").add();
        part("rom", Category.MEMORY, 32).in("A", 8).in("PG", 4).out("Q", 8).add();
        part("ram", Category.MEMORY, 48).in("A", 8).in("PG", 4).in("D", 8).in("WE").in("CLK").out("Q", 8).add();
        part("rom16", Category.MEMORY, 64).in("A", 16).out("Q", 16).add();
        part("ram16", Category.MEMORY, 96).in("A", 16).in("D", 16).in("WE").in("CLK").out("Q", 16).add();
        part("flag_reg", Category.MEMORY, 8).in("Z").in("C").in("N").in("V").in("WE").in("CLK").in("RST").out("F", 4).add();
        part("reg_file", Category.MEMORY, 40).in("RS1", 4).in("RS2", 4).in("RD", 4).in("D", 8).in("WE").in("CLK").in("RST")
                .out("A", 8).out("B", 8).add();
        part("stack8", Category.MEMORY, 28).in("D", 8).in("PUSH").in("POP").in("CLK").in("RST")
                .out("Q", 8).out("EMPTY").out("FULL").add();

        // ##arithmetic
        part("add8", Category.MATH, 20).in("A", 8).in("B", 8).in("CI").out("S", 8).out("CO").add();
        part("alu8", Category.MATH, 40).in("A", 8).in("B", 8).in("OP", 4).out("Y", 8).out("C").out("Z").add();
        part("alu8_pro", Category.MATH, 48).in("A", 8).in("B", 8).in("OP", 4).in("CI")
                .out("Y", 8).out("Z").out("C").out("N").out("V").add();
        part("cmp8", Category.MATH, 16).in("A", 8).in("B", 8).out("<").out("=").out(">").add();
        part("add16", Category.MATH, 40).in("A", 16).in("B", 16).in("CI").out("S", 16).out("CO").add();
        part("alu16", Category.MATH, 80).in("A", 16).in("B", 16).in("OP", 4).out("Y", 16).out("C").out("Z").add();
        part("cmp16", Category.MATH, 32).in("A", 16).in("B", 16).out("<").out("=").out(">").add();
        part("dec4", Category.MATH, 8).in("A", 4).in("EN").out("LO", 8).out("HI", 8).add();
        part("threshold", Category.MATH, 8).in("A", 8).out(">=").param(50).add();
        part("hysteresis", Category.MATH, 10).in("A", 8).out("Y").param(20 | 80 << 8).add();

        // ##time
        part("clock", Category.TIME, 4).in("EN").out("CLK").param(10).add();
        part("delay", Category.TIME, 4).in("A").out("Y").param(20).add();
        part("pulse", Category.TIME, 4).in("A").out("Y").param(10).add();

        // ##front-panel
        part("const1", Category.PANEL, 0).out("Y").param(1).add();
        part("const8", Category.PANEL, 0).out("Y", 8).param(0).add();
        part("const16", Category.PANEL, 0).out("Y", 16).param(0).add();
        part("switch", Category.PANEL, 1).out("Y").add();
        part("button", Category.PANEL, 1).out("Y").param(10).add();
        part("dial", Category.PANEL, 2).out("Y", 8).param(0).add();
        part("led", Category.PANEL, 1).in("A").param(0).add();
        part("hex", Category.PANEL, 6).in("A", 8).add();
        part("probe", Category.PANEL, 2).in("A", 8).add();
        part("probe16", Category.PANEL, 4).in("A", 16).add();
        part("buzzer", Category.PANEL, 2).in("A").param(12).add();

        analog("battery", 5, 3, 4, 5, terminal("+", 0, 1), terminal("-", 4, 1));
        analog("ground", 3, 2, 0, 0, terminal("0V", 1, 0));
        analog("resistor", 5, 3, 1, 330, terminal("A", 0, 1), terminal("B", 4, 1));
        analog("pot", 5, 3, 2, 10_000, terminal("A", 0, 1), terminal("B", 4, 1), terminal("W", 2, 2));
        analog("capacitor", 5, 3, 1, 100, terminal("A", 0, 1), terminal("B", 4, 1));
        analog("diode", 5, 3, 1, 0, terminal("A", 0, 1), terminal("K", 4, 1));
        analog("diode_led", 5, 3, 1, 0, terminal("A", 0, 1), terminal("K", 4, 1));
        analog("npn", 4, 5, 1, 0, terminal("B", 0, 2), terminal("C", 3, 0), terminal("E", 3, 4));
        analog("pnp", 4, 5, 1, 0, terminal("B", 0, 2), terminal("C", 3, 4), terminal("E", 3, 0));
        analog("adc8", 6, 3, 8, 0, terminal("A", 0, 1), new Port("D", 8, true, 5, 1));
        analog("dac8", 6, 3, 8, 0, new Port("D", 8, false, 0, 1), terminal("A", 5, 1));

        // ##world
        part("rs_in", Category.WORLD, 2).out("Y").add();
        part("rs_out", Category.WORLD, 2).in("A").add();
        part("rs_ain", Category.WORLD, 3).out("Y", 4).add();
        part("rs_aout", Category.WORLD, 3).in("A", 4).add();
        part("link_in", Category.WORLD, 6).out("Y").out("S", 4).add();
        part("link_out", Category.WORLD, 6).in("A").add();
        part("link_aout", Category.WORLD, 6).in("A", 4).add();
        part("sensor", Category.WORLD, 8).out("Y", 8).add();
        part("speed_out", Category.WORLD, 8).in("RPM", 8).in("REV").add();
        part("bus_in", Category.WORLD, 4).out("Y", 8).add();
        part("bus_out", Category.WORLD, 4).in("A", 8).add();
        part("data_in", Category.WORLD, 4).out("Y", 8).add();

        part("msg_out", Category.LINK, 6).in("A", 8).in("SEND").add();
        part("msg_in", Category.LINK, 6).out("Y", 8).out("STB").add();
        part("code_out", Category.LINK, 10).in("SEND").add();
        part("code_in", Category.LINK, 10).out("OK").add();

        // ##computer
        part("mcu", Category.COMPUTER, 96).in("IN0", 8).in("IN1", 8).in("RUN").in("RST")
                .out("OUT0", 8).out("OUT1", 8).out("OUT2", 8).out("STB").param(100).add();
        part("mcu16", Category.COMPUTER, 192).in("IN0", 16).in("IN1", 16).in("RUN").in("RST")
                .out("OUT0", 16).out("OUT1", 16).out("OUT2", 8).out("STB").param(1000).add();
        part("terminal", Category.COMPUTER, 12).in("D", 8).in("WR").in("CLR").add();
        part("pixels", Category.COMPUTER, 12).in("X", 8).in("Y", 8).in("ON").in("WR").in("CLR").add();
        part("picture16", Category.COMPUTER, 192).in("D", 16).in("REG", 8).in("WR").add();
        part("keyboard", Category.COMPUTER, 8).out("K", 8).out("STB").add();
        part("control_unit", Category.COMPUTER, 36).in("OP", 8).in("F", 4).in("CLK").in("RST")
                .out("ALU", 4).out("RWE").out("MWE").out("PCLD").out("IMM").out("OUT").out("HLT").add();
    }

    private Parts() {
    }

    public static PartSpec get(String id) {
        return ALL.get(id);
    }

    public static boolean turns(String type) {
        return type.equals("dial") || type.equals("pot");
    }

    public static Collection<PartSpec> all() {
        return Collections.unmodifiableCollection(ALL.values());
    }

    public static boolean isMcu(String type) {
        return type.equals("mcu") || type.equals("mcu16");
    }

    public static boolean isRom(String type) {
        return type.equals("rom") || type.equals("rom16");
    }

    public static boolean named(Part part, String name) {
        return part.label.equals(name) || part.label.equals(name + " x16") || part.label.equals(name + " x256");
    }

    public static PartSpec resolve(Part part, DesignSource source) {
        if (!part.isChip()) {
            return ALL.get(part.type);
        }
        Design inner = source.design(part.chipRef());
        return inner == null ? null : chipSpec(part.type, inner);
    }

    public static List<Part> pins(Design design, boolean outputs) {
        List<Part> pins = new ArrayList<>();
        for (Part p : design.parts) {
            if (p.type.startsWith(outputs ? "pin_out" : "pin_in")) {
                pins.add(p);
            }
        }
        pins.sort(Comparator.<Part>comparingInt(p -> p.y).thenComparingInt(p -> p.x));
        return pins;
    }

    public static PartSpec chipSpec(String type, Design design) {
        Builder b = new Builder(type, Category.CHIP, 1);
        int i = 0;
        for (Part p : pins(design, false)) {
            b.in(p.label.isEmpty() ? "I" + i : p.label, pinWidth(p));
            i++;
        }
        i = 0;
        for (Part p : pins(design, true)) {
            b.out(p.label.isEmpty() ? "O" + i : p.label, pinWidth(p));
            i++;
        }
        return b.build();
    }

    public static int pinWidth(Part pin) {
        return pin.type.endsWith("16") ? 16 : pin.type.endsWith("8") ? 8 : pin.type.endsWith("4") ? 4 : 1;
    }

    private static Port terminal(String name, int x, int y) {
        return new Port(name, 1, false, x, y);
    }

    private static void analog(String id, int w, int h, int cost, int param, Port... ports) {
        ALL.put(id, new PartSpec(id, Category.ANALOG, w, h, List.of(ports), cost, param));
    }

    private static Builder part(String id, Category category, int cost) {
        return new Builder(id, category, cost);
    }

    private static final class Builder {
        private final String id;
        private final Category category;
        private final int cost;
        private final List<Object[]> in = new ArrayList<>();
        private final List<Object[]> out = new ArrayList<>();
        private int param;

        Builder(String id, Category category, int cost) {
            this.id = id;
            this.category = category;
            this.cost = cost;
        }

        Builder in(String name) {
            return in(name, 1);
        }

        Builder in(String name, int width) {
            in.add(new Object[]{name, width});
            return this;
        }

        Builder out(String name) {
            return out(name, 1);
        }

        Builder out(String name, int width) {
            out.add(new Object[]{name, width});
            return this;
        }

        Builder param(int value) {
            param = value;
            return this;
        }

        void add() {
            ALL.put(id, build());
        }

        PartSpec build() {
            int rows = Math.max(in.size(), out.size());
            boolean small = in.size() + out.size() == 1;
            int w = small ? 3 : category == Category.CHIP || rows > 2 ? 6 : 4;
            int h = Math.max(1, rows * 2 - 1);
            if (h == 1 && !small) {
                h = 3;
            }
            List<Port> ports = new ArrayList<>();
            place(ports, in, false, 0, h);
            place(ports, out, true, w - 1, h);
            return new PartSpec(id, category, w, h, ports, cost, param);
        }

        private static void place(List<Port> ports, List<Object[]> side, boolean output, int x, int h) {
            int start = (h - (side.size() * 2 - 1)) / 2;
            for (int i = 0; i < side.size(); i++) {
                Object[] p = side.get(i);
                ports.add(new Port((String) p[0], (Integer) p[1], output, x, start + i * 2));
            }
        }
    }
}
