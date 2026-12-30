package com.cem.create_circuit.client.render;

import com.cem.create_circuit.Reg;
import com.simibubi.create.CreateClient;
import com.simibubi.create.foundation.block.connected.AllCTTypes;
import com.simibubi.create.foundation.block.connected.CTModel;
import com.simibubi.create.foundation.block.connected.CTSpriteShifter;
import com.simibubi.create.foundation.block.connected.SimpleCTBehaviour;
import net.minecraft.resources.ResourceLocation;

import java.util.Set;

/** Building blocks with a frame. Side by side they share one frame, like Create's casings. */
public final class JoinedBlocks {

    private static final Set<String> PLATES = Set.of("steel_plating", "dark_plating", "brass_plating", "concrete_panel", "vent_panel");

    private JoinedBlocks() {
    }

    public static void register() {
        for (var block : Reg.BUILDING) {
            ResourceLocation id = block.getId();
            if (PLATES.contains(id.getPath()) || id.getPath().endsWith("workshop_panel")) {
                ResourceLocation alone = id.withPrefix("block/");
                var shift = CTSpriteShifter.getCT(AllCTTypes.OMNIDIRECTIONAL, alone, alone.withSuffix("_connected"));
                CreateClient.MODEL_SWAPPER.getCustomBlockModels().register(id, model -> new CTModel(model, new SimpleCTBehaviour(shift)));
            }
        }
    }
}
