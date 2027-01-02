package com.cem.create_circuit.client;

import com.cem.create_circuit.logic.Compiler;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.DesignSource;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.Netlist;
import com.cem.create_circuit.net.Net;

import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class ClientDesigns implements DesignSource {

    public static final ClientDesigns INSTANCE = new ClientDesigns();

    private final Map<String, Design> known = new HashMap<>();
    private final Map<String, Netlist> netlists = new HashMap<>();
    private final Set<String> asked = new HashSet<>();
    private int version;

    private ClientDesigns() {
    }

    @Override
    public Design design(String ref) {
        Design d = Examples.SOURCE.design(ref);
        if (d == null) {
            d = known.get(ref);
        }
        if (d == null && !ref.startsWith(Examples.PREFIX) && asked.add(ref)) {
            Net.requestDesign(ref);
        }
        return d;
    }

    public Netlist netlist(String ref) {
        Netlist n = netlists.get(ref);
        if (n == null) {
            Design d = design(ref);
            if (d == null) {
                return null;
            }
            n = Compiler.compile(d, this);
            netlists.put(ref, n);
        }
        return n;
    }

    public String add(Design design) {
        String id = design.hash();
        known.put(id, design.copy());
        changed();
        return id;
    }

    void receive(String id, byte[] data) {
        if (data != null) {
            try {
                known.put(id, Design.fromBytes(data));
                changed();
            } catch (IOException ignored) {
                // ##stays-unknown
            }
        }
    }

    private void changed() {
        netlists.clear();
        version++;
    }

    public int version() {
        return version;
    }

    void clear() {
        known.clear();
        asked.clear();
        changed();
    }
}
