package com.cem.create_circuit.logic;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The volts and amps of a board. Nets that touch an analog part carry a voltage; logic outputs on such a net
 * push it to 0 or 5 V, logic inputs read it as 1 from 3 V up and as 0 from 2 V down.
 *
 * <p>Nodal analysis: the currents into every net add up to zero. Diodes and transistors are bent curves,
 * so their straight tangent is used and moved until it no longer changes (Newton's method).
 */
public final class Analog {

    /** Most nets that may hang together, ground not counted; the work grows with the third power. */
    public static final int MAX_NETS = 48;
    /** What a logic output gives, and what 255 means to the converters. */
    public static final double SUPPLY = 5;
    public static final int MAX_BATTERY = 24;
    /** The values resistors are sold in. */
    public static final int[] OHMS = {10, 15, 22, 33, 47, 68, 100, 150, 220, 330, 470, 680, 1_000, 1_500, 2_200, 3_300, 4_700, 6_800,
            10_000, 15_000, 22_000, 33_000, 47_000, 68_000, 100_000, 150_000, 220_000, 330_000, 470_000, 680_000, 1_000_000};
    public static final int[] MICROFARADS = {1, 2, 5, 10, 22, 47, 100, 220, 470, 1_000, 2_200, 4_700, 10_000};
    /** More than this burns an LED within {@link #BURN_TICKS}. */
    public static final double LED_LIMIT = 0.05;
    private static final int BURN_TICKS = 5, BURNT = -1;

    private static final double HIGH = 3, LOW = 2;
    private static final double OUTPUT_OHMS = 25, BATTERY_OHMS = 0.5;
    /** Every net leaks a little, so one that hangs in the air rests at 0 V. */
    private static final double LEAK = 1e-8;
    private static final int STEPS = 4, ROUNDS = 120;
    private static final double STEP = 0.05 / STEPS, INSTANT = 1e-7;
    private static final double THERMAL = 0.02585, DIODE_LEAK = 1e-13, LED_SLOPE = 2 * THERMAL, TRANSISTOR_LEAK = 1e-14;
    private static final double GAIN = 100, REVERSE_GAIN = 2;
    /** Volts at 10 mA by lamp colour: red, amber, green, blue, white, violet. */
    private static final double[] LED_VOLTS = {1.9, 2.0, 2.1, 3.0, 3.0, 3.1};

    private static final class Device {
        final Sim.Cell cell;
        /** Node of each terminal in its group, -1 for ground. */
        final int[] at;
        Group group;
        double gain = GAIN;
        /** Junction voltages of the last round. */
        double first, second;
        double amps;

        Device(Sim.Cell cell, int terminals) {
            this.cell = cell;
            at = new int[terminals];
        }
    }

    /** Nets that influence each other. */
    private static final class Group {
        final List<Device> devices = new ArrayList<>();
        int[] nets = new int[0];
        double[] volts;
        double[][] g;
        double[] rhs;
        boolean bent, charges, dirty = true, awake = true;
    }

    /** Which nets belong together, and which one is ground. */
    static final class Layout {
        final boolean[] analog;
        final int[] group;
        final int[] node;
        final int[] sizes;

        Layout(List<Netlist.Node> nodes, int nets) {
            analog = new boolean[nets];
            group = new int[nets];
            node = new int[nets];
            int[] all = new int[nets], parts = new int[nets];
            for (int i = 0; i < nets; i++) {
                all[i] = parts[i] = i;
            }
            boolean[] ground = new boolean[nets];
            for (Netlist.Node n : nodes) {
                int[] t = terminals(n);
                for (int net : t) {
                    analog[net] = true;
                    join(all, net, t[0]);
                }
                if (n.part().type.equals("ground")) {
                    ground[t[0]] = true;
                }
            }
            boolean[] grounded = new boolean[nets];
            for (int i = 0; i < nets; i++) {
                grounded[root(all, i)] |= ground[i];
            }
            for (Netlist.Node n : nodes) {
                // without a ground part the minus of the first battery is ground
                if (n.part().type.equals("battery") && !grounded[root(all, n.in()[1])]) {
                    ground[n.in()[1]] = true;
                    grounded[root(all, n.in()[1])] = true;
                }
            }
            for (Netlist.Node n : nodes) {
                int first = -1;
                for (int net : terminals(n)) {
                    if (!ground[net]) {
                        first = first < 0 ? net : first;
                        join(parts, net, first);
                    }
                }
            }
            int[] number = new int[nets];
            Arrays.fill(number, -1);
            int[] size = new int[nets];
            int count = 0;
            for (int i = 0; i < nets; i++) {
                group[i] = node[i] = -1;
                if (analog[i] && !ground[i]) {
                    int r = root(parts, i);
                    if (number[r] < 0) {
                        number[r] = count++;
                    }
                    group[i] = number[r];
                    node[i] = size[number[r]]++;
                }
            }
            sizes = Arrays.copyOf(size, count);
        }

        boolean tooBig() {
            return Arrays.stream(sizes).anyMatch(s -> s > MAX_NETS);
        }

        private static int root(int[] up, int i) {
            while (up[i] != i) {
                up[i] = up[up[i]];
                i = up[i];
            }
            return i;
        }

        private static void join(int[] up, int a, int b) {
            up[root(up, a)] = root(up, b);
        }
    }

    private final Sim sim;
    private final Layout layout;
    private final Group[] groups;
    private int turn;
    private boolean behind;
    private final Device[] devices;

    private Analog(Sim sim, Layout layout, List<Sim.Cell> cells, List<Netlist.Node> nodes) {
        this.sim = sim;
        this.layout = layout;
        groups = new Group[layout.sizes.length];
        for (int i = 0; i < groups.length; i++) {
            Group group = groups[i] = new Group();
            int size = layout.sizes[i];
            group.nets = new int[size];
            group.volts = new double[size];
            group.g = new double[size][size];
            group.rhs = new double[size];
        }
        for (int net = 0; net < layout.group.length; net++) {
            if (layout.group[net] >= 0) {
                groups[layout.group[net]].nets[layout.node[net]] = net;
            }
        }
        List<Device> list = new ArrayList<>();
        for (int i = 0; i < cells.size(); i++) {
            int[] t = terminals(nodes.get(i));
            if (t.length == 0) {
                continue;
            }
            Device d = new Device(cells.get(i), t.length);
            for (int k = 0; k < t.length; k++) {
                d.at[k] = layout.node[t[k]];
                if (layout.group[t[k]] >= 0) {
                    d.group = groups[layout.group[t[k]]];
                }
            }
            // no two transistors are alike; perfectly equal ones would never let a flasher start
            d.gain = GAIN + list.size() % 7;
            list.add(d);
            if (d.group != null) {
                d.group.devices.add(d);
                switch (d.cell.op) {
                    case DIODE, DIODE_LED, NPN, PNP -> d.group.bent = true;
                    case CAPACITOR -> d.group.charges = true;
                    default -> {
                    }
                }
            }
        }
        devices = list.toArray(Device[]::new);
    }

    /** Null for a board without analog parts. */
    static Analog of(Sim sim, List<Sim.Cell> cells, Netlist netlist) {
        for (boolean analog : netlist.analog) {
            if (analog) {
                Layout layout = new Layout(netlist.nodes, netlist.nets);
                return layout.tooBig() ? null : new Analog(sim, layout, cells, netlist.nodes);
            }
        }
        return null;
    }

    /** Nets of the pins that carry a voltage. */
    static int[] terminals(Netlist.Node n) {
        if (n.spec().category() != PartSpec.Category.ANALOG) {
            return new int[0];
        }
        return switch (n.part().type) {
            case "adc8" -> n.in();
            case "dac8" -> new int[]{n.in()[1]};
            default -> n.in();
        };
    }

    /** Whether a pin carries a voltage instead of a number. */
    public static boolean terminal(PartSpec spec, Port port) {
        return spec.category() == PartSpec.Category.ANALOG && port.width() == 1;
    }

    public static int nearest(int[] values, int value) {
        int best = 0;
        for (int i = 1; i < values.length; i++) {
            if (Math.abs(Math.log((double) values[i] / Math.max(1, value))) < Math.abs(Math.log((double) values[best] / Math.max(1, value)))) {
                best = i;
            }
        }
        return best;
    }

    // state

    void reset() {
        for (Group g : groups) {
            Arrays.fill(g.volts, 0);
            g.dirty = g.awake = true;
        }
        for (Device d : devices) {
            d.first = d.second = d.amps = 0;
            d.cell.s = start(d.cell);
        }
    }

    static int start(Sim.Cell c) {
        return c.op == Sim.Op.POT ? 128 : 0;
    }

    /** Keeps damaged save data from spreading through the equations. */
    void sanitize() {
        for (Device d : devices) {
            Sim.Cell c = d.cell;
            c.s = switch (c.op) {
                case CAPACITOR -> {
                    float v = Float.intBitsToFloat(c.s);
                    yield Float.isFinite(v) ? Float.floatToIntBits(Math.clamp(v, -100f, 100f)) : 0;
                }
                case DIODE_LED -> Math.clamp(c.s, BURNT, BURN_TICKS);
                default -> Math.clamp(c.s, 0, 255);
            };
        }
        touchAll();
    }

    private void touchAll() {
        for (Group g : groups) {
            g.dirty = g.awake = true;
        }
    }

    boolean has(int net) {
        return layout.analog[net];
    }

    /** A logic output on this net changed. */
    void touch(int net) {
        if (layout.group[net] >= 0) {
            Group g = groups[layout.group[net]];
            g.dirty = g.awake = true;
        }
    }

    double volts(int net) {
        return !layout.analog[net] ? Double.NaN : layout.group[net] < 0 ? 0 : groups[layout.group[net]].volts[layout.node[net]];
    }

    double amps(Sim.Cell cell) {
        for (Device d : devices) {
            if (d.cell == cell) {
                return d.amps;
            }
        }
        return 0;
    }

    static boolean burnt(Sim.Cell c) {
        return c.op == Sim.Op.DIODE_LED && c.s == BURNT;
    }

    // time

    /** Whether the last call stopped before all groups had their turn. */
    boolean behind() {
        return behind;
    }

    /** True when there is no room left; the group that has to wait is the first one next time. */
    private boolean full(int work, int room, int group) {
        if (work < room) {
            return false;
        }
        behind = true;
        turn = group;
        return true;
    }

    /** Follows the last changes at once; capacitors keep their charge. Stops at {@code room} and returns the work done. */
    int follow(int room) {
        int work = 0, from = turn;
        behind = false;
        for (int i = 0; i < groups.length; i++) {
            int at = (from + i) % groups.length;
            Group g = groups[at];
            if (g.dirty) {
                if (full(work, room, at)) {
                    break;
                }
                g.dirty = false;
                work += solve(g, INSTANT);
            }
        }
        return work;
    }

    /** Lets one of {@link #STEPS} parts of a tick pass for the capacitors. */
    int pass(int room) {
        int work = 0, from = turn;
        behind = false;
        for (int i = 0; i < groups.length; i++) {
            int at = (from + i) % groups.length;
            Group g = groups[at];
            if (!g.charges || !g.awake) {
                continue;
            }
            if (full(work, room, at)) {
                break;
            }
            work += solve(g, STEP);
            double most = 0;
            for (Device d : g.devices) {
                if (d.cell.op == Sim.Op.CAPACITOR) {
                    double now = across(d, 0, 1);
                    most = Math.max(most, Math.abs(now - charge(d)));
                    d.cell.s = Float.floatToIntBits((float) now);
                }
            }
            g.awake = most > 1e-6;
        }
        return work;
    }

    static int steps() {
        return STEPS;
    }

    /** Once per tick: LEDs with too much current get hot and burn out. */
    void heat() {
        for (Device d : devices) {
            if (d.cell.op == Sim.Op.DIODE_LED && d.cell.s != BURNT) {
                if (d.amps <= LED_LIMIT) {
                    d.cell.s = 0;
                } else if (++d.cell.s >= BURN_TICKS) {
                    d.cell.s = BURNT;
                    d.group.dirty = d.group.awake = true;
                }
            }
        }
    }

    /** Hands the voltages to the logic; {@code change} takes net and level, {@code number} converter and value. */
    void report(Listener listener) {
        for (Group g : groups) {
            for (int i = 0; i < g.nets.length; i++) {
                double v = g.volts[i];
                if (v >= HIGH) {
                    listener.level(g.nets[i], 1);
                } else if (v <= LOW) {
                    listener.level(g.nets[i], 0);
                }
            }
        }
        for (Device d : devices) {
            if (d.cell.op == Sim.Op.ADC8) {
                listener.number(d.cell, (int) Math.clamp(Math.round(volt(d, 0) / SUPPLY * 255), 0L, 255L));
            }
        }
    }

    interface Listener {
        void level(int net, int value);

        void number(Sim.Cell converter, int value);
    }

    // equations

    private static double volt(Device d, int terminal) {
        return d.at[terminal] < 0 ? 0 : d.group.volts[d.at[terminal]];
    }

    private static double across(Device d, int a, int b) {
        return volt(d, a) - volt(d, b);
    }

    private static double charge(Device d) {
        return Float.intBitsToFloat(d.cell.s);
    }

    private static double farads(Device d) {
        return Math.clamp(d.cell.part.param, 1, 10_000) * 1e-6;
    }

    private static double ohms(Device d) {
        return Math.clamp(d.cell.part.param, 1, 1_000_000);
    }

    private static double battery(Device d) {
        return Math.clamp(d.cell.part.param, 1, MAX_BATTERY);
    }

    /** Resistance on the A side of the slider; it never reaches zero. */
    private static double upper(Device d) {
        return Math.max(1, ohms(d) * (255 - d.cell.s) / 255);
    }

    private static double lower(Device d) {
        return Math.max(1, ohms(d) * d.cell.s / 255);
    }

    private static double ledLeak(Device d) {
        return 0.01 / Math.exp(LED_VOLTS[Math.floorMod(d.cell.part.param, LED_VOLTS.length)] / LED_SLOPE);
    }

    private int solve(Group g, double dt) {
        int n = g.nets.length;
        int round = 0;
        boolean done = false;
        while (!done && round++ < ROUNDS) {
            for (int i = 0; i < n; i++) {
                Arrays.fill(g.g[i], 0);
                g.g[i][i] = LEAK;
                g.rhs[i] = 0;
                if (sim.driven(g.nets[i])) {
                    g.g[i][i] += 1 / OUTPUT_OHMS;
                    g.rhs[i] = sim.driver(g.nets[i]) != 0 ? SUPPLY / OUTPUT_OHMS : 0;
                }
            }
            boolean steady = true;
            for (Device d : g.devices) {
                steady &= stamp(g, d, dt);
            }
            double moved = eliminate(g);
            done = !g.bent || steady && moved < 1e-6;
        }
        for (Device d : g.devices) {
            d.amps = current(d, dt);
        }
        return round * (n + n * n * n / 64); // about 64 steps of the elimination take as long as one gate
    }

    /** Adds the equations of one part; false while its tangent is still moving. */
    private static boolean stamp(Group g, Device d, double dt) {
        switch (d.cell.op) {
            case RESISTOR -> conduct(g, d.at[0], d.at[1], 1 / ohms(d));
            case POT -> {
                conduct(g, d.at[0], d.at[2], 1 / upper(d));
                conduct(g, d.at[2], d.at[1], 1 / lower(d));
            }
            case BATTERY -> {
                conduct(g, d.at[0], d.at[1], 1 / BATTERY_OHMS);
                push(g, d.at[1], d.at[0], battery(d) / BATTERY_OHMS);
            }
            case CAPACITOR -> {
                double c = farads(d) / dt;
                conduct(g, d.at[0], d.at[1], c);
                push(g, d.at[1], d.at[0], c * charge(d));
            }
            case DAC8 -> {
                conduct(g, d.at[0], -1, 1 / OUTPUT_OHMS);
                push(g, -1, d.at[0], d.cell.in(0) / 255.0 * SUPPLY / OUTPUT_OHMS);
            }
            case DIODE -> {
                return junction(g, d, DIODE_LEAK, THERMAL);
            }
            case DIODE_LED -> {
                return d.cell.s == BURNT || junction(g, d, ledLeak(d), LED_SLOPE);
            }
            case NPN -> {
                return transistor(g, d, 1);
            }
            case PNP -> {
                return transistor(g, d, -1);
            }
            default -> {
            }
        }
        return true;
    }

    private static void conduct(Group g, int a, int b, double siemens) {
        slope(g, a, a, siemens);
        slope(g, b, b, siemens);
        slope(g, a, b, -siemens);
        slope(g, b, a, -siemens);
    }

    private static void slope(Group g, int row, int column, double siemens) {
        if (row >= 0 && column >= 0) {
            g.g[row][column] += siemens;
        }
    }

    /** A fixed current that leaves one net and enters another. */
    private static void push(Group g, int from, int to, double amps) {
        if (from >= 0) {
            g.rhs[from] -= amps;
        }
        if (to >= 0) {
            g.rhs[to] += amps;
        }
    }

    private static boolean junction(Group g, Device d, double leak, double slope) {
        double wanted = across(d, 0, 1);
        double v = d.first = limit(wanted, d.first, slope, leak);
        double e = leak * Math.exp(v / slope);
        double s = e / slope;
        conduct(g, d.at[0], d.at[1], s);
        push(g, d.at[0], d.at[1], e - leak - s * v);
        return Math.abs(wanted - v) < 1e-6;
    }

    /** Ebers-Moll: two diodes at the base, and most of their current goes on to the other side. */
    private static boolean transistor(Group g, Device d, int sign) {
        int b = d.at[0], c = d.at[1], e = d.at[2];
        double be = sign * across(d, 0, 2), bc = sign * across(d, 0, 1);
        double vf = d.first = limit(be, d.first, THERMAL, TRANSISTOR_LEAK);
        double vr = d.second = limit(bc, d.second, THERMAL, TRANSISTOR_LEAK);
        double f = TRANSISTOR_LEAK * Math.exp(vf / THERMAL), r = TRANSISTOR_LEAK * Math.exp(vr / THERMAL);
        double gf = f / THERMAL, gr = r / THERMAL;
        double restF = f - TRANSISTOR_LEAK - gf * vf, restR = r - TRANSISTOR_LEAK - gr * vr;
        double back = 1 + 1 / REVERSE_GAIN;
        // current into the collector, then into the base; the emitter gives back both
        into(g, c, e, b, e, gf, sign * restF);
        into(g, c, e, b, c, -gr * back, -sign * restR * back);
        into(g, b, e, b, e, gf / d.gain, sign * restF / d.gain);
        into(g, b, e, b, c, gr / REVERSE_GAIN, sign * restR / REVERSE_GAIN);
        return Math.abs(be - vf) < 1e-6 && Math.abs(bc - vr) < 1e-6;
    }

    /** A current that enters the part at {@code in} and leaves at {@code out}, steered by the voltage from {@code p} to {@code q}. */
    private static void into(Group g, int in, int out, int p, int q, double siemens, double rest) {
        slope(g, in, p, siemens);
        slope(g, in, q, -siemens);
        slope(g, out, p, -siemens);
        slope(g, out, q, siemens);
        push(g, in, out, rest);
    }

    /** The curve is so steep that a full step would overshoot by powers of ten. */
    private static double limit(double wanted, double old, double slope, double leak) {
        double knee = slope * Math.log(slope / (Math.sqrt(2) * leak));
        if (wanted <= knee || Math.abs(wanted - old) <= 2 * slope) {
            return wanted;
        }
        if (old <= 0) {
            return slope * Math.log(wanted / slope);
        }
        double step = 1 + (wanted - old) / slope;
        return step > 0 ? old + slope * Math.log(step) : knee;
    }

    /** Gauss with the largest pivot; returns how far the voltages moved. */
    private static double eliminate(Group group) {
        double[][] g = group.g;
        double[] x = group.rhs;
        int n = x.length;
        for (int k = 0; k < n; k++) {
            int best = k;
            for (int i = k + 1; i < n; i++) {
                if (Math.abs(g[i][k]) > Math.abs(g[best][k])) {
                    best = i;
                }
            }
            double[] row = g[best];
            g[best] = g[k];
            g[k] = row;
            double t = x[best];
            x[best] = x[k];
            x[k] = t;
            for (int i = k + 1; i < n; i++) {
                double f = g[i][k] / row[k];
                if (f != 0) {
                    for (int j = k; j < n; j++) {
                        g[i][j] -= f * row[j];
                    }
                    x[i] -= f * x[k];
                }
            }
        }
        double moved = 0;
        for (int i = n - 1; i >= 0; i--) {
            double sum = x[i];
            for (int j = i + 1; j < n; j++) {
                sum -= g[i][j] * x[j];
            }
            x[i] = sum / g[i][i];
        }
        for (int i = 0; i < n; i++) {
            double v = Double.isFinite(x[i]) ? x[i] : 0;
            moved = Math.max(moved, Math.abs(v - group.volts[i]));
            group.volts[i] = v;
        }
        return moved;
    }

    /** Amps from the first terminal to the second; for a battery what it delivers, for a transistor what it switches. */
    private static double current(Device d, double dt) {
        return switch (d.cell.op) {
            case RESISTOR -> across(d, 0, 1) / ohms(d);
            case POT -> across(d, 0, 2) / upper(d);
            case BATTERY -> (battery(d) - across(d, 0, 1)) / BATTERY_OHMS;
            case CAPACITOR -> farads(d) / dt * (across(d, 0, 1) - charge(d));
            case DAC8 -> (d.cell.in(0) / 255.0 * SUPPLY - volt(d, 0)) / OUTPUT_OHMS;
            case DIODE -> DIODE_LEAK * (Math.exp(d.first / THERMAL) - 1);
            case DIODE_LED -> d.cell.s == BURNT ? 0 : ledLeak(d) * (Math.exp(d.first / LED_SLOPE) - 1);
            case NPN, PNP -> TRANSISTOR_LEAK * (Math.exp(d.first / THERMAL) - 1
                    - (Math.exp(d.second / THERMAL) - 1) * (1 + 1 / REVERSE_GAIN));
            default -> 0;
        };
    }
}
