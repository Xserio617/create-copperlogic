package com.cem.create_circuit;

import com.cem.create_circuit.world.Overvoltage;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Server side balance and performance settings. */
public final class Config {

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue NEEDS_POWER;
    public static final ModConfigSpec.IntValue FREE_COST;
    public static final ModConfigSpec.IntValue COST_PER_FE;
    public static final ModConfigSpec.IntValue BUDGET_MICROS;
    public static final ModConfigSpec.IntValue LIBRARY_MEGABYTES;
    public static final ModConfigSpec.BooleanValue GATES_ONLY;
    public static final ModConfigSpec.EnumValue<Overvoltage.Damage> OVERVOLTAGE;
    public static final ModConfigSpec.BooleanValue BARE_WIRES_HURT;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        NEEDS_POWER = b.comment("Large circuits need energy (FE).").define("needsPower", true);
        FREE_COST = b.comment("Circuits up to this part cost run without energy.").defineInRange("freeCost", 64, 0, 1_000_000);
        COST_PER_FE = b.comment("Part cost that uses one FE per tick.").defineInRange("costPerFe", 32, 1, 1_000_000);
        BUDGET_MICROS = b.comment("Time all circuits of the server may use per tick, in microseconds.",
                "Circuits that do not fit run in the next tick.").defineInRange("budgetMicros", 2000, 100, 50_000);
        LIBRARY_MEGABYTES = b.comment("Room for all printed designs and chips of the world, in megabytes. They are never deleted,",
                "because a card may lie in any chest. When it is full, nothing new can be printed.").defineInRange("libraryMegabytes", 64, 1, 1024);
        GATES_ONLY = b.comment("Purist mode: only gates, analog, wiring, time, panel and world parts can be printed.",
                "Memory, arithmetic and processors must be built from gates.").define("gatesOnly", false);
        OVERVOLTAGE = b.comment("What too much voltage may do to batteries, motors, magnets, sockets and wires:",
                "NONE nothing, FIRE burns the block, EXPLOSION also blows it up at three times its voltage.")
                .defineEnum("overvoltage", Overvoltage.Damage.EXPLOSION);
        BARE_WIRES_HURT = b.comment("Touching a live Copper Wire or High-Voltage Line hurts, unless it is wrapped in Dried Kelp.")
                .define("bareWiresHurt", true);
        SPEC = b.build();
    }

    private Config() {
    }
}
