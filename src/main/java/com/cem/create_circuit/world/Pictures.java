package com.cem.create_circuit.world;

import com.cem.create_circuit.Config;
import com.cem.create_circuit.CreateCircuit;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Iterator;
import java.util.stream.Stream;

public final class Pictures {

    public static final int SIDE = 768, MAX_BYTES = 600_000;

    private Pictures() {
    }

    private static Path folder(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("data").resolve(CreateCircuit.MOD_ID + "_pictures");
    }

    public static boolean isId(String id) {
        return id.matches("[0-9a-f]{64}");
    }

    public static int[] size(byte[] jpeg) {
        if (jpeg.length == 0 || jpeg.length > MAX_BYTES) {
            return null;
        }
        try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(jpeg))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) {
                return null;
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(in);
                int w = reader.getWidth(0), h = reader.getHeight(0);
                boolean fits = reader.getFormatName().equalsIgnoreCase("jpeg") && w > 0 && h > 0 && w <= SIDE && h <= SIDE;
                return fits ? new int[]{w, h} : null;
            } finally {
                reader.dispose();
            }
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    static String add(MinecraftServer server, byte[] jpeg) throws IOException {
        String id;
        try {
            id = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(jpeg));
        } catch (NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
        Path folder = folder(server), file = folder.resolve(id + ".jpg");
        if (Files.exists(file)) {
            return id;
        }
        Files.createDirectories(folder);
        long used = 0;
        try (Stream<Path> all = Files.list(folder)) {
            for (Path p : (Iterable<Path>) all::iterator) {
                used += Files.size(p);
            }
        }
        if (used + jpeg.length > Config.LIBRARY_MEGABYTES.get() * 1_000_000L) {
            return null;
        }
        Files.write(file, jpeg);
        return id;
    }

    public static byte[] bytes(MinecraftServer server, String id) {
        Path file = isId(id) ? folder(server).resolve(id + ".jpg") : null;
        try {
            return file != null && Files.isRegularFile(file) && Files.size(file) <= MAX_BYTES ? Files.readAllBytes(file) : new byte[0];
        } catch (IOException e) {
            CreateCircuit.LOGGER.warn("Picture {} cannot be read", id, e);
            return new byte[0];
        }
    }
}
