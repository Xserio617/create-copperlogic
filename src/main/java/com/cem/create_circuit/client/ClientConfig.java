package com.cem.create_circuit.client;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Settings of one player. */
public final class ClientConfig {

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue MACHINE_VOLUME;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        MACHINE_VOLUME = b.comment("How loud motors, generators and electric machines are. 0 turns their sounds off.")
                .defineInRange("machineVolume", 1.0, 0, 1);
        SPEC = b.build();
    }

    private ClientConfig() {
    }
}
