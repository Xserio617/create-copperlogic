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
import java.util.Locale;

/** Lets current through from its first terminal to the one with the ring. A Zener diode gives way backwards at a chosen voltage. */
public final class DiodeBlock extends ElectricBlock.Lying {

    private final boolean zener;

    public DiodeBlock(Properties properties, boolean zener) {
        super(properties);
        this.zener = zener;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!zener) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            Net.client.openDial(pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    /** What it does right now, for the goggles. */
    public enum Work { IDLE, OPEN, BLOCKS, HALF, HOLDS }

    public static final class Entity extends Part implements Dial {
        public static final double DROP = 0.7;
        private static final double OHMS = 0.02;
        /** So much heat it gives off for ever: about 25 A through a diode. */
        private static final double DIODE_WATTS = 30, ZENER_WATTS = 500;
        private static final int[] VOLTS = {3, 5, 6, 9, 12, 15, 18, 24, 30, 36, 48, 60, 72, 96, 120, 150, 180, 240};

        private int volts = 24;
        private int valve;
        private Work work = Work.IDLE;

        public Entity(BlockPos pos, BlockState state) {
            super(Reg.DIODE_ENTITY.get(), pos, state);
        }

        public boolean zener() {
            return ((DiodeBlock) getBlockState().getBlock()).zener;
        }

        /** Volts at which a Zener diode gives way. */
        public int zenerVolts() {
            return volts;
        }

        public Work work() {
            return work;
        }

        public double maxWatts() {
            return zener() ? ZENER_WATTS : DIODE_WATTS;
        }

        @Override
        public int dial() {
            return Steps.nearest(VOLTS, volts);
        }

        @Override
        public int dials() {
            return zener() ? VOLTS.length : 1;
        }

        @Override
        public String dialText(int position) {
            return VOLTS[position] + " V";
        }

        @Override
        public void setDial(int position, int range) {
            volts = VOLTS[Math.clamp(position, 0, VOLTS.length - 1)];
            Ports.changed(this);
        }

        @Override
        public String label(boolean back) {
            String arrow = back ? "|<" : ">|";
            return zener() ? arrow + " " + volts + " V" : arrow;
        }

        @Override
        public boolean hot() {
            return ports().watts() > maxWatts();
        }

        @Override
        public double maxVolts(int terminal) {
            // more heat than it stands counts like as much more voltage
            return hot() ? Math.abs(ports().volts()) * maxWatts() / ports().watts() : PowerMath.RECTIFIER_VOLTAGE;
        }

        @Override
        public void stamp(Grid grid, int[] node) {
            valve = grid.valve(node[0], node[1], DROP, zener() ? volts : Double.POSITIVE_INFINITY, OHMS);
        }

        @Override
        public void solved(Grid grid, int[] node) {
            double amps = grid.throughValve(valve), direct = grid.volts(node[0], node[1]), wave = Math.abs(grid.wave(node[0], node[1]));
            work = amps < -1e-3 ? Work.HOLDS : amps > 1e-3 ? wave > 1 ? Work.HALF : Work.OPEN : direct < -0.5 ? Work.BLOCKS : Work.IDLE;
            ports().measure(grid.seen(node[0], node[1]), grid.heatingValve(valve), grid.valveWatts(valve));
            ports().share(work);
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putInt("Zener", volts);
            tag.putInt("Work", work.ordinal());
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            volts = tag.contains("Zener") ? VOLTS[Steps.nearest(VOLTS, tag.getInt("Zener"))] : 24;
            work = Work.values()[Math.clamp(tag.getInt("Work"), 0, Work.values().length - 1)];
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
            super.addToGoggleTooltip(tooltip, sneaking);
            if (zener()) {
                line(tooltip, Component.translatable("goggles.create_circuit.zener.volts", volts).withStyle(ChatFormatting.GOLD));
            }
            line(tooltip, Component.translatable("goggles.create_circuit.diode." + work.name().toLowerCase(Locale.ROOT)).withStyle(ChatFormatting.GRAY));
            return true;
        }
    }
}
