package com.cem.create_circuit.logic;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Which parts of a card explain what it is doing: everything that touches the world and, for rule
 * cards, the parts behind each sentence. Server and client work it out alike, so only values travel.
 *
 * @param plan  null when the card was drawn by hand
 * @param parts indices into the design's parts, in the order the values are sent
 */
public record Readout(List<Rules.Rule> rules, Rules.Plan plan, int[] parts) {

    /** Hand-drawn cards show at most this many inputs and outputs. */
    public static final int MAX_PARTS = 16;

    private static final Map<String, Readout> CACHE = new ConcurrentHashMap<>();

    /** @param id content hash of the design */
    public static Readout of(String id, Design design) {
        if (CACHE.size() > 512) {
            CACHE.clear();
        }
        return CACHE.computeIfAbsent(id, i -> of(design));
    }

    static Readout of(Design design) {
        List<Rules.Rule> rules = Rules.of(design);
        Rules.Plan plan = rules.isEmpty() ? null : planOf(design, rules);
        Set<Integer> parts = new LinkedHashSet<>();
        if (plan != null) {
            for (int[][] table : new int[][][]{plan.values(), plan.truths(), {plan.active()}}) {
                for (int[] row : table) {
                    for (int p : row) {
                        parts.add(p);
                    }
                }
            }
        }
        for (int i = 0; i < design.parts.size() && (plan != null || parts.size() < MAX_PARTS); i++) {
            if (touchesWorld(design.parts.get(i).type)) {
                parts.add(i);
            }
        }
        return new Readout(plan == null ? List.of() : rules, plan, parts.stream().mapToInt(Integer::intValue).toArray());
    }

    /** The plan of the rules, but only if they really describe this circuit. */
    private static Rules.Plan planOf(Design design, List<Rules.Rule> rules) {
        try {
            Rules.Plan plan = Rules.plan(design.name, rules);
            return kinds(plan.design()).equals(kinds(design)) ? plan : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static List<String> kinds(Design d) {
        List<String> out = new ArrayList<>();
        for (Part p : d.parts) {
            out.add(p.type + " " + p.param + " " + p.text);
        }
        return out;
    }

    public static boolean input(String type) {
        return switch (type) {
            case "sensor", "rs_in", "rs_ain", "link_in", "bus_in", "data_in", "msg_in", "code_in" -> true;
            default -> false;
        };
    }

    public static boolean touchesWorld(String type) {
        return input(type) || switch (type) {
            case "rs_out", "rs_aout", "link_out", "link_aout", "speed_out", "bus_out", "msg_out", "code_out" -> true;
            default -> false;
        };
    }

    /** Position of a part in the sent values, or -1. */
    public int index(int part) {
        for (int i = 0; i < parts.length; i++) {
            if (parts[i] == part) {
                return i;
            }
        }
        return -1;
    }
}
