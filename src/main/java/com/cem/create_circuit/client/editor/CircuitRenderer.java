package com.cem.create_circuit.client.editor;

import com.cem.create_circuit.client.render.Tones;
import com.cem.create_circuit.client.AnalogSymbols;
import com.cem.create_circuit.client.LedColors;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.DesignSource;
import com.cem.create_circuit.logic.Netlist;
import com.cem.create_circuit.logic.Part;
import com.cem.create_circuit.logic.PartSpec;
import com.cem.create_circuit.logic.Parts;
import com.cem.create_circuit.logic.Port;
import com.cem.create_circuit.logic.Router;
import com.cem.create_circuit.logic.Sim;
import com.cem.create_circuit.world.BoardRunner;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

final class CircuitRenderer {

    interface LiveState {
        int netValue(int net);

        boolean netConflict(int net);

        int partValue(int partIndex, Part part, Netlist netlist);

        byte[] screenMemory(int partIndex);

        default double volts(int net) {
            return Double.NaN;
        }

        default double amps(int partIndex) {
            return 0;
        }

        default boolean burnt(int partIndex) {
            return false;
        }
    }

    static final LiveState EMPTY_LIVE = new LiveState() {
        @Override public int netValue(int net) { return 0; }
        @Override public boolean netConflict(int net) { return false; }
        @Override public int partValue(int partIndex, Part part, Netlist netlist) { return 0; }
        @Override public byte[] screenMemory(int partIndex) { return null; }
    };

    static LiveState fromSim(Sim sim) {
        if (sim == null) {
            return EMPTY_LIVE;
        }
        return new LiveState() {
            @Override public int netValue(int net) { return sim.net(net); }
            @Override public boolean netConflict(int net) { return sim.conflict(net); }
            @Override public double volts(int net) { return sim.volts(net); }
            @Override public double amps(int part) { return sim.cell(part) == null ? 0 : sim.amps(sim.cell(part)); }
            @Override public boolean burnt(int part) { return sim.cell(part) != null && Sim.burnt(sim.cell(part)); }
            @Override public int partValue(int partIndex, Part part, Netlist netlist) {
                Sim.Cell c = sim.cell(partIndex);
                if (c == null) {
                    return 0;
                }
                return switch (part.type) {
                    case "switch", "button", "dial", "const1", "const8", "const16", "clock" -> c.out(0);
                    case "pot", "diode_led" -> sim.look(c);
                    default -> c.part().type.startsWith("pin_in") ? c.out(0) : (c.part().type.equals("led")
                            || c.part().type.equals("hex") || c.part().type.startsWith("probe")
                            || c.part().type.equals("buzzer") || c.part().type.equals("rs_out")
                            || c.part().type.equals("rs_aout") ? c.in(0) : 0);
                };
            }
            @Override public byte[] screenMemory(int partIndex) {
                Sim.Cell c = sim.cell(partIndex);
                return c == null ? null : c.memory();
            }
        };
    }

    static LiveState fromLivePorts(Netlist netlist, byte[] portValues, Map<Integer, byte[]> screens) {
        if (netlist == null || portValues == null || portValues.length == 0) {
            return EMPTY_LIVE;
        }
        int[] netVal = new int[netlist.nets];
        int k = 0;
        for (int[] pNets : netlist.portNet) {
            for (int net : pNets) {
                if (k < portValues.length && net >= 0 && net < netVal.length) {
                    netVal[net] = portValues[k] & 255;
                }
                k++;
            }
        }
        double[] netVolts = new double[netlist.nets];
        Arrays.fill(netVolts, Double.NaN);
        short[] currents = new short[netlist.portNet.length];
        ByteBuffer more = ByteBuffer.wrap(portValues, Math.min(k, portValues.length), Math.max(0, portValues.length - k));
        for (int[] pNets : netlist.portNet) {
            for (int net : pNets) {
                if (netlist.analog[net] && more.remaining() >= 2) {
                    netVolts[net] = more.getShort() / 100.0;
                }
            }
        }
        for (Netlist.Node n : netlist.nodes) {
            if (n.top() >= 0 && n.spec().category() == PartSpec.Category.ANALOG && more.remaining() >= 2) {
                currents[n.top()] = more.getShort();
            }
        }
        for (int[] pNets : netlist.portNet) {
            for (int net : pNets) {
                if (netlist.width[net] > 8 && more.hasRemaining()) {
                    netVal[net] = netVal[net] & 255 | (more.get() & 255) << 8;
                }
            }
        }
        return new LiveState() {
            @Override public double volts(int net) { return net >= 0 && net < netVolts.length ? netVolts[net] : Double.NaN; }
            @Override public double amps(int part) { return burnt(part) ? 0 : currents[part] / 10_000.0; }
            @Override public boolean burnt(int part) { return currents[part] == BoardRunner.BURNT; }
            @Override public int netValue(int net) { return net >= 0 && net < netVal.length ? netVal[net] : 0; }
            @Override public boolean netConflict(int net) { return false; }
            @Override public int partValue(int partIndex, Part part, Netlist nl) {
                if (partIndex < 0 || partIndex >= nl.portNet.length || nl.portNet[partIndex].length == 0) {
                    return 0;
                }
                if (part.type.equals("pot")) {
                    return currents[partIndex];
                }
                if (part.type.equals("diode_led")) {
                    return Sim.brightness(amps(partIndex));
                }
                return netValue(nl.portNet[partIndex][0]);
            }
            @Override public byte[] screenMemory(int partIndex) {
                return screens == null ? null : screens.get(partIndex);
            }
        };
    }

    private CircuitRenderer() {
    }

    static void render(GuiGraphics g, Font font,
                       int viewX, int viewY, int viewW, int viewH,
                       double camX, double camY, double zoom,
                       Design design, DesignSource source, Netlist netlist, LiveState live,
                       int activeLayer, boolean showActiveLayerEmphasis,
                       Set<Integer> selected,
                       int hoverGx, int hoverGy,
                       List<Router.Step> routePreview,
                       String placingType, int placingRot, boolean canPlace,
                       int[] selectRect,
                       int focusX, int focusY, int focusTicks) {
        g.enableScissor(viewX, viewY, viewX + viewW, viewY + viewH);
        g.fill(viewX, viewY, viewX + viewW, viewY + viewH, UiTheme.PANEL_DEEP);

        int bx0 = toScreenX(viewX, camX, zoom, 0);
        int by0 = toScreenY(viewY, camY, zoom, 0);
        int bx1 = toScreenX(viewX, camX, zoom, design.width);
        int by1 = toScreenY(viewY, camY, zoom, design.height);

        g.fill(bx0 + 2, by0 + 2, bx1 + 2, by1 + 2, 0x55000000);
        g.fill(bx0, by0, bx1, by1, UiTheme.BOARD);
        UiTheme.drawOutline(g, bx0 - 2, by0 - 2, bx1 - bx0 + 4, by1 - by0 + 4, UiTheme.BOARD_EDGE);
        UiTheme.drawOutline(g, bx0 - 1, by0 - 1, bx1 - bx0 + 2, by1 - by0 + 2, UiTheme.BRASS);

        if (zoom >= 6.0) {
            for (int x = 1; x < design.width; x++) {
                int sx = toScreenX(viewX, camX, zoom, x);
                if (sx >= viewX && sx < viewX + viewW) {
                    int col = (x & 3) == 0 ? UiTheme.BOARD_GRID_MAJOR : UiTheme.BOARD_GRID;
                    g.fill(sx, Math.max(viewY, by0), sx + 1, Math.min(viewY + viewH, by1), col);
                }
            }
            for (int y = 1; y < design.height; y++) {
                int sy = toScreenY(viewY, camY, zoom, y);
                if (sy >= viewY && sy < viewY + viewH) {
                    int col = (y & 3) == 0 ? UiTheme.BOARD_GRID_MAJOR : UiTheme.BOARD_GRID;
                    g.fill(Math.max(viewX, bx0), sy, Math.min(viewX + viewW, bx1), sy + 1, col);
                }
            }
        }

        int firstLayer = showActiveLayerEmphasis ? (activeLayer ^ 1) : Design.BOTTOM;
        int secondLayer = firstLayer ^ 1;
        drawCopperLayer(g, viewX, viewY, camX, camY, zoom, design, netlist, live, firstLayer, showActiveLayerEmphasis);
        drawCopperLayer(g, viewX, viewY, camX, camY, zoom, design, netlist, live, secondLayer, false);

        drawVias(g, viewX, viewY, camX, camY, zoom, design, netlist, live);

        for (int i = 0; i < design.parts.size(); i++) {
            Part part = design.parts.get(i);
            boolean isSel = selected != null && selected.contains(i);
            drawPart(g, font, viewX, viewY, camX, camY, zoom, part, i, source, netlist, live, isSel, hoverGx, hoverGy);
        }

        // ##wire-auto-route-preview
        if (routePreview != null && routePreview.size() >= 2) {
            drawRoutePreview(g, viewX, viewY, camX, camY, zoom, routePreview);
        }

        if (placingType != null && design.inside(hoverGx, hoverGy)) {
            drawPlacementGhost(g, font, viewX, viewY, camX, camY, zoom, placingType, hoverGx, hoverGy, placingRot, canPlace, source);
        }

        if (placingType == null && design.inside(hoverGx, hoverGy)) {
            int hx0 = toScreenX(viewX, camX, zoom, hoverGx);
            int hy0 = toScreenY(viewY, camY, zoom, hoverGy);
            int hx1 = toScreenX(viewX, camX, zoom, hoverGx + 1);
            int hy1 = toScreenY(viewY, camY, zoom, hoverGy + 1);
            UiTheme.drawOutline(g, hx0, hy0, Math.max(2, hx1 - hx0), Math.max(2, hy1 - hy0), 0x66FFC24A);
        }

        if (netlist != null && !netlist.issues.isEmpty()) {
            drawIssues(g, font, viewX, viewY, camX, camY, zoom, netlist.issues);
        }

        if (focusTicks > 0 && design.inside(focusX, focusY)) {
            int cx = toScreenX(viewX, camX, zoom, focusX + 0.5);
            int cy = toScreenY(viewY, camY, zoom, focusY + 0.5);
            int r = (int) Math.max(8, zoom * 0.9 + (focusTicks % 6));
            UiTheme.drawOutline(g, cx - r, cy - r, r * 2, r * 2, UiTheme.SIGNAL);
            UiTheme.drawOutline(g, cx - r - 1, cy - r - 1, r * 2 + 2, r * 2 + 2, UiTheme.ERROR);
        }

        if (selectRect != null) {
            int rx0 = Math.min(selectRect[0], selectRect[2]);
            int ry0 = Math.min(selectRect[1], selectRect[3]);
            int rx1 = Math.max(selectRect[0], selectRect[2]);
            int ry1 = Math.max(selectRect[1], selectRect[3]);
            g.fill(rx0, ry0, rx1, ry1, 0x33C79A4B);
            UiTheme.drawOutline(g, rx0, ry0, Math.max(1, rx1 - rx0), Math.max(1, ry1 - ry0), UiTheme.BRASS_LIGHT);
        }

        g.disableScissor();
    }

    private static void drawCopperLayer(GuiGraphics g, int viewX, int viewY, double camX, double camY, double zoom,
                                        Design design, Netlist netlist, LiveState live, int layer, boolean dimmed) {
        byte[] cells = design.copper[layer];
        int baseColor = layer == Design.TOP
                ? (dimmed ? UiTheme.COPPER_TOP_DIM : UiTheme.COPPER_TOP)
                : (dimmed ? UiTheme.COPPER_BOT_DIM : UiTheme.COPPER_BOT);
        int baseThick = Math.max(1, (int) Math.round(zoom * 0.22));

        for (int y = 0; y < design.height; y++) {
            for (int x = 0; x < design.width; x++) {
                int idx = y * design.width + x;
                int mask = cells[idx] & 15;
                if (mask == 0) {
                    continue;
                }
                int net = netlist == null || idx >= netlist.cellNet[layer].length ? -1 : netlist.cellNet[layer][idx];
                int width = net >= 0 && net < netlist.width.length ? netlist.width[net] : 1;
                int val = net >= 0 ? live.netValue(net) : 0;
                boolean conflict = net >= 0 && live.netConflict(net);
                boolean active = val != 0;

                double volts = net >= 0 ? live.volts(net) : Double.NaN;
                boolean analog = !Double.isNaN(volts);
                active &= !analog;

                int color = conflict ? UiTheme.ERROR : analog ? AnalogSymbols.trace(volts, baseColor) : active ? (dimmed ? 0x99FFC24A : UiTheme.SIGNAL) : baseColor;
                int thick = baseThick;
                if (width > 1) {
                    thick = Math.max(thick + 2, (int) Math.round(zoom * (width > 8 ? 0.5 : width == 8 ? 0.42 : 0.34)));
                }
                if (active) {
                    thick += 1;
                }
                if (analog && Math.abs(volts) >= 0.5) {
                    thick += Math.abs(volts) >= 3 ? 2 : 1;
                }
                int half = thick / 2;
                int rem = thick - half;

                int cx = toScreenX(viewX, camX, zoom, x + 0.5);
                int cy = toScreenY(viewY, camY, zoom, y + 0.5);
                int x0 = toScreenX(viewX, camX, zoom, x);
                int y0 = toScreenY(viewY, camY, zoom, y);
                int x1 = toScreenX(viewX, camX, zoom, x + 1);
                int y1 = toScreenY(viewY, camY, zoom, y + 1);

                if (active && !dimmed && zoom >= 8) {
                    g.fill(cx - half - 1, cy - half - 1, cx + rem + 1, cy + rem + 1, UiTheme.SIGNAL_GLOW);
                }
                g.fill(cx - half, cy - half, cx + rem, cy + rem, color);
                if ((mask & Design.N) != 0) {
                    g.fill(cx - half, y0, cx + rem, cy + rem, color);
                }
                if ((mask & Design.S) != 0) {
                    g.fill(cx - half, cy - half, cx + rem, y1, color);
                }
                if ((mask & Design.W) != 0) {
                    g.fill(x0, cy - half, cx + rem, cy + rem, color);
                }
                if ((mask & Design.E) != 0) {
                    g.fill(cx - half, cy - half, x1, cy + rem, color);
                }
            }
        }
    }

    private static void drawVias(GuiGraphics g, int viewX, int viewY, double camX, double camY, double zoom,
                                 Design design, Netlist netlist, LiveState live) {
        int r = Math.max(2, (int) Math.round(zoom * 0.28));
        int hole = Math.max(1, r / 2);
        for (int y = 0; y < design.height; y++) {
            for (int x = 0; x < design.width; x++) {
                int idx = y * design.width + x;
                if ((design.copper[Design.TOP][idx] & Design.VIA) == 0) {
                    continue;
                }
                int net = netlist == null || idx >= netlist.cellNet[Design.TOP].length ? -1 : netlist.cellNet[Design.TOP][idx];
                boolean active = net >= 0 && live.netValue(net) != 0;
                int cx = toScreenX(viewX, camX, zoom, x + 0.5);
                int cy = toScreenY(viewY, camY, zoom, y + 0.5);
                g.fill(cx - r, cy - r, cx + r, cy + r, active ? UiTheme.SIGNAL : UiTheme.BRASS);
                g.fill(cx - hole, cy - hole, cx + hole, cy + hole, UiTheme.BOARD_EDGE);
            }
        }
    }

    private static void drawPart(GuiGraphics g, Font font, int viewX, int viewY, double camX, double camY, double zoom,
                                 Part part, int partIndex, DesignSource source, Netlist netlist, LiveState live,
                                 boolean selected, int hoverGx, int hoverGy) {
        PartSpec spec = Parts.resolve(part, source);
        int pw = spec == null ? 4 : spec.width(part.rot);
        int ph = spec == null ? 3 : spec.height(part.rot);

        int x0 = toScreenX(viewX, camX, zoom, part.x);
        int y0 = toScreenY(viewY, camY, zoom, part.y);
        int x1 = toScreenX(viewX, camX, zoom, part.x + pw);
        int y1 = toScreenY(viewY, camY, zoom, part.y + ph);
        int w = Math.max(2, x1 - x0);
        int h = Math.max(2, y1 - y0);

        int bodyBg = partBodyColor(spec);

        g.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, bodyBg);
        UiTheme.drawOutline(g, x0, y0, w, h, selected ? UiTheme.SIGNAL : 0xFF0B1512);
        if (zoom >= 7 && w > 6 && h > 6) {

            g.fill(x0 + 1, y0 + 3, x0 + 2, y1 - 1, 0x40FFFFFF);
            g.fill(x1 - 2, y0 + 3, x1 - 1, y1 - 1, 0x50000000);
            g.fill(x0 + 1, y1 - 2, x1 - 1, y1 - 1, 0x50000000);
            g.fill(x0 + 2, y1, x1 + 1, y1 + 1, 0x50000000);
            g.fill(x1, y0 + 2, x1 + 1, y1, 0x50000000);
        }
        if (selected) {
            UiTheme.drawOutline(g, x0 - 1, y0 - 1, w + 2, h + 2, UiTheme.BRASS_LIGHT);
        }

        if (zoom < 7.0) {
            g.fill(x0 + 1, y0 + 1, x1 - 1, Math.min(y1 - 1, y0 + 2), categoryAccent(spec));
            if (part.type.equals("led") || part.type.equals("diode_led")) {
                int val = live.partValue(partIndex, part, netlist);
                g.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, LedColors.of(part.param, val != 0));
            }
            return;
        }

        // ##category-top-accent-strip
        g.fill(x0 + 1, y0 + 1, x1 - 1, y0 + (h < 20 ? 2 : 3), categoryAccent(spec));

        int liveVal = live.partValue(partIndex, part, netlist);
        if (AnalogSymbols.draws(part.type)) {
            AnalogSymbols.draw(g, font, part, spec, x0 + w / 2f, y0 + h / 2f, (int) Math.round(zoom), liveVal, live.burnt(partIndex));
        } else {
            drawPartSymbol(g, font, part, partIndex, spec, x0, y0, w, h, zoom, liveVal, live.screenMemory(partIndex));
        }

        if (spec != null) {
            int padR = Math.max(2, (int) Math.round(zoom * 0.22));
            for (int k = 0; k < spec.ports().size(); k++) {
                Port port = spec.ports().get(k);
                int gx = part.x + spec.portX(port, part.rot);
                int gy = part.y + spec.portY(port, part.rot);
                int px = toScreenX(viewX, camX, zoom, gx + 0.5);
                int py = toScreenY(viewY, camY, zoom, gy + 0.5);

                int net = (netlist != null && partIndex < netlist.portNet.length && k < netlist.portNet[partIndex].length)
                        ? netlist.portNet[partIndex][k] : -1;
                int pVal = net >= 0 ? live.netValue(net) : 0;
                boolean pActive = pVal != 0;
                boolean pHover = gx == hoverGx && gy == hoverGy;

                int r = port.width() > 1 ? padR + 1 : padR;
                int padColor = pHover ? 0xFFFFFFFF : pActive ? UiTheme.SIGNAL
                        : port.output() ? UiTheme.BRASS_LIGHT : UiTheme.COPPER_TOP;
                g.fill(px - r, py - r, px + r, py + r, padColor);
                g.fill(px - r + 1, py - r + 1, px + r - 1, py + r - 1, pActive ? 0xFFFFE599 : UiTheme.PANEL_DEEP);
                if (port.width() > 1) {
                    // ##bus-port-inner-dot
                    g.fill(px - 1, py - 1, px + 1, py + 1, padColor);
                }

                if (zoom >= 11.0 && !port.name().isEmpty() && !namesHidden(part)) {
                    String pn = port.name();
                    int tw = font.width(pn);
                    int tx = port.output() ? px - r - tw - 2 : px + r + 2;
                    int ty = py - 4;
                    // ##keep-inside-part-box
                    tx = Math.clamp(tx, x0 + 2, Math.max(x0 + 2, x1 - tw - 2));
                    ty = Math.clamp(ty, y0 + 2, Math.max(y0 + 2, y1 - 9));
                    g.drawString(font, pn, tx, ty, UiTheme.TEXT_MUTED, false);
                }
            }
        }

        if (!part.label.isEmpty() && zoom >= 8.0 && !titleIsLabel(part)) {
            String lbl = part.label;
            int tw = font.width(lbl);
            int lx = x0 + (w - tw) / 2;
            int ly = y0 - 10;
            g.fill(lx - 2, ly - 1, lx + tw + 2, ly + 8, 0xCC1A1D1B);
            g.drawString(font, lbl, lx, ly, UiTheme.BRASS_LIGHT, false);
        }
    }

    private static void drawPartSymbol(GuiGraphics g, Font font, Part part, int partIndex, PartSpec spec,
                                       int x, int y, int w, int h, double zoom, int liveVal, byte[] screenMem) {
        int cx = x + w / 2;
        int cy = y + h / 2;
        String t = part.type;

        switch (t) {
            case "led" -> {
                boolean on = liveVal != 0;
                int r = Math.max(3, Math.min(w, h) / 3);
                if (on) {
                    g.fill(cx - r - 2, cy - r - 2, cx + r + 2, cy + r + 2, (LedColors.of(part.param, true) & 0x00FFFFFF) | 0x44000000);
                }
                g.fill(cx - r, cy - r, cx + r, cy + r, LedColors.of(part.param, on));
                UiTheme.drawOutline(g, cx - r, cy - r, r * 2, r * 2, UiTheme.BRASS);
                if (on) {

                    g.fill(cx - 1, cy - 1, cx + 1, cy + 1, 0xFFFFFFFF);
                }
            }
            case "switch" -> {
                boolean on = liveVal != 0;
                int sw = Math.max(8, w / 2);
                int sh = Math.max(5, h / 2);
                int sx = cx - sw / 2;
                int sy = cy - sh / 2;
                g.fill(sx, sy, sx + sw, sy + sh, UiTheme.PANEL_DEEP);
                UiTheme.drawOutline(g, sx, sy, sw, sh, on ? UiTheme.SIGNAL : UiTheme.FRAME_LIGHT);
                int knobW = Math.max(3, sw / 2 - 1);
                int kx = on ? sx + sw - knobW - 1 : sx + 1;
                g.fill(kx, sy + 1, kx + knobW, sy + sh - 1, on ? UiTheme.SIGNAL : UiTheme.FRAME_LIGHT);
            }
            case "button" -> {
                boolean on = liveVal != 0;
                int r = Math.max(3, Math.min(w, h) / 3);
                g.fill(cx - r, cy - r, cx + r, cy + r, on ? UiTheme.SIGNAL : UiTheme.COPPER_TOP);
                UiTheme.drawOutline(g, cx - r, cy - r, r * 2, r * 2, on ? 0xFFFFFFFF : UiTheme.BRASS_DARK);
            }
            case "dial" -> {

                int pin = (int) zoom, turn = Math.floorMod(part.rot, 4);
                int left = x + (turn == 2 ? pin : 2), right = x + w - (turn == 0 ? pin : 2);
                int top = y + (turn == 3 ? pin : 2), bottom = y + h - (turn == 1 ? pin : 2);
                g.fill(left, top, right, bottom, UiTheme.PANEL_DEEP);
                String s = Integer.toString(liveVal);
                float scale = Math.min(1, (right - left - 1f) / font.width("255"));
                g.pose().pushPose();
                g.pose().translate((left + right) / 2f, (top + bottom) / 2f, 0);
                g.pose().scale(scale, scale, 1);
                g.drawString(font, s, -font.width(s) / 2, -4, UiTheme.SIGNAL, false);
                g.pose().popPose();
            }
            case "hex" -> {
                String hex = String.format("%02X", liveVal & 255);
                int from = part.rot % 4 == 0 ? (int) zoom : 4;
                g.fill(x + from, y + 3, x + w - 2, y + h - 3, 0xFF101311);
                g.drawString(font, hex, x + (from + w - 2 - font.width(hex)) / 2, cy - 4, UiTheme.SIGNAL, false);
            }
            case "probe" -> {
                String txt = String.valueOf(liveVal & 255);
                g.fill(x + 3, y + 3, x + w - 3, y + h - 3, 0xFF101311);
                g.drawString(font, txt, cx - font.width(txt) / 2, cy - 4, UiTheme.OK, false);
            }
            case "probe16" -> {
                String txt = String.valueOf(liveVal);
                float scale = Math.min(1, (w - 4f) / font.width("65535"));
                g.fill(x + 2, y + 2, x + w - 2, y + h - 2, 0xFF101311);
                g.pose().pushPose();
                g.pose().translate(x + w / 2f, y + h / 2f, 0);
                g.pose().scale(scale, scale, 1);
                g.drawString(font, txt, -font.width(txt) / 2, -4, UiTheme.OK, false);
                g.pose().popPose();
            }
            case "terminal" -> {
                int sx = x + 3, sy = y + 3, sw = w - 6, sh = h - 6;
                g.fill(sx, sy, sx + sw, sy + sh, 0xFF0A140E);
                UiTheme.drawOutline(g, sx, sy, sw, sh, UiTheme.BRASS_DARK);
                if (screenMem != null && sw >= 16 && sh >= 12) {
                    int maxRows = Math.min(Sim.ROWS, sh / 3);
                    for (int row = 0; row < maxRows; row++) {
                        for (int col = 0; col < Sim.COLS; col++) {
                            int idx = row * Sim.COLS + col;
                            if (idx < screenMem.length && (screenMem[idx] & 255) > 32) {
                                int px = sx + 2 + col * (sw - 4) / Sim.COLS;
                                int py = sy + 2 + row * (sh - 4) / Sim.ROWS;
                                g.fill(px, py, px + Math.max(1, (sw - 4) / Sim.COLS), py + 2, UiTheme.OK);
                            }
                        }
                    }
                } else {
                    drawCentered(g, font, "TERM", cx, cy, UiTheme.OK);
                }
            }
            case "pixels" -> {
                int sx = x + 3, sy = y + 3, sw = w - 6, sh = h - 6;
                g.fill(sx, sy, sx + sw, sy + sh, 0xFF0A1014);
                UiTheme.drawOutline(g, sx, sy, sw, sh, UiTheme.BRASS_DARK);
                if (screenMem != null && sw >= 16 && sh >= 16) {
                    int side = Math.min(sw - 2, sh - 2);
                    int ox = sx + (sw - side) / 2;
                    int oy = sy + (sh - side) / 2;
                    int step = Math.max(1, Sim.PIXELS / Math.max(1, side));
                    for (int py = 0; py < Sim.PIXELS; py += step) {
                        for (int px = 0; px < Sim.PIXELS; px += step) {
                            int bit = py * Sim.PIXELS + px;
                            int bi = bit >> 3;
                            if (bi < screenMem.length && ((screenMem[bi] >> (bit & 7)) & 1) != 0) {
                                int dx = ox + px * side / Sim.PIXELS;
                                int dy = oy + py * side / Sim.PIXELS;
                                g.fill(dx, dy, dx + 1, dy + 1, UiTheme.SIGNAL);
                            }
                        }
                    }
                } else {
                    drawCentered(g, font, "PIX", cx, cy, UiTheme.SIGNAL);
                }
            }
            case "picture16" -> {
                int sw = w - 6, sh = Math.min(h - 6, sw * 5 / 8), sx = x + 3, sy = y + (h - sh) / 2;
                g.fill(sx, sy, sx + sw, sy + sh, 0xFF0A1014);
                UiTheme.drawOutline(g, sx, sy, sw, sh, UiTheme.BRASS_DARK);
                if (screenMem != null && sw >= 16 && sh >= 10) {
                    Tones.draw(g, screenMem, sx + 1, sy + 1, sw - 2, sh - 2);
                } else {
                    drawCentered(g, font, "GFX", cx, cy, UiTheme.SIGNAL);
                }
            }
            case "not", "not8" -> {
                drawGateNot(g, cx, cy, Math.min(w, h) / 3, true);
                if (t.equals("not8") && zoom >= 10) {
                    g.drawString(font, "8", cx - 2, y + h - 9, UiTheme.BRASS_LIGHT, false);
                }
            }
            case "tri", "tri8" -> drawGateNot(g, cx, cy, Math.min(w, h) / 3, false);
            case "and", "and8", "nand" -> {
                drawGateAnd(g, cx, cy, Math.min(w, h) / 3, t.equals("nand"));
                if (t.equals("and8") && zoom >= 10) {
                    g.drawString(font, "8", cx - 2, y + h - 9, UiTheme.BRASS_LIGHT, false);
                }
            }
            case "or", "or8", "nor", "xor", "xnor" -> {
                drawGateOr(g, cx, cy, Math.min(w, h) / 3, t.equals("nor") || t.equals("xnor"), t.startsWith("x"));
                if (t.endsWith("8") && zoom >= 10) {
                    g.drawString(font, "8", cx - 2, y + h - 9, UiTheme.BRASS_LIGHT, false);
                }
            }
            case "clock" -> {
                int r = Math.max(4, Math.min(w, h) / 4);
                cy = y + h - r;
                int col = liveVal != 0 ? UiTheme.SIGNAL : UiTheme.TEXT;
                // ##square-wave-symbol
                UiTheme.drawLine(g, cx - r, cy + r / 2, cx - r / 2, cy + r / 2, col);
                UiTheme.drawLine(g, cx - r / 2, cy + r / 2, cx - r / 2, cy - r / 2, col);
                UiTheme.drawLine(g, cx - r / 2, cy - r / 2, cx + r / 2, cy - r / 2, col);
                UiTheme.drawLine(g, cx + r / 2, cy - r / 2, cx + r / 2, cy + r / 2, col);
                UiTheme.drawLine(g, cx + r / 2, cy + r / 2, cx + r, cy + r / 2, col);
            }
            default -> {

                if (part.isChip() || (spec != null && spec.w() >= 6)) {
                    g.fill(cx - 3, y + 1, cx + 3, y + 3, UiTheme.PANEL_DEEP);
                }
                drawTitle(g, font, part, spec, x, y, w, h, zoom);
            }
        }
    }

    private static void drawGateNot(GuiGraphics g, int cx, int cy, int r, boolean bubble) {
        int s = Math.max(4, r);
        int lx = cx - s;
        int rx = cx + s - (bubble ? 2 : 0);
        UiTheme.drawLine(g, lx, cy - s + 1, lx, cy + s - 1, UiTheme.TEXT);
        UiTheme.drawLine(g, lx, cy - s + 1, rx, cy, UiTheme.TEXT);
        UiTheme.drawLine(g, lx, cy + s - 1, rx, cy, UiTheme.TEXT);
        if (bubble) {
            UiTheme.drawOutline(g, rx, cy - 2, 4, 4, UiTheme.BRASS_LIGHT);
        }
    }

    private static void drawGateAnd(GuiGraphics g, int cx, int cy, int r, boolean bubble) {
        int s = Math.max(4, r);
        int lx = cx - s;
        int mx = cx;
        int rx = cx + s - (bubble ? 2 : 0);
        UiTheme.drawLine(g, lx, cy - s + 1, lx, cy + s - 1, UiTheme.TEXT);
        UiTheme.drawLine(g, lx, cy - s + 1, mx, cy - s + 1, UiTheme.TEXT);
        UiTheme.drawLine(g, lx, cy + s - 1, mx, cy + s - 1, UiTheme.TEXT);
        UiTheme.drawLine(g, mx, cy - s + 1, rx, cy - s / 2, UiTheme.TEXT);
        UiTheme.drawLine(g, rx, cy - s / 2, rx, cy + s / 2, UiTheme.TEXT);
        UiTheme.drawLine(g, mx, cy + s - 1, rx, cy + s / 2, UiTheme.TEXT);
        if (bubble) {
            UiTheme.drawOutline(g, rx, cy - 2, 4, 4, UiTheme.BRASS_LIGHT);
        }
    }

    private static void drawGateOr(GuiGraphics g, int cx, int cy, int r, boolean bubble, boolean xor) {
        int s = Math.max(4, r);
        int lx = cx - s;
        int rx = cx + s - (bubble ? 2 : 0);
        // ##back-curve
        UiTheme.drawLine(g, lx, cy - s + 1, lx + 2, cy, UiTheme.TEXT);
        UiTheme.drawLine(g, lx + 2, cy, lx, cy + s - 1, UiTheme.TEXT);
        if (xor) {
            UiTheme.drawLine(g, lx - 3, cy - s + 1, lx - 1, cy, UiTheme.BRASS_LIGHT);
            UiTheme.drawLine(g, lx - 1, cy, lx - 3, cy + s - 1, UiTheme.BRASS_LIGHT);
        }
        // ##front-shield
        UiTheme.drawLine(g, lx, cy - s + 1, cx, cy - s + 1, UiTheme.TEXT);
        UiTheme.drawLine(g, cx, cy - s + 1, rx, cy, UiTheme.TEXT);
        UiTheme.drawLine(g, lx, cy + s - 1, cx, cy + s - 1, UiTheme.TEXT);
        UiTheme.drawLine(g, cx, cy + s - 1, rx, cy, UiTheme.TEXT);
        if (bubble) {
            UiTheme.drawOutline(g, rx, cy - 2, 4, 4, UiTheme.BRASS_LIGHT);
        }
    }

    private static boolean titleIsLabel(Part part) {
        return part.type.startsWith("tag") || part.type.startsWith("pin_") || part.isChip();
    }

    private static boolean namesHidden(Part part) {
        return !part.isChip() && titleIsLabel(part) || switch (part.type) {
            case "not", "not8", "and", "and8", "nand", "or", "or8", "nor", "xor", "xnor", "xor8",
                 "led", "switch", "button", "dial", "hex", "probe", "probe16", "buzzer", "const1", "const8", "const16",
                 "battery", "ground", "resistor", "pot", "capacitor", "diode", "diode_led",
                 "rs_in", "rs_ain", "rs_out", "rs_aout", "link_in", "link_out", "link_aout", "sensor" -> true;
            default -> false;
        };
    }

    private static void drawTitle(GuiGraphics g, Font font, Part part, PartSpec spec, int x, int y, int w, int h, double zoom) {
        boolean names = zoom >= 11.0 && !namesHidden(part);
        int left = 2;
        int right = 2;
        if (spec != null) {
            for (Port port : spec.ports()) {
                double at = (spec.portX(port, part.rot) + 0.5) * zoom;
                int need = (int) Math.max(2, Math.round(zoom * 0.22)) + 3 + (names ? font.width(port.name()) + 2 : 0);
                if (at < w / 2.0) {
                    left = Math.max(left, (int) at + need);
                } else {
                    right = Math.max(right, w - (int) at + need);
                }
            }
        }
        String title = shortTitle(part);
        int room = w - left - right;
        float scale = Math.clamp((float) room / Math.max(1, font.width(title)), 0.5f, 1.0f);
        g.pose().pushPose();
        g.pose().translate(x + left + room / 2.0f, y + h / 2.0f, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, title, -font.width(title) / 2, -4, part.isChip() ? UiTheme.BRASS_LIGHT : UiTheme.TEXT, false);
        g.pose().popPose();
    }

    private static void drawCentered(GuiGraphics g, Font font, String text, int cx, int cy, int color) {
        int tw = font.width(text);
        g.drawString(font, text, cx - tw / 2, cy - 4, color, false);
    }

    private static String shortTitle(Part part) {
        if (part.isChip()) {
            return part.label.isEmpty() ? "CHIP" : part.label;
        }
        return switch (part.type) {
            case "const1" -> Integer.toString(part.param & 1);
            case "const8" -> String.format("0x%02X", part.param & 255);
            case "const16" -> String.format("0x%04X", part.param & 0xFFFF);
            case "tag", "tag4", "tag8", "tag16" -> part.label.isEmpty() ? "TAG" : part.label;
            case "pin_in", "pin_in4", "pin_in8", "pin_in16" -> part.label.isEmpty() ? "IN" : part.label;
            case "pin_out", "pin_out4", "pin_out8", "pin_out16" -> part.label.isEmpty() ? "OUT" : part.label;
            case "rs_in", "rs_ain" -> "RS>";
            case "rs_out", "rs_aout" -> ">RS";
            case "link_in" -> "WL>";
            case "link_out", "link_aout" -> ">WL";
            case "speed_out" -> "RPM";
            case "bus_in" -> "B" + (part.param & 15) + ">";
            case "bus_out" -> ">B" + (part.param & 15);
            case "msg_in" -> "M" + (part.param & 15) + ">";
            case "msg_out" -> ">M" + (part.param & 15);
            case "code_in" -> "P" + (part.param & 15) + ">";
            case "code_out" -> ">P" + (part.param & 15);
            case "data_in" -> "D" + (part.param & 15) + ">";
            case "threshold" -> ">=" + (part.param & 255);
            case "hysteresis" -> "HYS";
            case "adc8" -> "V>8";
            case "dac8" -> "8>V";
            default -> part.type.toUpperCase(Locale.ROOT);
        };
    }

    private static int partBodyColor(PartSpec spec) {
        if (spec == null) {
            return 0xFF3E1D1B;
        }
        return switch (spec.category()) {
            case WIRING -> 0xF0212B27;
            case PANEL -> 0xF02F2D27;
            case ANALOG -> 0xF01E2B2A;
            case WORLD -> 0xF0262E34;
            case COMPUTER -> 0xF01F2329;
            case CHIP -> 0xF02B2620;
            default -> 0xF0232624;
        };
    }

    static int categoryAccent(PartSpec spec) {
        if (spec == null) {
            return UiTheme.ERROR;
        }
        return switch (spec.category()) {
            case LOGIC -> UiTheme.BRASS;
            case WIRING -> UiTheme.COPPER_TOP;
            case MEMORY -> 0xFF6B9EC4;
            case MATH -> 0xFFA678C2;
            case TIME -> 0xFFD99A4E;
            case PANEL -> UiTheme.SIGNAL;
            case ANALOG -> 0xFFE0D25A;
            case WORLD -> 0xFF62B57A;
            case LINK -> 0xFF4FB9B0;
            case COMPUTER -> 0xFFE06C5A;
            case CHIP -> UiTheme.BRASS_LIGHT;
        };
    }

    private static void drawRoutePreview(GuiGraphics g, int viewX, int viewY, double camX, double camY, double zoom,
                                         List<Router.Step> path) {
        for (int i = 1; i < path.size(); i++) {
            Router.Step a = path.get(i - 1);
            Router.Step b = path.get(i);
            int ax = toScreenX(viewX, camX, zoom, a.x() + 0.5);
            int ay = toScreenY(viewY, camY, zoom, a.y() + 0.5);
            int bx = toScreenX(viewX, camX, zoom, b.x() + 0.5);
            int by = toScreenY(viewY, camY, zoom, b.y() + 0.5);
            if (a.layer() != b.layer()) {
                int r = Math.max(3, (int) (zoom * 0.3));
                UiTheme.drawOutline(g, bx - r, by - r, r * 2, r * 2, UiTheme.SIGNAL);
            } else {
                int col = a.layer() == Design.TOP ? 0xDDFFC24A : 0xDD6BC5F2;
                int x0 = Math.min(ax, bx) - 1;
                int y0 = Math.min(ay, by) - 1;
                int x1 = Math.max(ax, bx) + 2;
                int y1 = Math.max(ay, by) + 2;
                g.fill(x0, y0, x1, y1, col);
            }
        }
    }

    private static void drawPlacementGhost(GuiGraphics g, Font font, int viewX, int viewY, double camX, double camY, double zoom,
                                           String type, int gx, int gy, int rot, boolean valid, DesignSource source) {
        Part dummy = new Part(type, gx, gy).rot(rot);
        PartSpec spec = Parts.resolve(dummy, source);
        if (spec == null) {
            return;
        }
        int x0 = toScreenX(viewX, camX, zoom, gx);
        int y0 = toScreenY(viewY, camY, zoom, gy);
        int x1 = toScreenX(viewX, camX, zoom, gx + spec.width(rot));
        int y1 = toScreenY(viewY, camY, zoom, gy + spec.height(rot));
        int fill = valid ? 0x5559B86B : 0x66D9483B;
        int outline = valid ? UiTheme.OK : UiTheme.ERROR;
        g.fill(x0, y0, x1, y1, fill);
        UiTheme.drawOutline(g, x0, y0, Math.max(2, x1 - x0), Math.max(2, y1 - y0), outline);
        if (!valid) {
            drawCentered(g, font, "X", (x0 + x1) / 2, (y0 + y1) / 2, UiTheme.TEXT);
        }
    }

    private static void drawIssues(GuiGraphics g, Font font, int viewX, int viewY, double camX, double camY, double zoom,
                                   List<Netlist.Issue> issues) {
        for (Netlist.Issue issue : issues) {
            int cx = toScreenX(viewX, camX, zoom, issue.x() + 0.5);
            int cy = toScreenY(viewY, camY, zoom, issue.y()) - 6;
            boolean err = issue.level() == Netlist.Level.ERROR;
            int col = err ? UiTheme.ERROR : UiTheme.WARN;
            g.fill(cx - 5, cy - 5, cx + 5, cy + 5, col);
            UiTheme.drawOutline(g, cx - 5, cy - 5, 10, 10, UiTheme.TEXT_DARK);
            g.drawString(font, err ? "!" : "?", cx - 2, cy - 4, UiTheme.TEXT_DARK, false);
        }
    }

    static int toScreenX(int viewX, double camX, double zoom, double gx) {
        return viewX + (int) Math.round((gx - camX) * zoom);
    }

    static int toScreenY(int viewY, double camY, double zoom, double gy) {
        return viewY + (int) Math.round((gy - camY) * zoom);
    }

    static int toGridX(int viewX, double camX, double zoom, double sx) {
        return (int) Math.floor((sx - viewX) / zoom + camX);
    }

    static int toGridY(int viewY, double camY, double zoom, double sy) {
        return (int) Math.floor((sy - viewY) / zoom + camY);
    }
}
