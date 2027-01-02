package com.cem.create_circuit.logic.wrench;

import com.cem.create_circuit.logic.Assembler;
import com.cem.create_circuit.logic.Part;

import java.util.List;

public final class Wrench {

    public static final String HEADER = "#wrench\n";
    public static final int MAX_STEPS = CodeGen.MAX_STEPS, MAX_STEPS_16 = CodeGen.MAX_STEPS_16;

    public record Result(String asm, byte[] code, int steps, int[] lines, List<Slot> memory, int errorLine, String error, boolean wide) {
        public boolean ok() {
            return error == null;
        }
    }

    public record Slot(String name, int address, int size, boolean big) {
    }

    private Wrench() {
    }

    public static boolean isWrench(String text) {
        return text.startsWith(HEADER);
    }

    public static String source(String text) {
        return isWrench(text) ? text.substring(HEADER.length()) : text;
    }

    public static Result compile(String source) {
        return compile(source, false);
    }

    public static Result compile(String source, boolean wide) {
        CodeGen.Output out;
        String main = Library.main(source);
        try {
            out = CodeGen.generate(Linker.link(Parser.parse(main, wide), Library.in(source), wide), main, wide);
        } catch (Node.Problem e) {

            int line = e.line > 0 ? e.line : Library.imports(main).stream().mapToInt(Library.Import::line).findFirst().orElse(1);
            return new Result("", Part.NO_DATA, 0, new int[0], List.of(), line, e.getMessage(), wide);
        }
        Assembler.Result r = Assembler.assemble(out.asm(), wide);
        if (!r.ok()) {
            throw new IllegalStateException("bad assembly, line " + r.errorLine() + ": " + r.error() + "\n" + out.asm());
        }
        return new Result(out.asm(), r.code(), out.steps(), out.lines(), out.memory(), 0, null, wide);
    }
}
