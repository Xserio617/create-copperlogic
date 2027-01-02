package com.cem.create_circuit.logic;

public final class Part {

    public static final byte[] NO_DATA = new byte[0];

    public String type;
    public int x;
    public int y;
    public int rot;

    public int param;

    public String label = "";

    public String text = "";

    public byte[] data = NO_DATA;

    public Part(String type, int x, int y) {
        this.type = type;
        this.x = x;
        this.y = y;
        PartSpec spec = Parts.get(type);
        if (spec != null) {
            this.param = spec.defaultParam();
        }
    }

    public Part label(String value) {
        this.label = value;
        return this;
    }

    public Part param(int value) {
        this.param = value;
        return this;
    }

    public Part text(String value) {
        this.text = value;
        return this;
    }

    public Part rot(int value) {
        this.rot = value & 3;
        return this;
    }

    public Part data(byte[] value) {
        this.data = value;
        return this;
    }

    public Part copy() {
        Part p = new Part(type, x, y);
        p.rot = rot;
        p.param = param;
        p.label = label;
        p.text = text;
        p.data = data.clone();
        return p;
    }

    public boolean isChip() {
        return type.startsWith(Parts.CHIP_PREFIX);
    }

    public String chipRef() {
        return type.substring(Parts.CHIP_PREFIX.length());
    }
}
