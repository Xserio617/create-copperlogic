package com.cem.create_circuit.world;

import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The 24 ways a block can stand, each given by two directions: where the top of its model points and where
 * the north side of it, the front, looks.
 */
public final class Pose {

    /** Quarter turns of a model around its own upright axis, before it is tilted onto a wall. */
    public static final IntegerProperty TURN = IntegerProperty.create("turn", 0, 3);

    private static final Direction[][] FRONTS = new Direction[6][4];

    static {
        for (Direction top : Direction.values()) {
            for (Direction way : Direction.Plane.HORIZONTAL) {
                Vec3 p = Electric.turn(Electric.spin(new Vec3(0.5, 0.5, 0), way), top).subtract(0.5, 0.5, 0.5);
                FRONTS[top.ordinal()][turns(way)] = Direction.getNearest(p);
            }
        }
    }

    private Pose() {
    }

    /** Quarter turns from north, clockwise as in the block state files. */
    private static int turns(Direction way) {
        return way.get2DDataValue() + 2 & 3;
    }

    static Direction front(Direction top, int turn) {
        return FRONTS[top.ordinal()][turn];
    }

    /** The other way round; 0 if the two directions are on one line. */
    static int turn(Direction top, Direction front) {
        for (int i = 0; i < 4; i++) {
            if (front(top, i) == front) {
                return i;
            }
        }
        return 0;
    }

    /** A point of the upright model that looks north, where it is after turning. */
    static Vec3 point(Vec3 p, Direction top, Direction front) {
        Vec3 up = Vec3.atLowerCornerOf(top.getNormal()), back = Vec3.atLowerCornerOf(front.getOpposite().getNormal());
        return up.cross(back).scale(p.x - 0.5).add(up.scale(p.y - 0.5)).add(back.scale(p.z - 0.5)).add(0.5, 0.5, 0.5);
    }

    /** What {@link #point} does to the direction east. */
    public static Vec3i right(Direction top, Direction front) {
        return top.getNormal().cross(front.getOpposite().getNormal());
    }

    /** A box in pixels for all poses, by top and front. */
    static VoxelShape[][] shapes(double x1, double y1, double z1, double x2, double y2, double z2) {
        VoxelShape[][] all = new VoxelShape[6][6];
        for (Direction top : Direction.values()) {
            for (Direction front : FRONTS[top.ordinal()]) {
                Vec3 a = point(new Vec3(x1, y1, z1).scale(1 / 16.0), top, front), b = point(new Vec3(x2, y2, z2).scale(1 / 16.0), top, front);
                all[top.ordinal()][front.ordinal()] = Shapes.box(Math.min(a.x, b.x), Math.min(a.y, b.y), Math.min(a.z, b.z),
                        Math.max(a.x, b.x), Math.max(a.y, b.y), Math.max(a.z, b.z));
            }
        }
        return all;
    }
}
