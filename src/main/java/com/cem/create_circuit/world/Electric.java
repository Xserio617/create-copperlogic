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

/**
 * A block entity that wires can be hung on. Terminals come in pairs: even ones are plus, odd ones minus.
 * {@link PowerGrids} calls {@link #stamp} and {@link #solved} once a tick on the server.
 */
public interface Electric extends PowerNode, TransformableBlockEntity {

    @Override
    default void transform(BlockEntity be, StructureTransform transform) {
        ports().turn(transform);
    }


    Ports ports();

    /** Where the wire ends, inside the block (0..1). */
    Vec3 terminal(BlockState state, int index);

    default int terminals() {
        return 2;
    }

    /** Adds what this block is right now to the circuit; {@code node} holds the node of each terminal. */
    void stamp(Grid grid, int[] node);

    /** Reads the result and does the work of this tick. */
    void solved(Grid grid, int[] node);

    /** What a pair of terminals stands for ever; more of it burns the block or blows it up. */
    default double maxVolts(int terminal) {
        return Double.POSITIVE_INFINITY;
    }

    /** Whether it is heat that wears it down and not the voltage alone. */
    default boolean hot() {
        return false;
    }

    /** Whether it matters which wire goes where; red and blue marks would mislead on a resistor. */
    default boolean polar() {
        return true;
    }

    /** Whether a player can hang wires here. */
    default boolean takesWires() {
        return true;
    }

    /** The machine whose terminals this block uses as long as it has no wires of its own, or null. */
    default Electric feeder() {
        return null;
    }

    /** The block that holds the terminals: of a battery made of several blocks only one does. */
    default BlockEntity wiring() {
        return (BlockEntity) this;
    }

    /** The block whose terminals a player means by pointing at {@code pos}; may be null or no electric block at all. */
    static BlockEntity at(BlockGetter level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        return be instanceof Electric e ? e.wiring() : be;
    }

    /** From a model that stands on the floor to the same model with its foot on the side opposite {@code facing}. */
    static Vec3 turn(Vec3 p, Direction facing) {
        return switch (facing) {
            case UP -> p;
            case DOWN -> new Vec3(p.x, 1 - p.y, 1 - p.z);
            // tilted so that up points north, then around like the block state files do
            default -> spin(new Vec3(p.x, p.z, 1 - p.y), facing);
        };
    }

    /** Turns a point of a model that looks north. */
    static Vec3 spin(Vec3 p, Direction facing) {
        return switch (facing) {
            case EAST -> new Vec3(1 - p.z, p.y, p.x);
            case SOUTH -> new Vec3(1 - p.x, p.y, 1 - p.z);
            case WEST -> new Vec3(p.z, p.y, 1 - p.x);
            default -> p;
        };
    }
}
