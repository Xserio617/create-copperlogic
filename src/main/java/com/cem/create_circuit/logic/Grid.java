package com.cem.create_circuit.logic;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.PriorityQueue;

/**
 * One electrical circuit: resistors, sources, transformers and rectifiers between numbered nodes, solved
 * with the node voltage method. No Minecraft in here.
 *
 * <p>Direct and alternating current pass through the same wires without disturbing each other, so every
 * circuit is solved as two layers: one with the direct voltages, one with the effective (RMS) values of the
 * alternating ones. A transformer joins two places of the alternating layer only, a rectifier leads from the
 * alternating to the direct layer. All alternating sources count as running in step.
 *
 * <p>Nodes are eliminated in order of their number of neighbours. Workshop wiring is mostly chains and
 * trees, so this stays close to linear in the number of terminals.
 */
public final class Grid {

    /** Which way current may flow through a source; a generator must not be driven by a battery. */
    public enum Flow { BOTH, OUT, IN }

    /** Ties every node to ground so weakly that it never shows, but floating circuits have a solution. */
    private static final double LEAK = 1e-9;
    /** What an ohmmeter sees of a winding of a transformer. */
    private static final double WINDING = 0.5;

    /** {@code hertz} is 0 for batteries and resistors. */
    private record Element(int a, int b, double emf, double ohms, Flow flow, double hertz) {

        boolean alternating() {
            return hertz > 0;
        }
    }

    /**
     * Two windings on one iron core: {@code ratio} volts between a and b are one volt between c and d, and
     * the current goes the other way round. {@code ohms} is the loss, seen from c and d.
     */
    private record Coupling(int a, int b, int c, int d, double ratio, double ohms) {
    }

    /** Four diodes and a capacitor: takes from a and b, c becomes plus and d minus. */
    private record Bridge(int a, int b, int c, int d, double ohms) {
    }

    private final int nodes;
    private final List<Element> elements = new ArrayList<>();
    private final List<Coupling> couplings = new ArrayList<>();
    private final List<Bridge> bridges = new ArrayList<>();
    /** Direct voltages first, then the alternating ones if there are any. */
    private double[] volts;
    private boolean[] off;
    /** Volts at c and d for one volt at a and b: 0 while the diodes block, negative if b is above a. */
    private double[] gain;
    /** Whether a bridge gets direct current; the diodes let that through too. */
    private boolean[] direct;
    private double[] hertz;

    public Grid(int nodes) {
        this.nodes = nodes;
    }

    /** Returns the number to ask {@link #amps} with. */
    public int resistor(int a, int b, double ohms) {
        return source(a, b, 0, ohms, Flow.BOTH);
    }

    /** A battery: {@code a} is plus. Alternating current finds only its {@code ohms}. */
    public int source(int a, int b, double emf, double ohms, Flow flow) {
        elements.add(new Element(a, b, emf, ohms, flow, 0));
        return elements.size() - 1;
    }

    /** A generator of alternating current. Nothing can drive it, and direct current does not pass. */
    public int wave(int a, int b, double emf, double ohms, double hertz) {
        elements.add(new Element(a, b, emf, ohms, Flow.OUT, hertz));
        return elements.size() - 1;
    }

    /** Returns the number to ask {@link #throughCoupling} with. */
    public int coupling(int a, int b, int c, int d, double ratio, double ohms) {
        couplings.add(new Coupling(a, b, c, d, ratio, ohms));
        return couplings.size() - 1;
    }

    /** Returns the number to ask {@link #throughBridge} with. */
    public int bridge(int a, int b, int c, int d, double ohms) {
        bridges.add(new Bridge(a, b, c, d, ohms));
        return bridges.size() - 1;
    }

    /** Takes over the solution of the last tick when nothing has changed since. */
    public boolean sameAs(Grid before) {
        if (before == null || before.volts == null || before.nodes != nodes || !before.elements.equals(elements)
                || !before.couplings.equals(couplings) || !before.bridges.equals(bridges)) {
            return false;
        }
        volts = before.volts;
        off = before.off;
        gain = before.gain;
        direct = before.direct;
        hertz = before.hertz;
        return true;
    }

    public void solve() {
        off = new boolean[elements.size()];
        gain = new double[bridges.size()];
        direct = new boolean[bridges.size()];
        hertz = null;
        int size = elements.stream().anyMatch(Element::alternating) ? 2 * nodes : nodes;
        // a blocked source can unblock another one, so go on until nothing switches any more
        for (int round = 0; round < 24; round++) {
            volts = eliminate(size);
            boolean changed = false;
            for (int i = 0; i < off.length; i++) {
                Element e = elements.get(i);
                if (e.flow == Flow.BOTH) {
                    continue;
                }
                double push = e.emf - (e.alternating() ? wave(e.a, e.b) : volts(e.a, e.b)); // drives current out of the plus side
                boolean blocked = e.flow == Flow.OUT ? push < -1e-6 : push > 1e-6;
                if (blocked != off[i]) {
                    off[i] = blocked;
                    changed = true;
                }
            }
            for (int i = 0; i < gain.length; i++) {
                Bridge k = bridges.get(i);
                double ac = wave(k.a, k.b) * PowerMath.PEAK, dc = volts(k.a, k.b);
                boolean straight = Math.abs(dc) > Math.abs(ac);
                double in = straight ? dc : ac;
                double now = Math.abs(in) - PowerMath.DIODES - volts(k.c, k.d) > 1e-6 ? Math.signum(in) * (straight ? 1 : PowerMath.PEAK) : 0;
                if (now != gain[i]) {
                    gain[i] = now;
                    direct[i] = straight;
                    changed = true;
                }
            }
            if (!changed) {
                return;
            }
        }
    }

    /** Direct voltage, with its sign. */
    public double volts(int a, int b) {
        return volts[a] - volts[b];
    }

    /** Effective alternating voltage. The sign only tells which ends of two windings swing together. */
    public double wave(int a, int b) {
        return volts.length == nodes ? 0 : volts[nodes + a] - volts[nodes + b];
    }

    /** What a meter shows: the direct voltage with its sign, or the effective value of both together. */
    public double seen(int a, int b) {
        double ac = wave(a, b);
        return Math.abs(ac) < 1e-3 ? volts(a, b) : Math.hypot(volts(a, b), ac);
    }

    /** Whether there is more alternating than direct voltage between two nodes. */
    public boolean alternates(int a, int b) {
        double ac = Math.abs(wave(a, b));
        return ac > 0.1 && ac > Math.abs(volts(a, b));
    }

    /** Direct current that leaves a source at its plus side; for a resistor, the current from b to a. */
    public double amps(int element) {
        Element e = elements.get(element);
        return off[element] || e.alternating() ? 0 : (e.emf - volts(e.a, e.b)) / e.ohms;
    }

    /** The same for the alternating current. */
    public double waveAmps(int element) {
        Element e = elements.get(element);
        return off[element] || volts.length == nodes ? 0 : ((e.alternating() ? e.emf : 0) - wave(e.a, e.b)) / e.ohms;
    }

    /** Both together, as they heat a wire. */
    public double heatingAmps(int element) {
        return Math.hypot(amps(element), waveAmps(element));
    }

    /** Alternating current that a coupling gives out at c; at a it takes this divided by the ratio. */
    public double throughCoupling(int coupling) {
        Coupling k = couplings.get(coupling);
        return (wave(k.a, k.b) / k.ratio - wave(k.c, k.d)) / k.ohms;
    }

    /** Direct current that a bridge gives out at c. */
    public double throughBridge(int bridge) {
        Bridge k = bridges.get(bridge);
        double in = direct[bridge] ? volts(k.a, k.b) : wave(k.a, k.b);
        return gain[bridge] == 0 ? 0 : (in * gain[bridge] - PowerMath.DIODES - volts(k.c, k.d)) / k.ohms;
    }

    /** How often the current at a node changes its direction and back in a second; 0 without a generator. */
    public double hertz(int node) {
        if (volts.length == nodes) {
            return 0;
        }
        if (hertz == null) {
            int[] set = singles();
            for (int i = 0; i < elements.size(); i++) {
                if (!off[i]) {
                    join(set, elements.get(i).a, elements.get(i).b);
                }
            }
            for (Coupling k : couplings) {
                join(set, k.a, k.b);
                join(set, k.c, k.d);
                join(set, k.a, k.c);
            }
            double[] found = new double[nodes];
            for (int i = 0; i < elements.size(); i++) {
                Element e = elements.get(i);
                if (!off[i]) {
                    found[root(set, e.a)] = Math.max(found[root(set, e.a)], e.hertz);
                }
            }
            hertz = new double[nodes];
            Arrays.setAll(hertz, i -> found[root(set, i)]);
        }
        return hertz[node];
    }

    /** Whether current could get from one node to the other; {@code passive} leaves out batteries and generators. */
    public boolean joined(int from, int to, boolean passive) {
        int[] set = singles();
        for (int i = 0; i < elements.size(); i++) {
            Element e = elements.get(i);
            if (passive ? passive(e) : off == null || !off[i]) {
                join(set, e.a, e.b);
            }
        }
        for (Coupling k : couplings) {
            join(set, k.a, k.b);
            join(set, k.c, k.d);
        }
        for (int i = 0; i < bridges.size() && !passive && gain != null; i++) {
            if (gain[i] != 0) {
                join(set, bridges.get(i).a, bridges.get(i).b);
                join(set, bridges.get(i).c, bridges.get(i).d);
            }
        }
        return root(set, from) == root(set, to);
    }

    private int[] singles() {
        int[] set = new int[nodes];
        Arrays.setAll(set, i -> i);
        return set;
    }

    private static void join(int[] set, int a, int b) {
        set[root(set, a)] = root(set, b);
    }

    private static int root(int[] set, int i) {
        while (set[i] != i) {
            i = set[i] = set[set[i]];
        }
        return i;
    }

    private static boolean passive(Element e) {
        return e.emf == 0 && e.flow == Flow.BOTH;
    }

    /** What an ohmmeter shows between two nodes when all batteries and generators are taken out. */
    public double ohms(int from, int to) {
        if (from == to) {
            return 0;
        }
        if (!joined(from, to, true)) {
            return Double.POSITIVE_INFINITY;
        }
        Grid test = new Grid(nodes);
        for (Element e : elements) {
            if (passive(e)) {
                test.elements.add(e);
            }
        }
        // an ohmmeter works with direct current, so it sees nothing but the copper of a transformer
        for (Coupling k : couplings) {
            test.resistor(k.a, k.b, WINDING);
            test.resistor(k.c, k.d, WINDING);
        }
        // one volt behind one ohm: the voltage that is left tells the resistance
        test.source(from, to, 1, 1, Flow.BOTH);
        test.solve();
        double left = Math.clamp(test.volts(from, to), 0, 1 - 1e-9);
        return left / (1 - left);
    }

    /**
     * The equations while they are put together: conductance to each neighbour, and the current that is fed in.
     * Every node has only a few neighbours, so plain arrays that are searched from the start beat hash maps.
     */
    private static final class Equations {
        final double[] diagonal, right;
        final int[][] to;
        final double[][] by;
        final int[] count;

        Equations(int size) {
            diagonal = new double[size];
            right = new double[size];
            to = new int[size][4];
            by = new double[size][4];
            count = new int[size];
            Arrays.fill(diagonal, LEAK);
        }

        void link(int from, int other, double g) {
            int[] near = to[from];
            int n = count[from];
            for (int i = 0; i < n; i++) {
                if (near[i] == other) {
                    by[from][i] += g;
                    return;
                }
            }
            if (n == near.length) {
                to[from] = near = Arrays.copyOf(near, n * 2);
                by[from] = Arrays.copyOf(by[from], n * 2);
            }
            near[n] = other;
            by[from][n] = g;
            count[from]++;
        }

        void unlink(int from, int other) {
            int[] near = to[from];
            for (int i = 0; i < count[from]; i++) {
                if (near[i] == other) {
                    int last = --count[from];
                    near[i] = near[last];
                    by[from][i] = by[from][last];
                    return;
                }
            }
        }

        void element(int a, int b, double emf, double ohms) {
            double g = 1 / ohms;
            diagonal[a] += g;
            diagonal[b] += g;
            link(a, b, g);
            link(b, a, g);
            right[a] += g * emf;
            right[b] -= g * emf;
        }

        /** {@code gain} volts between c and d for each volt between a and b, less {@code drop}. */
        void windings(int a, int b, int c, int d, double gain, double drop, double ohms) {
            int[] at = {a, b, c, d};
            double[] turns = {gain, -gain, -1, 1};
            for (int i = 0; i < 4; i++) {
                right[at[i]] += turns[i] * drop / ohms;
                for (int j = 0; j < 4; j++) {
                    double g = turns[i] * turns[j] / ohms;
                    if (at[i] == at[j]) {
                        diagonal[at[i]] += g;
                    } else {
                        link(at[i], at[j], -g);
                    }
                }
            }
        }
    }

    private double[] eliminate(int size) {
        Equations equations = new Equations(size);
        boolean waves = size > nodes;
        for (int i = 0; i < elements.size(); i++) {
            Element e = elements.get(i);
            if (off[i] || e.a == e.b) {
                continue;
            }
            if (!e.alternating()) {
                equations.element(e.a, e.b, e.emf, e.ohms);
            }
            if (waves) {
                equations.element(nodes + e.a, nodes + e.b, e.alternating() ? e.emf : 0, e.ohms);
            }
        }
        for (Coupling k : couplings) {
            if (waves) {
                equations.windings(nodes + k.a, nodes + k.b, nodes + k.c, nodes + k.d, 1 / k.ratio, 0, k.ohms);
            }
        }
        for (int i = 0; i < gain.length; i++) {
            if (gain[i] != 0) {
                Bridge k = bridges.get(i);
                int layer = direct[i] ? 0 : nodes;
                equations.windings(layer + k.a, layer + k.b, k.c, k.d, gain[i], PowerMath.DIODES, k.ohms);
            }
        }
        double[] diagonal = equations.diagonal, right = equations.right;
        int[] count = equations.count;
        // the node with the fewest neighbours goes first; degree and node share one number
        PriorityQueue<Long> queue = new PriorityQueue<>(size);
        for (int i = 0; i < size; i++) {
            queue.add((long) count[i] << 32 | i);
        }
        int[] order = new int[size];
        boolean[] done = new boolean[size];
        for (int n = 0; n < size; ) {
            long next = queue.poll();
            int k = (int) next;
            if (done[k] || next >> 32 != count[k]) {
                continue; // an entry from before its neighbours changed
            }
            done[k] = true;
            order[n++] = k;
            int[] around = equations.to[k];
            double[] by = equations.by[k];
            for (int i = 0; i < count[k]; i++) {
                int a = around[i], before = count[a];
                double share = by[i] / diagonal[k];
                diagonal[a] -= share * by[i];
                right[a] += share * right[k];
                equations.unlink(a, k);
                for (int j = 0; j < count[k]; j++) {
                    if (j != i) {
                        equations.link(a, around[j], share * by[j]);
                    }
                }
                if (count[a] != before) {
                    queue.add((long) count[a] << 32 | a);
                }
            }
        }
        double[] v = new double[size];
        for (int n = size - 1; n >= 0; n--) {
            int k = order[n];
            double sum = right[k];
            for (int i = 0; i < count[k]; i++) {
                sum += equations.by[k][i] * v[equations.to[k][i]];
            }
            v[k] = sum / diagonal[k];
        }
        return v;
    }
}
