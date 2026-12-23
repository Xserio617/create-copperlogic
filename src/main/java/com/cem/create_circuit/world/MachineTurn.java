package com.cem.create_circuit.world;

import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.saw.SawBlock;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** How the block states of the electric machines turn their models, for the ends of the wires; see gen_power_assets.py. */
final class MachineTurn {

    private MachineTurn() {
    }

    /** Quarter turns around x first, then around y, as in a block state file. */
    static Vec3 turn(Vec3 p, int x, int y) {
        for (int i = 0; i < (x / 90 & 3); i++) {
            p = new Vec3(p.x, p.z, 1 - p.y);
        }
        for (int i = 0; i < (y / 90 & 3); i++) {
            p = new Vec3(1 - p.z, p.y, p.x);
        }
        return p;
    }

    static Vec3 saw(Vec3 p, BlockState state) {
        Direction facing = state.getValue(DirectionalKineticBlock.FACING);
        if (facing.getAxis().isHorizontal()) {
            return turn(p, 0, (int) facing.toYRot());
        }
        int y = (state.getValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE) ? 270 : 0) + (state.getValue(SawBlock.FLIPPED) ? 180 : 0);
        return turn(p, facing == Direction.DOWN ? 180 : 0, y);
    }

    /** Whether the terminals of a Deployer are at the top or bottom of it. */
    static boolean upright(BlockState state) {
        Direction facing = state.getValue(DirectionalKineticBlock.FACING);
        return facing.getAxis().isHorizontal() && state.getValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE) == (facing.getAxis() == Direction.Axis.X);
    }

    static Vec3 deployer(Vec3 p, BlockState state) {
        Direction facing = state.getValue(DirectionalKineticBlock.FACING);
        return switch (facing) {
            case UP -> turn(p, 90, state.getValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE) ? 0 : 90);
            case DOWN -> turn(p, 270, state.getValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE) ? 0 : 90);
            default -> turn(p, 0, (int) facing.toYRot());
        };
    }

    static Vec3 meter(Vec3 p, Direction facing, boolean turned) {
        return facing.getAxis().isVertical() ? turn(p, facing == Direction.DOWN ? 180 : 0, turned ? 90 : 0)
                : turn(p, turned ? 90 : 0, (int) facing.toYRot() + 90);
    }
}
