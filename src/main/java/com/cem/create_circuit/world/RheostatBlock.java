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

/** A resistor with a slider. A click sets it, and so do an Interface Module and a processor beside it. */
public final class RheostatBlock extends ElectricBlock.Lying {

    public RheostatBlock(Properties properties) {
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
        /** The slider has one position for each value of a byte. */
        public static final int TOP = 255;
        private static final double LEAST = 0.1;
        private static final int[] RANGES = {100, 1000, 10_000};

        /** At 0 all of the wire is in the way, at {@link #TOP} nearly nothing: a cut cable turns things down, not up. */
        private int slider = 128;
        private int range = 1;
        private int element;

        public Entity(BlockPos pos, BlockState state) {
            super(Reg.RHEOSTAT_ENTITY.get(), pos, state);
        }

        public double ohms() {
            return ohms(slider);
        }

        private double ohms(int position) {
            return Math.max(LEAST, RANGES[range] * (double) (TOP - position) / TOP);
        }

        @Override
        public int dial() {
            return slider;
        }

        @Override
        public int dials() {
            return TOP + 1;
        }

        @Override
        public String dialText(int position) {
            double ohms = ohms(position);
            return ohms >= 1000 ? number(ohms / 1000, 2) + " k\u03A9" : number(ohms, ohms < 100 ? 1 : 0) + " \u03A9";
        }

        @Override
        public int range() {
            return range;
        }

        @Override
        public List<String> ranges() {
            return List.of("100 \u03A9", "1 k\u03A9", "10 k\u03A9");
        }

        @Override
        public void setDial(int position, int newRange) {
            int now = Math.clamp(position, 0, TOP), wide = Math.clamp(newRange, 0, RANGES.length - 1);
            if (now != slider || wide != range) {
                slider = now;
                range = wide;
                Ports.changed(this);
            }
        }

        @Override
        public void setRemoteLevel(int level) {
            setDial(level, range);
        }

        @Override
        public String label(boolean back) {
            return dialText(slider);
        }

        @Override
        public boolean polar() {
            return false;
        }

        /** The voltage at which it gets as hot as it may. */
        @Override
        public double maxVolts(int terminal) {
            return Math.min(PowerMath.HIGH_VOLTAGE, Math.sqrt(ResistorBlock.MAX_WATTS * ohms()));
        }

        @Override
        public boolean hot() {
            return ports().watts() > ResistorBlock.MAX_WATTS;
        }

        @Override
        public void stamp(Grid grid, int[] node) {
            element = grid.resistor(node[0], node[1], ohms());
        }

        @Override
        public void solved(Grid grid, int[] node) {
            double volts = Math.abs(grid.seen(node[0], node[1])), amps = grid.heatingAmps(element);
            ports().measure(volts, amps, volts * amps);
            ports().share();
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putInt("Slider", slider);
            tag.putInt("Range", range);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            slider = tag.contains("Slider") ? Math.clamp(tag.getInt("Slider"), 0, TOP) : 128;
            range = tag.contains("Range") ? Math.clamp(tag.getInt("Range"), 0, RANGES.length - 1) : 1;
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
            super.addToGoggleTooltip(tooltip, sneaking);
            line(tooltip, Component.translatable("goggles.create_circuit.rheostat.slider", label(false), slider, TOP).withStyle(ChatFormatting.GOLD));
            line(tooltip, Component.translatable("goggles.create_circuit.resistor.heat", Math.round(ports().watts()), (int) ResistorBlock.MAX_WATTS)
                    .withStyle(ChatFormatting.GRAY));
            return true;
        }
    }
}
