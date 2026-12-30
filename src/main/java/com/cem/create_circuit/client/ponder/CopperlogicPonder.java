package com.cem.create_circuit.client.ponder;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.Reg;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.List;

/** The scenes shown when holding W over an item. The layouts are the files in assets/create_circuit/ponder. */
public final class CopperlogicPonder implements PonderPlugin {

    private static final ResourceLocation TAG = ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, "copperlogic");

    @Override
    public String getModId() {
        return CreateCircuit.MOD_ID;
    }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        PonderSceneRegistrationHelper<DeferredHolder<?, ?>> h = helper.withKeyFunction(DeferredHolder::getId);
        h.forComponents(Reg.TABLE_ITEM, Reg.CREATIVE_TABLE_ITEM)
                .addStoryBoard("rule", BoardScenes::rule, TAG)
                .addStoryBoard("table", BoardScenes::table, TAG)
                .addStoryBoard("volts", BoardScenes::volts, TAG)
                .addStoryBoard("board", BoardScenes::board, TAG);
        h.forComponents(Reg.COPPER_WIRE, Reg.POWER_CORD, Reg.CABLE_SCISSORS, Reg.CONNECTOR_ITEM, Reg.BULB_ITEM, Reg.ROUND_BULB_ITEM, Reg.TWISTER_BULB_ITEM)
                .addStoryBoard("wires", PowerScenes::wires, TAG);
        h.forComponents(Reg.BATTERY_ITEM, Reg.INDUSTRIAL_BATTERY_ITEM, Reg.CREATIVE_BATTERY_ITEM)
                .addStoryBoard("batteries", MachineScenes::batteries, TAG)
                .addStoryBoard("power", PowerScenes::power, TAG)
                .addStoryBoard("rectifier", PowerScenes::rectifier, TAG);
        h.forComponents(Reg.VOLTMETER_ITEM, Reg.AMMETER_ITEM)
                .addStoryBoard("meters", MachineScenes::meters, TAG)
                .addStoryBoard("resistor", PowerScenes::resistor, TAG);
        h.forComponents(Reg.ELECTRIC_MIXER_ITEM)
                .addStoryBoard("electric_mixer", MachineScenes::mixer, TAG);
        h.forComponents(Reg.ELECTRIC_SAW_ITEM, Reg.ELECTRIC_DEPLOYER_ITEM)
                .addStoryBoard("electric_saw", MachineScenes::saw, TAG)
                .addStoryBoard("electric_mixer", MachineScenes::mixer, TAG);
        h.forComponents(Reg.ELECTRIC_HEATER_ITEM)
                .addStoryBoard("electric_heater", MachineScenes::heater, TAG)
                .addStoryBoard("electric_mixer", MachineScenes::mixer, TAG);
        h.forComponents(Reg.ELECTRIC_GRINDER_ITEM)
                .addStoryBoard("electric_grinder", MachineScenes::grinder, TAG);
        h.forComponents(Reg.HYDRAULIC_PRESS_ITEM, Reg.MOLTEN_ROSIN.bucket)
                .addStoryBoard("hydraulic_press", MachineScenes::press, TAG)
                .addStoryBoard("electric_mixer", MachineScenes::mixer, TAG);
        h.forComponents(Reg.ALTERNATOR_ITEM)
                .addStoryBoard("power", PowerScenes::power, TAG)
                .addStoryBoard("rectifier", PowerScenes::rectifier, TAG)
                .addStoryBoard("wires", PowerScenes::wires, TAG);
        h.forComponents(Reg.INDUSTRIAL_GENERATOR_ITEM, Reg.HOUSING_ITEM)
                .addStoryBoard("housing", PowerScenes::housing, TAG)
                .addStoryBoard("utility", PowerScenes::utility, TAG);
        h.forComponents(Reg.RECTIFIER_ITEM)
                .addStoryBoard("rectifier", PowerScenes::rectifier, TAG)
                .addStoryBoard("power", PowerScenes::power, TAG);
        h.forComponents(Reg.UTILITY_GENERATOR_ITEM)
                .addStoryBoard("utility", PowerScenes::utility, TAG)
                .addStoryBoard("housing", PowerScenes::housing, TAG);
        h.forComponents(Reg.COPPER_COIL_ITEM)
                .addStoryBoard("power", PowerScenes::power, TAG)
                .addStoryBoard("motor", PowerScenes::motor, TAG);
        h.forComponents(Reg.MOTOR_ITEM)
                .addStoryBoard("motor", PowerScenes::motor, TAG)
                .addStoryBoard("wires", PowerScenes::wires, TAG);
        h.forComponents(Reg.CONTACTOR_ITEM)
                .addStoryBoard("contactor", PowerScenes::contactor, TAG)
                .addStoryBoard("fuse_box", PowerScenes::fuseBox, TAG);
        h.forComponents(Reg.FUSE_BOX_ITEM)
                .addStoryBoard("fuse_box", PowerScenes::fuseBox, TAG)
                .addStoryBoard("contactor", PowerScenes::contactor, TAG);
        h.forComponents(Reg.SWITCH_ITEM)
                .addStoryBoard("switch", PowerScenes::powerSwitch, TAG)
                .addStoryBoard("contactor", PowerScenes::contactor, TAG);
        h.forComponents(Reg.RESISTOR_ITEM, Reg.MULTIMETER)
                .addStoryBoard("resistor", PowerScenes::resistor, TAG);
        h.forComponents(Reg.DIODE_ITEM, Reg.ZENER_DIODE_ITEM, Reg.CAPACITOR_ITEM)
                .addStoryBoard("diode", PowerScenes::diode, TAG)
                .addStoryBoard("rectifier", PowerScenes::rectifier, TAG);
        h.forComponents(Reg.RHEOSTAT_ITEM)
                .addStoryBoard("rheostat", PowerScenes::rheostat, TAG)
                .addStoryBoard("resistor", PowerScenes::resistor, TAG);
        h.forComponents(Reg.TRANSFORMER_ITEM, Reg.HIGH_VOLTAGE_LINE, Reg.INSULATOR_ITEM)
                .addStoryBoard("high_voltage", PowerScenes::highVoltage, TAG)
                .addStoryBoard("utility", PowerScenes::utility, TAG);
        h.forComponents(Reg.SOCKET_ITEM)
                .addStoryBoard("socket", PowerScenes::socket, TAG);
        h.forComponents(Reg.PCB_DESIGN, Reg.COPPER_CLAD_PLATE, Reg.TRANSFER_PAPER)
                .addStoryBoard("print", WorkshopScenes::print, TAG)
                .addStoryBoard("etch", WorkshopScenes::etch, TAG);
        h.forComponents(Reg.PATTERNED_PLATE)
                .addStoryBoard("etch", WorkshopScenes::etch, TAG);
        h.forComponents(Reg.ETCHING_ACID.bucket)
                .addStoryBoard("etch", WorkshopScenes::etch, TAG)
                .addStoryBoard("spill", WorkshopScenes::spill, TAG);
        h.forComponents(Reg.SPENT_ACID.bucket)
                .addStoryBoard("spill", WorkshopScenes::spill, TAG)
                .addStoryBoard("etch", WorkshopScenes::etch, TAG);
        h.forComponents(Reg.BLANK_PCB, Reg.HAND_DRILL, Reg.DRILL_BIT, Reg.PARTS_BASIC, Reg.PARTS_LOGIC, Reg.PARTS_ADVANCED,
                        Reg.SOLDER, Reg.SOLDERING_IRON)
                .addStoryBoard("assemble", WorkshopScenes::assemble, TAG);
        h.forComponents(Reg.DRILLED_PCB)
                .addStoryBoard("board", BoardScenes::board, TAG)
                .addStoryBoard("assemble", WorkshopScenes::assemble, TAG);
        h.forComponents(Reg.MODULE_ITEM, Reg.CABLE_ITEM)
                .addStoryBoard("module", BoardScenes::module, TAG);
        h.forComponents(Reg.DASHBOARD_GAUGE_ITEM)
                .addStoryBoard("gauge", BoardScenes::gauge, TAG);
        h.forComponents(Reg.GAUGE_PANEL_ITEM)
                .addStoryBoard("gauge_panel", BoardScenes::gaugePanel, TAG);
        h.forComponents(Reg.SPEAKER_ITEM)
                .addStoryBoard("speaker", BoardScenes::speaker, TAG);
        h.forComponents(Reg.REMOTE)
                .addStoryBoard("remote", BoardScenes::remote, TAG);
        h.forComponents(Reg.RACK_ITEM)
                .addStoryBoard("rack", BoardScenes::rack, TAG)
                .addStoryBoard("dynamo", BoardScenes::dynamo, TAG);
        h.forComponents(Reg.SCREEN_ITEM, Reg.KEYBOARD_ITEM)
                .addStoryBoard("screen", BoardScenes::screen, TAG);
        h.forComponents(Reg.DYNAMO_ITEM)
                .addStoryBoard("dynamo", BoardScenes::dynamo, TAG);
    }

    @Override
    public void registerTags(PonderTagRegistrationHelper<ResourceLocation> helper) {
        helper.registerTag(TAG).addToIndex().item(Reg.TABLE_ITEM.get(), true, false)
                .title("Copperlogic").description("Circuits, from a lamp to a computer").register();
        var tag = helper.<DeferredHolder<?, ?>>withKeyFunction(DeferredHolder::getId).addToTag(TAG);
        List.<DeferredHolder<?, ?>>of(Reg.TABLE_ITEM, Reg.PCB_DESIGN, Reg.COPPER_CLAD_PLATE, Reg.ETCHING_ACID.bucket,
                Reg.BLANK_PCB, Reg.DRILLED_PCB, Reg.MODULE_ITEM, Reg.DASHBOARD_GAUGE_ITEM, Reg.GAUGE_PANEL_ITEM, Reg.SPEAKER_ITEM, Reg.REMOTE, Reg.CABLE_ITEM, Reg.RACK_ITEM, Reg.SCREEN_ITEM,
                Reg.KEYBOARD_ITEM, Reg.DYNAMO_ITEM, Reg.ALTERNATOR_ITEM, Reg.INDUSTRIAL_GENERATOR_ITEM, Reg.UTILITY_GENERATOR_ITEM,
                Reg.HOUSING_ITEM, Reg.RECTIFIER_ITEM, Reg.MOTOR_ITEM, Reg.COPPER_COIL_ITEM, Reg.POWER_CORD,
                Reg.COPPER_WIRE, Reg.CONNECTOR_ITEM, Reg.CONTACTOR_ITEM, Reg.FUSE_BOX_ITEM, Reg.SOCKET_ITEM, Reg.BATTERY_ITEM, Reg.BULB_ITEM, Reg.ROUND_BULB_ITEM, Reg.TWISTER_BULB_ITEM,
                Reg.SWITCH_ITEM, Reg.RESISTOR_ITEM, Reg.RHEOSTAT_ITEM, Reg.DIODE_ITEM, Reg.ZENER_DIODE_ITEM, Reg.CAPACITOR_ITEM, Reg.MULTIMETER, Reg.TRANSFORMER_ITEM, Reg.HIGH_VOLTAGE_LINE, Reg.INSULATOR_ITEM,
                Reg.INDUSTRIAL_BATTERY_ITEM, Reg.VOLTMETER_ITEM, Reg.AMMETER_ITEM, Reg.ELECTRIC_MIXER_ITEM, Reg.ELECTRIC_SAW_ITEM,
                Reg.ELECTRIC_DEPLOYER_ITEM, Reg.HYDRAULIC_PRESS_ITEM, Reg.ELECTRIC_HEATER_ITEM, Reg.ELECTRIC_GRINDER_ITEM).forEach(tag::add);
    }
}
