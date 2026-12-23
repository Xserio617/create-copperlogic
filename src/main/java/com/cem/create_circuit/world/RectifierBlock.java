package com.cem.create_circuit.world;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.Grid;
import com.cem.create_circuit.logic.PowerMath;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Four diodes and a capacitor (id {@code voltage_converter}, which it was before 2.13): alternating current goes
 * in at the tall terminals, direct current comes out at the low ones. It gives the peak of the wave less two diodes.
 */
public final class RectifierBlock extends ElectricBlock.Standing {

    public RectifierBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    public static final class Entity extends Base {
        private static final double OHMS = 0.1;
        /** Taken from the alternating side: no more than a cord carries for ever. */
        private static final double AMPS = 19;

        private double ohms = OHMS;
        private int bridge;
        private double outVolts, outAmps;

        public Entity(BlockPos pos, BlockState state) {
            super(Reg.RECTIFIER_ENTITY.get(), pos, state);
        }

        public double outVolts() {
            return outVolts;
        }

        public double outAmps() {
            return outAmps;
        }

        @Override
        public int terminals() {
            return 4;
        }

        /** 0 and 1 take alternating current, 2 is plus and 3 minus. */
        @Override
        public Vec3 terminal(BlockState state, int index) {
            return ((Turnable) state.getBlock()).point(state, new Vec3(index % 2 == 0 ? 4.5 / 16 : 11.5 / 16, index < 2 ? 15.5 / 16 : 11.5 / 16, index < 2 ? 11.5 / 16 : 2.5 / 16));
        }

        @Override
        public double maxVolts(int terminal) {
            return terminal < 2 ? PowerMath.RECTIFIER_VOLTAGE : PowerMath.RECTIFIER_VOLTAGE * PowerMath.PEAK;
        }

        @Override
        public void stamp(Grid grid, int[] node) {
            bridge = grid.bridge(node[0], node[1], node[2], node[3], ohms);
        }

        @Override
        public void solved(Grid grid, int[] node) {
            outAmps = grid.throughBridge(bridge);
            outVolts = grid.volts(node[2], node[3]);
            double in = Math.abs(grid.seen(node[0], node[1])), amps = outAmps * (grid.alternates(node[0], node[1]) ? PowerMath.PEAK : 1);
            // gives way like a generator does instead of burning the cords on it
            ohms = Math.clamp(ohms * amps / AMPS, OHMS, 1e5);
            ports().measure(in, amps, in * amps);
            ports().share(Math.round(outVolts * 10), Math.round(outAmps * 10));
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putDouble("Ohms", ohms);
            tag.putDouble("OutVolts", outVolts);
            tag.putDouble("OutAmps", outAmps);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            ohms = Math.clamp(tag.getDouble("Ohms"), OHMS, 1e5);
            outVolts = tag.getDouble("OutVolts");
            outAmps = tag.getDouble("OutAmps");
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
            super.addToGoggleTooltip(tooltip, sneaking);
            line(tooltip, Component.translatable("goggles.create_circuit.rectifier.out", volts(outVolts, 0, 1), number(outAmps, 2)).withStyle(ChatFormatting.GOLD));
            if (outAmps < 0.01) {
                line(tooltip, Component.translatable("goggles.create_circuit.rectifier.idle").withStyle(ChatFormatting.GRAY));
            } else if (ohms > OHMS * 1.05) {
                line(tooltip, Component.translatable("goggles.create_circuit.generator.amps", (int) AMPS).withStyle(ChatFormatting.YELLOW));
            }
            return true;
        }
    }
}
