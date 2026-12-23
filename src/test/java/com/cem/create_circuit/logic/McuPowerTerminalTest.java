package com.cem.create_circuit.logic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests Phase 2 MCU power instructions (PWRV/PWRL/PWRO/PACT/PUTC/GETC) and the interactive Power Terminal shell. */
final class McuPowerTerminalTest {

    @Test
    void powerTerminalRespondsToCommandsAndEmitsPowerActions() {
        Design d = Examples.get("power_terminal");
        Netlist net = Compiler.compile(d, Examples.SOURCE);
        assertTrue(!net.hasErrors(), "power_terminal must compile without errors: " + net.issues);

        Sim sim = new Sim(net);
        sim.setPowerTelemetry(48, 75, 120);
        // Boot banner
        for (int i = 0; i < 6; i++) {
            sim.tick();
        }
        String boot = terminalText(sim);
        assertTrue(boot.contains("COPPERLOGIC OS"), "Expected banner, got: " + boot);

        // Type 'p' -> live power report V=48 B=75% W=120
        sim.type('p');
        for (int i = 0; i < 6; i++) {
            sim.tick();
        }
        String afterP = terminalText(sim);
        assertTrue(afterP.contains("V=48") && afterP.contains("B=75") && afterP.contains("W=120"),
                "Expected power report, got: " + afterP);

        // Type 'f' -> PACT 0 (turn bulb off)
        sim.type('f');
        int actionOff = -1;
        for (int i = 0; i < 6; i++) {
            sim.tick();
            int a = sim.consumePowerAction();
            if (a >= 0) {
                actionOff = a;
            }
        }
        assertEquals(0, actionOff, "Expected PACT 0 on 'f'");
        assertTrue(terminalText(sim).contains("BULB OFF"), "Expected BULB OFF on terminal");

        // Type 'o' -> PACT 1 (turn bulb on)
        sim.type('o');
        int actionOn = -1;
        for (int i = 0; i < 6; i++) {
            sim.tick();
            int a = sim.consumePowerAction();
            if (a >= 0) {
                actionOn = a;
            }
        }
        assertEquals(1, actionOn, "Expected PACT 1 on 'o'");
        assertTrue(terminalText(sim).contains("BULB ON"), "Expected BULB ON on terminal");
    }

    private static String terminalText(Sim sim) {
        for (Sim.Cell c : sim.cells()) {
            if (c.type().equals("terminal")) {
                return String.join("\n", Sim.lines(c.memory()));
            }
        }
        return "";
    }
}
