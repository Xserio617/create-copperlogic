package com.cem.create_circuit.client;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.world.Pictures;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

public final class PictureFiles {

    private static final long LARGEST_FILE = 64L << 20, MOST_PIXELS = 100_000_000;
    private static final AtomicBoolean CHOOSING = new AtomicBoolean();

    public record Chosen(String name, int width, int height, byte[] jpeg) {
    }

    private PictureFiles() {
    }

    public static void choose(Consumer<Chosen> done) {
        if (!CHOOSING.compareAndSet(false, true)) {
            return;
        }
        Util.ioPool().execute(() -> {
            String path;
            try {
                try (MemoryStack stack = MemoryStack.stackPush()) {
                    PointerBuffer kinds = stack.mallocPointer(3).put(stack.UTF8("*.png")).put(stack.UTF8("*.jpg")).put(stack.UTF8("*.jpeg")).flip();
                    path = TinyFileDialogs.tinyfd_openFileDialog(Component.translatable("editor.create_circuit.printer.choose").getString(),
                            null, kinds, "PNG, JPEG", false);
                }
            } finally {
                CHOOSING.set(false);
            }
            if (path != null) {
                Chosen chosen = read(Path.of(path));
                Minecraft.getInstance().execute(() -> done.accept(chosen));
            }
        });
    }

    public static Chosen read(Path file) {
        try {
            if (!Files.isRegularFile(file) || Files.size(file) > LARGEST_FILE) {
                return null;
            }
            try (ImageInputStream in = ImageIO.createImageInputStream(file.toFile())) {
                Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
                if (!readers.hasNext()) {
                    return null;
                }
                ImageReader reader = readers.next();
                try {
                    reader.setInput(in);
                    int w = reader.getWidth(0), h = reader.getHeight(0);
                    if ((long) w * h > MOST_PIXELS) {
                        return null;
                    }
                    return new Chosen(file.getFileName().toString(), w, h, pack(reader.read(0)));
                } finally {
                    reader.dispose();
                }
            }
        } catch (IOException | RuntimeException e) {
            CreateCircuit.LOGGER.warn("Picture {} cannot be read", file, e);
            return null;
        }
    }

    static byte[] pack(BufferedImage image) throws IOException {
        double scale = Math.min(1, (double) Pictures.SIDE / Math.max(image.getWidth(), image.getHeight()));
        int w = Math.max(1, (int) Math.round(image.getWidth() * scale)), h = Math.max(1, (int) Math.round(image.getHeight() * scale));
        BufferedImage now = image;

        while (now.getWidth() > 2 * w && now.getHeight() > 2 * h) {
            now = draw(now, now.getWidth() / 2, now.getHeight() / 2);
        }
        now = draw(now, w, h);
        for (float quality = 0.9f; quality > 0.25f; quality -= 0.15f) {
            byte[] jpeg = encode(now, quality);
            if (jpeg.length <= Pictures.MAX_BYTES) {
                return jpeg;
            }
        }
        throw new IOException("too large");
    }

    private static BufferedImage draw(BufferedImage from, int w, int h) {
        BufferedImage to = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = to.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(from, 0, 0, w, h, Color.WHITE, null);
        g.dispose();
        return to;
    }

    private static byte[] encode(BufferedImage image, float quality) throws IOException {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ImageOutputStream out = ImageIO.createImageOutputStream(bytes)) {
            writer.setOutput(out);
            ImageWriteParam p = writer.getDefaultWriteParam();
            p.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            p.setCompressionQuality(quality);
            writer.write(null, new IIOImage(image, null, null), p);
        } finally {
            writer.dispose();
        }
        return bytes.toByteArray();
    }
}
