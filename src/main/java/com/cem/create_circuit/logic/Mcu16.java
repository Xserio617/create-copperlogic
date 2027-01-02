package com.cem.create_circuit.logic;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Arrays;

final class Mcu16 extends Mcu {

    static final int MARK = 0xFF16;
    static final int MAX_STEPS = 8192, MAX_TABLES = 16000, ROOM = 65536, CALLS = 64;

    static final int FIX = 32, F_MUL = 0, F_DIV = 1, F_LESS = 2, F_SHR = 3;

    private final short[] mem = new short[ROOM];
    private byte[] program;
    private int[] code = new int[0];
    private short[] tables = new short[0];

    Mcu16(Mail mail, Course course) {
        super(mail, course, CALLS);
    }

    static boolean is(byte[] program) {
        return program.length >= 4 && ((program[0] & 255) << 8 | program[1] & 255) == MARK;
    }

    @Override
    void reset() {
        super.reset();
        if (mem != null) {
            Arrays.fill(mem, (short) 0);
        }
    }

    @Override
    void sanitize() {
        for (int i = 0; i <= PC; i++) {
            s[i] &= 0xFFFF;
        }
        s[SP] = Math.max(0, s[SP]);
        s[SLEEP] &= 0xFFFF;
        for (int i = STK; i < s.length; i++) {
            s[i] &= 0xFFFF;
        }
    }

    @Override
    int value(int address) {
        return mem[address & 0xFFFF] & 0xFFFF;
    }

    @Override
    void saveMemory(DataOutputStream out) throws IOException {
        int used = ROOM;
        while (used > 0 && mem[used - 1] == 0) {
            used--;
        }
        out.writeInt(used);
        for (int i = 0; i < used; i++) {
            out.writeShort(mem[i]);
        }
    }

    @Override
    void loadMemory(DataInputStream in) throws IOException {
        int used = in.readInt();
        if (used < 0 || used > ROOM) {
            throw new IOException("memory of " + used);
        }
        Arrays.fill(mem, (short) 0);
        for (int i = 0; i < used; i++) {
            mem[i] = in.readShort();
        }
    }

    private void read(byte[] rom) {
        program = rom;
        code = new int[0];
        tables = new short[0];
        if (!is(rom)) {
            return;
        }
        int steps = Math.min((rom[2] & 255) << 8 | rom[3] & 255, (rom.length - 4) / 4);
        code = new int[steps];
        for (int i = 0; i < steps; i++) {
            int at = 4 + i * 4;
            code[i] = rom[at] << 24 | (rom[at + 1] & 255) << 16 | (rom[at + 2] & 255) << 8 | rom[at + 3] & 255;
        }
        int from = 4 + steps * 4;
        tables = new short[(rom.length - from) / 2];
        for (int i = 0; i < tables.length; i++) {
            tables[i] = (short) (rom[from + i * 2] << 8 | rom[from + i * 2 + 1] & 255);
        }
    }

    @Override
    boolean readsKey(byte[] rom) {
        if (rom != program) {
            read(rom);
        }
        return s[PC] < code.length && code[s[PC]] >>> 24 == GETC;
    }

    @Override
    int run(byte[] rom, int budget, int in0, int in1) {
        if (rom != program) {
            read(rom);
        }
        return super.run(rom, budget, in0, in1);
    }

    @Override
    void step(byte[] rom, int in0, int in1) {
        int pc = s[PC];
        if (pc >= code.length) {
            s[FLAGS] |= 4;
            return;
        }
        int word = code[pc];
        s[PC] = pc + 1;
        int r = word >> 16 & 7, b = word & 0xFFFF;
        int flags = s[FLAGS];
        switch (word >>> 24) {
            case ALU -> alu(b >> 4 & 15, r, s[b & 7]);
            case LDI -> s[r] = b;
            case ADDI -> alu(A_ADD, r, b);
            case SUBI -> alu(A_SUB, r, b);
            case ANDI -> alu(A_AND, r, b);
            case ORI -> alu(A_OR, r, b);
            case XORI -> alu(A_XOR, r, b);
            case CMPI -> alu(A_CMP, r, b);
            case LD -> s[r] = mem[b] & 0xFFFF;
            case ST -> mem[b] = (short) s[r];
            case LDX -> s[r] = mem[s[b & 7]] & 0xFFFF;
            case STX -> mem[s[b & 7]] = (short) s[r];
            case LPM -> {
                int i = s[b & 7];
                s[r] = i < tables.length ? tables[i] & 0xFFFF : 0;
            }
            case JMP -> s[PC] = b;
            case JZ -> jump((flags & 1) != 0, b);
            case JNZ -> jump((flags & 1) == 0, b);
            case JC -> jump((flags & 2) != 0, b);
            case JNC -> jump((flags & 2) == 0, b);
            case FIX -> fixed(b >> 4, r, (short) s[r], (short) s[b & 7]);
            default -> other(word >>> 24, r, b, b, in0, in1);
        }
    }

    private void fixed(int f, int r, short a, short b) {
        switch (f) {
            case F_MUL -> set(r, a * b >> 8, false);
            case F_DIV -> set(r, b != 0 ? (a << 8) / b : a < 0 ? 0x8000 : 0x7FFF, false);
            case F_LESS -> set(r, a < b ? 1 : 0, false);
            case F_SHR -> set(r, a >> Math.min(b & 0xFFFF, 15), false);
            default -> s[FLAGS] |= 4;
        }
    }

    @Override
    int most() {
        return 0xFFFF;
    }
}
