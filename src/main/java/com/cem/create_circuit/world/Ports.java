package com.cem.create_circuit.world;

import com.simibubi.create.content.contraptions.StructureTransform;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** The wires on the terminals of one block, and what the goggles show about it. */
public final class Ports {

    /** Most wires on one terminal. */
    public static final int PER_TERMINAL = 6;

    /** One wire. Both ends know it; the position is relative, so scenes and copies can be anywhere. */
    public static final class Link {
        public final BlockPos offset;
        public final int from, to;
        public final WireKind kind;
        /** 0 is cold, at 1 it melts. Counted at the end that {@link #owned owns} it. */
        double heat;
        private boolean covered;
        private DyeColor color;
        /** The other end was there since this one was loaded, so somebody paid for the wire. */
        boolean met;

        Link(BlockPos offset, int from, int to, WireKind kind) {
            this.offset = offset;
            this.from = from;
            this.to = to;
            this.kind = kind;
        }

        /** One of the two ends draws the wire and measures it. */
        public boolean owned() {
            return offset.compareTo(BlockPos.ZERO) > 0;
        }

        public float heat() {
            return (float) heat;
        }

        /** Wrapped in Dried Kelp. A cord has its own cover. */
        public boolean covered() {
            return covered;
        }

        /** Dye on the wrapping, or null. */
        public DyeColor color() {
            return color;
        }

        /** Whether touching it hurts. */
        public boolean bare() {
            return kind != WireKind.CORD && !covered;
        }

        /** Whether both are cores of one wire. */
        public boolean sameWire(Link other) {
            return kind == other.kind && offset.equals(other.offset)
                    && (kind.cores == 1 ? from == other.from && to == other.to : from / 2 == other.from / 2 && to / 2 == other.to / 2);
        }

        boolean mirrors(Link other) {
            return offset.equals(BlockPos.ZERO.subtract(other.offset)) && from == other.to && to == other.from;
        }
    }

    private final BlockEntity be;
    private final List<Link> links = new ArrayList<>();
    private float volts, amps, watts;
    /** 0 for direct current. */
    private float hertz;
    /** What a wire here is made for when it gets more than that, else 0. */
    private float overWire;
    private int shown;
    private double strain, rated;

    public Ports(BlockEntity be) {
        this.be = be;
    }

    public List<Link> links() {
        return links;
    }

    public int count(int terminal) {
        return (int) links.stream().filter(l -> l.from == terminal).count();
    }

    public float volts() {
        return volts;
    }

    public float amps() {
        return amps;
    }

    public float watts() {
        return watts;
    }

    public float hertz() {
        return hertz;
    }

    void setHertz(double hertz) {
        this.hertz = (float) hertz;
    }

    /** Damage by too much voltage: 0 is none, at 1 the block gives up. */
    public double strain() {
        return strain;
    }

    /** The voltage that was exceeded. */
    public double rated() {
        return rated;
    }

    public float overWire() {
        return overWire;
    }

    void setOverWire(double volts) {
        overWire = (float) volts;
    }

    void setStrain(double strain, double rated) {
        this.strain = strain;
        this.rated = rated;
    }

    void measure(double volts, double amps, double watts) {
        this.volts = (float) volts;
        this.amps = (float) amps;
        this.watts = (float) watts;
    }

    /** Sends values to the client twice a second when they have changed; {@code more} is extra state. */
    void share(Object... more) {
        if (be.getLevel().getGameTime() % 10 != 0) {
            return;
        }
        int now = 31 * Objects.hash(Math.round(volts * 10), Math.round(amps * 100), Math.round(watts), Math.round(hertz)) + Objects.hash(more) + (int) Math.ceil(strain * 8) + (int) overWire;
        for (Link l : links) {
            now = 31 * now + (l.owned() ? (int) (l.heat * 8) : 0);
        }
        if (now != shown) {
            shown = now;
            changed(be);
        }
    }

    static void changed(BlockEntity be) {
        be.setChanged();
        be.getLevel().sendBlockUpdated(be.getBlockPos(), be.getBlockState(), be.getBlockState(), Block.UPDATE_CLIENTS);
    }

    /** After the block was moved by a contraption: the other ends are in new directions now. */
    void turn(StructureTransform transform) {
        links.replaceAll(l -> {
            Link now = new Link(transform.applyWithoutOffset(l.offset), l.from, l.to, l.kind);
            now.heat = l.heat;
            now.covered = l.covered;
            now.color = l.color;
            return now;
        });
        be.setChanged();
        PowerGrids.changed(be.getLevel());
    }

    /** Hangs all cores of a wire and tells both ends. Also used by the W scenes. */
    public static void join(BlockEntity a, int from, BlockEntity b, int to, WireKind kind) {
        BlockPos offset = b.getBlockPos().subtract(a.getBlockPos());
        for (int i = 0; i < kind.cores; i++) {
            ((Electric) a).ports().links.add(new Link(offset, from + i, to + i, kind));
            ((Electric) b).ports().links.add(new Link(BlockPos.ZERO.subtract(offset), to + i, from + i, kind));
        }
    }

    /** Wraps all cores of a wire at both ends; {@code color} may be null. Also used by the W scenes. */
    public static void cover(BlockEntity be, Link link, DyeColor color) {
        BlockEntity far = be.getLevel().getBlockEntity(be.getBlockPos().offset(link.offset));
        for (Link core : ((Electric) be).ports().links) {
            if (core.sameWire(link)) {
                core.covered = true;
                core.color = color;
                if (far instanceof Electric e) {
                    e.ports().links.stream().filter(core::mirrors).forEach(l -> {
                        l.covered = true;
                        l.color = color;
                    });
                }
            }
        }
        changed(be);
        if (far != null) {
            changed(far);
        }
    }

    /** Position of a terminal in the world. */
    public static Vec3 end(BlockEntity be, int terminal) {
        Electric e = (Electric) be;
        return e.terminal(be.getBlockState(), Math.min(terminal, e.terminals() - 1)).add(Vec3.atLowerCornerOf(be.getBlockPos()));
    }

    /** The terminal closest to where a player points. */
    public static int nearest(BlockEntity be, Vec3 hit) {
        int best = 0;
        for (int i = 1; i < ((Electric) be).terminals(); i++) {
            if (end(be, i).distanceToSqr(hit) < end(be, best).distanceToSqr(hit)) {
                best = i;
            }
        }
        return best;
    }

    /** How far a wire of this length hangs down in the middle. */
    public static double sag(double length) {
        return Mth.clamp(length * length * 0.008, 0.02, Math.max(1.2, length * 0.05));
    }

    void write(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Link l : links) {
            CompoundTag t = new CompoundTag();
            t.putIntArray("At", new int[]{l.offset.getX(), l.offset.getY(), l.offset.getZ(), l.from, l.to});
            t.putString("Kind", l.kind.name());
            t.putFloat("Heat", (float) l.heat);
            if (l.covered) {
                t.putBoolean("Covered", true);
            }
            if (l.color != null) {
                t.putString("Color", l.color.getName());
            }
            list.add(t);
        }
        tag.put("Wires", list);
        tag.putFloat("Volts", volts);
        tag.putFloat("Amps", amps);
        tag.putFloat("Watts", watts);
        tag.putFloat("Hertz", hertz);
        if (overWire > 0) {
            tag.putFloat("OverWire", overWire);
        }
        if (strain > 0) {
            tag.putDouble("Strain", strain);
            tag.putDouble("Rated", rated);
        }
    }

    void read(CompoundTag tag) {
        links.clear();
        for (Tag t : tag.getList("Wires", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            int[] at = c.getIntArray("At");
            if (at.length == 5 && at[3] >= 0 && at[4] >= 0) {
                Link l = new Link(new BlockPos(at[0], at[1], at[2]), at[3], at[4], kind(c));
                l.heat = c.getFloat("Heat");
                l.covered = c.getBoolean("Covered");
                l.color = DyeColor.byName(c.getString("Color"), null);
                links.add(l);
            }
        }
        overWire = tag.getFloat("OverWire");
        volts = tag.getFloat("Volts");
        amps = tag.getFloat("Amps");
        watts = tag.getFloat("Watts");
        hertz = tag.getFloat("Hertz");
        strain = tag.getDouble("Strain");
        rated = tag.getDouble("Rated");
    }

    private static WireKind kind(CompoundTag tag) {
        for (WireKind k : WireKind.values()) {
            if (k.name().equals(tag.getString("Kind"))) {
                return k;
            }
        }
        return tag.getBoolean("Cord") ? WireKind.CORD : WireKind.COPPER; // worlds from before 2.8
    }
}
