package com.cem.create_circuit.logic;

import com.cem.create_circuit.logic.Netlist.Issue;
import com.cem.create_circuit.logic.Netlist.Level;
import com.cem.create_circuit.logic.Netlist.Node;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class Compiler {

    public static final int MAX_DEPTH = 12;
    public static final int MAX_NODES = 24_000;
    private static final int MAX_NETS = 1_000_000;

    public static final int MAX_LARGE = 16;
    private static final java.util.Set<String> LARGE = java.util.Set.of("ram16", "mcu16", "picture16");

    private static final Set<String> OPTIONAL = Set.of(
            "EN", "RUN", "ON", "RST", "R", "LD", "CI", "PG", "CLR", "REV", "IN0", "IN1");

    private record Local(Design design, PartSpec[] specs, int[][] portNet, int nets, int[][] cellNet) {
    }

    private final DesignSource source;
    private final Map<String, Local> cache = new HashMap<>();
    private final List<Node> nodes = new ArrayList<>();
    private final List<Issue> issues = new ArrayList<>();
    private int[] parent = new int[256];
    private int count;
    private int instances;
    private boolean overflow;

    private Compiler(DesignSource source) {
        this.source = source;
    }

    public static Netlist compile(Design design, DesignSource source) {
        return new Compiler(source).run(design);
    }

    private Netlist run(Design design) {
        Local top = local(design);
        int base = instantiate(top, 0, null);
        if (overflow) {
            issues.add(new Issue(Level.ERROR, "too_big", 0, 0, ""));
            nodes.clear();
        }

        int[] number = new int[count];
        int[] byRoot = new int[count];
        Arrays.fill(byRoot, -1);
        int nets = 0;
        for (int i = 0; i < count; i++) {
            int r = root(parent, i);
            if (byRoot[r] < 0) {
                byRoot[r] = nets++;
            }
            number[i] = byRoot[r];
        }
        int[] width = new int[nets], least = new int[nets];
        boolean[] wide = new boolean[nets];
        Arrays.fill(least, 16);
        for (Node n : nodes) {
            remap(n.in(), number);
            remap(n.out(), number);
            int in = 0;
            int out = 0;
            for (Port p : n.spec().ports()) {
                int net = p.output() ? n.out()[out++] : n.in()[in++];
                width[net] = Math.max(width[net], p.width());
                least[net] = Math.min(least[net], p.width());
                wide[net] |= p.output() && p.width() == 16;
            }
        }
        int[][] portNet = new int[design.parts.size()][];
        for (int i = 0; i < portNet.length; i++) {
            int[] src = top.portNet[i];
            portNet[i] = new int[src.length];
            for (int k = 0; k < src.length; k++) {
                portNet[i][k] = number[base + src[k]];
                int w = top.specs[i].ports().get(k).width();
                width[portNet[i][k]] = Math.max(width[portNet[i][k]], w);
                least[portNet[i][k]] = Math.min(least[portNet[i][k]], w);
            }
        }
        for (int i = 0; i < nets; i++) {
            if (width[i] == 16 && least[i] == 8 && !wide[i]) {
                width[i] = 8;
            }
        }
        if (nodes.stream().filter(n -> LARGE.contains(n.part().type)).count() > MAX_LARGE) {
            issues.add(new Issue(Level.ERROR, "memory_big", 0, 0, String.valueOf(MAX_LARGE)));
            nodes.clear();
        }
        int[][] cells = new int[2][design.width * design.height];
        for (int layer = 0; layer < 2; layer++) {
            for (int i = 0; i < cells[layer].length; i++) {
                int net = top.cellNet[layer][i];
                cells[layer][i] = net < 0 ? -1 : number[base + net];
            }
        }
        Analog.Layout layout = new Analog.Layout(nodes, nets);
        if (layout.tooBig()) {
            issues.add(new Issue(Level.ERROR, "analog_big", 0, 0, String.valueOf(Analog.MAX_NETS)));
        }
        check(design, top, portNet, nets, width, layout.analog);
        return new Netlist(nodes, nets, width, layout.analog, issues, cells, portNet);
    }

    private static void remap(int[] nets, int[] number) {
        for (int i = 0; i < nets.length; i++) {
            nets[i] = number[nets[i]];
        }
    }

    // ##one-drawing

    private Local local(Design d) {
        int cells = d.width * d.height;
        int[] uf = new int[cells * 2];
        for (int i = 0; i < uf.length; i++) {
            uf[i] = i;
        }
        for (int layer = 0; layer < 2; layer++) {
            for (int i = 0; i < cells; i++) {
                int v = d.copper[layer][i];
                if ((v & Design.E) != 0) {
                    join(uf, layer * cells + i, layer * cells + i + 1);
                }
                if ((v & Design.S) != 0) {
                    join(uf, layer * cells + i, layer * cells + i + d.width);
                }
                if (layer == 0 && (v & Design.VIA) != 0) {
                    join(uf, i, cells + i);
                }
            }
        }
        PartSpec[] specs = new PartSpec[d.parts.size()];
        int[][] raw = new int[specs.length][];
        boolean[] pad = new boolean[cells];
        Map<String, Integer> tags = new HashMap<>();
        for (int i = 0; i < specs.length; i++) {
            Part p = d.parts.get(i);
            PartSpec spec = Parts.resolve(p, source);
            specs[i] = spec;
            if (spec == null) {
                raw[i] = new int[0];
                continue;
            }
            raw[i] = new int[spec.ports().size()];
            for (int k = 0; k < raw[i].length; k++) {
                Port port = spec.ports().get(k);

                int x = Math.min(d.width - 1, p.x + spec.portX(port, p.rot));
                int y = Math.min(d.height - 1, p.y + spec.portY(port, p.rot));
                int c = d.index(x, y);
                pad[c] = true;
                join(uf, c, cells + c);
                raw[i][k] = c;
            }
            if (p.type.startsWith("tag") && !p.label.isEmpty()) {
                Integer other = tags.putIfAbsent(p.label, raw[i][0]);
                if (other != null) {
                    join(uf, other, raw[i][0]);
                }
            }
        }
        int[] number = new int[uf.length];
        Arrays.fill(number, -1);
        int nets = 0;
        int[][] portNet = new int[specs.length][];
        for (int i = 0; i < specs.length; i++) {
            portNet[i] = new int[raw[i].length];
            for (int k = 0; k < raw[i].length; k++) {
                int r = root(uf, raw[i][k]);
                if (number[r] < 0) {
                    number[r] = nets++;
                }
                portNet[i][k] = number[r];
            }
        }
        int[][] cellNet = new int[2][cells];
        for (int layer = 0; layer < 2; layer++) {
            for (int i = 0; i < cells; i++) {
                if (d.copper[layer][i] == 0 && !pad[i]) {
                    cellNet[layer][i] = -1;
                    continue;
                }
                int r = root(uf, layer * cells + i);
                if (number[r] < 0) {
                    number[r] = nets++;
                }
                cellNet[layer][i] = number[r];
            }
        }
        return new Local(d, specs, portNet, nets, cellNet);
    }

    private static int root(int[] uf, int i) {
        while (uf[i] != i) {
            uf[i] = uf[uf[i]];
            i = uf[i];
        }
        return i;
    }

    private static void join(int[] uf, int a, int b) {
        uf[root(uf, a)] = root(uf, b);
    }

    // ##hierarchy

    private int instantiate(Local local, int depth, int[] outer) {
        int base = count;
        count += local.nets;
        if (count > parent.length) {
            parent = Arrays.copyOf(parent, Math.max(count, parent.length * 2));
        }
        for (int i = base; i < count; i++) {
            parent[i] = i;
        }
        if (outer != null) {
            int k = 0;
            for (int dir = 0; dir < 2; dir++) {
                for (Part pin : Parts.pins(local.design, dir == 1)) {
                    join(parent, base + local.portNet[local.design.parts.indexOf(pin)][0], outer[k++]);
                }
            }
        }
        for (int i = 0; i < local.specs.length && !overflow; i++) {
            Part part = local.design.parts.get(i);
            PartSpec spec = local.specs[i];

            if (++instances > MAX_NODES || depth >= MAX_DEPTH || count > MAX_NETS) {
                overflow = true;
                break;
            }
            if (spec == null) {
                if (depth > 0) {
                    issues.add(new Issue(Level.ERROR, "missing_inner", 0, 0, part.label));
                }
                continue;
            }
            int[] nets = new int[spec.ports().size()];
            for (int k = 0; k < nets.length; k++) {
                nets[k] = base + local.portNet[i][k];
            }
            if (part.isChip()) {
                Local inner = cache.get(part.chipRef());
                if (inner == null) {
                    inner = local(source.design(part.chipRef()));
                    cache.put(part.chipRef(), inner);
                }
                instantiate(inner, depth + 1, nets);
                continue;
            }
            if (part.type.startsWith("tag") || part.type.startsWith("pin_") && depth > 0) {
                continue;
            }
            int inputs = spec.inputs();
            nodes.add(new Node(part, spec, Arrays.copyOfRange(nets, 0, inputs),
                    Arrays.copyOfRange(nets, inputs, nets.length), depth == 0 ? i : -1));
        }
        return base;
    }

    // ##rule-check

    static boolean canFloat(String type) {
        return type.equals("tri") || type.equals("tri8");
    }

    private void check(Design design, Local top, int[][] portNet, int nets, int[] width, boolean[] analog) {
        int[] drivers = new int[nets];
        int[] floating = new int[nets];
        int[] pins = new int[nets];
        for (Node n : nodes) {
            for (int net : n.in()) {
                pins[net]++;
            }
            for (int net : n.out()) {
                pins[net]++;
                if (canFloat(n.part().type)) {
                    floating[net]++;
                } else {
                    drivers[net]++;
                }
            }
        }
        boolean[] reported = new boolean[nets];
        boolean[] mixed = new boolean[nets];
        for (int i = 0; i < portNet.length; i++) {
            Part p = design.parts.get(i);
            PartSpec spec = top.specs[i];
            if (spec == null) {
                issues.add(new Issue(Level.ERROR, "missing_chip", p.x, p.y, p.label));
                continue;
            }
            for (int k = 0; k < portNet[i].length; k++) {
                Port port = spec.ports().get(k);
                int net = portNet[i][k];
                int x = p.x + spec.portX(port, p.rot);
                int y = p.y + spec.portY(port, p.rot);
                if (width[net] > port.width() && !mixed[net]) {
                    mixed[net] = true;
                    issues.add(new Issue(Level.ERROR, "width", x, y, port.width() + " / " + width[net]));
                }
                if (drivers[net] > 1 && !reported[net]) {
                    reported[net] = true;
                    issues.add(new Issue(Level.ERROR, "short", x, y, port.name()));
                }
                boolean pin = p.type.startsWith("pin_") || p.type.startsWith("tag") || p.type.startsWith("merge");
                if (p.type.startsWith("counter") && k == 0 && drivers[portNet[i][3]] == 0) {
                    continue;
                }
                if (Analog.terminal(spec, port)) {
                    if (pins[net] == 1) {
                        issues.add(new Issue(Level.WARNING, "open_end", x, y, port.name()));
                    }
                    continue;
                }
                if (analog[net]) {
                    continue;
                }
                if (!port.output() && !pin && !OPTIONAL.contains(port.name())
                        && drivers[net] + floating[net] == 0 && !reported[net]) {
                    reported[net] = true;
                    issues.add(new Issue(Level.WARNING, "open", x, y, port.name()));
                }
            }
        }
    }
}
