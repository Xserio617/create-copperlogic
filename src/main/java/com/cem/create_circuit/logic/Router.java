package com.cem.create_circuit.logic;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.PriorityQueue;

/** Finds a trace between two points on both copper layers, going around parts and foreign nets. */
public final class Router {

    /** One cell of a path. */
    public record Step(int layer, int x, int y) {
    }

    private static final int STRAIGHT = 10, BEND = 14, VIA = 60;

    private Router() {
    }

    /**
     * Shortest path from a cell to another; both may be pins or existing copper. Copper that already
     * belongs to either end may be reused for free. Returns null when there is no way through.
     */
    public static List<Step> find(Design d, DesignSource source, int x0, int y0, int x1, int y1) {
        if (!d.inside(x0, y0) || !d.inside(x1, y1)) {
            return null;
        }
        Netlist nets = Compiler.compile(d, source);
        int cells = d.width * d.height;
        int from = d.index(x0, y0);
        int to = d.index(x1, y1);
        int a = netAt(nets, from);
        int b = netAt(nets, to);
        boolean[] body = new boolean[cells];
        boolean[] pin = pins(d, source);
        for (Part p : d.parts) {
            PartSpec s = Parts.resolve(p, source);
            if (s == null) {
                continue;
            }
            for (int y = p.y; y < Math.min(d.height, p.y + s.height(p.rot)); y++) {
                for (int x = p.x; x < Math.min(d.width, p.x + s.width(p.rot)); x++) {
                    body[d.index(x, y)] = true;
                }
            }
        }
        // state: cell + layer * cells, entered from direction 0..3 or 4 (start / via)
        int states = cells * 2;
        int[] dist = new int[states * 5];
        int[] prev = new int[states * 5];
        Arrays.fill(dist, Integer.MAX_VALUE);
        PriorityQueue<long[]> open = new PriorityQueue<>((p, q) -> Long.compare(p[0], q[0]));
        for (int layer = 0; layer < 2; layer++) {
            if (anchored(d, pin, layer, from) && free(d, nets, body, pin, layer, from, a, b, from, to)) {
                int s = (layer * cells + from) * 5 + 4;
                dist[s] = 0;
                prev[s] = -1;
                open.add(new long[]{0, s});
            }
        }
        while (!open.isEmpty()) {
            long[] top = open.poll();
            int s = (int) top[1];
            int cell = s / 5 % cells;
            int layer = s / 5 / cells;
            int came = s % 5;
            int x = cell % d.width;
            int y = cell / d.width;
            if (top[0] - estimate(x, y, x1, y1) > dist[s]) {
                continue;
            }
            if (cell == to && anchored(d, pin, layer, to)) {
                List<Step> path = new ArrayList<>();
                for (int i = s; i >= 0; i = prev[i]) {
                    path.add(new Step(i / 5 / cells, i / 5 % cells % d.width, i / 5 % cells / d.width));
                }
                Collections.reverse(path);
                return path;
            }
            for (int dir = 0; dir < 4; dir++) {
                int nx = x + Design.DX[dir];
                int ny = y + Design.DY[dir];
                if (!d.inside(nx, ny) || came < 4 && dir == (came + 2 & 3)) {
                    continue;
                }
                int n = d.index(nx, ny);
                if (!free(d, nets, body, pin, layer, n, a, b, from, to)) {
                    continue;
                }
                boolean reuse = (d.copper[layer][cell] & 1 << dir) != 0;
                // equal routes stay on the visible side
                int cost = reuse ? 1 : (came == 4 || came == dir ? STRAIGHT : BEND) + layer;
                relax(open, dist, prev, s, (layer * cells + n) * 5 + dir, dist[s] + cost, estimate(nx, ny, x1, y1));
            }
            // a pin joins the layers by itself, elsewhere a via is drilled
            boolean own = pin[cell] || (d.copper[0][cell] & Design.VIA) != 0;
            if ((own || !body[cell]) && free(d, nets, body, pin, layer ^ 1, cell, a, b, from, to)) {
                relax(open, dist, prev, s, ((layer ^ 1) * cells + cell) * 5 + 4, dist[s] + (own ? 1 : VIA),
                        estimate(x, y, x1, y1));
            }
        }
        return null;
    }

    /** Whether a trace end on this layer really touches what is at the cell. */
    private static boolean anchored(Design d, boolean[] pin, int layer, int cell) {
        return pin[cell] || d.copper[layer][cell] != 0 || d.copper[layer ^ 1][cell] == 0;
    }

    private static boolean[] pins(Design d, DesignSource source) {
        boolean[] pin = new boolean[d.width * d.height];
        for (Part p : d.parts) {
            PartSpec s = Parts.resolve(p, source);
            if (s != null) {
                for (Port port : s.ports()) {
                    int x = p.x + s.portX(port, p.rot);
                    int y = p.y + s.portY(port, p.rot);
                    if (d.inside(x, y)) {
                        pin[d.index(x, y)] = true;
                    }
                }
            }
        }
        return pin;
    }

    private static void relax(PriorityQueue<long[]> open, int[] dist, int[] prev, int from, int to, int cost, int rest) {
        if (cost < dist[to]) {
            dist[to] = cost;
            prev[to] = from;
            open.add(new long[]{cost + rest, to});
        }
    }

    private static int estimate(int x, int y, int x1, int y1) {
        return Math.abs(x - x1) + Math.abs(y - y1);
    }

    private static int netAt(Netlist nets, int cell) {
        return nets.cellNet[0][cell] >= 0 ? nets.cellNet[0][cell] : nets.cellNet[1][cell];
    }

    private static boolean free(Design d, Netlist nets, boolean[] body, boolean[] pin, int layer, int cell,
                                int a, int b, int from, int to) {
        int net = nets.cellNet[layer][cell];
        if (net >= 0 && net != a && net != b) {
            return false;
        }
        if (layer == Design.TOP && body[cell] && !pin[cell]) {
            return false;
        }
        // pins of the same net are fine to touch, but only the ends may be bare pins of open nets
        return !pin[cell] || cell == from || cell == to || net >= 0 && (net == a || net == b);
    }

    /** Draws a path returned by {@link #find}. */
    public static void draw(Design d, DesignSource source, List<Step> path) {
        boolean[] pin = pins(d, source);
        for (int i = 1; i < path.size(); i++) {
            Step p = path.get(i - 1);
            Step q = path.get(i);
            if (p.layer() != q.layer()) {
                if (!pin[d.index(q.x(), q.y())]) {
                    d.addVia(q.x(), q.y());
                }
                continue;
            }
            for (int dir = 0; dir < 4; dir++) {
                if (p.x() + Design.DX[dir] == q.x() && p.y() + Design.DY[dir] == q.y()) {
                    d.connect(p.layer(), p.x(), p.y(), dir);
                }
            }
        }
    }

    /** Connects two cells; false when no route exists. */
    public static boolean connect(Design d, DesignSource source, int x0, int y0, int x1, int y1) {
        List<Step> path = find(d, source, x0, y0, x1, y1);
        if (path == null) {
            return false;
        }
        draw(d, source, path);
        return true;
    }
}
