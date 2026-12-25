package com.cem.create_circuit.logic;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Works a board by itself and reads what comes out, so that a table in the handbook always shows what really happens.
 * Steps: {@code A=1} sets a switch, a dial or a slider, {@code CLK!} presses a button, {@code ~20} waits so many ticks.
 * Controls and readers are found by the label of the part.
 */
public final class Trial {

    private static final List<String> CONTROLS = List.of("switch", "button", "dial", "pot");

    private final Sim sim;

    public Trial(Design design) {
        sim = new Sim(Compiler.compile(design, Examples.SOURCE));
        sim.mail().echo();
    }

    public Trial run(String steps) {
        for (String step : steps.split(" ")) {
            if (step.isEmpty()) {
                continue;
            }
            if (step.startsWith("~")) {
                for (int i = Integer.parseInt(step.substring(1)); i > 0; i--) {
                    sim.tick();
                }
                continue;
            }
            int at = step.lastIndexOf('=');
            Sim.Cell c = find(step.substring(0, step.endsWith("!") ? step.length() - 1 : at), true);
            if (step.endsWith("!")) {
                sim.use(c, 1);
            } else {
                int value = Integer.parseInt(step.substring(at + 1));
                if (Parts.turns(c.type())) {
                    sim.set(c, c.part().label.endsWith("x16") ? value * 16 : value);
                } else if (c.out(0) != value) {
                    sim.use(c, 1);
                }
            }
            sim.settle();
        }
        return this;
    }

    /** What the lamp, number or display with this label shows. */
    public int read(String label) {
        Sim.Cell c = find(label, false);
        return c.type().equals("diode_led") ? Math.min(1, sim.look(c)) : c.in(0);
    }

    /** Every lamp and display with a label and what it shows. */
    public Map<String, Integer> read() {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (Sim.Cell c : sim.cells()) {
            if (c.top() >= 0 && !c.part().label.isEmpty() && List.of("led", "probe", "hex", "diode_led").contains(c.type())) {
                out.put(c.part().label, read(c.part().label));
            }
        }
        return out;
    }

    private Sim.Cell find(String label, boolean control) {
        return sim.cells().stream().filter(c -> c.top() >= 0 && (c.part().label.equals(label) || c.part().label.equals(label + " x16"))
                && control == CONTROLS.contains(c.type())).findFirst().orElseThrow(() -> new IllegalArgumentException("nothing is called " + label));
    }
}
