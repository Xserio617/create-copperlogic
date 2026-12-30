package com.cem.create_circuit.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Function;

/**
 * Everything joined by ribbon cable or standing side by side: 16 channels of 8 bits, plus the boards
 * that keyboards and screens on the same network can reach.
 *
 * <p>Values written during one tick are readable in the next one, so the result does not depend on
 * the order in which blocks tick. Several writers on one channel are combined bit by bit (OR).
 */
public final class BusNetwork {

    public static final int CHANNELS = 16;
    private static final int LIMIT = 1024;

    /** Implemented by blocks that belong to a network. */
    public interface Conductor {
        /** Whether this block connects towards a side. */
        default boolean connects(BlockState state, Direction side) {
            return true;
        }

        /** The side of its block it lies flat on, or null when it fills the block. */
        default Direction lies(BlockState state) {
            return null;
        }

        /** Pixels between a side of its block and what stands in it; a cable goes on that far. */
        default float gap(BlockState state, Direction side) {
            return 0;
        }
    }

    /** Implemented by block entities that run circuits. */
    public interface Host {
        List<BoardRunner> runners();
    }

    private static final Map<Level, Map<BlockPos, BusNetwork>> ALL = new WeakHashMap<>();

    private int[] now = new int[CHANNELS];
    private int[] next = new int[CHANNELS];
    private long time = Long.MIN_VALUE;
    private final List<BlockPos> members = new ArrayList<>();
    /** Unloaded chunks this network touches; it may go on there. */
    private final Set<Long> edges = new HashSet<>();
    /** The boards of a vehicle by their place on it; null for a network in the world. */
    private Map<BlockPos, ? extends Host> riders;

    private BusNetwork() {
    }

    public static BusNetwork at(Level level, BlockPos pos) {
        Map<BlockPos, BusNetwork> map = ALL.computeIfAbsent(level, l -> new HashMap<>());
        BusNetwork n = map.get(pos);
        if (n == null) {
            n = new BusNetwork();
            n.fill(p -> level.isLoaded(p) ? level.getBlockState(p) : null, pos.immutable(), map);
        }
        return n;
    }

    /** The same on a vehicle, whose blocks are not in the world; {@code map} belongs to it alone. */
    static BusNetwork aboard(Function<BlockPos, BlockState> blocks, BlockPos pos, Map<BlockPos, BusNetwork> map, Map<BlockPos, ? extends Host> riders) {
        BusNetwork n = map.get(pos);
        if (n == null) {
            n = new BusNetwork();
            n.riders = riders;
            n.fill(blocks, pos, map);
        }
        return n;
    }

    private void fill(Function<BlockPos, BlockState> blocks, BlockPos start, Map<BlockPos, BusNetwork> map) {
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        open.add(start);
        map.put(start, this);
        while (!open.isEmpty()) {
            BlockPos p = open.poll();
            members.add(p);
            var state = blocks.apply(p);
            if (state == null) {
                continue;
            }
            for (Direction d : Direction.values()) {
                BlockPos q = p.relative(d);
                if (map.containsKey(q) || members.size() + open.size() >= LIMIT) {
                    continue;
                }
                var other = blocks.apply(q);
                if (other == null) {
                    edges.add(ChunkPos.asLong(q));
                    continue;
                }
                if (other.getBlock() instanceof Conductor c && c.connects(other, d.getOpposite())
                        && (!(state.getBlock() instanceof Conductor self) || self.connects(state, d))) {
                    map.put(q, this);
                    open.add(q);
                }
            }
        }
        Collections.sort(members);
    }

    /** Call when a conductor appears, disappears or turns; networks are rebuilt on demand. */
    public static void changed(Level level, BlockPos pos) {
        Map<BlockPos, BusNetwork> map = ALL.get(level);
        if (map == null) {
            return;
        }
        drop(map, pos);
        for (Direction d : Direction.values()) {
            drop(map, pos.relative(d));
        }
    }

    private static void drop(Map<BlockPos, BusNetwork> map, BlockPos pos) {
        BusNetwork n = map.get(pos);
        if (n != null) {
            n.drop(map);
        }
    }

    private void drop(Map<BlockPos, BusNetwork> map) {
        for (BlockPos m : members) {
            map.remove(m, this);
        }
    }

    /** Networks that ended at this chunk are rebuilt, so cables across its border join again. */
    public static void chunkLoaded(Level level, ChunkPos chunk) {
        Map<BlockPos, BusNetwork> map = ALL.get(level);
        if (map != null) {
            Set<BusNetwork> cut = new HashSet<>(map.values());
            cut.removeIf(n -> !n.edges.contains(chunk.toLong()));
            cut.forEach(n -> n.drop(map));
        }
    }

    public static void forget(Level level) {
        ALL.remove(level);
    }

    private void roll(Level level) {
        long t = level.getGameTime();
        if (t != time) {
            // a gap means nobody wrote in between: the lines fall back to zero
            int[] old = now;
            now = t == time + 1 ? next : new int[CHANNELS];
            Arrays.fill(old, 0);
            next = old;
            time = t;
        }
    }

    public int read(Level level, int channel) {
        roll(level);
        return now[channel & CHANNELS - 1];
    }

    public void write(Level level, int channel, int value) {
        roll(level);
        next[channel & CHANNELS - 1] |= value & 255;
    }

    /** Running boards on this network in a stable order. */
    public List<BoardRunner> runners(Level level) {
        List<BoardRunner> out = new ArrayList<>();
        for (BlockPos p : members) {
            if (riders != null) {
                if (riders.get(p) instanceof Host h) {
                    out.addAll(h.runners());
                }
            } else if (level.isLoaded(p)) {
                BlockEntity be = level.getBlockEntity(p);
                if (be instanceof Host h) {
                    out.addAll(h.runners());
                }
            }
        }
        return out;
    }

    /** The joined Screens on this network. */
    public List<ScreenBlock.Entity> screens(Level level) {
        List<ScreenBlock.Entity> out = new ArrayList<>();
        for (BlockPos p : members) {
            if (level.isLoaded(p) && level.getBlockEntity(p) instanceof ScreenBlock.Entity e && e.isController()) {
                out.add(e);
            }
        }
        return out;
    }

    public int size() {
        return members.size();
    }
}
