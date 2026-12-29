package com.cem.create_circuit.world;

import com.cem.create_circuit.Reg;
import com.simibubi.create.api.equipment.goggles.IProxyHoveringInformation;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/** The eight blocks around the middle of a Utility Generator's rotor. They are invisible and go with the middle. */
public final class RotorPartBlock extends Block implements IProxyHoveringInformation, IWrenchable {

    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    /** Place in the 3x3 square, row by row from the lower left; 4 would be the middle. */
    public static final IntegerProperty PLACE = IntegerProperty.create("place", 0, 8);

    public RotorPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.Z).setValue(PLACE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, PLACE);
    }

    private static BlockPos at(BlockPos middle, Direction.Axis axis, int place) {
        return RingGeneratorBlock.beside(middle, axis, place % 3 - 1, place / 3 - 1);
    }

    /** Where the middle of this part is, whether or not it is still there. */
    static BlockPos middle(BlockPos pos, BlockState state) {
        int place = state.getValue(PLACE);
        return RingGeneratorBlock.beside(pos, state.getValue(AXIS), 1 - place % 3, 1 - place / 3);
    }

    private static boolean hasMiddle(BlockGetter level, BlockPos pos, BlockState state) {
        BlockState middle = level.getBlockState(middle(pos, state));
        return middle.is(Reg.UTILITY_GENERATOR.get()) && Reg.UTILITY_GENERATOR.get().getRotationAxis(middle) == state.getValue(AXIS);
    }

    static boolean fits(BlockPlaceContext context, BlockPos middle, Direction.Axis axis) {
        for (int i = 0; i < 9; i++) {
            BlockPos p = at(middle, axis, i);
            if (context.getLevel().isOutsideBuildHeight(p) || !context.getLevel().getBlockState(p).canBeReplaced()) {
                return false;
            }
        }
        return true;
    }

    static void placeAround(Level level, BlockPos middle, Direction.Axis axis) {
        for (int i = 0; i < 9; i++) {
            if (i != 4 && level.getBlockState(at(middle, axis, i)).canBeReplaced()) {
                level.setBlockAndUpdate(at(middle, axis, i), Reg.ROTOR_PART.get().defaultBlockState().setValue(AXIS, axis).setValue(PLACE, i));
            }
        }
    }

    static void removeAround(Level level, BlockPos middle, Direction.Axis axis) {
        for (int i = 0; i < 9; i++) {
            BlockState state = level.getBlockState(at(middle, axis, i));
            if (i != 4 && state.is(Reg.ROTOR_PART.get()) && state.getValue(PLACE) == i && state.getValue(AXIS) == axis) {
                level.removeBlock(at(middle, axis, i), false);
            }
        }
    }

    /** Something moves the middle: its parts come along or go by themselves. */
    static void leaveAround(Level level, BlockPos middle, Direction.Axis axis) {
        for (int i = 0; i < 9; i++) {
            if (i != 4) {
                level.scheduleTick(at(middle, axis, i), Reg.ROTOR_PART.get(), 2);
            }
        }
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        if (moved) {
            level.scheduleTick(pos, this, 2);
        }
    }

    /** After a move: a part that does not fit its middle any more goes, and the middle makes a new one. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.isLoaded(middle(pos, state)) && !hasMiddle(level, pos, state)) {
            level.removeBlock(pos, false);
        }
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && hasMiddle(level, pos, state)) {
            level.destroyBlock(middle(pos, state), !player.hasInfiniteMaterials(), player);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        super.onRemove(state, level, pos, now, moved);
        if (!level.isClientSide && !now.is(this) && hasMiddle(level, pos, state)) {
            if (moved) {
                level.scheduleTick(middle(pos, state), Reg.UTILITY_GENERATOR.get(), 3);
            } else {
                level.destroyBlock(middle(pos, state), true);
            }
        }
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(Reg.UTILITY_GENERATOR_ITEM.get());
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        return InteractionResult.PASS;
    }

    /** Picks up the whole rotor. */
    @Override
    public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos middle = middle(context.getClickedPos(), state);
        return hasMiddle(level, context.getClickedPos(), state)
                ? Reg.UTILITY_GENERATOR.get().onSneakWrenched(level.getBlockState(middle), new UseOnContext(level, context.getPlayer(), context.getHand(),
                context.getItemInHand(), new BlockHitResult(context.getClickLocation(), context.getClickedFace(), middle, false)))
                : InteractionResult.PASS;
    }

    @Override
    public BlockPos getInformationSource(Level level, BlockPos pos, BlockState state) {
        return hasMiddle(level, pos, state) ? middle(pos, state) : pos;
    }

    /** Places the whole rotor, a block further out if the clicked place is too close to the wall or floor. */
    public static final class Placer extends BlockItem {
        public Placer(Block block, Properties properties) {
            super(block, properties);
        }

        @Override
        public BlockPlaceContext updatePlacementContext(BlockPlaceContext context) {
            BlockState state = getBlock().getStateForPlacement(context);
            if (state == null) {
                return context;
            }
            Direction.Axis axis = Reg.UTILITY_GENERATOR.get().getRotationAxis(state);
            for (int i = 0; i < 2; i++) {
                BlockPos middle = context.getClickedPos().relative(context.getClickedFace(), i);
                if (fits(context, middle, axis)) {
                    return i == 0 ? context : BlockPlaceContext.at(context, middle, context.getClickedFace());
                }
            }
            if (context.getPlayer() != null && !context.getLevel().isClientSide) {
                context.getPlayer().displayClientMessage(Component.translatable("block.create_circuit.utility_generator.room")
                        .withStyle(ChatFormatting.RED), true);
            }
            return null;
        }
    }
}
