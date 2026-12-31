package com.cem.create_circuit.client.editor;

import com.cem.create_circuit.logic.Assembler;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.Tracer;
import com.cem.create_circuit.logic.wrench.Lexer;
import com.cem.create_circuit.logic.wrench.Library;
import com.cem.create_circuit.logic.wrench.Wrench;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.function.IntConsumer;

/**
 * Brass-workshop modal for the program of a processor, in {@link Wrench} or assembly, and for
 * ROM hex/text data. Includes line numbers, error highlighting, live status, and a compact
 * reference. A Wrench program can be looked at as assembly and, one way only, turned into it, and
 * it can be run line by line with its values in view.
 */
final class CodeModal {

    private enum Mode { WRENCH, ASSEMBLY, HEX }

    /** What a Wrench program is shown as; the other modes only have their text. */
    private enum Page { TEXT, ASSEMBLY, TRIAL, LIBRARIES }

    private record Area(int x, int y, int w, int h, IntConsumer click) {
    }

    private static final int NUMBER_COLOR = 0xFF7FB8D8;
    private static final int TEXT_COLOR = 0xFF8CC97A;
    private static final int LINE_H = 10;
    private static final int GUTTER = 24;
    private static final int LIBRARY_TAB = 72;
    /** Instructions per tick of a running trial, as many as a new processor has. */
    private static final int TRIAL_SPEED = 100;
    /** Shown in grey while a program is empty. */
    private static final List<String> STARTER = List.of("# Try this:", "forever", "  output 0 = input 0", "  wait 1 second", "end");

    private Mode mode;
    private final BiConsumer<String, byte[]> onApply;
    private final Runnable onClose;
    /** The program of a running board can be read, copied and tried, but not changed. */
    private final boolean readOnly;

    private CodeText text;
    private int scrollLine;
    private int scrollX;
    /** The view moves to the cursor in the next frame. */
    private boolean follow = true;
    private boolean dragging;
    private long lastClick;
    private boolean showRef = true;

    /** Result of the text as it stands now. */
    private byte[] code;
    private int steps;
    private int errorLine;
    private String error;
    /** What a Wrench program turns into, for the read-only assembly page. */
    private List<String> assembly = List.of();
    private Page page = Page.TEXT;
    private int assemblyScroll;
    private Wrench.Result program;
    private Tracer trial;
    private boolean running;
    private final List<Area> areas = new ArrayList<>();
    private boolean confirmConvert;
    /** The libraries the program uses or used while this window was open; it keeps its copies. */
    private final List<Library> libraries = new ArrayList<>();
    private LibraryPage shelf;
    private int blink;

    /** Lines that were run one by one on the page that tries the program. */
    private int linesTried;
    /** Room at the top that belongs to the lesson. */
    private int lessonH;

    // Layout bounds computed on render
    private int mx, my, mw, mh;
    private int edX, edY, edW, edH;
    private int applyX, applyY, applyW, applyH;
    private int cancelX, cancelY, cancelW, cancelH;
    private int refBtnX, refBtnY, refBtnW, refBtnH;
    private int tabX, tabY, tabW, tabH;
    private int convertX, convertW;

    CodeModal(boolean romMode, String initialSource, byte[] initialData,
              BiConsumer<String, byte[]> onApply, Runnable onClose, boolean readOnly) {
        this.readOnly = readOnly;
        this.onApply = onApply;
        this.onClose = onClose;

        String source = initialSource != null ? initialSource : "";
        mode = romMode ? Mode.HEX : source.isBlank() || Wrench.isWrench(source) ? Mode.WRENCH : Mode.ASSEMBLY;
        source = Wrench.source(source);
        if (mode == Mode.WRENCH) {
            libraries.addAll(Library.in(source));
            source = Library.main(source);
        }
        if (romMode && source.isEmpty() && initialData != null && initialData.length > 0) {
            source = formatHex(initialData);
        }
        text = new CodeText(source);
        reassemble();
    }

    private static String formatHex(byte[] data) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < data.length; i++) {
            if (i > 0) {
                sb.append((i & 15) == 0 ? '\n' : ' ');
            }
            sb.append(String.format("%02X", data[i] & 255));
        }
        return sb.toString();
    }

    private void reassemble() {
        String src = text.text();
        running = false;
        confirmConvert = false;
        if (mode == Mode.WRENCH) {
            takeLibraries(src);
            Wrench.Result r = Wrench.compile(Library.join(src, libraries));
            program = r;
            code = r.code();
            steps = r.steps();
            errorLine = r.errorLine();
            error = r.ok() ? null : message("wrench.create_circuit.", r.errorLine(), r.error());
            assembly = r.ok() ? List.of(r.asm().split("\n")) : List.of();
        } else {
            Assembler.Result r = mode == Mode.HEX ? Assembler.hex(src) : Assembler.assemble(src);
            code = r.code();
            errorLine = r.errorLine();
            error = r.ok() ? null : message("asm.create_circuit.", r.errorLine(), r.error());
        }
        if (error == null && !Design.storable(stored())) {
            error = Component.translatable("editor.create_circuit.code.too_long").getString();
        }
    }

    /** The text as it is kept in the part. */
    private String stored() {
        return mode == Mode.WRENCH ? Wrench.HEADER + complete() : text.text();
    }

    /** The program with the libraries it asks for. */
    private String complete() {
        String src = text.text();
        List<Library> used = new ArrayList<>();
        for (Library.Import wanted : Library.imports(src)) {
            libraries.stream().filter(l -> l.fits(wanted)).findFirst().filter(l -> !used.contains(l)).ifPresent(used::add);
        }
        return Library.join(src, used);
    }

    /** Takes from the shelf what the program does not have yet. */
    private void takeLibraries(String src) {
        for (Library.Import wanted : Library.imports(src)) {
            if (!readOnly && libraries.stream().noneMatch(l -> l.fits(wanted))) {
                Library found = LibraryPage.SHELF.find(wanted);
                if (found != null) {
                    libraries.add(found);
                }
            }
        }
    }

    /** Gives the program the newest versions on the shelf, but for those with a version behind the name. */
    int renewLibraries() {
        int changed = 0;
        for (Library.Import wanted : Library.imports(text.text())) {
            Library found = LibraryPage.SHELF.find(wanted);
            if (found != null && !libraries.contains(found)) {
                libraries.removeIf(l -> l.fits(wanted));
                libraries.add(found);
                changed++;
            }
        }
        reassemble();
        return changed;
    }

    boolean imports(Library library) {
        return Library.imports(text.text()).stream().anyMatch(library::fits);
    }

    /** Writes the import in front of the program. */
    void addImport(Library library) {
        int line = text.line();
        int col = text.col();
        text.moveTo(0, 0, false);
        change(() -> text.insert("import \"" + library.name() + "\"\n"));
        text.moveTo(line + 1, col, false);
        follow = true;
    }

    /** A library that was missing may be there now. */
    void shelfChanged() {
        if (error != null) {
            reassemble();
        }
    }

    boolean canImport() {
        return !readOnly && mode == Mode.WRENCH;
    }

    void apply() {
        if (error == null && !readOnly) {
            onApply.accept(stored(), code);
            onClose.run();
        }
    }

    String source() {
        return text.text();
    }

    int linesTried() {
        return linesTried;
    }

    /** Writes a program into the window, for the lessons. */
    void write(String source) {
        text = new CodeText(source);
        mode = Mode.WRENCH;
        page = Page.TEXT;
        scrollLine = 0;
        scrollX = 0;
        int at = text.lines().size() - 1;
        for (int i = at; i >= 0; i--) {
            if (text.lines().get(i).isBlank()) {
                at = i; // the gap that is meant to be filled
            }
        }
        text.moveTo(at, Integer.MAX_VALUE, false);
        reassemble();
    }

    /** Leaves room for the lesson above the window. */
    void below(int height) {
        lessonH = height;
    }

    /** Opens the assembly page of a Wrench program. */
    void showAssembly(boolean show) {
        if (mode == Mode.WRENCH) {
            page = show ? Page.ASSEMBLY : Page.TEXT;
            confirmConvert = false;
            running = false;
            follow = true;
        } else if (!show && !readOnly && mode == Mode.ASSEMBLY && text.text().isBlank()) {
            // nothing to lose: an empty program may change its language
            mode = Mode.WRENCH;
            page = Page.TEXT;
            reassemble();
        }
    }

    /** Opens the page that runs the program line by line. */
    void showTrial() {
        if (canTry()) {
            page = Page.TRIAL;
            running = false;
            trial = new Tracer(program);
            followTrial();
        }
    }

    void showLibraries() {
        page = Page.LIBRARIES;
        confirmConvert = false;
        running = false;
        shelf = shelf == null ? new LibraryPage(this) : shelf;
        shelf.open();
    }

    private boolean canTry() {
        return mode == Mode.WRENCH && error == null && !text.text().isBlank();
    }

    void nextTrialLine() {
        running = false;
        linesTried++;
        trial.next();
        followTrial();
    }

    private void followTrial() {
        int line = trial.line() - 1;
        int visible = Math.max(1, (edH - 4) / LINE_H);
        if (line >= 0 && (line < scrollLine || edH > 0 && line >= scrollLine + visible)) {
            scrollLine = Math.max(0, line - visible / 2);
        }
        scrollX = 0;
    }

    /** From here on the program is assembly. The first click only asks. */
    private void convert() {
        if (!confirmConvert) {
            confirmConvert = true;
            return;
        }
        text = new CodeText(String.join("\n", assembly));
        mode = Mode.ASSEMBLY;
        page = Page.TEXT;
        scrollLine = 0;
        scrollX = 0;
        reassemble();
    }

    private boolean canConvert() {
        return !readOnly && page == Page.ASSEMBLY && error == null && !text.text().isBlank();
    }

    void tick() {
        blink++;
        if (page == Page.TRIAL && running) {
            trial.tick(TRIAL_SPEED);
            followTrial();
            running = !trial.halted();
        }
    }

    private void computeLayout(int screenW, int screenH) {
        mw = Math.min(screenW - 20, 480);
        mh = Math.min(screenH - lessonH - (lessonH > 0 ? 8 : 20), 300);
        mx = (screenW - mw) / 2;
        my = lessonH + (screenH - lessonH - mh) / 2;

        boolean refVisible = page == Page.TRIAL || showRef && mw >= 340 && page != Page.LIBRARIES;
        int refW = !refVisible ? 0 : page == Page.TRIAL ? Math.min(170, mw / 2) : 132;
        edX = mx + 6;
        edY = my + 36;
        edW = mw - 12 - (refVisible ? refW + 4 : 0);
        edH = mh - 70;

        applyW = 58;
        applyH = 16;
        applyX = mx + mw - applyW - 6;
        applyY = my + mh - 21;

        cancelW = 54;
        cancelH = 16;
        cancelX = readOnly ? mx + mw - cancelW - 6 : applyX - cancelW - 4;
        cancelY = applyY;

        convertW = 108;
        convertX = cancelX - convertW - 4;

        tabW = 58;
        tabH = 14;
        tabX = mx + 6;
        tabY = my + 19;

        refBtnW = 46;
        refBtnH = 14;
        refBtnX = mx + mw - refBtnW - 6;
        refBtnY = my + 19;
    }

    void render(GuiGraphics g, Font font, int screenW, int screenH, int mouseX, int mouseY) {
        computeLayout(screenW, screenH);
        g.fill(0, 0, screenW, screenH, 0x99000000);
        Component title = Component.translatable(mode == Mode.HEX ? "editor.create_circuit.code.rom_title"
                : "editor.create_circuit.code.mcu_title");
        UiTheme.drawWindow(g, font, title, mx, my, mw, mh);
        if (mode != Mode.HEX) {
            boolean wrench = mode == Mode.WRENCH && page == Page.TEXT;
            UiTheme.drawButton(g, font, tabX, tabY, tabW, tabH, "Wrench", wrench,
                    inside(mouseX, mouseY, tabX, tabY, tabW, tabH), mode == Mode.WRENCH || text.text().isBlank());
            UiTheme.drawButton(g, font, tabX + tabW + 2, tabY, tabW, tabH, "Assembly",
                    mode == Mode.ASSEMBLY || page == Page.ASSEMBLY, inside(mouseX, mouseY, tabX + tabW + 2, tabY, tabW, tabH), true);
            if (mode == Mode.WRENCH) {
                UiTheme.drawButton(g, font, tabX + 2 * (tabW + 2), tabY, tabW, tabH,
                        Component.translatable("editor.create_circuit.code.trial").getString(), page == Page.TRIAL,
                        inside(mouseX, mouseY, tabX + 2 * (tabW + 2), tabY, tabW, tabH), canTry());
                if (canImport()) {
                    UiTheme.drawButton(g, font, tabX + 3 * (tabW + 2), tabY, LIBRARY_TAB, tabH,
                            Component.translatable("editor.create_circuit.code.libraries").getString(), page == Page.LIBRARIES,
                            inside(mouseX, mouseY, tabX + 3 * (tabW + 2), tabY, LIBRARY_TAB, tabH), true);
                }
            }
        }

        if (mw >= 340 && page != Page.TRIAL && page != Page.LIBRARIES) {
            UiTheme.drawButton(g, font, refBtnX, refBtnY, refBtnW, refBtnH,
                    Component.translatable("editor.create_circuit.code.ref").getString(),
                    showRef, inside(mouseX, mouseY, refBtnX, refBtnY, refBtnW, refBtnH), true);
        }

        if (page == Page.LIBRARIES) {
            shelf.render(g, font, edX, edY, edW, edH, mouseX, mouseY, (blink / 10) % 2 == 0);
        } else {
            drawCode(g, font);
        }
        areas.clear();
        if (page == Page.TRIAL) {
            drawTrial(g, font, mouseX, mouseY);
            return;
        }

        // Instruction reference sidebar
        if (showRef && mw >= 340 && page != Page.LIBRARIES) {
            int rx = edX + edW + 4;
            int ry = edY;
            int rw = mx + mw - rx - 6;
            UiTheme.drawPanel(g, rx, ry, rw, edH);
            g.enableScissor(rx + 2, ry + 2, rx + rw - 2, ry + edH - 2);
            String[] refLines = mode == Mode.WRENCH && page == Page.TEXT ? new String[]{
                    "WRENCH",
                    "x = input 0 + 1",
                    "output 0 = x",
                    "if x > 5 and x < 9",
                    "else if x == 2",
                    "else ... end",
                    "forever ... end",
                    "while x < 5 ... end",
                    "repeat 3 times ... end",
                    "wait 2 seconds",
                    "print \"HI\", x, line",
                    "for i = 1 to 9 ... end",
                    "break",
                    "list a 8    a[0] = 5",
                    "table t = 1, 2, 3",
                    "define add x, y",
                    "import \"name\"  name.add",
                    "return x + y",
                    "power on / power off",
                    "stop",
                    "+ - * / mod  not or",
                    "key random",
                    "volts battery watts",
                    "send 3, x   receive(3)",
                    "waiting(3)",
                    "go 120, 64, -300",
                    "distance left right",
                    "above below heading",
                    "speed nose_up nose_down",
                    "lean_left lean_right",
                    "big n: up to 65535"
            } : mode == Mode.HEX ? new String[]{
                    "ROM HEX FORMAT",
                    "00 FF 1A 2B",
                    "\"TEXT\", 0A, 00",
                    "; comment",
                    "Max 4096 bytes",
                    "PG(4b) + A(8b)",
                    "= 12-bit addr"
            } : new String[]{
                    "MCU ISA (r0..r7)",
                    "mov r, r|imm",
                    "add sub adc cmp",
                    "and or xor mul",
                    "div mod inc dec",
                    "shl shr not rnd",
                    "ld r,[a] st [a],r",
                    "lpm r,[r] (.data)",
                    "in r,0|1  out 0..2,r",
                    "jmp jz jnz jc jnc",
                    "call lbl  ret  hlt",
                    "wait ticks",
                    ".const N 10",
                    "lbl: .data \"HI\",0"
            };
            for (int i = 0; i < refLines.length; i++) {
                int y = ry + 4 + i * 10;
                if (y + 8 > ry + edH) {
                    break;
                }
                g.drawString(font, refLines[i], rx + 4, y, i == 0 ? UiTheme.BRASS_LIGHT : UiTheme.TEXT_MUTED, false);
            }
            g.disableScissor();
        }

        // Status, up to two lines beside the buttons
        int sy = edY + edH + 5;
        boolean converting = canConvert();
        int room = (converting ? convertX : cancelX) - mx - 14;
        String status = error != null ? error : confirmConvert && converting
                ? Component.translatable("editor.create_circuit.code.convert.sure").getString() : mode == Mode.WRENCH
                ? Component.translatable("editor.create_circuit.code.steps", steps, Wrench.MAX_STEPS).getString()
                : Component.translatable("editor.create_circuit.code.ok", used(code)).getString();
        int color = error != null ? 0xFFFF7A6B : confirmConvert && converting ? UiTheme.WARN : UiTheme.OK;
        List<FormattedCharSequence> wrapped = font.split(Component.literal(status), Math.max(60, room));
        for (int i = 0; i < Math.min(2, wrapped.size()); i++) {
            g.drawString(font, wrapped.get(i), mx + 8, sy + i * 10, color, false);
        }

        boolean canApply = error == null;
        if (converting) {
            UiTheme.drawButton(g, font, convertX, cancelY, convertW, cancelH,
                    Component.translatable("editor.create_circuit.code.convert").getString(),
                    confirmConvert, inside(mouseX, mouseY, convertX, cancelY, convertW, cancelH), true);
        }
        UiTheme.drawButton(g, font, cancelX, cancelY, cancelW, cancelH,
                Component.translatable(readOnly ? "editor.create_circuit.close" : "editor.create_circuit.cancel").getString(),
                false, inside(mouseX, mouseY, cancelX, cancelY, cancelW, cancelH), true);
        if (!readOnly) {
            UiTheme.drawButton(g, font, applyX, applyY, applyW, applyH,
                    Component.translatable("editor.create_circuit.apply").getString(),
                    canApply, inside(mouseX, mouseY, applyX, applyY, applyW, applyH), canApply);
        }
    }

    private int textX() {
        return edX + GUTTER + 4 - scrollX;
    }

    private void drawCode(GuiGraphics g, Font font) {
        UiTheme.drawWell(g, edX, edY, edW, edH);
        int visible = Math.max(1, (edH - 4) / LINE_H);
        List<String> shown = page == Page.ASSEMBLY ? assembly : text.lines();
        boolean editing = page == Page.TEXT;
        if (editing && follow) {
            follow = false;
            scrollLine = Math.clamp(scrollLine, Math.max(0, text.line() - visible + 1), text.line());
            int at = font.width(shown.get(text.line()).substring(0, text.col()));
            int room = edW - GUTTER - 12;
            scrollX = Math.clamp(scrollX, Math.max(0, at - room), at);
        }
        int left = page == Page.ASSEMBLY ? edX + GUTTER + 4 : textX();
        int top = page == Page.ASSEMBLY ? assemblyScroll : scrollLine;
        int bad = editing ? errorLine : 0;
        int current = page == Page.TRIAL ? trial.line() : editing ? text.line() + 1 : 0;

        g.enableScissor(edX + GUTTER + 1, edY + 1, edX + edW - 1, edY + edH - 1);
        if (editing && !readOnly && mode == Mode.WRENCH && text.isEmpty()) {
            for (int i = 0; i < STARTER.size() && i < visible; i++) {
                g.drawString(font, STARTER.get(i), left + 4, edY + 3 + i * LINE_H, UiTheme.FRAME, false);
            }
        }
        for (int i = 0; i < visible && top + i < shown.size(); i++) {
            int n = top + i;
            int y = edY + 3 + i * LINE_H;
            String s = shown.get(n);
            if (n + 1 == bad || n + 1 == current) {
                g.fill(edX + GUTTER + 1, y - 1, edX + edW - 1, y + LINE_H - 1,
                        n + 1 == bad ? 0x55D9483B : page == Page.TRIAL ? 0x66FFC24A : 0x22FFC24A);
            }
            if (editing && text.selecting() && n >= text.startLine() && n <= text.endLine()) {
                int a = n == text.startLine() ? font.width(s.substring(0, text.startCol())) : 0;
                int b = n == text.endLine() ? font.width(s.substring(0, text.endCol())) : font.width(s) + 4;
                g.fill(left + a, y - 1, left + b, y + LINE_H - 1, 0x884A7FA8);
            }
            if (mode == Mode.WRENCH && page != Page.ASSEMBLY) {
                drawWrench(g, font, s, left, y);
            } else {
                boolean comment = mode != Mode.HEX && s.stripLeading().startsWith(";");
                g.drawString(font, s, left, y, comment ? UiTheme.TEXT_MUTED : UiTheme.TEXT, false);
            }
            if (editing && n == text.line() && (blink / 10) % 2 == 0) {
                int x = left + font.width(s.substring(0, text.col()));
                g.fill(x, y - 1, x + 1, y + 8, UiTheme.SIGNAL);
            }
        }
        g.disableScissor();

        g.fill(edX + 1, edY + 1, edX + GUTTER, edY + edH - 1, 0xFF161917);
        g.fill(edX + GUTTER, edY + 1, edX + GUTTER + 1, edY + edH - 1, UiTheme.FRAME_DARK);
        for (int i = 0; i < visible && top + i < shown.size(); i++) {
            String number = Integer.toString(top + i + 1);
            g.drawString(font, number, edX + GUTTER - font.width(number) - 2, edY + 3 + i * LINE_H,
                    top + i + 1 == bad ? UiTheme.ERROR : top + i + 1 == current && page == Page.TRIAL ? UiTheme.SIGNAL : UiTheme.TEXT_MUTED, false);
        }
    }

    /** Values, pins and screen of the program that is being tried, and the buttons that move it on. */
    private void drawTrial(GuiGraphics g, Font font, int mouseX, int mouseY) {
        int x = edX + edW + 4;
        int w = mx + mw - x - 6;
        UiTheme.drawPanel(g, x, edY, w, edH);
        g.enableScissor(x + 2, edY + 2, x + w - 2, edY + edH - 2);

        List<String> screen = new ArrayList<>(trial.text());
        while (!screen.isEmpty() && screen.getLast().isEmpty()) {
            screen.removeLast();
        }
        int rows = 4;
        int screenY = edY + edH - rows * LINE_H - 6;
        UiTheme.drawWell(g, x + 3, screenY, w - 6, rows * LINE_H + 3);
        for (int i = 0; i < Math.min(rows, screen.size()); i++) {
            g.drawString(font, screen.get(screen.size() - Math.min(rows, screen.size()) + i), x + 6, screenY + 2 + i * LINE_H, TEXT_COLOR, false);
        }

        int pinY = screenY - 2 * LINE_H - 8;
        for (int port = 0; port < 2; port++) {
            int pin = port;
            String label = "IN" + port + " ";
            int bx = x + 4 + port * (w / 2);
            int lw = font.width(label);
            boolean over = inside(mouseX, mouseY, bx, pinY - 1, w / 2 - 6, LINE_H + 1);
            g.fill(bx + lw - 1, pinY - 2, bx + lw + 22, pinY + 9, over ? UiTheme.FRAME : UiTheme.FRAME_DARK);
            g.drawString(font, label, bx, pinY, UiTheme.TEXT_MUTED, false);
            g.drawString(font, Integer.toString(trial.input(port)), bx + lw + 1, pinY, NUMBER_COLOR, false);
            areas.add(new Area(bx, pinY - 1, w / 2 - 6, LINE_H + 1, by -> trial.input(pin, trial.input(pin) + by)));
        }
        g.drawString(font, "OUT " + trial.output(0) + "  " + trial.output(1) + "  " + trial.output(2), x + 4, pinY + LINE_H + 2, UiTheme.TEXT, false);

        g.drawString(font, Component.translatable("editor.create_circuit.code.trial.values").getString(), x + 4, edY + 4, UiTheme.BRASS_LIGHT, false);
        int y = edY + 4 + LINE_H;
        List<Wrench.Slot> memory = program.memory();
        for (int i = 0; i < memory.size(); i++) {
            Wrench.Slot slot = memory.get(i);
            if (y + 2 * LINE_H > pinY && i < memory.size() - 1) {
                g.drawString(font, "+" + (memory.size() - i), x + 4, y, UiTheme.TEXT_MUTED, false);
                break;
            }
            g.drawString(font, slot.name(), x + 4, y, UiTheme.TEXT, false);
            StringBuilder value = new StringBuilder();
            for (int k = 0; k < Math.max(1, slot.size()); k++) {
                value.append(k == 0 ? "" : " ").append(trial.value(slot, k));
            }
            int vx = x + 4 + Math.max(54, font.width(slot.name()) + 6);
            g.drawString(font, font.plainSubstrByWidth(value.toString(), x + w - 4 - vx), vx, y, NUMBER_COLOR, false);
            y += LINE_H;
        }
        g.disableScissor();

        String seconds = String.format(Locale.ROOT, "%.1f", trial.ticks() / 20.0);
        g.drawString(font, trial.halted() ? Component.translatable("editor.create_circuit.code.trial.over").getString()
                : Component.translatable("editor.create_circuit.code.trial.at", trial.line(), seconds).getString(),
                mx + 8, edY + edH + 5, trial.halted() ? UiTheme.WARN : UiTheme.OK, false);
        g.drawString(font, Component.translatable("editor.create_circuit.code.trial.hint").getString(), mx + 8, edY + edH + 15, UiTheme.TEXT_MUTED, false);
        int bw = 62;
        trialButton(g, font, mx + mw - 6 - bw, bw, "next", true, !trial.halted(), mouseX, mouseY, this::nextTrialLine);
        trialButton(g, font, mx + mw - 8 - 2 * bw, bw, running ? "pause" : "run", running, !trial.halted(), mouseX, mouseY, () -> running = !running);
        trialButton(g, font, mx + mw - 10 - 3 * bw, bw, "restart", false, true, mouseX, mouseY, () -> {
            trial.reset();
            running = false;
            followTrial();
        });
    }

    private void trialButton(GuiGraphics g, Font font, int x, int w, String key, boolean lit, boolean enabled,
                             int mouseX, int mouseY, Runnable action) {
        UiTheme.drawButton(g, font, x, applyY, w, applyH, Component.translatable("editor.create_circuit.code.trial." + key).getString(),
                lit, inside(mouseX, mouseY, x, applyY, w, applyH), enabled);
        if (enabled) {
            areas.add(new Area(x, applyY, w, applyH, by -> action.run()));
        }
    }

    private static void drawWrench(GuiGraphics g, Font font, String text, int x, int y) {
        for (Lexer.Token t : Lexer.tokens(text)) {
            int color = switch (t.kind()) {
                case KEYWORD -> UiTheme.BRASS_LIGHT;
                case NUMBER -> NUMBER_COLOR;
                case TEXT -> TEXT_COLOR;
                case COMMENT -> UiTheme.TEXT_MUTED;
                case BAD -> UiTheme.ERROR;
                default -> UiTheme.TEXT;
            };
            g.drawString(font, text.substring(t.start(), t.end()), x + font.width(text.substring(0, t.start())), y, color, false);
        }
    }

    /** {@code raw} is {@code key:detail}, several details are separated by |. */
    static String message(String prefix, int line, String raw) {
        return Component.translatable("editor.create_circuit.code.line", line, sentence(prefix, raw)).getString();
    }

    static Component sentence(String prefix, String raw) {
        int sep = raw.indexOf(':');
        String detail = raw.substring(sep + 1);
        Object[] args = detail.length() > 1 ? detail.split("\\|", -1) : new Object[]{detail};
        return Component.translatable(prefix + raw.substring(0, sep), args);
    }

    boolean mouseClicked(double mouseX, double mouseY, int button, Font font) {
        if (mode == Mode.WRENCH && inside(mouseX, mouseY, tabX + 2 * (tabW + 2), tabY, tabW, tabH)) {
            showTrial();
            return true;
        }
        if (canImport() && inside(mouseX, mouseY, tabX + 3 * (tabW + 2), tabY, LIBRARY_TAB, tabH)) {
            showLibraries();
            return true;
        }
        if (page == Page.LIBRARIES && shelf.mouseClicked(mouseX, mouseY)) {
            return true;
        }
        if (page == Page.TRIAL) {
            if (inside(mouseX, mouseY, tabX, tabY, tabW, tabH)) {
                showAssembly(false);
            } else if (inside(mouseX, mouseY, tabX + tabW + 2, tabY, tabW, tabH)) {
                showAssembly(true);
            } else {
                int by = (Screen.hasShiftDown() ? 16 : 1) * (button == 1 ? -1 : 1);
                List.copyOf(areas).stream().filter(a -> inside(mouseX, mouseY, a.x, a.y, a.w, a.h)).forEach(a -> a.click.accept(by));
            }
            return true;
        }
        if (!readOnly && inside(mouseX, mouseY, applyX, applyY, applyW, applyH)) {
            apply();
            return true;
        }
        if (inside(mouseX, mouseY, cancelX, cancelY, cancelW, cancelH)) {
            onClose.run();
            return true;
        }
        if (mode != Mode.HEX && inside(mouseX, mouseY, tabX, tabY, tabW, tabH)) {
            showAssembly(false);
            return true;
        }
        if (mode != Mode.HEX && inside(mouseX, mouseY, tabX + tabW + 2, tabY, tabW, tabH)) {
            showAssembly(true);
            return true;
        }
        if (canConvert() && inside(mouseX, mouseY, convertX, cancelY, convertW, cancelH)) {
            convert();
            return true;
        }
        if (mw >= 340 && page != Page.LIBRARIES && inside(mouseX, mouseY, refBtnX, refBtnY, refBtnW, refBtnH)) {
            showRef = !showRef;
            return true;
        }
        if (page == Page.TEXT && inside(mouseX, mouseY, edX, edY, edW, edH)) {
            pointAt(mouseX, mouseY, Screen.hasShiftDown(), font);
            long now = Util.getMillis();
            if (now - lastClick < 250) {
                text.selectWord();
            }
            lastClick = now;
            dragging = true;
            return true;
        }
        return true; // modal consumes all clicks
    }

    private void pointAt(double mouseX, double mouseY, boolean select, Font font) {
        int row = Math.clamp(scrollLine + (int) Math.floor((mouseY - edY - 3) / LINE_H), 0, text.lines().size() - 1);
        String line = text.lines().get(row);
        int at = (int) mouseX - textX();
        int col = 0;
        while (col < line.length() && font.width(line.substring(0, col + 1)) <= at + 2) {
            col++;
        }
        text.moveTo(row, col, select);
        follow = true;
        blink = 0;
    }

    void mouseDragged(double mouseX, double mouseY, Font font) {
        if (dragging && page == Page.TEXT) {
            pointAt(mouseX, mouseY, true, font);
        }
    }

    void mouseReleased() {
        dragging = false;
    }

    boolean mouseScrolled(double deltaY) {
        int by = -(int) Math.signum(deltaY) * 2;
        if (page == Page.LIBRARIES) {
            shelf.scroll(by);
        } else if (page == Page.ASSEMBLY) {
            assemblyScroll = Math.clamp(assemblyScroll + by, 0, Math.max(0, assembly.size() - 1));
        } else {
            scrollLine = Math.clamp(scrollLine + by, 0, Math.max(0, text.lines().size() - 1));
        }
        return true;
    }

    boolean keyPressed(int keyCode, int modifiers) {
        // AltGr arrives as Ctrl + Alt and writes signs such as [ on many keyboards
        boolean ctrl = (modifiers & GLFW.GLFW_MOD_CONTROL) != 0 && (modifiers & GLFW.GLFW_MOD_ALT) == 0;
        boolean shift = (modifiers & GLFW.GLFW_MOD_SHIFT) != 0;
        blink = 0;
        if (page == Page.TRIAL) {
            trialKey(keyCode);
            return true;
        }
        if (page == Page.LIBRARIES && !(ctrl && keyCode == GLFW.GLFW_KEY_S)) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                showAssembly(false);
            } else {
                shelf.keyPressed(keyCode, ctrl);
            }
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            onClose.run();
            return true;
        }
        if (ctrl && keyCode == GLFW.GLFW_KEY_S) {
            apply();
            return true;
        }
        if (ctrl && keyCode == GLFW.GLFW_KEY_C) {
            copy();
            return true;
        }
        if (page == Page.ASSEMBLY) {
            return true; // this page is only for reading
        }
        follow = true;
        if (ctrl) {
            shortcut(keyCode, shift);
            return true;
        }
        boolean wrench = mode == Mode.WRENCH;
        switch (keyCode) {
            case GLFW.GLFW_KEY_UP -> text.up(shift);
            case GLFW.GLFW_KEY_DOWN -> text.down(shift);
            case GLFW.GLFW_KEY_LEFT -> text.left(shift);
            case GLFW.GLFW_KEY_RIGHT -> text.right(shift);
            case GLFW.GLFW_KEY_HOME -> text.moveTo(text.line(), 0, shift);
            case GLFW.GLFW_KEY_END -> text.moveTo(text.line(), Integer.MAX_VALUE, shift);
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> change(() -> text.newLine(wrench));
            case GLFW.GLFW_KEY_BACKSPACE -> change(text::backspace);
            case GLFW.GLFW_KEY_DELETE -> change(text::delete);
            case GLFW.GLFW_KEY_TAB -> change(() -> text.tab(shift));
            default -> {
            }
        }
        return true;
    }

    private void shortcut(int keyCode, boolean shift) {
        switch (keyCode) {
            case GLFW.GLFW_KEY_A -> text.selectAll();
            case GLFW.GLFW_KEY_X -> {
                if (text.selecting()) {
                    copy();
                    change(text::delete);
                }
            }
            case GLFW.GLFW_KEY_V -> {
                String clip = Minecraft.getInstance().keyboardHandler.getClipboard();
                if (!clip.isEmpty()) {
                    // a whole program that was copied has its libraries behind it
                    if (mode == Mode.WRENCH && !readOnly) {
                        Library.in(clip).stream().filter(l -> libraries.stream().noneMatch(o -> o.name().equals(l.name())
                                && o.version().equals(l.version()))).forEach(libraries::add);
                    }
                    change(() -> text.insert(mode == Mode.WRENCH ? Library.main(clip) : clip));
                }
            }
            case GLFW.GLFW_KEY_Z -> change(shift ? text::redo : text::undo);
            case GLFW.GLFW_KEY_Y -> change(text::redo);
            default -> {
            }
        }
    }

    /** The selection, or everything when nothing is selected. */
    private void copy() {
        Minecraft.getInstance().keyboardHandler.setClipboard(page == Page.ASSEMBLY ? String.join("\n", assembly)
                : text.selecting() ? text.selected() : mode == Mode.WRENCH ? complete() : text.text());
    }

    private void change(Runnable edit) {
        if (readOnly) {
            return;
        }
        edit.run();
        reassemble();
    }

    private void trialKey(int keyCode) {
        switch (keyCode) {
            case GLFW.GLFW_KEY_ESCAPE -> showAssembly(false);
            case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_F10 -> nextTrialLine();
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> trial.press('\n');
            case GLFW.GLFW_KEY_BACKSPACE -> trial.press('\b');
            default -> {
            }
        }
    }

    boolean charTyped(char ch) {
        if (ch < 32 || ch == 127) {
            return false;
        }
        if (page == Page.TRIAL) {
            trial.press(ch);
        } else if (page == Page.LIBRARIES) {
            shelf.type(ch);
        } else if (page == Page.TEXT) {
            follow = true;
            change(() -> text.type(ch, mode == Mode.WRENCH));
        }
        return true;
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    /** Bytes in use. Program data sits in the last page, so the image length alone would count the gap before it. */
    private static int used(byte[] code) {
        int page = 15 * 256;
        if (code.length <= page) {
            return code.length;
        }
        int end = page;
        while (end > 0 && code[end - 1] == 0) {
            end--;
        }
        return (end + 1) / 2 * 2 + code.length - page;
    }
}
