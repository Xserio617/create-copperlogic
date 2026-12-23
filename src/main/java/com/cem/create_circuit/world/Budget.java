package com.cem.create_circuit.world;

import com.cem.create_circuit.Config;
import net.minecraft.server.level.ServerLevel;

/** Shares a fixed amount of time per server tick between all circuits. */
public final class Budget {

    private static int tick = -1;
    private static long used;
    private static long began;

    private Budget() {
    }

    /**
     * False when this tick's time is used up. A circuit that had to wait always runs in the next
     * tick, so nothing starves; it just runs at half speed under heavy load.
     */
    static boolean start(ServerLevel level, boolean waited) {
        int now = level.getServer().getTickCount();
        if (now != tick) {
            tick = now;
            used = 0;
        }
        if (!waited && used > Config.BUDGET_MICROS.get() * 1000L) {
            return false;
        }
        began = System.nanoTime();
        return true;
    }

    static void stop() {
        used += System.nanoTime() - began;
    }

    /** Microseconds used in the current or last tick. */
    public static long usedMicros() {
        return used / 1000;
    }
}
