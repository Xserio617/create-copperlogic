package com.cem.create_circuit.client;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Settings of one player. */
public final class ClientConfig {

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue MACHINE_VOLUME;
    public static final ModConfigSpec.BooleanValue ADVANCED_EDITOR;
    public static final ModConfigSpec.BooleanValue LESSON_DONE;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        MACHINE_VOLUME = b.comment("How loud motors, generators and electric machines are. 0 turns their sounds off.")
                .defineInRange("machineVolume", 1.0, 0, 1);
        ADVANCED_EDITOR = b.comment("Shows every tool of the circuit editor. The button Advanced in the editor changes this.")
                .define("advancedEditor", false);
        LESSON_DONE = b.comment("The first lesson of the circuit editor is over and does not open by itself any more.")
                .define("lessonDone", false);
        SPEC = b.build();
    }

    private ClientConfig() {
    }

    public static void remember(ModConfigSpec.BooleanValue setting, boolean value) {
        if (setting.get() != value) {
            setting.set(value);
            setting.save();
        }
    }
}
