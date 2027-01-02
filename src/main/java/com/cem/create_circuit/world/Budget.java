package com.cem.create_circuit.world;

import com.cem.create_circuit.Config;
import net.minecraft.server.level.ServerLevel;

public final class Budget {

    private static int tick = -1;
    private static long used;
    private static long began;

    private Budget() {
    }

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

    public static long usedMicros() {
        return used / 1000;
    }
}
