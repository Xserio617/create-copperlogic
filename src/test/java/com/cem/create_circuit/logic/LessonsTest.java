package com.cem.create_circuit.logic;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Does what the lesson texts tell the player to do and checks that the promised thing happens. */
final class LessonsTest {

    /**
     * Steps for each part: {@code A=1} sets a switch or dial, {@code CLK!} presses a button, {@code ~20} waits,
     * {@code Y?1} looks at a lamp or number. Dials marked x16 take the value the part sees.
     */
    private static final Map<String, String> STEPS = new HashMap<>();

    static {
        steps("not", "Y?1 A=1 Y?0");
        steps("and", "A=1 Y?0 B=1 Y?1");
        steps("or", "Y?0 A=1 Y?1 A=0 B=1 Y?1");
        steps("nand", "Y?1 A=1 Y?1 B=1 Y?0");
        steps("nor", "Y?1 A=1 Y?0");
        steps("xor", "A=1 Y?1 B=1 Y?0");
        steps("xnor", "Y?1 A=1 Y?0 B=1 Y?1");
        steps("tri", "B=1 Y?1 EN=1 Y?0 A=1 Y?1");
        steps("mux", "A=1 Y?1 S=1 Y?0 B=1 Y?1");
        steps("not8", "Y?255 A=16 Y?239");
        steps("and8", "A=48 B=16 Y?16");
        steps("or8", "A=32 B=16 Y?48");
        steps("xor8", "A=48 B=16 Y?32 B=48 Y?0");
        steps("tri8", "Y?128 EN=1 Y?32");
        steps("mux8", "Y?32 S=1 Y?128");
        steps("tag", "A=1 Y?1");
        steps("tag4", "A=80 Y?5");
        steps("tag8", "A=80 Y?80");
        steps("split8", "D=16 4?1 5?0 D=48 4?1 5?1");
        steps("merge8", "0=1 6=1 D?65");
        steps("split4", "D=5 0?1 1?0 2?1 3?0");
        steps("merge4", "0=1 3=1 D?9");
        steps("nibbles", "D=53 LO?5 HI?3");
        steps("byte", "LO=5 HI=3 D?53");
        for (String pin : List.of("pin_in", "pin_out")) {
            steps(pin, "OUT?1 IN=1 OUT?0");
            steps(pin + "4", "OUT?15 IN=5 OUT?10");
            steps(pin + "8", "OUT?255 IN=16 OUT?239");
        }
        steps("latch", "S! Q?1 ~12 Q?1 R! Q?0");
        steps("dff", "D=1 Q?0 CLK! Q?1 ~12 D=0 Q?1 CLK! Q?0 /Q?1");
        steps("toggle", "T! Q?1 ~12 Q?1 T! Q?0");
        steps("reg8", "D=48 CLK! Q?0 ~12 EN=1 CLK! Q?48 ~12 D=96 Q?48 RST! Q?0");
        steps("counter8", "EN=1 CLK! Q?1 ~12 CLK! Q?2 ~12 D=240 LD=1 CLK! Q?240 RST! Q?0");
        steps("rom", "Q?0 A=48 Q?9 A=240 Q?225");
        steps("ram", "D=80 WE=1 CLK! Q?80 ~12 A=16 Q?0 A=0 Q?80");
        steps("flag_reg", "Z=1 N=1 F?0 WE=1 CLK! F?5 ~12 Z=0 F?5");
        steps("reg_file", "D=80 RD=1 WE=1 CLK! A?0 RS1=1 A?80 B?0 RS2=1 B?80");
        steps("stack8", "EMPTY?1 D=16 PUSH=1 CLK! Q?16 ~12 D=32 CLK! Q?32 ~12 PUSH=0 POP=1 CLK! Q?16 ~12 CLK! EMPTY?1");
        steps("add8", "S?80 CI=1 S?81 A=240 CO?1");
        steps("alu8", "Y?80 OP=1 Y?16 OP=10 A=16 B=16 Y?0 C?1 Z?1");
        steps("alu8_pro", "Y?80 OP=2 Y?16 A=16 Y?240 N?1 C?1");
        steps("cmp8", "=?1 A=16 >?1 B=32 <?1");
        steps("mux16", "Y?4096 S=1 Y?8192");
        steps("tag16", "A=16 Y?4096");
        steps("split16", "D=16 HI?16 LO?0");
        steps("merge16", "HI=16 LO=32 D?4128");
        steps("pin_in16", "OUT?65535 IN=16 OUT?61439");
        steps("pin_out16", "IN=255 OUT?255");
        steps("reg16", "D=16 CLK! Q?0 ~12 EN=1 CLK! Q?4096 D=32 Q?4096 RST! Q?0");
        steps("counter16", "D=255 LD=1 CLK! Q?65280 ~12 LD=0 EN=1 CLK! Q?65281 CO?0 RST! Q?0");
        steps("add16", "S?6144 CI=1 S?6145 A=240 B=16 S?1 CO?1");
        steps("alu16", "Y?6144 OP=1 Y?2048 OP=5 Y?61439 OP=10 Y?0 C?1 Z?1");
        steps("cmp16", "=?1 A=16 >?1 B=32 <?1");
        steps("const16", "Y?0");
        steps("rom16", "Q?0 A=48 Q?3000 A=240 Q?15000");
        steps("ram16", "D=80 WE=1 CLK! Q?20480 ~12 A=16 Q?0 A=0 Q?20480");
        steps("mcu16", "~2 OUT0?12288 OUT1?0 IN0=48 ~2 OUT0?20480 OUT1?1");
        steps("dec4", "EN=1 LO?1 A=3 LO?8 A=8 LO?0 HI?1");
        steps("threshold", "A=48 >=?0 A=64 >=?1");
        steps("hysteresis", "A=64 Y?0 A=80 Y?1 A=32 Y?1 A=16 Y?0");
        steps("clock", "EN=1 ~10 CLK?1 ~10 CLK?0");
        steps("delay", "A=1 Y?0 ~19 Y?0 ~2 Y?1");
        steps("pulse", "A=1 Y?1 ~11 Y?0 A=0 Y?0 A=1 Y?1");
        steps("battery", "Y?1");
        steps("ground", "Y?0 A=1 Y?1");
        steps("resistor", "X?0 A=1 X?1 Y?1 Z?1");
        steps("pot", "W=0 Y?0 W=255 Y?255");
        steps("adc8", "Y?128 W=255 Y?255");
        steps("dac8", "Y?0 D=64 Y?0 D=112 Y?1");
        steps("capacitor", "Y?0 T! ~8 Y?1 ~12 Y?1 ~100 Y?0");
        steps("diode", "Y?0 A=1 Y?1 A=0 Y?0 B=1 Y?1");
        steps("diode_led", "Y?0 A=1 Y?1 Z?0");
        steps("npn", "Y?0 A=1 Y?1");
        steps("pnp", "Y?1 A=1 Y?0");
        steps("const1", "Y?1");
        steps("const8", "Y?0");
        steps("switch", "Y?0");
        steps("led", "A=1");
        steps("mcu", "~2 OUT0?48 OUT1?0 IN0=48 ~2 OUT0?80 OUT1?1");
        steps("msg_out", "A=3 ~2 Y?0 SEND! ~2 Y?48 ~8 A=6 ~2 Y?48 SEND! ~2 Y?96");
        steps("msg_in", "A=1 SEND! STB?0 ~1 STB?1 Y?16 ~1 STB?0");
        steps("code_out", "~50 OUT0?3 SEND! ~2 OK?1 OUT0?1 ~12 OK?0");
        steps("control_unit", "OP=16 RWE?1 IMM?1 OP=48 MWE?1 OP=64 PCLD?1 OP=80 PCLD?0 F=1 PCLD?1 OP=144 OUT?1 OP=240 CLK! HLT?1");
    }

    private static void steps(String part, String text) {
        STEPS.put(part, text);
    }

    @Test
    void everyPartHasALessonThatContainsIt() {
        for (PartSpec spec : Parts.all()) {
            Design d = Examples.get(Lessons.PREFIX + spec.id());
            Netlist n = Compiler.compile(d, Examples.SOURCE);
            assertTrue(n.issues.stream().noneMatch(i -> i.level() == Netlist.Level.ERROR), spec.id() + ": " + n.issues);
            assertTrue(contains(d, spec.id()), spec.id());
        }
    }

    private static boolean contains(Design d, String type) {
        return d.parts.stream().anyMatch(p -> p.type.equals(type) || p.isChip() && contains(Examples.SOURCE.design(p.chipRef()), type));
    }

    @Test
    void lessonsDoWhatTheirTextsPromise() {
        List<String> wrong = new ArrayList<>();
        STEPS.forEach((part, text) -> {
            Sim sim = new Sim(Compiler.compile(Examples.get(Lessons.PREFIX + part), Examples.SOURCE));
            sim.mail().echo();
            for (String step : text.split(" ")) {
                if (step.startsWith("~")) {
                    for (int i = Integer.parseInt(step.substring(1)); i > 0; i--) {
                        sim.tick();
                    }
                } else if (step.endsWith("!")) {
                    sim.use(find(sim, step.substring(0, step.length() - 1), true), 1);
                    sim.settle();
                } else if (step.contains("?")) {
                    int at = step.lastIndexOf('?');
                    Sim.Cell c = find(sim, step.substring(0, at), false);
                    int seen = c.type().equals("diode_led") ? Math.min(1, sim.look(c)) : c.in(0);
                    if (seen != Integer.parseInt(step.substring(at + 1))) {
                        wrong.add(part + " " + step + " but it is " + seen);
                    }
                } else {
                    int at = step.lastIndexOf('=');
                    Sim.Cell c = find(sim, step.substring(0, at), true);
                    int value = Integer.parseInt(step.substring(at + 1));
                    if (Parts.turns(c.type())) {
                        sim.set(c, c.part().label.endsWith("x16") ? value * 16 : value);
                    } else if (c.out(0) != value) {
                        sim.use(c, 1);
                    }
                    sim.settle();
                }
            }
        });
        assertEquals(List.of(), wrong);
    }

    private static Sim.Cell find(Sim sim, String label, boolean control) {
        return sim.cells().stream().filter(c -> c.top() >= 0 && Parts.named(c.part(), label)
                && control == List.of("switch", "button", "dial", "pot").contains(c.type())).findFirst().orElseThrow(() -> new AssertionError(label));
    }

    @Test
    void screensAndRomTablesWork() {
        Design letters = Examples.get(Lessons.PREFIX + "terminal");
        Sim sim = new Sim(Compiler.compile(letters, Examples.SOURCE));
        sim.use(find(sim, "WR", true), 1);
        sim.settle();
        Sim.Cell screen = sim.cells().stream().filter(c -> c.type().equals("terminal")).findFirst().orElseThrow();
        assertEquals("A", Sim.lines(screen.memory()).getFirst());
        Sim dots = new Sim(Compiler.compile(Examples.get(Lessons.PREFIX + "pixels"), Examples.SOURCE));
        dots.use(find(dots, "ON", true), 1);
        dots.use(find(dots, "WR", true), 1);
        dots.settle();
        Sim.Cell pixels = dots.cells().stream().filter(c -> c.type().equals("pixels")).findFirst().orElseThrow();
        assertEquals(1, pixels.memory()[(32 * Sim.PIXELS + 32) / 8]);
    }
}
