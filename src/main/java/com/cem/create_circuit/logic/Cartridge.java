package com.cem.create_circuit.logic;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.awt.image.IndexColorModel;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.lang.ref.WeakReference;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

public final class Cartridge implements PictureChip.Art {

    private static final int TEXTURES = 128, SIZE = 64;
    private static final long LARGEST = 1 << 20;
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_-]{1,32}");

    private static Path shelf;

    private static final Map<String, WeakReference<Cartridge>> OPEN = new HashMap<>();

    private final String name;
    private volatile byte[][] textures;

    private Cartridge(String name, byte[][] textures) {
        this.name = name;
        this.textures = textures;
    }

    public static synchronized void shelf(Path folder) {
        shelf = folder;
        OPEN.clear();
    }

    static synchronized Cartridge of(String name) {
        WeakReference<Cartridge> known = OPEN.get(name);
        Cartridge c = known == null ? null : known.get();
        if (c == null) {
            OPEN.values().removeIf(r -> r.get() == null);
            c = read(shelf, name);
            OPEN.put(name, new WeakReference<>(c));
        }
        return c;
    }

    public static synchronized void reload() {
        for (WeakReference<Cartridge> r : OPEN.values()) {
            Cartridge c = r.get();
            if (c != null) {
                c.textures = pictures(shelf, c.name);
            }
        }
    }

    static Cartridge read(Path folder, String name) {
        return new Cartridge(name, pictures(folder, name));
    }

    private static byte[][] pictures(Path folder, String name) {
        byte[][] all = new byte[TEXTURES][];
        if (folder == null || !NAME.matcher(name).matches() || !Files.isDirectory(folder.resolve(name))) {
            return all;
        }
        for (int i = 0; i < TEXTURES; i++) {
            Path file = folder.resolve(name).resolve(String.format("%02d.png", i));
            try {
                if (Files.isRegularFile(file) && Files.size(file) <= LARGEST) {
                    all[i] = picture(Files.readAllBytes(file));
                }
            } catch (IOException | RuntimeException e) {
                all[i] = null;
            }
        }
        return all;
    }

    private static byte[] picture(byte[] file) throws IOException {
        ImageReader reader = ImageIO.getImageReadersByFormatName("png").next();
        try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(file))) {
            reader.setInput(in, true, true);
            if (reader.getWidth(0) != SIZE || reader.getHeight(0) != SIZE) {
                return null;
            }
            BufferedImage image = reader.read(0);
            byte[] tones = new byte[SIZE * SIZE];
            if (image.getRaster().getNumBands() < 3 && !(image.getColorModel() instanceof IndexColorModel)) {

                int most = (1 << image.getSampleModel().getSampleSize(0)) - 1;
                int[] alpha = image.getRaster().getNumBands() > 1 ? image.getRaster().getSamples(0, 0, SIZE, SIZE, 1, (int[]) null) : null;
                int[] gray = image.getRaster().getSamples(0, 0, SIZE, SIZE, 0, (int[]) null);
                for (int i = 0; i < gray.length; i++) {
                    tones[i] = (byte) (alpha != null && alpha[i] * 2 <= most ? PictureChip.HOLE : (gray[i] * 255 / most + 8) / 17);
                }
                return tones;
            }
            int[] rgb = image.getRGB(0, 0, SIZE, SIZE, null, 0, SIZE);
            for (int i = 0; i < rgb.length; i++) {
                int light = ((rgb[i] >> 16 & 255) * 299 + (rgb[i] >> 8 & 255) * 587 + (rgb[i] & 255) * 114) / 1000;
                tones[i] = (byte) (rgb[i] >>> 24 < 128 ? PictureChip.HOLE : (light + 8) / 17);
            }
            return tones;
        } finally {
            reader.dispose();
        }
    }

    @Override
    public int tone(int texture, int u, int v) {
        byte[] tones = texture >= 0 && texture < TEXTURES ? textures[texture] : null;
        return tones != null ? tones[(v & 63) * SIZE + (u & 63)] : (u >> 3 & 1) == (v >> 3 & 1) ? 4 : 12;
    }
}
