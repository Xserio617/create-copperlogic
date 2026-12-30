package com.cem.create_circuit.world;

import com.cem.create_circuit.net.Net;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Sends typed characters to every keyboard part on its network. */
public final class KeyboardBlock extends HorizontalDirectionalBlock implements BusNetwork.Conductor, Turnable.Lying {

    public static final MapCodec<KeyboardBlock> CODEC = simpleCodec(KeyboardBlock::new);
    /** Screens farther away are not looked at. */
    private static final double SIGHT = 24;
    private static final VoxelShape[][] SHAPES = Pose.shapes(0, 0, 1, 16, 9, 15);

    public KeyboardBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)
                .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR).setValue(Pose.TURN, 0));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, BlockStateProperties.ATTACH_FACE, Pose.TURN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return placed(defaultBlockState(), context, false);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return turned(state, rotation);
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return mirrored(state, mirror);
    }

    @Override
    public Direction lies(BlockState state) {
        return top(state).getOpposite();
    }

    @Override
    public float gap(BlockState state, Direction side) {
        return side == top(state) ? 7 : side.getAxis() == front(state).getAxis() ? 1 : side == top(state).getOpposite() ? 0 : 0.5f;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[top(state).ordinal()][front(state).ordinal()];
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        BusNetwork.changed(level, pos);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        super.onRemove(state, level, pos, now, moved);
        BusNetwork.changed(level, pos);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer sp) {
            Net.openKeyboard(sp, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** The nearest Screen on the network whose picture the player can see from here, or null. */
    public static BlockPos screenFor(Player player, BlockPos pos) {
        Level level = player.level();
        Vec3 eye = player.getEyePosition();
        BlockPos best = null;
        double nearest = SIGHT * SIGHT;
        for (ScreenBlock.Entity e : BusNetwork.at(level, pos).screens(level)) {
            Vec3 middle = e.middle();
            Vec3 front = Vec3.atLowerCornerOf(e.getBlockState().getValue(ScreenBlock.FACING).getNormal());
            double far = eye.distanceToSqr(middle);
            // seen from the side there is no picture to read
            if (far < nearest && eye.subtract(middle).normalize().dot(front) > 0.2
                    && level.clip(new ClipContext(eye, middle.add(front.scale(0.05)), ClipContext.Block.VISUAL,
                            ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS) {
                nearest = far;
                best = e.getBlockPos();
            }
        }
        return best;
    }

    public static void type(Level level, BlockPos pos, int key) {
        for (BoardRunner r : BusNetwork.at(level, pos).runners(level)) {
            if (r.hasKeyboard() && r.running()) {
                r.sim().type(key);
            }
        }
    }
}
