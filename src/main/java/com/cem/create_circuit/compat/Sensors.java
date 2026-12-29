package com.cem.create_circuit.compat;

import com.cem.create_circuit.world.ModuleBlock;
import com.cem.create_circuit.world.PowerNode;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.gauge.StressGaugeBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Turns the state of a neighbouring block into a byte. Uses NeoForge capabilities, so every mod with
 * ordinary inventories, tanks or FE storage works without special support.
 */
public final class Sensors {

    /** Order is stored in designs; only append. */
    public enum Mode { ITEMS, FLUID, ENERGY, SPEED, STRESS, COMPARATOR, REVERSED, ITEM_COUNT, LIGHT, VOLTAGE, VEHICLE;

        /** The name of a mode. The Interface Module had more modes of its own before the last one came, so that one is behind them. */
        public static String key(int mode) {
            return "module.create_circuit.mode." + (mode == VEHICLE.ordinal() ? ModuleBlock.VEHICLE : mode);
        }
    }

    private static final Mode[] MODES = Mode.values();

    private Sensors() {
    }

    /** 0-255, or -1 when the block has nothing of that kind. {@code face} is the touched face. */
    public static int read(Level level, BlockPos pos, Direction face, int mode) {
        if (mode < 0 || mode >= MODES.length || !level.isLoaded(pos)) {
            return -1;
        }
        return switch (MODES[mode]) {
            case ITEMS -> items(level.getCapability(Capabilities.ItemHandler.BLOCK, pos, face), false);
            case ITEM_COUNT -> items(level.getCapability(Capabilities.ItemHandler.BLOCK, pos, face), true);
            case FLUID -> fluid(level.getCapability(Capabilities.FluidHandler.BLOCK, pos, face));
            case ENERGY -> {
                IEnergyStorage e = level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, face);
                yield e == null ? -1 : percent(e.getEnergyStored(), e.getMaxEnergyStored());
            }
            case SPEED -> level.getBlockEntity(pos) instanceof KineticBlockEntity k
                    ? Math.min(255, Math.round(Math.abs(k.getSpeed()))) : -1;
            case REVERSED -> level.getBlockEntity(pos) instanceof KineticBlockEntity k ? k.getSpeed() < 0 ? 1 : 0 : -1;
            case STRESS -> level.getBlockEntity(pos) instanceof StressGaugeBlockEntity g
                    ? percent(g.getNetworkStress(), g.getNetworkCapacity()) : -1;
            case COMPARATOR -> {
                BlockState s = level.getBlockState(pos);
                yield s.hasAnalogOutputSignal() ? s.getAnalogOutputSignal(level, pos) : -1;
            }
            case LIGHT -> level.getMaxLocalRawBrightness(pos);
            case VOLTAGE -> {
                BlockEntity be = level.getBlockEntity(pos);
                if (be instanceof PowerNode node) {
                    yield Math.clamp(node.voltage(), 0, 255);
                }
                yield be == null ? -1 : ElectricMods.voltage(be);
            }
            case VEHICLE -> VehicleSensors.read(level.getBlockEntity(pos));
        };
    }

    private static int percent(double value, double max) {
        // anything above zero shows as at least 1, so "empty" can be told from "nearly empty"
        return max <= 0 || value <= 0 ? 0 : (int) Math.clamp(Math.floor(value * 100 / max), 1, 100);
    }

    private static int items(IItemHandler h, boolean count) {
        if (h == null) {
            return -1;
        }
        double fill = 0;
        long items = 0;
        for (int i = 0; i < h.getSlots(); i++) {
            var stack = h.getStackInSlot(i);
            if (!stack.isEmpty()) {
                items += stack.getCount();
                fill += stack.getCount() / (double) Math.max(1, Math.min(h.getSlotLimit(i), stack.getMaxStackSize()));
            }
        }
        return count ? (int) Math.min(255, items) : percent(fill, h.getSlots());
    }

    private static int fluid(IFluidHandler h) {
        if (h == null) {
            return -1;
        }
        double amount = 0;
        double capacity = 0;
        for (int i = 0; i < h.getTanks(); i++) {
            amount += h.getFluidInTank(i).getAmount();
            capacity += h.getTankCapacity(i);
        }
        return percent(amount, capacity);
    }
}
