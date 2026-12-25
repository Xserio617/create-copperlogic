package com.cem.create_circuit.world;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.Grid;
import com.cem.create_circuit.logic.PowerMath;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/**
 * A bulb lights from a certain voltage on and burns out when it gets far too much; a copper nugget repairs it.
 * There are three: a round one for low voltage, the workshop's own for 48 V, and a twisted one for the 240 V of big batteries.
 * A click or the {@code PACT} command of a processor switches it.
 */
public final class ElectricBulbBlock extends ElectricBlock.Standing {

    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    /** @param light level of the light around it */
    public record Kind(double ohms, int from, int max, int light) {
        private static Kind of(double volts, double watts, int from, int max, int light) {
            return new Kind(volts * volts / watts, from, max, light);
        }
    }

    public static final Kind ROUND = Kind.of(PowerMath.NOMINAL, 5, 12, 60, 11), WORKSHOP = Kind.of(PowerMath.NOMINAL, 8, 24, 80, 15),
            TWISTER = Kind.of(240, 20, 40, (int) PowerMath.LOW_VOLTAGE, 15);

    public final Kind kind;

    public ElectricBulbBlock(Properties properties, Kind kind) {
        super(properties.lightLevel(s -> s.getValue(LIT) ? kind.light() : 0));
        this.kind = kind;
        registerDefaultState(defaultBlockState().setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LIT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return foot(state.getValue(FACING), 4, kind == ROUND ? 13 : 12);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof Entity e && e.burnt && stack.is(Reg.COPPER_NUGGETS)) {
            if (!level.isClientSide) {
                e.repair();
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.COPPER_PLACE, SoundSource.BLOCKS, 0.7f, 1.6f);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof Entity e) {
            if (e.burnt) {
                player.displayClientMessage(Component.translatable("goggles.create_circuit.bulb.burnt", kind.max()).withStyle(ChatFormatting.RED), true);
            } else {
                e.toggleSwitch();
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    public static final class Entity extends Base {
        private boolean enabled = true;
        private boolean burnt;
        private int strain;

        public Entity(BlockPos pos, BlockState state) {
            super(Reg.BULB_ENTITY.get(), pos, state);
        }

        @Override
        public Vec3 terminal(BlockState state, int index) {
            return ((Turnable) state.getBlock()).point(state, new Vec3(index == 0 ? 4 / 16.0 : 12 / 16.0, 1.5 / 16, 0.5));
        }

        public boolean isEnabled() {
            return enabled;
        }

        public boolean isBurnt() {
            return burnt;
        }

        public void toggleSwitch() {
            enabled = !enabled;
            setChanged();
        }

        private Kind kind() {
            return ((ElectricBulbBlock) getBlockState().getBlock()).kind;
        }

        void repair() {
            burnt = false;
            strain = 0;
            setChanged();
        }

        @Override
        public void setRemoteControl(boolean on) {
            if (enabled != on) {
                enabled = on;
                setChanged();
            }
        }

        @Override
        public boolean overloaded() {
            return burnt;
        }

        @Override
        public void stamp(Grid grid, int[] node) {
            if (enabled && !burnt) {
                grid.resistor(node[0], node[1], kind().ohms());
            }
        }

        @Override
        public void solved(Grid grid, int[] node) {
            double volts = Math.abs(grid.seen(node[0], node[1]));
            boolean on = enabled && !burnt;
            ports().measure(volts, on ? volts / kind().ohms() : 0, on ? volts * volts / kind().ohms() : 0);
            strain = on && volts > kind().max() ? strain + 1 : 0;
            if (strain > 40) {
                burnt = true;
                on = false;
                level.playSound(null, worldPosition, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 0.5f, 1.6f);
                ((ServerLevel) level).sendParticles(ParticleTypes.SMOKE, worldPosition.getX() + 0.5, worldPosition.getY() + 0.6,
                        worldPosition.getZ() + 0.5, 8, 0.1, 0.1, 0.1, 0.01);
            }
            boolean lit = on && volts >= kind().from();
            if (getBlockState().getValue(LIT) != lit) {
                level.setBlock(worldPosition, getBlockState().setValue(LIT, lit), Block.UPDATE_ALL);
            }
            ports().share(enabled, burnt);
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putBoolean("Enabled", enabled);
            tag.putBoolean("Burnt", burnt);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            enabled = !tag.contains("Enabled") || tag.getBoolean("Enabled");
            burnt = tag.getBoolean("Burnt");
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
            super.addToGoggleTooltip(tooltip, sneaking);
            if (burnt) {
                line(tooltip, Component.translatable("goggles.create_circuit.bulb.burnt", kind().max()).withStyle(ChatFormatting.RED));
            } else if (!enabled) {
                line(tooltip, Component.translatable("goggles.create_circuit.power.off").withStyle(ChatFormatting.RED));
            } else if (!getBlockState().getValue(LIT)) {
                line(tooltip, Component.translatable("goggles.create_circuit.bulb." + (ports().volts() < 1 ? "none" : "low"), kind().from()).withStyle(ChatFormatting.GRAY));
            }
            return true;
        }
    }
}
