package com.cem.create_circuit.world;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.Grid;
import com.cem.create_circuit.logic.PowerMath;
import com.cem.create_circuit.net.Net;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;

/** Cuts both wires as soon as the voltage or the current reaches a limit that the player sets. Only a hand switches it on again. */
public final class FuseBoxBlock extends SwitchBlock {

    /** Highest limits that can be set. 0 switches a limit off. */
    public static final int MAX_VOLTS = (int) PowerMath.HIGH_VOLTAGE, MAX_AMPS = 40;
    static final int DEFAULT_AMPS = 16;

    public FuseBoxBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(CLOSED, true));
    }

    /** A click switches it, sneaking opens the menu with the limits. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof Entity e) {
            if (player.isSecondaryUseActive()) {
                if (level.isClientSide) {
                    Net.client.openFuseBox(pos, e.voltLimit, e.ampLimit);
                }
            } else if (!level.isClientSide) {
                e.flip(Trip.NONE, 0, !state.getValue(CLOSED));
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    /** What has opened it. */
    private enum Trip { NONE, VOLTS, AMPS }

    public static final class Entity extends SwitchBlock.Entity {
        private Trip trip = Trip.NONE;
        /** Measured when it opened. */
        private double seen;
        private int voltLimit, ampLimit = DEFAULT_AMPS;

        public Entity(BlockPos pos, BlockState state) {
            super(Reg.FUSE_BOX_ENTITY.get(), pos, state);
        }

        public int voltLimit() {
            return voltLimit;
        }

        public int ampLimit() {
            return ampLimit;
        }

        public void setLimits(int volts, int amps) {
            voltLimit = Math.clamp(volts, 0, MAX_VOLTS);
            ampLimit = Math.clamp(amps, 0, MAX_AMPS);
            Ports.changed(this);
        }

        @Override
        public boolean overloaded() {
            return trip != Trip.NONE;
        }

        private void flip(Trip why, double value, boolean closed) {
            trip = why;
            seen = value;
            set(level, worldPosition, getBlockState(), closed);
            setChanged();
        }

        @Override
        public void solved(Grid grid, int[] node) {
            read(grid, node);
            if (closed()) {
                double volts = Math.abs(ports().volts()), amps = ports().amps();
                if (voltLimit > 0 && volts >= voltLimit) {
                    flip(Trip.VOLTS, volts, false);
                } else if (ampLimit > 0 && amps >= ampLimit) {
                    flip(Trip.AMPS, amps, false);
                }
            }
            ports().share(trip);
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putInt("Trip", trip.ordinal());
            tag.putDouble("Seen", seen);
            tag.putInt("VoltLimit", voltLimit);
            tag.putInt("AmpLimit", ampLimit);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            trip = Trip.values()[Math.clamp(tag.getInt("Trip"), 0, 2)];
            seen = tag.getDouble("Seen");
            voltLimit = tag.getInt("VoltLimit");
            ampLimit = tag.contains("AmpLimit") ? tag.getInt("AmpLimit") : DEFAULT_AMPS;
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
            super.addToGoggleTooltip(tooltip, sneaking);
            if (trip != Trip.NONE) {
                boolean volts = trip == Trip.VOLTS;
                line(tooltip, Component.translatable("goggles.create_circuit.fuse_box.tripped", number(seen, 1) + (volts ? " V" : " A"),
                        volts ? voltLimit + " V" : ampLimit + " A").withStyle(ChatFormatting.RED));
            }
            line(tooltip, Component.translatable("goggles.create_circuit.fuse_box.limits", limit(voltLimit, "V"), limit(ampLimit, "A"))
                    .withStyle(ChatFormatting.GOLD));
            line(tooltip, Component.translatable("goggles.create_circuit.fuse_box.menu").withStyle(ChatFormatting.GRAY));
            return true;
        }

        private static Component limit(int value, String unit) {
            return value > 0 ? Component.literal(value + " " + unit) : Component.translatable("goggles.create_circuit.fuse_box.none");
        }
    }
}
