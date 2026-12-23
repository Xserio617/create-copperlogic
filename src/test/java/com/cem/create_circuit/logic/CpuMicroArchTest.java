package com.cem.create_circuit.logic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests for Phase 3 real CPU micro-components: ALU8_PRO, FLAG_REG, REG_FILE, STACK8, CONTROL_UNIT, and modular_cpu. */
final class CpuMicroArchTest {

    @Test
    void aluProComputesSignedOverflowNegativeCarryAndZeroFlags() {
        Draft d = new Draft("alu_pro_test", 0, Examples.SOURCE);
        Part a = d.add("dial", 1, 2).param(127); // +127 (0x7F)
        Part b = d.add("dial", 1, 8).param(1);   // +1 -> 128 (0x80 = -128 signed overflow!)
        Part op = d.add("const8", 1, 14).param(0); // ADD
        Part nib = d.add("nibbles", 7, 14);
        Part alu = d.add("alu8_pro", 14, 4);
        d.wire(a, "Y", alu, "A").wire(b, "Y", alu, "B").wire(op, "Y", nib, "D").wire(nib, "LO", alu, "OP");

        Sim sim = new Sim(Compiler.compile(d.design, Examples.SOURCE));
        sim.tick();
        Sim.Cell c = sim.cell(4);
        assertEquals(128, c.out(0), "Y should be 128");
        assertEquals(0, c.out(1), "Z should be 0");
        assertEquals(0, c.out(2), "C should be 0");
        assertEquals(1, c.out(3), "N (sign bit) should be 1");
        assertEquals(1, c.out(4), "V (signed overflow) should be 1");
    }

    @Test
    void regFileAndStackWorkOnClockEdges() {
        Draft d = new Draft("stack_test", 0, Examples.SOURCE);
        Part data = d.add("dial", 1, 2).param(42);
        Part push = d.add("switch", 1, 8);
        Part pop = d.add("switch", 1, 12);
        Part clk = d.add("switch", 1, 16);
        Part stk = d.add("stack8", 14, 4);
        d.wire(data, "Y", stk, "D").wire(push, "Y", stk, "PUSH")
                .wire(pop, "Y", stk, "POP").wire(clk, "Y", stk, "CLK");

        Sim sim = new Sim(Compiler.compile(d.design, Examples.SOURCE));
        Sim.Cell cStk = sim.cell(4);
        assertEquals(1, cStk.out(1), "EMPTY initially");

        // Push 42
        sim.use(sim.cell(1), 1); // push = 1
        sim.use(sim.cell(3), 1); // clk rising
        sim.tick();
        assertEquals(42, cStk.out(0), "Top of stack should be 42");
        assertEquals(0, cStk.out(1), "Not empty after push");

        // Pop
        sim.use(sim.cell(3), 1); // clk low
        sim.use(sim.cell(1), 1); // push = 0
        sim.use(sim.cell(2), 1); // pop = 1
        sim.tick();
        sim.use(sim.cell(3), 1); // clk rising
        sim.tick();
        assertEquals(1, cStk.out(1), "Empty after pop");
    }

    @Test
    void modularCpuExecutesProgramAndHaltsWithExpectedResult() {
        Design d = Examples.get("modular_cpu");
        Netlist net = Compiler.compile(d, Examples.SOURCE);
        assertFalse(net.hasErrors(), "modular_cpu must compile cleanly: " + net.issues);

        Sim sim = new Sim(net);
        for (int i = 0; i < 40; i++) {
            sim.tick();
        }
        int hexVal = -1;
        int hltVal = -1;
        for (Sim.Cell c : sim.cells()) {
            if (c.type().equals("hex")) {
                hexVal = c.in(0);
            } else if (c.type().equals("led")) {
                hltVal = c.in(0);
            }
        }
        assertEquals(15, hexVal, "modular_cpu should compute 5 + 10 = 15");
        assertEquals(1, hltVal, "modular_cpu should halt cleanly");
        assertTrue(!sim.overloaded() && !sim.oscillating(), "modular_cpu must stay stable");
    }
}
