package com.cem.create_circuit.world;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

public final class Face {

    public static final double AREA = 14 / 16.0;

    private Face() {
    }

    public static double scale(int width, int height) {
        return AREA / Math.max(width, height);
    }

    public static double[] cell(Vec3 point, Direction front, Direction up, int width, int height) {
        Vec3 p = point.subtract(0.5, 0.5, 0.5);
        double u = p.dot(Vec3.atLowerCornerOf(Side.right(front, up).getNormal()));
        double v = -p.dot(Vec3.atLowerCornerOf(up.getNormal()));
        double s = scale(width, height);
        return new double[]{u / s + width / 2.0, v / s + height / 2.0};
    }
}
