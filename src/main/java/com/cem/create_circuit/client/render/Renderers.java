package com.cem.create_circuit.client.render;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.ColorCode;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;

public final class Renderers {

    private Renderers() {
    }

    public static void register(IEventBus bus) {
        RotorRenderer.loadModels();
        PartModels.loadModels();
        ElectricMachineRenderers.loadModels();
        MultimeterRenderer.loadModels();
        HandDrillRenderer.loadModels();
        GaugePanelRenderer.loadModels();
        RemoteRenderer.loadModels();
        RheostatRenderer.loadModels();
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerBlockEntityRenderer(Reg.BOARD_ENTITY.get(), BoardRenderer::new);
            e.registerBlockEntityRenderer(Reg.RACK_ENTITY.get(), RackRenderer::new);
            e.registerBlockEntityRenderer(Reg.SCREEN_ENTITY.get(), ScreenRenderer::new);
            e.registerBlockEntityRenderer(Reg.DYNAMO_ENTITY.get(), MachineRenderer::new);
            e.registerBlockEntityRenderer(Reg.ALTERNATOR_ENTITY.get(), MachineRenderer::new);
            e.registerBlockEntityRenderer(Reg.RING_GENERATOR_ENTITY.get(), RotorRenderer::new);
            e.registerBlockEntityRenderer(Reg.HOUSING_ENTITY.get(), WireRenderer::new);
            e.registerBlockEntityRenderer(Reg.RECTIFIER_ENTITY.get(), WireRenderer::new);
            e.registerBlockEntityRenderer(Reg.MOTOR_ENTITY.get(), MachineRenderer::new);
            e.registerBlockEntityRenderer(Reg.COPPER_COIL_ENTITY.get(), WireRenderer::new);
            e.registerBlockEntityRenderer(Reg.BATTERY_ENTITY.get(), WireRenderer::new);
            e.registerBlockEntityRenderer(Reg.INDUSTRIAL_BATTERY_ENTITY.get(), WireRenderer::new);
            e.registerBlockEntityRenderer(Reg.CREATIVE_BATTERY_ENTITY.get(), WireRenderer::new);
            e.registerBlockEntityRenderer(Reg.METER_ENTITY.get(), MeterRenderer::new);
            e.registerBlockEntityRenderer(Reg.DASHBOARD_GAUGE_ENTITY.get(), c -> MeterRenderer::gauge);
            e.registerBlockEntityRenderer(Reg.GAUGE_PANEL_ENTITY.get(), c -> new GaugePanelRenderer());
            e.registerBlockEntityRenderer(Reg.ELECTRIC_MIXER_ENTITY.get(), c -> new ElectricMachineRenderers.Mixer());
            e.registerBlockEntityRenderer(Reg.ELECTRIC_SAW_ENTITY.get(), ElectricMachineRenderers.Saw::new);
            e.registerBlockEntityRenderer(Reg.ELECTRIC_DEPLOYER_ENTITY.get(), ElectricMachineRenderers.Deployer::new);
            e.registerBlockEntityRenderer(Reg.HYDRAULIC_PRESS_ENTITY.get(), c -> new ElectricMachineRenderers.Press());
            e.registerBlockEntityRenderer(Reg.ELECTRIC_GRINDER_ENTITY.get(), c -> new ElectricMachineRenderers.Grinder());
            e.registerBlockEntityRenderer(Reg.ELECTRIC_HEATER_ENTITY.get(), WireRenderer::new);
            e.registerBlockEntityRenderer(Reg.PRINTER_ENTITY.get(), WireRenderer::new);
            e.registerEntityRenderer(Reg.PRINT_ENTITY.get(), PrintRenderer::new);
            e.registerBlockEntityRenderer(Reg.SPEAKER_ENTITY.get(), WireRenderer::new);
            e.registerBlockEntityRenderer(Reg.BULB_ENTITY.get(), WireRenderer::new);
            e.registerBlockEntityRenderer(Reg.CONNECTOR_ENTITY.get(), WireRenderer::new);
            e.registerBlockEntityRenderer(Reg.SOCKET_ENTITY.get(), WireRenderer::new);
            e.registerBlockEntityRenderer(Reg.CONTACTOR_ENTITY.get(), WireRenderer::new);
            e.registerBlockEntityRenderer(Reg.FUSE_BOX_ENTITY.get(), WireRenderer::new);
            e.registerBlockEntityRenderer(Reg.SWITCH_ENTITY.get(), WireRenderer::new);
            e.registerBlockEntityRenderer(Reg.INSULATOR_ENTITY.get(), WireRenderer::new);
            e.registerBlockEntityRenderer(Reg.TRANSFORMER_ENTITY.get(), WireRenderer::new);
            e.registerBlockEntityRenderer(Reg.RESISTOR_ENTITY.get(), LabelRenderer::new);
            e.registerBlockEntityRenderer(Reg.DIODE_ENTITY.get(), LabelRenderer::new);
            e.registerBlockEntityRenderer(Reg.CAPACITOR_ENTITY.get(), LabelRenderer::new);
            e.registerBlockEntityRenderer(Reg.RHEOSTAT_ENTITY.get(), RheostatRenderer::new);
        });
        bus.addListener((RegisterColorHandlersEvent.Block e) -> e.register(
                (state, level, pos, ring) -> ResistorRenderer.ring(ResistorRenderer.code(level, pos), ring), Reg.RESISTOR.get()));
        bus.addListener((RegisterColorHandlersEvent.Item e) -> e.register(
                (stack, ring) -> ResistorRenderer.ring(ColorCode.DEFAULT, ring), Reg.RESISTOR_ITEM.get()));
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            BoardTextures.clear();
            PrintRenderer.clear();
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> TonePictures.clear());
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> TonePictures.tick());
    }
}
