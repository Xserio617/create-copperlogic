package com.cem.create_circuit.logic;

import com.cem.create_circuit.logic.wrench.Wrench;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The ways to get a letter on a screen that docs/YAPILANLAR.md describes, from bare switches to Wrench. */
final class AsciiTest {

    private static Sim run(Draft d) {
        Netlist net = Compiler.compile(d.design, Examples.SOURCE);
        assertFalse(net.hasErrors(), () -> "errors: " + net.issues);
        Sim sim = new Sim(net);
        ticks(sim, 3);
        return sim;
    }

    private static void ticks(Sim sim, int n) {
        for (int i = 0; i < n; i++) {
            sim.tick();
        }
    }

    private static Sim.Cell cell(Sim sim, Part part) {
        return sim.cells().stream().filter(c -> c.part == part).findFirst().orElseThrow();
    }

    private static String text(Sim sim) {
        Sim.Cell term = sim.cells().stream().filter(c -> c.type().equals("terminal")).findFirst().orElseThrow();
        return String.join("\n", Sim.lines(term.memory())).strip();
    }

    @Test
    void switchesSpellALetter() {
        Draft d = new Draft("ascii", 1, Examples.SOURCE);
        Part bit0 = d.add("switch", 2, 2), bit6 = d.add("switch", 2, 8), write = d.add("button", 2, 26);
        Part merge = d.add("merge8", 12, 2), term = d.add("terminal", 26, 6);
        d.wire(bit0, "Y", merge, "0").wire(bit6, "Y", merge, "6").wire(merge, "D", term, "D").wire(write, "Y", term, "WR");
        Sim sim = run(d);
        sim.use(cell(sim, bit6), 1);
        sim.use(cell(sim, bit0), 1);
        ticks(sim, 2);
        assertEquals("", text(sim), "nothing is written before WR rises");
        sim.use(cell(sim, write), 1);
        ticks(sim, 2);
        assertEquals("A", text(sim), "64 + 1 = 65");
    }

    @Test
    void romAndCounterWriteAWordWithoutProcessor() {
        Draft d = new Draft("ascii", 1, Examples.SOURCE);
        Part clock = d.add("clock", 2, 4), not = d.add("not", 10, 12), counter = d.add("counter8", 18, 4);
        Part rom = d.add("rom", 30, 4), term = d.add("terminal", 42, 4);
        clock.param = 2;
        rom.data = Assembler.hex("\"HELLO\" 0A 41 42").code();
        d.wire(clock, "CLK", term, "WR").wire(clock, "CLK", not, "A").wire(not, "Y", counter, "CLK");
        d.wire(counter, "Q", rom, "A").wire(rom, "Q", term, "D");
        Sim sim = run(d);
        ticks(sim, 60);
        assertEquals("HELLO\nAB", text(sim).replaceAll(" +\n", "\n"));
    }

    @Test
    void keyboardSendsTheCode() {
        Sim sim = new Sim(Compiler.compile(Examples.get("typewriter"), Examples.SOURCE));
        for (char c : "Hi!".toCharArray()) {
            sim.type(c);
        }
        ticks(sim, 12);
        assertEquals("Hi!", text(sim));
    }

    @Test
    void wrenchPrintsLettersFromCodes() {
        Draft d = new Draft("ascii", 1, Examples.SOURCE);
        Part mcu = d.add("mcu", 6, 6), term = d.add("terminal", 26, 11);
        Wrench.Result program = Wrench.compile("""
                code = 65
                while code <= 90
                  print letter code
                  code = code + 1
                end
                print line, 65, " ", letter 97 - 32
                """);
        assertTrue(program.ok(), program.error());
        mcu.data = program.code();
        d.wire(mcu, "OUT2", term, "D").wire(mcu, "STB", term, "WR");
        Sim sim = run(d);
        ticks(sim, 40);
        assertEquals("ABCDEFGHIJKLMNOPQRSTUVWXYZ\n65 A", text(sim).replaceAll(" +\n", "\n"));
    }

    @Test
    void wrenchEchoesTheKeyboard() {
        Draft d = new Draft("ascii", 1, Examples.SOURCE);
        Part keyboard = d.add("keyboard", 2, 4), merge = d.add("merge8", 12, 12);
        Part mcu = d.add("mcu", 24, 6), term = d.add("terminal", 42, 11);
        mcu.data = Wrench.compile("""
                forever
                  k = key
                  if k > 0
                    print letter k
                    wait 1 tick
                  end
                end
                """).code();
        d.wire(keyboard, "K", mcu, "IN0").wire(keyboard, "STB", merge, "0").wire(merge, "D", mcu, "IN1");
        d.wire(mcu, "OUT2", term, "D").wire(mcu, "STB", term, "WR");
        Sim sim = run(d);
        for (char c : "Hello".toCharArray()) {
            sim.type(c);
        }
        ticks(sim, 30);
        assertEquals("Hello", text(sim));
    }
}
