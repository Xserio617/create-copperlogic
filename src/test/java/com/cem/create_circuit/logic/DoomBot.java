package com.cem.create_circuit.logic;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/** Plays the level with the six keys as somebody would who knows the way: shoots what it sees, and walks on. */
final class DoomBot {

    /** Where to go; a third number says that what lies behind has to be opened from here. */
    private static final int[][] WAY = {
            {190, 200}, {200, 128}, {340, 128}, {440, 128}, {510, 120}, {510, -50}, {640, -80, 1}, {640, -190}, {640, -260}, {540, -300}, {735, -304, 1}, {800, -304},
            {880, -304}, {960, -290}, {960, -370}, {870, -304}, {800, -304, 1}, {730, -304}, {640, -190, 1}, {640, -80}, {760, 30}, {790, 96, 1}, {900, 96},
            {875, 145}, {928, 130, 1}, {928, 230}, {928, 360, 1}};
    private static final int SOLDIER = 1, THROWER = 2, BITER = 3, DYING = 4, TURN = 65536 / 2;

    final DoomLab lab;
    private final Map<String, int[]> tables;
    private int next, stuck, waiting, used;
    private double lastX, lastY;
    /** Is asked after every tick, for a film. */
    Runnable watcher = () -> {
    };

    DoomBot(DoomLab lab, Map<String, int[]> tables) {
        this.lab = lab;
        this.tables = tables;
    }

    /** Until the level ends, the player dies or the time is over; says how it went. */
    String play(int ticks) {
        int i = 0, hurt = 100;
        for (; i < ticks && lab.get("mode") == 1; i++) {
            decide();
            lab.tick();
            watcher.run();
            hurt = Math.min(hurt, lab.get("health"));
        }
        return "mode " + lab.get("mode") + " after " + i / 20 + " s at " + lab.get("x") / 16 + "," + (short) lab.get("y") / 16 + ", way " + next + ", health " + lab.get("health")
                + " (lowest " + hurt + "), kills " + lab.get("kills") + " of " + lab.get("monsters") + ", bullets " + lab.get("bullets") + ", shells " + lab.get("shells");
    }

    private void decide() {
        for (String k : DoomBoard.KEYS) {
            lab.key(k, false);
        }
        double x = (short) lab.get("x") / 16.0, y = (short) lab.get("y") / 16.0;
        int enemy = enemy(x, y);
        if (enemy > 0) {
            double ex = (short) lab.get("t_x[" + enemy + "]") / 16.0, ey = (short) lab.get("t_y[" + enemy + "]") / 16.0, far = Math.hypot(ex - x, ey - y);
            int off = turnTo(ex - x, ey - y, 700);
            lab.key("fire", Math.abs(off) < 500 + 500_000 / Math.max(far, 30));
            lab.key("back", lab.get("t_kind[" + enemy + "]") == BITER && far < 150);
            stuck = 0;
            return;
        }
        if (waiting > 0) {
            waiting--;
            return;
        }
        int[] to = WAY[next];
        boolean there = Math.hypot(to[0] - x, to[1] - y) < 22;
        if (there && to.length > 2) {
            int[] after = next + 1 < WAY.length ? WAY[next + 1] : new int[]{to[0], to[1] + 50};
            if (Math.abs(turnTo(after[0] - x, after[1] - y, 1200)) < 2000) {
                lab.key("use", used++ < 5);
                if (used > 8) {
                    used = 0;
                    waiting = 35;
                    next = Math.min(next + 1, WAY.length - 1);
                }
            }
            return;
        }
        if (there) {
            next = Math.min(next + 1, WAY.length - 1);
            return;
        }
        lab.key("forward", Math.abs(turnTo(to[0] - x, to[1] - y, 1200)) < 5000);
        stuck = Math.hypot(x - lastX, y - lastY) < 0.5 ? stuck + 1 : 0;
        lastX = x;
        lastY = y;
        // a door that closed again, or a lift that went up
        lab.key("use", stuck > 60 && stuck % 60 < 5);
    }

    private int turnTo(double dx, double dy, int near) {
        int off = (short) ((int) Math.round(Math.atan2(dy, dx) * TURN / Math.PI) - lab.get("angle"));
        lab.key(off > 0 ? "right" : "left", Math.abs(off) > near);
        return off;
    }

    private int enemy(double x, double y) {
        int best = 0;
        double least = 650;
        for (int i = 1; i < tables.get("thing_kind").length; i++) {
            int kind = lab.get("t_kind[" + i + "]");
            if ((kind == SOLDIER || kind == THROWER || kind == BITER) && lab.get("t_state[" + i + "]") < DYING) {
                double ex = (short) lab.get("t_x[" + i + "]") / 16.0, ey = (short) lab.get("t_y[" + i + "]") / 16.0, far = Math.hypot(ex - x, ey - y);
                if (far < least && free(x, y, ex, ey, far)) {
                    best = i;
                    least = far;
                }
            }
        }
        return best;
    }

    /** Whether rooms that are open lie all the way between two places. */
    private boolean free(double x, double y, double ex, double ey, double far) {
        int eye = (short) lab.get("eye");
        for (double d = 0; d < far; d += 6) {
            int r = room(x + (ex - x) * d / far, y + (ey - y) * d / far);
            if (r == 0 || (short) lab.get("ceiling_now[" + r + "]") < eye - 8 || (short) lab.get("floor_now[" + r + "]") > eye) {
                return false;
            }
        }
        return true;
    }

    private int room(double x, double y) {
        int[] wx = tables.get("wall_x"), wy = tables.get("wall_y"), nx = tables.get("wall_nx"), ny = tables.get("wall_ny");
        for (int r = 1; r < tables.get("room_first").length; r++) {
            boolean in = true;
            for (int w = tables.get("room_first")[r]; w <= tables.get("room_last")[r] && in; w++) {
                // a normal points out of the room
                in = (x - wx[w] / 2.0) * nx[w] + (y - wy[w] / 2.0) * ny[w] <= 1;
            }
            if (in) {
                return r;
            }
        }
        return 0;
    }

    /** Arguments: the game, the folder with cartridges, the file for the film: 160 x 100 bytes of grey for each of 20 ticks a second. */
    public static void main(String[] args) throws IOException {
        String source = Files.readString(Path.of(args[0]));
        DoomLab lab = new DoomLab(source, Cartridge.read(Path.of(args[1]), "doom"));
        try (OutputStream out = Files.newOutputStream(Path.of(args[2]))) {
            Runnable film = () -> {
                byte[] dots = new byte[PictureChip.WIDTH * PictureChip.HEIGHT];
                for (int k = 0; k < dots.length; k++) {
                    dots[k] = (byte) (PictureChip.tone(lab.chip.front(), k % PictureChip.WIDTH, k / PictureChip.WIDTH) * 17);
                }
                try {
                    out.write(dots);
                } catch (IOException e) {
                    throw new java.io.UncheckedIOException(e);
                }
            };
            for (int i = 0; i < 70; i++) {
                lab.key("fire", i >= 50 && i < 55);
                lab.tick();
                film.run();
            }
            DoomBot bot = new DoomBot(lab, DoomTest.tables(source));
            bot.watcher = film;
            System.out.println(bot.play(20 * 60 * 6));
            for (int i = 0; i < 80; i++) {
                lab.tick();
                film.run();
            }
        }
    }
}
