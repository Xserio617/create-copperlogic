package com.cem.create_circuit.logic;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What a picture of the room costs. The numbers also go to build/doom/speed.txt. */
final class SpeedTest {

    /** Two ticks of the processor; a real level needs more than one room, so there has to be something left. */
    private static final int MOST_COMMANDS = 40_000;

    @Test
    void theRoomLeavesTimeForAGame() throws Exception {
        long commands = 0, dots = 0;
        int worst = 0, worstDots = 0, n = 0;
        for (int[] place : RoomTest.PLACES) {
            for (int angle = 0; angle < 65536; angle += 2048) {
                RoomTest.Frame f = new RoomTest.Frame(RoomTest.at(place[0], place[1], angle), 2);
                commands += f.commands;
                dots += f.dots;
                worst = Math.max(worst, f.commands);
                worstDots = Math.max(worstDots, f.dots);
                n++;
            }
        }
        RoomTest.Game g = new RoomTest.Game();
        DoomBoard.hold(g.sim, "right", true);
        g.ticks(200);
        int pictures = 0, longest = 0, since = 0, ticks = 2000;
        long[] times = new long[ticks];
        for (int i = 0; i < ticks; i++) {
            int before = g.sim.screenVersion();
            long start = System.nanoTime();
            g.ticks(1);
            times[i] = System.nanoTime() - start;
            since++;
            if (g.sim.screenVersion() != before) {
                pictures += g.sim.screenVersion() - before;
                longest = Math.max(longest, since);
                since = 0;
            }
        }
        Arrays.sort(times);
        String text = String.format(Locale.ROOT, """
                commands per picture: %d on average, %d at most
                dots per picture: %d on average, %d at most
                pictures per second at 20 ticks: %.1f, at most %d ticks between two
                time of a tick in microseconds: %d in the middle, %d in 99 of 100
                """, commands / n, worst, dots / n, worstDots, pictures * 20.0 / ticks, longest, times[ticks / 2] / 1000, times[ticks * 99 / 100] / 1000);
        new File("build/doom").mkdirs();
        Files.writeString(Path.of("build/doom/speed.txt"), text);
        System.out.println(text);
        assertTrue(worst <= MOST_COMMANDS, text);
    }

    /** The file to open in the editor draws the same picture as the board it was made from. */
    @Test
    void theBoardGoesIntoAFileAndBack() throws Exception {
        Path file = Path.of("build/doom/doom-room.txt");
        Files.createDirectories(file.getParent());
        Design board = DoomBoard.make(DoomBoard.program("room"));
        Files.writeString(file, board.toText());
        Design again = Design.fromText(Files.readString(file));
        byte[][] seen = new byte[2][];
        for (int i = 0; i < 2; i++) {
            Netlist net = Compiler.compile(i == 0 ? board : again, DesignSource.NONE);
            assertTrue(net.issues.isEmpty(), () -> net.issues.toString());
            Sim sim = new Sim(net);
            DoomBoard.hold(sim, "right", true);
            for (int t = 0; t < 30; t++) {
                sim.tick();
            }
            seen[i] = sim.cells().stream().filter(c -> c.type().equals("picture16")).findFirst().orElseThrow().memory();
        }
        assertArrayEquals(seen[0], seen[1]);
        assertTrue(PictureChip.tone(seen[1], 80, 80) > 0);
    }
}
