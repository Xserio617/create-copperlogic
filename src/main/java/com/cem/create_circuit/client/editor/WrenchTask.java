package com.cem.create_circuit.client.editor;

import com.cem.create_circuit.logic.Tracer;
import com.cem.create_circuit.logic.wrench.Wrench;

import java.util.List;
import java.util.regex.Pattern;

/**
 * A small program to write in the lessons. Any program that does the right thing is right, so it is run and
 * watched instead of being compared with a model answer.
 *
 * @param start  what stands in the window at first
 * @param answer one way to do it
 * @param word   the command this step is about, "" for none
 * @param cases  what happens when it runs: {@code in0=5} sets a pin, {@code key=A} holds a key, {@code ~10} waits ten
 *               ticks, {@code out0?5} and {@code out0?1..6} look at a pin, {@code text?HI} at the screen, {@code |} starts anew
 */
public record WrenchTask(Kind kind, String start, String answer, String word, String cases) {

    public enum Kind { OPEN, WRITE, TRY, APPLY }

    /** What is still wrong; {@code key} is the end of a translation key. */
    public record Miss(String key, List<Object> args) {
    }

    /** Null when the program does what it should. */
    public Miss check(String source) {
        Wrench.Result program = Wrench.compile(source);
        if (!program.ok()) {
            return new Miss("error", List.of());
        }
        String code = source.replaceAll("#[^\n]*", "");
        if (!word.isEmpty() && !Pattern.compile("\\b" + word + "\\b").matcher(code).find()) {
            return new Miss("word", List.of(word));
        }
        for (String one : cases.split("\\|")) {
            Miss miss = run(program, one.strip());
            if (miss != null) {
                return miss;
            }
        }
        return null;
    }

    private static Miss run(Wrench.Result program, String steps) {
        Tracer t = new Tracer(program);
        for (String step : steps.split(" ")) {
            if (step.startsWith("~")) {
                for (int i = Integer.parseInt(step.substring(1)); i > 0; i--) {
                    t.tick(100);
                }
            } else if (step.startsWith("in")) {
                t.input(step.charAt(2) - '0', Integer.parseInt(step.substring(4)));
            } else if (step.startsWith("key=")) {
                t.press(step.charAt(4));
            } else if (step.startsWith("text?")) {
                String want = step.substring(5);
                if (t.text().stream().noneMatch(line -> line.contains(want))) {
                    return new Miss("text", List.of(want));
                }
            } else if (step.startsWith("out")) {
                int port = step.charAt(3) - '0', is = t.output(port);
                String want = step.substring(5);
                String[] ends = want.split("\\.\\.");
                if (is < Integer.parseInt(ends[0]) || is > Integer.parseInt(ends[ends.length - 1])) {
                    return new Miss("out", List.of(port, want.replace("..", "-"), is, t.input(0), t.input(1)));
                }
            }
        }
        return null;
    }
}
