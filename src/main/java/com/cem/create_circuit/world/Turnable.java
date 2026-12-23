package com.cem.create_circuit.world;

import com.simibubi.create.api.contraption.transformable.TransformableBlock;
import com.simibubi.create.content.contraptions.StructureTransform;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * A block that stands on floors, walls and ceilings. Create's Wrench turns it around the axis of the side that was
 * clicked, contraptions and schematics turn it with everything else; see {@link Pose}.
 */
public interface Turnable extends IWrenchable, TransformableBlock {

    Direction top(BlockState state);

    Direction front(BlockState state);

    BlockState stand(BlockState state, Direction top, Direction front);

    /**
     * Stands on the clicked side, or points where the player looks while Ctrl is held. On floors and at ceilings the
     * front looks at the player, or away from them.
     */
    default BlockState placed(BlockState state, BlockPlaceContext context, boolean away) {
        return placed(state, context, Aim.top(context), away);
    }

    default BlockState placed(BlockState state, BlockPlaceContext context, Direction top, boolean away) {
        Direction look = context.getHorizontalDirection();
        return stand(state, top, top.getAxis().isHorizontal() ? Direction.DOWN : away ? look : look.getOpposite());
    }

    default Vec3 point(BlockState state, Vec3 p) {
        return Pose.point(p, top(state), front(state));
    }

    default BlockState turned(BlockState state, Rotation rotation) {
        return stand(state, rotation.rotate(top(state)), rotation.rotate(front(state)));
    }

    default BlockState mirrored(BlockState state, Mirror mirror) {
        return stand(state, mirror.mirror(top(state)), mirror.mirror(front(state)));
    }

    @Override
    default BlockState getRotatedBlockState(BlockState state, Direction side) {
        return stand(state, top(state).getClockWise(side.getAxis()), front(state).getClockWise(side.getAxis()));
    }

    @Override
    default BlockState transform(BlockState state, StructureTransform transform) {
        Direction top = transform.rotateFacing(transform.mirrorFacing(top(state)));
        return stand(state, top, transform.rotateFacing(transform.mirrorFacing(front(state))));
    }

    /** {@code facing} is where the top points. */
    interface Standing extends Turnable {
        @Override
        default Direction top(BlockState state) {
            return state.getValue(BlockStateProperties.FACING);
        }

        @Override
        default Direction front(BlockState state) {
            return Pose.front(top(state), state.getValue(Pose.TURN));
        }

        @Override
        default BlockState stand(BlockState state, Direction top, Direction front) {
            return state.setValue(BlockStateProperties.FACING, top).setValue(Pose.TURN, Pose.turn(top, front));
        }
    }

    /** {@code facing} is where the front looks, or on a wall the top; only there {@code turn} counts. */
    interface Lying extends Turnable {
        @Override
        default Direction top(BlockState state) {
            return switch (state.getValue(BlockStateProperties.ATTACH_FACE)) {
                case FLOOR -> Direction.UP;
                case CEILING -> Direction.DOWN;
                case WALL -> state.getValue(BlockStateProperties.HORIZONTAL_FACING);
            };
        }

        @Override
        default Direction front(BlockState state) {
            Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
            return state.getValue(BlockStateProperties.ATTACH_FACE) == AttachFace.WALL ? Pose.front(facing, state.getValue(Pose.TURN)) : facing;
        }

        @Override
        default BlockState stand(BlockState state, Direction top, Direction front) {
            boolean wall = top.getAxis().isHorizontal();
            return state.setValue(BlockStateProperties.ATTACH_FACE, wall ? AttachFace.WALL : top == Direction.UP ? AttachFace.FLOOR : AttachFace.CEILING)
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, wall ? top : front)
                    .setValue(Pose.TURN, wall ? Pose.turn(top, front) : 0);
        }
    }
}
