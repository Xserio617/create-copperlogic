package com.cem.create_circuit.client;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Settings of one player. */
public final class ClientConfig {

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue MACHINE_VOLUME;
    public static final ModConfigSpec.BooleanValue ADVANCED_EDITOR;
    public static final ModConfigSpec.BooleanValue LESSON_DONE;
    public static final ModConfigSpec.IntValue LESSON_STEP;
    public static final ModConfigSpec.BooleanValue AERONAUTICS_NOTE;
    public static final ModConfigSpec.BooleanValue LIBRARY_DOWNLOADS;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        MACHINE_VOLUME = b.comment("How loud motors, generators and electric machines are. 0 turns their sounds off.")
                .defineInRange("machineVolume", 1.0, 0, 1);
        ADVANCED_EDITOR = b.comment("Shows every tool of the circuit editor. The button Advanced in the editor changes this.")
                .define("advancedEditor", false);
        LESSON_DONE = b.comment("The first lesson of the circuit editor is over and does not open by itself any more.")
                .define("lessonDone", false);
        LESSON_STEP = b.comment("Where the lessons in the circuit editor go on.")
                .defineInRange("lessonStep", 1, 1, 999);
        AERONAUTICS_NOTE = b.comment("The note about the handbook page for Create: Aeronautics was shown and does not come again.")
                .define("aeronauticsNoteShown", false);
        LIBRARY_DOWNLOADS = b.comment("The commands rpm search, bolt and update in the program window may read libraries from GitHub.")
                .define("libraryDownloads", true);
        SPEC = b.build();
    }

    private ClientConfig() {
    }

    public static <T> void remember(ModConfigSpec.ConfigValue<T> setting, T value) {
        if (!setting.get().equals(value)) {
            setting.set(value);
            setting.save();
        }
    }
}
