package com.cem.create_circuit.logic;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;

/**
 * A circuit drawing: parts plus two copper layers.
 *
 * <p>Every copper cell stores which of its four edges carry copper, so parallel traces may sit next
 * to each other without touching. A through hole ({@link #VIA}) joins the two layers.
 */
public final class Design {

    public static final int N = 1, E = 2, S = 4, W = 8, VIA = 16;
    public static final int TOP = 0, BOTTOM = 1;
    public static final int[] DX = {0, 1, 0, -1};
    public static final int[] DY = {-1, 0, 1, 0};

    /** Board sizes, smallest first. */
    public static final int[][] SIZES = {{32, 20}, {56, 36}, {96, 64}};

    public static final int MAX_PARTS = 600;
    public static final int MAX_DATA = 8192;
    public static final int MAX_TEXT = 24_000;
    /** Letters in the name. */
    public static final int MAX_NAME = 64;
    public static final int MAX_BYTES = 512 * 1024;
    private static final int MAGIC = 0xCC;
    private static final int VERSION = 3;

    public String name = "";
    public int width;
    public int height;
    public byte[][] copper;
    public final List<Part> parts = new ArrayList<>();
    /** The sentences this circuit was made from, see {@link Rules}; empty for a circuit drawn by hand. */
    public byte[] rules = new byte[0];

    public Design(int size) {
        resize(size);
    }

    /** Clears the copper and switches to another board size. */
    private void resize(int size) {
        width = SIZES[size][0];
        height = SIZES[size][1];
        copper = new byte[2][width * height];
    }

    public int size() {
        for (int i = 0; i < SIZES.length; i++) {
            if (SIZES[i][0] == width) {
                return i;
            }
        }
        return 0;
    }

    /** Same content on another board size, or null when something would fall off the edge. */
    public Design withSize(int size, DesignSource source) {
        Design d = new Design(size);
        d.name = name;
        for (int layer = 0; layer < 2; layer++) {
            for (int i = 0; i < copper[layer].length; i++) {
                if (copper[layer][i] == 0) {
                    continue;
                }
                int x = i % width;
                int y = i / width;
                if (!d.inside(x, y)) {
                    return null;
                }
                d.copper[layer][y * d.width + x] = copper[layer][i];
            }
        }
        for (Part p : parts) {
            PartSpec spec = Parts.resolve(p, source);
            if (spec != null && (p.x + spec.width(p.rot) > d.width || p.y + spec.height(p.rot) > d.height)) {
                return null;
            }
            d.parts.add(p.copy());
        }
        d.rules = rules.clone();
        return d;
    }

    public boolean inside(int x, int y) {
        return x >= 0 && y >= 0 && x < width && y < height;
    }

    public int index(int x, int y) {
        return y * width + x;
    }

    public boolean isEmpty() {
        return parts.isEmpty();
    }

    public Design copy() {
        Design d = new Design(size());
        d.name = name;
        d.copper[0] = copper[0].clone();
        d.copper[1] = copper[1].clone();
        for (Part p : parts) {
            d.parts.add(p.copy());
        }
        d.rules = rules.clone();
        return d;
    }

    /** Joins two orthogonal neighbours on one layer. */
    public void connect(int layer, int x, int y, int dir) {
        int nx = x + DX[dir];
        int ny = y + DY[dir];
        if (inside(x, y) && inside(nx, ny)) {
            copper[layer][index(x, y)] |= (byte) (1 << dir);
            copper[layer][index(nx, ny)] |= (byte) (1 << (dir + 2 & 3));
        }
    }

    /** Cuts the copper between two neighbours on one layer. */
    public void disconnect(int layer, int x, int y, int dir) {
        copper[layer][index(x, y)] &= (byte) ~(1 << dir);
        copper[layer][index(x + DX[dir], y + DY[dir])] &= (byte) ~(1 << (dir + 2 & 3));
    }

    public void addVia(int x, int y) {
        copper[TOP][index(x, y)] |= VIA;
        copper[BOTTOM][index(x, y)] |= VIA;
    }

    /** Removes the copper of a cell and the stubs that pointed at it. */
    public void clearCell(int layer, int x, int y) {
        int i = index(x, y);
        if ((copper[layer][i] & VIA) != 0) {
            copper[layer ^ 1][i] &= ~VIA;
        }
        copper[layer][i] = 0;
        for (int dir = 0; dir < 4; dir++) {
            int nx = x + DX[dir];
            int ny = y + DY[dir];
            if (inside(nx, ny)) {
                copper[layer][index(nx, ny)] &= (byte) ~(1 << (dir + 2 & 3));
            }
        }
    }

    // parts

    public Part partAt(int x, int y, DesignSource source) {
        for (int i = parts.size() - 1; i >= 0; i--) {
            Part p = parts.get(i);
            PartSpec spec = Parts.resolve(p, source);
            int w = spec == null ? 4 : spec.width(p.rot);
            int h = spec == null ? 3 : spec.height(p.rot);
            if (x >= p.x && y >= p.y && x < p.x + w && y < p.y + h) {
                return p;
            }
        }
        return null;
    }

    /** True when {@code part} lies on the board and covers neither another part nor a top trace. */
    public boolean fits(Part part, DesignSource source, Part ignore) {
        PartSpec spec = Parts.resolve(part, source);
        if (spec == null) {
            return false;
        }
        int w = spec.width(part.rot);
        int h = spec.height(part.rot);
        if (part.x < 0 || part.y < 0 || part.x + w > width || part.y + h > height) {
            return false;
        }
        for (Part other : parts) {
            if (other == ignore) {
                continue;
            }
            PartSpec os = Parts.resolve(other, source);
            int ow = os == null ? 4 : os.width(other.rot);
            int oh = os == null ? 3 : os.height(other.rot);
            if (part.x < other.x + ow && other.x < part.x + w && part.y < other.y + oh && other.y < part.y + h) {
                return false;
            }
        }
        for (int y = part.y; y < part.y + h; y++) {
            for (int x = part.x; x < part.x + w; x++) {
                int i = index(x, y);
                if (copper[TOP][i] != 0 || (copper[BOTTOM][i] & VIA) != 0) {
                    return false;
                }
            }
        }
        for (Port port : spec.ports()) {
            if (copper[BOTTOM][index(part.x + spec.portX(port, part.rot), part.y + spec.portY(port, part.rot))] != 0) {
                return false;
            }
        }
        return true;
    }

    /** References of the chips used directly on this design. */
    public Set<String> chipRefs() {
        Set<String> refs = new LinkedHashSet<>();
        for (Part p : parts) {
            if (p.isChip()) {
                refs.add(p.chipRef());
            }
        }
        return refs;
    }

    /** Material cost including the contents of packaged chips. */
    public int cost(DesignSource source) {
        return cost(source, 0, new HashMap<>());
    }

    private int cost(DesignSource source, int depth, Map<String, Integer> known) {
        long total = 0;
        for (Part p : parts) {
            if (p.isChip()) {
                Integer inner = known.get(p.chipRef());
                if (inner == null) {
                    Design d = depth < Compiler.MAX_DEPTH ? source.design(p.chipRef()) : null;
                    inner = d == null ? 0 : d.cost(source, depth + 1, known);
                    known.put(p.chipRef(), inner);
                }
                total += 1 + inner;
            } else {
                PartSpec spec = Parts.get(p.type);
                total += spec == null ? 0 : spec.cost();
            }
        }
        return (int) Math.min(total, 1_000_000);
    }

    // storage

    /** Whether a program is short enough to be stored; letters outside ASCII take more than one byte. */
    public static boolean storable(String text) {
        return text.getBytes(StandardCharsets.UTF_8).length <= MAX_TEXT;
    }

    public byte[] toBytes() {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(new DeflaterOutputStream(buffer))) {
            out.writeByte(MAGIC);
            out.writeByte(VERSION);
            out.writeUTF(clip(name, MAX_NAME));
            out.writeByte(size());
            out.write(copper[0]);
            out.write(copper[1]);
            out.writeShort(parts.size());
            for (Part p : parts) {
                out.writeUTF(p.type);
                out.writeByte(p.x);
                out.writeByte(p.y);
                out.writeByte(p.rot);
                out.writeInt(p.param);
                out.writeUTF(clip(p.label, 32));
                byte[] text = p.text.getBytes(StandardCharsets.UTF_8);
                out.writeInt(text.length);
                out.write(text);
                out.writeInt(p.data.length);
                out.write(p.data);
            }
            // left out when empty, so older designs keep their hash
            if (rules.length > 0) {
                out.writeShort(rules.length);
                out.write(rules);
            }
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return buffer.toByteArray();
    }

    /** Reads a design and rejects anything malformed or oversized; safe for untrusted input. */
    public static Design fromBytes(byte[] bytes) throws IOException {
        if (bytes.length > MAX_BYTES) {
            throw new IOException("design too large");
        }
        try (DataInputStream in = new DataInputStream(new InflaterInputStream(new ByteArrayInputStream(bytes)))) {
            if (in.readUnsignedByte() != MAGIC || in.readUnsignedByte() != VERSION) {
                throw new IOException("not a circuit design");
            }
            String name = clip(in.readUTF(), MAX_NAME);
            int size = in.readUnsignedByte();
            if (size >= SIZES.length) {
                throw new IOException("bad board size");
            }
            Design d = new Design(size);
            d.name = name;
            in.readFully(d.copper[0]);
            in.readFully(d.copper[1]);
            d.cleanCopper();
            int count = in.readUnsignedShort();
            if (count > MAX_PARTS) {
                throw new IOException("too many parts");
            }
            int budget = MAX_BYTES;
            for (int i = 0; i < count; i++) {
                String type = in.readUTF();
                if (Parts.get(type) == null && !type.matches("chip:[a-z0-9_:]{1,64}")) {
                    throw new IOException("unknown part");
                }
                Part p = new Part(type, in.readUnsignedByte(), in.readUnsignedByte());
                p.rot = in.readUnsignedByte() & 3;
                p.param = in.readInt();
                p.label = clip(in.readUTF(), 32);
                p.text = new String(block(in, MAX_TEXT), StandardCharsets.UTF_8);
                if (!storable(p.text)) {
                    throw new IOException("damaged text"); // bytes that are no letters take more room when written again
                }
                p.data = block(in, MAX_DATA);
                budget -= p.text.length() + p.data.length;
                if (!d.inside(p.x, p.y) || budget < 0) {
                    throw new IOException("bad part");
                }
                d.parts.add(p);
            }
            int high = in.read();
            if (high >= 0) {
                int length = high << 8 | in.readUnsignedByte();
                if (length > Rules.MAX_BYTES) {
                    throw new IOException("bad rules");
                }
                d.rules = new byte[length];
                in.readFully(d.rules);
            }
            return d;
        } catch (RuntimeException e) {
            throw new IOException("malformed design", e);
        }
    }

    private static byte[] block(DataInputStream in, int max) throws IOException {
        int length = in.readInt();
        if (length < 0 || length > max) {
            throw new IOException("bad block length");
        }
        byte[] data = new byte[length];
        in.readFully(data);
        return data;
    }

    /** Drops half connections so hostile or damaged data cannot create one-way copper. */
    private void cleanCopper() {
        for (int layer = 0; layer < 2; layer++) {
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int i = index(x, y);
                    int v = copper[layer][i] & 31;
                    for (int dir = 0; dir < 4; dir++) {
                        int nx = x + DX[dir];
                        int ny = y + DY[dir];
                        if ((v & 1 << dir) != 0
                                && (!inside(nx, ny) || (copper[layer][index(nx, ny)] & 1 << (dir + 2 & 3)) == 0)) {
                            v &= ~(1 << dir);
                        }
                    }
                    copper[layer][i] = (byte) v;
                }
            }
        }
        for (int i = 0; i < width * height; i++) {
            if (((copper[0][i] ^ copper[1][i]) & VIA) != 0) {
                copper[0][i] |= VIA;
                copper[1][i] |= VIA;
            }
        }
    }

    /** Content hash; identical drawings share one library entry. */
    public String hash() {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(toBytes());
            return HexFormat.of().formatHex(digest, 0, 12);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public String toText() {
        return "CC3:" + Base64.getUrlEncoder().withoutPadding().encodeToString(toBytes());
    }

    public static Design fromText(String text) throws IOException {
        String t = text.strip();
        if (!t.startsWith("CC3:")) {
            throw new IOException("not a circuit design");
        }
        try {
            return fromBytes(Base64.getUrlDecoder().decode(t.substring(4)));
        } catch (IllegalArgumentException e) {
            throw new IOException("damaged text", e);
        }
    }

    /** The wish itself if nothing has that name yet, else with the first number that is free. */
    public static String freeName(String wish, Predicate<String> taken) {
        String base = wish.isBlank() ? "Design" : clip(wish, MAX_NAME);
        String name = base;
        for (int i = 2; taken.test(name); i++) {
            String end = " " + i;
            name = clip(base, MAX_NAME - end.length()) + end;
        }
        return name;
    }

    private static String clip(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max);
    }
}
