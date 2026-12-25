package com.cem.create_circuit.world;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.item.Fabrication;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.Part;
import com.cem.create_circuit.net.Net;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A circuit board lying flat on any of the six faces of a block. */
public final class BoardBlock extends HostBlock implements Turnable {

    public static final MapCodec<BoardBlock> CODEC = simpleCodec(BoardBlock::new);
    /** Where the component side looks. */
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    /** Upper board edge when lying on floor or ceiling; unused on walls. */
    public static final DirectionProperty TURN = DirectionProperty.create("turn", Direction.Plane.HORIZONTAL);

    private static final VoxelShape[] SHAPES = {
            box(0, 13, 0, 16, 16, 16), box(0, 0, 0, 16, 3, 16),
            box(0, 0, 13, 16, 16, 16), box(0, 0, 0, 16, 16, 3),
            box(13, 0, 0, 16, 16, 16), box(0, 0, 0, 3, 16, 16)};

    public BoardBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(TURN, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, TURN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return stand(defaultBlockState(), Aim.top(context), context.getHorizontalDirection());
    }

    @Override
    public Direction top(BlockState state) {
        return state.getValue(FACING);
    }

    /** Its upper edge, which on a wall is always above. */
    @Override
    public Direction front(BlockState state) {
        return state.getValue(FACING).getAxis().isHorizontal() ? Direction.UP : state.getValue(TURN);
    }

    @Override
    public BlockState stand(BlockState state, Direction top, Direction front) {
        return state.setValue(FACING, top).setValue(TURN, top.getAxis().isVertical() ? front : Direction.NORTH);
    }

    @Override
    public Direction lies(BlockState state) {
        return state.getValue(FACING).getOpposite();
    }

    @Override
    public float gap(BlockState state, Direction side) {
        return side == state.getValue(FACING) ? 13 : 0;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(FACING).ordinal()];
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
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BoardEntity(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof BoardEntity board) {
            board.setCard(0, stack.copyWithCount(1));
        }
    }

    /** The board drops as an item with its design; not in creative mode, like other blocks. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && player.isCreative() && level.getBlockEntity(pos) instanceof BoardEntity board) {
            board.setCard(0, ItemStack.EMPTY);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        return level.getBlockEntity(pos) instanceof BoardEntity b && !b.card(0).isEmpty()
                ? b.card(0).copy() : new ItemStack(Reg.DRILLED_PCB.get());
    }

    // interaction

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof BoardEntity board)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        // a board may also be finished after it was put up
        Fabrication.Step step = Fabrication.find(board.card(0), stack);
        if (step == null) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            ItemStack done = Fabrication.byHand(step, stack, player);
            if (done != null) {
                board.setCard(0, done);
                level.playSound(null, pos, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.4f, 1.8f);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel && player instanceof ServerPlayer sp
                && level.getBlockEntity(pos) instanceof BoardEntity board) {
            BoardRunner runner = board.runner(0);
            CircuitRef ref = board.circuit(0);
            if (ref == null) {
                player.displayClientMessage(Component.translatable("message.create_circuit.empty_board"), true);
            } else {
                if (runner != null && runner.sim() != null && hit.getDirection() == board.front()) {
                    Design d = runner.design();
                    double[] c = Face.cell(hit.getLocation().subtract(pos.getX(), pos.getY(), pos.getZ()),
                            board.front(), board.up(), d.width, d.height);
                    Part part = d.partAt((int) Math.floor(c[0]), (int) Math.floor(c[1]),
                            DesignLibrary.get(level.getServer()));
                    if (part != null && runner.use(d.parts.indexOf(part), player.isShiftKeyDown() ? -16 : 16)) {
                        level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.4f, 1.4f);
                        return InteractionResult.CONSUME;
                    }
                }
                Net.openBoard(sp, pos, 0, ref);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
