package com.cem.create_circuit.client;

import com.cem.create_circuit.world.Pictures;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class PictureFilesTest {

    @TempDir
    Path folder;

    private Path file(String kind, int type, int w, int h, boolean noise) throws IOException {
        BufferedImage image = new BufferedImage(w, h, type);
        Random random = new Random(1);
        if (noise) {
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    image.setRGB(x, y, 0xFF000000 | random.nextInt(1 << 24));
                }
            }
        }
        Path path = folder.resolve("picture." + kind);
        assertTrue(ImageIO.write(image, kind, path.toFile()));
        return path;
    }

    @Test
    void aLargePngIsMadeSmaller() throws IOException {
        PictureFiles.Chosen c = PictureFiles.read(file("png", BufferedImage.TYPE_INT_ARGB, 1920, 1080, false));
        assertNotNull(c);
        assertEquals(1920, c.width());
        assertEquals(1080, c.height());
        assertArrayEquals(new int[]{768, 432}, Pictures.size(c.jpeg()));
        int seen = ImageIO.read(new ByteArrayInputStream(c.jpeg())).getRGB(100, 100) & 255;
        assertTrue(seen > 250, "what is transparent shows the white paper, not black: " + seen);
    }

    @Test
    void jpegWorksAndSmallPicturesKeepTheirSize() throws IOException {
        PictureFiles.Chosen c = PictureFiles.read(file("jpeg", BufferedImage.TYPE_INT_RGB, 300, 200, true));
        assertNotNull(c);
        assertArrayEquals(new int[]{300, 200}, Pictures.size(c.jpeg()));
    }

    @Test
    void theWorstPictureStillFits() throws IOException {
        PictureFiles.Chosen c = PictureFiles.read(file("png", BufferedImage.TYPE_INT_RGB, 768, 768, true));
        assertNotNull(c);
        assertTrue(c.jpeg().length <= Pictures.MAX_BYTES);
    }

    @Test
    void otherFilesAreRefused() throws IOException {
        Path text = Files.writeString(folder.resolve("text.png"), "not a picture");
        assertNull(PictureFiles.read(text));
        assertNull(PictureFiles.read(folder.resolve("missing.png")));
    }
}
