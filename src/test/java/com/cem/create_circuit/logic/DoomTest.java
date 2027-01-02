package com.cem.create_circuit.logic;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** The game in the folder doom, which is not part of the mod; without that folder there is nothing to test. */
final class DoomTest {

    private static final Path GAME = Path.of("doom/out/doom.wrench");
    private static String source;
    private static byte[] music;
    private static final Map<String, int[]> TABLES = new HashMap<>();

    @BeforeAll
    static void read() throws IOException {
        assumeTrue(Files.exists(GAME), "no game here");
        source = Files.readString(GAME);
        music = Files.readAllBytes(Path.of("doom/out/music.bin"));
        TABLES.putAll(tables(source));
    }

    /** The tables that are written in a program. */
    static Map<String, int[]> tables(String source) {
        Map<String, int[]> all = new HashMap<>();
        Matcher m = Pattern.compile("table (\\w+) = ([\\d,\\s]+)").matcher(source);
        while (m.find()) {
            String[] numbers = m.group(2).trim().split("[,\\s]+");
            int[] values = new int[numbers.length];
            for (int i = 0; i < values.length; i++) {
                values[i] = (short) Integer.parseInt(numbers[i]);
            }
            all.put(m.group(1), values);
        }
        return all;
    }

    /** A game that has just begun. */
    private static DoomLab lab() {
        DoomLab lab = new DoomLab(source, Cartridge.read(Path.of("doom/out/cartridges"), "doom"));
        ticks(lab, 20);
        press(lab, "use");
        ticks(lab, 10);
        assertEquals(1, lab.get("mode"));
        return lab;
    }

    /** No menu: the first picture is the first room. Nothing moves until somebody takes the remote. */
    @Test
    void theGameIsThereAtOnceAndWaitsForAKey() {
        DoomLab lab = new DoomLab(source, Cartridge.read(Path.of("doom/out/cartridges"), "doom"));
        ticks(lab, 20);
        assertEquals(1, lab.get("mode"));
        assertTrue(lab.lastSeen >= 6720, "the room is drawn");
        ticks(lab, 400);
        assertEquals(0, lab.get("played"));
        assertEquals(100, lab.get("health"));
        press(lab, "forward");
        ticks(lab, 20);
        assertTrue(lab.get("played") > 10);
    }

    private static void ticks(DoomLab lab, int n) {
        for (int i = 0; i < n; i++) {
            lab.tick();
        }
    }

    private static void press(DoomLab lab, String key) {
        lab.key(key, true);
        ticks(lab, 5);
        lab.key(key, false);
    }

    /** Puts the player into a room, {@code back} units before the edge to another one and looking at it. */
    private static void before(DoomLab lab, int room, int next, double back) {
        for (int w = table("room_first", room); w <= table("room_last", room); w++) {
            if (table("wall_to", w) == next) {
                double nx = table("wall_nx", w) / 1024.0, ny = table("wall_ny", w) / 1024.0, half = table("wall_len", w) / 64.0;
                place(lab, room, table("wall_x", w) / 2.0 - ny * half - nx * back, table("wall_y", w) / 2.0 + nx * half - ny * back,
                        (int) Math.round(Math.atan2(ny, nx) * 32768 / Math.PI));
                return;
            }
        }
        throw new AssertionError("room " + room + " does not touch " + next);
    }

    private static void place(DoomLab lab, int room, double x, double y, int angle) {
        int z = lab.get("floor_now[" + room + "]");
        lab.set("x", (int) (x * 16), "y", (int) (y * 16), "room", room, "z", z, "eye", z + 41, "angle", angle, "walk", 0);
    }

    private static void calm(DoomLab lab) {
        for (int i = 1; i < TABLES.get("thing_kind").length; i++) {
            lab.set("t_kind[" + i + "]", 0);
        }
    }

    private static int room(int kind) {
        for (int i = 1; i < TABLES.get("room_kind").length; i++) {
            if (table("room_kind", i) == kind) {
                return i;
            }
        }
        throw new AssertionError("no room of kind " + kind);
    }

    /** A room beside this one, the first or the last of them. */
    private static int beside(int room, boolean last) {
        int found = 0;
        for (int w = table("room_first", room); w <= table("room_last", room); w++) {
            if (table("wall_to", w) > 0 && (found == 0 || last)) {
                found = table("wall_to", w);
            }
        }
        return found;
    }

    private static int thing(int kind) {
        for (int i = 1; i < TABLES.get("thing_kind").length; i++) {
            if (table("thing_kind", i) == kind) {
                return i;
            }
        }
        throw new AssertionError("no thing of kind " + kind);
    }

    @Test
    void aDoorOpensLetsThroughAndCloses() {
        DoomLab lab = lab();
        calm(lab);
        int door = room(1), from = beside(door, true);
        before(lab, from, door, 40);
        ticks(lab, 4);
        lab.key("forward", true);
        ticks(lab, 20);
        assertEquals(from, lab.get("room"), "closed");
        press(lab, "use");
        ticks(lab, 60);
        lab.key("forward", false);
        assertEquals(beside(door, false), lab.get("room"), "walked through");
        ticks(lab, 160);
        assertEquals(table("room_floor", door), (short) lab.get("ceiling_now[" + door + "]"), "closed again");
    }

    @Test
    void theKeyDoorWantsTheKey() {
        DoomLab lab = lab();
        calm(lab);
        int door = room(2);
        before(lab, beside(door, true), door, 40);
        ticks(lab, 4);
        press(lab, "use");
        ticks(lab, 30);
        assertEquals(table("room_floor", door), (short) lab.get("ceiling_now[" + door + "]"));
        lab.set("has_key", 1);
        press(lab, "use");
        ticks(lab, 30);
        assertEquals(table("room_ceiling", door), (short) lab.get("ceiling_now[" + door + "]"));
    }

    @Test
    void theLiftGoesDownAndTakesThePlayerUp() {
        DoomLab lab = lab();
        calm(lab);
        int lift = room(3), low = 0;
        for (int next : new int[]{beside(lift, false), beside(lift, true)}) {
            low = table("room_floor", next) < table("room_floor", lift) ? next : low;
        }
        before(lab, low, lift, 40);
        ticks(lab, 4);
        press(lab, "use");
        ticks(lab, 45);
        assertEquals(table("room_low", lift), lab.get("floor_now[" + lift + "]"));
        lab.key("forward", true);
        ticks(lab, 8);
        lab.key("forward", false);
        ticks(lab, 100);
        assertEquals(lift, lab.get("room"));
        assertEquals(table("room_floor", lift), lab.get("z"));
    }

    @Test
    void acidHurtsAndTheSecretCounts() {
        DoomLab lab = lab();
        calm(lab);
        int acid = room(4);
        place(lab, acid, middle(acid)[0], middle(acid)[1], 0);
        ticks(lab, 70);
        assertTrue(lab.get("health") <= 85 && lab.get("health") >= 70, "health " + lab.get("health"));
        int secret = room(5);
        place(lab, secret, middle(secret)[0], middle(secret)[1], 0);
        ticks(lab, 30);
        assertEquals(1, lab.get("secrets"));
    }

    @Test
    void theSwitchEndsTheLevelAndANewOneBegins() {
        DoomLab lab = lab();
        calm(lab);
        for (int room = 1; room < TABLES.get("room_first").length; room++) {
            for (int w = table("room_first", room); w <= table("room_last", room); w++) {
                if (table("wall_art", w) == 7) {
                    double nx = table("wall_nx", w) / 1024.0, ny = table("wall_ny", w) / 1024.0, half = table("wall_len", w) / 64.0;
                    place(lab, room, table("wall_x", w) / 2.0 - ny * half - nx * 30, table("wall_y", w) / 2.0 + nx * half - ny * 30,
                            (int) Math.round(Math.atan2(ny, nx) * 32768 / Math.PI));
                }
            }
        }
        ticks(lab, 4);
        press(lab, "use");
        assertEquals(3, lab.get("mode"));
        ticks(lab, 20);
        press(lab, "fire");
        assertEquals(1, lab.get("mode"));
        assertEquals(100, lab.get("health"));
    }

    /** Alone with one monster that the player looks at. */
    private static DoomLab duel(int kind, int units) {
        DoomLab lab = lab();
        int i = thing(kind), x = table("thing_x0", i) / 16, y = table("thing_y0", i) / 16, room = table("thing_room0", i);
        calm(lab);
        double[] m = middle(room);
        double far = Math.hypot(m[0] - x, m[1] - y), ux = (m[0] - x) / far, uy = (m[1] - y) / far;
        lab.set("t_kind[" + i + "]", kind);
        place(lab, room, x + ux * units, y + uy * units, (int) Math.round(Math.atan2(-uy, -ux) * 32768 / Math.PI));
        ticks(lab, 3);
        return lab;
    }

    @Test
    void monstersFightAndDie() {
        for (int kind = 1; kind <= 3; kind++) {
            DoomLab lab = duel(kind, 60);
            ticks(lab, 400);
            assertTrue((short) lab.get("health") < 100, "kind " + kind + " does nothing");
            lab = duel(kind, 60);
            lab.set("health", 30000, "bullets", 200);
            lab.key("fire", true);
            ticks(lab, 400);
            assertEquals(1, lab.get("kills"), "kind " + kind);
            int health = lab.get("health");
            ticks(lab, 60);
            assertEquals(health, lab.get("health"), "the dead do nothing");
        }
    }

    @Test
    void whoDiesMayTryAgain() {
        DoomLab lab = duel(3, 60);
        lab.set("health", 1);
        for (int i = 0; i < 400 && lab.get("mode") == 1; i++) {
            lab.tick();
        }
        assertEquals(2, lab.get("mode"));
        assertEquals(0, lab.get("health"));
        ticks(lab, 40);
        press(lab, "fire");
        assertEquals(1, lab.get("mode"));
        assertEquals(100, lab.get("health"));
        assertEquals(0, lab.get("kills"));
    }

    @Test
    void whatLiesAroundIsPickedUp() {
        for (int[] what : new int[][]{{11, 70}, {12, 8}, {13, 4}, {14, 100}, {15, 1}}) {
            DoomLab lab = lab();
            int i = thing(what[0]);
            calm(lab);
            lab.set("t_kind[" + i + "]", what[0]);
            place(lab, table("thing_room0", i), table("thing_x0", i) / 16.0, table("thing_y0", i) / 16.0, 0);
            ticks(lab, 8);
            assertEquals(0, lab.get("t_kind[" + i + "]"));
            assertEquals(what[1], lab.get(List.of("bullets", "shells", "shells", "armor", "has_key").get(what[0] - 11)));
        }
    }

    private static int table(String name, int at) {
        return TABLES.get(name)[at];
    }

    /** How deep a place is in a room, in units; below 0 it is outside. */
    private static double depth(int room, double x, double y) {
        double least = Double.MAX_VALUE;
        for (int w = table("room_first", room); w <= table("room_last", room); w++) {
            double dx = x - table("wall_x", w) / 2.0, dy = y - table("wall_y", w) / 2.0;
            least = Math.min(least, -(dx * table("wall_nx", w) + dy * table("wall_ny", w)) / 1024);
        }
        return least;
    }

    private static double[] middle(int room) {
        int first = table("room_first", room), count = table("room_last", room) - first + 1;
        double x = 0, y = 0;
        for (int w = first; w < first + count; w++) {
            x += table("wall_x", w) / 2.0 / count;
            y += table("wall_y", w) / 2.0 / count;
        }
        return new double[]{x, y};
    }

    /** Walks without a plan; the player stays in the level and no dot of the view stays empty. */
    @Test
    void nobodyLeavesTheLevel() {
        Random random = new Random(7);
        int rooms = TABLES.get("room_first").length, seen = 0, worst = 0, sum = 0;
        boolean[] visited = new boolean[rooms];
        for (int walk = 0; walk < 40; walk++) {
            DoomLab lab = lab();
            lab.picture();
            int room = 1 + random.nextInt(rooms - 1);
            if ((short) lab.get("ceiling_now[" + room + "]") - (short) lab.get("floor_now[" + room + "]") < 56) {
                continue;
            }
            place(lab, room, middle(room)[0], middle(room)[1], random.nextInt(65536));
            lab.picture();
            lab.picture();
            for (int i = 0; i < 40; i++) {
                lab.set("health", 100);
                for (String key : new String[]{"forward", "back", "left", "right", "fire", "use"}) {
                    lab.key(key, random.nextInt(key.equals("forward") ? 2 : 4) == 0);
                }
                lab.picture();
                String where = "walk " + walk + ", picture " + i + ", room " + lab.get("room") + " at " + (short) lab.get("x") / 16 + ", " + (short) lab.get("y") / 16
                        + ", angle " + lab.get("angle");
                assertTrue(depth(lab.get("room"), (short) lab.get("x") / 16.0, (short) lab.get("y") / 16.0) > -0.7, where);
                assertEquals(6720, lab.lastSeen, where);
                sum += lab.lastCommands;
                if (lab.lastCommands > worst) {
                    worst = lab.lastCommands;
                    System.out.println(worst + " " + where + " " + lab.lastBusy.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(12).toList());
                }
                visited[lab.get("room")] = true;
                seen++;
            }
        }
        System.out.println(seen + " pictures, average " + sum / seen + ", worst " + worst);
        assertTrue(worst < 80_000, "worst picture " + worst);
    }

    /** A step that ends exactly on the edge between two rooms must not hold the player there. */
    @Test
    void walksStraightFromTheStartIntoTheCourt() {
        for (int wait = 0; wait < 12; wait++) {
            DoomLab lab = lab();
            calm(lab);
            ticks(lab, wait);
            lab.key("forward", true);
            ticks(lab, 100);
            assertTrue(lab.get("x") > 480 * 16, "stuck at " + lab.get("x") / 16.0 + " after waiting " + wait);
        }
    }

    /** Whatever stands beside the player is not in the picture, however near it is. */
    @Test
    void whatStandsBesideThePlayerIsNotSeen() {
        int barrel = thing(20);
        for (int kind = 0; kind < 2; kind++) {
            for (int ahead = 6; ahead <= 30; ahead += 4) {
                for (int side = -100; side <= 100; side += 8) {
                    // half the picture shows as much as it is far away; the figure is 64 wide
                    if (Math.abs(side) - 34 < ahead) {
                        continue;
                    }
                    byte[][] seen = new byte[2][];
                    for (int there = 0; there < 2; there++) {
                        DoomLab lab = lab();
                        calm(lab);
                        place(lab, 8, 640, 240, 0);
                        if (there == 1) {
                            lab.set("t_kind[" + barrel + "]", 20, "t_x[" + barrel + "]", (640 + ahead) * 16, "t_y[" + barrel + "]", (240 + side) * 16,
                                    "t_room[" + barrel + "]", 8, "t_art[" + barrel + "]", kind == 0 ? 62 : 48, "t_state[" + barrel + "]", 0);
                        }
                        lab.picture();
                        lab.picture();
                        seen[there] = lab.chip.front().clone();
                    }
                    assertArrayEquals(seen[0], seen[1], "art " + kind + ", ahead " + ahead + ", side " + side);
                }
            }
        }
    }

    @Test
    void noShotgunBeforeItIsFound() {
        DoomLab lab = lab();
        calm(lab);
        lab.set("bullets", 0, "shells", 4, "weapon", 0);
        press(lab, "fire");
        ticks(lab, 10);
        assertEquals(0, lab.get("weapon"));
        assertEquals(4, lab.get("shells"));
    }

    /** Texts start two dots from the left and a letter is eight wide. */
    @Test
    void textsFitIntoThePicture() {
        int length = 0;
        for (int letter : TABLES.get("texts")) {
            length = letter == 0 ? 0 : length + 1;
            assertTrue(2 + length * 8 <= 160, "a text of more than " + (length - 1) + " letters");
        }
    }

    /** Somebody who only has the six keys gets from the first room to the switch at the end: through doors, over the lift, with the key. */
    @Test
    void theLevelCanBePlayedToItsEnd() {
        // the dice fall differently each time; a good shot has to win nearly always
        int won = 0;
        StringBuilder all = new StringBuilder();
        for (int game = 0; game < 10; game++) {
            DoomLab lab = lab();
            ticks(lab, game * 3);
            DoomBot bot = new DoomBot(lab, TABLES);
            all.append(bot.play(20 * 60 * 6)).append('\n');
            won += lab.get("mode") == 3 ? 1 : 0;
        }
        System.out.println(all);
        assertTrue(won >= 9, won + " of 10 won\n" + all);
    }

    /** The whole game on the board that goes into the world; build/doom/doom.txt is the file to open in the editor. */
    @Test
    void theBoardPlaysTheGame() throws IOException {
        Path file = Path.of("build/doom/doom.txt");
        Files.createDirectories(file.getParent());
        Files.writeString(file, DoomBoard.make(source, music).toText());
        Sim sim = board(file);
        run(sim, 30);
        DoomBoard.hold(sim, "fire", true);
        run(sim, 5);
        DoomBoard.hold(sim, "fire", false);
        run(sim, 30);
        int shown = sim.screenVersion();
        boolean loud = false;
        DoomBoard.hold(sim, "fire", true);
        for (int i = 0; i < 20; i++) {
            run(sim, 1);
            loud |= bus(sim, 0) > 0;
            assertTrue(bus(sim, 0) <= 25, "note " + bus(sim, 0));
            assertTrue(bus(sim, 1) < 16, "instrument " + bus(sim, 1));
        }
        assertTrue(loud, "a shot makes a sound");
        assertTrue(sim.screenVersion() > shown + 3, "pictures while shooting: " + (sim.screenVersion() - shown));
        DoomBoard.hold(sim, "fire", false);
        run(sim, 40);
        assertEquals(0, bus(sim, 0), "silence after the shot");
    }

    /** The song of Mini Doom runs by itself on five channels, a step for every tick, until the player is dead. */
    @Test
    void theBoardPlaysTheSong() throws IOException {
        Path file = Path.of("build/doom/doom-song.txt");
        Files.createDirectories(file.getParent());
        Files.writeString(file, DoomBoard.make(source, music).toText());
        Sim sim = board(file);
        StringBuilder heard = new StringBuilder();
        for (int i = 0; i < 700; i++) {
            run(sim, 1);
            if (bus(sim, 2) > 0) {
                heard.append((char) ('a' + bus(sim, 2) - 1));
            }
        }
        assertTrue(heard.toString().contains("aadaahaafaakaaihaadaahaafaakaampaadaahaafaakaaihaadaafaahaakaamk"), heard.toString());
        assertTrue(heard.toString().contains("ddgddkddiddnddlkffiffmffkffpffnm"), heard.toString());
        int[] most = new int[7];
        for (int i = 0; i < 128; i++) {
            run(sim, 1);
            for (int channel = 2; channel < 7; channel++) {
                most[channel] = Math.max(most[channel], bus(sim, channel));
            }
        }
        assertEquals(8, most[5], "kick");
        assertEquals(14, most[6], "snare");
    }

    @Test
    void theMusicStopsWhenThePlayerIsDead() {
        DoomLab lab = lab();
        ticks(lab, 4);
        assertEquals(0, lab.sounds.getLast() >> 15);
        lab.set("mode", 2);
        ticks(lab, 8);
        assertEquals(1, lab.sounds.getLast() >> 15);
    }

    /** A world can be left at any moment, also with half a picture painted. */
    @Test
    void goesOnWhereItWasSaved() throws IOException {
        Path file = Path.of("build/doom/doom-saved.txt");
        Files.createDirectories(file.getParent());
        Files.writeString(file, DoomBoard.make(source, music).toText());
        Sim one = board(file);
        run(one, 30);
        DoomBoard.hold(one, "fire", true);
        run(one, 5);
        DoomBoard.hold(one, "fire", false);
        DoomBoard.hold(one, "forward", true);
        run(one, 20);
        for (int part = 0; part < 4; part++) {
            run(one, 1);
            Sim two = board(file);
            assertTrue(two.load(one.save()), "loads");
            DoomBoard.hold(two, "forward", true);
            run(one, 25);
            run(two, 25);
            assertArrayEquals(picture(one), picture(two), "after a save at step " + part);
        }
    }

    private static Sim board(Path file) throws IOException {
        Netlist net = Compiler.compile(Design.fromText(Files.readString(file)), DesignSource.NONE);
        assertTrue(net.issues.isEmpty(), () -> net.issues.toString());
        return new Sim(net);
    }

    private static void run(Sim sim, int ticks) {
        for (int i = 0; i < ticks; i++) {
            sim.tick();
        }
    }

    private static int bus(Sim sim, int channel) {
        return sim.cells().stream().filter(c -> c.type().equals("bus_out") && c.part().param == channel).findFirst().orElseThrow().in(0);
    }

    private static byte[] picture(Sim sim) {
        return sim.cells().stream().filter(c -> c.type().equals("picture16")).findFirst().orElseThrow().memory();
    }
}
