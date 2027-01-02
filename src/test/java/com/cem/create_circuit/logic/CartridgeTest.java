package com.cem.create_circuit.logic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/** Textures come from a folder of the player, so anything may lie in there. */
final class CartridgeTest {

    @TempDir
    Path folder;

    private void picture(String file, int width, int height, int rgb) throws IOException {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                image.setRGB(x, y, rgb);
            }
        }
        Path to = folder.resolve(file);
        Files.createDirectories(to.getParent());
        ImageIO.write(image, "png", to.toFile());
    }

    private static void checkered(Cartridge c, int texture) {
        assertEquals(4, c.tone(texture, 0, 0));
        assertEquals(12, c.tone(texture, 8, 0));
        assertEquals(4, c.tone(texture, 8, 8));
    }

    @Test
    void coloursBecomeTheNearestTone() throws IOException {
        picture("game/00.png", 64, 64, 0xFFFFFF);
        picture("game/01.png", 64, 64, 0);
        picture("game/02.png", 64, 64, 0x808080);
        picture("game/63.png", 64, 64, 0xFF0000);
        Cartridge c = Cartridge.read(folder, "game");
        assertEquals(15, c.tone(0, 5, 60));
        assertEquals(0, c.tone(1, 5, 60));
        assertEquals(8, c.tone(2, 5, 60));
        assertEquals(4, c.tone(63, 5, 60)); // red is dark to the eye
    }

    /** Drawing programs save pictures without colour as gray; they must look the same as in colour. */
    @Test
    void grayPicturesKeepTheirTones() throws IOException {
        int[] types = {BufferedImage.TYPE_BYTE_GRAY, BufferedImage.TYPE_USHORT_GRAY};
        Files.createDirectories(folder.resolve("gray"));
        for (int i = 0; i < 3; i++) {
            BufferedImage image;
            if (i < 2) {
                image = new BufferedImage(64, 64, types[i]);
            } else {
                var model = new java.awt.image.ComponentColorModel(java.awt.color.ColorSpace.getInstance(java.awt.color.ColorSpace.CS_GRAY),
                        true, false, java.awt.Transparency.TRANSLUCENT, java.awt.image.DataBuffer.TYPE_BYTE);
                image = new BufferedImage(model, model.createCompatibleWritableRaster(64, 64), false, null);
            }
            for (int y = 0; y < 64; y++) {
                for (int x = 0; x < 64; x++) {
                    int light = (x >> 2) * 17;
                    image.getRaster().setSample(x, y, 0, i == 1 ? light * 257 : light);
                    if (i == 2) {
                        image.getRaster().setSample(x, y, 1, 255);
                    }
                }
            }
            ImageIO.write(image, "png", folder.resolve("gray/0" + i + ".png").toFile());
        }
        Cartridge c = Cartridge.read(folder, "gray");
        for (int i = 0; i < 3; i++) {
            for (int tone = 0; tone < 16; tone++) {
                assertEquals(tone, c.tone(i, tone * 4, 9), "picture " + i);
            }
        }
    }

    @Test
    void clearDotsAreHoles() throws IOException {
        BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        image.setRGB(1, 0, 0xFFFFFFFF);
        image.setRGB(2, 0, 0x7FFFFFFF);
        image.setRGB(3, 0, 0x80FFFFFF);
        Files.createDirectories(folder.resolve("hole"));
        ImageIO.write(image, "png", folder.resolve("hole/127.png").toFile());
        Cartridge c = Cartridge.read(folder, "hole");
        assertEquals(PictureChip.HOLE, c.tone(127, 0, 0));
        assertEquals(15, c.tone(127, 1, 0));
        assertEquals(PictureChip.HOLE, c.tone(127, 2, 0));
        assertEquals(15, c.tone(127, 3, 0));
        checkered(c, 128);
    }

    @Test
    void aPictureStandsTheRightWayUp() throws IOException {
        BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_INT_RGB);
        image.setRGB(3, 50, 0xFFFFFF);
        Files.createDirectories(folder.resolve("way"));
        ImageIO.write(image, "png", folder.resolve("way/00.png").toFile());
        Cartridge c = Cartridge.read(folder, "way");
        assertEquals(15, c.tone(0, 3, 50));
        assertEquals(0, c.tone(0, 50, 3));
        assertEquals(15, c.tone(0, 3 + 64, 50 - 64));
    }

    @Test
    void whatCannotBeReadIsACheckerboard() throws IOException {
        picture("bad/00.png", 65, 64, 0xFFFFFF);
        Files.write(folder.resolve("bad/01.png"), new byte[]{1, 2, 3});
        Files.write(folder.resolve("bad/02.png"), new byte[(1 << 20) + 1]);
        Cartridge c = Cartridge.read(folder, "bad");
        for (int i : new int[]{0, 1, 2, 3, 999, -1}) {
            checkered(c, i);
        }
        checkered(Cartridge.read(folder, "missing"), 0);
    }

    @Test
    void aNameNeverLeavesTheFolder() throws IOException {
        picture("outside/00.png", 64, 64, 0xFFFFFF);
        Path shelf = Files.createDirectories(folder.resolve("shelf"));
        for (String name : new String[]{"../outside", "..", "", "a/b", "a\\b", folder.resolve("outside").toString(), "x".repeat(33)}) {
            checkered(Cartridge.read(shelf, name), 0);
        }
    }

    @Test
    void theShelfReadsAgainWhenAsked() throws IOException {
        Cartridge.shelf(folder);
        try {
            Cartridge c = Cartridge.of("late");
            checkered(c, 0);
            picture("late/00.png", 64, 64, 0xFFFFFF);
            assertSame(c, Cartridge.of("late"));
            Cartridge.reload();
            assertEquals(15, c.tone(0, 0, 0), "a chip that has it already sees it");
        } finally {
            Cartridge.shelf(null);
        }
    }
}
