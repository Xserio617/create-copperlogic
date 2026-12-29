package com.cem.create_circuit.client.editor;

import com.cem.create_circuit.logic.Compiler;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.Netlist;
import com.cem.create_circuit.logic.Part;
import com.cem.create_circuit.logic.Router;
import com.cem.create_circuit.logic.Sim;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the handbook promises about the editor and EditorLogicTest leaves open. */
final class EditorGapTest {

    private static EditorModel fresh() {
        return new EditorModel(new Design(0), Examples.SOURCE);
    }

    private static Part part(EditorModel m, int i) {
        return m.design().parts.get(i);
    }

    private static String where(Part p) {
        return p.type + " " + p.x + "," + p.y + " r" + p.rot;
    }

    @Test
    void exactly64ChangesComeBack() {
        EditorModel m = fresh();
        int at = m.placePart("dial", 4, 4, 0);
        for (int i = 1; i <= 70; i++) {
            int v = i;
            m.selectSingle(at, false);
            assertTrue(m.mutateSelectedPart(p -> p.param = v));
        }
        int steps = 0;
        while (m.undo()) {
            steps++;
        }
        assertEquals(64, steps);
        assertEquals(6, part(m, 0).param, "the oldest changes are forgotten, not the newest");
        while (m.redo()) {
            steps--;
        }
        assertEquals(0, steps);
        assertEquals(70, part(m, 0).param);
    }

    @Test
    void aNewChangeEndsRedoAndAnotherDrawingEndsUndo() {
        EditorModel m = fresh();
        m.toggleVia(1, 1);
        m.toggleVia(2, 1);
        assertTrue(m.undo());
        m.toggleVia(3, 1);
        assertFalse(m.redo());
        assertTrue(m.hasVia(1, 1) && !m.hasVia(2, 1) && m.hasVia(3, 1));
        m.setDesign(new Design(1));
        assertFalse(m.undo());
        assertFalse(m.isDirty());
    }

    @Test
    void aDragWithoutAChangeIsNoStep() {
        EditorModel m = fresh();
        m.placePart("switch", 2, 2, 0);
        m.beginBatch();
        assertFalse(m.moveSelected(0, 0));
        assertFalse(m.moveSelected(-5, 0));
        m.endBatch();
        assertEquals(1, m.undoSize());
        m.beginBatch();
        assertTrue(m.moveSelected(1, 0));
        assertTrue(m.moveSelected(1, 0));
        m.endBatch();
        assertEquals(2, m.undoSize(), "a whole drag counts as one");
        m.undo();
        assertEquals("switch 2,2 r0", where(part(m, 0)));
    }

    @Test
    void theStarComesAndGoes() {
        EditorModel m = fresh();
        assertFalse(m.isDirty());
        m.placePart("switch", 2, 2, 0);
        assertTrue(m.isDirty());
        m.markSaved();
        assertFalse(m.isDirty());
        assertFalse(m.moveSelected(-9, 0));
        assertFalse(m.isDirty(), "a refused move changes nothing");
        m.undo();
        assertTrue(m.isDirty());
    }

    @Test
    void copiesKeepTheirSettingsAndTheirPlaces() {
        EditorModel m = fresh();
        m.placePart("clock", 3, 2, 0);
        m.mutateSelectedPart(p -> p.param(33).label("T"));
        m.placePart("mcu", 12, 4, 0);
        m.mutateSelectedPart(p -> p.text("hlt").data(new byte[]{0, 0}));
        m.placePart("led", 3, 8, 1);
        m.drawTraceStep(Design.TOP, 20, 1, 21, 1);
        m.selectAll();
        assertTrue(m.copy());
        // a change of the original does not reach what was copied, and another drawing keeps it
        m.selectSingle(0, false);
        m.mutateSelectedPart(p -> p.param = 7);
        m.setDesign(new Design(2));
        assertEquals(3, m.paste(10, 20));
        assertEquals("clock 10,20 r0", where(part(m, 0)));
        assertEquals("mcu 19,22 r0", where(part(m, 1)));
        assertEquals("led 10,26 r1", where(part(m, 2)));
        assertEquals(33, part(m, 0).param);
        assertEquals("T", part(m, 0).label);
        assertEquals("hlt", part(m, 1).text);
        assertArrayEquals(new byte[]{0, 0}, part(m, 1).data);
        assertEquals(Set.of(0, 1, 2), m.selected());
        for (byte[] layer : m.design().copper) {
            assertArrayEquals(new byte[layer.length], layer, "no copper comes along");
        }
        // the second time the place is taken, so it lands beside
        assertEquals(3, m.paste(10, 20));
        assertEquals(6, m.design().parts.size());
        assertNotSame(part(m, 0), part(m, 3));
        assertEquals(9, part(m, 4).x - part(m, 3).x);
        assertEquals(2, part(m, 4).y - part(m, 3).y);
        for (Part p : m.design().parts) {
            assertTrue(m.design().fits(p, Examples.SOURCE, p), where(p));
        }
    }

    @Test
    void nothingIsPastedWhereThereIsNoRoom() {
        EditorModel m = fresh();
        assertEquals(0, m.paste(2, 2), "nothing copied yet");
        assertFalse(m.copy());
        assertFalse(m.cut());
        m.placePart("switch", 0, 0, 0);
        m.copy();
        m.setDesign(new Design(0));
        for (int y = 0; y < m.design().height; y++) {
            for (int x = 0; x < m.design().width; x++) {
                m.design().addVia(x, y);
            }
        }
        assertEquals(0, m.paste(4, 4));
        assertFalse(m.canUndo());
    }

    @Test
    void refusedMovesAndTurnsLeaveEverything() {
        EditorModel m = fresh();
        m.placePart("and", 2, 2, 0);
        m.placePart("and", 8, 2, 0);
        int before = m.undoSize();
        m.selectSingle(0, false);
        assertFalse(m.moveSelected(-3, 0), "off the board");
        assertFalse(m.moveSelected(4, 0), "onto the other one");
        assertTrue(m.moveSelected(2, 0), "side by side is fine");
        assertTrue(m.moveSelected(-2, 0));
        // its own wire is in the way
        assertTrue(m.routeWire(5, 3, 8, 2));
        assertFalse(m.moveSelected(1, 0));
        assertTrue(m.drawTraceStep(Design.TOP, 2, 2, 1, 2));
        assertFalse(m.rotateSelected());
        assertEquals("and 2,2 r0", where(part(m, 0)));
        assertEquals(before + 4, m.undoSize());
        // copper on the bottom may run below a part, but not under its pins
        EditorModel b = fresh();
        b.drawTraceStep(Design.BOTTOM, 3, 6, 4, 6);
        assertTrue(b.canPlace("and", 2, 5, 0));
        assertFalse(b.canPlace("and", 4, 6, 0));
        // at the edge a turned part would stand over it: 4 x 3 becomes 3 x 4
        EditorModel edge = fresh();
        assertEquals(0, edge.placePart("and", 2, edge.design().height - 3, 0));
        assertFalse(edge.rotateSelected());
        assertTrue(edge.moveSelected(0, -1));
        assertTrue(edge.rotateSelected());
        assertEquals(1, part(edge, 0).rot);
    }

    @Test
    void aTurnIsAQuarterClockwise() {
        EditorModel m = fresh();
        m.placePart("and", 4, 4, 0);
        // A is at the top left and Y at the right; clockwise A goes to the top right and Y to the bottom
        assertEquals("A", m.hitPort(4, 4).port().name());
        m.rotateSelected();
        assertEquals("A", m.hitPort(6, 4).port().name());
        assertEquals("Y", m.hitPort(5, 7).port().name());
        assertEquals(0, m.hitPart(6, 7), "3 wide and 4 high");
        assertEquals(-1, m.hitPart(7, 4));
        for (int i = 0; i < 3; i++) {
            m.rotateSelected();
        }
        assertEquals("and 4,4 r0", where(part(m, 0)));
    }

    @Test
    void shiftClickAddsAndTakesOut() {
        EditorModel m = fresh();
        for (int i = 0; i < 3; i++) {
            m.placePart("switch", 2 + 6 * i, 2, 0);
        }
        m.selectSingle(0, false);
        m.selectSingle(2, true);
        assertEquals(Set.of(0, 2), m.selected());
        m.selectSingle(0, true);
        assertEquals(Set.of(2), m.selected());
        // a box takes every part it touches, drawn in any direction
        m.selectRect(9, 9, 4, 2, false);
        assertEquals(Set.of(0, 1), m.selected());
        m.selectRect(14, 2, 14, 2, true);
        assertEquals(Set.of(0, 1, 2), m.selected());
    }

    @Test
    void aShakyClickErasesOneThing() {
        EditorModel m = fresh();
        m.placePart("and", 8, 8, 0);
        assertTrue(m.drawTraceStep(Design.BOTTOM, 9, 9, 10, 9));
        assertTrue(m.drawTraceStep(Design.BOTTOM, 10, 9, 11, 9));
        assertTrue(m.startErase(9, 9));
        assertFalse(m.dragErase(9, 9));
        assertFalse(m.dragErase(9, 9));
        assertEquals(1, m.design().parts.size(), "the part under the wire stays");
        assertTrue(m.dragErase(10, 9), "the next cell");
        assertFalse(m.dragErase(11, 9), "the wire has ended");
        assertEquals(1, m.design().parts.size(), "the part at the end of the wire stays");
        assertTrue(m.startErase(9, 9), "a second click");
        assertEquals(0, m.design().parts.size());
    }

    @Test
    void theRubberTakesCopperBeforeParts() {
        EditorModel m = fresh();
        m.placePart("switch", 2, 2, 0);
        m.placePart("and", 8, 8, 0);
        m.placePart("led", 16, 2, 0);
        assertTrue(m.drawTraceStep(Design.BOTTOM, 9, 9, 10, 9), "below a part");
        assertFalse(m.drawTraceStep(Design.TOP, 9, 9, 10, 9), "through a part");
        m.selectSingle(2, false);
        assertTrue(m.eraseAt(9, 9));
        assertEquals(3, m.design().parts.size());
        assertTrue(m.eraseAt(9, 9));
        assertEquals(List.of("switch", "led"), m.design().parts.stream().map(p -> p.type).toList());
        assertEquals(Set.of(1), m.selected(), "the lamp is still selected");
        assertFalse(m.eraseAt(25, 9));

        // the bright layer first
        m.drawTraceStep(Design.TOP, 10, 5, 11, 5);
        m.drawTraceStep(Design.BOTTOM, 10, 5, 11, 5);
        m.setActiveLayer(Design.BOTTOM);
        assertEquals(Design.BOTTOM, m.hitTrace(10, 5));
        m.eraseAt(10, 5);
        assertTrue(m.hasCopper(Design.TOP, 10, 5));
        assertFalse(m.hasCopper(Design.BOTTOM, 10, 5));
        m.toggleLayer();
        assertEquals(Design.TOP, m.activeLayer());
    }

    @Test
    void drawnTracesGoFromCellToCell() {
        EditorModel m = fresh();
        assertFalse(m.drawTraceStep(Design.TOP, 2, 2, 4, 2));
        assertFalse(m.drawTraceStep(Design.TOP, 2, 2, 3, 3));
        assertFalse(m.drawTraceStep(Design.TOP, 0, 0, -1, 0));
        assertTrue(m.drawTraceStep(Design.TOP, 2, 2, 3, 2));
        assertFalse(m.drawTraceStep(Design.TOP, 2, 2, 3, 2), "is there already");
        assertFalse(m.drawTraceStep(Design.TOP, 3, 2, 2, 2), "backwards too");
        assertEquals(1, m.undoSize());
    }

    @Test
    void aViaJoinsAndASecondClickParts() {
        EditorModel m = fresh();
        m.placePart("switch", 2, 2, 0);
        assertFalse(m.toggleVia(3, 2), "not on a part");
        m.drawTraceStep(Design.TOP, 8, 5, 9, 5);
        m.drawTraceStep(Design.BOTTOM, 9, 5, 10, 5);
        assertFalse(joined(m), "without a via they do not touch");
        byte[][] before = {m.design().copper[0].clone(), m.design().copper[1].clone()};
        m.toggleVia(9, 5);
        assertTrue(joined(m));
        m.toggleVia(9, 5);
        assertFalse(joined(m));
        assertArrayEquals(before, m.design().copper, "the copper stays, and nothing of the via");
    }

    private static boolean joined(EditorModel m) {
        Netlist n = Compiler.compile(m.design(), Examples.SOURCE);
        Design d = m.design();
        return n.cellNet[Design.TOP][d.index(8, 5)] == n.cellNet[Design.BOTTOM][d.index(10, 5)];
    }

    private static Sim run(EditorModel m) {
        Netlist n = Compiler.compile(m.design(), Examples.SOURCE);
        assertFalse(n.hasErrors(), n.issues.toString());
        Sim s = new Sim(n);
        s.settle();
        return s;
    }

    @Test
    void theWireReallyConnects() {
        EditorModel m = fresh();
        m.placePart("switch", 2, 5, 0);
        m.placePart("led", 14, 9, 0);
        m.placePart("and", 7, 5, 0); // stands in between
        EditorModel.PortHit y = port(m, 0, "Y"), a = port(m, 1, "A");
        assertTrue(m.routeWire(y.x(), y.y(), a.x(), a.y()));
        Sim s = run(m);
        Sim.Cell sw = cell(s, "switch"), led = cell(s, "led");
        assertEquals(0, led.in(0));
        s.use(sw, 1);
        s.settle();
        assertEquals(1, led.in(0));
        assertEquals(0, cell(s, "and").in(0) + cell(s, "and").in(1), "no foreign pin is touched");
        assertTrue(m.undo());
        assertNull(Router.find(m.design(), Examples.SOURCE, 0, 0, 99, 0));
    }

    private static Sim.Cell cell(Sim s, String type) {
        return s.cells().stream().filter(c -> c.part().type.equals(type)).findFirst().orElseThrow();
    }

    private static EditorModel.PortHit port(EditorModel m, int part, String name) {
        for (int y = 0; y < m.design().height; y++) {
            for (int x = 0; x < m.design().width; x++) {
                EditorModel.PortHit h = m.hitPort(x, y);
                if (h != null && h.partIndex() == part && h.port().name().equals(name)) {
                    return h;
                }
            }
        }
        throw new AssertionError(name);
    }

    /** Straight on 10, a corner 14, another layer 60, own copper 1: the prices of the handbook. */
    @Test
    void theCheapestWayWins() {
        // free way: straight, and on the top
        List<Router.Step> path = fresh().previewRoute(2, 5, 12, 5);
        assertEquals(11, path.size());
        assertTrue(path.stream().allMatch(s -> s.layer() == Design.TOP && s.y() == 5));
        // to another row: exactly one corner
        path = fresh().previewRoute(2, 5, 12, 9);
        assertEquals(15, path.size());
        assertEquals(1, corners(path));
        // a wall of foreign copper between two traces on the top: around it, or below with two vias
        for (int wall = 1; wall < 12; wall++) {
            EditorModel m = new EditorModel(new Design(1), Examples.SOURCE);
            for (int y = 16 - wall; y < 16 + wall; y++) {
                m.drawTraceStep(Design.TOP, 10, y, 10, y + 1);
            }
            m.drawTraceStep(Design.TOP, 4, 16, 5, 16);
            m.drawTraceStep(Design.TOP, 15, 16, 16, 16);
            path = m.previewRoute(5, 16, 15, 16);
            // up and down again: 2 x (wall + 1) more cells and four corners at 4 more each
            int around = 20 * (wall + 1) + 16;
            // two vias, and at least two steps on the bottom at 1 more each
            int below = 2 * 60 + 2;
            assertEquals(around > below, path.stream().anyMatch(s -> s.layer() == Design.BOTTOM), "a wall of " + wall + ": " + around + " or " + below);
        }
        // own copper: the wire follows the old one although it is a detour
        EditorModel m = fresh();
        for (int y = 5; y < 9; y++) {
            m.drawTraceStep(Design.TOP, 2, y, 2, y + 1);
        }
        for (int x = 2; x < 12; x++) {
            m.drawTraceStep(Design.TOP, x, 9, x + 1, 9);
        }
        path = m.previewRoute(2, 5, 12, 6);
        assertTrue(path.stream().anyMatch(s -> s.y() == 9), path.toString());
    }

    private static int corners(List<Router.Step> path) {
        int n = 0;
        for (int i = 2; i < path.size(); i++) {
            Router.Step a = path.get(i - 2), b = path.get(i - 1), c = path.get(i);
            if (b.x() - a.x() != c.x() - b.x() || b.y() - a.y() != c.y() - b.y()) {
                n++;
            }
        }
        return n;
    }

    @Test
    void noWayMeansNothingIsDrawn() {
        EditorModel m = fresh();
        for (int layer = 0; layer < 2; layer++) {
            for (int y = 0; y + 1 < m.design().height; y++) {
                m.drawTraceStep(layer, 10, y, 10, y + 1);
            }
        }
        int before = m.undoSize(), version = m.version();
        assertNull(m.previewRoute(5, 5, 15, 5));
        assertFalse(m.routeWire(5, 5, 15, 5));
        assertEquals(before, m.undoSize());
        assertEquals(version, m.version());
    }

    @Test
    void aFullBoardTakesNoMoreParts() {
        EditorModel m = new EditorModel(new Design(Design.SIZES.length - 1), Examples.SOURCE);
        m.placePart("switch", 2, 2, 0);
        m.copy();
        while (m.design().parts.size() < Design.MAX_PARTS) {
            m.design().parts.add(new Part("led", 60, 60));
        }
        assertEquals(0, m.paste(2, 8));
        assertEquals(-1, m.placePart("switch", 2, 8, 0));
        m.design().parts.removeLast();
        assertEquals(Design.MAX_PARTS - 1, m.placePart("switch", 2, 8, 0));
    }

    @Test
    void toolsAndTheHand() {
        EditorModel m = fresh();
        m.placePart("switch", 2, 2, 0);
        m.setTool(EditorModel.Tool.ERASE);
        m.startPlacing("and");
        assertEquals(EditorModel.Tool.SELECT, m.tool());
        assertTrue(m.selected().isEmpty());
        m.rotateSelected();
        m.startPlacing("or");
        assertEquals(0, m.placingRot(), "a new part comes unturned");
        m.setTool(EditorModel.Tool.WIRE);
        assertNull(m.placingType());
    }

    /** A circuit made from rules forgets them when it is changed by hand; undo brings them back. */
    @Test
    void rulesGoWithTheFirstChange() {
        Design d = new Design(0);
        d.rules = new byte[]{1, 2, 3};
        EditorModel m = new EditorModel(d, Examples.SOURCE);
        m.toggleVia(3, 3);
        assertEquals(0, m.design().rules.length);
        m.undo();
        assertArrayEquals(new byte[]{1, 2, 3}, m.design().rules);
    }

    @Test
    void theCodeWindowForgetsOnlyTheOldest() {
        CodeText t = new CodeText("");
        for (int i = 0; i < 20; i++) {
            t.insert(i + "\n");
        }
        int steps = 0;
        while (t.undo()) {
            steps++;
        }
        assertEquals(20, steps);
        assertEquals("", t.text());
        while (t.redo()) {
            steps--;
        }
        assertEquals(0, steps);
        assertTrue(t.text().endsWith("18\n19\n"));
        // pasted lines bring their own line ends
        CodeText w = new CodeText("a = 1\nb = 2");
        w.moveTo(1, 5, false);
        w.up(true);
        assertEquals("\nb = 2", w.selected());
        w.delete();
        assertEquals("a = 1", w.text());
        w.moveTo(0, 0, false);
        w.left(false);
        assertEquals(0, w.col());
        w.moveTo(0, 5, false);
        w.right(false);
        assertEquals("0 5", w.line() + " " + w.col());
    }

    @Test
    void whatWasDoneAgainCanBeUndoneAgain() {
        EditorModel m = fresh();
        m.toggleVia(1, 1);
        assertTrue(m.undo() && m.redo());
        assertTrue(m.hasVia(1, 1));
        assertTrue(m.undo());
        assertFalse(m.hasVia(1, 1));
    }
}
