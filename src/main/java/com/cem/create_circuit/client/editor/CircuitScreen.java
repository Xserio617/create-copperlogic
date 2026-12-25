package com.cem.create_circuit.client.editor;

import com.cem.create_circuit.client.AnalogSymbols;
import com.cem.create_circuit.client.ClientConfig;
import com.cem.create_circuit.client.LedColors;
import com.cem.create_circuit.Config;
import com.cem.create_circuit.client.ClientDesigns;
import com.cem.create_circuit.client.guide.GuideScreen;
import com.cem.create_circuit.compat.Sensors;
import com.cem.create_circuit.item.Fabrication;
import com.cem.create_circuit.logic.Compiler;
import com.cem.create_circuit.logic.Analog;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.Netlist;
import com.cem.create_circuit.logic.Part;
import com.cem.create_circuit.logic.PartSpec;
import com.cem.create_circuit.logic.Parts;
import com.cem.create_circuit.logic.Router;
import com.cem.create_circuit.logic.Rules;
import com.cem.create_circuit.logic.Sim;
import com.cem.create_circuit.net.Net;
import com.cem.create_circuit.world.BoardRunner;
import com.cem.create_circuit.world.CircuitRef;
import com.cem.create_circuit.world.Side;
import com.cem.create_circuit.world.TableBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.IntConsumer;

/**
 * Main circuit editor screen (EDIT mode at the Engineer's Table) and read-only live inspector
 * (LIVE mode on placed Circuit Boards and Rack cards).
 */
public final class CircuitScreen extends Screen {

    private enum ModalKind { NONE, CODE, PROJECT, PRINT }

    /** The parts most circuits are made of, and everything else behind the last one. */
    private enum Group {
        INPUT("switch", "button", "clock", "sensor", "rs_in", "dial"),
        LOGIC("and", "or", "not", "xor", "toggle", "latch", "delay", "threshold"),
        OUTPUT("led", "buzzer", "rs_out", "hex", "speed_out", "link_out"),
        ALL;

        final List<String> parts;
        Group(String... parts) { this.parts = List.of(parts); }
    }

    private enum PaletteTab {
        LOGIC(PartSpec.Category.LOGIC),
        WIRING(PartSpec.Category.WIRING),
        MEMORY(PartSpec.Category.MEMORY),
        MATH(PartSpec.Category.MATH),
        TIME(PartSpec.Category.TIME),
        PANEL(PartSpec.Category.PANEL),
        ANALOG(PartSpec.Category.ANALOG),
        WORLD(PartSpec.Category.WORLD),
        LINK(PartSpec.Category.LINK),
        COMPUTER(PartSpec.Category.COMPUTER),
        CHIPS(PartSpec.Category.CHIP),
        EXAMPLES(null);

        final PartSpec.Category category;
        PaletteTab(PartSpec.Category category) { this.category = category; }
    }

    private record Rect(int x, int y, int w, int h) {
        boolean contains(double mx, double my) {
            return mx >= x && my >= y && mx < x + w && my < y + h;
        }
    }

    private record ButtonHit(Rect rect, Runnable action, String tooltip) {
    }

    private final boolean liveMode;
    private final BlockPos pos;
    private final int boardSlot;
    private final CircuitRef liveRef;

    private final EditorModel model;
    private final List<String> drafts = new ArrayList<>();
    private String activeDraftName = "Design";
    /** The design on the table that the open one belongs to; saving by itself replaces only that one. */
    private String ownDraft;
    /** Uploads without an answer yet, in the order they were sent. */
    private final Deque<Upload> uploads = new ArrayDeque<>();
    /** Designs that were asked for: name on the table, and the name of the copy or "" to open it. */
    private final Deque<Map.Entry<String, String>> requests = new ArrayDeque<>();
    private boolean leaveAnyway;
    /** Ticks left to wait for the answer to the save before closing, 0 if not closing. */
    private int closing;

    private Netlist netlist;
    private Sim sim;
    private boolean simRunning = true;
    private int compiledVersion = -1;
    private int clientDesignsVersion = -1;

    private BoardRunner.Status liveStatus = BoardRunner.Status.OK;
    private byte[] livePorts = new byte[0];
    private Map<Integer, byte[]> liveScreens = Map.of();
    private boolean liveLoaded;

    private double camX, camY, zoom = 12.0;
    private boolean viewFitted;
    private boolean panning;
    private double panStartMouseX, panStartMouseY, panStartCamX, panStartCamY;

    private boolean draggingParts;
    private int dragLastGx, dragLastGy;
    private boolean marqueeSelecting;
    private int marqueeX0, marqueeY0, marqueeX1, marqueeY1;
    private boolean drawingTrace;
    private int traceLastGx, traceLastGy;
    private boolean erasingDrag;
    private int wireStartX = -1, wireStartY = -1;
    private boolean pullingWire;
    private List<Router.Step> wirePreview;
    private int wirePreviewEndX = -1, wirePreviewEndY = -1;

    private boolean paletteOpen = true;
    private Group group = Group.INPUT;
    /** The open list of {@link Group#ALL}, or null for the list of lists. */
    private PaletteTab paletteTab;
    private boolean advanced = ClientConfig.ADVANCED_EDITOR.get();
    private boolean dragMoved;
    private Set<EditorModel.Link> wire = Set.of();
    private int wireGx, wireGy, wireVersion;
    private int paletteScroll;
    private boolean issuesOpen;
    private ModalKind modal = ModalKind.NONE;
    private CodeModal codeModal;
    private int projectScroll;
    private String confirmDeleteDraft;
    private int focusX = -1, focusY = -1, focusTicks;

    private String toastText;
    private boolean toastOk;
    private int toastTicks;

    private boolean hintVisible;
    private int lessonStep;
    /** Where the things are that the lesson points at, by name. */
    private final Map<String, Rect> places = new HashMap<>();
    /** What lies over the board and keeps clicks from it. */
    private final List<Rect> covers = new ArrayList<>();
    private boolean hadRules;

    private EditBox searchBox;
    private EditBox labelBox;
    private EditBox nameBox;
    private int labelBoundPart = -1;

    // Layout rects
    private int topH = 22, botH = 16;
    private int palX, palY, palW, palH;
    private int propX, propY, propW, propH;
    private int viewX, viewY, viewW, viewH;

    /** The player's own chips in the open list; a right click takes them off. */
    private final Map<String, Rect> chipRows = new HashMap<>();

    // Per-frame clickable button registry (cleared each render for crisp hit-testing)
    private final List<ButtonHit> frameButtons = new ArrayList<>();
    private String hoveredTooltip;
    private String hoveredPartType;

    // constructors

    CircuitScreen(BlockPos tablePos, List<String> serverDrafts) {
        super(Component.translatable("editor.create_circuit.title"));
        this.liveMode = false;
        this.pos = tablePos;
        this.boardSlot = 0;
        this.liveRef = null;
        Design initial = new Design(0);
        initial.name = "Design";
        this.model = new EditorModel(initial, ClientDesigns.INSTANCE);
        this.drafts.addAll(serverDrafts);
        this.hintVisible = !ClientConfig.LESSON_DONE.get();
    }

    CircuitScreen(BlockPos boardPos, int slot, CircuitRef ref) {
        super(Component.literal(ref.name().isEmpty() ? "Circuit Board" : ref.name()));
        this.liveMode = true;
        this.pos = boardPos;
        this.boardSlot = slot;
        this.liveRef = ref;
        this.model = new EditorModel(new Design(0), ClientDesigns.INSTANCE);
        this.paletteOpen = false;
        this.hintVisible = false;
        tryLoadLiveDesign();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    BlockPos pos() {
        return pos;
    }

    int slot() {
        return boardSlot;
    }

    boolean isLiveMode() {
        return liveMode;
    }

    // lifecycle

    @Override
    protected void init() {
        super.init();
        computeLayout();

        searchBox = new TextField(this.font, palX + 4, palY + 16, Math.max(40, palW - 8), 14,
                Component.translatable("editor.create_circuit.search"));
        searchBox.setHint(Component.translatable("editor.create_circuit.search"));
        searchBox.setResponder(s -> paletteScroll = 0);
        searchBox.setMaxLength(32);

        labelBox = new TextField(this.font, propX + 4, propY + 30, Math.max(40, propW - 8), 14,
                Component.translatable("editor.create_circuit.prop.label"));
        labelBox.setHint(Component.translatable("editor.create_circuit.prop.label"));
        labelBox.setMaxLength(32);
        labelBox.setResponder(text -> {
            Part p = model.selectedPart();
            if (p != null && !p.label.equals(text)) {
                model.mutateSelectedPart(part -> part.label = text);
            }
        });

        nameBox = new TextField(this.font, 0, 0, 140, 14,
                Component.translatable("editor.create_circuit.project.name"));
        nameBox.setMaxLength(48);
        nameBox.setValue(activeDraftName);
        nameBox.setResponder(text -> {
            activeDraftName = text;
            model.design().name = text;
        });

        addWidget(searchBox);
        addWidget(labelBox);
        addWidget(nameBox);

        if (liveMode) {
            Net.watch(pos, boardSlot, true);
        }
        if (!viewFitted) {
            fitView();
            viewFitted = true;
        }
    }

    @Override
    public void removed() {
        if (liveMode) {
            Net.watch(pos, boardSlot, false);
        }
        // answers do not reach a screen that is not open
        uploads.clear();
        requests.clear();
        super.removed();
    }

    @Override
    public void onClose() {
        // work that finds no place on the table keeps the screen open once, so the player can still save it
        if (closing > 0 || leaveAnyway) {
            super.onClose();
        } else if (!keepChanges()) {
            leaveAnyway = true;
        } else if (uploads.isEmpty()) {
            super.onClose();
        } else {
            closing = 60;
        }
    }

    private void stay() {
        closing = 0;
        leaveAnyway = true;
        model.markUnsaved();
    }

    /**
     * Saves by itself before the open design makes way for another one, so work is never lost, and never in
     * place of a different design that has the same name. False when the table has no room for it.
     */
    private boolean keepChanges() {
        if (liveMode || pos == null || !model.isDirty() || model.design().parts.isEmpty()) {
            return true;
        }
        String name = draftName();
        if (!name.equals(ownDraft)) {
            name = Design.freeName(name, drafts::contains);
        }
        if (!drafts.contains(name) && drafts.size() >= TableBlock.Entity.MAX_DRAFTS) {
            showToast(false, Component.translatable("result.create_circuit.table_full").getString());
            return false;
        }
        model.design().name = name;
        uploads.add(new Upload(name, -1, model.design()));
        Net.saveDraft(pos, name, Screens.seen(name), model.design(), ClientDesigns.INSTANCE);
        model.markSaved();
        return true;
    }

    private String draftName() {
        return activeDraftName.isBlank() ? "Design" : activeDraftName.strip();
    }

    /** {@code version} is the state of the open design that is saved, or -1 if it is another one or about to go. */
    private void upload(String name, Design design, int version) {
        uploads.add(new Upload(name, version, null));
        Net.saveDraft(pos, name, Screens.seen(name), design, ClientDesigns.INSTANCE);
    }

    /** {@code work} comes back to the board if the table refuses it, null if there is another copy. */
    private record Upload(String name, int version, Design work) {
    }

    private void request(String name, String copy) {
        requests.add(Map.entry(name, copy));
        Net.loadDraft(pos, name);
    }

    /** What was asked for under this name; a design that is gone from the table gets no answer. */
    private String requested(String name) {
        while (!requests.isEmpty()) {
            Map.Entry<String, String> r = requests.poll();
            if (r.getKey().equals(name)) {
                return r.getValue();
            }
        }
        return "";
    }

    // server callbacks

    void receiveDraft(String name, byte[] data) {
        if (liveMode) {
            return;
        }
        try {
            Design loaded = Design.fromBytes(data);
            String copy = requested(name);
            if (!copy.isEmpty()) {
                loaded.name = copy;
                upload(copy, loaded, -1);
                return;
            }
            activeDraftName = name;
            ownDraft = name;
            loaded.name = name;
            model.setDesign(loaded);
            if (nameBox != null) {
                nameBox.setValue(name);
            }
            if (!drafts.contains(name)) {
                drafts.add(name);
            }
            modal = ModalKind.NONE;
            hintVisible = false;
            fitView();
            showToast(true, Component.translatable("editor.create_circuit.loaded", name).getString());
        } catch (IOException e) {
            showToast(false, Component.translatable("editor.create_circuit.import_bad").getString());
        }
    }

    void receivePorts(BoardRunner.Status status, byte[] ports, Map<Integer, byte[]> screens) {
        if (!liveMode) {
            return;
        }
        this.liveStatus = status;
        this.livePorts = ports == null ? new byte[0] : ports;
        this.liveScreens = screens == null ? Map.of() : screens;
    }

    void receiveResult(boolean ok, String key, String asked, String name) {
        if (key.startsWith("chip")) { // chips are not in the queue
            if (!ok) {
                showToast(false, Component.translatable("result.create_circuit." + key).getString());
            }
            return;
        }
        Upload done = uploads.poll();
        boolean saved = ok && key.startsWith("saved");
        if (saved) {
            boolean beside = !asked.equals(name);
            String text = Component.translatable(beside ? "editor.create_circuit.saved_beside" : "editor.create_circuit.saved_as", name).getString();
            showToast(true, text);
            if (beside && asked.equals(ownDraft)) {
                ownDraft = name;
                model.design().name = name;
                activeDraftName = name;
                nameBox.setValue(name);
            }
            if (done != null && done.version == model.version()) {
                model.markSaved();
            }
            if (!drafts.contains(name)) {
                drafts.add(name);
            }
            if (closing > 0) {
                if (beside && minecraft.player != null) {
                    minecraft.player.displayClientMessage(Component.literal(text), false);
                }
                super.onClose();
            }
            return;
        }
        showToast(ok, Component.translatable("result.create_circuit." + key).getString());
        if (ok) {
            return;
        }
        if (closing > 0) {
            stay();
        } else if (done != null && done.work != null && !model.isDirty()) {
            ownDraft = null;
            activeDraftName = done.name;
            model.setDesign(done.work);
            nameBox.setValue(done.name);
            modal = ModalKind.NONE;
            recompile();
            fitView();
            stay();
        } else if (done == null && asked.equals(ownDraft)) {
            stay(); // sent by the rule window before it opened this one
        }
    }

    private void showToast(boolean ok, String text) {
        this.toastOk = ok;
        this.toastText = text;
        this.toastTicks = 80;
    }

    // shot / helper API

    public void loadExample(String id) {
        Design ex = Examples.get(id);
        if (ex == null || !keepChanges()) {
            return;
        }
        Design copy = ex.copy();
        ownDraft = null;
        activeDraftName = copy.name.isEmpty() ? id : copy.name;
        model.setDesign(copy);
        if (nameBox != null) {
            nameBox.setValue(activeDraftName);
        }
        modal = ModalKind.NONE;
        hintVisible = false;
        recompile();
        fitView();
    }

    public void setSearchQuery(String query) {
        paletteOpen = true;
        if (searchBox != null) {
            searchBox.setValue(query);
        }
    }

    public void placePart(String type, int x, int y) {
        model.selectSingle(model.placePart(type, x, y, 0), false);
    }

    public void selectPartIndex(int index) {
        model.selectSingle(index, false);
        syncLabelBox();
    }

    public void setSelectedParam(int value) {
        model.mutateSelectedPart(p -> p.param = value);
    }

    /** For screenshots: turns the open Wrench program to its assembly page. */
    public void showAssembly() {
        if (codeModal != null) {
            codeModal.showAssembly(true);
        }
    }

    /** Opens the trial page of the code window and runs some lines. */
    public void tryProgram(int lines) {
        if (codeModal != null) {
            codeModal.showTrial();
            nextTrialLines(lines);
        }
    }

    public void nextTrialLines(int lines) {
        for (int i = 0; i < lines; i++) {
            codeModal.nextTrialLine();
        }
    }

    public void openCodeModalForSelected() {
        Part p = model.selectedPart();
        if (p != null && (p.type.equals("mcu") || p.type.equals("rom"))) {
            openCodeModal(p);
        }
    }

    public void openPrint() {
        modal = ModalKind.PRINT;
    }

    public void setSimRunning(boolean running) {
        this.simRunning = running;
    }

    // tick & compile

    @Override
    public void tick() {
        super.tick();
        if (closing > 0 && --closing == 0) {
            showToast(false, Component.translatable("result.create_circuit.no_answer").getString());
            stay();
        }
        if (toastTicks > 0) {
            toastTicks--;
        }
        if (focusTicks > 0) {
            focusTicks--;
        }
        if (modal == ModalKind.CODE && codeModal != null) {
            codeModal.tick();
        }

        if (liveMode) {
            if (!liveLoaded || clientDesignsVersion != ClientDesigns.INSTANCE.version()) {
                tryLoadLiveDesign();
            }
            return;
        }

        if (compiledVersion != model.version() || clientDesignsVersion != ClientDesigns.INSTANCE.version()) {
            recompile();
        }
        if (simRunning && sim != null && modal != ModalKind.CODE) {
            sim.tick();
        }
        if (hintVisible) {
            updateLesson();
        }
    }

    private void tryLoadLiveDesign() {
        if (liveRef == null) {
            return;
        }
        clientDesignsVersion = ClientDesigns.INSTANCE.version();
        Design d = ClientDesigns.INSTANCE.design(liveRef.id());
        if (d != null) {
            model.setDesign(d.copy());
            netlist = ClientDesigns.INSTANCE.netlist(liveRef.id());
            liveLoaded = true;
            fitView();
        }
    }

    /** Continues with a design that was made elsewhere. */
    void open(Design design) {
        open(design, null);
    }

    /** {@code draft}: what the design is called on the table, null if it is not there. */
    void open(Design design, String draft) {
        if (!keepChanges()) {
            return;
        }
        ownDraft = draft;
        activeDraftName = design.name.isBlank() ? "Design" : design.name;
        model.setDesign(design);
        hintVisible = false;
        recompile();
        fitView();
    }

    private void recompile() {
        boolean rules = model.design().rules.length > 0;
        if (hadRules && !rules && model.canUndo()) {
            showToast(false, Component.translatable("editor.create_circuit.rules.cut").getString());
        }
        hadRules = rules;
        compiledVersion = model.version();
        clientDesignsVersion = ClientDesigns.INSTANCE.version();
        netlist = Compiler.compile(model.design(), ClientDesigns.INSTANCE);
        sim = new Sim(netlist);
    }

    // first lesson

    /** Starts the lesson again, on an empty board. */
    private void startLesson() {
        if (!model.design().parts.isEmpty()) {
            Design empty = new Design(0);
            empty.name = "Design";
            open(empty);
            if (!model.design().parts.isEmpty()) {
                return; // no room on the table for the open design
            }
            nameBox.setValue(activeDraftName);
        }
        model.setTool(EditorModel.Tool.SELECT);
        hintVisible = true;
        lessonStep = 0;
    }

    private void endLesson() {
        hintVisible = false;
        ClientConfig.remember(ClientConfig.LESSON_DONE, true);
    }

    private void updateLesson() {
        if (lessonStep == 5) {
            return;
        }
        int net = lampNet();
        int step = lessonPart(true) < 0 ? 1 : lessonPart(false) < 0 ? 2 : net < 0 ? 3 : sim == null || sim.net(net) == 0 ? 4 : 5;
        if (step == lessonStep) {
            return;
        }
        lessonStep = step;
        if (step <= 2) {
            paletteOpen = true;
            group = step == 1 ? Group.INPUT : Group.OUTPUT;
            paletteScroll = 0;
            searchBox.setValue("");
        } else if (step == 5) {
            ClientConfig.remember(ClientConfig.LESSON_DONE, true);
        }
    }

    /** The first switch or lamp on the board, or -1. */
    private int lessonPart(boolean input) {
        List<Part> parts = model.design().parts;
        for (int i = 0; i < parts.size(); i++) {
            String t = parts.get(i).type;
            if (input ? t.equals("switch") || t.equals("button") : t.equals("led")) {
                return i;
            }
        }
        return -1;
    }

    /** The net that joins a switch and a lamp, or -1. */
    private int lampNet() {
        if (netlist == null || compiledVersion != model.version()) {
            return -1;
        }
        List<Part> parts = model.design().parts;
        for (int i = 0; i < parts.size(); i++) {
            for (int j = 0; j < parts.size(); j++) {
                String t = parts.get(j).type;
                if (parts.get(i).type.equals("led") && (t.equals("switch") || t.equals("button"))
                        && netlist.portNet[i][0] >= 0 && netlist.portNet[i][0] == netlist.portNet[j][0]) {
                    return netlist.portNet[i][0];
                }
            }
        }
        return -1;
    }

    /** The middle of the first pin of a part on the screen. */
    private int[] pinPlace(int index) {
        Part p = model.design().parts.get(index);
        PartSpec spec = Parts.resolve(p, ClientDesigns.INSTANCE);
        return new int[]{CircuitRenderer.toScreenX(viewX, camX, zoom, p.x + spec.portX(spec.ports().getFirst(), p.rot) + 0.5),
                CircuitRenderer.toScreenY(viewY, camY, zoom, p.y + spec.portY(spec.ports().getFirst(), p.rot) + 0.5)};
    }

    private static int bob() {
        return (int) Math.round(2.5 + 2.5 * Math.sin(System.currentTimeMillis() / 160.0));
    }

    private void pointDown(GuiGraphics g, int x, int y) {
        UiTheme.sprite(g, "arrow_down", x - 8, y - 17 - bob(), 16, 16);
    }

    private void pointAt(GuiGraphics g, Rect r) {
        if (r != null) {
            UiTheme.drawOutline(g, r.x - 1, r.y - 1, r.w + 2, r.h + 2, UiTheme.SIGNAL);
            UiTheme.drawOutline(g, r.x - 2, r.y - 2, r.w + 4, r.h + 4, UiTheme.SIGNAL);
            UiTheme.sprite(g, "arrow_left", r.x + r.w + 2 + bob(), r.y + (r.h - 16) / 2, 16, 16);
        }
    }

    private void renderLesson(GuiGraphics g, int mouseX, int mouseY) {
        int step = Math.max(1, lessonStep);
        String type = step == 1 ? "switch" : "led";
        String key = Integer.toString(step);
        if (step <= 2) {
            if (type.equals(model.placingType())) {
                key += ".drop";
                Design d = model.design();
                int gx = d.width * (step == 1 ? 1 : 3) / 4 - 2, gy = d.height / 2 - 1;
                PartSpec spec = Parts.get(type);
                int x0 = CircuitRenderer.toScreenX(viewX, camX, zoom, gx), y0 = CircuitRenderer.toScreenY(viewY, camY, zoom, gy);
                int x1 = CircuitRenderer.toScreenX(viewX, camX, zoom, gx + spec.width(0)), y1 = CircuitRenderer.toScreenY(viewY, camY, zoom, gy + spec.height(0));
                if (model.canPlace(type, gx, gy, 0)) {
                    g.fill(x0, y0, x1, y1, 0x33FFC24A);
                    UiTheme.drawOutline(g, x0, y0, x1 - x0, y1 - y0, UiTheme.SIGNAL);
                    pointDown(g, (x0 + x1) / 2, y0);
                }
            } else {
                Rect card = places.get("part." + type);
                pointAt(g, card != null ? card : places.get(paletteOpen ? "group." + (step == 1 ? Group.INPUT : Group.OUTPUT) : "palette"));
            }
        } else if (step == 3) {
            int[] a = pinPlace(lessonPart(true)), b = pinPlace(lessonPart(false));
            if (wireStartX >= 0) {
                pointDown(g, b[0], b[1] - 3);
            } else {
                // a hand that draws the wire again and again
                double t = Math.min(1, System.currentTimeMillis() % 2000 / 1400.0);
                for (int i = 0; i <= 12 * t; i++) {
                    int x = a[0] + (b[0] - a[0]) * i / 12, y = a[1] + (b[1] - a[1]) * i / 12;
                    g.fill(x - 1, y - 1, x + 2, y + 2, UiTheme.SIGNAL);
                }
                UiTheme.sprite(g, "arrow_down", a[0] + (int) ((b[0] - a[0]) * t) - 8, a[1] + (int) ((b[1] - a[1]) * t) - 19, 16, 16);
            }
        } else if (step == 4) {
            if (!simRunning) {
                key += ".run";
                pointAt(g, places.get("run"));
            } else {
                Part p = model.design().parts.get(lessonPart(true));
                PartSpec spec = Parts.resolve(p, ClientDesigns.INSTANCE);
                pointDown(g, CircuitRenderer.toScreenX(viewX, camX, zoom, p.x + spec.width(p.rot) / 2.0), CircuitRenderer.toScreenY(viewY, camY, zoom, p.y));
            }
        }

        int w = Math.min(viewW - 12, 220);
        List<FormattedCharSequence> lines = this.font.split(Component.translatable("editor.create_circuit.lesson." + key), w - 14);
        int h = 21 + 10 * lines.size();
        Rect r = new Rect(viewX + (viewW - w) / 2, viewY + 5, w, h);
        covers.add(r);
        UiTheme.drawModal(g, r.x, r.y, w, h);
        Component title = step == 5 ? Component.translatable("editor.create_circuit.lesson.done")
                : Component.translatable("editor.create_circuit.lesson.step", step, 4);
        g.drawString(this.font, title, r.x + 7, r.y + 6, UiTheme.BRASS_LIGHT, false);
        for (int i = 0; i < lines.size(); i++) {
            g.drawString(this.font, lines.get(i), r.x + 7, r.y + 18 + i * 10, UiTheme.TEXT, false);
        }
        String close = Component.translatable("editor.create_circuit.lesson." + (step == 5 ? "ok" : "skip")).getString();
        int bw = this.font.width(close) + 10;
        addBtn(g, r.x + w - bw - 3, r.y + 3, bw, 13, close, step == 5, true, null, mouseX, mouseY, this::endLesson);
    }

    // layout & camera

    private void setAdvanced(boolean on) {
        advanced = on;
        ClientConfig.remember(ClientConfig.ADVANCED_EDITOR, on);
        if (!on) {
            model.setTool(EditorModel.Tool.SELECT);
            model.setActiveLayer(Design.TOP);
        }
    }

    private boolean covered(double x, double y) {
        return covers.stream().anyMatch(r -> r.contains(x, y));
    }

    /** Puts the settings of the selected part beside it: under it if there is room, as wires leave at its sides. */
    private void placeBubble() {
        propW = 0;
        Part part = model.selectedPart();
        if (liveMode || part == null || model.placingType() != null || wireStartX >= 0 || draggingParts && dragMoved) {
            return;
        }
        PartSpec spec = Parts.resolve(part, ClientDesigns.INSTANCE);
        int x0 = CircuitRenderer.toScreenX(viewX, camX, zoom, part.x), y0 = CircuitRenderer.toScreenY(viewY, camY, zoom, part.y);
        int x1 = CircuitRenderer.toScreenX(viewX, camX, zoom, part.x + (spec == null ? 4 : spec.width(part.rot)));
        int y1 = CircuitRenderer.toScreenY(viewY, camY, zoom, part.y + (spec == null ? 3 : spec.height(part.rot)));
        int right = viewX + viewW, bottom = viewY + viewH;
        if (x1 < viewX || x0 > right || y1 < viewY || y0 > bottom) {
            return;
        }
        int settings = settingsHeight(part);
        propW = 136;
        propH = 19 + (namesPart(part) ? 18 : 0) + (settings > 0 ? settings + 4 : 0);
        propX = Math.clamp((x0 + x1 - propW) / 2, viewX + 3, Math.max(viewX + 3, right - propW - 3));
        if (y1 + 7 + propH <= bottom) {
            propY = y1 + 7;
        } else if (y0 - 15 - propH >= viewY) {
            propY = y0 - 15 - propH;
        } else {
            propY = Math.max(viewY + 3, Math.min(y0, bottom - propH - 3));
            propX = x1 + 7 + propW <= right ? x1 + 7 : Math.max(viewX + 3, x0 - 7 - propW);
        }
    }

    /** A name matters for the parts that are told apart by it; the others can have one as well. */
    private boolean namesPart(Part part) {
        return advanced || !part.label.isEmpty() || part.isChip() || part.type.startsWith("tag") || part.type.startsWith("pin_")
                || labelBox != null && labelBox.isFocused();
    }

    /** Height of what {@link #renderPropertyPanel} draws for a part under its name. */
    private static int settingsHeight(Part part) {
        return switch (part.type) {
            case "clock" -> 36;
            case "delay", "pulse", "button", "rs_in", "rs_out", "rs_ain", "rs_aout", "speed_out", "bus_in", "bus_out", "data_in", "msg_in", "msg_out", "code_in", "code_out", "led",
                 "diode_led", "battery", "resistor", "pot", "capacitor", "buzzer", "threshold", "const8", "dial" -> 26;
            case "sensor" -> 52;
            case "hysteresis" -> 54;
            case "const1" -> 16;
            case "mcu" -> 46;
            case "rom" -> 30;
            case "link_in", "link_out", "link_aout" -> 51;
            default -> !part.isChip() ? 0 : ClientDesigns.INSTANCE.design(part.chipRef()) == null ? 10 : 41;
        };
    }

    // layout & camera

    private void computeLayout() {
        boolean narrow = this.width < 520;
        palW = liveMode ? 0 : (paletteOpen ? (narrow ? 112 : 132) : 14);

        palX = 0;
        palY = topH;
        palH = this.height - topH - botH;

        viewX = palW;
        viewY = topH;
        viewW = Math.max(40, this.width - palW);
        viewH = Math.max(40, this.height - topH - botH);

        placeBubble();

        if (searchBox != null) {
            searchBox.setX(palX + 4);
            searchBox.setY(palY + 4);
            searchBox.setWidth(Math.max(30, palW - 23));
            searchBox.visible = !liveMode && paletteOpen && modal == ModalKind.NONE;
        }
        if (labelBox != null) {
            labelBox.setX(propX + 4);
            labelBox.setY(propY + 18);
            labelBox.setWidth(Math.max(30, propW - 8));
            labelBox.visible = propW > 0 && namesPart(model.selectedPart()) && modal == ModalKind.NONE;
        }
        if (nameBox != null) {
            nameBox.visible = modal == ModalKind.PROJECT;
        }
    }

    public void fitView() {
        computeLayout();
        Design d = model.design();
        double zx = (viewW - 16.0) / Math.max(1, d.width);
        double zy = (viewH - 16.0) / Math.max(1, d.height);
        zoom = Math.clamp(Math.min(zx, zy), 4.0, 24.0);
        camX = (d.width - viewW / zoom) / 2.0;
        camY = (d.height - viewH / zoom) / 2.0;
    }

    private void centerOn(int gx, int gy) {
        camX = gx + 0.5 - (viewW / zoom) / 2.0;
        camY = gy + 0.5 - (viewH / zoom) / 2.0;
    }

    private void syncLabelBox() {
        int idx = model.selectedIndex();
        if (idx != labelBoundPart) {
            labelBoundPart = idx;
            Part p = model.selectedPart();
            if (labelBox != null) {
                labelBox.setValue(p == null ? "" : p.label);
            }
        }
    }

    // rendering

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (!liveMode && compiledVersion != model.version()) {
            recompile(); // clicks and loaded drafts change the design between ticks; the old netlist may have another size
        }
        computeLayout();
        syncLabelBox();
        if (wireVersion != model.version()) {
            wire = Set.of();
        }
        boolean underCover = covered(mouseX, mouseY);
        frameButtons.clear();
        covers.clear();
        places.clear();
        hoveredTooltip = null;
        hoveredPartType = null;

        int hoverGx = CircuitRenderer.toGridX(viewX, camX, zoom, mouseX);
        int hoverGy = CircuitRenderer.toGridY(viewY, camY, zoom, mouseY);
        boolean inCanvas = modal == ModalKind.NONE && !underCover && mouseX >= viewX && mouseY >= viewY
                && mouseX < viewX + viewW && mouseY < viewY + viewH;

        if (!liveMode && wireStartX >= 0 && inCanvas && model.design().inside(hoverGx, hoverGy)) {
            if (hoverGx != wirePreviewEndX || hoverGy != wirePreviewEndY) {
                wirePreviewEndX = hoverGx;
                wirePreviewEndY = hoverGy;
                int[] end = model.snapToPin(hoverGx, hoverGy);
                wirePreview = model.previewRoute(wireStartX, wireStartY, end[0], end[1]);
            }
        } else if (wireStartX < 0) {
            wirePreview = null;
        }

        if (liveMode && !liveLoaded) {
            g.fill(viewX, viewY, viewX + viewW, viewY + viewH, UiTheme.PANEL_DEEP);
            String loading = Component.translatable("editor.create_circuit.live.loading").getString();
            g.drawString(this.font, loading, viewX + (viewW - this.font.width(loading)) / 2,
                    viewY + viewH / 2 - 4, UiTheme.BRASS_LIGHT, false);
        } else {
            CircuitRenderer.LiveState liveState = liveMode
                    ? CircuitRenderer.fromLivePorts(netlist, livePorts, liveScreens)
                    : CircuitRenderer.fromSim(sim);
            int[] selRect = marqueeSelecting ? new int[]{marqueeX0, marqueeY0, marqueeX1, marqueeY1} : null;
            boolean canPlace = model.placingType() != null && inCanvas
                    && model.canPlace(model.placingType(), hoverGx, hoverGy, model.placingRot());
            CircuitRenderer.render(g, this.font, viewX, viewY, viewW, viewH, camX, camY, zoom,
                    model.design(), ClientDesigns.INSTANCE, netlist, liveState,
                    model.activeLayer(), !liveMode,
                    liveMode ? Set.of() : model.selected(),
                    inCanvas ? hoverGx : -1, inCanvas ? hoverGy : -1,
                    wirePreview,
                    model.placingType(), model.placingRot(), canPlace,
                    selRect, focusX, focusY, focusTicks);
        }

        if (!liveMode) {
            renderWireHelp(g, mouseX, mouseY, inCanvas ? model.hitPort(hoverGx, hoverGy) : null);
        }

        if (!liveMode && model.design().rules.length > 0 && modal == ModalKind.NONE) {
            renderRulesBanner(g, mouseX, mouseY);
        }

        if (!liveMode && issuesOpen && modal == ModalKind.NONE && netlist != null && !netlist.issues.isEmpty()) {
            renderIssueDrawer(g, mouseX, mouseY);
        }

        if (propW > 0) {
            renderPropertyPanel(g, mouseX, mouseY);
        }
        renderTopBar(g, mouseX, mouseY);
        if (!liveMode) {
            renderPalette(g, mouseX, mouseY);
        }
        renderBottomBar(g, mouseX, mouseY, inCanvas ? hoverGx : -1, inCanvas ? hoverGy : -1);

        if (!liveMode && hintVisible && modal == ModalKind.NONE) {
            renderLesson(g, mouseX, mouseY);
        }

        if (searchBox.visible) {
            searchBox.render(g, mouseX, mouseY, partialTick);
        }
        if (labelBox.visible) {
            labelBox.render(g, mouseX, mouseY, partialTick);
        }

        if (modal == ModalKind.CODE && codeModal != null) {
            codeModal.render(g, this.font, this.width, this.height, mouseX, mouseY);
        } else if (modal == ModalKind.PROJECT) {
            renderProjectModal(g, mouseX, mouseY, partialTick);
        } else if (modal == ModalKind.PRINT) {
            renderPrintModal(g, mouseX, mouseY);
        }

        if (modal == ModalKind.NONE && inCanvas && model.design().inside(hoverGx, hoverGy)) {
            int hitIdx = model.hitPart(hoverGx, hoverGy);
            if (hitIdx >= 0) {
                Part hp = model.design().parts.get(hitIdx);
                if (!hp.isChip() && Parts.get(hp.type) != null) {
                    hoveredPartType = hp.type;
                }
            }
        }
        if (modal == ModalKind.NONE && inCanvas && hoveredTooltip == null && model.design().inside(hoverGx, hoverGy)) {
            renderCanvasTooltip(g, mouseX, mouseY, hoverGx, hoverGy);
        } else if (hoveredTooltip != null && modal == ModalKind.NONE) {
            g.renderTooltip(this.font, Component.literal(hoveredTooltip), mouseX, mouseY);
        }
    }

    private void addBtn(GuiGraphics g, int x, int y, int w, int h, String label,
                        boolean active, boolean enabled, String tooltip, int mouseX, int mouseY, Runnable action) {
        Rect r = new Rect(x, y, w, h);
        boolean hov = modal == ModalKind.NONE && r.contains(mouseX, mouseY);
        UiTheme.drawButton(g, this.font, x, y, w, h, label, active, hov, enabled);
        if (enabled) {
            frameButtons.add(new ButtonHit(r, action, tooltip));
        }
        if (hov && tooltip != null && !tooltip.isEmpty()) {
            hoveredTooltip = tooltip;
        }
    }

    private void addIcon(GuiGraphics g, int x, int y, int w, int h, String icon, boolean active, boolean enabled,
                         String tooltip, int mouseX, int mouseY, Runnable action) {
        addBtn(g, x, y, w, h, "", active, enabled, tooltip, mouseX, mouseY, action);
        UiTheme.icon(g, icon, x + (w - 12) / 2, y + (h - 12) / 2, UiTheme.buttonText(active, enabled));
    }

    /** A picture, and its name when there is room; returns the width. */
    private int addTool(GuiGraphics g, int x, String icon, String key, boolean named, boolean active, boolean enabled,
                        int mouseX, int mouseY, Runnable action) {
        String name = Component.translatable("editor.create_circuit." + key).getString();
        int w = toolWidth(name, named), y = 2, h = topH - 5;
        String tip = Component.translatable("editor.create_circuit." + key + ".tip").getString();
        addBtn(g, x, y, w, h, "", active, enabled, tip, mouseX, mouseY, action);
        UiTheme.icon(g, icon, x + 3, y + (h - 12) / 2, UiTheme.buttonText(active, enabled));
        if (named) {
            g.drawString(this.font, name, x + 18, y + (h - 7) / 2, UiTheme.buttonText(active, enabled), false);
        }
        return w;
    }

    private int toolWidth(String name, boolean named) {
        return named ? this.font.width(name) + 23 : 18;
    }

    private void renderTopBar(GuiGraphics g, int mouseX, int mouseY) {
        UiTheme.drawFrame(g, 0, 0, this.width, topH);
        int x = 4;
        int y = 2;
        int h = topH - 5;

        if (liveMode) {
            String titleStr = liveRef != null && !liveRef.name().isEmpty() ? liveRef.name()
                    : Component.translatable("editor.create_circuit.live.title").getString();
            g.drawString(this.font, titleStr, x + 2, y + 4, UiTheme.BRASS_LIGHT, false);
            x += this.font.width(titleStr) + 12;

            addBtn(g, x, y, this.font.width(Component.translatable("editor.create_circuit.fit")) + 10, h, Component.translatable("editor.create_circuit.fit").getString(),
                    false, true, Component.translatable("editor.create_circuit.fit.tip").getString(),
                    mouseX, mouseY, this::fitView);

            // Status badge on right
            String stKey = "status.create_circuit." + liveStatus.name().toLowerCase(Locale.ROOT);
            String stText = Component.translatable(stKey).getString();
            int sw = this.font.width(stText) + 16;
            int sx = this.width - sw - 6;
            int col = liveStatus == BoardRunner.Status.OK ? UiTheme.OK
                    : (liveStatus == BoardRunner.Status.NO_POWER || liveStatus == BoardRunner.Status.OSCILLATING)
                    ? UiTheme.WARN : UiTheme.ERROR;
            g.fill(sx, y + 1, sx + sw, y + h - 1, col);
            UiTheme.drawOutline(g, sx, y + 1, sw, h - 2, UiTheme.TEXT_DARK);
            String icon = liveStatus == BoardRunner.Status.OK ? "*" : "!";
            g.drawString(this.font, icon + " " + stText, sx + 4, y + 4, UiTheme.TEXT_DARK, false);
            return;
        }

        String layerKey = model.activeLayer() == Design.TOP ? "layer.top" : "layer.bot";
        String runKey = simRunning ? "sim.pause" : "sim.run";
        List<String> keys = new ArrayList<>(List.of("file", runKey, "advanced", "print"));
        if (advanced) {
            keys.addAll(List.of("tool.select", "tool.wire", "tool.trace", "tool.via", "tool.erase", layerKey, "sim.step", "sim.reset", "fit"));
        }
        int all = 3 * 19 + 40;
        for (String key : keys) {
            all += toolWidth(Component.translatable("editor.create_circuit." + key).getString(), true) + 2;
        }
        // on a narrow screen only the tool in use keeps its name
        boolean named = all <= this.width;

        x += addTool(g, x, "file", "file", true, modal == ModalKind.PROJECT, true, mouseX, mouseY, () -> {
            modal = ModalKind.PROJECT;
            confirmDeleteDraft = null;
            nameBox.setValue(activeDraftName);
        }) + 6;
        addIcon(g, x, y, 18, h, "undo", false, model.canUndo(), Component.translatable("editor.create_circuit.undo").getString(),
                mouseX, mouseY, model::undo);
        x += 19;
        addIcon(g, x, y, 18, h, "redo", false, model.canRedo(), Component.translatable("editor.create_circuit.redo").getString(),
                mouseX, mouseY, model::redo);
        x += 24;

        String run = Component.translatable("editor.create_circuit." + runKey).getString();
        boolean runNamed = named || !advanced;
        int rw = toolWidth(run, runNamed);
        places.put("run", new Rect(x, y, rw, h));
        addBtn(g, x, y, rw, h, "", simRunning, true, Component.translatable("editor.create_circuit.sim.run.tip").getString(),
                mouseX, mouseY, () -> simRunning = !simRunning);
        UiTheme.icon(g, simRunning ? "pause" : "run", x + 3, y + (h - 12) / 2, UiTheme.buttonText(simRunning, true));
        if (runNamed) {
            g.drawString(this.font, run, x + 18, y + (h - 7) / 2, UiTheme.buttonText(simRunning, true), false);
        }
        x += rw + 1;

        if (advanced) {
            x += addTool(g, x, "step", "sim.step", named, false, true, mouseX, mouseY, () -> {
                simRunning = false;
                if (sim != null) {
                    sim.step();
                }
            }) + 1;
            x += addTool(g, x, "reset", "sim.reset", named, false, true, mouseX, mouseY, () -> {
                if (sim != null) {
                    sim.reset();
                }
            }) + 6;
            for (EditorModel.Tool t : EditorModel.Tool.values()) {
                String id = t.name().toLowerCase(Locale.ROOT);
                boolean active = model.tool() == t && model.placingType() == null;
                x += addTool(g, x, id, "tool." + id, named || active, active, true, mouseX, mouseY, () -> {
                    model.setTool(t);
                    wireStartX = -1;
                }) + 1;
            }
            x += 5;
            String layer = Component.translatable("editor.create_circuit." + layerKey).getString();
            int lw = toolWidth(layer, named);
            addBtn(g, x, y, lw, h, "", false, true, Component.translatable("editor.create_circuit.layer.tip").getString(),
                    mouseX, mouseY, model::toggleLayer);
            UiTheme.icon(g, "layer", x + 3, y + (h - 12) / 2, model.activeLayer() == Design.TOP ? 0xFFE58F55 : 0xFF6FB2DA);
            if (named) {
                g.drawString(this.font, layer, x + 18, y + (h - 7) / 2, UiTheme.TEXT, false);
            }
            x += lw + 1;
            addTool(g, x, "fit", "fit", named, false, true, mouseX, mouseY, this::fitView);
        }

        int right = this.width - 4 - toolWidth(Component.translatable("editor.create_circuit.print").getString(), true);
        addTool(g, right, "print", "print", true, false, true, mouseX, mouseY, () -> modal = ModalKind.PRINT);
        right -= 6 + toolWidth(Component.translatable("editor.create_circuit.advanced").getString(), named || !advanced);
        addTool(g, right, "more", "advanced", named || !advanced, advanced, true, mouseX, mouseY, () -> setAdvanced(!advanced));
        right -= 19;
        addIcon(g, right, y, 18, h, "help", false, true, Component.translatable("editor.create_circuit.lesson.again").getString(),
                mouseX, mouseY, this::startLesson);
    }

    private void renderPalette(GuiGraphics g, int mouseX, int mouseY) {
        UiTheme.drawPanel(g, palX, palY, palW, palH);
        if (!paletteOpen) {
            Rect r = new Rect(palX + 1, palY + 2, 12, 16);
            places.put("palette", r);
            addBtn(g, r.x, r.y, r.w, r.h, ">", false, true,
                    Component.translatable("editor.create_circuit.palette.open").getString(),
                    mouseX, mouseY, () -> paletteOpen = true);
            return;
        }
        addBtn(g, palX + palW - 17, palY + 4, 13, 14, "<", false, true,
                Component.translatable("editor.create_circuit.palette.close").getString(),
                mouseX, mouseY, () -> paletteOpen = false);

        String query = searchBox.getValue().trim().toLowerCase(Locale.ROOT);
        int half = (palW - 10) / 2;
        for (Group each : Group.values()) {
            int i = each.ordinal();
            Rect r = new Rect(palX + 4 + i % 2 * (half + 2), palY + 22 + i / 2 * 17, half, 16);
            places.put("group." + each, r);
            addBtn(g, r.x, r.y, r.w, r.h, Component.translatable("editor.create_circuit.group." + each.name().toLowerCase(Locale.ROOT)).getString(),
                    group == each && query.isEmpty(), true, null, mouseX, mouseY, () -> {
                        group = each;
                        paletteTab = null;
                        paletteScroll = 0;
                        searchBox.setValue("");
                    });
        }
        int y = palY + 60;
        int bottom = palY + palH - 4;
        if (query.isEmpty() && group != Group.ALL) {
            renderCards(g, y, bottom, half, mouseX, mouseY);
            return;
        }

        if (query.isEmpty() && paletteTab != null) {
            String name = Component.translatable("editor.create_circuit.cat." + paletteTab.name().toLowerCase(Locale.ROOT)).getString();
            addBtn(g, palX + 4, y, palW - 8, 15, "< " + name, false, true, Component.translatable("editor.create_circuit.palette.back").getString(),
                    mouseX, mouseY, () -> {
                        paletteTab = null;
                        paletteScroll = 0;
                    });
            y += 18;
        }
        UiTheme.drawWell(g, palX + 3, y, palW - 6, bottom - y);
        y += 2;
        if (query.isEmpty() && paletteTab == PaletteTab.CHIPS) {
            boolean hasPins = !Parts.pins(model.design(), false).isEmpty() || !Parts.pins(model.design(), true).isEmpty();
            addBtn(g, palX + 5, y, palW - 10, 15,
                    Component.translatable("editor.create_circuit.chip.package").getString(),
                    false, hasPins,
                    Component.translatable(hasPins ? "editor.create_circuit.chip.package.tip" : "editor.create_circuit.chip.need_pins").getString(),
                    mouseX, mouseY, this::packageCurrentAsChip);
            y += 17;
        }

        chipRows.clear();
        List<PaletteEntry> entries = collectPaletteEntries(query);
        int rowH = 18;
        int visibleRows = Math.max(1, (bottom - y - 2) / (rowH + 1));
        paletteScroll = Math.clamp(paletteScroll, 0, Math.max(0, entries.size() - visibleRows));
        for (int i = paletteScroll; i < Math.min(entries.size(), paletteScroll + visibleRows); i++) {
            PaletteEntry e = entries.get(i);
            boolean active = e.partType != null && e.partType.equals(model.placingType());
            hoverPart(e.partType, new Rect(palX + 5, y, palW - 10, rowH), mouseX, mouseY);
            Rect row = new Rect(palX + 5, y, palW - 10, rowH);
            addBtn(g, row.x, row.y, row.w, row.h, "", active, true, e.tooltip, mouseX, mouseY, e.onClick);
            if (paletteTab == PaletteTab.CHIPS && Screens.CHIPS.containsKey(e.label)) {
                chipRows.put(e.label, row);
            }
            UiTheme.sprite(g, "part/" + e.icon, palX + 7, y + 1, 16, 16);
            PartSpec spec = e.partType == null ? null : Parts.get(e.partType);
            if (e.icon.equals("chip") && spec != null) {
                // parts without a picture of their own carry the colour of their kind
                g.fill(palX + 12, y + 7, palX + 18, y + 11, CircuitRenderer.categoryAccent(spec));
            }
            g.drawString(this.font, cut(e.label, palW - 34), palX + 26, y + 5, UiTheme.buttonText(active, true), false);
            y += rowH + 1;
        }
        if (entries.size() > visibleRows) {
            int track = visibleRows * (rowH + 1) - 1, top = y - track - 1;
            int size = Math.max(8, track * visibleRows / entries.size());
            int at = top + (track - size) * paletteScroll / (entries.size() - visibleRows);
            g.fill(palX + palW - 5, at, palX + palW - 3, at + size, UiTheme.BRASS);
        }
    }

    /** The picture cards of the open group. */
    private void renderCards(GuiGraphics g, int y0, int bottom, int cardW, int mouseX, int mouseY) {
        int cardH = 34;
        int rows = Math.max(1, (bottom - y0 + 2) / (cardH + 2));
        paletteScroll = Math.clamp(paletteScroll, 0, Math.max(0, (group.parts.size() + 1) / 2 - rows));
        for (int i = paletteScroll * 2; i < Math.min(group.parts.size(), (paletteScroll + rows) * 2); i++) {
            String type = group.parts.get(i);
            Rect r = new Rect(palX + 4 + i % 2 * (cardW + 2), y0 + (i / 2 - paletteScroll) * (cardH + 2), cardW, cardH);
            places.put("part." + type, r);
            hoverPart(type, r, mouseX, mouseY);
            boolean active = type.equals(model.placingType());
            PartSpec spec = Parts.get(type);
            PaletteEntry e = partEntry(spec, Component.translatable("part.create_circuit." + type).getString(),
                    Component.translatable("part.create_circuit." + type + ".desc").getString());
            addBtn(g, r.x, r.y, r.w, r.h, "", active, true, e.tooltip, mouseX, mouseY, e.onClick);
            UiTheme.sprite(g, "part/" + type, r.x + (cardW - 16) / 2, r.y + 4, 16, 16);
            String name = this.font.plainSubstrByWidth(Component.translatable("editor.create_circuit.short." + type).getString(), cardW - 2);
            g.drawString(this.font, name, r.x + (cardW - this.font.width(name) + 1) / 2, r.y + 23, UiTheme.buttonText(active, true), false);
        }
    }

    /** Shortened with a mark, so nobody takes half a name for the whole. */
    private String cut(String text, int width) {
        return this.font.width(text) <= width ? text : this.font.plainSubstrByWidth(text, width - this.font.width("...")) + "...";
    }

    private void hoverPart(String type, Rect r, int mouseX, int mouseY) {
        if (modal == ModalKind.NONE && r.contains(mouseX, mouseY) && type != null && Parts.get(type) != null) {
            hoveredPartType = type;
        }
    }

    /** Parts with a picture of their own in textures/gui/sprites/part. */
    private static final Set<String> PICTURES = Set.of("switch", "button", "clock", "sensor", "rs_in", "rs_out", "dial", "and", "nand", "or", "nor",
            "xor", "xnor", "not", "toggle", "latch", "delay", "pulse", "threshold", "led", "diode_led", "buzzer", "hex", "speed_out", "link_out",
            "link_in", "battery", "ground", "resistor", "pot", "capacitor", "diode", "npn", "pnp", "mcu", "ram", "terminal", "pixels", "keyboard",
            "msg_out", "msg_in", "code_out", "code_in");

    /** Whether textures/gui/sprites/part has a picture for this part. */
    public static boolean hasPicture(String part) {
        return PICTURES.contains(part);
    }

    private record PaletteEntry(String partType, String icon, String label, String tooltip, Runnable onClick) {
    }

    private List<PaletteEntry> collectPaletteEntries(String query) {
        List<PaletteEntry> out = new ArrayList<>();
        if (!query.isEmpty()) {
            for (PartSpec spec : Parts.all()) {
                String name = Component.translatable("part.create_circuit." + spec.id()).getString();
                String desc = Component.translatable("part.create_circuit." + spec.id() + ".desc").getString();
                if (spec.id().contains(query) || name.toLowerCase(Locale.ROOT).contains(query)
                        || desc.toLowerCase(Locale.ROOT).contains(query)) {
                    out.add(partEntry(spec, name, desc));
                }
            }
            for (String id : Examples.ids()) {
                String title = Component.translatable("example.create_circuit." + id).getString().toLowerCase(Locale.ROOT);
                PaletteEntry e = exampleEntry(id);
                if (title.contains(query) || e.label.toLowerCase(Locale.ROOT).contains(query)) {
                    out.add(e);
                }
            }
            return out;
        }

        if (paletteTab == null) {
            for (PaletteTab tab : PaletteTab.values()) {
                String icon = switch (tab) {
                    case LOGIC -> "and";
                    case WIRING -> "wiring";
                    case MEMORY -> "ram";
                    case MATH -> "math";
                    case TIME -> "clock";
                    case PANEL -> "switch";
                    case ANALOG -> "battery";
                    case WORLD -> "rs_in";
                    case LINK -> "msg_out";
                    case COMPUTER -> "mcu";
                    case CHIPS -> "chip";
                    case EXAMPLES -> "examples";
                };
                out.add(new PaletteEntry(null, icon, Component.translatable("editor.create_circuit.cat." + tab.name().toLowerCase(Locale.ROOT)).getString(), null, () -> {
                    paletteTab = tab;
                    paletteScroll = 0;
                }));
            }
            return out;
        }

        if (paletteTab == PaletteTab.EXAMPLES) {
            Examples.ids().forEach(id -> out.add(exampleEntry(id)));
            return out;
        }

        if (paletteTab == PaletteTab.CHIPS) {
            // Built-in full_adder chip + player-packaged chips
            String faRef = Examples.PREFIX + "full_adder";
            out.add(chipEntry(faRef, "Full adder"));
            Screens.CHIPS.forEach((name, id) -> out.add(chipEntry(id, name)));
            return out;
        }

        for (PartSpec spec : Parts.all()) {
            if (spec.category() == paletteTab.category) {
                String name = Component.translatable("part.create_circuit." + spec.id()).getString();
                String desc = Component.translatable("part.create_circuit." + spec.id() + ".desc").getString();
                out.add(partEntry(spec, name, desc));
            }
        }
        return out;
    }

    private PaletteEntry exampleEntry(String id) {
        Design ex = Examples.get(id);
        String name = Component.translatableWithFallback("example.create_circuit." + id, ex != null && !ex.name.isEmpty() ? ex.name : id).getString();
        String tip = Component.translatable("editor.create_circuit.example.tip", name).getString();
        return new PaletteEntry(null, "examples", name, tip, () -> loadExample(id));
    }

    private PaletteEntry partEntry(PartSpec spec, String name, String desc) {
        String tip = name + " (" + spec.cost() + ") - " + desc;
        return new PaletteEntry(spec.id(), PICTURES.contains(spec.id()) ? spec.id() : "chip", name, tip, () -> model.startPlacing(spec.id()));
    }

    private PaletteEntry chipEntry(String chipRef, String name) {
        String type = Parts.CHIP_PREFIX + chipRef;
        String tip = Component.translatable(chipRef.equals(Screens.CHIPS.get(name)) ? "editor.create_circuit.chip.own_tip"
                : "editor.create_circuit.chip.place_tip", name).getString();
        return new PaletteEntry(type, "chip", name, tip, () -> model.startPlacing(type));
    }

    private void packageCurrentAsChip() {
        Design d = model.design();
        if (Parts.pins(d, false).isEmpty() && Parts.pins(d, true).isEmpty()) {
            showToast(false, Component.translatable("editor.create_circuit.chip.need_pins").getString());
            return;
        }
        if (netlist != null && netlist.hasErrors()) {
            showToast(false, Component.translatable("editor.create_circuit.chip.has_errors").getString());
            return;
        }
        String name = activeDraftName.isBlank() ? "Chip" : activeDraftName;
        d.name = name;
        String id = ClientDesigns.INSTANCE.add(d);
        Screens.CHIPS.put(name, id);
        if (pos != null) {
            Net.saveChip(pos, name, d, ClientDesigns.INSTANCE);
        }
        showToast(true, Component.translatable("editor.create_circuit.chip.packaged", name).getString());
    }

    // wires

    /** Shows that a wire starts at the pin under the mouse, and the wire that was clicked with its bin. */
    private void renderWireHelp(GuiGraphics g, int mouseX, int mouseY, EditorModel.PortHit pin) {
        g.enableScissor(viewX, viewY, viewX + viewW, viewY + viewH);
        if (pin != null && model.tool() == EditorModel.Tool.SELECT && model.placingType() == null) {
            int x = CircuitRenderer.toScreenX(viewX, camX, zoom, pin.x() + 0.5), y = CircuitRenderer.toScreenY(viewY, camY, zoom, pin.y() + 0.5);
            int r = Math.max(4, (int) (zoom * 0.5));
            UiTheme.drawOutline(g, x - r, y - r, r * 2, r * 2, UiTheme.SIGNAL);
            UiTheme.drawOutline(g, x - r - 1, y - r - 1, r * 2 + 2, r * 2 + 2, UiTheme.SIGNAL_GLOW);
        }
        for (EditorModel.Link w : wire) {
            int x = CircuitRenderer.toScreenX(viewX, camX, zoom, w.x() + 0.5), y = CircuitRenderer.toScreenY(viewY, camY, zoom, w.y() + 0.5);
            int x1 = CircuitRenderer.toScreenX(viewX, camX, zoom, w.x() + Design.DX[w.dir()] + 0.5);
            int y1 = CircuitRenderer.toScreenY(viewY, camY, zoom, w.y() + Design.DY[w.dir()] + 0.5);
            g.fill(x - 1, y - 1, x1 + 1, y1 + 1, 0xFFFFFFFF);
        }
        g.disableScissor();
        if (!wire.isEmpty() && modal == ModalKind.NONE) {
            String name = Component.translatable("editor.create_circuit.wire.delete").getString();
            int w = this.font.width(name) + 24;
            int x = CircuitRenderer.toScreenX(viewX, camX, zoom, wireGx + 0.5) - w / 2, y = CircuitRenderer.toScreenY(viewY, camY, zoom, wireGy + 1) + 5;
            Rect r = new Rect(Math.clamp(x, viewX + 3, Math.max(viewX + 3, viewX + viewW - w - 3)), Math.clamp(y, viewY + 3, viewY + viewH - 20), w, 17);
            covers.add(r);
            addBtn(g, r.x, r.y, r.w, r.h, "", false, true, null, mouseX, mouseY, this::deleteWire);
            UiTheme.icon(g, "trash", r.x + 3, r.y + 2, UiTheme.TEXT);
            g.drawString(this.font, name, r.x + 18, r.y + 5, UiTheme.TEXT, false);
        }
    }

    private void deleteWire() {
        model.removeWire(wire);
        wire = Set.of();
    }

    // settings of the selected part

    private void renderPropertyPanel(GuiGraphics g, int mouseX, int mouseY) {
        Part part = model.selectedPart();
        if (part == null) {
            return;
        }
        covers.add(new Rect(propX, propY, propW, propH));
        UiTheme.drawModal(g, propX, propY, propW, propH);

        int x = propX + 4;
        int w = propW - 8;
        int y = propY + 4;

        String title = part.isChip()
                ? (part.label.isEmpty() ? Component.translatable("editor.create_circuit.cat.chips").getString() : part.label)
                : Component.translatable("part.create_circuit." + part.type).getString();
        g.drawString(this.font, this.font.plainSubstrByWidth(title, w - 36), x, y + 2, UiTheme.BRASS_LIGHT, false);

        addIcon(g, propX + propW - 36, y - 1, 16, 14, "rotate", false, true,
                Component.translatable("editor.create_circuit.prop.rotate").getString(),
                mouseX, mouseY, model::rotateSelected);
        addIcon(g, propX + propW - 19, y - 1, 16, 14, "trash", false, true,
                Component.translatable("editor.create_circuit.prop.delete").getString(),
                mouseX, mouseY, model::deleteSelected);
        y = propY + (namesPart(part) ? 38 : 20);

        switch (part.type) {
            case "clock" -> {
                String hz = formatClockRate(part.param);
                g.drawString(this.font, Component.translatable("editor.create_circuit.prop.clock"), x, y, UiTheme.TEXT_MUTED, false);
                y += 10;
                g.drawString(this.font, hz, x, y, UiTheme.SIGNAL, false);
                y += 12;
                drawStepper(g, x, y, w, part.param, -64, 200, 1, 10, mouseX, mouseY, v -> {
                    int fixed = v == 0 ? (part.param < 0 ? 1 : -1) : v;
                    model.mutateSelectedPart(p -> p.param = fixed);
                });
            }
            case "delay", "pulse", "button" -> {
                g.drawString(this.font, Component.translatable("editor.create_circuit.prop.ticks", part.param,
                        String.format(Locale.ROOT, "%.2fs", part.param / 20.0)), x, y, UiTheme.TEXT, false);
                y += 12;
                drawStepper(g, x, y, w, part.param, 1, 200, 1, 10, mouseX, mouseY,
                        v -> model.mutateSelectedPart(p -> p.param = v));
            }
            case "rs_in", "rs_out", "rs_ain", "rs_aout", "speed_out" -> {
                Side s = Side.of(part.param);
                g.drawString(this.font, Component.translatable("editor.create_circuit.prop.side"), x, y, UiTheme.TEXT_MUTED, false);
                y += 11;
                String sideName = Component.translatable("side.create_circuit." + s.name().toLowerCase(Locale.ROOT)).getString();
                addBtn(g, x, y, w, 15, sideName, false, true, null, mouseX, mouseY,
                        () -> model.mutateSelectedPart(p -> p.param = (Side.of(p.param).ordinal() + 1) % Side.values().length));
            }
            case "sensor" -> {
                Side s = Side.of(part.param);
                int mode = (part.param >> 3) & 15;
                Sensors.Mode[] modes = Sensors.Mode.values();
                int safeMode = Math.clamp(mode, 0, modes.length - 1);
                g.drawString(this.font, Component.translatable("editor.create_circuit.prop.side"), x, y, UiTheme.TEXT_MUTED, false);
                y += 10;
                String sideName = Component.translatable("side.create_circuit." + s.name().toLowerCase(Locale.ROOT)).getString();
                addBtn(g, x, y, w, 14, sideName, false, true, null, mouseX, mouseY,
                        () -> model.mutateSelectedPart(p -> {
                            int ns = (Side.of(p.param).ordinal() + 1) % Side.values().length;
                            p.param = ns | (p.param & ~7);
                        }));
                y += 18;
                g.drawString(this.font, Component.translatable("editor.create_circuit.prop.mode"), x, y, UiTheme.TEXT_MUTED, false);
                y += 10;
                String modeName = Component.translatable("module.create_circuit.mode." + safeMode).getString();
                addBtn(g, x, y, w, 14, modeName, false, true, null, mouseX, mouseY,
                        () -> model.mutateSelectedPart(p -> {
                            int nm = (((p.param >> 3) & 15) + 1) % modes.length;
                            p.param = (p.param & 7) | (nm << 3);
                        }));
            }
            case "bus_in", "bus_out", "data_in", "msg_in", "msg_out", "code_in", "code_out" -> {
                int ch = part.param & 15;
                g.drawString(this.font, Component.translatable("editor.create_circuit.prop.channel", ch), x, y, UiTheme.TEXT, false);
                y += 12;
                drawStepper(g, x, y, w, ch, 0, 15, 1, 4, mouseX, mouseY,
                        v -> model.mutateSelectedPart(p -> p.param = v & 15));
            }
            case "led", "diode_led" -> {
                int cIdx = LedColors.index(part.param);
                g.drawString(this.font, Component.translatable("editor.create_circuit.prop.color")
                        .append(": ").append(Component.translatable("led.create_circuit." + cIdx)), x, y, UiTheme.TEXT, false);
                y += 12;
                int sw = (w - 10) / 6;
                for (int i = 0; i < LedColors.COUNT; i++) {
                    int sx = x + i * (sw + 2);
                    int idx = i;
                    addBtn(g, sx, y, sw, 14, "", cIdx == i, true,
                            Component.translatable("led.create_circuit." + i).getString(), mouseX, mouseY,
                            () -> model.mutateSelectedPart(p -> p.param = idx));
                    g.fill(sx + 2, y + 2, sx + sw - 2, y + 12, LedColors.of(i, true));
                }
            }
            case "battery" -> {
                int volts = Math.clamp(part.param, 1, Analog.MAX_BATTERY);
                g.drawString(this.font, AnalogSymbols.value(part), x, y, UiTheme.SIGNAL, false);
                y += 12;
                drawStepper(g, x, y, w, volts, 1, Analog.MAX_BATTERY, 1, 5, mouseX, mouseY,
                        v -> model.mutateSelectedPart(p -> p.param = v));
            }
            case "resistor", "pot", "capacitor" -> {
                // the values one can buy; the big step is ten times as much
                int[] values = part.type.equals("capacitor") ? Analog.MICROFARADS : Analog.OHMS;
                g.drawString(this.font, AnalogSymbols.value(part), x, y, UiTheme.SIGNAL, false);
                y += 12;
                drawStepper(g, x, y, w, Analog.nearest(values, part.param), 0, values.length - 1, 1, values == Analog.OHMS ? 6 : 3, mouseX, mouseY,
                        v -> model.mutateSelectedPart(p -> p.param = values[v]));
            }
            case "buzzer" -> {
                int note = Math.clamp(part.param, 0, 24);
                g.drawString(this.font, Component.translatable("editor.create_circuit.prop.pitch", note), x, y, UiTheme.TEXT, false);
                y += 12;
                drawStepper(g, x, y, w, note, 0, 24, 1, 4, mouseX, mouseY,
                        v -> model.mutateSelectedPart(p -> p.param = v));
            }
            case "threshold" -> {
                int val = part.param & 255;
                g.drawString(this.font, Component.translatable("editor.create_circuit.prop.threshold", val), x, y, UiTheme.TEXT, false);
                y += 12;
                drawStepper(g, x, y, w, val, 0, 255, 1, 10, mouseX, mouseY,
                        v -> model.mutateSelectedPart(p -> p.param = v));
            }
            case "hysteresis" -> {
                int lo = part.param & 255;
                int hi = (part.param >> 8) & 255;
                g.drawString(this.font, Component.translatable("editor.create_circuit.prop.lo", lo), x, y, UiTheme.TEXT, false);
                y += 11;
                drawStepper(g, x, y, w, lo, 0, 255, 1, 10, mouseX, mouseY,
                        v -> model.mutateSelectedPart(p -> p.param = (v & 255) | (p.param & 0xFF00)));
                y += 18;
                g.drawString(this.font, Component.translatable("editor.create_circuit.prop.hi", hi), x, y, UiTheme.TEXT, false);
                y += 11;
                drawStepper(g, x, y, w, hi, 0, 255, 1, 10, mouseX, mouseY,
                        v -> model.mutateSelectedPart(p -> p.param = (p.param & 255) | ((v & 255) << 8)));
            }
            case "const1" -> {
                int v = part.param & 1;
                addBtn(g, x, y, w, 16, Component.translatable("editor.create_circuit.prop.value", v).getString(),
                        v != 0, true, null, mouseX, mouseY,
                        () -> model.mutateSelectedPart(p -> p.param ^= 1));
            }
            case "const8", "dial" -> {
                int v = part.param & 255;
                g.drawString(this.font, String.format("%d (0x%02X)", v, v), x, y, UiTheme.SIGNAL, false);
                y += 12;
                drawStepper(g, x, y, w, v, 0, 255, 1, 16, mouseX, mouseY,
                        nv -> model.mutateSelectedPart(p -> p.param = nv & 255));
            }
            case "mcu" -> {
                int spd = Math.clamp(part.param, 1, Sim.MAX_INSTRUCTIONS);
                g.drawString(this.font, Component.translatable("editor.create_circuit.prop.speed", spd), x, y, UiTheme.TEXT, false);
                y += 11;
                drawStepper(g, x, y, w, spd, 1, Sim.MAX_INSTRUCTIONS, 10, 100, mouseX, mouseY,
                        v -> model.mutateSelectedPart(p -> p.param = v));
                y += 19;
                addBtn(g, x, y, w, 16, Component.translatable("editor.create_circuit.prop.edit_code").getString(),
                        false, true, null, mouseX, mouseY, () -> openCodeModal(part));
            }
            case "rom" -> {
                g.drawString(this.font, Component.translatable("editor.create_circuit.prop.rom_bytes", part.data.length),
                        x, y, UiTheme.TEXT, false);
                y += 14;
                addBtn(g, x, y, w, 16, Component.translatable("editor.create_circuit.prop.edit_rom").getString(),
                        false, true, null, mouseX, mouseY, () -> openCodeModal(part));
            }
            case "link_in", "link_out", "link_aout" -> renderFrequencyProps(g, part, x, y, w, mouseX, mouseY);
            default -> {
                if (part.isChip()) {
                    Design inner = ClientDesigns.INSTANCE.design(part.chipRef());
                    String cname = inner != null && !inner.name.isEmpty() ? inner.name : part.chipRef();
                    g.drawString(this.font, this.font.plainSubstrByWidth(cname, w), x, y, UiTheme.TEXT, false);
                    y += 11;
                    if (inner != null) {
                        g.drawString(this.font, Component.translatable("tooltip.create_circuit.parts",
                                inner.parts.size(), inner.cost(ClientDesigns.INSTANCE)), x, y, UiTheme.TEXT_MUTED, false);
                        y += 14;
                        addBtn(g, x, y, w, 16, Component.translatable("editor.create_circuit.chip.open").getString(),
                                false, true, null, mouseX, mouseY, () -> {
                                    if (!keepChanges()) {
                                        return;
                                    }
                                    ownDraft = null;
                                    activeDraftName = cname;
                                    model.setDesign(inner.copy());
                                    if (nameBox != null) {
                                        nameBox.setValue(activeDraftName);
                                    }
                                    recompile();
                                    fitView();
                                });
                    }
                }
            }
        }
    }

    private void renderFrequencyProps(GuiGraphics g, Part part, int x, int y, int w, int mouseX, int mouseY) {
        g.drawString(this.font, Component.translatable("editor.create_circuit.prop.freq"), x, y, UiTheme.TEXT_MUTED, false);
        y += 11;
        String[] slots = part.text.split("\\|", -1);
        String s0 = slots.length > 0 ? slots[0].strip() : "";
        String s1 = slots.length > 1 ? slots[1].strip() : "";

        for (int slotIdx = 0; slotIdx < 2; slotIdx++) {
            String cur = slotIdx == 0 ? s0 : s1;
            int idx = slotIdx;
            ItemStack stack = itemFromId(cur);
            UiTheme.drawWell(g, x, y, 18, 18);
            if (!stack.isEmpty()) {
                g.renderItem(stack, x + 1, y + 1);
            }
            String shortName = stack.isEmpty() ? "-" : stack.getHoverName().getString();
            addBtn(g, x + 20, y + 1, w - 38, 16, shortName, false, true,
                    Component.translatable("editor.create_circuit.prop.freq_cycle").getString(), mouseX, mouseY, () -> {
                        String next = nextFrequency(cur);
                        String n0 = idx == 0 ? next : s0;
                        String n1 = idx == 1 ? next : s1;
                        model.mutateSelectedPart(p -> p.text = n0 + "|" + n1);
                    });
            addBtn(g, x + w - 16, y + 1, 16, 16, "X", false, !cur.isEmpty(), null, mouseX, mouseY, () -> {
                String n0 = idx == 0 ? "" : s0;
                String n1 = idx == 1 ? "" : s1;
                model.mutateSelectedPart(p -> p.text = n0 + "|" + n1);
            });
            y += 21;
        }
    }

    private static final List<String> FREQUENCIES = List.of("", "minecraft:redstone", "minecraft:lever", "minecraft:lantern",
            "minecraft:copper_ingot", "minecraft:iron_ingot", "minecraft:gold_ingot", "minecraft:clock");

    /** The item in the player's hand, or the next common one when that is already chosen. */
    static String nextFrequency(String current) {
        String held = heldItemId();
        return held != null && !held.equals(current) ? held
                : FREQUENCIES.get((FREQUENCIES.indexOf(current) + 1) % FREQUENCIES.size());
    }

    static ItemStack itemFromId(String id) {
        if (id == null || id.isBlank()) {
            return ItemStack.EMPTY;
        }
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null) {
            return ItemStack.EMPTY;
        }
        Item item = BuiltInRegistries.ITEM.get(rl);
        return new ItemStack(item);
    }

    private static String heldItemId() {
        var player = Minecraft.getInstance().player;
        if (player == null || player.getMainHandItem().isEmpty()) {
            return null;
        }
        return BuiltInRegistries.ITEM.getKey(player.getMainHandItem().getItem()).toString();
    }

    private void drawStepper(GuiGraphics g, int x, int y, int w, int value, int min, int max,
                             int smallStep, int bigStep, int mouseX, int mouseY, IntConsumer onSet) {
        int bw = (w - 6) / 4;
        addBtn(g, x, y, bw, 14, "--", false, value > min, "-" + bigStep, mouseX, mouseY,
                () -> onSet.accept(Math.clamp(value - bigStep, min, max)));
        addBtn(g, x + bw + 2, y, bw, 14, "-", false, value > min, "-" + smallStep, mouseX, mouseY,
                () -> onSet.accept(Math.clamp(value - smallStep, min, max)));
        addBtn(g, x + (bw + 2) * 2, y, bw, 14, "+", false, value < max, "+" + smallStep, mouseX, mouseY,
                () -> onSet.accept(Math.clamp(value + smallStep, min, max)));
        addBtn(g, x + (bw + 2) * 3, y, bw, 14, "++", false, value < max, "+" + bigStep, mouseX, mouseY,
                () -> onSet.accept(Math.clamp(value + bigStep, min, max)));
    }

    private static String formatClockRate(int param) {
        if (param < 0) {
            int cycles = Math.min(Sim.MAX_CYCLES, -param);
            return cycles + "x/t (" + (cycles * 20) + " Hz)";
        }
        int t = Math.max(1, param);
        double hz = 20.0 / (2.0 * t);
        return t + "t (" + String.format(Locale.ROOT, "%.2f Hz", hz) + ")";
    }

    private void openCodeModal(Part part) {
        boolean rom = part.type.equals("rom");
        codeModal = new CodeModal(rom, part.text, part.data, (src, bytes) ->
                model.mutateSelectedPart(p -> {
                    p.text = src;
                    p.data = bytes;
                }), () -> {
            modal = ModalKind.NONE;
            codeModal = null;
        });
        modal = ModalKind.CODE;
    }

    // hint, issues, bottom bar

    private void renderRulesBanner(GuiGraphics g, int mouseX, int mouseY) {
        String text = Component.translatable("editor.create_circuit.rules.from").getString();
        String open = Component.translatable("editor.create_circuit.rules.open").getString();
        int bw = this.font.width(open) + 10;
        int w = Math.min(viewW - 8, this.font.width(text) + bw + 16);
        int x = viewX + (viewW - w) / 2;
        int y = viewY + 4;
        UiTheme.drawPanel(g, x, y, w, 18);
        g.drawString(this.font, this.font.plainSubstrByWidth(text, w - bw - 10), x + 5, y + 5, UiTheme.TEXT, false);
        addBtn(g, x + w - bw - 2, y + 2, bw, 14, open, true, true, null, mouseX, mouseY,
                () -> Minecraft.getInstance().setScreen(new RuleScreen(pos, drafts, activeDraftName, Rules.of(model.design()))));
    }

    private void renderIssueDrawer(GuiGraphics g, int mouseX, int mouseY) {
        int count = Math.min(5, netlist.issues.size());
        int dh = 14 + count * 14;
        int dw = Math.min(viewW - 8, 250);
        int dx = viewX + 4;
        int dy = viewY + viewH - dh - 4;
        UiTheme.drawModal(g, dx, dy, dw, dh);
        g.drawString(this.font, Component.translatable("editor.create_circuit.issues.title", netlist.issues.size()),
                dx + 5, dy + 3, UiTheme.BRASS_LIGHT, false);
        for (int i = 0; i < count; i++) {
            Netlist.Issue issue = netlist.issues.get(i);
            int iy = dy + 14 + i * 14;
            boolean err = issue.level() == Netlist.Level.ERROR;
            String msg = Component.translatable("issue.create_circuit." + issue.key(), issue.detail()).getString();
            String row = (err ? "[!] " : "[?] ") + msg + " (" + issue.x() + "," + issue.y() + ")";
            addBtn(g, dx + 3, iy, dw - 6, 13, this.font.plainSubstrByWidth(row, dw - 12), false, true, msg, mouseX, mouseY, () -> {
                centerOn(issue.x(), issue.y());
                focusX = issue.x();
                focusY = issue.y();
                focusTicks = 40;
            });
        }
    }

    private void renderBottomBar(GuiGraphics g, int mouseX, int mouseY, int hoverGx, int hoverGy) {
        int y = this.height - botH;
        UiTheme.drawFrame(g, 0, y, this.width, botH);
        Design d = model.design();
        String left = (liveMode ? (liveRef != null ? liveRef.name() : "") : activeDraftName + (model.isDirty() ? "*" : ""))
                + (advanced || liveMode ? "  " + d.width + "x" + d.height : "");
        if (advanced && hoverGx >= 0 && d.inside(hoverGx, hoverGy)) {
            left += "  (" + hoverGx + "," + hoverGy + ")";
        }
        g.drawString(this.font, left, 5, y + 4, UiTheme.TEXT, false);

        if (toastTicks > 0 && toastText != null) {
            int tw = this.font.width(toastText);
            g.drawString(this.font, toastText, (this.width - tw) / 2, y + 4, toastOk ? UiTheme.OK : UiTheme.ERROR, false);
        }

        // Right: issue badge + cost/FE
        int rx = this.width - 4;
        if (!liveMode) {
            int cost = d.cost(ClientDesigns.INSTANCE);
            int fe = estimateFe(cost);
            String costStr = Component.translatable("editor.create_circuit.status.cost", cost, fe).getString();
            int cw = this.font.width(costStr);
            if (advanced) { // the print window says it as well
                rx -= cw + 4;
                g.drawString(this.font, costStr, rx, y + 4, UiTheme.TEXT, false);
            }

            if (netlist != null && !netlist.issues.isEmpty()) {
                long errs = netlist.issues.stream().filter(i -> i.level() == Netlist.Level.ERROR).count();
                String lbl = Component.translatable("editor.create_circuit.issues.count", netlist.issues.size()).getString();
                int bw = this.font.width(lbl) + 18;
                rx -= bw + 6;
                addBtn(g, rx, y + 2, bw, 12, (errs > 0 ? "! " : "? ") + lbl, issuesOpen, true,
                        Component.translatable("editor.create_circuit.issues.tip").getString(),
                        mouseX, mouseY, () -> issuesOpen = !issuesOpen);
            }
        }
    }

    private void renderCanvasTooltip(GuiGraphics g, int mouseX, int mouseY, int gx, int gy) {
        CircuitRenderer.LiveState live = liveMode
                ? CircuitRenderer.fromLivePorts(netlist, livePorts, liveScreens)
                : CircuitRenderer.fromSim(sim);
        EditorModel.PortHit ph = model.hitPort(gx, gy);
        if (ph != null) {
            int net = (netlist != null && ph.partIndex() < netlist.portNet.length
                    && ph.portIndex() < netlist.portNet[ph.partIndex()].length)
                    ? netlist.portNet[ph.partIndex()][ph.portIndex()] : -1;
            int val = net >= 0 ? live.netValue(net) : 0;
            if (net >= 0 && !Double.isNaN(live.volts(net))) {
                g.renderTooltip(this.font, Component.literal(ph.port().name() + " = " + AnalogSymbols.volts(live.volts(net))), mouseX, mouseY);
                return;
            }
            if (!advanced && !liveMode) {
                g.renderComponentTooltip(this.font, List.of(Component.literal(ph.port().name() + " = " + val),
                        Component.translatable("editor.create_circuit.wire.pull").withStyle(ChatFormatting.GRAY)), mouseX, mouseY);
                return;
            }
            String tip = ph.port().name() + " (" + ph.port().width() + "b "
                    + (ph.port().output() ? "OUT" : "IN") + ") = " + val + String.format(" [0x%02X]", val & 255);
            g.renderTooltip(this.font, Component.literal(tip), mouseX, mouseY);
            return;
        }
        int part = model.hitPart(gx, gy);
        if (dialAt(gx, gy) >= 0) {
            List<Component> lines = new ArrayList<>();
            if (netlist != null && part >= 0 && part < netlist.portNet.length && AnalogSymbols.draws(model.design().parts.get(part).type)) {
                lines.addAll(measured(live, part));
            }
            lines.add(Component.translatable(liveMode ? "editor.create_circuit.live.dial" : "editor.create_circuit.sim.dial"));
            g.renderComponentTooltip(this.font, lines, mouseX, mouseY);
            return;
        }
        if (part >= 0 && model.design().parts.get(part).type.equals("terminal")) {
            g.renderComponentTooltip(this.font, printed(live.screenMemory(part)), mouseX, mouseY);
            return;
        }
        if (part >= 0 && netlist != null && part < netlist.portNet.length && AnalogSymbols.draws(model.design().parts.get(part).type)
                && !model.design().parts.get(part).type.equals("ground")) {
            g.renderComponentTooltip(this.font, measured(live, part), mouseX, mouseY);
            return;
        }
        if (netlist != null) {
            int idx = model.design().index(gx, gy);
            int net = netlist.cellNet[model.activeLayer()][idx];
            if (net < 0) {
                net = netlist.cellNet[model.activeLayer() ^ 1][idx];
            }
            if (net >= 0) {
                int w = net < netlist.width.length ? netlist.width[net] : 1;
                int val = live.netValue(net);
                if (!Double.isNaN(live.volts(net))) {
                    g.renderTooltip(this.font, Component.translatable("editor.create_circuit.volts", AnalogSymbols.volts(live.volts(net)), val), mouseX, mouseY);
                    return;
                }
                String tip = !advanced && !liveMode ? Component.translatable("editor.create_circuit.wire.value", val).getString() : w + "b net = " + val + (w > 1 ? String.format(" [0x%02X]", val & 255) : "");
                g.renderTooltip(this.font, Component.literal(tip), mouseX, mouseY);
            }
        }
    }

    /** The text on a terminal, which is too small to read on the drawing. */
    private static List<Component> printed(byte[] memory) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("part.create_circuit.terminal").withStyle(ChatFormatting.GOLD));
        if (memory != null && memory.length >= Sim.ROWS * Sim.COLS) {
            Sim.lines(memory).stream().filter(s -> !s.isBlank()).forEach(s -> lines.add(Component.literal(s).withStyle(ChatFormatting.GREEN)));
        }
        if (lines.size() == 1) {
            lines.add(Component.translatable("editor.create_circuit.terminal.empty").withStyle(ChatFormatting.GRAY));
        }
        lines.add(Component.translatable("editor.create_circuit.terminal.where").withStyle(ChatFormatting.DARK_GRAY));
        return lines;
    }

    /** What a multimeter on both ends of the part would show. */
    private List<Component> measured(CircuitRenderer.LiveState live, int index) {
        Part part = model.design().parts.get(index);
        int[] nets = netlist.portNet[index];
        boolean transistor = part.type.equals("npn") || part.type.equals("pnp");
        double volts = transistor ? live.volts(nets[1]) - live.volts(nets[2]) : live.volts(nets[0]) - live.volts(nets[1]);
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("part.create_circuit." + part.type).append(" " + AnalogSymbols.value(part)));
        if (live.burnt(index)) {
            lines.add(Component.translatable("editor.create_circuit.burnt").withStyle(ChatFormatting.RED));
        } else {
            lines.add(Component.literal((transistor ? "C-E: " : "") + AnalogSymbols.volts(volts) + "   " + AnalogSymbols.amps(live.amps(index)))
                    .withStyle(ChatFormatting.AQUA));
            if (part.type.equals("diode_led") && live.amps(index) > Analog.LED_LIMIT) {
                lines.add(Component.translatable("editor.create_circuit.too_much").withStyle(ChatFormatting.RED));
            }
        }
        return lines;
    }

    // project & print modals

    private final List<ButtonHit> modalButtons = new ArrayList<>();

    private void addModalBtn(GuiGraphics g, int x, int y, int w, int h, String label,
                             boolean active, boolean enabled, int mouseX, int mouseY, Runnable action) {
        Rect r = new Rect(x, y, w, h);
        UiTheme.drawButton(g, this.font, x, y, w, h, label, active, r.contains(mouseX, mouseY), enabled);
        if (enabled) {
            modalButtons.add(new ButtonHit(r, action, null));
        }
    }

    private void renderProjectModal(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        modalButtons.clear();
        g.fill(0, 0, this.width, this.height, 0x99000000);
        int mw = Math.min(this.width - 20, 340);
        int mh = Math.min(this.height - 20, 224);
        int mx = (this.width - mw) / 2;
        int my = (this.height - mh) / 2;
        UiTheme.drawWindow(g, this.font, Component.translatable("editor.create_circuit.project.title"), mx, my, mw, mh);
        UiTheme.drawFooter(g, mx, my, mw, mh);
        Rect close = new Rect(mx + mw - 26, my + 2, 12, 12);
        UiTheme.icon(g, "close", close.x, close.y, close.contains(mouseX, mouseY) ? UiTheme.TEXT : UiTheme.TITLE_TEXT);
        modalButtons.add(new ButtonHit(close, () -> modal = ModalKind.NONE, null));

        nameBox.setX(mx + 8);
        nameBox.setY(my + 22);
        nameBox.setWidth(mw - 76);
        nameBox.render(g, mouseX, mouseY, partialTick);
        addModalBtn(g, mx + mw - 64, my + 22, 56, 14, Component.translatable("editor.create_circuit.save").getString(),
                true, true, mouseX, mouseY, this::saveCurrentDraft);

        int ny = my + 42;
        g.drawString(this.font, Component.translatable("editor.create_circuit.project.new"), mx + 8, ny + 3, UiTheme.TEXT_MUTED, false);
        int nbx = mx + 52;
        int nbw = (mw - 60) / 3;
        for (int s = 0; s < Design.SIZES.length; s++) {
            int size = s;
            String lbl = Design.SIZES[s][0] + "x" + Design.SIZES[s][1];
            addModalBtn(g, nbx + s * (nbw + 2), ny, nbw - 2, 14, lbl, false, true, mouseX, mouseY, () -> {
                if (!keepChanges()) {
                    return;
                }
                Design fresh = new Design(size);
                ownDraft = null;
                fresh.name = "Design";
                activeDraftName = "Design";
                model.setDesign(fresh);
                nameBox.setValue(activeDraftName);
                modal = ModalKind.NONE;
                recompile();
                fitView();
            });
        }

        int ly = my + 62;
        int lh = mh - 94;
        UiTheme.drawWell(g, mx + 8, ly, mw - 16, lh);
        int rowH = 16;
        int vis = Math.max(1, (lh - 4) / rowH);
        projectScroll = Math.clamp(projectScroll, 0, Math.max(0, drafts.size() - vis));
        if (drafts.isEmpty()) {
            g.drawString(this.font, Component.translatable("editor.create_circuit.project.empty"),
                    mx + 14, ly + 8, UiTheme.TEXT_MUTED, false);
        } else {
            for (int i = projectScroll; i < Math.min(drafts.size(), projectScroll + vis); i++) {
                String dName = drafts.get(i);
                int ry = ly + 2 + (i - projectScroll) * rowH;
                g.drawString(this.font, this.font.plainSubstrByWidth(dName, mw - 134), mx + 12, ry + 4, UiTheme.TEXT, false);
                addModalBtn(g, mx + mw - 118, ry + 1, 34, 14, Component.translatable("editor.create_circuit.open").getString(),
                        false, true, mouseX, mouseY, () -> {
                            if (keepChanges()) {
                                request(dName, "");
                            }
                        });
                addModalBtn(g, mx + mw - 82, ry + 1, 34, 14, Component.translatable("editor.create_circuit.dup").getString(),
                        false, true, mouseX, mouseY, () -> request(dName, Design.freeName(dName, drafts::contains)));
                boolean confirming = dName.equals(confirmDeleteDraft);
                addModalBtn(g, mx + mw - 46, ry + 1, 36, 14,
                        Component.translatable(confirming ? "editor.create_circuit.confirm" : "editor.create_circuit.del").getString(),
                        confirming, true, mouseX, mouseY, () -> {
                            if (confirming) {
                                Net.deleteDraft(pos, dName);
                                drafts.remove(dName);
                                confirmDeleteDraft = null;
                            } else {
                                confirmDeleteDraft = dName;
                            }
                        });
            }
        }

        // Footer: Export, Import, Use as Chip
        int fy = my + mh - 22;
        int fw = (mw - 24) / 3;
        addModalBtn(g, mx + 8, fy, fw, 16, Component.translatable("editor.create_circuit.export").getString(),
                false, true, mouseX, mouseY, () -> {
                    Minecraft.getInstance().keyboardHandler.setClipboard(model.design().toText());
                    showToast(true, Component.translatable("editor.create_circuit.exported").getString());
                });
        addModalBtn(g, mx + 12 + fw, fy, fw, 16, Component.translatable("editor.create_circuit.import").getString(),
                false, true, mouseX, mouseY, () -> {
                    String clip = Minecraft.getInstance().keyboardHandler.getClipboard();
                    try {
                        Design imp = Design.fromText(clip == null ? "" : clip);
                        if (!keepChanges()) {
                            return;
                        }
                        ownDraft = null;
                        activeDraftName = imp.name.isEmpty() ? "Imported" : imp.name;
                        model.setDesign(imp);
                        nameBox.setValue(activeDraftName);
                        modal = ModalKind.NONE;
                        recompile();
                        fitView();
                        showToast(true, Component.translatable("editor.create_circuit.imported").getString());
                    } catch (IOException e) {
                        showToast(false, Component.translatable("editor.create_circuit.import_bad").getString());
                    }
                });
        addModalBtn(g, mx + 16 + fw * 2, fy, fw, 16, Component.translatable("editor.create_circuit.chip.package").getString(),
                false, true, mouseX, mouseY, this::packageCurrentAsChip);
    }

    private void renderPrintModal(GuiGraphics g, int mouseX, int mouseY) {
        modalButtons.clear();
        g.fill(0, 0, this.width, this.height, 0x99000000);
        int mw = Math.min(this.width - 20, 300);
        int mh = 132;
        int mx = (this.width - mw) / 2;
        int my = (this.height - mh) / 2;
        UiTheme.drawWindow(g, this.font, Component.translatable("editor.create_circuit.print.title"), mx, my, mw, mh);
        UiTheme.drawFooter(g, mx, my, mw, mh);

        Design d = model.design();
        int cost = d.cost(ClientDesigns.INSTANCE);
        int fe = estimateFe(cost);
        CircuitRef ref = CircuitRef.of("preview", d, ClientDesigns.INSTANCE);
        String kitName = Fabrication.kit(ref).getDescription().getString();
        String problem = Net.printProblem(d, ClientDesigns.INSTANCE);

        int y = my + 24;
        g.drawString(this.font, Component.translatable("editor.create_circuit.print.parts", d.parts.size(), cost), mx + 8, y, UiTheme.TEXT, false);
        y += 13;
        g.drawString(this.font, Component.translatable("editor.create_circuit.print.power", fe), mx + 8, y, UiTheme.SIGNAL, false);
        y += 14;
        g.fill(mx + 8, y - 3, mx + mw - 8, y - 2, UiTheme.FRAME_DARK);
        y += 2;
        for (FormattedCharSequence line : this.font.split(Component.translatable("editor.create_circuit.print.path", kitName), mw - 16)) {
            g.drawString(this.font, line, mx + 8, y, UiTheme.TEXT_MUTED, false);
            y += 10;
        }
        y += 2;

        if (problem != null) {
            UiTheme.drawBadge(g, this.font, mx + 8, y, true,
                    Component.translatable("result.create_circuit." + problem).getString());
        }

        addModalBtn(g, mx + mw - 122, my + mh - 22, 54, 18,
                Component.translatable("editor.create_circuit.cancel").getString(),
                false, true, mouseX, mouseY, () -> modal = ModalKind.NONE);
        addModalBtn(g, mx + mw - 64, my + mh - 22, 56, 18,
                Component.translatable("editor.create_circuit.print").getString(),
                problem == null, problem == null, mouseX, mouseY, () -> {
                    d.name = activeDraftName.isBlank() ? "Design" : activeDraftName;
                    uploads.add(new Upload(d.name, -1, null)); // it is answered like a save
                    Net.print(pos, d, ClientDesigns.INSTANCE);
                    modal = ModalKind.NONE;
                });
    }

    private void saveCurrentDraft() {
        String name = draftName();
        model.design().name = name;
        ownDraft = name;
        upload(name, model.design(), model.version());
    }

    private static int estimateFe(int cost) {
        if (!Config.NEEDS_POWER.get() || cost <= Config.FREE_COST.get()) {
            return 0;
        }
        int per = Math.max(1, Config.COST_PER_FE.get());
        return (cost + per - 1) / per;
    }

    // input handling

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (modal == ModalKind.CODE && codeModal != null) {
            return codeModal.mouseClicked(mouseX, mouseY, button, this.font);
        }
        if (modal == ModalKind.PROJECT || modal == ModalKind.PRINT) {
            if (modal == ModalKind.PROJECT && nameBox.mouseClicked(mouseX, mouseY, button)) {
                setFocused(nameBox);
                return true;
            }
            for (int i = modalButtons.size() - 1; i >= 0; i--) {
                if (modalButtons.get(i).rect.contains(mouseX, mouseY)) {
                    modalButtons.get(i).action.run();
                    UiTheme.click();
                    return true;
                }
            }
            return true;
        }

        if (searchBox.visible && searchBox.mouseClicked(mouseX, mouseY, button)) {
            setFocused(searchBox);
            return true;
        }
        if (labelBox.visible && labelBox.mouseClicked(mouseX, mouseY, button)) {
            setFocused(labelBox);
            return true;
        }
        setFocused(null);

        if (button == 0) {
            for (int i = frameButtons.size() - 1; i >= 0; i--) {
                if (frameButtons.get(i).rect.contains(mouseX, mouseY)) {
                    frameButtons.get(i).action.run();
                    UiTheme.click();
                    return true;
                }
            }
        }

        if (button == 1 && paletteTab == PaletteTab.CHIPS && searchBox.getValue().isBlank()) {
            for (var e : chipRows.entrySet()) {
                if (e.getValue().contains(mouseX, mouseY) && Screens.CHIPS.remove(e.getKey()) != null) {
                    Net.dropChip(e.getKey());
                    UiTheme.click();
                    return true;
                }
            }
        }

        if (covered(mouseX, mouseY)) {
            return true;
        }

        if (mouseX >= viewX && mouseY >= viewY && mouseX < viewX + viewW && mouseY < viewY + viewH) {
            if (button == 1 && turnDial(mouseX, mouseY, -1)) {
                return true;
            }
            boolean spaceDown = GLFW.glfwGetKey(Minecraft.getInstance().getWindow().getWindow(), GLFW.GLFW_KEY_SPACE) == GLFW.GLFW_PRESS;
            if (button == 2 || (button == 0 && spaceDown) || (button == 1 && model.placingType() == null && wireStartX < 0)) {
                panning = true;
                panStartMouseX = mouseX;
                panStartMouseY = mouseY;
                panStartCamX = camX;
                panStartCamY = camY;
                return true;
            }
            if (button == 1) {
                model.cancelPlacing();
                wireStartX = -1;
                return true;
            }

            int gx = CircuitRenderer.toGridX(viewX, camX, zoom, mouseX);
            int gy = CircuitRenderer.toGridY(viewY, camY, zoom, mouseY);
            if (!model.design().inside(gx, gy)) {
                return true;
            }

            if (liveMode) {
                return handleLiveClick(gx, gy);
            }
            return handleEditCanvasClick(mouseX, mouseY, gx, gy);
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** Turns the dial under the mouse on a live board or in the running simulation; false when there is none. */
    private boolean turnDial(double mouseX, double mouseY, int direction) {
        int idx = dialAt(CircuitRenderer.toGridX(viewX, camX, zoom, mouseX), CircuitRenderer.toGridY(viewY, camY, zoom, mouseY));
        if (idx < 0) {
            return false;
        }
        int amount = direction * (hasShiftDown() ? 16 : 1);
        if (liveMode) {
            Net.usePart(pos, boardSlot, idx, amount);
        } else if (sim.cell(idx) != null) {
            sim.use(sim.cell(idx), amount);
        }
        return true;
    }

    private int dialAt(int gx, int gy) {
        if (!liveMode && (!simRunning || sim == null || model.placingType() != null || wireStartX >= 0) || !model.design().inside(gx, gy)) {
            return -1;
        }
        int idx = model.hitPart(gx, gy);
        return idx >= 0 && Parts.turns(model.design().parts.get(idx).type) ? idx : -1;
    }

    private boolean handleLiveClick(int gx, int gy) {
        int idx = model.hitPart(gx, gy);
        if (idx < 0) {
            return true;
        }
        Part p = model.design().parts.get(idx);
        boolean shift = hasShiftDown();
        switch (p.type) {
            case "switch", "button" -> Net.usePart(pos, boardSlot, idx, 1);
            case "dial", "pot" -> Net.usePart(pos, boardSlot, idx, shift ? 16 : 1);
            default -> {
            }
        }
        return true;
    }

    private void finishWire(int gx, int gy) {
        int[] end = model.snapToPin(gx, gy);
        if ((end[0] != wireStartX || end[1] != wireStartY) && !model.routeWire(wireStartX, wireStartY, end[0], end[1])) {
            showToast(false, Component.translatable("editor.create_circuit.no_route").getString());
        }
        wireStartX = -1;
        wirePreview = null;
    }

    private boolean handleEditCanvasClick(double mouseX, double mouseY, int gx, int gy) {
        wire = Set.of();
        if (model.placingType() != null) {
            int placed = model.placePart(model.placingType(), gx, gy, model.placingRot());
            if (placed >= 0 && !hasShiftDown()) {
                model.cancelPlacing();
            }
            if (placed >= 0 && hintVisible) {
                model.clearSelection(); // the lesson shows one thing at a time
            }
            return true;
        }

        switch (model.tool()) {
            case SELECT -> {
                int hit = model.hitPart(gx, gy);
                if (wireStartX >= 0) {
                    finishWire(gx, gy);
                } else if (hit >= 0 && !hasShiftDown() && model.hitPort(gx, gy) != null) {
                    // pulling on a pin draws a wire; the part is moved by its body
                    wireStartX = gx;
                    wireStartY = gy;
                    pullingWire = true;
                } else if (hit >= 0) {
                    Part p = model.design().parts.get(hit);
                    // Interactive front-panel parts respond to clicks while simulation is running
                    if (simRunning && sim != null && !hasShiftDown()
                            && (p.type.equals("switch") || p.type.equals("button") || Parts.turns(p.type))) {
                        Sim.Cell cell = sim.cell(hit);
                        if (cell != null) {
                            sim.use(cell, Parts.turns(p.type) && hasShiftDown() ? 16 : 1);
                        }
                    }
                    if (!model.isSelected(hit)) {
                        model.selectSingle(hit, hasShiftDown());
                    } else if (hasShiftDown()) {
                        model.selectSingle(hit, true);
                    }
                    draggingParts = true;
                    dragMoved = false;
                    dragLastGx = gx;
                    dragLastGy = gy;
                    model.beginBatch();
                } else {
                    if (!hasShiftDown()) {
                        model.clearSelection();
                        wire = model.wireAt(gx, gy);
                        wireGx = gx;
                        wireGy = gy;
                        wireVersion = model.version();
                    }
                    marqueeSelecting = true;
                    marqueeX0 = marqueeX1 = (int) mouseX;
                    marqueeY0 = marqueeY1 = (int) mouseY;
                }
            }
            case WIRE -> {
                if (wireStartX < 0) {
                    int[] start = model.snapToPin(gx, gy);
                    wireStartX = start[0];
                    wireStartY = start[1];
                    pullingWire = true;
                } else {
                    finishWire(gx, gy);
                }
            }
            case TRACE -> {
                drawingTrace = true;
                traceLastGx = gx;
                traceLastGy = gy;
                model.beginBatch();
            }
            case VIA -> model.toggleVia(gx, gy);
            case ERASE -> {
                erasingDrag = true;
                model.beginBatch();
                model.eraseAt(gx, gy);
            }
        }
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (panning) {
            camX = panStartCamX - (mouseX - panStartMouseX) / zoom;
            camY = panStartCamY - (mouseY - panStartMouseY) / zoom;
            return true;
        }
        if (modal == ModalKind.CODE && codeModal != null) {
            codeModal.mouseDragged(mouseX, mouseY, this.font);
            return true;
        }
        if (liveMode || modal != ModalKind.NONE) {
            return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
        }

        int gx = CircuitRenderer.toGridX(viewX, camX, zoom, mouseX);
        int gy = CircuitRenderer.toGridY(viewY, camY, zoom, mouseY);

        if (draggingParts) {
            int dx = gx - dragLastGx;
            int dy = gy - dragLastGy;
            if ((dx != 0 || dy != 0) && model.moveSelected(dx, dy)) {
                dragLastGx = gx;
                dragLastGy = gy;
                dragMoved = true;
            }
            return true;
        }
        if (marqueeSelecting) {
            marqueeX1 = (int) mouseX;
            marqueeY1 = (int) mouseY;
            return true;
        }
        if (drawingTrace && model.design().inside(gx, gy)) {
            while (traceLastGx != gx || traceLastGy != gy) {
                int stepX = traceLastGx + Integer.signum(gx - traceLastGx);
                int stepY = traceLastGy;
                if (stepX == traceLastGx) {
                    stepY = traceLastGy + Integer.signum(gy - traceLastGy);
                }
                model.drawTraceStep(model.activeLayer(), traceLastGx, traceLastGy, stepX, stepY);
                traceLastGx = stepX;
                traceLastGy = stepY;
            }
            return true;
        }
        if (erasingDrag && model.design().inside(gx, gy)) {
            model.eraseAt(gx, gy);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (codeModal != null) {
            codeModal.mouseReleased();
        }
        if (panning) {
            panning = false;
            return true;
        }
        if (pullingWire) {
            pullingWire = false;
            int gx = CircuitRenderer.toGridX(viewX, camX, zoom, mouseX);
            int gy = CircuitRenderer.toGridY(viewY, camY, zoom, mouseY);
            if (gx == wireStartX && gy == wireStartY) {
                // a plain click: in the wire tool the next click ends the wire, otherwise it selects the part
                if (model.tool() == EditorModel.Tool.SELECT) {
                    wireStartX = -1;
                    model.selectSingle(model.hitPart(gx, gy), false);
                }
            } else if (wireStartX >= 0 && model.design().inside(gx, gy)) {
                finishWire(gx, gy);
            }
            return true;
        }
        if (draggingParts) {
            draggingParts = false;
            model.endBatch();
            return true;
        }
        if (marqueeSelecting) {
            marqueeSelecting = false;
            int gx0 = CircuitRenderer.toGridX(viewX, camX, zoom, marqueeX0);
            int gy0 = CircuitRenderer.toGridY(viewY, camY, zoom, marqueeY0);
            int gx1 = CircuitRenderer.toGridX(viewX, camX, zoom, marqueeX1);
            int gy1 = CircuitRenderer.toGridY(viewY, camY, zoom, marqueeY1);
            if (gx0 == gx1 && gy0 == gy1 && !wire.isEmpty()) {
                return true; // a click on a wire
            }
            wire = Set.of();
            model.selectRect(gx0, gy0, gx1, gy1, hasShiftDown());
            return true;
        }
        if (drawingTrace) {
            drawingTrace = false;
            model.endBatch();
            return true;
        }
        if (erasingDrag) {
            erasingDrag = false;
            model.endBatch();
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (modal == ModalKind.CODE && codeModal != null) {
            return codeModal.mouseScrolled(scrollY);
        }
        if (modal == ModalKind.PROJECT) {
            projectScroll -= (int) Math.signum(scrollY);
            return true;
        }
        if (!liveMode && paletteOpen && mouseX >= palX && mouseX < palX + palW && mouseY >= palY) {
            paletteScroll -= (int) Math.signum(scrollY) * 2;
            return true;
        }
        if (mouseX >= viewX && mouseY >= viewY && mouseX < viewX + viewW && mouseY < viewY + viewH) {
            if (scrollY != 0 && turnDial(mouseX, mouseY, scrollY > 0 ? 1 : -1)) {
                return true;
            }
            double gx = (mouseX - viewX) / zoom + camX;
            double gy = (mouseY - viewY) / zoom + camY;
            double factor = scrollY > 0 ? 1.18 : 1.0 / 1.18;
            zoom = Math.clamp(zoom * factor, 4.0, 36.0);
            camX = gx - (mouseX - viewX) / zoom;
            camY = gy - (mouseY - viewY) / zoom;
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (modal == ModalKind.CODE && codeModal != null) {
            return codeModal.keyPressed(keyCode, modifiers);
        }
        if (modal != ModalKind.NONE) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                modal = ModalKind.NONE;
                return true;
            }
            if (modal == ModalKind.PROJECT && nameBox.isFocused()) {
                return nameBox.keyPressed(keyCode, scanCode, modifiers);
            }
            return true;
        }

        // Let focused EditBox handle typing first
        if (getFocused() instanceof EditBox box && box.isFocused()) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                setFocused(null);
                return true;
            }
            return box.keyPressed(keyCode, scanCode, modifiers);
        }

        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (model.placingType() != null) {
                model.cancelPlacing();
                return true;
            }
            if (wireStartX >= 0) {
                wireStartX = -1;
                wirePreview = null;
                return true;
            }
            if (!model.selected().isEmpty() || !wire.isEmpty()) {
                model.clearSelection();
                wire = Set.of();
                return true;
            }
            onClose();
            return true;
        }

        if (keyCode == GLFW.GLFW_KEY_F1 && minecraft != null) {
            String target = hoveredPartType;
            if (target == null && model.selected().size() == 1) {
                int idx = model.selected().iterator().next();
                if (idx >= 0 && idx < model.design().parts.size()) {
                    Part sp = model.design().parts.get(idx);
                    if (!sp.isChip() && Parts.get(sp.type) != null) {
                        target = sp.type;
                    }
                }
            }
            minecraft.setScreen(GuideScreen.forPart(target, this, liveMode ? null : this::open));
            return true;
        }

        if (keyCode == GLFW.GLFW_KEY_F) {
            fitView();
            return true;
        }

        if (liveMode) {
            return super.keyPressed(keyCode, scanCode, modifiers);
        }

        boolean ctrl = hasControlDown();
        if (ctrl && keyCode == GLFW.GLFW_KEY_Z) {
            if (hasShiftDown()) {
                model.redo();
            } else {
                model.undo();
            }
            return true;
        }
        if (ctrl && keyCode == GLFW.GLFW_KEY_Y) {
            model.redo();
            return true;
        }
        if (ctrl && keyCode == GLFW.GLFW_KEY_A) {
            model.selectAll();
            return true;
        }
        if (ctrl && keyCode == GLFW.GLFW_KEY_C) {
            model.copy();
            return true;
        }
        if (ctrl && keyCode == GLFW.GLFW_KEY_X) {
            model.cut();
            return true;
        }
        if (ctrl && keyCode == GLFW.GLFW_KEY_V) {
            model.paste(2, 2);
            return true;
        }
        if (ctrl && keyCode == GLFW.GLFW_KEY_S) {
            saveCurrentDraft();
            return true;
        }

        switch (keyCode) {
            case GLFW.GLFW_KEY_R -> { model.rotateSelected(); return true; }
            case GLFW.GLFW_KEY_DELETE, GLFW.GLFW_KEY_BACKSPACE -> {
                if (wire.isEmpty()) {
                    model.deleteSelected();
                } else {
                    deleteWire();
                }
                return true;
            }
            default -> {
            }
        }
        if (!advanced) {
            return super.keyPressed(keyCode, scanCode, modifiers); // no tool without a button that shows it
        }
        switch (keyCode) {
            case GLFW.GLFW_KEY_L -> { model.toggleLayer(); return true; }
            case GLFW.GLFW_KEY_1 -> { model.setTool(EditorModel.Tool.SELECT); return true; }
            case GLFW.GLFW_KEY_2, GLFW.GLFW_KEY_W -> { model.setTool(EditorModel.Tool.WIRE); return true; }
            case GLFW.GLFW_KEY_3 -> { model.setTool(EditorModel.Tool.TRACE); return true; }
            case GLFW.GLFW_KEY_4 -> { model.setTool(EditorModel.Tool.VIA); return true; }
            case GLFW.GLFW_KEY_5, GLFW.GLFW_KEY_E -> { model.setTool(EditorModel.Tool.ERASE); return true; }
            default -> {
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (modal == ModalKind.CODE && codeModal != null) {
            return codeModal.charTyped(codePoint);
        }
        return super.charTyped(codePoint, modifiers);
    }
}
