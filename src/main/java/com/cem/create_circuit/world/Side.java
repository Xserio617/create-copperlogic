package com.cem.create_circuit.world;

import net.minecraft.core.Direction;

/** Sides as the player sees them when looking at a board; the number is stored in world parts. */
public enum Side {
    ANY, BACK, LEFT, RIGHT, TOP, BOTTOM, FRONT;

    private static final Side[] ALL = values();

    public static Side of(int param) {
        return ALL[Math.floorMod(param & 7, ALL.length)];
    }

    /**
     * World direction of a side. {@code front} is where the board looks, {@code up} the direction of
     * the upper board edge.
     */
    public Direction resolve(Direction front, Direction up) {
        return switch (this) {
            case ANY, BACK -> front.getOpposite();
            case FRONT -> front;
            case TOP -> up;
            case BOTTOM -> up.getOpposite();
            case RIGHT -> right(front, up);
            case LEFT -> right(front, up).getOpposite();
        };
    }

    /** Which side of the board faces a world direction. */
    public static Side facing(Direction world, Direction front, Direction up) {
        for (Side s : ALL) {
            if (s != ANY && s.resolve(front, up) == world) {
                return s;
            }
        }
        return ANY;
    }

    /** The viewer looks along -front, so their right hand is up x front. */
    public static Direction right(Direction front, Direction up) {
        var a = up.getNormal();
        var b = front.getNormal();
        return Direction.fromDelta(a.getY() * b.getZ() - a.getZ() * b.getY(),
                a.getZ() * b.getX() - a.getX() * b.getZ(), a.getX() * b.getY() - a.getY() * b.getX());
    }
}
