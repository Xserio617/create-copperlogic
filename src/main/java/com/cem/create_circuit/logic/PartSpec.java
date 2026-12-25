package com.cem.create_circuit.logic;

import java.util.List;

/** Immutable description of a part type: its footprint, its ports and what it costs to build. */
public record PartSpec(String id, Category category, int w, int h, List<Port> ports, int cost, int defaultParam) {

    public enum Category { LOGIC, WIRING, MEMORY, MATH, TIME, PANEL, ANALOG, WORLD, LINK, COMPUTER, CHIP }

    public PartSpec {
        ports = List.copyOf(ports);
    }

    /** Footprint width after rotating by {@code rot} quarter turns. */
    public int width(int rot) {
        return (rot & 1) == 0 ? w : h;
    }

    public int height(int rot) {
        return (rot & 1) == 0 ? h : w;
    }

    /** Port cell after rotation, still relative to the part origin. */
    public int portX(Port p, int rot) {
        return switch (rot & 3) {
            case 1 -> h - 1 - p.y();
            case 2 -> w - 1 - p.x();
            case 3 -> p.y();
            default -> p.x();
        };
    }

    public int portY(Port p, int rot) {
        return switch (rot & 3) {
            case 1 -> p.x();
            case 2 -> h - 1 - p.y();
            case 3 -> w - 1 - p.x();
            default -> p.y();
        };
    }

    public int inputs() {
        int n = 0;
        for (Port p : ports) {
            if (!p.output()) {
                n++;
            }
        }
        return n;
    }
}
