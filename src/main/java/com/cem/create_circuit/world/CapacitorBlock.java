package com.cem.create_circuit.world;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.Grid;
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

/** Takes current until it has the voltage it hangs on, and gives it back when that goes away. */
public final class CapacitorBlock extends ElectricBlock.Lying {

    /** What it stands, as printed on the large ones. */
    public static final double MAX_VOLTS = 450;

    public CapacitorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            Net.client.openDial(pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    public static final class Entity extends Part implements Dial {
        private static final double OHMS = 0.1, TICK = 0.05;
        /** In microfarads. */
        private static final int[] SIZES = {1000, 2200, 4700, 10_000, 22_000, 47_000, 100_000};

        private int size = 10_000;
        /** Volts it is charged to; negative if the second terminal is plus. */
        private double charge;
        private int element;

        public Entity(BlockPos pos, BlockState state) {
            super(Reg.CAPACITOR_ENTITY.get(), pos, state);
        }

        public double farads() {
            return size * 1e-6;
        }

        public double charge() {
            return charge;
        }

        public double joules() {
            return farads() * charge * charge / 2;
        }

        @Override
        public int dial() {
            return Steps.nearest(SIZES, size);
        }

        @Override
        public int dials() {
            return SIZES.length;
        }

        @Override
        public String dialText(int position) {
            return number(SIZES[position] / 1000.0, SIZES[position] % 1000 == 0 ? 0 : 1) + " mF";
        }

        /** A larger one has to be filled first: the energy stays the same, not the voltage. */
        @Override
        public void setDial(int position, int range) {
            int now = SIZES[Math.clamp(position, 0, SIZES.length - 1)];
            charge *= Math.sqrt(Math.min(1, (double) size / now));
            size = now;
            Ports.changed(this);
        }

        @Override
        public String label(boolean back) {
            return dialText(dial());
        }

        @Override
        public boolean polar() {
            return false;
        }

        @Override
        public double maxVolts(int terminal) {
            return MAX_VOLTS;
        }

        /**
         * A battery whose voltage follows the current. The part of its resistance that comes from its size makes it
         * end up where the current of the whole tick takes it, so even a short circuit cannot make it swing over.
         */
        @Override
        public void stamp(Grid grid, int[] node) {
            element = grid.capacitor(node[0], node[1], charge, OHMS + TICK / farads());
        }

        @Override
        public void solved(Grid grid, int[] node) {
            double out = grid.amps(element), next = charge - out * TICK / farads();
            if (Math.abs(next - charge) > 1e-6) {
                charge = next;
                setChanged();
            }
            double volts = grid.seen(node[0], node[1]);
            ports().measure(volts, grid.heatingAmps(element), Math.abs(volts * grid.heatingAmps(element)));
            ports().share(Math.round(charge * 10));
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putInt("Size", size);
            tag.putDouble("Charge", charge);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            size = tag.contains("Size") ? SIZES[Steps.nearest(SIZES, tag.getInt("Size"))] : 10_000;
            charge = tag.getDouble("Charge");
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
            super.addToGoggleTooltip(tooltip, sneaking);
            line(tooltip, Component.literal(label(false)).withStyle(ChatFormatting.GOLD));
            line(tooltip, Component.translatable("goggles.create_circuit.capacitor.charge", number(Math.abs(charge), 1), number(joules(), 1)).withStyle(ChatFormatting.GRAY));
            return true;
        }
    }
}
