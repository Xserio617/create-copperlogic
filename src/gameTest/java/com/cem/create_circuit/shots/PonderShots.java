package com.cem.create_circuit.shots;

import com.cem.create_circuit.CreateCircuit;
import net.createmod.ponder.foundation.ui.PonderUI;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/** Pictures of the W scenes: five moments of each. */
final class PonderShots {

    private PonderShots() {
    }

    static void add(List<Shots.Shot> all) {
        // items whose first scenes cover all of them
        for (String item : new String[]{"engineers_table", "drilled_pcb", "pcb_design", "patterned_plate", "spent_acid_bucket",
                "industrial_battery", "voltmeter", "electric_mixer", "electric_saw", "hydraulic_press", "electric_heater", "electric_grinder", "alternator", "industrial_generator", "utility_generator", "copper_wire", "voltage_converter", "electric_motor", "power_switch", "contactor", "fuse_box", "resistor", "rheostat", "diode", "transformer", "power_socket", "blank_pcb", "interface_module", "dashboard_gauge", "gauge_panel", "speaker", "remote", "circuit_rack", "circuit_screen", "circuit_dynamo"}) {
            for (int part = 1; part <= 5; part++) {
                int at = part;
                all.add(new Shots.Shot("ponder_" + item + "_" + part, p -> {
                }, mc -> {
                    PonderUI ui = PonderUI.of(ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, item));
                    mc.setScreen(ui);
                    ui.seekToTime(ui.getActiveScene().getTotalTime() * at / 5 - 12);
                }, 14));
            }
        }
        for (int part = 1; part <= 5; part++) {
            int at = part;
            all.add(new Shots.Shot("ponder_volts_" + part, p -> {
            }, mc -> {
                PonderUI ui = PonderUI.of(ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, "engineers_table"));
                mc.setScreen(ui);
                // the third scene of the table
                try {
                    var scroll = PonderUI.class.getDeclaredMethod("scroll", boolean.class);
                    scroll.setAccessible(true);
                    scroll.invoke(ui, true);
                    scroll.invoke(ui, true);
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
                ui.seekToTime(ui.getActiveScene().getTotalTime() * at / 5 - 12);
            }, 30));
        }
    }
}
