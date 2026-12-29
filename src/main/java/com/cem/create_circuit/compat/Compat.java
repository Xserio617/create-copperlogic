package com.cem.create_circuit.compat;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Starts the connections to other mods; optional ones only when the mod is present. */
public final class Compat {

    /** Whether the vehicles of Create: Aeronautics are in the game; the handbook then has a page about them. */
    public static final boolean AERONAUTICS = ModList.get().isLoaded("aeronautics");

    private Compat() {
    }

    public static void init(IEventBus bus) {
        NeoForge.EVENT_BUS.addListener(DeployerSteps::search);
        DisplayLinks.register(bus);
        ArmTargets.register(bus);
        bus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(Schematics::register));
        if (ModList.get().isLoaded("computercraft")) {
            ComputerCraft.register(bus);
        }
    }
}
