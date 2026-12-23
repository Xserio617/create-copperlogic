package com.cem.create_circuit.compat;

import com.cem.create_circuit.CreateCircuit;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.lang.reflect.Method;

/**
 * Volt readings from TFMG and Power Grid. Neither is needed to build or run this mod, so they are
 * reached by name. Energy itself needs no bridge: both hand out FE to neighbouring blocks.
 */
final class ElectricMods {

    private static final Class<?> TFMG = find("com.drmangotea.tfmg.content.electricity.base.IElectric");
    private static final Method TFMG_DATA = method(TFMG, "getData");
    private static final Method TFMG_VOLTAGE = TFMG_DATA == null ? null : method(TFMG_DATA.getReturnType(), "getVoltage");

    private static final Class<?> GRID = find("org.patryk3211.powergrid.electricity.base.ElectricBlockEntity");
    private static final Method GRID_BEHAVIOUR = method(GRID, "getElectricBehaviour");
    private static final Method GRID_HAS = GRID_BEHAVIOUR == null ? null
            : method(GRID_BEHAVIOUR.getReturnType(), "hasTerminal", int.class);
    private static final Method GRID_TERMINAL = GRID_BEHAVIOUR == null ? null
            : method(GRID_BEHAVIOUR.getReturnType(), "getTerminal", int.class);
    private static final Method GRID_VOLTAGE = GRID_TERMINAL == null ? null
            : method(GRID_TERMINAL.getReturnType(), "getVoltage");

    private static boolean failed;

    private ElectricMods() {
    }

    private static Class<?> find(String name) {
        try {
            return Class.forName(name, false, ElectricMods.class.getClassLoader());
        } catch (ClassNotFoundException | LinkageError e) {
            return null;
        }
    }

    private static Method method(Class<?> owner, String name, Class<?>... args) {
        try {
            return owner == null ? null : owner.getMethod(name, args);
        } catch (NoSuchMethodException | LinkageError e) {
            CreateCircuit.LOGGER.warn("{} changed: {} is missing, voltage readings are off", owner.getName(), name);
            return null;
        }
    }

    /** Voltage, capped at 255, or -1 when the block is not electric. */
    static int voltage(BlockEntity be) {
        try {
            if (TFMG_VOLTAGE != null && TFMG.isInstance(be)) {
                Object data = TFMG_DATA.invoke(be);
                return data == null ? 0 : clip(((Number) TFMG_VOLTAGE.invoke(data)).doubleValue());
            }
            if (GRID_VOLTAGE != null && GRID_HAS != null && GRID.isInstance(be)) {
                Object b = GRID_BEHAVIOUR.invoke(be);
                if (b == null || !(boolean) GRID_HAS.invoke(b, 0)) {
                    return 0;
                }
                double first = terminal(b, 0);
                return clip((boolean) GRID_HAS.invoke(b, 1) ? first - terminal(b, 1) : first);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            if (!failed) {
                failed = true;
                CreateCircuit.LOGGER.warn("Voltage reading failed", e);
            }
        }
        return -1;
    }

    private static double terminal(Object behaviour, int i) throws ReflectiveOperationException {
        Object node = GRID_TERMINAL.invoke(behaviour, i);
        return node == null ? 0 : ((Number) GRID_VOLTAGE.invoke(node)).doubleValue();
    }

    private static int clip(double v) {
        return (int) Math.clamp(Math.round(Math.abs(v)), 0, 255);
    }
}
