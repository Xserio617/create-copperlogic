package com.cem.create_circuit.client.editor;

import com.cem.create_circuit.logic.Parts;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.DesignSource;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.Part;
import com.cem.create_circuit.logic.Router;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Pure-Java JUnit 5 tests for {@link EditorModel} (no Minecraft dependencies). */
final class EditorLogicTest {

    private static EditorModel fresh() {
        return new EditorModel(new Design(0), Examples.SOURCE);
    }

    @Test
    void undoAndRedoSupportAtLeast50Steps() {
        EditorModel m = fresh();
        for (int i = 0; i < 55; i++) {
            assertTrue(m.toggleVia(i % 20, i / 20));
        }
        assertTrue(m.undoSize() >= 50, "undo stack must hold at least 50 steps");
        int steps = m.undoSize();
        for (int i = 0; i < steps; i++) {
            assertTrue(m.undo());
        }
        assertFalse(m.canUndo());
        assertEquals(steps, m.redoSize());
        for (int i = 0; i < steps; i++) {
            assertTrue(m.redo());
        }
        assertFalse(m.canRedo());
        assertTrue(m.hasVia(54 % 20, 54 / 20));
    }

    @Test
    void selectionMoveRotateAndDelete() {
        EditorModel m = fresh();
        int sw = m.placePart("switch", 2, 4, 0);
        int led = m.placePart("led", 12, 4, 0);
        assertEquals(0, sw);
        assertEquals(1, led);

        // Ctrl+A select all
        m.selectAll();
        assertEquals(2, m.selected().size());

        // Move both parts together
        assertTrue(m.moveSelected(2, 1));
        assertEquals(4, m.design().parts.get(0).x);
        assertEquals(5, m.design().parts.get(0).y);
        assertEquals(14, m.design().parts.get(1).x);
        assertEquals(5, m.design().parts.get(1).y);

        // Single select and rotate
        m.selectSingle(0, false);
        assertTrue(m.rotateSelected());
        assertEquals(1, m.design().parts.get(0).rot);

        // Rectangle select
        m.selectRect(13, 4, 17, 7, false);
        assertEquals(1, m.selected().size());
        assertTrue(m.isSelected(1));

        // Delete selected
        assertTrue(m.deleteSelected());
        assertEquals(1, m.design().parts.size());
        assertTrue(m.selected().isEmpty());

        // Undo restores deleted part
        assertTrue(m.undo());
        assertEquals(2, m.design().parts.size());
    }

    @Test
    void clipboardCopyCutPaste() {
        EditorModel m = fresh();
        m.placePart("and", 2, 2, 0);
        m.placePart("not", 8, 2, 0);
        m.selectAll();

        assertTrue(m.copy());
        assertTrue(m.hasClipboard());

        int pasted = m.paste(2, 10);
        assertEquals(2, pasted);
        assertEquals(4, m.design().parts.size());
        assertEquals(2, m.selected().size());

        // Cut removes selected and keeps them on clipboard
        assertTrue(m.cut());
        assertEquals(2, m.design().parts.size());
        assertEquals(2, m.paste(16, 10));
        assertEquals(4, m.design().parts.size());

        // Undo undoes the paste atomically
        assertTrue(m.undo());
        assertEquals(2, m.design().parts.size());
    }

    @Test
    void hitTestingPartsPortsTracesAndVias() {
        EditorModel m = fresh();
        m.placePart("and", 4, 4, 0);
        // 'and' has size 4x3, inputs A(0,0), B(0,2) and output Y(3,1)
        assertEquals(0, m.hitPart(5, 5));
        assertEquals(-1, m.hitPart(0, 0));

        EditorModel.PortHit portY = m.hitPort(7, 5);
        assertNotNull(portY);
        assertEquals(0, portY.partIndex());
        assertEquals("Y", portY.port().name());
        assertTrue(portY.port().output());

        assertNull(m.hitPort(5, 5));

        // Manual trace on TOP layer
        assertTrue(m.drawTraceStep(Design.TOP, 7, 5, 8, 5));
        assertTrue(m.hasCopper(Design.TOP, 8, 5));
        assertEquals(Design.TOP, m.hitTrace(8, 5));

        // Via placement
        assertTrue(m.toggleVia(8, 5));
        assertTrue(m.hasVia(8, 5));
        assertTrue(m.hasCopper(Design.BOTTOM, 8, 5));

        // Erase removes copper first
        assertTrue(m.eraseAt(8, 5));
        assertFalse(m.hasVia(8, 5));
        assertFalse(m.hasCopper(Design.TOP, 8, 5));
    }

    @Test
    void portToPortAutoRoutingAndUndo() {
        EditorModel m = fresh();
        m.placePart("switch", 2, 5, 0);
        m.placePart("led", 14, 5, 0);

        // switch is 3x1 with Y at (2,0) -> (4,5); led is 3x1 with A at (0,0) -> (14,5)
        EditorModel.PortHit from = m.hitPort(4, 5);
        EditorModel.PortHit to = m.hitPort(14, 5);
        assertNotNull(from);
        assertNotNull(to);

        List<Router.Step> preview = m.previewRoute(from.x(), from.y(), to.x(), to.y());
        assertNotNull(preview);
        assertTrue(preview.size() >= 10);

        assertTrue(m.routeWire(from.x(), from.y(), to.x(), to.y()));
        assertTrue(m.hasCopper(Design.TOP, 8, 5) || m.hasCopper(Design.BOTTOM, 8, 5));

        assertTrue(m.undo());
        assertFalse(m.hasCopper(Design.TOP, 8, 5));
        assertFalse(m.hasCopper(Design.BOTTOM, 8, 5));
    }

    @Test
    void batchGroupsMultipleTraceStepsIntoSingleUndo() {
        EditorModel m = fresh();
        m.beginBatch();
        assertTrue(m.drawTraceStep(Design.TOP, 2, 2, 3, 2));
        assertTrue(m.drawTraceStep(Design.TOP, 3, 2, 4, 2));
        assertTrue(m.drawTraceStep(Design.TOP, 4, 2, 5, 2));
        m.endBatch();

        assertEquals(1, m.undoSize());
        assertTrue(m.undo());
        assertFalse(m.hasCopper(Design.TOP, 3, 2));
        assertFalse(m.hasCopper(Design.TOP, 5, 2));
    }

    @Test
    void placingPartCanRotateAndCancel() {
        EditorModel m = fresh();
        m.startPlacing("and");
        assertEquals("and", m.placingType());
        assertEquals(0, m.placingRot());
        assertTrue(m.rotateSelected());
        assertEquals(1, m.placingRot());
        m.cancelPlacing();
        assertNull(m.placingType());
    }

    @Test
    void resizeBoardPreservesPartsAndSupportsUndo() {
        EditorModel m = fresh();
        m.placePart("switch", 2, 2, 0);
        assertEquals(0, m.design().size());
        assertTrue(m.resizeBoard(1));
        assertEquals(1, m.design().size());
        assertEquals(1, m.design().parts.size());
        assertTrue(m.undo());
        assertEquals(0, m.design().size());
    }

    @Test
    void mutateSelectedPartRecordsUndo() {
        EditorModel m = fresh();
        m.placePart("clock", 4, 4, 0);
        assertTrue(m.mutateSelectedPart(p -> p.param = 40));
        assertEquals(40, m.design().parts.get(0).param);
        assertTrue(m.undo());
        assertEquals(10, m.design().parts.get(0).param);
    }

    @Test
    void customChipSourceWorksInModel() {
        Design inner = Examples.get("full_adder").copy();
        DesignSource src = ref -> ref.equals("custom:fa") ? inner : Examples.SOURCE.design(ref);
        EditorModel m = new EditorModel(new Design(1), src);
        int idx = m.placePart("chip:custom:fa", 4, 4, 0);
        assertEquals(0, idx);
        Part placed = m.design().parts.get(0);
        assertTrue(placed.isChip());
        assertNotNull(m.hitPort(4, 4));
    }

    @Test
    void wireDroppedOnAPartReachesItsNearestPin() {
        EditorModel m = fresh();
        m.placePart("and", 4, 4, 0);
        assertArrayEquals(new int[]{4, 4}, m.snapToPin(5, 4));
        assertArrayEquals(new int[]{4, 6}, m.snapToPin(5, 6));
        assertArrayEquals(new int[]{7, 5}, m.snapToPin(6, 5));
        assertArrayEquals(new int[]{7, 5}, m.snapToPin(7, 5), "a pin stays itself");
        assertArrayEquals(new int[]{12, 9}, m.snapToPin(12, 9), "free cells stay themselves");
    }

    /** Each one is free to turn, but they would end up on top of each other. */
    @Test
    void partsTurnedTogetherDoNotOverlap() {
        for (String type : List.of("mcu", "terminal", "resistor", "and", "battery")) {
            for (int gap = 0; gap < 4; gap++) {
                EditorModel m = new EditorModel(new Design(2), Examples.SOURCE);
                int w = Parts.get(type).w(), h = Parts.get(type).h();
                assertTrue(m.placePart(type, 20, 20, 0) >= 0);
                assertTrue(m.placePart(type, 20 + (w > h ? 0 : w + gap), 20 + (w > h ? h + gap : 0), 0) >= 0);
                m.selectAll();
                m.rotateSelected();
                Part a = m.design().parts.getFirst();
                assertTrue(m.design().fits(a, Examples.SOURCE, a), type + " with a gap of " + gap);
            }
        }
    }

    @Test
    void aClickedWireGoesAwayUpToTheNextJunction() {
        EditorModel m = fresh();
        m.placePart("switch", 2, 4, 0);
        m.placePart("led", 14, 4, 0);
        m.placePart("led", 14, 10, 0);
        int[] from = m.snapToPin(4, 5), a = m.snapToPin(14, 5), b = m.snapToPin(14, 11);
        assertTrue(m.routeWire(from[0], from[1], a[0], a[1]));
        byte[][] one = {m.design().copper[0].clone(), m.design().copper[1].clone()};
        assertTrue(m.routeWire(from[0], from[1], b[0], b[1]));
        byte[][] two = {m.design().copper[0].clone(), m.design().copper[1].clone()};

        // the cell next to the second lamp belongs to the branch that leads there
        var branch = m.wireAt(b[0] - 1, b[1]);
        assertFalse(branch.isEmpty());
        m.removeWire(branch);
        assertArrayEquals(one, m.design().copper, "only the branch goes away");
        assertTrue(m.undo());
        assertArrayEquals(two, m.design().copper);

        assertTrue(m.wireAt(30, 1).isEmpty());
    }

    @Test
    void aWireThatChangesLayersGoesAwayWithItsVias() {
        EditorModel m = fresh();
        for (int x = 2; x < 6; x++) {
            m.design().connect(Design.TOP, x, 3, 1);
            m.design().connect(Design.BOTTOM, x + 4, 3, 1);
        }
        m.design().addVia(6, 3);
        m.removeWire(m.wireAt(3, 3));
        for (byte[] layer : m.design().copper) {
            for (byte cell : layer) {
                assertEquals(0, cell);
            }
        }
    }
}
