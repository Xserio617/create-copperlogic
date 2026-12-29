package com.cem.create_circuit.client.editor;

import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.DesignSource;
import com.cem.create_circuit.logic.Part;
import com.cem.create_circuit.logic.PartSpec;
import com.cem.create_circuit.logic.Parts;
import com.cem.create_circuit.logic.Port;
import com.cem.create_circuit.logic.Router;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Pure-Java editor state and operations (no Minecraft imports, unit-tested directly).
 * Manages the active {@link Design}, undo/redo history, selection, clipboard, hit testing,
 * auto-routing, manual copper drawing, vias, and erasing.
 */
public final class EditorModel {

    public enum Tool { SELECT, WIRE, TRACE, VIA, ERASE }

    public record PortHit(int partIndex, int portIndex, Port port, int x, int y) {
    }

    public static final int MAX_HISTORY = 64;

    private Design design;
    private final DesignSource source;
    private Tool tool = Tool.SELECT;
    private int activeLayer = Design.TOP;

    private String placingType;
    private int placingRot;

    private final Set<Integer> selected = new LinkedHashSet<>();
    private final List<Part> clipboard = new ArrayList<>();
    private final Deque<Design> undoStack = new ArrayDeque<>();
    private final Deque<Design> redoStack = new ArrayDeque<>();

    private Design batchSnapshot;
    private boolean batchMutated;
    private boolean dirty;
    private int version;

    public EditorModel(Design design, DesignSource source) {
        this.design = design;
        this.source = source;
    }

    public Design design() {
        return design;
    }

    public DesignSource source() {
        return source;
    }

    public Tool tool() {
        return tool;
    }

    public void setTool(Tool tool) {
        this.tool = tool;
        if (tool != Tool.SELECT) {
            placingType = null;
        }
    }

    public int activeLayer() {
        return activeLayer;
    }

    public void setActiveLayer(int layer) {
        this.activeLayer = layer & 1;
    }

    public void toggleLayer() {
        this.activeLayer ^= 1;
    }

    public String placingType() {
        return placingType;
    }

    public int placingRot() {
        return placingRot;
    }

    public void startPlacing(String partType) {
        this.placingType = partType;
        this.placingRot = 0;
        this.tool = Tool.SELECT;
        this.selected.clear();
    }

    public void cancelPlacing() {
        this.placingType = null;
    }

    public boolean isDirty() {
        return dirty;
    }

    /** The last save did not arrive. */
    public void markUnsaved() {
        dirty = true;
    }

    public void markSaved() {
        dirty = false;
    }

    public int version() {
        return version;
    }

    public void setDesign(Design newDesign) {
        this.design = newDesign;
        this.selected.clear();
        this.undoStack.clear();
        this.redoStack.clear();
        this.batchSnapshot = null;
        this.batchMutated = false;
        this.placingType = null;
        this.dirty = false;
        this.version++;
    }

    // history

    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    public boolean canRedo() {
        return !redoStack.isEmpty();
    }

    public int undoSize() {
        return undoStack.size();
    }

    public int redoSize() {
        return redoStack.size();
    }

    public void beginBatch() {
        if (batchSnapshot == null) {
            batchSnapshot = design.copy();
            batchMutated = false;
        }
    }

    public void endBatch() {
        if (batchSnapshot != null) {
            if (batchMutated) {
                pushSnapshot(batchSnapshot);
            }
            batchSnapshot = null;
            batchMutated = false;
        }
    }

    private void recordBeforeChange() {
        if (batchSnapshot != null) {
            batchMutated = true;
        } else {
            pushSnapshot(design.copy());
        }
        // a circuit changed by hand no longer says what its rules say; undo brings them back
        design.rules = new byte[0];
    }

    private void pushSnapshot(Design snapshot) {
        undoStack.push(snapshot);
        while (undoStack.size() > MAX_HISTORY) {
            undoStack.removeLast();
        }
        redoStack.clear();
    }

    private void changed() {
        dirty = true;
        version++;
    }

    public boolean undo() {
        endBatch();
        if (undoStack.isEmpty()) {
            return false;
        }
        redoStack.push(design.copy());
        design = undoStack.pop();
        selected.clear();
        dirty = true;
        version++;
        return true;
    }

    public boolean redo() {
        endBatch();
        if (redoStack.isEmpty()) {
            return false;
        }
        undoStack.push(design.copy());
        design = redoStack.pop();
        selected.clear();
        dirty = true;
        version++;
        return true;
    }

    // selection

    public Set<Integer> selected() {
        return Collections.unmodifiableSet(selected);
    }

    public boolean isSelected(int index) {
        return selected.contains(index);
    }

    public int selectedIndex() {
        return selected.size() == 1 ? selected.iterator().next() : -1;
    }

    public Part selectedPart() {
        int idx = selectedIndex();
        return idx >= 0 && idx < design.parts.size() ? design.parts.get(idx) : null;
    }

    public void clearSelection() {
        selected.clear();
    }

    public void selectSingle(int index, boolean additive) {
        if (!additive) {
            selected.clear();
        }
        if (index >= 0 && index < design.parts.size()) {
            if (additive && selected.contains(index)) {
                selected.remove(index);
            } else {
                selected.add(index);
            }
        }
    }

    public void selectAll() {
        selected.clear();
        for (int i = 0; i < design.parts.size(); i++) {
            selected.add(i);
        }
    }

    public void selectRect(int x0, int y0, int x1, int y1, boolean additive) {
        int minX = Math.min(x0, x1);
        int maxX = Math.max(x0, x1);
        int minY = Math.min(y0, y1);
        int maxY = Math.max(y0, y1);
        if (!additive) {
            selected.clear();
        }
        for (int i = 0; i < design.parts.size(); i++) {
            Part p = design.parts.get(i);
            PartSpec spec = Parts.resolve(p, source);
            int w = spec == null ? 4 : spec.width(p.rot);
            int h = spec == null ? 3 : spec.height(p.rot);
            if (p.x + w - 1 >= minX && p.x <= maxX && p.y + h - 1 >= minY && p.y <= maxY) {
                selected.add(i);
            }
        }
    }

    // hit testing

    public int hitPart(int gx, int gy) {
        for (int i = design.parts.size() - 1; i >= 0; i--) {
            Part p = design.parts.get(i);
            PartSpec spec = Parts.resolve(p, source);
            int w = spec == null ? 4 : spec.width(p.rot);
            int h = spec == null ? 3 : spec.height(p.rot);
            if (gx >= p.x && gy >= p.y && gx < p.x + w && gy < p.y + h) {
                return i;
            }
        }
        return -1;
    }

    public PortHit hitPort(int gx, int gy) {
        for (int i = design.parts.size() - 1; i >= 0; i--) {
            Part p = design.parts.get(i);
            PartSpec spec = Parts.resolve(p, source);
            if (spec == null) {
                continue;
            }
            List<Port> ports = spec.ports();
            for (int k = 0; k < ports.size(); k++) {
                Port port = ports.get(k);
                int px = p.x + spec.portX(port, p.rot);
                int py = p.y + spec.portY(port, p.rot);
                if (px == gx && py == gy) {
                    return new PortHit(i, k, port, px, py);
                }
            }
        }
        return null;
    }

    /** A cell on a part stands for the part's nearest pin, so a wire dropped on the body still connects. */
    public int[] snapToPin(int gx, int gy) {
        int part = hitPart(gx, gy);
        if (part < 0 || hitPort(gx, gy) != null) {
            return new int[]{gx, gy};
        }
        Part p = design.parts.get(part);
        PartSpec spec = Parts.resolve(p, source);
        int[] best = {gx, gy};
        int distance = Integer.MAX_VALUE;
        for (Port port : spec == null ? List.<Port>of() : spec.ports()) {
            int px = p.x + spec.portX(port, p.rot);
            int py = p.y + spec.portY(port, p.rot);
            int d = Math.abs(px - gx) + Math.abs(py - gy);
            if (d < distance) {
                distance = d;
                best = new int[]{px, py};
            }
        }
        return best;
    }

    public boolean hasCopper(int layer, int gx, int gy) {
        return design.inside(gx, gy) && design.copper[layer & 1][design.index(gx, gy)] != 0;
    }

    public boolean hasVia(int gx, int gy) {
        return design.inside(gx, gy) && (design.copper[Design.TOP][design.index(gx, gy)] & Design.VIA) != 0;
    }

    /** Returns activeLayer if it has copper at (gx, gy), else the other layer if it does, else -1. */
    public int hitTrace(int gx, int gy) {
        if (hasCopper(activeLayer, gx, gy)) {
            return activeLayer;
        }
        int other = activeLayer ^ 1;
        return hasCopper(other, gx, gy) ? other : -1;
    }

    // parts

    public boolean canPlace(String type, int x, int y, int rot) {
        if (design.parts.size() >= Design.MAX_PARTS) {
            return false;
        }
        Part probe = new Part(type, x, y).rot(rot);
        return design.fits(probe, source, null);
    }

    public int placePart(String type, int x, int y, int rot) {
        if (!canPlace(type, x, y, rot)) {
            return -1;
        }
        recordBeforeChange();
        Part p = new Part(type, x, y).rot(rot);
        design.parts.add(p);
        int idx = design.parts.size() - 1;
        selected.clear();
        selected.add(idx);
        changed();
        return idx;
    }

    public boolean moveSelected(int dx, int dy) {
        if (selected.isEmpty() || (dx == 0 && dy == 0)) {
            return false;
        }
        List<Part> moving = new ArrayList<>();
        for (int idx : selected) {
            if (idx >= 0 && idx < design.parts.size()) {
                moving.add(design.parts.get(idx));
            }
        }
        if (moving.isEmpty()) {
            return false;
        }
        for (Part p : moving) {
            Part test = p.copy();
            test.x += dx;
            test.y += dy;
            if (!fitsIgnoring(test, moving)) {
                return false;
            }
        }
        recordBeforeChange();
        for (Part p : moving) {
            p.x += dx;
            p.y += dy;
        }
        changed();
        return true;
    }

    private boolean overlap(Part a, Part b) {
        PartSpec as = Parts.resolve(a, source), bs = Parts.resolve(b, source);
        return as != null && bs != null && a.x < b.x + bs.width(b.rot) && b.x < a.x + as.width(a.rot)
                && a.y < b.y + bs.height(b.rot) && b.y < a.y + as.height(a.rot);
    }

    private boolean fitsIgnoring(Part candidate, List<Part> ignored) {
        PartSpec spec = Parts.resolve(candidate, source);
        if (spec == null) {
            return false;
        }
        int w = spec.width(candidate.rot);
        int h = spec.height(candidate.rot);
        if (candidate.x < 0 || candidate.y < 0 || candidate.x + w > design.width || candidate.y + h > design.height) {
            return false;
        }
        for (Part other : design.parts) {
            if (ignored.contains(other)) {
                continue;
            }
            PartSpec os = Parts.resolve(other, source);
            int ow = os == null ? 4 : os.width(other.rot);
            int oh = os == null ? 3 : os.height(other.rot);
            if (candidate.x < other.x + ow && other.x < candidate.x + w
                    && candidate.y < other.y + oh && other.y < candidate.y + h) {
                return false;
            }
        }
        for (int y = candidate.y; y < candidate.y + h; y++) {
            for (int x = candidate.x; x < candidate.x + w; x++) {
                int i = design.index(x, y);
                if (design.copper[Design.TOP][i] != 0 || (design.copper[Design.BOTTOM][i] & Design.VIA) != 0) {
                    return false;
                }
            }
        }
        for (Port port : spec.ports()) {
            int px = candidate.x + spec.portX(port, candidate.rot);
            int py = candidate.y + spec.portY(port, candidate.rot);
            if (design.copper[Design.BOTTOM][design.index(px, py)] != 0) {
                return false;
            }
        }
        return true;
    }

    public boolean rotateSelected() {
        if (placingType != null) {
            placingRot = (placingRot + 1) & 3;
            return true;
        }
        if (selected.isEmpty()) {
            return false;
        }
        List<Part> rotating = new ArrayList<>();
        for (int idx : selected) {
            if (idx >= 0 && idx < design.parts.size()) {
                rotating.add(design.parts.get(idx));
            }
        }
        List<Part> turned = new ArrayList<>();
        for (Part p : rotating) {
            Part test = p.copy();
            test.rot = (test.rot + 1) & 3;
            // each turns around its own corner, so they can also get into each other's way
            if (!fitsIgnoring(test, rotating) || turned.stream().anyMatch(o -> overlap(test, o))) {
                return false;
            }
            turned.add(test);
        }
        recordBeforeChange();
        for (Part p : rotating) {
            p.rot = (p.rot + 1) & 3;
        }
        changed();
        return true;
    }

    public boolean deleteSelected() {
        if (selected.isEmpty()) {
            return false;
        }
        List<Integer> indices = new ArrayList<>(selected);
        indices.sort(Collections.reverseOrder());
        recordBeforeChange();
        for (int idx : indices) {
            if (idx >= 0 && idx < design.parts.size()) {
                design.parts.remove(idx);
            }
        }
        selected.clear();
        changed();
        return true;
    }

    public boolean mutateSelectedPart(Consumer<Part> mutator) {
        Part p = selectedPart();
        if (p == null) {
            return false;
        }
        recordBeforeChange();
        mutator.accept(p);
        changed();
        return true;
    }

    // clipboard

    public boolean copy() {
        if (selected.isEmpty()) {
            return false;
        }
        clipboard.clear();
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        List<Part> copies = new ArrayList<>();
        for (int idx : selected) {
            if (idx >= 0 && idx < design.parts.size()) {
                Part c = design.parts.get(idx).copy();
                minX = Math.min(minX, c.x);
                minY = Math.min(minY, c.y);
                copies.add(c);
            }
        }
        for (Part c : copies) {
            c.x -= minX;
            c.y -= minY;
            clipboard.add(c);
        }
        return !clipboard.isEmpty();
    }

    public boolean cut() {
        return copy() && deleteSelected();
    }

    public boolean hasClipboard() {
        return !clipboard.isEmpty();
    }

    /** Pastes clipboard parts near (targetX, targetY); returns number of parts pasted. */
    public int paste(int targetX, int targetY) {
        if (clipboard.isEmpty() || design.parts.size() + clipboard.size() > Design.MAX_PARTS) {
            return 0;
        }
        int baseX = Math.clamp(targetX, 0, design.width - 1);
        int baseY = Math.clamp(targetY, 0, design.height - 1);
        int ox = Integer.MIN_VALUE;
        int oy = Integer.MIN_VALUE;
        // search nearby offsets for a valid placement
        outer:
        for (int radius = 0; radius <= 6; radius++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dx = -radius; dx <= radius; dx++) {
                    if (Math.max(Math.abs(dx), Math.abs(dy)) != radius) {
                        continue;
                    }
                    if (clipboardFitsAt(baseX + dx, baseY + dy)) {
                        ox = baseX + dx;
                        oy = baseY + dy;
                        break outer;
                    }
                }
            }
        }
        if (ox == Integer.MIN_VALUE) {
            return 0;
        }
        recordBeforeChange();
        selected.clear();
        for (Part c : clipboard) {
            Part placed = c.copy();
            placed.x += ox;
            placed.y += oy;
            design.parts.add(placed);
            selected.add(design.parts.size() - 1);
        }
        changed();
        return clipboard.size();
    }

    private boolean clipboardFitsAt(int ox, int oy) {
        for (Part c : clipboard) {
            Part test = c.copy();
            test.x += ox;
            test.y += oy;
            if (!design.fits(test, source, null)) {
                return false;
            }
        }
        return true;
    }

    // wiring, traces, vias, erase

    public List<Router.Step> previewRoute(int x0, int y0, int x1, int y1) {
        return Router.find(design, source, x0, y0, x1, y1);
    }

    public boolean routeWire(int x0, int y0, int x1, int y1) {
        List<Router.Step> path = Router.find(design, source, x0, y0, x1, y1);
        if (path == null || path.size() < 2) {
            return false;
        }
        recordBeforeChange();
        Router.draw(design, source, path);
        changed();
        return true;
    }

    /** Connects two orthogonally adjacent cells on {@code layer}. */
    public boolean drawTraceStep(int layer, int x0, int y0, int x1, int y1) {
        if (!design.inside(x0, y0) || !design.inside(x1, y1)) {
            return false;
        }
        int dir = -1;
        for (int d = 0; d < 4; d++) {
            if (x0 + Design.DX[d] == x1 && y0 + Design.DY[d] == y1) {
                dir = d;
                break;
            }
        }
        if (dir < 0) {
            return false;
        }
        int l = layer & 1;
        if (l == Design.TOP && (isBlockedTop(x0, y0) || isBlockedTop(x1, y1))) {
            return false;
        }
        int bit = 1 << dir;
        if ((design.copper[l][design.index(x0, y0)] & bit) != 0) {
            return false;
        }
        recordBeforeChange();
        design.connect(l, x0, y0, dir);
        changed();
        return true;
    }

    private boolean isBlockedTop(int gx, int gy) {
        return hitPart(gx, gy) >= 0 && hitPort(gx, gy) == null;
    }

    public boolean toggleVia(int gx, int gy) {
        if (!design.inside(gx, gy) || hitPart(gx, gy) >= 0) {
            return false;
        }
        int idx = design.index(gx, gy);
        recordBeforeChange();
        if ((design.copper[Design.TOP][idx] & Design.VIA) != 0) {
            design.copper[Design.TOP][idx] &= ~Design.VIA;
            design.copper[Design.BOTTOM][idx] &= ~Design.VIA;
        } else {
            design.addVia(gx, gy);
        }
        changed();
        return true;
    }

    private int rubberX = -1, rubberY = -1;
    private boolean rubberOnCopper;

    /** The rubber goes down: a click takes one thing. */
    public boolean startErase(int gx, int gy) {
        rubberX = gx;
        rubberY = gy;
        rubberOnCopper = hitTrace(gx, gy) >= 0;
        return eraseAt(gx, gy);
    }

    /** The rubber is dragged: once for every cell, and along a wire it does not take the parts below. */
    public boolean dragErase(int gx, int gy) {
        if (gx == rubberX && gy == rubberY) {
            return false;
        }
        rubberX = gx;
        rubberY = gy;
        return (!rubberOnCopper || hitTrace(gx, gy) >= 0) && eraseAt(gx, gy);
    }

    public boolean eraseAt(int gx, int gy) {
        if (!design.inside(gx, gy)) {
            return false;
        }
        int traceLayer = hitTrace(gx, gy);
        if (traceLayer >= 0) {
            recordBeforeChange();
            design.clearCell(traceLayer, gx, gy);
            changed();
            return true;
        }
        int partIdx = hitPart(gx, gy);
        if (partIdx >= 0) {
            recordBeforeChange();
            design.parts.remove(partIdx);
            selected.remove(partIdx);
            // shift higher selected indices down
            Set<Integer> shifted = new LinkedHashSet<>();
            for (int idx : selected) {
                shifted.add(idx > partIdx ? idx - 1 : idx);
            }
            selected.clear();
            selected.addAll(shifted);
            changed();
            return true;
        }
        return false;
    }

    /** Copper between two neighbouring cells; {@code dir} is 1 (right) or 2 (down). */
    public record Link(int layer, int x, int y, int dir) {
    }

    /** The stretch of wire under a cell, up to the next pin or junction; empty when there is none. */
    public Set<Link> wireAt(int gx, int gy) {
        Set<Link> wire = new LinkedHashSet<>();
        int layer = hitTrace(gx, gy);
        if (layer < 0) {
            return wire;
        }
        Deque<int[]> open = new ArrayDeque<>();
        open.add(new int[]{layer, gx, gy});
        for (boolean first = true; !open.isEmpty(); first = false) {
            int[] c = open.poll();
            boolean via = hasVia(c[1], c[2]);
            int i = design.index(c[1], c[2]);
            int links = Integer.bitCount(design.copper[c[0]][i] & 15) + (via ? Integer.bitCount(design.copper[c[0] ^ 1][i] & 15) : 0);
            if (!first && (links != 2 || hitPort(c[1], c[2]) != null)) {
                continue;
            }
            for (int l = 0; l < 2; l++) {
                for (int dir = 0; dir < 4; dir++) {
                    if ((l == c[0] || via) && (design.copper[l][i] & 1 << dir) != 0) {
                        int nx = c[1] + Design.DX[dir], ny = c[2] + Design.DY[dir];
                        boolean forward = dir == 1 || dir == 2;
                        if (wire.add(new Link(l, forward ? c[1] : nx, forward ? c[2] : ny, forward ? dir : dir ^ 2))) {
                            open.add(new int[]{l, nx, ny});
                        }
                    }
                }
            }
        }
        return wire;
    }

    /** Takes a stretch of wire away, and the vias that lead nowhere without it. */
    public void removeWire(Set<Link> wire) {
        if (wire.isEmpty()) {
            return;
        }
        recordBeforeChange();
        for (Link w : wire) {
            design.disconnect(w.layer, w.x, w.y, w.dir);
        }
        for (Link w : wire) {
            for (int end = 0; end < 2; end++) {
                int i = design.index(w.x + end * Design.DX[w.dir], w.y + end * Design.DY[w.dir]);
                if ((design.copper[Design.TOP][i] & 15) == 0 || (design.copper[Design.BOTTOM][i] & 15) == 0) {
                    design.copper[Design.TOP][i] &= ~Design.VIA;
                    design.copper[Design.BOTTOM][i] &= ~Design.VIA;
                }
            }
        }
        changed();
    }
}
