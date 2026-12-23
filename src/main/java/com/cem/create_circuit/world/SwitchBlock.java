package com.cem.create_circuit.world;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.Grid;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/** Joins and parts two pairs of wires by hand. It protects nothing; the {@link FuseBoxBlock} does. */
public class SwitchBlock extends ElectricBlock.Standing {

    /** The contacts touch and current can flow. */
    public static final BooleanProperty CLOSED = BooleanProperty.create("closed");

    public SwitchBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(CLOSED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(CLOSED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return foot(state.getValue(FACING), 1, 8);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            set(level, pos, state, !state.getValue(CLOSED));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    static void set(Level level, BlockPos pos, BlockState state, boolean closed) {
        if (state.getValue(CLOSED) != closed) {
            level.setBlock(pos, state.setValue(CLOSED, closed), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.5f, closed ? 0.8f : 0.6f);
        }
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(Reg.SWITCH_ENTITY.get(), pos, state);
    }

    public static class Entity extends Base {
        private int plus = -1, minus = -1;

        public Entity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
            super(type, pos, state);
        }

        @Override
        public int terminals() {
            return 4;
        }

        /** 0 and 1 on one side, 2 and 3 on the other. */
        @Override
        public Vec3 terminal(BlockState state, int index) {
            return ((Turnable) state.getBlock()).point(state, new Vec3(index % 2 == 0 ? 5 / 16.0 : 11 / 16.0, 3.5 / 16, index < 2 ? 2 / 16.0 : 14 / 16.0));
        }

        final boolean closed() {
            return getBlockState().getValue(CLOSED);
        }

        @Override
        public void stamp(Grid grid, int[] node) {
            boolean closed = closed();
            plus = closed ? grid.resistor(node[2], node[0], 0.01) : -1;
            minus = closed ? grid.resistor(node[3], node[1], 0.01) : -1;
        }

        @Override
        public void solved(Grid grid, int[] node) {
            read(grid, node);
            ports().share();
        }

        /** Measures the contact that carries more, and the side that is fed. */
        final void read(Grid grid, int[] node) {
            double amps = Math.max(plus < 0 ? 0 : grid.heatingAmps(plus), minus < 0 ? 0 : grid.heatingAmps(minus));
            double volts = grid.seen(node[0], node[1]), other = grid.seen(node[2], node[3]);
            if (Math.abs(volts) < Math.abs(other)) {
                volts = other;
                ports().setHertz(grid.alternates(node[2], node[3]) ? grid.hertz(node[2]) : 0);
            }
            ports().measure(volts, amps, Math.abs(volts * amps));
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
            super.addToGoggleTooltip(tooltip, sneaking);
            line(tooltip, Component.translatable("goggles.create_circuit.switch." + (closed() ? "closed" : "open")).withStyle(ChatFormatting.GRAY));
            return true;
        }
    }
}
