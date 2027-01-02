package com.cem.create_circuit.logic;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.BitSet;

public final class PictureChip {

    public static final int WIDTH = 160, HEIGHT = 100, VIEW = 84, FRAME = WIDTH * HEIGHT / 2;

    static final int X = 0, TOP = 1, BOTTOM = 2, TEXTURE = 3, U = 4, V = 5, STEP = 6, LIGHT = 7, TONE = 8, WIDE = 9,
            CAM_X = 10, CAM_Y = 11, ANGLE = 12, PLANE = 13, GRAIN = 14, GO = 15, FROM = 16, UNTIL = 17,
            FOG = 18, ABOVE = 19, ABOVE_PLANE = 20, GROUND = 21, GROUND_PLANE = 22, HOLE_ABOVE = 23, HOLE_GROUND = 24, SCALE = 25;
    private static final int REGISTERS = 26;
    static final int WALL = 1, FLAT = 2, FILL = 3, SHOW = 4, FIGURE = 5, PICTURE = 6, COLUMN = 7, OPENING = 8;

    static final int SKY = 128;

    static final int HOLE = -1;

    private static final int MIDDLE = WIDTH / 2, MIDDLE_ROW = VIEW / 2;

    public interface Art {
        int tone(int texture, int u, int v);
    }

    private final Art art;
    private final int[] registers = new int[REGISTERS];
    private final byte[] back = new byte[FRAME], front = new byte[FRAME];

    private final BitSet hidden = new BitSet(WIDTH * VIEW);

    private long cos, sin;

    PictureChip(Art art) {
        this.art = art;
        turn();
    }

    int write(int register, int value) {
        if (register < 0 || register >= REGISTERS) {
            return 0;
        }
        if (register != GO) {
            registers[register] = value & 0xFFFF;
            if (register == ANGLE) {
                turn();
            }
            return 0;
        }
        switch (value) {
            case WALL -> {
                return wall(registers[V], signed(TOP), signed(TOP), signed(BOTTOM), false);
            }
            case FIGURE -> {
                return picture(Math.max(0, signed(FROM)), Math.min(WIDTH, signed(UNTIL)), VIEW, true);
            }
            case COLUMN, OPENING -> {
                int painted = column(value == OPENING);
                registers[X] = registers[X] + grain() & 0xFFFF;
                return painted;
            }
            case PICTURE -> {
                return picture(0, WIDTH, HEIGHT, false);
            }
            case FLAT -> {
                return flat(registers[TEXTURE], signed(PLANE), signed(TOP), signed(BOTTOM), false);
            }
            case FILL -> {
                return fill();
            }
            case SHOW -> {
                show();
                hidden.clear();
            }
            default -> {
                // ##nothing-to-do
            }
        }
        return 0;
    }

    private int grain() {
        return Math.clamp(registers[GRAIN] & 255, 1, 16);
    }

    private void show() {
        int grain = grain(), steps = registers[GRAIN] >> 8 == 0 ? 15 : Math.clamp((registers[GRAIN] >> 8) - 1, 1, 15);
        if (grain == 1 && steps == 15) {
            System.arraycopy(back, 0, front, 0, FRAME);
            return;
        }
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                int column = x / grain, row = y / grain;
                int tone = (tone(back, column * grain, row * grain) * steps + ((column + row & 1) == 0 ? 4 : 11)) / 15 * 15 / steps;
                int at = (y * WIDTH + x) / 2;
                front[at] = (byte) ((x & 1) == 0 ? front[at] & 0x0F | tone << 4 : front[at] & 0xF0 | tone);
            }
        }
    }

    private void turn() {
        double angle = registers[ANGLE] * Math.PI / 32768;
        cos = Math.round(StrictMath.cos(angle) * 65536);
        sin = Math.round(StrictMath.sin(angle) * 65536);
    }

    private int signed(int register) {
        return (short) registers[register];
    }

    private int light() {
        return Math.min(15, registers[LIGHT]);
    }

    private int light(long far) {
        int light = light();
        return registers[FOG] == 0 ? light : (int) Math.max(Math.min(2, light), light - (far * registers[FOG] >> 8));
    }

    private int row(int plane) {
        return MIDDLE_ROW - (plane * registers[SCALE] >> 8);
    }

    private int column(boolean open) {
        int above = signed(ABOVE_PLANE), ground = signed(GROUND_PLANE), top = row(above), bottom = row(ground);
        int painted = flat(registers[GROUND], ground, bottom, VIEW, true);
        painted += registers[ABOVE] >= SKY ? sky(top) : flat(registers[ABOVE], above, 0, top, true);
        if (!open) {
            return painted + wall(0, top, top, bottom, true);
        }
        int hole = signed(HOLE_ABOVE), holeTop = Math.min(Math.max(row(hole), top), bottom), holeBottom = Math.max(row(signed(HOLE_GROUND)), holeTop);

        return painted + wall((hole - above) * 256, top, top, holeTop, true) + wall(0, holeBottom, holeBottom, bottom, true);
    }

    private boolean take(int x, int y) {
        int at = y * WIDTH + x;
        if (hidden.get(at)) {
            return false;
        }
        hidden.set(at);
        return true;
    }

    private int sky(int bottom) {
        int x = signed(X), to = Math.min(VIEW, bottom), painted = 0;
        for (int y = 0; x >= 0 && x < WIDTH && y < to; y++) {
            if (take(x, y)) {
                dot(x, y, Math.max(0, art.tone(registers[ABOVE] - SKY, registers[ANGLE] / 128 + x * 51 / 64 & 63, y * 195 >> 8)));
                painted++;
            }
        }
        return painted;
    }

    private int wall(int start, int top, int above, int bottom, boolean free) {
        int x = signed(X), from = Math.max(0, above), to = Math.min(VIEW, bottom), painted = 0;
        if (x < 0 || x >= WIDTH || from >= to) {
            return 0;
        }
        int texture = registers[TEXTURE], u = registers[U] & 63, light = light(registers[STEP] * (long) MIDDLE >> 8);
        for (int y = from; y < to; y++) {
            if (!free || take(x, y)) {
                long v = start + (long) (y - top) * registers[STEP] >> 8;
                dot(x, y, shade(Math.max(0, art.tone(texture, u, (int) (v & 63))), light));
                painted++;
            }
        }
        return painted;
    }

    private int picture(int least, int most, int rows, boolean figure) {
        int left = signed(X), top = signed(TOP), step = registers[STEP], texture = registers[TEXTURE];
        int light = figure ? light(step * (long) MIDDLE >> 8) : light();
        int first = Math.max(least, left), behind = Math.min(most, left + registers[WIDE]);
        int from = Math.max(0, top), to = Math.min(rows, signed(BOTTOM));
        if (first >= behind || from >= to) {
            return 0;
        }
        int grain = grain();
        for (int y = from; y < to; y++) {
            long v = registers[V] + (long) (y - top) * step >> 8;
            for (int x = first; x < behind; x++) {
                if (x % grain != 0) {
                    continue;
                }
                int tone = art.tone(texture, registers[U] + (int) ((long) (x - left) * step >> 8) & 63, (int) (v & 63));
                if (tone != HOLE && (!figure || take(x, y))) {
                    dot(x, y, shade(tone, light));
                }
            }
        }
        return (behind - first) * (to - from);
    }

    private int flat(int texture, int plane, int top, int bottom, boolean free) {
        int x = signed(X), painted = 0;
        int from = Math.max(plane < 0 ? MIDDLE_ROW : 0, top), to = Math.min(plane < 0 ? VIEW : MIDDLE_ROW, bottom);
        if (x < 0 || x >= WIDTH || plane == 0 || from >= to) {
            return 0;
        }
        long alongX = cos * MIDDLE - sin * (x - MIDDLE), alongY = sin * MIDDLE + cos * (x - MIDDLE);
        for (int y = from; y < to; y++) {
            if (free && !take(x, y)) {
                continue;
            }
            long far = ((long) Math.abs(plane) * MIDDLE * 2 << 16) / Math.abs(2 * y + 1 - VIEW);
            int u = (int) (signed(CAM_X) + (far * alongX / MIDDLE >> 32)), v = (int) (signed(CAM_Y) + (far * alongY / MIDDLE >> 32));
            dot(x, y, shade(Math.max(0, art.tone(texture, u & 63, v & 63)), light(far >> 16)));
            painted++;
        }
        return painted;
    }

    private int fill() {
        int left = Math.max(0, signed(X)), right = Math.min(WIDTH, signed(X) + registers[WIDE]);
        int from = Math.max(0, signed(TOP)), to = Math.min(HEIGHT, signed(BOTTOM)), tone = Math.min(15, registers[TONE]);
        if (left >= right || from >= to) {
            return 0;
        }
        for (int y = from; y < to; y++) {
            for (int x = left; x < right; x++) {
                dot(x, y, tone);
            }
        }
        return (right - left) * (to - from);
    }

    private void dot(int x, int y, int tone) {
        int at = (y * WIDTH + x) / 2;
        back[at] = (byte) ((x & 1) == 0 ? back[at] & 0x0F | tone << 4 : back[at] & 0xF0 | tone);
    }

    byte[] front() {
        return front;
    }

    int covered() {
        return hidden.cardinality();
    }

    void reset() {
        Arrays.fill(registers, 0);
        hidden.clear();
        Arrays.fill(back, (byte) 0);
        Arrays.fill(front, (byte) 0);
        turn();
    }

    void save(DataOutputStream out) throws IOException {
        for (int r : registers) {
            out.writeShort(r);
        }
        out.write(back);
        out.write(front);
        out.write(Arrays.copyOf(hidden.toByteArray(), WIDTH * VIEW / 8));
    }

    void load(DataInputStream in) throws IOException {
        for (int i = 0; i < REGISTERS; i++) {
            registers[i] = in.readUnsignedShort();
        }
        in.readFully(back);
        in.readFully(front);
        hidden.clear();
        hidden.or(BitSet.valueOf(in.readNBytes(WIDTH * VIEW / 8)));
        turn();
    }

    static int shade(int tone, int light) {
        return (tone * light + 7) / 15;
    }

    public static int tone(byte[] frame, int x, int y) {
        int two = frame[(y * WIDTH + x) / 2];
        return (x & 1) == 0 ? two >> 4 & 15 : two & 15;
    }
}
