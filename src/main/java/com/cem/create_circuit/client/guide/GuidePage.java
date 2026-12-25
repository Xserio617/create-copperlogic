package com.cem.create_circuit.client.guide;

import com.cem.create_circuit.Config;
import com.cem.create_circuit.client.editor.UiTheme;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.PartSpec;
import com.cem.create_circuit.logic.Port;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/** Page elements and automatic height-based pagination for the handbook. */
final class GuidePage {

    record TooltipHit(int x, int y, int w, int h, ItemStack stack, Component text) {
    }

    sealed interface Element permits Heading, Paragraph, Callout, ItemStrip, StepStrip, Table, Waves, CodeBlock, LiveCircuit,
            PartCard, ExampleCard, Scene, Link, Title, Topic.Name, Topic.Board, Topic.Tried {
        int measure(Font font, int width, int maxPageH);

        void render(GuiGraphics g, Font font, int x, int y, int width, int height,
                    int mouseX, int mouseY, List<TooltipHit> tooltips);

        default String searchableText() {
            return "";
        }

        default LiveCircuitWidget liveWidget() {
            return null;
        }

        default boolean clicked(double mouseX, double mouseY) {
            return false;
        }
    }

    /** A row that leads somewhere else: to the details of a chapter, to a kind of part or to a ready board. */
    static final class Link implements Element {

        enum To { DETAILS, KIND, EXAMPLE, TOPIC }

        final To to;
        final String target;
        private final String icon, key, more;
        private int x, y, width, height;

        /** @param icon a picture of textures/gui/sprites of 16 x 16; may be null, as may {@code more} */
        Link(To to, String target, String icon, String key, String more) {
            this.to = to;
            this.target = target;
            this.icon = icon;
            this.key = key;
            this.more = more;
        }

        @Override
        public int measure(Font font, int width, int maxPageH) {
            return (more != null ? 28 : icon != null ? 20 : 13) + 2;
        }

        boolean hit(double mx, double my) {
            return mx >= x && mx < x + width && my >= y && my < y + height;
        }

        @Override
        public void render(GuiGraphics g, Font font, int x, int y, int width, int height, int mouseX, int mouseY, List<TooltipHit> tooltips) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height - 2;
            boolean hover = hit(mouseX, mouseY);
            UiTheme.sprite(g, hover ? "book/card_hover" : "book/card", x, y, width, this.height);
            int tx = x + 6;
            if (icon != null) {
                UiTheme.sprite(g, icon, x + 5, y + (this.height - 16) / 2, 16, 16);
                tx += 20;
            }
            int room = width - (tx - x) - 14, ty = more != null ? y + 5 : y + (this.height - 7) / 2;
            g.drawString(font, font.plainSubstrByWidth(Component.translatable(key).getString(), room), tx, ty, GuidePalette.INK, false);
            if (more != null) {
                GuidePalette.small(g, font, more, tx, ty + 11, room, GuidePalette.INK_MUTED);
            }
            g.drawString(font, ">", x + width - 10 + (hover ? 1 : 0), y + (this.height - 7) / 2, GuidePalette.BRASS_DARK, false);
        }
    }

    /** The left page a chapter begins with. It leaves room for the link to the details. */
    record Title(String key, Supplier<ItemStack> icon) implements Element {
        private static final int LINK = 30;

        @Override
        public int measure(Font font, int width, int maxPageH) {
            return maxPageH - LINK;
        }

        @Override
        public void render(GuiGraphics g, Font font, int x, int y, int width, int height,
                           int mouseX, int mouseY, List<TooltipHit> tooltips) {
            int size = height < 150 ? 48 : 64, cy = y + Math.max(0, (height - size - 60) / 2);
            g.pose().pushPose();
            g.pose().translate(x + (width - size) / 2f, cy, 0);
            g.pose().scale(size / 16f, size / 16f, 1);
            g.renderItem(icon.get(), 0, 0);
            g.pose().popPose();
            cy += size + 10;
            Component name = Component.translatable(key);
            float scale = Math.min(1.5f, (float) width / font.width(name));
            centered(g, font, name.getVisualOrderText(), x, width, cy, scale, GuidePalette.INK);
            cy += 15;
            UiTheme.sprite(g, "book/ornament", x + (width - 80) / 2, cy, 80, 9);
            cy += 14;
            for (FormattedCharSequence line : font.split(Component.translatable(key + ".d"), width - 8)) {
                centered(g, font, line, x, width, cy, 1, GuidePalette.INK_MUTED);
                cy += 10;
            }
        }

        private static void centered(GuiGraphics g, Font font, FormattedCharSequence text, int x, int width, int y, float scale, int color) {
            g.pose().pushPose();
            g.pose().translate(x + (width - font.width(text) * scale) / 2, y, 0);
            g.pose().scale(scale, scale, 1);
            g.drawString(font, text, 0, 0, color, false);
            g.pose().popPose();
        }

        @Override
        public String searchableText() {
            return Component.translatable(key).getString() + " " + Component.translatable(key + ".d").getString();
        }
    }

    record Heading(String key) implements Element {
        @Override
        public int measure(Font font, int width, int maxPageH) {
            List<FormattedCharSequence> lines = font.split(Component.translatable(key), Math.max(40, width));
            return lines.size() * 10 + 5;
        }

        @Override
        public void render(GuiGraphics g, Font font, int x, int y, int width, int height,
                           int mouseX, int mouseY, List<TooltipHit> tooltips) {
            List<FormattedCharSequence> lines = font.split(Component.translatable(key), Math.max(40, width));
            int cy = y;
            for (FormattedCharSequence line : lines) {
                g.drawString(font, line, x, cy, GuidePalette.BRASS_DARK, false);
                cy += 10;
            }
            g.fill(x, cy + 1, x + width, cy + 2, GuidePalette.BRASS);
        }

        @Override
        public String searchableText() {
            return Component.translatable(key).getString();
        }
    }

    record Paragraph(String key) implements Element {
        @Override
        public int measure(Font font, int width, int maxPageH) {
            List<FormattedCharSequence> lines = font.split(Component.translatable(key), Math.max(40, width));
            return lines.size() * 10 + 4;
        }

        @Override
        public void render(GuiGraphics g, Font font, int x, int y, int width, int height,
                           int mouseX, int mouseY, List<TooltipHit> tooltips) {
            List<FormattedCharSequence> lines = font.split(Component.translatable(key), Math.max(40, width));
            int cy = y;
            for (FormattedCharSequence line : lines) {
                g.drawString(font, line, x, cy, GuidePalette.INK, false);
                cy += 10;
            }
        }

        @Override
        public String searchableText() {
            return Component.translatable(key).getString();
        }
    }

    record Callout(String key) implements Element {
        @Override
        public int measure(Font font, int width, int maxPageH) {
            List<FormattedCharSequence> lines = font.split(Component.translatable(key), Math.max(40, width - 12));
            return lines.size() * 10 + 10;
        }

        @Override
        public void render(GuiGraphics g, Font font, int x, int y, int width, int height,
                           int mouseX, int mouseY, List<TooltipHit> tooltips) {
            int boxH = height - 4;
            g.fill(x, y, x + width, y + boxH, GuidePalette.CALLOUT_BG);
            GuidePalette.drawBorder(g, x, y, width, boxH, GuidePalette.PAGE_BORDER);
            g.fill(x, y, x + 3, y + boxH, GuidePalette.BRASS);
            List<FormattedCharSequence> lines = font.split(Component.translatable(key), Math.max(40, width - 12));
            int cy = y + 3;
            for (FormattedCharSequence line : lines) {
                g.drawString(font, line, x + 7, cy, GuidePalette.INK, false);
                cy += 10;
            }
        }

        @Override
        public String searchableText() {
            return Component.translatable(key).getString();
        }
    }

    /** The voltage over time: from the generator, behind the diodes of a rectifier and behind its capacitor. */
    record Waves(String key) implements Element {
        private static final String[] PARTS = {"wave", "diodes", "flat"};
        private static final int GAP = 4, PANE = 40;

        @Override
        public int measure(Font font, int width, int maxPageH) {
            return PANE + 18;
        }

        @Override
        public void render(GuiGraphics g, Font font, int x, int y, int width, int height,
                           int mouseX, int mouseY, List<TooltipHit> tooltips) {
            int w = (width - 2 * GAP) / 3;
            for (int i = 0; i < 3; i++) {
                int left = x + i * (w + GAP), zero = y + PANE / 2;
                g.fill(left, y, left + w, y + PANE, GuidePalette.CALLOUT_BG);
                GuidePalette.drawBorder(g, left, y, w, PANE, GuidePalette.PAGE_BORDER);
                g.fill(left + 3, zero, left + w - 3, zero + 1, GuidePalette.PAGE_BORDER);
                int before = zero;
                for (int px = 3; px < w - 3; px++) {
                    double wave = Math.sin((px - 3) * 4 * Math.PI / (w - 6));
                    int at = zero - (int) Math.round((i == 0 ? wave : i == 1 ? Math.abs(wave) : 1) * (PANE / 2 - 5));
                    if (px == 3) {
                        before = at;
                    }
                    g.fill(left + px, Math.min(at, before), left + px + 1, Math.max(at, before) + 1, GuidePalette.INK);
                    before = at;
                }
                Component label = Component.translatable(key + PARTS[i]);
                g.drawString(font, label, left + (w - font.width(label)) / 2, y + PANE + 3, GuidePalette.INK, false);
            }
        }

        @Override
        public String searchableText() {
            return "";
        }
    }

    record ItemStrip(List<Supplier<ItemStack>> items) implements Element {
        @Override
        public int measure(Font font, int width, int maxPageH) {
            return 41;
        }

        @Override
        public void render(GuiGraphics g, Font font, int x, int y, int width, int height,
                           int mouseX, int mouseY, List<TooltipHit> tooltips) {
            int n = items.size();
            if (n == 0) {
                return;
            }
            int slotW = Math.max(22, Math.min(54, width / n));
            int startX = x + Math.max(0, (width - slotW * n) / 2);
            for (int i = 0; i < n; i++) {
                ItemStack stack = items.get(i).get();
                int sx = startX + i * slotW;
                int ix = sx + (slotW - 16) / 2;
                g.fill(ix - 2, y, ix + 18, y + 20, GuidePalette.PAGE_ALT);
                GuidePalette.drawBorder(g, ix - 2, y, 20, 20, GuidePalette.PAGE_BORDER);
                g.renderItem(stack, ix, y + 2);
                String name = stack.getHoverName().getString();
                if (slotW >= 32) {
                    // long words get smaller instead of being broken
                    int widest = Arrays.stream(name.split(" ")).mapToInt(font::width).max().orElse(1);
                    float s = Math.min(0.72f, (slotW - 2f) / (widest + 1));
                    List<FormattedCharSequence> lines = font.split(Component.literal(name), (int) ((slotW - 2) / s));
                    for (int l = 0; l < Math.min(2, lines.size()); l++) {
                        g.pose().pushPose();
                        g.pose().translate(sx + (slotW - font.width(lines.get(l)) * s) / 2f, y + 22 + l * 7, 0);
                        g.pose().scale(s, s, 1f);
                        g.drawString(font, lines.get(l), 0, 0, GuidePalette.INK_MUTED, false);
                        g.pose().popPose();
                    }
                }
                if (mouseX >= ix - 2 && mouseX < ix + 18 && mouseY >= y && mouseY < y + 20) {
                    tooltips.add(new TooltipHit(ix - 2, y, 20, 20, stack, null));
                }
            }
        }
    }

    record StepStrip(Supplier<ItemStack> piece, Supplier<ItemStack> tool, Supplier<ItemStack> result,
                     String captionKey) implements Element {
        @Override
        public int measure(Font font, int width, int maxPageH) {
            int textW = Math.max(40, width - 86);
            int lines = font.split(Component.translatable(captionKey), textW).size();
            return Math.max(26, lines * 9 + 6);
        }

        @Override
        public void render(GuiGraphics g, Font font, int x, int y, int width, int height,
                           int mouseX, int mouseY, List<TooltipHit> tooltips) {
            int boxH = height - 3;
            g.fill(x, y, x + width, y + boxH, GuidePalette.PAGE_ALT);
            GuidePalette.drawBorder(g, x, y, width, boxH, GuidePalette.PAGE_BORDER);

            int iy = y + (boxH - 16) / 2;
            ItemStack a = piece.get();
            ItemStack b = tool.get();
            ItemStack c = result.get();

            drawMiniSlot(g, a, x + 3, iy, mouseX, mouseY, tooltips);
            g.drawString(font, "+", x + 22, iy + 4, GuidePalette.BRASS_DARK, false);
            drawMiniSlot(g, b, x + 30, iy, mouseX, mouseY, tooltips);
            g.drawString(font, "->", x + 49, iy + 4, GuidePalette.BRASS_DARK, false);
            drawMiniSlot(g, c, x + 62, iy, mouseX, mouseY, tooltips);

            int tx = x + 83;
            int textW = Math.max(30, width - 86);
            List<FormattedCharSequence> lines = font.split(Component.translatable(captionKey), textW);
            int ty = y + Math.max(3, (boxH - lines.size() * 9) / 2);
            for (FormattedCharSequence line : lines) {
                g.drawString(font, line, tx, ty, GuidePalette.INK, false);
                ty += 9;
            }
        }

        private static void drawMiniSlot(GuiGraphics g, ItemStack stack, int x, int y,
                                         int mouseX, int mouseY, List<TooltipHit> tooltips) {
            g.fill(x - 1, y - 1, x + 17, y + 17, GuidePalette.PAGE_BG);
            GuidePalette.drawBorder(g, x - 1, y - 1, 18, 18, GuidePalette.BRASS_DARK);
            g.renderItem(stack, x, y);
            if (mouseX >= x - 1 && mouseX < x + 17 && mouseY >= y - 1 && mouseY < y + 17) {
                tooltips.add(new TooltipHit(x - 1, y - 1, 18, 18, stack, null));
            }
        }

        @Override
        public String searchableText() {
            return Component.translatable(captionKey).getString();
        }
    }

    record Table(List<String> headers, List<List<String>> rows, boolean translateHeaders,
                 boolean translateLastCol) implements Element {
        @Override
        public int measure(Font font, int width, int maxPageH) {
            int[] colW = columnWidths(font, width);
            int h = 14 + 5;
            for (List<String> row : rows) {
                h += rowHeight(font, row, colW);
            }
            return h;
        }

        @Override
        public void render(GuiGraphics g, Font font, int x, int y, int width, int height,
                           int mouseX, int mouseY, List<TooltipHit> tooltips) {
            int cols = headers.size();
            if (cols == 0) {
                return;
            }
            int[] colW = columnWidths(font, width);
            g.fill(x, y, x + width, y + 13, GuidePalette.ANDESITE_DARK);
            int cx = x + 3;
            for (int c = 0; c < cols; c++) {
                String h = translateHeaders ? Component.translatable(headers.get(c)).getString() : headers.get(c);
                g.drawString(font, clip(font, h, colW[c] - 4), cx, y + 3, GuidePalette.BRASS_LIGHT, false);
                cx += colW[c];
            }
            int ry = y + 13;
            for (int r = 0; r < rows.size(); r++) {
                List<String> row = rows.get(r);
                int bg = (r & 1) == 0 ? GuidePalette.PAGE_BG : GuidePalette.PAGE_ALT;
                int rowH = rowHeight(font, row, colW);
                g.fill(x, ry, x + width, ry + rowH, bg);
                cx = x + 3;
                for (int c = 0; c < cols && c < row.size(); c++) {
                    String raw = row.get(c);
                    String text = cell(raw, c);
                    int color = c == 0 ? GuidePalette.BRASS_DARK : GuidePalette.INK;
                    boolean wraps = c == cols - 1;
                    String shown = wraps ? text : clip(font, text, colW[c] - 4);
                    if (wraps) {
                        int ty = ry + 2;
                        for (FormattedCharSequence part : font.split(Component.literal(text), colW[c] - 6)) {
                            g.drawString(font, part, cx, ty, color, false);
                            ty += 9;
                        }
                    } else {
                        g.drawString(font, shown, cx, ry + 2, color, false);
                    }
                    if (!shown.equals(text) && mouseX >= cx && mouseX < cx + colW[c] && mouseY >= ry && mouseY < ry + 11) {
                        tooltips.add(new TooltipHit(cx, ry, colW[c], 11, ItemStack.EMPTY, Component.literal(text)));
                    }
                    cx += colW[c];
                }
                ry += rowH;
            }
            GuidePalette.drawBorder(g, x, y, width, ry - y, GuidePalette.PAGE_BORDER);
        }

        int rowsWithin(Font font, int width, int height) {
            int[] colW = columnWidths(font, width);
            int left = height - 19;
            int n = 0;
            while (n < rows.size() && (left -= rowHeight(font, rows.get(n), colW)) >= 0) {
                n++;
            }
            return n;
        }

        Table part(int from, int to) {
            return new Table(headers, rows.subList(from, to), translateHeaders, translateLastCol);
        }

        /** The last column wraps, so a row is as tall as its text. */
        private int rowHeight(Font font, List<String> row, int[] colW) {
            int c = headers.size() - 1;
            if (c < 0 || c >= row.size()) {
                return 11;
            }
            String text = cell(row.get(c), c);
            return Math.max(1, font.split(Component.literal(text), colW[c] - 6).size()) * 9 + 2;
        }

        private String cell(String raw, int column) {
            return translateLastCol && column == headers.size() - 1 || raw.startsWith("guide.") || raw.startsWith("item.") || raw.startsWith("part.")
                    ? Component.translatable(raw).getString() : raw;
        }

        private int[] columnWidths(Font font, int width) {
            int cols = headers.size();
            int[] w = new int[cols];
            if (cols == 1) {
                w[0] = width;
                return w;
            }
            int[] ideal = new int[cols];
            int totalIdeal = 0;
            for (int c = 0; c < cols; c++) {
                String h = translateHeaders ? Component.translatable(headers.get(c)).getString() : headers.get(c);
                int max = font.width(h) + 8;
                for (List<String> row : rows) {
                    if (c < row.size()) {
                        String raw = row.get(c);
                        String t = cell(raw, c);
                        max = Math.max(max, Math.min(font.width(t) + 8, c == cols - 1 ? width : width / 2));
                    }
                }
                ideal[c] = max;
                totalIdeal += max;
            }
            if (totalIdeal <= width) {
                int extra = width - totalIdeal;
                for (int c = 0; c < cols; c++) {
                    w[c] = ideal[c] + (c == cols - 1 ? extra : 0);
                }
                return w;
            }
            int used = 0;
            for (int c = 0; c < cols - 1; c++) {
                w[c] = Math.max(20, Math.min(ideal[c], (width * 2) / (cols + 1)));
                used += w[c];
            }
            w[cols - 1] = Math.max(24, width - used);
            return w;
        }

        private static String clip(Font font, String s, int maxW) {
            if (font.width(s) <= maxW) {
                return s;
            }
            return font.plainSubstrByWidth(s, Math.max(6, maxW - 6)) + "..";
        }

        @Override
        public String searchableText() {
            StringBuilder sb = new StringBuilder();
            for (List<String> row : rows) {
                for (int c = 0; c < row.size(); c++) {
                    String raw = row.get(c);
                    sb.append(cell(raw, c)).append(' ');
                }
            }
            return sb.toString();
        }
    }

    record CodeBlock(List<String> lines) implements Element {
        static final int EDGE = 10;

        /** The last empty line among the first ones that fit, where a long program may go on elsewhere. */
        private int cut(int fit) {
            for (int i = Math.min(fit, lines.size() - 1); i > 0; i--) {
                if (lines.get(i).isBlank()) {
                    return i;
                }
            }
            return 0;
        }

        @Override
        public int measure(Font font, int width, int maxPageH) {
            return lines.size() * 9 + EDGE;
        }

        @Override
        public void render(GuiGraphics g, Font font, int x, int y, int width, int height,
                           int mouseX, int mouseY, List<TooltipHit> tooltips) {
            int boxH = height - 4;
            g.fill(x, y, x + width, y + boxH, GuidePalette.CODE_BG);
            GuidePalette.drawBorder(g, x, y, width, boxH, GuidePalette.CODE_BORDER);
            int cy = y + 3;
            for (String line : lines) {
                int semi = Math.max(line.indexOf(';'), line.indexOf('#'));
                if (semi >= 0) {
                    String code = line.substring(0, semi);
                    String comment = line.substring(semi);
                    g.drawString(font, code, x + 4, cy, GuidePalette.CODE_TEXT, false);
                    int cw = font.width(code);
                    if (cw + 8 < width) {
                        String clipped = font.plainSubstrByWidth(comment, Math.max(4, width - cw - 8));
                        g.drawString(font, clipped, x + 4 + cw, cy, GuidePalette.CODE_COMMENT, false);
                    }
                } else {
                    g.drawString(font, font.plainSubstrByWidth(line, Math.max(10, width - 8)),
                            x + 4, cy, GuidePalette.CODE_TEXT, false);
                }
                cy += 9;
            }
        }
    }

    record LiveCircuit(LiveCircuitWidget widget, String captionKey) implements Element {
        private int captionHeight(Font font, int width) {
            return captionKey == null ? 0 : font.split(Component.translatable(captionKey), Math.max(40, width)).size() * 10 + 1;
        }

        @Override
        public int measure(Font font, int width, int maxPageH) {
            int capH = captionHeight(font, width);
            int pref = widget.preferredHeight(width);
            int avail = Math.max(64, maxPageH - capH - 6);
            return Math.min(pref, avail) + capH + 4;
        }

        @Override
        public void render(GuiGraphics g, Font font, int x, int y, int width, int height,
                           int mouseX, int mouseY, List<TooltipHit> tooltips) {
            int cy = y;
            if (captionKey != null) {
                for (FormattedCharSequence line : font.split(Component.translatable(captionKey), Math.max(40, width))) {
                    g.drawString(font, line, x, cy, GuidePalette.BRASS_DARK, false);
                    cy += 10;
                }
                cy++;
            }
            widget.render(g, font, x, cy, width, Math.max(54, height - (cy - y) - 4), mouseX, mouseY);
        }

        @Override
        public String searchableText() {
            return captionKey == null ? "" : Component.translatable(captionKey).getString();
        }

        @Override
        public LiveCircuitWidget liveWidget() {
            return widget;
        }
    }

    /** Auto-generated catalog entry for a single built-in part. */
    record PartCard(PartSpec spec, LiveCircuitWidget demo) implements Element {
        private Component text(String what) {
            return Component.translatable("catalog.create_circuit.part." + spec.id() + "." + what);
        }

        private Component tryIt() {
            return Component.translatable("guide.create_circuit.cat.try", text("try"));
        }

        @Override
        public int measure(Font font, int width, int maxPageH) {
            int innerW = Math.max(60, width - 10);
            int h = 16; // header strip
            h += font.split(Component.translatable("part.create_circuit." + spec.id() + ".desc"), innerW).size() * 9 + 3;
            h += font.split(Component.literal(portsSummary()), innerW).size() * 9 + 2;
            h += font.split(text("use"), innerW).size() * 9 + 4;
            h += font.split(tryIt(), innerW).size() * 9 + 2;
            return h + Math.clamp(maxPageH - h - 14, 54, demo.preferredHeight(width - 8)) + 9;
        }

        @Override
        public void render(GuiGraphics g, Font font, int x, int y, int width, int height,
                           int mouseX, int mouseY, List<TooltipHit> tooltips) {
            int boxH = height - 4;
            g.fill(x, y, x + width, y + boxH, GuidePalette.PAGE_ALT);
            GuidePalette.drawBorder(g, x, y, width, boxH, GuidePalette.PAGE_BORDER);

            g.fill(x + 1, y + 1, x + width - 1, y + 14, GuidePalette.ANDESITE_DARK);
            String badge = spec.id().toUpperCase(Locale.ROOT);
            int badgeW = Math.min(46, font.width(badge) + 6);
            g.fill(x + 3, y + 3, x + 3 + badgeW, y + 12, GuidePalette.BOARD_BG);
            GuidePalette.drawBorder(g, x + 3, y + 3, badgeW, 9, GuidePalette.BRASS);
            g.drawString(font, font.plainSubstrByWidth(badge, badgeW - 3), x + 5, y + 4, GuidePalette.SIGNAL_LIVE, false);

            String costText = Component.translatable("guide.create_circuit.cat.cost", spec.cost()).getString();
            int costW = font.width(costText);
            g.drawString(font, costText, x + width - 4 - costW, y + 4, GuidePalette.SIDEBAR_MUTED, false);

            String name = Component.translatable("part.create_circuit." + spec.id()).getString();
            int nameAvail = Math.max(20, width - badgeW - costW - 14);
            g.drawString(font, font.plainSubstrByWidth(name, nameAvail), x + 6 + badgeW, y + 4, GuidePalette.BRASS_LIGHT, false);

            int cy = y + 17;
            int innerW = Math.max(60, width - 10);
            for (FormattedCharSequence line : font.split(Component.translatable("part.create_circuit." + spec.id() + ".desc"), innerW)) {
                g.drawString(font, line, x + 5, cy, GuidePalette.INK, false);
                cy += 9;
            }
            cy += 2;
            for (FormattedCharSequence line : font.split(Component.literal(portsSummary()), innerW)) {
                g.drawString(font, line, x + 5, cy, GuidePalette.BRASS_DARK, false);
                cy += 9;
            }
            cy += 2;
            for (FormattedCharSequence line : font.split(text("use"), innerW)) {
                g.drawString(font, line, x + 5, cy, GuidePalette.INK_MUTED, false);
                cy += 9;
            }
            cy += 2;
            for (FormattedCharSequence line : font.split(tryIt(), innerW)) {
                g.drawString(font, line, x + 5, cy, GuidePalette.INK, false);
                cy += 9;
            }
            cy += 2;
            demo.render(g, font, x + 4, cy, width - 8, Math.max(50, y + boxH - cy - 3), mouseX, mouseY);
        }

        private String portsSummary() {
            if (spec.category() == PartSpec.Category.ANALOG) {
                // current flows either way, so there is no in and out
                return Component.translatable("guide.create_circuit.cat.pins",
                        spec.ports().stream().map(PartCard::fmtPort).collect(Collectors.joining(", "))).getString();
            }
            String ins = spec.ports().stream().filter(p -> !p.output()).map(PartCard::fmtPort)
                    .collect(Collectors.joining(", "));
            String outs = spec.ports().stream().filter(Port::output).map(PartCard::fmtPort)
                    .collect(Collectors.joining(", "));
            String none = Component.translatable("guide.create_circuit.cat.none").getString();
            String inStr = Component.translatable("guide.create_circuit.cat.inputs", ins.isEmpty() ? none : ins).getString();
            String outStr = Component.translatable("guide.create_circuit.cat.outputs", outs.isEmpty() ? none : outs).getString();
            return inStr + "  |  " + outStr;
        }

        private static String fmtPort(Port p) {
            return p.width() > 1 ? p.name() + "(" + p.width() + "b)" : p.name();
        }

        @Override
        public String searchableText() {
            return spec.id() + " " + spec.category().name() + " "
                    + Component.translatable("part.create_circuit." + spec.id()).getString() + " "
                    + Component.translatable("part.create_circuit." + spec.id() + ".desc").getString() + " "
                    + text("use").getString() + " " + text("try").getString();
        }

        @Override
        public LiveCircuitWidget liveWidget() {
            return demo;
        }
    }

    /** Auto-generated catalog entry for a built-in example board, with live preview and Open on Table button. */
    static final class ExampleCard implements Element {
        private final String exampleId;
        private final LiveCircuitWidget demo;
        private final int cost;
        private final boolean battery;
        private int btnX, btnY, btnW, btnH;

        ExampleCard(String exampleId) {
            this.exampleId = exampleId;
            this.demo = new LiveCircuitWidget(exampleId);
            Design d = Examples.get(exampleId);
            this.cost = d == null ? 0 : d.cost(Examples.SOURCE);
            this.battery = this.cost <= Config.FREE_COST.get();
        }

        String exampleId() {
            return exampleId;
        }

        boolean hitOpenButton(double mx, double my) {
            return btnW > 0 && mx >= btnX && mx < btnX + btnW && my >= btnY && my < btnY + btnH;
        }

        @Override
        public int measure(Font font, int width, int maxPageH) {
            int innerW = Math.max(60, width - 10);
            int h = 16;
            h += font.split(Component.translatable("example.create_circuit." + exampleId + ".desc"), innerW).size() * 9 + 2;
            h += font.split(Component.translatable("catalog.create_circuit.ex." + exampleId + ".setup"), innerW).size() * 9 + 4;
            int demoH = Math.min(86, Math.max(58, maxPageH - h - 22));
            h += demoH + 18; // demo + open button row
            return Math.min(maxPageH, h + 4);
        }

        @Override
        public void render(GuiGraphics g, Font font, int x, int y, int width, int height,
                           int mouseX, int mouseY, List<TooltipHit> tooltips) {
            int boxH = height - 4;
            g.fill(x, y, x + width, y + boxH, GuidePalette.PAGE_ALT);
            GuidePalette.drawBorder(g, x, y, width, boxH, GuidePalette.PAGE_BORDER);

            g.fill(x + 1, y + 1, x + width - 1, y + 14, GuidePalette.ANDESITE_DARK);
            String badge = Component.translatable(battery
                    ? "guide.create_circuit.cat.battery" : "guide.create_circuit.cat.powered").getString();
            int badgeW = font.width(badge);
            g.drawString(font, badge, x + width - 4 - badgeW, y + 4,
                    battery ? GuidePalette.SIGNAL_LIVE : GuidePalette.SIDEBAR_MUTED, false);

            String title = Component.translatable("example.create_circuit." + exampleId).getString();
            int titleAvail = Math.max(20, width - badgeW - 12);
            g.drawString(font, font.plainSubstrByWidth(title, titleAvail), x + 5, y + 4, GuidePalette.BRASS_LIGHT, false);

            int cy = y + 17;
            int innerW = Math.max(60, width - 10);
            for (FormattedCharSequence line : font.split(Component.translatable("example.create_circuit." + exampleId + ".desc"), innerW)) {
                g.drawString(font, line, x + 5, cy, GuidePalette.INK, false);
                cy += 9;
            }
            cy += 2;
            for (FormattedCharSequence line : font.split(Component.translatable("catalog.create_circuit.ex." + exampleId + ".setup"), innerW)) {
                g.drawString(font, line, x + 5, cy, GuidePalette.INK_MUTED, false);
                cy += 9;
            }
            cy += 2;

            String btnLabel = Component.translatable("guide.create_circuit.cat.open_table").getString();
            btnW = Math.min(width - 10, font.width(btnLabel) + 12);
            btnH = 12;
            btnX = x + width - btnW - 4;
            btnY = y + boxH - btnH - 3;

            int demoH = Math.max(48, btnY - cy - 3);
            demo.render(g, font, x + 4, cy, width - 8, demoH, mouseX, mouseY);

            String costText = Component.translatable("guide.create_circuit.cat.cost", cost).getString();
            g.drawString(font, costText, x + 5, btnY + 2, GuidePalette.BRASS_DARK, false);

            boolean hover = hitOpenButton(mouseX, mouseY);
            GuidePalette.drawButton(g, btnX, btnY, btnW, btnH, hover, true);
            g.drawString(font, btnLabel, btnX + (btnW - font.width(btnLabel)) / 2, btnY + 2,
                    hover ? GuidePalette.SIGNAL_LIVE : GuidePalette.SIDEBAR_TEXT, false);
        }

        @Override
        public String searchableText() {
            return exampleId + " "
                    + Component.translatable("example.create_circuit." + exampleId).getString() + " "
                    + Component.translatable("example.create_circuit." + exampleId + ".desc").getString() + " "
                    + Component.translatable("catalog.create_circuit.ex." + exampleId + ".setup").getString();
        }

        @Override
        public LiveCircuitWidget liveWidget() {
            return demo;
        }
    }

    record Placed(Element element, int y, int height) {
    }

    final List<Placed> items = new ArrayList<>();

    static List<GuidePage> paginate(List<Element> elements, Font font, int pageW, int pageH) {
        List<GuidePage> pages = new ArrayList<>();
        GuidePage current = new GuidePage();
        int y = 0;
        ArrayDeque<Element> queue = new ArrayDeque<>(elements);
        while (!queue.isEmpty()) {
            Element e = queue.poll();
            if (e instanceof Topic.Tried t) {
                e = t.table();
            }
            if (e instanceof Topic.Name && (!current.items.isEmpty() || pages.size() % 2 == 1)) {
                queue.addFirst(e); // a new thing begins on a left page
                pages.add(current);
                current = new GuidePage();
                y = 0;
                continue;
            }
            int h = e.measure(font, pageW, pageH);
            if (y + h > pageH && e instanceof Table t) {
                // a long table goes on under a repeated header
                int fit = t.rowsWithin(font, pageW, pageH - y);
                if (fit == 0 && current.items.isEmpty()) {
                    fit = 1;
                }
                if (fit > 0 && fit < t.rows.size()) {
                    queue.addFirst(t.part(fit, t.rows.size()));
                    e = t.part(0, fit);
                    h = e.measure(font, pageW, pageH);
                }
            }
            if (h > pageH && e instanceof CodeBlock c) {
                int cut = c.cut((pageH - y - CodeBlock.EDGE) / 9);
                if (cut > 0) {
                    queue.addFirst(new CodeBlock(c.lines.subList(cut + 1, c.lines.size())));
                    e = new CodeBlock(c.lines.subList(0, cut));
                    h = e.measure(font, pageW, pageH);
                }
            }
            if (!current.items.isEmpty() && y + h > pageH) {
                queue.addFirst(e); // the empty page may still be too short for all of it
                Placed last = current.items.getLast();
                if (last.element() instanceof Heading && current.items.size() > 1) {
                    current.items.removeLast(); // a heading stays with what follows it
                    queue.addFirst(last.element());
                }
                pages.add(current);
                current = new GuidePage();
                y = 0;
                continue;
            }
            current.items.add(new Placed(e, y, h));
            y += h;
        }
        if (!current.items.isEmpty() || pages.isEmpty()) {
            pages.add(current);
        }
        return pages;
    }
}
