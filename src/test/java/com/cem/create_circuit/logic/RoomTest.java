package com.cem.create_circuit.logic;

import com.cem.create_circuit.logic.wrench.Wrench;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The room that the processor draws, next to the same room worked out with exact numbers. */
final class RoomTest {

    static final int[][] ROOM = {{-192, -128}, {-64, -192}, {128, -192}, {256, -64}, {256, 96}, {96, 224}, {-96, 224}, {-192, 96}};
    static final int[][] PLACES = {{0, 0}, {-150, -100}, {200, 60}};
    private static final int EYE = 41, CEILING = 128;

    /** What one turn of the program sends to the chip, without a board around it. */
    static final class Frame {
        final PictureChip chip = new PictureChip((t, u, v) -> ((u ^ v) & 8) == 0 ? 12 : 8);
        /** For every column the rows where its walls begin and end, and the number of the texture place. */
        final List<List<int[]>> walls = new ArrayList<>();
        int commands, dots;

        Frame(byte[] code) {
            this(code, 1);
        }

        /** Counts only what belongs to the last of so many pictures. */
        Frame(byte[] code, int pictures) {
            for (int x = 0; x < PictureChip.WIDTH; x++) {
                walls.add(new ArrayList<>());
            }
            Mcu16 mcu = new Mcu16(new Mail(), new Course());
            int[] r = new int[16];
            int value = 0;
            while (true) {
                assertTrue(++commands < 400_000, "no picture");
                mcu.run(code, 1, 1 << DoomBoard.CLOCK, 0);
                if (mcu.outPort == 0) {
                    value = mcu.outValue;
                } else if (mcu.outPort == 2) {
                    int reg = mcu.outValue & 255;
                    r[reg] = value;
                    dots += chip.write(reg, value);
                    if (reg == PictureChip.GO && value == PictureChip.WALL) {
                        walls.get(r[PictureChip.X]).add(new int[]{(short) r[PictureChip.TOP], (short) r[PictureChip.BOTTOM], (short) r[PictureChip.U]});
                    }
                    if (reg == PictureChip.GO && value == PictureChip.SHOW) {
                        if (--pictures == 0) {
                            return;
                        }
                        commands = 0;
                        dots = 0;
                        walls.forEach(List::clear);
                    }
                }
                mcu.outPort = -1;
            }
        }
    }

    static byte[] at(int x, int y, int angle) {
        String source = DoomBoard.program("room");
        for (String[] set : new String[][]{{"x = 0", "x = " + (x * 16 & 0xFFFF)}, {"y = 0", "y = " + (y * 16 & 0xFFFF)}, {"angle = 0", "angle = " + angle}}) {
            assertTrue(source.contains("\n" + set[0] + "\n"), set[0]);
            source = source.replace("\n" + set[0] + "\n", "\n" + set[1] + "\n");
        }
        Wrench.Result r = Wrench.compile(source, true);
        assertTrue(r.ok(), () -> r.errorLine() + ": " + r.error());
        return r.code();
    }

    /** How far the wall in this column is, along the direction of view. */
    private static double far(int x, int y, int angle, double column) {
        double a = angle * Math.PI / 32768, side = (column - 80) / 80;
        double dx = Math.cos(a) - Math.sin(a) * side, dy = Math.sin(a) + Math.cos(a) * side, best = Double.MAX_VALUE;
        for (int i = 0; i < ROOM.length; i++) {
            int[] p = ROOM[i], q = ROOM[(i + 1) % ROOM.length];
            double ex = q[0] - p[0], ey = q[1] - p[1], det = dx * ey - dy * ex;
            double t = ((p[0] - x) * ey - (p[1] - y) * ex) / det, s = ((p[0] - x) * dy - (p[1] - y) * dx) / det;
            if (t > 0 && s >= -1e-9 && s <= 1 + 1e-9) {
                best = Math.min(best, t);
            }
        }
        return best;
    }

    static double wallGap(double x, double y) {
        double gap = Double.MAX_VALUE;
        for (int i = 0; i < ROOM.length; i++) {
            int[] p = ROOM[i], q = ROOM[(i + 1) % ROOM.length];
            double ex = q[0] - p[0], ey = q[1] - p[1];
            gap = Math.min(gap, (ex * (y - p[1]) - ey * (x - p[0])) / Math.hypot(ex, ey));
        }
        return gap;
    }

    private static int clip(double row) {
        return (int) Math.clamp(Math.round(row), 0, PictureChip.VIEW);
    }

    @Test
    void wallsStandWhereTheyShould() throws Exception {
        new File("build/doom").mkdirs();
        for (int p = 0; p < PLACES.length; p++) {
            for (int i = 0; i < 32; i++) {
                int x = PLACES[p][0], y = PLACES[p][1], angle = i * 2048;
                Frame f = new Frame(at(x, y, angle));
                for (int c = 0; c < PictureChip.WIDTH; c++) {
                    String where = "place " + p + ", angle " + angle + ", column " + c;
                    assertEquals(1, f.walls.get(c).size(), where);
                    int[] w = f.walls.get(c).getFirst();
                    double scale = 80 / far(x, y, angle, c);
                    assertEquals(clip(42 - (CEILING - EYE) * scale), clip(w[0]), 2, where + ", top");
                    assertEquals(clip(42 + EYE * scale), clip(w[1]), 2, where + ", bottom");
                }
                picture(f.chip.front(), "build/doom/room-" + p + "-" + angle + ".png");
            }
        }
    }

    /** From one column to the next the texture moves as the place on the wall does. */
    @Test
    void texturesDoNotSwim() {
        for (int[] place : PLACES) {
            for (int angle = 0; angle < 65536; angle += 2048) {
                Frame f = new Frame(at(place[0], place[1], angle));
                for (int c = 1; c < PictureChip.WIDTH; c++) {
                    double[][] hit = {hit(place, angle, c - 1), hit(place, angle, c)};
                    int step = f.walls.get(c).getFirst()[2] - f.walls.get(c - 1).getFirst()[2];
                    double off = Math.IEEEremainder(step - Math.hypot(hit[1][0] - hit[0][0], hit[1][1] - hit[0][1]), 64);
                    if (wall(hit(place, angle, c - 2), place) == wall(hit(place, angle, c + 1), place)) { // not at a corner
                        assertEquals(0, off, 2, "angle " + angle + ", column " + c);
                    }
                }
            }
        }
    }

    /** What is seen in this column, from the place on. */
    private static double[] hit(int[] place, int angle, double column) {
        double a = angle * Math.PI / 32768, z = far(place[0], place[1], angle, column), side = (column - 80) / 80 * z;
        return new double[]{Math.cos(a) * z - Math.sin(a) * side, Math.sin(a) * z + Math.cos(a) * side};
    }

    /** The number of the wall that this point, seen from the place, lies on. */
    private static int wall(double[] hit, int[] place) {
        for (int i = 0; i < ROOM.length; i++) {
            int[] p = ROOM[i], q = ROOM[(i + 1) % ROOM.length];
            double ex = q[0] - p[0], ey = q[1] - p[1];
            if (Math.abs(ex * (hit[1] + place[1] - p[1]) - ey * (hit[0] + place[0] - p[0])) < 1e-6 * Math.hypot(ex, ey)) {
                return i;
            }
        }
        throw new IllegalStateException("not on a wall");
    }

    static void picture(byte[] frame, String file) throws Exception {
        BufferedImage image = new BufferedImage(PictureChip.WIDTH, PictureChip.HEIGHT, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < PictureChip.HEIGHT; y++) {
            for (int x = 0; x < PictureChip.WIDTH; x++) {
                int t = PictureChip.tone(frame, x, y);
                image.setRGB(x, y, 0x12 + (0xFF - 0x12) * t / 15 << 16 | 0x0E + (0xC2 - 0x0E) * t / 15 << 8 | 0x08 + (0x4A - 0x08) * t / 15);
            }
        }
        ImageIO.write(image, "png", new File(file));
    }

    /** The whole board, and where its player stands. */
    static final class Game {
        final Sim sim;
        private final Wrench.Result program;
        private final Sim.Cell mcu;

        Game(String source) {
            program = Wrench.compile(source, true);
            assertTrue(program.ok(), () -> program.errorLine() + ": " + program.error());
            Netlist n = Compiler.compile(DoomBoard.make(source), DesignSource.NONE);
            assertFalse(n.hasErrors(), () -> n.issues.toString());
            sim = new Sim(n);
            mcu = sim.cells().stream().filter(c -> c.type().equals("mcu16")).findFirst().orElseThrow();
        }

        Game() {
            this(DoomBoard.program("room"));
        }

        int value(String name) {
            return mcu.mcu.value(program.memory().stream().filter(s -> s.name().equals(name)).findFirst().orElseThrow().address());
        }

        double x() {
            return (short) value("x") / 16.0;
        }

        double y() {
            return (short) value("y") / 16.0;
        }

        byte[] picture() {
            return sim.cells().stream().filter(c -> c.type().equals("picture16")).findFirst().orElseThrow().memory();
        }

        void ticks(int n) {
            for (int i = 0; i < n; i++) {
                sim.tick();
                assertFalse(sim.overloaded(), "overloaded");
            }
        }
    }

    @Test
    void nobodyWalksThroughAWall() {
        for (int angle = 0; angle < 65536; angle += 4096) {
            Game g = new Game(DoomBoard.program("room").replace("\nangle = 0\n", "\nangle = " + angle + "\n"));
            g.ticks(4);
            DoomBoard.hold(g.sim, "forward", true);
            for (int i = 0; i < 400; i++) {
                g.ticks(1);
                assertTrue(wallGap(g.x(), g.y()) >= 15, "angle " + angle + ", tick " + i + " at " + g.x() + " " + g.y());
            }
            assertTrue(Math.hypot(g.x(), g.y()) > 100, "did not move at angle " + angle);
            byte[] before = g.picture().clone();
            DoomBoard.hold(g.sim, "forward", false);
            DoomBoard.hold(g.sim, "right", true);
            g.ticks(20);
            assertFalse(Arrays.equals(before, g.picture()), "the program stopped");
        }
    }

    @Test
    void speedDoesNotDependOnThePicture() {
        Game g = new Game();
        g.ticks(10);
        DoomBoard.hold(g.sim, "forward", true);
        g.ticks(40);
        assertEquals(160, g.x(), 12);
        assertEquals(0, g.y(), 1);
        DoomBoard.hold(g.sim, "forward", false);
        g.ticks(5);
        DoomBoard.hold(g.sim, "back", true);
        double from = g.x();
        g.ticks(20);
        assertEquals(from - 80, g.x(), 12);
    }

    @Test
    void twoKeysAtOnceAndNoneAfterThat() {
        Game g = new Game();
        g.ticks(4);
        DoomBoard.hold(g.sim, "forward", true);
        DoomBoard.hold(g.sim, "left", true);
        g.ticks(20);
        assertTrue(g.x() > 20, "walks");
        assertTrue(g.value("angle") > 32768 && g.value("angle") < 65536 - 15 * 512, "turns left: " + g.value("angle"));
        DoomBoard.hold(g.sim, "forward", false);
        DoomBoard.hold(g.sim, "left", false);
        g.ticks(2);
        double x = g.x(), y = g.y();
        int angle = g.value("angle");
        g.ticks(20);
        assertEquals(x, g.x());
        assertEquals(y, g.y());
        assertEquals(angle, g.value("angle"));
    }
}
