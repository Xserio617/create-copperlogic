package com.cem.create_circuit.compat;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;

public final class Compat {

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
