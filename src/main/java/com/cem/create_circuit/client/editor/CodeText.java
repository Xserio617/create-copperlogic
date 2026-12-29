package com.cem.create_circuit.client.editor;

import com.cem.create_circuit.logic.wrench.Lexer;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

/** The text of a program while it is edited: cursor, selection and undo. */
final class CodeText {

    private static final List<String> OPENERS = List.of("if", "else", "while", "forever", "repeat", "for", "define");
    private static final String STEP = "  ";
    private static final int UNDO_LIMIT = 200;

    private record State(List<String> lines, int line, int col) {
    }

    private List<String> lines = new ArrayList<>();
    private int line;
    private int col;
    /** Other end of the selection; equal to the cursor when nothing is selected. */
    private int fromLine;
    private int fromCol;
    private final Deque<State> undo = new ArrayDeque<>();
    private final Deque<State> redo = new ArrayDeque<>();
    /** Letters typed in a row are undone together. */
    private boolean typing;

    CodeText(String text) {
        lines.addAll(split(text));
    }

    private static List<String> split(String text) {
        return Arrays.asList(text.replace("\r\n", "\n").replace('\r', '\n').split("\n", -1));
    }

    List<String> lines() {
        return Collections.unmodifiableList(lines);
    }

    int line() {
        return line;
    }

    int col() {
        return col;
    }

    String text() {
        return String.join("\n", lines);
    }

    boolean isEmpty() {
        return lines.size() == 1 && lines.getFirst().isEmpty();
    }

    // cursor

    void moveTo(int toLine, int toCol, boolean select) {
        line = Math.clamp(toLine, 0, lines.size() - 1);
        col = Math.clamp(toCol, 0, lines.get(line).length());
        typing = false;
        if (!select) {
            fromLine = line;
            fromCol = col;
        }
    }

    void up(boolean select) {
        moveTo(line - 1, line == 0 ? 0 : col, select);
    }

    void down(boolean select) {
        moveTo(line + 1, line == lines.size() - 1 ? Integer.MAX_VALUE : col, select);
    }

    void left(boolean select) {
        if (selecting() && !select) {
            moveTo(startLine(), startCol(), false);
        } else if (col > 0) {
            moveTo(line, col - 1, select);
        } else if (line > 0) {
            moveTo(line - 1, Integer.MAX_VALUE, select);
        }
    }

    void right(boolean select) {
        if (selecting() && !select) {
            moveTo(endLine(), endCol(), false);
        } else if (col < lines.get(line).length()) {
            moveTo(line, col + 1, select);
        } else if (line < lines.size() - 1) {
            moveTo(line + 1, 0, select);
        }
    }

    // selection

    boolean selecting() {
        return line != fromLine || col != fromCol;
    }

    private boolean backwards() {
        return line < fromLine || line == fromLine && col < fromCol;
    }

    int startLine() {
        return Math.min(line, fromLine);
    }

    int startCol() {
        return backwards() ? col : fromCol;
    }

    int endLine() {
        return Math.max(line, fromLine);
    }

    int endCol() {
        return backwards() ? fromCol : col;
    }

    void selectAll() {
        moveTo(0, 0, false);
        moveTo(lines.size() - 1, Integer.MAX_VALUE, true);
    }

    void selectWord() {
        String s = lines.get(line);
        int a = col;
        int b = col;
        while (a > 0 && wordLetter(s.charAt(a - 1))) {
            a--;
        }
        while (b < s.length() && wordLetter(s.charAt(b))) {
            b++;
        }
        moveTo(line, a, false);
        moveTo(line, b, true);
    }

    private static boolean wordLetter(char c) {
        return Character.isLetterOrDigit(c) || c == '_';
    }

    String selected() {
        if (startLine() == endLine()) {
            return lines.get(line).substring(startCol(), endCol());
        }
        StringBuilder b = new StringBuilder(lines.get(startLine()).substring(startCol()));
        for (int i = startLine() + 1; i < endLine(); i++) {
            b.append('\n').append(lines.get(i));
        }
        return b.append('\n').append(lines.get(endLine()), 0, endCol()).toString();
    }

    // changes

    private void remember() {
        undo.push(new State(List.copyOf(lines), line, col));
        if (undo.size() > UNDO_LIMIT) {
            undo.removeLast();
        }
        redo.clear();
        typing = false;
    }

    boolean undo() {
        return swap(undo, redo);
    }

    boolean redo() {
        return swap(redo, undo);
    }

    private boolean swap(Deque<State> from, Deque<State> to) {
        if (from.isEmpty()) {
            return false;
        }
        to.push(new State(List.copyOf(lines), line, col));
        State s = from.pop();
        lines = new ArrayList<>(s.lines);
        moveTo(s.line, s.col, false);
        return true;
    }

    /** Puts text in place of the selection. */
    void insert(String text) {
        remember();
        replace(text);
    }

    private void replace(String text) {
        int a = startLine();
        int aCol = startCol();
        String before = lines.get(a).substring(0, aCol);
        String after = lines.get(endLine()).substring(endCol());
        List<String> parts = new ArrayList<>(split(text));
        parts.set(0, before + parts.getFirst());
        int end = parts.getLast().length();
        parts.set(parts.size() - 1, parts.getLast() + after);
        lines.subList(a, endLine() + 1).clear();
        lines.addAll(a, parts);
        moveTo(a + parts.size() - 1, end, false);
    }

    void type(char c, boolean wrench) {
        boolean goesOn = typing && c != ' ' && !selecting();
        if (!goesOn) {
            remember();
        }
        replace(String.valueOf(c));
        if (wrench) {
            outdent();
        }
        typing = true;
    }

    /** A new line starts below the last one, one step further in after a line that opens a block. */
    void newLine(boolean wrench) {
        String before = lines.get(startLine()).substring(0, startCol());
        List<Lexer.Token> tokens = wrench ? Lexer.tokens(before) : List.of();
        boolean opens = !tokens.isEmpty() && tokens.getFirst().kind() == Lexer.Kind.KEYWORD && OPENERS.contains(tokens.getFirst().text());
        insert("\n" + (wrench ? indent(before) : "") + (opens ? STEP : ""));
    }

    /** Moves the selected lines in, or puts blanks at the cursor. */
    void tab(boolean back) {
        if (!back && startLine() == endLine()) {
            insert(STEP);
            return;
        }
        int a = startLine();
        int b = endLine();
        if (back && lines.subList(a, b + 1).stream().allMatch(s -> indent(s).isEmpty())) {
            return;
        }
        remember();
        int length = lines.get(a).length();
        for (int i = a; i <= b; i++) {
            String s = lines.get(i);
            if (back) {
                lines.set(i, s.substring(Math.min(STEP.length(), indent(s).length())));
            } else if (!s.isBlank()) {
                lines.set(i, STEP + s);
            }
        }
        if (a == b) {
            moveTo(a, Math.max(0, endCol() - (length - lines.get(a).length())), false);
            return;
        }
        moveTo(a, 0, false);
        moveTo(b, Integer.MAX_VALUE, true);
    }

    void backspace() {
        if (!selecting()) {
            left(true);
        }
        erase();
    }

    void delete() {
        if (!selecting()) {
            right(true);
        }
        erase();
    }

    private void erase() {
        if (selecting()) {
            insert("");
        }
    }

    private static String indent(String s) {
        return s.substring(0, s.length() - s.stripLeading().length());
    }

    /** "end" and "else" move back out as soon as they are written. */
    private void outdent() {
        String cur = lines.get(line);
        String word = cur.strip().toLowerCase(Locale.ROOT);
        if (col != cur.length() || !cur.startsWith(STEP) || !word.equals("end") && !word.equals("else")) {
            return;
        }
        int depth = 0;
        for (int i = line - 1; i >= 0; i--) {
            List<Lexer.Token> tokens = Lexer.tokens(lines.get(i));
            String first = tokens.isEmpty() || tokens.getFirst().kind() != Lexer.Kind.KEYWORD ? "" : tokens.getFirst().text();
            if (first.equals("end")) {
                depth++;
            } else if (OPENERS.contains(first) && !first.equals("else") && depth-- == 0) {
                lines.set(line, indent(lines.get(i)) + cur.strip());
                moveTo(line, Integer.MAX_VALUE, false);
                return;
            }
        }
    }
}
