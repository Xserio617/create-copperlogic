package com.cem.create_circuit.world;

import com.cem.create_circuit.Config;
import com.cem.create_circuit.compat.Vessels;
import com.cem.create_circuit.logic.Grid;
import com.cem.create_circuit.logic.PowerMath;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** All circuits of one dimension: finds what is wired together and solves each circuit once a tick. */
public final class PowerGrids {

    /** One piece of wire is enough for so many blocks. */
    private static final double BLOCKS_PER_ITEM = 4;

    /** Only touched by the server thread. */
    private static final Map<Level, PowerGrids> ALL = new HashMap<>();

    /** {@code a} and {@code b} are the nodes of the ends, {@code pa} and {@code pb} those of their partners in the pair. */
    private record Wire(Ports.Link link, BlockEntity from, BlockEntity to, int a, int b, int pa, int pb, double ohms) {

        double volts(Grid grid) {
            return Math.max(Math.abs(grid.seen(a, pa)), Math.abs(grid.seen(b, pb)));
        }
    }

    private static final class Net {
        final List<Electric> devices = new ArrayList<>();
        final List<int[]> nodes = new ArrayList<>();
        final List<Wire> wires = new ArrayList<>();
        int size;
        Grid last;
    }

    private final Set<BlockEntity> members = Collections.newSetFromMap(new IdentityHashMap<>());
    private List<Net> nets = List.of();
    private boolean dirty;

    private PowerGrids() {
    }

    /** Called by every electric block when it is loaded or placed. */
    static void join(BlockEntity be) {
        if (be.getLevel() instanceof ServerLevel level) {
            PowerGrids g = ALL.computeIfAbsent(level, l -> new PowerGrids());
            g.members.add(be);
            g.dirty = true;
        }
    }

    /** Wires or connections have changed. */
    static void changed(Level level) {
        PowerGrids g = ALL.get(level);
        if (g != null) {
            g.dirty = true;
        }
    }

    public static void forget(Level level) {
        ALL.remove(level);
    }

    public static void tick(ServerLevel level) {
        PowerGrids g = ALL.get(level);
        if (g != null && level.tickRateManager().runsNormally()) {
            g.run(level);
        }
    }

    private void run(ServerLevel level) {
        if (members.removeIf(BlockEntity::isRemoved)) {
            dirty = true;
        }
        if (dirty) {
            dirty = false;
            build(level);
        }
        Map<BlockEntity, Double> broken = new IdentityHashMap<>();
        for (Net net : nets) {
            Grid grid = new Grid(net.size);
            // wires come first, so element i is wire i
            for (Wire w : net.wires) {
                grid.resistor(w.a, w.b, w.ohms);
            }
            for (int i = 0; i < net.devices.size(); i++) {
                net.devices.get(i).stamp(grid, net.nodes.get(i));
            }
            if (!grid.sameAs(net.last)) {
                grid.solve();
            }
            net.last = grid;
            for (int i = 0; i < net.wires.size() && Config.BARE_WIRES_HURT.get(); i++) {
                Wire w = net.wires.get(i);
                // not all wires in the same tick
                if (w.link.bare() && (level.getGameTime() + i) % HangingWires.SHOCK_INTERVAL == 0) {
                    HangingWires.shock(level, w.from, w.link, w.volts(grid));
                }
            }
            net.devices.forEach(d -> d.ports().setOverWire(0));
            for (int i = 0; i < net.wires.size(); i++) {
                burn(level, net.wires.get(i), grid.heatingAmps(i), net.wires.get(i).volts(grid));
            }
            for (int i = 0; i < net.devices.size(); i++) {
                Electric device = net.devices.get(i);
                int[] node = net.nodes.get(i);
                device.ports().setHertz(grid.alternates(node[0], node[1]) ? grid.hertz(node[0]) : 0);
                device.solved(grid, node);
                double times = Overvoltage.strain(level, device, grid, node);
                if (times > 0) {
                    broken.put((BlockEntity) device, times);
                }
            }
        }
        // only now, because this takes blocks and wires out of the circuits above
        broken.forEach((be, times) -> Overvoltage.destroy(level, be, times));
    }

    /** Too much current heats a wire slowly; too much voltage jumps through its cover. */
    private static void burn(ServerLevel level, Wire w, double amps, double volts) {
        WireKind kind = w.link.kind;
        double heat = PowerMath.heat(w.link.heat, amps, kind.amps);
        boolean over = volts > kind.volts && Config.OVERVOLTAGE.get() != Overvoltage.Damage.NONE;
        if (over) {
            heat = Math.max(heat, PowerMath.strain(w.link.heat, volts, kind.volts));
            ((Electric) w.from).ports().setOverWire(kind.volts);
            ((Electric) w.to).ports().setOverWire(kind.volts);
        }
        w.link.heat = heat;
        if (heat > 0.4 || over) {
            warn(level, w, over, heat >= 1);
        }
    }

    private static void warn(ServerLevel level, Wire w, boolean sparks, boolean melts) {
        Vec3 a = Ports.end(w.from, w.link.from), b = Ports.end(w.to, w.link.to);
        double at = level.random.nextDouble();
        double down = Ports.sag(a.distanceTo(b)) * 4 * at * (1 - at);
        Vec3 p = a.lerp(b, at).subtract(0, down, 0);
        level.sendParticles(sparks && !melts ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.SMOKE, p.x, p.y, p.z, melts ? 12 : 1, 0.05, 0.05, 0.05, 0.01);
        if (melts) {
            cut(w.from, w.link);
            level.playSound(null, BlockPos.containing(p), SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.BLOCKS, 0.6f, 1.4f);
        }
    }

    // finding circuits

    private void build(ServerLevel level) {
        Map<BlockEntity, Integer> first = new IdentityHashMap<>();
        List<BlockEntity> all = members.stream().filter(be -> ((Electric) be).terminals() > 0).toList();
        int count = 0;
        for (BlockEntity be : all) {
            first.put(be, count);
            count += ((Electric) be).terminals();
        }
        int[] node = singles(count), group = singles(count);
        List<Wire> wires = new ArrayList<>();
        for (BlockEntity be : all) {
            Electric e = (Electric) be;
            int at = first.get(be);
            for (int i = 1; i < e.terminals(); i++) {
                union(group, at, at + i);
            }
            if (e.feeder() instanceof BlockEntity feeder && first.containsKey(feeder)) {
                int to = first.get(feeder);
                union(node, at, to);
                union(node, at + 1, to + 1);
                union(group, at, to);
            }
            for (Ports.Link l : List.copyOf(e.ports().links())) {
                BlockPos pos = be.getBlockPos().offset(l.offset);
                boolean loaded = level.isLoaded(pos);
                // a vessel loads as a whole, so what is not there does not belong to it
                if (!loaded && !Vessels.aboard(level, be.getBlockPos().getCenter())) {
                    continue; // joins again when its chunk loads
                }
                BlockEntity other = loaded ? level.getBlockEntity(pos) : null;
                if (!(other instanceof Electric o) || l.from >= e.terminals() || l.to >= o.terminals()
                        || o.ports().links().stream().noneMatch(l::mirrors)) {
                    // a contraption took the other end away, or a terminal is gone
                    cut(be, l);
                    if (l.met) {
                        giveBack(be, List.of(l));
                    }
                    continue;
                }
                l.met = true;
                if (l.owned() && first.containsKey(other)) {
                    int a = at + l.from, b = first.get(other) + l.to;
                    int pa = at + partner(l.from, e.terminals()), pb = first.get(other) + partner(l.to, o.terminals());
                    wires.add(new Wire(l, be, other, a, b, pa, pb, l.kind.ohms(Ports.end(be, l.from).distanceTo(Ports.end(other, l.to)))));
                    union(group, a, b);
                }
            }
        }
        Map<Integer, Net> byGroup = new HashMap<>();
        Map<Integer, Integer> number = new HashMap<>();
        for (BlockEntity be : all) {
            int at = first.get(be);
            Net net = byGroup.computeIfAbsent(find(group, at), k -> new Net());
            int[] mine = new int[((Electric) be).terminals()];
            for (int i = 0; i < mine.length; i++) {
                mine[i] = number.computeIfAbsent(find(node, at + i), k -> net.size++);
            }
            net.devices.add((Electric) be);
            net.nodes.add(mine);
        }
        for (Wire w : wires) {
            byGroup.get(find(group, w.a)).wires.add(new Wire(w.link, w.from, w.to,
                    number.get(find(node, w.a)), number.get(find(node, w.b)), number.get(find(node, w.pa)), number.get(find(node, w.pb)), w.ohms));
        }
        nets = List.copyOf(byGroup.values());
    }

    /** The other terminal of a pair. */
    private static int partner(int terminal, int terminals) {
        return (terminal ^ 1) < terminals ? terminal ^ 1 : terminal;
    }

    private static int[] singles(int n) {
        int[] out = new int[n];
        for (int i = 0; i < n; i++) {
            out[i] = i;
        }
        return out;
    }

    private static int find(int[] set, int i) {
        while (set[i] != i) {
            set[i] = set[set[i]];
            i = set[i];
        }
        return i;
    }

    private static void union(int[] set, int a, int b) {
        set[find(set, a)] = find(set, b);
    }

    // measuring

    /**
     * What a multimeter shows between two terminals.
     *
     * @param volts of the first terminal above the second; the effective value if it alternates
     * @param hertz 0 for direct current
     * @param joined whether a circuit leads from one to the other at all
     * @param ohms   of what lies between them without batteries and generators, infinite if nothing does
     * @param amps   through the wire that joins the two directly, or NaN
     */
    public record Reading(double volts, double hertz, boolean joined, double ohms, double amps) {
    }

    private static final Reading NOTHING = new Reading(0, 0, false, Double.POSITIVE_INFINITY, Double.NaN);

    /** Uses the circuit as it was solved in the last tick. */
    public static Reading measure(Level level, BlockEntity a, int from, BlockEntity b, int to) {
        PowerGrids g = ALL.get(level);
        for (Net net : g == null ? List.<Net>of() : g.nets) {
            int i = net.devices.indexOf(a), j = net.devices.indexOf(b);
            if (i < 0 || j < 0 || net.last == null) {
                continue;
            }
            int p = net.nodes.get(i)[from], q = net.nodes.get(j)[to];
            double amps = Double.NaN;
            for (int k = 0; k < net.wires.size(); k++) {
                Wire w = net.wires.get(k);
                if (p != q && (w.a == p && w.b == q || w.a == q && w.b == p)) {
                    amps = (Double.isNaN(amps) ? 0 : amps) + net.last.heatingAmps(k);
                }
            }
            return new Reading(net.last.seen(p, q), net.last.alternates(p, q) ? net.last.hertz(p) : 0, net.last.joined(p, q, false), net.last.ohms(p, q), amps);
        }
        return NOTHING;
    }

    // hanging and cutting

    public static int cost(double length) {
        return Math.max(1, (int) Math.ceil(length / BLOCKS_PER_ITEM));
    }

    /** Why no wire fits between two terminals, as the end of a translation key, or null. */
    public static String refuse(Level level, BlockEntity a, int from, BlockEntity b, int to, WireKind kind) {
        if (a == b) {
            return "same";
        }
        Vec3 p = Ports.end(a, from), q = Ports.end(b, to);
        double length = p.distanceTo(q);
        if (length > kind.reach) {
            return "far";
        }
        Ports mine = ((Electric) a).ports(), other = ((Electric) b).ports();
        BlockPos offset = b.getBlockPos().subtract(a.getBlockPos());
        for (int i = 0; i < kind.cores; i++) {
            int f = from + i, t = to + i;
            if (mine.links().stream().anyMatch(l -> l.offset.equals(offset) && l.from == f && l.to == t)) {
                return "double";
            }
            if (mine.count(f) >= Ports.PER_TERMINAL || other.count(t) >= Ports.PER_TERMINAL) {
                return "full";
            }
        }
        if (length > 2) {
            // machines stand close to their own terminals, so only the part between them has to be free
            Vec3 step = q.subtract(p).normalize();
            BlockHitResult hit = level.clip(new ClipContext(p.add(step), q.subtract(step), ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, CollisionContext.empty()));
            if (hit.getType() != HitResult.Type.MISS && !hit.getBlockPos().equals(a.getBlockPos()) && !hit.getBlockPos().equals(b.getBlockPos())) {
                return "blocked";
            }
        }
        return null;
    }

    /** Hangs all cores of a wire. The caller has checked {@link #refuse}. */
    public static void connect(BlockEntity a, int from, BlockEntity b, int to, WireKind kind) {
        Ports.join(a, from, b, to, kind);
        Ports.changed(a);
        Ports.changed(b);
        changed(a.getLevel());
    }

    /** Takes a wire off at both ends. */
    private static void cut(BlockEntity be, Ports.Link link) {
        Level level = be.getLevel();
        ((Electric) be).ports().links().remove(link);
        Ports.changed(be);
        BlockPos pos = be.getBlockPos().offset(link.offset);
        if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof Electric other) {
            other.ports().links().removeIf(link::mirrors);
            Ports.changed((BlockEntity) other);
        }
        changed(level);
    }

    /** Cuts all wires of a terminal, or of the whole block with -1, and gives them and their covers back. */
    public static int strip(BlockEntity be, int terminal) {
        List<Ports.Link> off = new ArrayList<>();
        for (Ports.Link l : List.copyOf(((Electric) be).ports().links())) {
            // both cores go together
            if (terminal < 0 || (l.kind.cores == 2 ? l.from / 2 == terminal / 2 : l.from == terminal)) {
                off.add(l);
                cut(be, l);
            }
        }
        return giveBack(be, off);
    }

    /** Drops what the wires and their covers were made of and returns the number of pieces of wire. */
    private static int giveBack(BlockEntity be, List<Ports.Link> links) {
        Map<WireKind, Integer> back = new EnumMap<>(WireKind.class);
        int covers = 0;
        for (Ports.Link l : links) {
            if (l.kind.cores == 1 || l.from % 2 == 0) {
                back.merge(l.kind, Math.max(1, (int) (Math.sqrt(l.offset.distSqr(BlockPos.ZERO)) / BLOCKS_PER_ITEM)), Integer::sum);
                covers += l.covered() ? 1 : 0;
            }
        }
        back.forEach((kind, pieces) -> Block.popResource(be.getLevel(), be.getBlockPos(), new ItemStack(kind.item(), pieces)));
        if (covers > 0) {
            Block.popResource(be.getLevel(), be.getBlockPos(), new ItemStack(Items.DRIED_KELP, covers));
        }
        return back.values().stream().mapToInt(Integer::intValue).sum();
    }

    /**
     * For {@code onRemove} of every electric block, before the block entity goes. A block that is {@code moved}, as Sable does it for
     * a vessel, takes its wires along; what stays behind notices by itself that the other end is gone.
     */
    static void removed(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        if (!level.isClientSide && !state.is(now.getBlock()) && level.getBlockEntity(pos) instanceof Electric e) {
            if (moved) {
                changed(level);
            } else {
                strip((BlockEntity) e, -1);
            }
        } else if (!level.isClientSide && turned(state, now)) {
            changed(level); // its terminals and what it touches are somewhere else
        }
    }

    /** Whether the same block looks another way; lights and switches do not count. */
    private static boolean turned(BlockState a, BlockState b) {
        for (Property<?> p : a.getProperties()) {
            Object was = a.getValue(p);
            if ((was instanceof Direction || was instanceof Direction.Axis || was instanceof AttachFace || p == Pose.TURN)
                    && b.hasProperty(p) && !was.equals(b.getValue(p))) {
                return true;
            }
        }
        return false;
    }
}
