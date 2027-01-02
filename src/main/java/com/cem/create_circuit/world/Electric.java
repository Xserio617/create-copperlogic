package com.cem.create_circuit.world;

import com.cem.create_circuit.logic.Grid;
import com.simibubi.create.api.contraption.transformable.TransformableBlockEntity;
import com.simibubi.create.content.contraptions.StructureTransform;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public interface Electric extends PowerNode, TransformableBlockEntity {

    @Override
    default void transform(BlockEntity be, StructureTransform transform) {
        ports().turn(transform);
    }

    Ports ports();

    Vec3 terminal(BlockState state, int index);

    default int terminals() {
        return 2;
    }

    void stamp(Grid grid, int[] node);

    void solved(Grid grid, int[] node);

    default double maxVolts(int terminal) {
        return Double.POSITIVE_INFINITY;
    }

    default boolean hot() {
        return false;
    }

    default boolean polar() {
        return true;
    }

    default boolean takesWires() {
        return true;
    }

    default Electric feeder() {
        return null;
    }

    default BlockEntity wiring() {
        return (BlockEntity) this;
    }

    static BlockEntity at(BlockGetter level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        return be instanceof Electric e ? e.wiring() : be;
    }

    static Vec3 turn(Vec3 p, Direction facing) {
        return switch (facing) {
            case UP -> p;
            case DOWN -> new Vec3(p.x, 1 - p.y, 1 - p.z);

            default -> spin(new Vec3(p.x, p.z, 1 - p.y), facing);
        };
    }

    static Vec3 spin(Vec3 p, Direction facing) {
        return switch (facing) {
            case EAST -> new Vec3(1 - p.z, p.y, p.x);
            case SOUTH -> new Vec3(1 - p.x, p.y, 1 - p.z);
            case WEST -> new Vec3(p.z, p.y, 1 - p.x);
            default -> p;
        };
    }
}
