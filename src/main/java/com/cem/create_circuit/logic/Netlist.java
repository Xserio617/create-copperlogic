package com.cem.create_circuit.logic;

import java.util.List;

/** Flat, simulation-ready form of a design with all packaged chips expanded. */
public final class Netlist {

    public enum Level { ERROR, WARNING }

    /** A design problem; {@code key} is a translation suffix, {@code x}/{@code y} the cell to show. */
    public record Issue(Level level, String key, int x, int y, String detail) {
    }

    /** One primitive part. {@code top} is its index on the outer design, or -1 inside a chip. */
    public record Node(Part part, PartSpec spec, int[] in, int[] out, int top) {
    }

    public final List<Node> nodes;
    public final int nets;
    public final int[] width;
    public final List<Issue> issues;
    /** Net of every cell per layer on the outer design, -1 where there is neither copper nor a pin. */
    public final int[][] cellNet;
    /** Net of every port of every outer part. */
    public final int[][] portNet;

    /** Nets that carry a voltage because an analog part touches them. */
    public final boolean[] analog;

    Netlist(List<Node> nodes, int nets, int[] width, boolean[] analog, List<Issue> issues, int[][] cellNet, int[][] portNet) {
        this.nodes = nodes;
        this.nets = nets;
        this.width = width;
        this.analog = analog;
        this.issues = List.copyOf(issues);
        this.cellNet = cellNet;
        this.portNet = portNet;
    }

    public boolean hasErrors() {
        return issues.stream().anyMatch(i -> i.level() == Level.ERROR);
    }
}
