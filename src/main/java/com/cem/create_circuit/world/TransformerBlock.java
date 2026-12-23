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
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Locale;

/**
 * Two windings on one core: divides the voltage on its tall terminals, or multiplies the one on its low
 * terminals. Only a changing current gets from one winding to the other, so direct current does not pass.
 */
public final class TransformerBlock extends ElectricBlock.Standing {

    /** Most turns of one winding. */
    public static final int TURNS = 20;
    /** The choices of worlds before 2.14, to one turn on the low side. */
    private static final int[] OLD_RATIOS = {2, 3, 4, 5, 6, 8, 10, 12, 16, 20};

    public TransformerBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide && level.getBlockEntity(pos) instanceof Entity) {
            Net.client.openTransformer(pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** "4 : 1" for 16 and 4 turns, "6.67 : 1" for 20 and 3. */
    public static String ratio(int high, int low) {
        return (high % low == 0 ? String.valueOf(high / low) : String.format(Locale.ROOT, "%.2f", (double) high / low)) + " : 1";
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    public static final class Entity extends Base {
        /** Loss of the windings, seen from the low side. */
        private static final double OHMS = 0.05;

        private int high = 16, low = 4;
        private int coupling;
        private double lowVolts, lowAmps;
        /** Gets direct current. */
        private boolean wrong;

        public Entity(BlockPos pos, BlockState state) {
            super(Reg.TRANSFORMER_ENTITY.get(), pos, state);
        }

        public int highTurns() {
            return high;
        }

        public int lowTurns() {
            return low;
        }

        public double ratio() {
            return (double) high / low;
        }

        /** The tall terminals keep at least as many turns as the low ones, so they stay the side of the high voltage. */
        public void setTurns(int high, int low) {
            this.low = Math.clamp(low, 1, TURNS);
            this.high = Math.clamp(high, this.low, TURNS);
            Ports.changed(this);
        }

        public double lowVolts() {
            return lowVolts;
        }

        public boolean wrong() {
            return wrong;
        }

        /** Above 0 when power goes from the high to the low side. */
        public double lowAmps() {
            return lowAmps;
        }

        @Override
        public int terminals() {
            return 4;
        }

        /** 0 and 1 are the tall ones for the high voltage, 2 and 3 the low ones. */
        @Override
        public Vec3 terminal(BlockState state, int index) {
            return ((Turnable) state.getBlock()).point(state, new Vec3(index % 2 == 0 ? 4.5 / 16 : 11.5 / 16, index < 2 ? 15.5 / 16 : 6.5 / 16, index < 2 ? 11.5 / 16 : 1.5 / 16));
        }

        @Override
        public double maxVolts(int terminal) {
            return PowerMath.HIGH_VOLTAGE;
        }

        @Override
        public void stamp(Grid grid, int[] node) {
            coupling = grid.coupling(node[0], node[1], node[2], node[3], ratio(), OHMS);
        }

        @Override
        public void solved(Grid grid, int[] node) {
            double highVolts = Math.abs(grid.wave(node[0], node[1])), out = grid.wave(node[2], node[3]);
            lowAmps = grid.throughCoupling(coupling) * Math.signum(out);
            lowVolts = Math.abs(out);
            wrong = Math.max(Math.abs(grid.volts(node[0], node[1])), Math.abs(grid.volts(node[2], node[3]))) > 1;
            ports().measure(highVolts, Math.abs(lowAmps) / ratio(), Math.abs(highVolts * lowAmps) / ratio());
            ports().share(high, low, Math.round(lowVolts * 10), Math.round(lowAmps * 10), wrong);
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putInt("HighTurns", high);
            tag.putInt("LowTurns", low);
            tag.putDouble("LowVolts", lowVolts);
            tag.putDouble("LowAmps", lowAmps);
            tag.putBoolean("Wrong", wrong);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            if (tag.contains("LowTurns")) {
                low = Math.clamp(tag.getInt("LowTurns"), 1, TURNS);
                high = Math.clamp(tag.getInt("HighTurns"), low, TURNS);
            } else if (tag.contains("Choice")) {
                low = 1;
                high = OLD_RATIOS[Math.clamp(tag.getInt("Choice"), 0, OLD_RATIOS.length - 1)];
            }
            lowVolts = tag.getDouble("LowVolts");
            lowAmps = tag.getDouble("LowAmps");
            wrong = tag.getBoolean("Wrong");
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
            super.addToGoggleTooltip(tooltip, sneaking);
            line(tooltip, Component.translatable("goggles.create_circuit.transformer.low", volts(lowVolts, ports().hertz(), 1), number(Math.abs(lowAmps), 2))
                    .withStyle(ChatFormatting.AQUA));
            line(tooltip, Component.translatable("goggles.create_circuit.transformer.ratio", high, low, TransformerBlock.ratio(high, low)).withStyle(ChatFormatting.GOLD));
            if (wrong) {
                needs(tooltip, "ac");
            }
            // with no power it does not matter which way it would go
            if (Math.abs(lowAmps) > 0.01) {
                line(tooltip, Component.translatable("goggles.create_circuit.transformer." + (lowAmps * lowVolts > 0 ? "down" : "up")).withStyle(ChatFormatting.GRAY));
            }
            return true;
        }
    }
}
