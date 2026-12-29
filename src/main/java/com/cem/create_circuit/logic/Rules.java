package com.cem.create_circuit.logic;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * "If the store falls below 20 %, give redstone until 90 %": sentences that become a real circuit.
 *
 * <p>Rules that drive the same redstone side or lamp are joined with "or". For a speed controller the
 * upper rule wins.
 */
public final class Rules {

    /** Order is stored in designs; only append. */
    public enum When {
        FILL(0, 100), COUNT(7, 255), FLUID(1, 100), ENERGY(2, 100), SPEED(3, 255), LIGHT(8, 15),
        REDSTONE(-1, 0), BUTTON(-1, 0), TIME(-1, 3600), WIRELESS(-1, 0);

        /** Mode of the sensor part, or -1 when no sensor is needed. */
        public final int mode;
        public final int max;

        When(int mode, int max) {
            this.mode = mode;
            this.max = max;
        }

        public boolean measured() {
            return mode >= 0;
        }

        public boolean percent() {
            return this == FILL || this == FLUID || this == ENERGY;
        }

        /** True for things that happen in a moment and need a result with a duration. */
        public boolean moment() {
            return this == BUTTON || this == TIME;
        }
    }

    /** Order is stored in designs; only append. */
    public enum Then { REDSTONE, WIRELESS, SPEED, LAMP }

    /**
     * @param side    side of the board, as in the parts that touch the world
     * @param above   measured: at least {@code value}, otherwise below it; signals: on, otherwise off
     * @param value   limit, or seconds for {@link When#TIME}
     * @param release measured: the value that ends the condition; the same as {@code value} for "right away"
     * @param link    the two items of a wireless signal
     */
    public record Condition(When when, int side, boolean above, int value, int release, String link) {

        public Condition {
            value = when == When.TIME ? Math.clamp(value, 1, when.max) : Math.clamp(value, when.measured() ? 1 : 0, Math.max(0, when.max));
            release = !when.measured() ? 0 : above ? Math.clamp(release, 0, value) : Math.clamp(release, value, when.max);
            side = Math.clamp(side, 0, 7);
            link = when == When.WIRELESS ? link : "";
        }
    }

    /** @param value speed in RPM, or the colour of the lamp */
    public record Result(Then then, int side, int value, String link) {

        public Result {
            value = then == Then.SPEED ? Math.clamp(value, 0, 255) : then == Then.LAMP ? value & 7 : 0;
            side = Math.clamp(side, 0, 7);
            link = then == Then.WIRELESS ? link : "";
        }
    }

    /** @param hold seconds the result lasts after the conditions come true; 0 for as long as they are true */
    public record Rule(boolean any, List<Condition> conditions, Result result, int hold) {

        public Rule {
            conditions = List.copyOf(conditions);
            hold = Math.clamp(hold, conditions.stream().anyMatch(c -> c.when.moment()) ? 1 : 0, MAX_HOLD);
        }
    }

    /**
     * A finished circuit and where its rules can be read back.
     *
     * @param values part whose output is the measured value or signal, for every condition of every rule
     * @param truths part whose output says whether the condition holds
     * @param active part whose output says whether the rule is working
     */
    public record Plan(Design design, int[][] values, int[][] truths, int[] active) {
    }

    public static final int MAX_RULES = 4;
    public static final int MAX_CONDITIONS = 3;
    public static final int MAX_HOLD = 600;
    public static final int MAX_BYTES = 4096;
    private static final int VERSION = 1;

    private Rules() {
    }

    // storage

    public static byte[] toBytes(List<Rule> rules) {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(buffer)) {
            out.writeByte(VERSION);
            out.writeByte(rules.size());
            for (Rule r : rules) {
                out.writeBoolean(r.any);
                out.writeShort(r.hold);
                out.writeByte(r.conditions.size());
                for (Condition c : r.conditions) {
                    out.writeByte(c.when.ordinal());
                    out.writeByte(c.side);
                    out.writeBoolean(c.above);
                    out.writeShort(c.value);
                    out.writeShort(c.release);
                    out.writeUTF(c.link);
                }
                out.writeByte(r.result.then.ordinal());
                out.writeByte(r.result.side);
                out.writeShort(r.result.value);
                out.writeUTF(r.result.link);
            }
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return buffer.toByteArray();
    }

    /** The rules of a design; empty when it has none or they cannot be read. */
    public static List<Rule> of(Design design) {
        if (design == null || design.rules.length == 0) {
            return List.of();
        }
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(design.rules))) {
            int version = in.readUnsignedByte();
            int count = in.readUnsignedByte();
            if (version != VERSION || count > MAX_RULES) {
                return List.of();
            }
            List<Rule> rules = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                boolean any = in.readBoolean();
                int hold = in.readUnsignedShort();
                int n = in.readUnsignedByte();
                if (n < 1 || n > MAX_CONDITIONS) {
                    return List.of();
                }
                List<Condition> conditions = new ArrayList<>();
                for (int k = 0; k < n; k++) {
                    conditions.add(new Condition(When.values()[in.readUnsignedByte()], in.readUnsignedByte(), in.readBoolean(),
                            in.readUnsignedShort(), in.readUnsignedShort(), in.readUTF()));
                }
                rules.add(new Rule(any, conditions, new Result(Then.values()[in.readUnsignedByte()], in.readUnsignedByte(),
                        in.readUnsignedShort(), in.readUTF()), hold));
            }
            return rules;
        } catch (IOException | RuntimeException e) {
            return List.of();
        }
    }

    // circuit

    /** A part before it has a place. */
    private static final class Node {
        final String type;
        final int param;
        final String text;
        final List<String> ports = new ArrayList<>();
        final List<Node> from = new ArrayList<>();
        String label = "";
        int column;
        int x, y, w, h;

        Node(String type, int param, String text) {
            this.type = type;
            this.param = param;
            this.text = text;
        }

        boolean same(Node o) {
            return type.equals(o.type) && param == o.param && text.equals(o.text) && ports.equals(o.ports) && from.equals(o.from);
        }

        String output() {
            return Parts.get(type).ports().stream().filter(Port::output).findFirst().orElseThrow().name();
        }
    }

    private static final class Graph {
        final List<Node> nodes = new ArrayList<>();

        /** Inputs are pairs of a port name and the part that feeds it. Equal parts are only built once. */
        Node add(String type, int param, String text, Object... inputs) {
            Node n = new Node(type, param, text);
            for (int i = 0; i < inputs.length; i += 2) {
                n.ports.add((String) inputs[i]);
                n.from.add((Node) inputs[i + 1]);
            }
            for (Node o : nodes) {
                if (o.same(n)) {
                    return o;
                }
            }
            nodes.add(n);
            return n;
        }

        Node join(String gate, List<Node> list) {
            Node sum = list.getFirst();
            for (Node n : list.subList(1, list.size())) {
                if (n != sum) {
                    sum = add(gate, 0, "", "A", sum, "B", n);
                }
            }
            return sum;
        }
    }

    private static Node source(Graph g, Condition c) {
        return switch (c.when) {
            case REDSTONE -> g.add("rs_in", c.side, "");
            case WIRELESS -> g.add("link_in", 0, c.link);
            case BUTTON -> g.add("button", 10, "");
            // a clock counts half periods
            case TIME -> g.add("clock", c.value * 10, "", "EN", g.add("const1", 1, ""));
            default -> g.add("sensor", c.side | c.when.mode << 3, "");
        };
    }

    private static Node truth(Graph g, Condition c, Node source) {
        if (c.when.measured()) {
            Node limit = c.release == c.value ? g.add("threshold", c.value, "", "A", source)
                    : g.add("hysteresis", c.above ? c.release | c.value << 8 : c.value - 1 | c.release << 8 | Sim.STARTS_ON, "", "A", source);
            return c.above ? limit : g.add("not", 0, "", "A", limit);
        }
        return switch (c.when) {
            case REDSTONE, WIRELESS -> c.above ? source : g.add("not", 0, "", "A", source);
            case TIME -> g.add("pulse", 1, "", "A", source);
            default -> source;
        };
    }

    /** Draws the circuit; the rules are stored in the design. */
    public static Plan plan(String name, List<Rule> rules) {
        if (rules.isEmpty() || rules.size() > MAX_RULES) {
            throw new IllegalArgumentException("rules: " + rules.size());
        }
        Graph g = new Graph();
        Node[][] values = new Node[rules.size()][];
        Node[][] truths = new Node[rules.size()][];
        Node[] active = new Node[rules.size()];
        for (int i = 0; i < rules.size(); i++) {
            Rule r = rules.get(i);
            int n = r.conditions.size();
            if (n < 1 || n > MAX_CONDITIONS) {
                throw new IllegalArgumentException("conditions: " + n);
            }
            values[i] = new Node[n];
            truths[i] = new Node[n];
            for (int k = 0; k < n; k++) {
                values[i][k] = source(g, r.conditions.get(k));
                truths[i][k] = truth(g, r.conditions.get(k), values[i][k]);
            }
            active[i] = g.join(r.any ? "or" : "and", Arrays.asList(truths[i]));
            if (r.hold > 0) {
                active[i] = g.add("pulse", r.hold * 20, "", "A", active[i]);
            }
        }
        boolean[] done = new boolean[rules.size()];
        for (int i = 0; i < rules.size(); i++) {
            if (done[i]) {
                continue;
            }
            Result result = rules.get(i).result;
            List<Integer> same = new ArrayList<>();
            for (int k = i; k < rules.size(); k++) {
                Result o = rules.get(k).result;
                if (o.then == result.then && o.link.equals(result.link)
                        && (result.then == Then.LAMP ? o.value == result.value : o.side == result.side)) {
                    same.add(k);
                    done[k] = true;
                }
            }
            if (result.then == Then.SPEED) {
                Node speed = null;
                for (int k : same.reversed()) {
                    Node rpm = g.add("const8", rules.get(k).result.value, "");
                    speed = speed == null ? g.add("mux8", 0, "", "B", rpm, "S", active[k])
                            : g.add("mux8", 0, "", "A", speed, "B", rpm, "S", active[k]);
                }
                g.add("speed_out", result.side, "", "RPM", speed);
                continue;
            }
            Node on = g.join("or", same.stream().map(k -> active[k]).toList());
            switch (result.then) {
                case REDSTONE -> g.add("rs_out", result.side, "", "A", on);
                case WIRELESS -> g.add("link_out", 0, result.link, "A", on);
                default -> g.add("led", result.value, "", "A", on);
            }
        }
        Map<Node, Integer> index = new IdentityHashMap<>();
        Design design = draw(name, g.nodes, index);
        design.rules = toBytes(rules);
        return new Plan(design, indices(values, index), indices(truths, index), indices(new Node[][]{active}, index)[0]);
    }

    private static int[][] indices(Node[][] nodes, Map<Node, Integer> index) {
        return Arrays.stream(nodes).map(row -> Arrays.stream(row).mapToInt(index::get).toArray()).toArray(int[][]::new);
    }

    // drawing

    private static Design draw(String name, List<Node> nodes, Map<Node, Integer> index) {
        int last = 0;
        for (Node n : nodes) {
            PartSpec spec = Parts.get(n.type);
            n.w = spec.width(0);
            n.h = spec.height(0);
            n.column = n.from.stream().mapToInt(f -> f.column + 1).max().orElse(0);
            last = Math.max(last, n.column);
        }
        for (Node n : nodes) {
            if (Parts.get(n.type).ports().stream().noneMatch(Port::output)) {
                n.column = last;
            }
        }
        for (Node n : nodes) {
            // constants stand right in front of what they feed
            if (n.type.startsWith("const")) {
                n.column = nodes.stream().filter(o -> o.from.contains(n)).mapToInt(o -> o.column - 1).min().orElse(0);
            }
        }
        // the clock's constant needs a column of its own
        if (nodes.stream().anyMatch(n -> n.column < 0)) {
            nodes.forEach(n -> n.column++);
            last++;
        }
        IllegalStateException problem = null;
        for (int size = 0; size < Design.SIZES.length; size++) {
            for (int gap = 6; gap >= 3; gap--) {
                if (!place(nodes, last + 1, gap, Design.SIZES[size][0], Design.SIZES[size][1])) {
                    continue;
                }
                try {
                    Draft d = new Draft(name, size, Examples.SOURCE);
                    index.clear();
                    Map<Node, Part> parts = new IdentityHashMap<>();
                    for (Node n : nodes) {
                        index.put(n, d.design.parts.size());
                        parts.put(n, d.add(n.type, n.x, n.y).param(n.param).text(n.text).label(n.label));
                    }
                    for (Node n : nodes) {
                        for (int i = 0; i < n.from.size(); i++) {
                            d.wire(parts.get(n.from.get(i)), n.from.get(i).output(), parts.get(n), n.ports.get(i));
                        }
                    }
                    return d.design;
                } catch (IllegalStateException e) {
                    problem = e; // no way through: more room on the next try
                }
            }
        }
        throw problem != null ? problem : new IllegalStateException("rules do not fit on a board");
    }

    /** Columns from left to right, every part as close as possible to the height of what feeds it. */
    private static boolean place(List<Node> nodes, int columns, int gap, int width, int height) {
        int[] widths = new int[columns];
        for (Node n : nodes) {
            widths[n.column] = Math.max(widths[n.column], n.w);
        }
        int total = Arrays.stream(widths).sum() + gap * (columns - 1);
        if (total > width - 2) {
            return false;
        }
        int x = (width - total) / 2;
        for (int c = 0; c < columns; c++) {
            List<Node> column = new ArrayList<>();
            for (Node n : nodes) {
                if (n.column == c) {
                    n.x = x;
                    column.add(n);
                }
            }
            int used = column.stream().mapToInt(n -> n.h).sum();
            int spare = height - 2 - used;
            if (spare < column.size() - 1) {
                return false;
            }
            int space = Math.max(1, spare / (column.size() + 1));
            int even = 1 + space;
            for (Node n : column) {
                List<Node> fed = n.from.stream().filter(f -> f.column < n.column).toList();
                n.y = fed.isEmpty() ? even : (int) Math.round(fed.stream().mapToDouble(f -> f.y + f.h / 2.0).average().orElse(0) - n.h / 2.0);
                even += n.h + space;
            }
            column.sort((a, b) -> Integer.compare(a.y, b.y));
            int distance = Math.min(space, 2);
            int free = 1;
            for (Node n : column) {
                n.y = Math.max(n.y, free);
                free = n.y + n.h + distance;
            }
            int limit = height - 1;
            for (Node n : column.reversed()) {
                n.y = Math.min(n.y, limit - n.h);
                limit = n.y - distance;
            }
            if (column.stream().anyMatch(n -> n.y < 1)) {
                return false;
            }
            x += widths[c] + gap;
        }
        return true;
    }

    // ready-made rules

    /**
     * A finished answer to a common wish.
     *
     * @param rules   empty when the wish needs a circuit that rules cannot describe
     * @param example the circuit in {@link Examples} for that case
     */
    public record Template(String id, List<Rule> rules, String example) {
    }

    private static final int ANY = 0, BACK = 1;

    public static final List<Template> TEMPLATES = List.of(
            template("store_keeper", new Condition(When.FILL, ANY, false, 20, 90, ""), redstone(), 0),
            template("tank_keeper", new Condition(When.FLUID, ANY, false, 30, 90, ""), redstone(), 0),
            template("door_timer", new Condition(When.BUTTON, ANY, true, 0, 0, ""), redstone(), 5),
            template("farm_timer", new Condition(When.TIME, ANY, true, 60, 0, ""), redstone(), 2),
            template("stock_alarm", new Condition(When.COUNT, ANY, false, 64, 64, ""), new Result(Then.LAMP, ANY, 0, ""), 0),
            template("remote_switch", new Condition(When.WIRELESS, ANY, true, 0, 0, "minecraft:redstone|minecraft:lantern"), redstone(), 0),
            new Template("speed_dial", List.of(), "speed_dial"),
            new Template("combination_lock", List.of(), "combination_lock"));

    private static Result redstone() {
        return new Result(Then.REDSTONE, ANY, 0, "");
    }

    private static Template template(String id, Condition condition, Result result, int hold) {
        return new Template(id, List.of(new Rule(false, List.of(condition), result, hold)), "");
    }

    /** What a player starts with after "add a rule". */
    public static Rule fresh() {
        return TEMPLATES.getFirst().rules.getFirst();
    }

    /** What a condition starts with when its kind is chosen. */
    public static Condition fresh(When when) {
        return switch (when) {
            case FILL, FLUID, ENERGY -> new Condition(when, ANY, false, 20, 90, "");
            case COUNT -> new Condition(when, ANY, false, 64, 64, "");
            case SPEED -> new Condition(when, ANY, false, 16, 16, "");
            case LIGHT -> new Condition(when, ANY, false, 8, 8, "");
            case REDSTONE -> new Condition(when, BACK, true, 0, 0, "");
            case TIME -> new Condition(when, ANY, true, 60, 0, "");
            case WIRELESS -> new Condition(when, ANY, true, 0, 0, "minecraft:redstone|minecraft:lantern");
            case BUTTON -> new Condition(when, ANY, true, 0, 0, "");
        };
    }

    /**
     * True when a rule listens on a side where the card itself gives redstone; the signal could then
     * hold itself on.
     */
    public static boolean feedsItself(List<Rule> rules) {
        for (Rule r : rules) {
            for (Condition c : r.conditions) {
                if (c.when == When.REDSTONE && rules.stream().anyMatch(o -> o.result.then == Then.REDSTONE
                        && (c.side == ANY || o.result.side == ANY || c.side == o.result.side))) {
                    return true;
                }
            }
        }
        return false;
    }
}
