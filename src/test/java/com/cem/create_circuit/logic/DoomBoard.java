package com.cem.create_circuit.logic;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * The board a game runs on: six keys of a Linked Controller, a clock, the 16-bit processor and the picture chip.
 *
 * <p>IN0 has one bit for each key, in the order of {@link #KEYS}, and in {@link #CLOCK} the clock, which changes every tick.
 * OUT1 is for a speaker: the note on bus channel 0, its instrument on channel 1; its highest bit stops the music.
 * The music comes from five ROMs that the clock steps through, on channels 2 to 6.
 * IN1 counts how often it rose, so {@code IN1 * 2 + 1 - clock} is the time in ticks.
 */
final class DoomBoard {

    static final List<String> KEYS = List.of("forward", "back", "left", "right", "fire", "use");
    static final int CLOCK = 6;
    /** What the six buttons of the Linked Controller have to be set to. */
    private static final List<String> COLOURS = List.of("lime", "green", "yellow", "orange", "red", "blue");

    private DoomBoard() {
    }

    static String program(String name) {
        try (InputStream in = DoomBoard.class.getResourceAsStream("/doom/" + name + ".wrench")) {
            if (in == null) {
                throw new IllegalStateException("no program " + name);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static final List<String> VOICES = List.of("melody", "fifth", "bass", "kick", "snare");
    private static final int STEPS = 1024;

    static Design make(String program) {
        return make(program, new byte[VOICES.size() * STEPS]);
    }

    /** @param music five voices of 1024 steps, one after the other; a step is a tick */
    static Design make(String program, byte[] music) {
        Draft d = new Draft("Game", 2, DesignSource.NONE);
        Part keys = d.add("merge8", 20, 10);
        for (int i = 0; i < KEYS.size(); i++) {
            String dye = "minecraft:" + COLOURS.get(i) + "_dye";
            Part key = d.add("link_in", 2, 1 + i * 5).text(dye + "|" + dye).label(KEYS.get(i));
            d.wire(key, "Y", keys, "" + i);
        }
        Part clock = d.add("clock", 10, 31).param(1), time = d.add("counter16", 20, 26);
        d.wire(clock, "CLK", time, "CLK").wire(clock, "CLK", keys, "" + CLOCK);
        Part mcu = d.add("mcu16", 30, 6), chip = d.add("picture16", 46, 6).label("doom");
        mcu.param = Sim.MAX_INSTRUCTIONS_16;
        Examples.wrench(mcu, program);
        d.wire(keys, "D", mcu, "IN0").wire(time, "Q", mcu, "IN1");
        Part halves = d.add("split16", 30, 28), note = d.add("bus_out", 40, 27).param(0), instrument = d.add("bus_out", 40, 33).param(1);
        d.wire(mcu, "OUT1", halves, "D").wire(halves, "LO", note, "A");
        Part high = d.add("split8", 60, 2), low = d.add("merge8", 72, 2);
        d.tag(halves, "HI", "hi").tag(high, "D", "hi").tag(instrument, "A", "ins").tag(low, "D", "ins").tag(high, "7", "quiet");
        for (int i = 0; i < 4; i++) {
            d.wire(high, "" + i, low, "" + i);
        }
        music(d, music);
        d.wire(mcu, "OUT0", chip, "D").wire(mcu, "OUT2", chip, "REG").wire(mcu, "STB", chip, "WR");
        return d.design;
    }

    /** A clock of its own, so that the song does not wait for the game. */
    private static void music(Draft d, byte[] music) {
        Part clock = d.add("clock", 18, 39).param(1), time = d.add("counter16", 32, 35);
        d.tag(clock, "CLK", "beat").tag(time, "CLK", "beat");
        Part halves = d.add("split16", 8, 47), first = d.add("split8", 24, 47), step = d.add("merge8", 38, 47), page = d.add("merge4", 54, 54);
        d.tag(time, "Q", "time").tag(halves, "D", "time").tag(halves, "LO", "t0").tag(halves, "HI", "t1").tag(first, "D", "t0");
        Part upper = d.add("nibbles", 8, 54), second = d.add("split4", 54, 44);
        d.tag(upper, "D", "t1").tag(upper, "LO", "t2").tag(second, "D", "t2").tag(step, "0", "beat").tag(step, "D", "step").tag(page, "D", "page");
        for (int i = 0; i < 7; i++) {
            d.wire(first, "" + i, step, "" + (i + 1));
        }
        d.tag(first, "7", "p0").tag(page, "0", "p0").tag(second, "0", "p1").tag(page, "1", "p1").tag(page, "2", "quiet");
        for (int v = 0; v < VOICES.size(); v++) {
            byte[] notes = new byte[4096]; // behind the four pages of the song there is silence
            System.arraycopy(music, v * STEPS, notes, 0, STEPS);
            Part rom = d.add("rom", 66, 18 + v * 9).label(VOICES.get(v)), out = d.add("bus_out", 82, 18 + v * 9).param(2 + v).label(VOICES.get(v));
            rom.data(notes);
            d.tag(rom, "A", "step").tag(rom, "PG", "page").wire(rom, "Q", out, "A");
        }
    }

    /** A key of a running board, as the Linked Controller holds it. */
    static void hold(Sim sim, String key, boolean down) {
        Sim.Cell c = sim.cells().stream().filter(x -> x.part().label.equals(key)).findFirst().orElseThrow();
        c.drive(0, down ? 1 : 0);
        c.drive(1, down ? 15 : 0);
        sim.settle();
    }
}
