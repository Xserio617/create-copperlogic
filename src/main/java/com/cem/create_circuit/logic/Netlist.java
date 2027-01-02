package com.cem.create_circuit.logic;

import java.util.List;

public final class Netlist {

    public enum Level { ERROR, WARNING }

    public record Issue(Level level, String key, int x, int y, String detail) {
    }

    public record Node(Part part, PartSpec spec, int[] in, int[] out, int top) {
    }

    public final List<Node> nodes;
    public final int nets;
    public final int[] width;
    public final List<Issue> issues;

    public final int[][] cellNet;

    public final int[][] portNet;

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
