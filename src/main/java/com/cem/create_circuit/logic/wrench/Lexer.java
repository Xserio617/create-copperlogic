package com.cem.create_circuit.logic.wrench;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Splits one line of Wrench into words. Never fails, so the editor can color a line while it is typed. */
public final class Lexer {

    public enum Kind { KEYWORD, NAME, NUMBER, TEXT, SYMBOL, COMMENT, BAD }

    /** {@code text} is lower case except in quotes; {@code start} and {@code end} are columns. */
    public record Token(Kind kind, String text, int start, int end) {
        boolean is(String word) {
            return (kind == Kind.KEYWORD || kind == Kind.SYMBOL) && text.equals(word);
        }
    }

    public static final Set<String> KEYWORDS = Set.of("if", "then", "else", "end", "while", "do", "forever", "repeat",
            "time", "times", "wait", "tick", "ticks", "second", "seconds", "print", "letter", "line", "stop", "define",
            "output", "power", "on", "off", "input", "key", "random", "volts", "battery", "watts", "and", "or", "not", "mod");

    /**
     * Words that came later than the others. They only count where they make sense, so programs that
     * already use them as names go on working.
     */
    static final Set<String> STARTERS = Set.of("list", "table", "for", "break", "return", "big", "import");
    private static final Set<String> VALUES = Set.of("key", "random", "volts", "battery", "watts");

    private Lexer() {
    }

    public static List<Token> tokens(String line) {
        List<Token> out = new ArrayList<>();
        int i = 0;
        while (i < line.length()) {
            char c = line.charAt(i);
            int from = i;
            if (Character.isWhitespace(c)) {
                i++;
            } else if (c == '#') {
                i = line.length();
                out.add(new Token(Kind.COMMENT, line.substring(from), from, i));
            } else if (c == '"') {
                int close = line.indexOf('"', i + 1);
                i = close < 0 ? line.length() : close + 1;
                out.add(close < 0 ? new Token(Kind.BAD, "\"", from, i)
                        : new Token(Kind.TEXT, line.substring(from + 1, close), from, i));
            } else if (c == '\'') {
                boolean whole = i + 2 < line.length() && line.charAt(i + 2) == '\'' && line.charAt(i + 1) < 256;
                i = whole ? i + 3 : line.length();
                out.add(whole ? new Token(Kind.NUMBER, Integer.toString(line.charAt(from + 1)), from, i)
                        : new Token(Kind.BAD, "'", from, i));
            } else if (letter(c) || digit(c)) {
                while (i < line.length() && (letter(line.charAt(i)) || digit(line.charAt(i)))) {
                    i++;
                }
                if (letter(c) && i + 1 < line.length() && line.charAt(i) == '.' && letter(line.charAt(i + 1))) {
                    // a command of a library: screen.clear
                    for (i++; i < line.length() && (letter(line.charAt(i)) || digit(line.charAt(i))); ) {
                        i++;
                    }
                }
                String word = line.substring(from, i).toLowerCase(Locale.ROOT);
                out.add(new Token(digit(c) ? Kind.NUMBER : KEYWORDS.contains(word) ? Kind.KEYWORD : Kind.NAME, word, from, i));
            } else {
                String two = line.substring(i, Math.min(i + 2, line.length()));
                boolean pair = two.equals("<=") || two.equals(">=") || two.equals("==") || two.equals("!=");
                i += pair ? 2 : 1;
                out.add(new Token(pair || "+-*/<>=(),[]".indexOf(c) >= 0 ? Kind.SYMBOL : Kind.BAD, line.substring(from, i), from, i));
            }
        }
        lateWords(out);
        return out;
    }

    private static void lateWords(List<Token> line) {
        if (!line.isEmpty() && line.get(0).is("define")) {
            for (int i = 2; i + 1 < line.size(); i++) {
                if (line.get(i).kind() == Kind.NAME && line.get(i).text().equals("big") && line.get(i + 1).kind() == Kind.NAME) {
                    keyword(line, i);
                }
            }
        }
        if (line.isEmpty() || !STARTERS.contains(line.get(0).text()) || line.get(0).kind() != Kind.NAME) {
            return;
        }
        if (line.size() > 1 && (line.get(1).is("=") || line.get(1).is("["))) {
            return;
        }
        if (line.get(0).text().equals("import")) {
            // only with a text behind it, so the word stays free
            if (line.size() > 1 && (line.get(1).kind() == Kind.TEXT || line.get(1).kind() == Kind.BAD)) {
                keyword(line, 0);
                imported(line);
            }
            return;
        }
        keyword(line, 0);
        if (!line.get(0).text().equals("for")) {
            return;
        }
        for (int i = 4; i < line.size(); i++) {
            Token before = line.get(i - 1);
            boolean afterValue = before.kind() == Kind.NAME || before.kind() == Kind.NUMBER || before.is(")") || before.is("]")
                    || before.kind() == Kind.KEYWORD && VALUES.contains(before.text());
            String word = line.get(i).text();
            if (line.get(i).kind() == Kind.NAME && (afterValue && Set.of("to", "down", "step").contains(word)
                    || before.is("down") && word.equals("to"))) {
                keyword(line, i);
            }
        }
    }

    /** Puts a version such as 1.2 together again. */
    private static void imported(List<Token> line) {
        for (int i = 2; i < line.size(); i++) {
            Token t = line.get(i);
            Token before = line.get(i - 1);
            if (before.kind() == Kind.NUMBER && before.end() == t.start() && (t.kind() == Kind.NUMBER || t.text().equals("."))) {
                line.set(i - 1, new Token(Kind.NUMBER, before.text() + t.text(), before.start(), t.end()));
                line.remove(i--);
            } else if (t.kind() == Kind.NAME && t.text().equals("as")) {
                keyword(line, i);
            }
        }
    }

    private static void keyword(List<Token> line, int i) {
        Token t = line.get(i);
        line.set(i, new Token(Kind.KEYWORD, t.text(), t.start(), t.end()));
    }

    private static boolean letter(char c) {
        return c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z' || c == '_';
    }

    private static boolean digit(char c) {
        return c >= '0' && c <= '9';
    }
}
