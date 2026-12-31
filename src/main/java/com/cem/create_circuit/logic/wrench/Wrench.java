package com.cem.create_circuit.logic.wrench;

import com.cem.create_circuit.logic.Assembler;
import com.cem.create_circuit.logic.Part;

import java.util.List;

/**
 * The mod's own small language. A program becomes assembly for the ready-made processor, so the
 * player can always look at what the machine really does.
 *
 * <p>A processor stores Wrench with {@link #HEADER} in front; anything else is assembly.
 */
public final class Wrench {

    public static final String HEADER = "#wrench\n";
    public static final int MAX_STEPS = CodeGen.MAX_STEPS;

    /** {@code lines} has the source line of every instruction, {@code error} is {@code key:detail}; the key is a translation suffix and | separates details. */
    public record Result(String asm, byte[] code, int steps, int[] lines, List<Slot> memory, int errorLine, String error) {
        public boolean ok() {
            return error == null;
        }
    }

    /** A name of the program and where its value is in RAM; {@code size} is 0 unless it is a list. A big one has its high half in the next byte. */
    public record Slot(String name, int address, int size, boolean big) {
    }

    private Wrench() {
    }

    public static boolean isWrench(String text) {
        return text.startsWith(HEADER);
    }

    /** The program without its marker. */
    public static String source(String text) {
        return isWrench(text) ? text.substring(HEADER.length()) : text;
    }

    /** {@code source} may have its libraries behind it, see {@link Library#join}. */
    public static Result compile(String source) {
        CodeGen.Output out;
        String main = Library.main(source);
        try {
            out = CodeGen.generate(Linker.link(Parser.parse(main), Library.in(source)), main);
        } catch (Node.Problem e) {
            // what does not fit because of a library is told where the library is asked for
            int line = e.line > 0 ? e.line : Library.imports(main).stream().mapToInt(Library.Import::line).findFirst().orElse(1);
            return new Result("", Part.NO_DATA, 0, new int[0], List.of(), line, e.getMessage());
        }
        Assembler.Result r = Assembler.assemble(out.asm());
        if (!r.ok()) {
            throw new IllegalStateException("bad assembly, line " + r.errorLine() + ": " + r.error() + "\n" + out.asm());
        }
        return new Result(out.asm(), r.code(), out.steps(), out.lines(), out.memory(), 0, null);
    }
}
