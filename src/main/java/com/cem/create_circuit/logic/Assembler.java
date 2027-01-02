package com.cem.create_circuit.logic;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class Assembler {

    public record Result(byte[] code, int errorLine, String error) {
        public boolean ok() {
            return error == null;
        }
    }

    private static final class Problem extends RuntimeException {
        Problem(String message) {
            super(message, null, false, false);
        }
    }

    private record Line(int number, String op, String[] args) {
    }

    private static final Map<String, Integer> JUMPS = Map.of("jmp", Mcu.JMP, "jz", Mcu.JZ, "jnz", Mcu.JNZ,
            "je", Mcu.JZ, "jne", Mcu.JNZ, "jc", Mcu.JC, "jnc", Mcu.JNC, "jb", Mcu.JC, "jae", Mcu.JNC, "call", Mcu.CALL);
    private static final List<String> ALU = List.of("mov", "add", "adc", "sub", "and", "or", "xor", "cmp", "mul", "div", "mod");

    public static final List<String> FIXED = List.of("fmul", "fdiv", "sless", "sshr");
    private static final Map<String, Integer> IMMEDIATE = Map.of("mov", Mcu.LDI, "add", Mcu.ADDI, "sub", Mcu.SUBI,
            "and", Mcu.ANDI, "or", Mcu.ORI, "xor", Mcu.XORI, "cmp", Mcu.CMPI);
    private static final Map<String, Integer> SYSTEM = Map.of("nop", Mcu.S_NOP, "hlt", Mcu.S_HLT, "ret", Mcu.S_RET,
            "shl", Mcu.S_SHL, "shr", Mcu.S_SHR, "not", Mcu.S_NOT, "rnd", Mcu.S_RND);

    private final Map<String, Integer> names = new HashMap<>();
    private final ByteArrayOutputStream data = new ByteArrayOutputStream();
    private int line;

    private final boolean wide;

    private Assembler(boolean wide) {
        this.wide = wide;
    }

    public static Result assemble(String source) {
        return assemble(source, false);
    }

    public static Result assemble(String source, boolean wide) {
        Assembler asm = new Assembler(wide);
        try {
            return new Result(asm.run(source), 0, null);
        } catch (Problem e) {
            return new Result(Part.NO_DATA, asm.line, e.getMessage());
        }
    }

    public static Result words(String source) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        String[] lines = source.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            for (String t : tokens(stripComment(lines[i]))) {
                try {
                    if (t.startsWith("\"")) {
                        for (byte b : text(t)) {
                            out.write(0);
                            out.write(b);
                        }
                    } else if (t.startsWith("+") || t.length() > 4 && t.length() % 4 != 0) {
                        throw new NumberFormatException(t);
                    } else {
                        for (int k = 0; k < t.length(); k += 4) {
                            int v = Integer.parseUnsignedInt(t.substring(k, Math.min(t.length(), k + 4)), 16);
                            out.write(v >> 8);
                            out.write(v);
                        }
                    }
                } catch (NumberFormatException | Problem e) {
                    return new Result(Part.NO_DATA, i + 1, "number:" + t);
                }
                if (out.size() > Design.MAX_DATA) {
                    return new Result(Part.NO_DATA, i + 1, "full:");
                }
            }
        }
        return new Result(out.toByteArray(), 0, null);
    }

    public static Result hex(String source) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        String[] lines = source.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            for (String t : tokens(stripComment(lines[i]))) {
                try {
                    if (t.startsWith("\"")) {
                        out.writeBytes(text(t));
                    } else if (t.startsWith("+")) {
                        throw new NumberFormatException(t);
                    } else if (t.length() % 2 == 0) {
                        for (int k = 0; k < t.length(); k += 2) {
                            out.write(Integer.parseUnsignedInt(t.substring(k, k + 2), 16));
                        }
                    } else {
                        out.write(Integer.parseUnsignedInt(t, 16));
                    }
                } catch (NumberFormatException | Problem e) {
                    return new Result(Part.NO_DATA, i + 1, "number:" + t);
                }
                if (out.size() > 4096) {
                    return new Result(Part.NO_DATA, i + 1, "full:");
                }
            }
        }
        return new Result(out.toByteArray(), 0, null);
    }

    private byte[] run(String source) {
        List<Line> lines = new ArrayList<>();
        String[] raw = source.split("\n", -1);
        for (int i = 0; i < raw.length; i++) {
            line = i + 1;
            String s = stripComment(raw[i]).strip();
            int colon = s.indexOf(':');
            if (colon > 0 && s.substring(0, colon).matches("[A-Za-z_][A-Za-z0-9_]*")) {
                String label = s.substring(0, colon).toLowerCase(Locale.ROOT);
                s = s.substring(colon + 1).strip();
                boolean isData = s.toLowerCase(Locale.ROOT).startsWith(".data");
                if (names.put(label, isData ? data.size() / (wide ? 2 : 1) : lines.size()) != null) {
                    throw new Problem("twice:" + label);
                }
            }
            if (s.isEmpty()) {
                continue;
            }
            int space = 0;
            while (space < s.length() && !Character.isWhitespace(s.charAt(space))) {
                space++;
            }
            String op = s.substring(0, space).toLowerCase(Locale.ROOT);
            String[] args = tokens(s.substring(space));
            switch (op) {
                case ".const" -> {
                    need(args, 2);
                    String name = args[0].toLowerCase(Locale.ROOT);
                    if (names.put(name, number(args[1])) != null) {
                        throw new Problem("twice:" + name);
                    }
                }
                case ".data" -> {
                    for (String a : args) {
                        if (a.startsWith("\"")) {
                            for (byte b : text(a)) {
                                value(b & 255);
                            }
                        } else {
                            value(number(a));
                        }
                    }
                    if (data.size() > (wide ? Mcu16.MAX_TABLES * 2 : 256)) {
                        throw new Problem("full:");
                    }
                }
                default -> lines.add(new Line(i + 1, op, args));
            }
        }
        if (wide) {
            return program(lines);
        }
        if (lines.size() * 2 > (data.size() > 0 ? Mcu.DATA : 4096)) {
            throw new Problem("full:");
        }
        byte[] rom = new byte[data.size() > 0 ? Mcu.DATA + data.size() : lines.size() * 2];
        for (int i = 0; i < lines.size(); i++) {
            Line l = lines.get(i);
            line = l.number;
            int word = encode(l.op, l.args);
            rom[i * 2] = (byte) (word >> 8);
            rom[i * 2 + 1] = (byte) word;
        }
        System.arraycopy(data.toByteArray(), 0, rom, rom.length - data.size(), data.size());
        return rom;
    }

    private void value(int v) {
        if (wide) {
            data.write(v >> 8);
        }
        data.write(v);
    }

    private byte[] program(List<Line> lines) {
        if (lines.size() > Mcu16.MAX_STEPS) {
            throw new Problem("full:");
        }
        ByteArrayOutputStream rom = new ByteArrayOutputStream();
        rom.write(Mcu16.MARK >> 8);
        rom.write(Mcu16.MARK);
        rom.write(lines.size() >> 8);
        rom.write(lines.size());
        for (Line l : lines) {
            line = l.number;
            int word = encode(l.op, l.args);
            for (int shift = 24; shift >= 0; shift -= 8) {
                rom.write(word >> shift);
            }
        }
        rom.writeBytes(data.toByteArray());
        return rom.toByteArray();
    }

    private int encode(String op, String[] a) {
        Integer jump = JUMPS.get(op);
        if (jump != null) {
            need(a, 1);
            Integer label = names.get(a[0].toLowerCase(Locale.ROOT));
            int to = label != null ? label : number(a[0]);
            return wide ? word(jump, 0, to) : jump << 11 | to & 2047;
        }
        Integer sys = SYSTEM.get(op);
        if (sys != null) {
            boolean register = sys >= Mcu.S_SHL;
            need(a, register ? 1 : 0);
            return word(Mcu.SYS, register ? reg(a[0]) : 0, sys);
        }
        int alu = ALU.indexOf(op);
        if (alu >= 0) {
            need(a, 2);
            int r = reg(a[0]);
            if (isReg(a[1])) {
                return word(Mcu.ALU, r, alu << 4 | reg(a[1]));
            }
            Integer imm = IMMEDIATE.get(op);
            if (imm == null) {
                throw new Problem("register:" + a[1]);
            }
            return word(imm, r, number(a[1]));
        }
        if (wide && FIXED.contains(op)) {
            need(a, 2);
            return word(Mcu16.FIX, reg(a[0]), FIXED.indexOf(op) << 4 | reg(a[1]));
        }
        switch (op) {
            case "inc", "dec" -> {
                need(a, 1);
                return word(op.equals("inc") ? Mcu.ADDI : Mcu.SUBI, reg(a[0]), 1);
            }
            case "ld", "st" -> {
                need(a, 2);
                boolean load = op.equals("ld");
                int r = reg(a[load ? 0 : 1]);
                String address = unbracket(a[load ? 1 : 0]);
                return isReg(address) ? word(load ? Mcu.LDX : Mcu.STX, r, reg(address))
                        : word(load ? Mcu.LD : Mcu.ST, r, number(address));
            }
            case "lpm" -> {
                need(a, 2);
                return word(Mcu.LPM, reg(a[0]), reg(unbracket(a[1])));
            }
            case "in" -> {
                need(a, 2);
                return word(Mcu.IN, reg(a[0]), port(a[1], 2));
            }
            case "out" -> {
                need(a, 2);
                return word(Mcu.OUT, reg(a[1]), port(a[0], 3));
            }
            case "wait" -> {
                need(a, 1);
                return word(Mcu.WAIT, 0, number(a[0]));
            }
            case "pwrv" -> {
                need(a, 1);
                return word(Mcu.PWRV, reg(a[0]), 0);
            }
            case "pwrl" -> {
                need(a, 1);
                return word(Mcu.PWRL, reg(a[0]), 0);
            }
            case "pwro" -> {
                need(a, 1);
                return word(Mcu.PWRO, reg(a[0]), 0);
            }
            case "pact" -> {
                need(a, 1);
                return word(Mcu.PACT, reg(a[0]), 0);
            }
            case "putc" -> {
                need(a, 1);
                return word(Mcu.PUTC, reg(a[0]), 0);
            }
            case "getc" -> {
                need(a, 1);
                return word(Mcu.GETC, reg(a[0]), 0);
            }
            case "send" -> {
                need(a, 2);
                return word(Mcu.NET, reg(a[1]), Mcu.N_SEND << 4 | port(a[0], Mail.CHANNELS));
            }
            case "recv", "mail" -> {
                need(a, 2);
                return word(Mcu.NET, reg(a[0]), (op.equals("recv") ? Mcu.N_TAKE : Mcu.N_WAITING) << 4 | port(a[1], Mail.CHANNELS));
            }
            case "nav" -> {
                need(a, 2);
                return word(Mcu.NAV, reg(a[0]), port(a[1], Course.READINGS));
            }
            case "goal" -> {
                need(a, 2);
                return word(Mcu.TGT, reg(a[1]), port(a[0], 6));
            }
            default -> throw new Problem("op:" + op);
        }
    }

    private static String unbracket(String s) {
        return s.replace("[", "").replace("]", "");
    }

    private int word(int op, int r, int b) {
        return wide ? op << 24 | r << 16 | b & 0xFFFF : op << 11 | r << 8 | b & 255;
    }

    private int port(String s, int ports) {
        int n = number(s);
        if (n < 0 || n >= ports) {
            throw new Problem("port:" + s);
        }
        return n;
    }

    private static boolean isReg(String s) {
        return s.matches("[rR][0-7]");
    }

    private static int reg(String s) {
        if (!isReg(s)) {
            throw new Problem("register:" + s);
        }
        return s.charAt(1) - '0';
    }

    private int number(String s) {
        String t = s.toLowerCase(Locale.ROOT);
        Integer named = names.get(t);
        if (named != null) {
            if (named > (wide ? 65535 : 255)) {
                throw new Problem(range(s));
            }
            return named;
        }
        if (s.length() == 3 && s.charAt(0) == '\'' && s.charAt(2) == '\'') {
            return s.charAt(1) & 255;
        }
        int v;
        try {
            v = t.startsWith("0x") ? Integer.parseInt(t.substring(2), 16)
                    : t.startsWith("0b") ? Integer.parseInt(t.substring(2), 2) : Integer.parseInt(t);
        } catch (NumberFormatException e) {
            throw new Problem("name:" + s);
        }
        if (wide ? v < -32768 || v > 65535 : v < -128 || v > 255) {
            throw new Problem(range(s));
        }
        return v;
    }

    private String range(String s) {
        return (wide ? "range_wide:" : "range:") + s;
    }

    private static void need(String[] args, int n) {
        if (args.length != n) {
            throw new Problem("args:" + n);
        }
    }

    private static byte[] text(String quoted) {
        if (quoted.length() < 2 || !quoted.endsWith("\"")) {
            throw new Problem("quote:");
        }
        return quoted.substring(1, quoted.length() - 1).getBytes(StandardCharsets.ISO_8859_1);
    }

    private static String stripComment(String line) {
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                quoted = !quoted;
            } else if (c == ';' && !quoted && !(i > 0 && line.charAt(i - 1) == '\'')) {
                return line.substring(0, i);
            }
        }
        return line;
    }

    private static String[] tokens(String s) {
        List<String> out = new ArrayList<>();
        StringBuilder b = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (!quoted && c == '\'' && i + 2 < s.length() && s.charAt(i + 2) == '\'') {
                b.append(s, i, i + 3);
                i += 2;
                continue;
            }
            if (c == '"') {
                quoted = !quoted;
            }
            if (!quoted && (c == ',' || Character.isWhitespace(c))) {
                if (!b.isEmpty()) {
                    out.add(b.toString());
                    b.setLength(0);
                }
            } else {
                b.append(c);
            }
        }
        if (!b.isEmpty()) {
            out.add(b.toString());
        }
        return out.toArray(String[]::new);
    }
}
