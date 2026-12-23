package com.cem.create_circuit.world;

import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.function.BiPredicate;

/** Where the speed of an electric machine is set. */
final class DriveSlot extends ValueBoxTransform.Sided {

    private final double height;
    private final BiPredicate<BlockState, Direction> sides;

    /** @param height in pixels */
    DriveSlot(double height, BiPredicate<BlockState, Direction> sides) {
        this.height = height;
        this.sides = sides;
    }

    @Override
    protected Vec3 getSouthLocation() {
        return VecHelper.voxelSpace(8, height, 15.5);
    }

    @Override
    protected boolean isSideActive(BlockState state, Direction side) {
        return sides.test(state, side);
    }
}
