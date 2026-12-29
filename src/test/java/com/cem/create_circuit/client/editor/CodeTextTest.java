package com.cem.create_circuit.client.editor;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class CodeTextTest {

    private static void type(CodeText t, String text) {
        for (char c : text.toCharArray()) {
            if (c == '\n') {
                t.newLine(true);
            } else {
                t.type(c, true);
            }
        }
    }

    @Test
    void blocksIndentThemselves() {
        CodeText t = new CodeText("");
        type(t, "for i = 1 to 3\nif i == 2\nx = 1\nelse\nx = 2\nend\nend\nlist a 4\nz = 1");
        assertEquals("for i = 1 to 3\n  if i == 2\n    x = 1\n  else\n    x = 2\n  end\nend\nlist a 4\nz = 1", t.text());
    }

    @Test
    void selectionIsReplacedCopiedAndErased() {
        CodeText t = new CodeText("one\ntwo\nthree");
        t.moveTo(0, 1, false);
        t.moveTo(2, 2, true);
        assertEquals("ne\ntwo\nth", t.selected());
        t.insert("X\nY");
        assertEquals("oX\nYree", t.text());
        assertEquals(1, t.line());
        assertEquals(1, t.col());
        t.selectAll();
        t.backspace();
        assertTrue(t.isEmpty());
        assertFalse(t.selecting());
        t.backspace();
        t.delete();
        assertEquals("", t.text());
    }

    @Test
    void backwardsSelectionAndWords() {
        CodeText t = new CodeText("seconds_up = 5");
        t.moveTo(0, 4, false);
        t.selectWord();
        assertEquals("seconds_up", t.selected());
        t.moveTo(0, 14, false);
        t.moveTo(0, 11, true);
        assertEquals("= 5", t.selected());
        t.left(false);
        assertEquals(11, t.col());
    }

    @Test
    void undoTakesWordsBackAndRedoBringsThemAgain() {
        CodeText t = new CodeText("");
        type(t, "wait 1 second");
        assertTrue(t.undo());
        assertEquals("wait 1", t.text());
        t.undo();
        t.redo();
        assertEquals("wait 1", t.text());
        type(t, "0");
        assertFalse(t.redo());
        assertEquals("wait 10", t.text());
    }

    @Test
    void tabMovesSelectedLines() {
        CodeText t = new CodeText("a\n\nb");
        t.selectAll();
        t.tab(false);
        assertEquals("  a\n\n  b", t.text());
        t.tab(true);
        assertEquals("a\n\nb", t.text());
    }

    @Test
    void undoAlwaysLeadsBackToTheStart() {
        Random r = new Random(3);
        for (int round = 0; round < 300; round++) {
            CodeText t = new CodeText("if a\n  b = 1\nend");
            for (int i = 0; i < 60; i++) {
                boolean select = r.nextBoolean();
                switch (r.nextInt(11)) {
                    case 0 -> t.up(select);
                    case 1 -> t.down(select);
                    case 2 -> t.left(select);
                    case 3 -> t.right(select);
                    case 4 -> t.backspace();
                    case 5 -> t.delete();
                    case 6 -> t.newLine(true);
                    case 7 -> t.tab(select);
                    case 8 -> t.insert("x\ny");
                    case 9 -> t.selectWord();
                    default -> t.type("end ".charAt(r.nextInt(4)), true);
                }
            }
            String last = t.text();
            int undone = 0;
            while (t.undo()) {
                undone++;
            }
            assertEquals("if a\n  b = 1\nend", t.text());
            for (int i = 0; i < undone; i++) {
                t.redo();
            }
            assertEquals(last, t.text());
        }
    }

    @Test
    void shiftTabWithoutAnIndentLeavesTheCursorAlone() {
        CodeText t = new CodeText("abcdef\n  xy\n z");
        t.moveTo(0, 4, false);
        t.tab(true);
        assertEquals(4, t.col());
        assertFalse(t.undo(), "nothing was changed");
        t.moveTo(1, 3, false);
        t.tab(true);
        assertEquals("abcdef\nxy\n z", t.text());
        assertEquals(1, t.col());
        t.moveTo(2, 2, false);
        t.tab(true);
        assertEquals("abcdef\nxy\nz", t.text());
        assertEquals(1, t.col());
    }
}
