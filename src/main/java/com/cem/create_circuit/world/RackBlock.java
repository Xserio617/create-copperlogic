package com.cem.create_circuit.world;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.net.Net;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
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

/** Holds eight finished boards that share one bus and one energy buffer. */
public final class RackBlock extends HostBlock implements IWrenchable {

    public static final MapCodec<RackBlock> CODEC = simpleCodec(RackBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final int SLOTS = 8;

    public RackBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, Aim.around(context, context.getHorizontalDirection().getOpposite()));
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    /** Slot under the cursor, counted from the left, or -1 beside the front. */
    private static int slot(BlockState state, BlockPos pos, BlockHitResult hit) {
        Direction front = state.getValue(FACING);
        if (hit.getDirection() != front) {
            return -1;
        }
        double x = Face.cell(hit.getLocation().subtract(pos.getX(), pos.getY(), pos.getZ()), front, Direction.UP,
                SLOTS, SLOTS)[0];
        return Math.clamp((int) Math.floor(x), 0, SLOTS - 1);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        int slot = slot(state, pos, hit);
        if (!stack.is(Reg.DRILLED_PCB.get()) || slot < 0 || !(level.getBlockEntity(pos) instanceof Entity rack)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            if (!stack.getOrDefault(Reg.SOLDERED.get(), false)) {
                player.displayClientMessage(Component.translatable("message.create_circuit.unsoldered"), true);
            } else if (rack.card(slot).isEmpty()) {
                rack.setCard(slot, stack.copyWithCount(1));
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.7f, 1.2f);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        int slot = slot(state, pos, hit);
        if (slot < 0) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof Entity rack && !rack.card(slot).isEmpty()) {
            if (player.isShiftKeyDown()) {
                ItemStack card = rack.card(slot);
                rack.setCard(slot, ItemStack.EMPTY);
                if (!player.addItem(card)) {
                    player.drop(card, false);
                }
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.7f, 1.2f);
            } else if (player instanceof ServerPlayer sp && rack.circuit(slot) != null) {
                Net.openBoard(sp, pos, slot, rack.circuit(slot));
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    public static final class Entity extends CircuitHostEntity {
        public Entity(BlockPos pos, BlockState state) {
            super(Reg.RACK_ENTITY.get(), pos, state, SLOTS, 200_000);
        }

        @Override
        public Direction front() {
            return getBlockState().getValue(FACING);
        }

        @Override
        public Direction up() {
            return Direction.UP;
        }
    }
}
