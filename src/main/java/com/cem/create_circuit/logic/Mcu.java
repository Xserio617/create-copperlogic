package com.cem.create_circuit.logic;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Arrays;

public class Mcu {

    public static final int SYS = 0, ALU = 1, LDI = 2, ADDI = 3, SUBI = 4, ANDI = 5, ORI = 6, XORI = 7, CMPI = 8,
            LD = 9, ST = 10, LDX = 11, STX = 12, LPM = 13, IN = 14, OUT = 15, WAIT = 16, JMP = 17, JZ = 18, JNZ = 19,
            JC = 20, JNC = 21, CALL = 22,
            PWRV = 23, PWRL = 24, PWRO = 25, PACT = 26, PUTC = 27, GETC = 28,
            NET = 29, NAV = 30, TGT = 31;

    public static final int N_SEND = 0, N_TAKE = 1, N_WAITING = 2;
    public static final int S_NOP = 0, S_HLT = 1, S_RET = 2, S_SHL = 3, S_SHR = 4, S_NOT = 5, S_RND = 6;
    public static final int A_MOV = 0, A_ADD = 1, A_ADC = 2, A_SUB = 3, A_AND = 4, A_OR = 5, A_XOR = 6, A_CMP = 7,
            A_MUL = 8, A_DIV = 9, A_MOD = 10;

    public static final int DATA = 0xF00;
    static final int STACK = 16;

    static final int PC = 8, SP = 9, FLAGS = 10, SLEEP = 11;
    static final int SEED = 12, STK = 13;

    final int[] s;
    private final byte[] ram = new byte[256];

    private final int calls;

    int outPort = -1;
    int outValue;

    int pwrVolts;
    int pwrLevel;
    int pwrWatts;

    int powerAction = -1;
    private final Mail mail;
    private final Course course;

    Mcu(Mail mail, Course course) {
        this(mail, course, STACK);
    }

    Mcu(Mail mail, Course course, int calls) {
        this.calls = calls;
        s = new int[STK + calls];
        this.mail = mail;
        this.course = course;
        reset();
    }

    void reset() {
        Arrays.fill(s, 0);
        Arrays.fill(ram, (byte) 0);
        s[SEED] = 0x5EED;
    }

    void sanitize() {
        for (int i = 0; i < 8; i++) {
            s[i] &= 255;
        }
        s[PC] &= 2047;
        s[SP] = Math.max(0, s[SP]);
        s[SLEEP] &= 255;
        for (int i = STK; i < s.length; i++) {
            s[i] &= 2047;
        }
    }

    int value(int address) {
        return ram[address & 255] & 255;
    }

    int most() {
        return 255;
    }

    void saveMemory(DataOutputStream out) throws IOException {
        out.write(ram);
    }

    void loadMemory(DataInputStream in) throws IOException {
        in.readFully(ram);
    }

    boolean readsKey(byte[] program) {
        int pc = s[PC];
        return pc * 2 < program.length && (program[pc * 2] & 255) >> 3 == GETC;
    }

    void tick() {
        if (s[SLEEP] > 0) {
            s[SLEEP]--;
        }
    }

    int run(byte[] rom, int budget, int in0, int in1) {
        outPort = -1;
        powerAction = -1;
        while (budget > 0 && s[SLEEP] == 0 && (s[FLAGS] & 4) == 0 && outPort < 0) {
            budget--;
            step(rom, in0, in1);
        }
        return s[SLEEP] != 0 || (s[FLAGS] & 4) != 0 ? 0 : budget;
    }

    void step(byte[] rom, int in0, int in1) {
        int pc = s[PC];
        boolean inside = pc * 2 + 1 < rom.length;
        int a = inside ? rom[pc * 2] & 255 : 0;
        int b = inside ? rom[pc * 2 + 1] & 255 : S_HLT;
        s[PC] = pc + 1 & 2047;
        int r = a & 7;
        int target = r << 8 | b;
        boolean z = (s[FLAGS] & 1) != 0;
        boolean c = (s[FLAGS] & 2) != 0;
        switch (a >> 3) {
            case ALU -> alu(b >> 4, r, s[b & 7]);
            case LDI -> s[r] = b;
            case ADDI -> alu(A_ADD, r, b);
            case SUBI -> alu(A_SUB, r, b);
            case ANDI -> alu(A_AND, r, b);
            case ORI -> alu(A_OR, r, b);
            case XORI -> alu(A_XOR, r, b);
            case CMPI -> alu(A_CMP, r, b);
            case LD -> s[r] = ram[b] & 255;
            case ST -> ram[b] = (byte) s[r];
            case LDX -> s[r] = ram[s[b & 7]] & 255;
            case STX -> ram[s[b & 7]] = (byte) s[r];
            case LPM -> {
                int i = DATA + s[b & 7];
                s[r] = i < rom.length ? rom[i] & 255 : 0;
            }
            case JMP -> s[PC] = target;
            case JZ -> jump(z, target);
            case JNZ -> jump(!z, target);
            case JC -> jump(c, target);
            case JNC -> jump(!c, target);
            default -> other(a >> 3, r, b, target, in0, in1);
        }
    }

    final void other(int op, int r, int b, int target, int in0, int in1) {
        switch (op) {
            case SYS -> sys(r, b);
            case IN -> s[r] = b == 0 ? in0 : in1;
            case OUT -> {
                outPort = b % 3;
                outValue = s[r];
            }
            case WAIT -> s[SLEEP] = Math.max(1, b);
            case CALL -> {
                s[STK + (s[SP] & calls - 1)] = s[PC];
                s[SP]++;
                s[PC] = target;
            }
            case PWRV -> set(r, pwrVolts, false);
            case PWRL -> set(r, pwrLevel, false);
            case PWRO -> set(r, pwrWatts, false);
            case PACT -> powerAction = s[r] & 255;
            case PUTC -> {
                outPort = 2;
                outValue = s[r] & 255;
            }
            case GETC -> set(r, in0, false);
            case NET -> {
                switch (b >> 4) {
                    case N_SEND -> mail.send(new Mail.Packet(b & 15, s[r], null));
                    case N_TAKE -> set(r, Math.max(0, mail.take(b & 15)), false);
                    default -> set(r, mail.waiting(b & 15), false);
                }
            }
            case NAV -> set(r, course.read(b % Course.READINGS), false);
            case TGT -> course.set(b, s[r]);
            default -> s[FLAGS] |= 4;
        }
    }

    final void jump(boolean take, int target) {
        if (take) {
            s[PC] = target;
        }
    }

    private void sys(int r, int f) {
        switch (f) {
            case S_HLT -> s[FLAGS] |= 4;
            case S_RET -> {
                if (s[SP] == 0) {
                    s[FLAGS] |= 4;
                } else {
                    s[SP]--;
                    s[PC] = s[STK + (s[SP] & calls - 1)];
                }
            }
            case S_SHL -> set(r, s[r] << 1, s[r] > most() >> 1);
            case S_SHR -> set(r, s[r] >> 1, (s[r] & 1) != 0);
            case S_NOT -> set(r, ~s[r], false);
            case S_RND -> {
                int x = s[SEED];
                x ^= x << 13;
                x ^= x >>> 17;
                x ^= x << 5;
                s[SEED] = x;
                s[r] = x >>> 24;
            }
            default -> {
            }
        }
    }

    final void alu(int f, int r, int v) {
        int a = s[r], most = most();
        int carry = s[FLAGS] >> 1 & 1;
        switch (f) {
            case A_MOV -> s[r] = v;
            case A_ADD -> set(r, a + v, a + v > most);
            case A_ADC -> set(r, a + v + carry, a + v + carry > most);
            case A_SUB -> set(r, a - v, a < v);
            case A_AND -> set(r, a & v, false);
            case A_OR -> set(r, a | v, false);
            case A_XOR -> set(r, a ^ v, false);
            case A_CMP -> {
                set(r, a - v, a < v);
                s[r] = a;
            }
            case A_MUL -> set(r, a * v, a * (long) v > most);
            case A_DIV -> set(r, v == 0 ? most : a / v, v == 0);
            case A_MOD -> set(r, v == 0 ? a : a % v, v == 0);
            default -> {
            }
        }
    }

    final void set(int r, int value, boolean carry) {
        s[r] = value & most();
        s[FLAGS] = s[FLAGS] & ~3 | (s[r] == 0 ? 1 : 0) | (carry ? 2 : 0);
    }
}
