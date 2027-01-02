package com.cem.create_circuit.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

public final class CablePath {

    public record Box(float[] from, float[] to, Direction.Axis strands, boolean plug) {
    }

    private static final float HALF = 2.5f, THICK = 0.75f;

    private final List<Box> boxes = new ArrayList<>();

    private CablePath() {
    }

    public static List<Box> of(BlockGetter level, BlockPos pos, BlockState state) {
        CablePath path = new CablePath();
        Direction side = state.getValue(CableBlock.SIDE);
        List<Direction> ways = new ArrayList<>();
        for (Direction d : Direction.values()) {
            if (state.getValue(CableBlock.PROPERTY_BY_DIRECTION.get(d))) {
                BlockState other = level.getBlockState(pos.relative(d));
                Direction way = other.getBlock() instanceof BusNetwork.Conductor c
                        ? path.towards(side, d, c.lies(other), c.gap(other, d.getOpposite()), !(other.getBlock() instanceof CableBlock))
                        : path.towards(side, d, null, 0, false);
                if (!ways.contains(way)) {
                    ways.add(way);
                }
            }
        }
        path.middle(side, ways);
        return path.boxes;
    }

    private Direction towards(Direction side, Direction d, Direction other, float gap, boolean plug) {
        boolean wall = other != null && other.getAxis() != d.getAxis() && other != side;
        float end = 8 + gap;
        if (d.getAxis() != side.getAxis()) {
            if (wall && other == side.getOpposite()) {
                run(d, HALF, 8, side, null, 0, false);
                run(side.getOpposite(), -8, 0, d, null, 0, false);
                if (plug) {
                    run(side.getOpposite(), 0, 8, d, null, 0, true);
                }
                return d;
            }
            if (wall) {
                run(other, HALF, 8, side, null, 0, false);
                run(d, 3, end, side, other, 8 - HALF, plug);
                return other;
            }
            run(d, HALF, end, side, null, 0, plug);
            return d;
        }
        if (wall) {
            run(other, HALF, 8, side, null, 0, false);
            if (d != side || gap > 0) {
                run(d, d == side ? 8 : -8, end, other, null, 0, plug);
            }
            return other;
        }
        if (d != side || gap > 0) {
            Direction flat = side.getAxis() == Direction.Axis.Y ? Direction.NORTH : Direction.UP;
            run(d, d == side ? 8 : -8 + THICK, end, flat, null, -8 + THICK / 2, plug);
        }
        return side;
    }

    private void run(Direction way, float a, float b, Direction surface, Direction shift, float off, boolean plug) {
        strip(way, a, b, surface, shift, off, HALF, THICK + 0.01f * way.ordinal(), false);
        if (plug) {
            strip(way, b - 1.75f, b + 0.05f, surface, shift, off, HALF + 0.5f, 1.75f, true);
        }
    }

    private void strip(Direction way, float a, float b, Direction surface, Direction shift, float off, float half, float thick, boolean plug) {
        float[] lo = new float[3], hi = new float[3];
        for (Direction.Axis axis : Direction.Axis.values()) {
            float from = -half, to = half;
            Direction along = null;
            if (axis == way.getAxis()) {
                from = a;
                to = b;
                along = way;
            } else if (axis == surface.getAxis()) {
                float lift = shift == null ? off : 0;
                from = lift == 0 ? 8 - thick : 8 + lift - thick / 2 - THICK / 2;
                to = lift == 0 ? 8 : from + thick;
                along = surface;
            } else if (shift != null) {
                from += off;
                to += off;
                along = shift;
            }
            boolean flip = along != null && along.getAxisDirection() == Direction.AxisDirection.NEGATIVE;
            lo[axis.ordinal()] = 8 + (flip ? -to : from);
            hi[axis.ordinal()] = 8 + (flip ? -from : to);
        }
        boxes.add(new Box(lo, hi, way.getAxis(), plug));
    }

    private void middle(Direction side, List<Direction> ways) {
        Direction way = ways.isEmpty() ? side.getAxis() == Direction.Axis.Y ? Direction.NORTH : Direction.UP : ways.getFirst();
        if (way.getAxis() == side.getAxis()) {
            way = side.getAxis() == Direction.Axis.Y ? Direction.NORTH : Direction.UP;
        }
        boolean straight = ways.size() == 2 && ways.get(0) == ways.get(1).getOpposite();
        boolean corner = ways.size() == 2 && !straight && !ways.contains(side);
        strip(way, -HALF, HALF, side, null, 0, HALF, straight ? THICK : corner ? 2 * THICK : THICK, false);
        if (!straight && !corner) {
            strip(way, -HALF - 0.4f, HALF + 0.4f, side, null, 0, 1.75f, 1.75f, true);
        }
    }
}
