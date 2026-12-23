package com.cem.create_circuit.logic;

/** Small helper for drawing designs from code; every connection is routed like a player's would be. */
public final class Draft {

    public final Design design;
    private final DesignSource source;

    public Draft(String name, int size, DesignSource source) {
        this.design = new Design(size);
        this.design.name = name;
        this.source = source;
    }

    public Part add(String type, int x, int y) {
        Part p = new Part(type, x, y);
        if (!design.fits(p, source, null)) {
            throw new IllegalStateException(design.name + ": " + type + " does not fit at " + x + "," + y);
        }
        design.parts.add(p);
        return p;
    }

    private int[] cell(Part p, String port) {
        PartSpec spec = Parts.resolve(p, source);
        for (Port q : spec.ports()) {
            if (q.name().equals(port)) {
                return new int[]{p.x + spec.portX(q, p.rot), p.y + spec.portY(q, p.rot)};
            }
        }
        throw new IllegalStateException(p.type + " has no port " + port);
    }

    public Draft wire(Part a, String from, Part b, String to) {
        int[] p = cell(a, from);
        int[] q = cell(b, to);
        if (!Router.connect(design, source, p[0], p[1], q[0], q[1])) {
            throw new IllegalStateException(design.name + ": no route " + a.type + "." + from + " - " + b.type + "." + to);
        }
        return this;
    }

    /** Hangs a named net tag on a port; equal names are connected. */
    public Draft tag(Part p, String port, String name) {
        PartSpec spec = Parts.resolve(p, source);
        Port q = spec.ports().stream().filter(o -> o.name().equals(port)).findFirst().orElseThrow();
        int[] c = cell(p, port);
        boolean right = q.output();
        String type = q.width() == 1 ? "tag" : "tag" + q.width();
        Part t = new Part(type, right ? c[0] + 2 : c[0] - 4, c[1]).rot(right ? 0 : 2).label(name);
        if (!design.fits(t, source, null)) {
            throw new IllegalStateException(design.name + ": tag " + name + " does not fit at " + t.x + "," + t.y);
        }
        design.parts.add(t);
        return wire(p, port, t, "N");
    }
}
