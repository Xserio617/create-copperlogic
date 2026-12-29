package com.cem.create_circuit.logic;

import java.util.Arrays;

/**
 * Where a board is, which way is ahead, and the place it was told to go to. Programs only know numbers from
 * 0 to 255, so the way there is told in small steps: how far, how many degrees to turn, how many blocks to climb.
 */
public final class Course {

    /** What {@link #read} knows; the numbers are part of compiled programs. */
    public static final int DISTANCE = 0, LEFT = 1, RIGHT = 2, ABOVE = 3, BELOW = 4, HEADING = 5, PLACE = 6,
            SPEED = 12, NOSE_UP = 13, NOSE_DOWN = 14, LEAN_LEFT = 15, LEAN_RIGHT = 16, READINGS = 17;

    /** Bytes of the target: x, y and z, the low half of each first. */
    final int[] target = new int[6];
    private double x, y, z;
    /** Degrees clockwise from south, as the game counts them. */
    private double yaw;
    /** Blocks per second, and degrees: up when the nose is up, right when the right side hangs down. */
    private double speed, nose, lean;

    public void at(double x, double y, double z, double yaw) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
    }

    public void moves(double speed, double nose, double lean) {
        this.speed = speed;
        this.nose = nose;
        this.lean = lean;
    }

    /** Whether a program set a place to go to and the board is on its way. The place itself tells, for only that is saved. */
    public boolean underWay() {
        return speed > 1 && Arrays.stream(target).anyMatch(v -> v != 0);
    }

    void set(int index, int value) {
        target[index % target.length] = value & 255;
    }

    private double to(int axis) {
        return (short) (target[2 * axis] | target[2 * axis + 1] << 8) + 0.5;
    }

    /** Degrees to turn, to the right when positive. */
    private double turn() {
        double dx = to(0) - x, dz = to(2) - z;
        if (Math.hypot(dx, dz) < 1) {
            return 0;
        }
        double d = (Math.toDegrees(Math.atan2(-dx, dz)) - yaw) % 360;
        return d > 180 ? d - 360 : d < -180 ? d + 360 : d;
    }

    int read(int what) {
        double v = switch (what) {
            case DISTANCE -> Math.floor(Math.hypot(to(0) - x, to(2) - z) + 0.25);
            case LEFT -> Math.round(-turn());
            case RIGHT -> Math.round(turn());
            case ABOVE -> Math.round(to(1) - y);
            case BELOW -> Math.round(y - to(1));
            case HEADING -> Math.floorMod(Math.round(yaw / 360 * 256), 256);
            case SPEED -> Math.round(speed);
            case NOSE_UP -> Math.round(nose);
            case NOSE_DOWN -> Math.round(-nose);
            case LEAN_LEFT -> Math.round(-lean);
            case LEAN_RIGHT -> Math.round(lean);
            default -> {
                int axis = (what - PLACE >> 1) % 3;
                int whole = (int) Math.floor(axis == 0 ? x : axis == 1 ? y : z);
                yield (what & 1) == 0 ? whole & 255 : whole >> 8 & 255;
            }
        };
        return (int) Math.clamp(v, 0, 255);
    }
}
