package com.cem.create_circuit.logic;

import java.util.Arrays;
import java.util.Set;

/** What can be changed on a finished board: programs and settings, but no copper and nothing that is soldered in. */
public final class Tuning {

    private static final Set<String> TYPES = Set.of("clock", "delay", "pulse", "button", "rs_in", "rs_out", "rs_ain", "rs_aout",
            "speed_out", "sensor", "bus_in", "bus_out", "data_in", "msg_in", "msg_out", "code_in", "code_out", "threshold", "hysteresis",
            "const1", "const8", "dial", "buzzer", "link_in", "link_out", "link_aout", "mcu", "rom");

    private Tuning() {
    }

    /** Lamps, batteries, resistors and the like are real parts; another value is another part. */
    public static boolean can(String type) {
        return TYPES.contains(type);
    }

    /** The board with the settings of {@code wanted}, or null if that is not a drawing of the same board. */
    public static Design apply(Design board, Design wanted) {
        if (board.parts.size() != wanted.parts.size()) {
            return null;
        }
        Design out = board.copy();
        boolean same = true;
        for (int i = 0; i < out.parts.size(); i++) {
            Part p = out.parts.get(i), w = wanted.parts.get(i);
            if (!p.type.equals(w.type) || p.x != w.x || p.y != w.y) {
                return null;
            }
            if (can(p.type)) {
                same &= p.param == w.param && p.text.equals(w.text) && Arrays.equals(p.data, w.data);
                p.param = w.param;
                p.text = w.text;
                p.data = w.data.clone();
            }
        }
        if (!same) {
            out.rules = new byte[0]; // the sentences no longer tell what it does
        }
        return out;
    }

    /** The processor that draws on this screen part, or the first one on the board; -1 without one. */
    public static int program(Design board, Netlist netlist, int screen) {
        int first = -1;
        for (int i = 0; i < board.parts.size(); i++) {
            if (!board.parts.get(i).type.equals("mcu")) {
                continue;
            }
            if (first < 0) {
                first = i;
            }
            if (screen >= 0 && netlist != null && joined(netlist.portNet[i], netlist.portNet[screen])) {
                return i;
            }
        }
        return first;
    }

    private static boolean joined(int[] a, int[] b) {
        for (int x : a) {
            for (int y : b) {
                if (x >= 0 && x == y) {
                    return true;
                }
            }
        }
        return false;
    }
}
