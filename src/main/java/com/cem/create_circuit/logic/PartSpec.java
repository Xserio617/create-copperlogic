package com.cem.create_circuit.logic;

import java.util.List;

public record PartSpec(String id, Category category, int w, int h, List<Port> ports, int cost, int defaultParam) {

    public enum Category { LOGIC, WIRING, MEMORY, MATH, TIME, PANEL, ANALOG, WORLD, LINK, COMPUTER, CHIP }

    public PartSpec {
        ports = List.copyOf(ports);
    }

    public int width(int rot) {
        return (rot & 1) == 0 ? w : h;
    }

    public int height(int rot) {
        return (rot & 1) == 0 ? h : w;
    }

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
