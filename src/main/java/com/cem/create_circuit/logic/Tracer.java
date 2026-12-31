package com.cem.create_circuit.logic;

import com.cem.create_circuit.logic.wrench.Wrench;

import java.util.Arrays;
import java.util.List;

/** Runs a Wrench program away from any circuit, one source line at a time, so its values can be watched. */
public final class Tracer {

    /** A line that keeps the processor busy for longer than this is left where it is. */
    private static final int LONGEST_LINE = 20_000;

    private final Wrench.Result program;
    private final Mcu mcu = new Mcu(new Mail(), new Course());
    private final byte[] screen = new byte[Sim.COLS * Sim.ROWS];
    private final int[] inputs = new int[2];
    private final int[] outputs = new int[3];
    private int cursor;
    private int key;
    private long ticks;

    public Tracer(Wrench.Result program) {
        this.program = program;
        toLine();
    }

    /** Runs the first values of the libraries, so that the first line of the program is next. */
    private void toLine() {
        while (line() == 0 && !halted() && mcu.s[Mcu.PC] < program.lines().length) {
            step();
        }
    }

    public void reset() {
        mcu.reset();
        Arrays.fill(screen, (byte) 0);
        Arrays.fill(outputs, 0);
        cursor = 0;
        key = 0;
        ticks = 0;
        toLine();
    }

    public void input(int port, int value) {
        inputs[port] = value & 255;
    }

    public int input(int port) {
        return inputs[port];
    }

    /** Holds a key down until the program has read it. */
    public void press(char c) {
        key = c & 255;
    }

    /** The source line that runs next, or 0 when the program is over. */
    public int line() {
        int pc = mcu.s[Mcu.PC];
        return halted() || pc >= program.lines().length ? 0 : program.lines()[pc];
    }

    public boolean halted() {
        return (mcu.s[Mcu.FLAGS] & 4) != 0;
    }

    /** Finishes the current line, with any waiting it does. */
    public void next() {
        int from = line();
        for (int i = 0; i < LONGEST_LINE && !halted(); i++) {
            step();
            while (asleep()) {
                mcu.tick();
                ticks++;
            }
            if (line() != from && line() != 0) {
                return;
            }
        }
    }

    /** One game tick at the given speed. */
    public void tick(int instructions) {
        ticks++;
        mcu.tick();
        for (int i = 0; i < instructions && !halted() && !asleep(); i++) {
            step();
        }
    }

    private boolean asleep() {
        return mcu.s[Mcu.SLEEP] > 0;
    }

    private void step() {
        int pc = mcu.s[Mcu.PC];
        boolean readsKey = pc * 2 < program.code().length && (program.code()[pc * 2] & 255) >> 3 == Mcu.GETC;
        mcu.run(program.code(), 1, key != 0 ? key : inputs[0], key != 0 ? 1 : inputs[1]);
        if (readsKey) {
            key = 0;
        }
        if (mcu.outPort >= 0) {
            outputs[mcu.outPort] = mcu.outValue;
            if (mcu.outPort == 2) {
                cursor = Sim.print(screen, cursor, mcu.outValue);
            }
        }
    }

    public long ticks() {
        return ticks;
    }

    public int output(int port) {
        return outputs[port];
    }

    /** Value of a name, or of one place in a list. */
    public int value(Wrench.Slot slot, int place) {
        int low = mcu.ram[slot.address() + place] & 255;
        return slot.big() ? (mcu.ram[slot.address() + 1] & 255) << 8 | low : low;
    }

    public List<String> text() {
        return Sim.lines(screen);
    }
}
