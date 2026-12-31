package com.cem.create_circuit.client;

import net.createmod.catnip.data.Couple;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import com.simibubi.create.AllPartialModels;
import com.cem.create_circuit.client.editor.Screens;
import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.Liquid;
import com.cem.create_circuit.Reg;
import com.cem.create_circuit.client.ponder.CopperlogicPonder;
import com.cem.create_circuit.client.render.HandDrillRenderer;
import com.cem.create_circuit.client.render.MultimeterRenderer;
import com.cem.create_circuit.client.render.RemoteRenderer;
import com.cem.create_circuit.client.sound.MachineSounds;
import com.cem.create_circuit.client.render.Renderers;
import com.cem.create_circuit.item.CableScissorsItem;
import com.cem.create_circuit.item.RefillableItem;
import com.cem.create_circuit.net.Net;
import com.cem.create_circuit.world.Aim;
import com.simibubi.create.AllKeys;
import com.simibubi.create.foundation.item.render.SimpleCustomRenderer;
import net.createmod.ponder.foundation.PonderIndex;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import com.cem.create_circuit.client.render.CableModel;
import com.cem.create_circuit.client.render.JoinedBlocks;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

import java.util.List;

import java.util.Map;

/** Client entry point. */
@Mod(value = CreateCircuit.MOD_ID, dist = Dist.CLIENT)
public final class ClientSetup {

    public ClientSetup(IEventBus bus, ModContainer container) {
        Net.client = new ClientNet();
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            ClientDesigns.INSTANCE.clear();
            Screens.chips(Map.of());
        });
        NeoForge.EVENT_BUS.addListener(ClientSetup::aim);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> Aim.here = Aim.OFF);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> ScreenFocus.clear());
        NeoForge.EVENT_BUS.addListener(WirePreview::tick);
        NeoForge.EVENT_BUS.addListener(AeronauticsNote::tick);
        NeoForge.EVENT_BUS.addListener(MachineSounds::tick);
        NeoForge.EVENT_BUS.addListener(RemoteRenderer::tick);
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        Renderers.register(bus);
        bus.addListener(CableModel::replace);
        JoinedBlocks.register();
        ResourceLocation folding = Reg.STEEL_FOLDING_DOOR.getId();
        AllPartialModels.FOLDING_DOORS.put(folding, Couple.create(PartialModel.of(folding.withPath(p -> "block/" + p + "/fold_left")),
                PartialModel.of(folding.withPath(p -> "block/" + p + "/fold_right"))));
        bus.addListener((RegisterClientExtensionsEvent e) -> {
            for (Liquid liquid : List.of(Reg.ETCHING_ACID, Reg.SPENT_ACID, Reg.MOLTEN_ROSIN)) {
                e.registerFluidType(new LiquidLook(liquid.id), liquid.type.get());
            }
            e.registerItem(SimpleCustomRenderer.create(Reg.MULTIMETER.get(), new MultimeterRenderer()), Reg.MULTIMETER.get());
            e.registerItem(SimpleCustomRenderer.create(Reg.REMOTE.get(), new RemoteRenderer()), Reg.REMOTE.get());
            e.registerItem(SimpleCustomRenderer.create(Reg.HAND_DRILL.get(), new HandDrillRenderer()), Reg.HAND_DRILL.get());
        });
        bus.addListener((FMLClientSetupEvent e) -> e.enqueueWork(() -> {
            ItemProperties.register(Reg.SOLDERING_IRON.get(), ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, "empty"),
                    (stack, level, entity, seed) -> RefillableItem.usable(stack) ? 0 : 1);
            ItemProperties.register(Reg.CABLE_SCISSORS.get(), ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, "shut"),
                    (stack, level, entity, seed) -> CableScissorsItem.shut(entity));
            PonderIndex.addPlugin(new CopperlogicPonder());
            for (Liquid liquid : List.of(Reg.ETCHING_ACID, Reg.SPENT_ACID, Reg.MOLTEN_ROSIN)) {
                ItemBlockRenderTypes.setRenderLayer(liquid.still.get(), RenderType.translucent());
                ItemBlockRenderTypes.setRenderLayer(liquid.flowing.get(), RenderType.translucent());
            }
        }));
    }

    /** Before the game handles its keys, so that a block placed in the same tick already knows. */
    private static void aim(ClientTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        int aim = mc.player == null || mc.screen != null || !AllKeys.ctrlDown() ? Aim.OFF : AllKeys.shiftDown() ? Aim.BACK : Aim.LOOK;
        if (aim != Aim.here && mc.player != null) {
            Aim.here = aim;
            Net.aim(aim);
        }
    }

    private record LiquidLook(String id) implements IClientFluidTypeExtensions {
        @Override
        public ResourceLocation getStillTexture() {
            return ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, "block/" + id + "_still");
        }

        @Override
        public ResourceLocation getFlowingTexture() {
            return ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, "block/" + id + "_flow");
        }
    }
}
