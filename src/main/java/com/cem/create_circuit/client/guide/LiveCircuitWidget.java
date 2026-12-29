package com.cem.create_circuit.client.guide;

import com.cem.create_circuit.client.AnalogSymbols;
import com.cem.create_circuit.client.LedColors;
import com.cem.create_circuit.logic.Compiler;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.Netlist;
import com.cem.create_circuit.logic.Part;
import com.cem.create_circuit.logic.PartSpec;
import com.cem.create_circuit.logic.Parts;
import com.cem.create_circuit.logic.Port;
import com.cem.create_circuit.logic.Sim;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/**
 * Interactive mini-circuit embedded in a handbook page. Runs a real local {@link Sim} of a built-in
 * example so the reader can click switches, buttons, dials and redstone inputs and watch traces
 * light up amber and LEDs glow.
 */
public final class LiveCircuitWidget {

    private final String exampleId;
    private final Design design;
    private final Netlist netlist;
    private final Sim sim;

    // Bounding box of actual circuit content (in board cells) for tight, readable framing
    private final int minX, minY, spanX, spanY;

    // Last rendered screen coordinates for hit-testing
    private int boxX, boxY, boxW, boxH;
    private int canvasX, canvasY, cellPx;
    private int resetX, resetY, resetW, resetH;
    private int typed;

    public LiveCircuitWidget(String exampleId) {
        this(exampleId, Examples.get(exampleId));
    }

    LiveCircuitWidget(Design board) {
        this("", board);
    }

    private LiveCircuitWidget(String exampleId, Design src) {
        this.exampleId = exampleId;
        this.design = src == null ? new Design(0) : src.copy();
        this.netlist = Compiler.compile(this.design, Examples.SOURCE);
        this.sim = new Sim(this.netlist);
        this.sim.mail().echo();

        int x0 = design.width, y0 = design.height, x1 = 0, y1 = 0;
        for (Part p : design.parts) {
            PartSpec spec = Parts.resolve(p, Examples.SOURCE);
            int w = spec == null ? 4 : spec.width(p.rot);
            int h = spec == null ? 3 : spec.height(p.rot);
            x0 = Math.min(x0, p.x);
            y0 = Math.min(y0, p.y);
            x1 = Math.max(x1, p.x + w);
            y1 = Math.max(y1, p.y + h);
        }
        for (int layer = 0; layer < 2; layer++) {
            for (int y = 0; y < design.height; y++) {
                for (int x = 0; x < design.width; x++) {
                    if (design.copper[layer][design.index(x, y)] != 0) {
                        x0 = Math.min(x0, x);
                        y0 = Math.min(y0, y);
                        x1 = Math.max(x1, x + 1);
                        y1 = Math.max(y1, y + 1);
                    }
                }
            }
        }
        if (x1 <= x0 || y1 <= y0) {
            x0 = 0;
            y0 = 0;
            x1 = design.width;
            y1 = design.height;
        }
        this.minX = Math.clamp(x0 - 1, 0, design.width - 8); // room for the smallest view
        this.minY = Math.clamp(y0 - 1, 0, design.height - 6);
        int maxX = Math.min(design.width, x1 + 1);
        int maxY = Math.min(design.height, y1 + 1);
        this.spanX = Math.max(8, maxX - minX);
        this.spanY = Math.max(6, maxY - minY);
    }

    public String exampleId() {
        return exampleId;
    }

    public Sim sim() {
        return sim;
    }

    public void tick() {
        sim.tick();
    }

    public void reset() {
        sim.reset();
    }

    public int preferredHeight(int width) {
        int innerW = Math.max(60, width - 8);
        int cell = Math.clamp(innerW / spanX, 3, 9);
        int boardH = spanY * cell;
        return Math.clamp(boardH + 22, 68, 128);
    }

    public void render(GuiGraphics g, Font font, int x, int y, int width, int height, int mouseX, int mouseY) {
        this.boxX = x;
        this.boxY = y;
        this.boxW = width;
        this.boxH = height;

        int footerH = 14;
        int boardAreaH = Math.max(40, height - footerH - 4);
        int boardAreaW = Math.max(40, width - 6);

        g.fill(x, y, x + width, y + height, GuidePalette.BOARD_BG);
        GuidePalette.drawBorder(g, x, y, width, height, GuidePalette.BRASS_DARK);

        cellPx = Math.max(2, Math.min(boardAreaW / spanX, boardAreaH / spanY));
        int drawW = spanX * cellPx;
        int drawH = spanY * cellPx;
        canvasX = x + (width - drawW) / 2;
        canvasY = y + 2 + (boardAreaH - drawH) / 2;

        if (cellPx >= 4) {
            for (int cy = 0; cy <= spanY; cy += 2) {
                for (int cx = 0; cx <= spanX; cx += 2) {
                    g.fill(canvasX + cx * cellPx, canvasY + cy * cellPx,
                            canvasX + cx * cellPx + 1, canvasY + cy * cellPx + 1, GuidePalette.BOARD_GRID);
                }
            }
        }

        drawCopperLayer(g, Design.BOTTOM, GuidePalette.COPPER_BOTTOM);
        drawCopperLayer(g, Design.TOP, GuidePalette.COPPER_TOP);

        for (int cy = minY; cy < minY + spanY; cy++) {
            for (int cx = minX; cx < minX + spanX; cx++) {
                int i = design.index(cx, cy);
                if ((design.copper[Design.TOP][i] & Design.VIA) != 0) {
                    int px = canvasX + (cx - minX) * cellPx + cellPx / 2;
                    int py = canvasY + (cy - minY) * cellPx + cellPx / 2;
                    int net = netlist.cellNet[Design.TOP][i];
                    int col = isNetActive(net) ? GuidePalette.SIGNAL_LIVE : GuidePalette.BRASS;
                    int r = Math.max(1, cellPx / 3);
                    g.fill(px - r, py - r, px + r + 1, py + r + 1, col);
                    if (r >= 2) {
                        g.fill(px, py, px + 1, py + 1, GuidePalette.BOARD_BG);
                    }
                }
            }
        }

        for (int idx = 0; idx < design.parts.size(); idx++) {
            Part p = design.parts.get(idx);
            PartSpec spec = Parts.resolve(p, Examples.SOURCE);
            if (spec == null) {
                continue;
            }
            int pw = spec.width(p.rot) * cellPx;
            int ph = spec.height(p.rot) * cellPx;
            int px = canvasX + (p.x - minX) * cellPx;
            int py = canvasY + (p.y - minY) * cellPx;
            boolean hovered = mouseX >= px && mouseX < px + pw && mouseY >= py && mouseY < py + ph;
            drawPart(g, font, idx, p, spec, px, py, pw, ph, hovered);
        }

        int fy = y + height - footerH;
        g.fill(x + 1, fy, x + width - 1, y + height - 1, GuidePalette.ANDESITE_DARK);
        g.fill(x + 1, fy, x + width - 1, fy + 1, GuidePalette.BOARD_BORDER);

        String resetLabel = Component.translatable("guide.create_circuit.demo.reset").getString();
        resetW = font.width(resetLabel) + 8;
        resetH = footerH - 3;
        resetX = x + width - resetW - 3;
        resetY = fy + 2;
        boolean resetHover = mouseX >= resetX && mouseX < resetX + resetW && mouseY >= resetY && mouseY < resetY + resetH;
        GuidePalette.drawButton(g, resetX, resetY, resetW, resetH, resetHover, true);
        g.drawString(font, resetLabel, resetX + 4, resetY + 1, GuidePalette.SIDEBAR_TEXT, false);

        String hint = Component.translatable("guide.create_circuit.demo.hint").getString();
        int maxHintW = resetX - x - 8;
        if (font.width(hint) > maxHintW) {
            hint = font.plainSubstrByWidth(hint, Math.max(10, maxHintW - 6)) + "...";
        }
        g.drawString(font, hint, x + 4, fy + 3, GuidePalette.BRASS_LIGHT, false);
    }

    private void drawCopperLayer(GuiGraphics g, int layer, int baseColor) {
        int half = cellPx / 2;
        int baseThick = Math.max(1, cellPx / 4);
        int liveThick = Math.max(baseThick + 1, (cellPx * 2) / 5);

        for (int cy = minY; cy < minY + spanY; cy++) {
            for (int cx = minX; cx < minX + spanX; cx++) {
                int i = design.index(cx, cy);
                int mask = design.copper[layer][i];
                if (mask == 0) {
                    continue;
                }
                int net = netlist.cellNet[layer][i];
                boolean active = isNetActive(net);
                boolean conflict = net >= 0 && sim.conflict(net);
                double volts = sim.volts(net);
                int color = conflict ? GuidePalette.SIGNAL_ERROR : !Double.isNaN(volts) ? AnalogSymbols.trace(volts, baseColor) : active ? GuidePalette.SIGNAL_LIVE : baseColor;
                int t = active || conflict ? liveThick : baseThick;
                int r0 = t / 2;
                int r1 = t - r0;

                int x0 = canvasX + (cx - minX) * cellPx;
                int y0 = canvasY + (cy - minY) * cellPx;
                int mx = x0 + half;
                int my = y0 + half;

                g.fill(mx - r0, my - r0, mx + r1, my + r1, color);
                if ((mask & Design.N) != 0) {
                    g.fill(mx - r0, y0, mx + r1, my + r1, color);
                }
                if ((mask & Design.S) != 0) {
                    g.fill(mx - r0, my - r0, mx + r1, y0 + cellPx, color);
                }
                if ((mask & Design.W) != 0) {
                    g.fill(x0, my - r0, mx + r1, my + r1, color);
                }
                if ((mask & Design.E) != 0) {
                    g.fill(mx - r0, my - r0, x0 + cellPx, my + r1, color);
                }
            }
        }
    }

    private void drawPart(GuiGraphics g, Font font, int idx, Part p, PartSpec spec,
                          int x, int y, int w, int h, boolean hovered) {
        Sim.Cell cell = sim.cell(idx);
        boolean interactive = isInteractive(p.type);
        int border = interactive && hovered ? GuidePalette.BRASS_LIGHT
                : interactive ? GuidePalette.BRASS : GuidePalette.ANDESITE_LIGHT;

        switch (p.type) {
            case "led" -> {
                boolean lit = cell != null && cell.in(0) != 0;
                g.fill(x, y, x + w, y + h, GuidePalette.PART_BODY);
                GuidePalette.drawBorder(g, x, y, w, h, lit ? GuidePalette.SIGNAL_LIVE : GuidePalette.ANDESITE_LIGHT);
                int pad = Math.max(1, Math.min(w, h) / 5);
                int lampColor = LedColors.of(p.param, lit);
                g.fill(x + pad, y + pad, x + w - pad, y + h - pad, lampColor);
                if (lit && w >= 8 && h >= 6) {
                    g.fill(x + pad + 1, y + pad + 1, x + pad + 3, y + pad + 2, 0xFFFFFFFF);
                }
            }
            case "switch", "button", "rs_in" -> {
                boolean on = cell != null && cell.out(0) != 0;
                g.fill(x, y, x + w, y + h, on ? GuidePalette.PART_ACTIVE : GuidePalette.PART_BODY);
                GuidePalette.drawBorder(g, x, y, w, h, on ? GuidePalette.SIGNAL_LIVE : border);
                int knobW = Math.max(3, w / 2 - 2);
                int knobX = on ? x + w - knobW - 2 : x + 2;
                g.fill(knobX, y + 2, knobX + knobW, y + h - 2, on ? GuidePalette.SIGNAL_LIVE : GuidePalette.ANDESITE_LIGHT);
            }
            case "dial" -> {
                int val = cell == null ? 0 : cell.out(0);
                g.fill(x, y, x + w, y + h, GuidePalette.PART_BODY);
                GuidePalette.drawBorder(g, x, y, w, h, border);
                drawCenteredTiny(g, font, Integer.toString(val), x, y, w, h, GuidePalette.SIGNAL_LIVE);
            }
            case "hex" -> {
                int val = cell == null ? 0 : cell.in(0);
                g.fill(x, y, x + w, y + h, 0xFF141816);
                GuidePalette.drawBorder(g, x, y, w, h, GuidePalette.BRASS_DARK);
                String hex = String.format(Locale.ROOT, "%02X", val & 255);
                drawCenteredTiny(g, font, hex, x, y, w, h, GuidePalette.SIGNAL_LIVE);
            }
            case "rs_out", "speed_out", "buzzer" -> {
                boolean on = cell != null && cell.in(0) != 0;
                g.fill(x, y, x + w, y + h, on ? GuidePalette.PART_ACTIVE : GuidePalette.PART_BODY);
                GuidePalette.drawBorder(g, x, y, w, h, on ? GuidePalette.SIGNAL_LIVE : GuidePalette.ANDESITE_LIGHT);
                drawCenteredTiny(g, font, shortTag(p.type), x, y, w, h,
                        on ? GuidePalette.SIGNAL_LIVE : GuidePalette.SIDEBAR_MUTED);
            }
            case "probe" -> {
                g.fill(x, y, x + w, y + h, 0xFF141816);
                GuidePalette.drawBorder(g, x, y, w, h, GuidePalette.BRASS_DARK);
                drawCenteredTiny(g, font, Integer.toString(cell == null ? 0 : cell.in(0)), x, y, w, h, GuidePalette.SIGNAL_LIVE);
            }
            case "terminal" -> {
                g.fill(x, y, x + w, y + h, 0xFF141816);
                GuidePalette.drawBorder(g, x, y, w, h, GuidePalette.BRASS_DARK);
                String line = cell == null ? "" : Sim.lines(cell.memory()).getFirst();
                drawCenteredTiny(g, font, line.isEmpty() ? "_" : line.substring(Math.max(0, line.length() - 6)), x, y, w, h, GuidePalette.SIGNAL_LIVE);
            }
            case "pixels" -> {
                g.fill(x, y, x + w, y + h, 0xFF141816);
                GuidePalette.drawBorder(g, x, y, w, h, GuidePalette.BRASS_DARK);
                byte[] dots = cell == null ? new byte[0] : cell.memory();
                for (int i = 0; i < dots.length * 8; i++) {
                    if ((dots[i >> 3] >> (i & 7) & 1) != 0) {
                        int dx = x + 1 + i % Sim.PIXELS * (w - 3) / Sim.PIXELS, dy = y + 1 + i / Sim.PIXELS * (h - 3) / Sim.PIXELS;
                        g.fill(dx, dy, dx + 2, dy + 2, GuidePalette.SIGNAL_LIVE);
                    }
                }
            }
            default -> {
                g.fill(x, y, x + w, y + h, GuidePalette.PART_BODY);
                GuidePalette.drawBorder(g, x, y, w, h, interactive ? border : GuidePalette.BRASS_DARK);
                if (AnalogSymbols.draws(p.type)) {
                    AnalogSymbols.draw(g, font, p, spec, x + w / 2f, y + h / 2f, cellPx, cell == null ? 0 : sim.look(cell), cell != null && Sim.burnt(cell));
                } else {
                    drawCenteredTiny(g, font, shortTag(p.type), x, y, w, h, GuidePalette.SIDEBAR_TEXT);
                }
            }
        }

        for (int k = 0; k < spec.ports().size(); k++) {
            Port port = spec.ports().get(k);
            int px = canvasX + (p.x + spec.portX(port, p.rot) - minX) * cellPx + cellPx / 2;
            int py = canvasY + (p.y + spec.portY(port, p.rot) - minY) * cellPx + cellPx / 2;
            int net = idx < netlist.portNet.length && k < netlist.portNet[idx].length ? netlist.portNet[idx][k] : -1;
            int pinCol = isNetActive(net) ? GuidePalette.SIGNAL_LIVE : GuidePalette.BRASS;
            g.fill(px - 1, py - 1, px + 1, py + 1, pinCol);
        }

        // Optional small label above switches/buttons/LEDs when cellPx is roomy
        if (!p.label.isEmpty() && cellPx >= 5 && y - 8 >= boxY + 1) {
            g.pose().pushPose();
            float s = 0.65f;
            g.pose().translate(x, y - 6, 0);
            g.pose().scale(s, s, 1f);
            g.drawString(font, p.label, 0, 0, GuidePalette.SIDEBAR_TEXT, false);
            g.pose().popPose();
        }
    }

    private void drawCenteredTiny(GuiGraphics g, Font font, String text, int x, int y, int w, int h, int color) {
        if (w < 8 || h < 5) {
            return;
        }
        float scale = Math.min(1f, Math.min((w - 2f) / Math.max(1, font.width(text)), (h - 2f) / 8f));
        if (scale < 0.45f) {
            return;
        }
        g.pose().pushPose();
        float tx = x + (w - font.width(text) * scale) / 2f;
        float ty = y + (h - 7 * scale) / 2f;
        g.pose().translate(tx, ty, 0);
        g.pose().scale(scale, scale, 1f);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
    }

    private boolean isNetActive(int net) {
        return net >= 0 && sim.net(net) != 0;
    }

    private static boolean isInteractive(String type) {
        return switch (type) {
            case "switch", "button", "dial", "pot", "keyboard" -> true;
            default -> outside(type);
        };
    }

    /** Parts that get their value from the world; here a click stands in for the lever, the barrel or the cable. */
    private static boolean outside(String type) {
        return switch (type) {
            case "rs_in", "rs_ain", "link_in", "sensor", "bus_in", "data_in" -> true;
            default -> false;
        };
    }

    private static String shortTag(String type) {
        return switch (type) {
            case "and" -> "&";
            case "or" -> "OR";
            case "not" -> "!";
            case "nand" -> "NAND";
            case "nor" -> "NOR";
            case "xor" -> "XOR";
            case "xnor" -> "XNOR";
            case "mux" -> "MUX";
            case "clock" -> "CLK";
            case "pulse" -> "PLS";
            case "delay" -> "DLY";
            case "dff" -> "DFF";
            case "toggle" -> "TFF";
            case "rs_out" -> "RS";
            case "speed_out" -> "RPM";
            case "buzzer" -> "BUZ";
            default -> type.length() > 4 ? type.substring(0, 4).toUpperCase(Locale.ROOT) : type.toUpperCase(Locale.ROOT);
        };
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (mouseX < boxX || mouseX >= boxX + boxW || mouseY < boxY || mouseY >= boxY + boxH) {
            return false;
        }
        if (mouseX >= resetX && mouseX < resetX + resetW && mouseY >= resetY && mouseY < resetY + resetH) {
            reset();
            return true;
        }
        for (int idx = 0; idx < design.parts.size(); idx++) {
            Part p = design.parts.get(idx);
            if (!isInteractive(p.type)) {
                continue;
            }
            PartSpec spec = Parts.resolve(p, Examples.SOURCE);
            if (spec == null) {
                continue;
            }
            int px = canvasX + (p.x - minX) * cellPx;
            int py = canvasY + (p.y - minY) * cellPx;
            int pw = spec.width(p.rot) * cellPx;
            int ph = spec.height(p.rot) * cellPx;
            if (mouseX >= px && mouseX < px + pw && mouseY >= py && mouseY < py + ph) {
                interact(idx, p, button == 1 ? -16 : 16);
                return true;
            }
        }
        return false;
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
        if (mouseX < boxX || mouseX >= boxX + boxW || mouseY < boxY || mouseY >= boxY + boxH) {
            return false;
        }
        for (int idx = 0; idx < design.parts.size(); idx++) {
            Part p = design.parts.get(idx);
            if (!Parts.turns(p.type)) {
                continue;
            }
            PartSpec spec = Parts.resolve(p, Examples.SOURCE);
            if (spec == null) {
                continue;
            }
            int px = canvasX + (p.x - minX) * cellPx;
            int py = canvasY + (p.y - minY) * cellPx;
            int pw = spec.width(p.rot) * cellPx;
            int ph = spec.height(p.rot) * cellPx;
            if (mouseX >= px && mouseX < px + pw && mouseY >= py && mouseY < py + ph) {
                interact(idx, p, scrollY > 0 ? 16 : -16);
                return true;
            }
        }
        return false;
    }

    private void interact(int idx, Part p, int dialDelta) {
        Sim.Cell cell = sim.cell(idx);
        if (cell == null) {
            return;
        }
        if (p.type.equals("keyboard")) {
            sim.type('A' + typed++ % 26);
        } else if (outside(p.type)) {
            Port port = Parts.get(p.type).ports().getFirst();
            int most = (1 << port.width()) - 1;
            cell.drive(0, cell.out(0) == most ? 0 : Math.clamp(cell.out(0) + (port.width() == 8 ? dialDelta : Integer.signum(dialDelta)), 0, most));
            if (p.type.equals("link_in")) {
                cell.drive(1, cell.out(0) * 15);
            }
            sim.settle();
        } else {
            sim.use(cell, dialDelta);
            sim.settle();
        }
    }

    /** Triggers the first interactive control on this mini-circuit (used by automated screenshot tests). */
    public boolean clickFirstInteractive() {
        for (int idx = 0; idx < design.parts.size(); idx++) {
            Part p = design.parts.get(idx);
            if (isInteractive(p.type)) {
                interact(idx, p, 16);
                sim.tick();
                return true;
            }
        }
        return false;
    }
}
