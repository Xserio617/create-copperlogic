package com.cem.create_circuit.world;

import com.cem.create_circuit.Config;
import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.logic.Compiler;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.DesignSource;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.Netlist;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * All printed designs of a world, stored once under their content hash. A changed design gets a new
 * hash, so boards that were built earlier keep working exactly as before.
 */
public final class DesignLibrary extends SavedData implements DesignSource {

    private static final int CACHE = 256;

    private final Map<String, byte[]> stored = new HashMap<>();
    private long size;
    /** What each player has made with Use as Chip: name to id. */
    private final Map<UUID, Map<String, String>> chips = new HashMap<>();
    private static final int CHIPS_PER_PLAYER = 128;
    private final Map<String, Design> designs = new LinkedHashMap<>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Design> eldest) {
            return size() > CACHE;
        }
    };
    private final Map<String, Netlist> netlists = new LinkedHashMap<>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Netlist> eldest) {
            return size() > CACHE;
        }
    };

    public static DesignLibrary get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(DesignLibrary::new, DesignLibrary::load), CreateCircuit.MOD_ID + "_designs");
    }

    private static DesignLibrary load(CompoundTag tag, HolderLookup.Provider registries) {
        DesignLibrary lib = new DesignLibrary();
        CompoundTag all = tag.getCompound("designs");
        for (String id : all.getAllKeys()) {
            lib.stored.put(id, all.getByteArray(id));
            lib.size += lib.stored.get(id).length;
        }
        CompoundTag players = tag.getCompound("chips");
        for (String player : players.getAllKeys()) {
            Map<String, String> own = new LinkedHashMap<>();
            for (Tag t : players.getList(player, Tag.TAG_COMPOUND)) {
                own.put(((CompoundTag) t).getString("Name"), ((CompoundTag) t).getString("Id"));
            }
            try {
                lib.chips.put(UUID.fromString(player), own);
            } catch (IllegalArgumentException e) {
                CreateCircuit.LOGGER.warn("Chips of unknown player {}", player);
            }
        }
        return lib;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag all = new CompoundTag();
        stored.forEach(all::putByteArray);
        tag.put("designs", all);
        CompoundTag players = new CompoundTag();
        chips.forEach((player, own) -> {
            ListTag list = new ListTag();
            own.forEach((name, id) -> {
                CompoundTag t = new CompoundTag();
                t.putString("Name", name);
                t.putString("Id", id);
                list.add(t);
            });
            players.put(player.toString(), list);
        });
        tag.put("chips", players);
        return tag;
    }

    @Override
    public Design design(String ref) {
        Design d = Examples.SOURCE.design(ref);
        if (d != null) {
            return d;
        }
        d = designs.get(ref);
        if (d == null) {
            byte[] data = stored.get(ref);
            if (data == null) {
                return null;
            }
            try {
                d = Design.fromBytes(data);
            } catch (IOException e) {
                CreateCircuit.LOGGER.warn("Design {} cannot be read: {}", ref, e.getMessage());
                return null;
            }
            designs.put(ref, d);
        }
        return d;
    }

    public byte[] bytes(String ref) {
        byte[] data = stored.get(ref);
        if (data == null) {
            Design example = Examples.SOURCE.design(ref);
            return example == null ? null : example.toBytes();
        }
        return data;
    }

    /** Whether uploaded chips, and {@code design} unless it is null, still fit. What is known already needs no room. */
    public boolean room(Collection<Design> chips, Design design) {
        long more = design == null ? 0 : fresh(design);
        for (Design d : chips) {
            more += fresh(d);
        }
        return more == 0 || size + more <= Config.LIBRARY_MEGABYTES.get() * 1_000_000L;
    }

    private long fresh(Design d) {
        return stored.containsKey(d.hash()) ? 0 : d.toBytes().length;
    }

    /** Stores a design and returns its id. */
    public String add(Design design) {
        String id = design.hash();
        byte[] data = design.toBytes();
        if (stored.putIfAbsent(id, data) == null) {
            size += data.length;
            netlists.clear(); // a chip that was missing may exist now
            setDirty();
        }
        return id;
    }

    public Map<String, String> chips(UUID player) {
        return Collections.unmodifiableMap(chips.getOrDefault(player, Map.of()));
    }

    /** Puts a chip on the player's list, in place of an older one of the same name. False when the list is full. */
    public boolean keepChip(UUID player, String name, Design design) {
        Map<String, String> own = chips.computeIfAbsent(player, p -> new LinkedHashMap<>());
        if (own.size() >= CHIPS_PER_PLAYER && !own.containsKey(name)) {
            return false;
        }
        own.put(name, add(design));
        setDirty();
        return true;
    }

    /** Takes a chip off the list. Boards that contain it keep it. */
    public void dropChip(UUID player, String name) {
        if (chips.getOrDefault(player, Map.of()).containsKey(name)) {
            chips.get(player).remove(name);
            setDirty();
        }
    }

    /** Null when the design is unknown. Shared: a netlist is never modified after compiling. */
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

    /** All chips a design needs, inner ones first, without built-in examples. */
    public static List<String> dependencies(Design design, DesignSource source) {
        Set<String> seen = new LinkedHashSet<>();
        collect(design, source, seen, new LinkedHashSet<>(), 0);
        return new ArrayList<>(seen);
    }

    private static void collect(Design d, DesignSource source, Set<String> done, Set<String> visited, int depth) {
        if (depth > Compiler.MAX_DEPTH) {
            return;
        }
        for (String ref : d.chipRefs()) {
            if (ref.startsWith(Examples.PREFIX) || !visited.add(ref)) {
                continue;
            }
            Design inner = source.design(ref);
            if (inner != null) {
                collect(inner, source, done, visited, depth + 1);
            }
            done.add(ref);
        }
    }
}
