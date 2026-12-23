package com.cem.create_circuit.client.guide;

import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.Examples;
import net.minecraft.client.gui.GuiGraphics;
import com.cem.create_circuit.client.editor.TextField;
import com.cem.create_circuit.client.editor.UiTheme;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Interactive Engineer's Handbook: brass-workshop two-page (or responsive single-page) manual with
 * chapter sidebar, search box, keyboard/scroll navigation, and embedded live interactive circuits.
 */
public final class GuideScreen extends Screen {

    private static String rememberedChapter = "start";
    private static int rememberedPage = 0;

    private final List<GuideChapters.Chapter> allChapters = GuideChapters.build();
    private final List<GuideChapters.Chapter> filtered = new ArrayList<>();
    private final Screen returnTo;
    private final Consumer<Design> openOnTable;

    private EditBox searchBox;
    private String searchQuery = "";
    private GuideChapters.Chapter activeChapter;
    private List<GuidePage> pages = List.of();
    private int pageIndex;
    private int sidebarScroll;
    private String pendingPartId;
    private String pendingExampleId;
    private String bannerText;
    private int bannerTicks;

    private int bookX, bookY, bookW, bookH;
    private int sideX, sideY, sideW, sideH;
    private int contentX, contentY, contentW, contentH;
    private int pageW, pageH;
    private boolean twoPage;
    private int prevX, prevY, nextX, nextY, navW, navH;

    public GuideScreen() {
        this(null, null);
    }

    private GuideScreen(Screen returnTo, Consumer<Design> openOnTable) {
        super(Component.translatable("item.create_circuit.guide_book"));
        this.returnTo = returnTo;
        this.openOnTable = openOnTable;
        filtered.addAll(allChapters);
        activeChapter = findChapter(rememberedChapter);
        pageIndex = Math.max(0, rememberedPage);
    }

    /** Opens the handbook from the editor, jumping straight to a part's catalog card if known. */
    public static GuideScreen forPart(String partId, Screen returnTo, Consumer<Design> openOnTable) {
        GuideScreen screen = new GuideScreen(returnTo, openOnTable);
        if (partId != null && !partId.isEmpty()) {
            screen.selectPart(partId);
        }
        return screen;
    }

    /** Opens the handbook from the editor without changing the remembered chapter. */
    public static GuideScreen fromEditor(Screen returnTo, Consumer<Design> openOnTable) {
        return new GuideScreen(returnTo, openOnTable);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        int marginX = width < 480 ? 8 : 18;
        int marginY = height < 280 ? 8 : 16;
        bookW = Math.min(width - marginX * 2, 620);
        bookH = Math.min(height - marginY * 2, 360);
        bookX = (width - bookW) / 2;
        bookY = (height - bookH) / 2;

        sideW = Math.clamp(bookW / 4, 108, 146);
        sideX = bookX + 8;
        sideY = bookY + 20;
        sideH = bookH - 50;

        contentX = sideX + sideW + 8;
        contentY = bookY + 20;
        contentW = bookW - (contentX - bookX) - 8;
        contentH = bookH - 50;

        twoPage = contentW >= 340;
        pageW = twoPage ? (contentW - 22) / 2 : contentW - 16;
        pageH = Math.max(80, contentH - 16);

        navW = 54;
        navH = 14;
        prevX = contentX + 4;
        prevY = bookY + bookH - navH - 6;
        nextX = contentX + contentW - navW - 4;
        nextY = prevY;

        searchBox = new TextField(font, sideX + 2, sideY + 2, sideW - 4, 14,
                Component.translatable("guide.create_circuit.search"));
        searchBox.setMaxLength(40);
        searchBox.setValue(searchQuery);
        searchBox.setHint(Component.translatable("guide.create_circuit.search"));
        searchBox.setResponder(this::onSearch);
        addRenderableWidget(searchBox);

        refilter();
        repaginate(false);
        applyPendingJump();
    }

    @Override
    public void onClose() {
        if (returnTo != null && minecraft != null) {
            minecraft.setScreen(returnTo);
        } else {
            super.onClose();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (bannerTicks > 0) {
            bannerTicks--;
        }
        int count = twoPage ? 2 : 1;
        for (int p = 0; p < count; p++) {
            int idx = pageIndex + p;
            if (idx >= 0 && idx < pages.size()) {
                for (GuidePage.Placed placed : pages.get(idx).items) {
                    LiveCircuitWidget w = placed.element().liveWidget();
                    if (w != null) {
                        w.tick();
                    }
                }
            }
        }
    }

    private GuideChapters.Chapter findChapter(String id) {
        for (GuideChapters.Chapter ch : allChapters) {
            if (ch.id().equals(id)) {
                return ch;
            }
        }
        return allChapters.get(0);
    }

    private void onSearch(String query) {
        searchQuery = query;
        sidebarScroll = 0;
        refilter();
    }

    private void refilter() {
        filtered.clear();
        String q = searchQuery.trim().toLowerCase(Locale.ROOT);
        for (GuideChapters.Chapter ch : allChapters) {
            if (q.isEmpty() || matches(ch, q)) {
                filtered.add(ch);
            }
        }
        if (filtered.isEmpty()) {
            filtered.addAll(allChapters);
        }
    }

    private static boolean matches(GuideChapters.Chapter ch, String q) {
        if (Component.translatable(ch.titleKey()).getString().toLowerCase(Locale.ROOT).contains(q)) {
            return true;
        }
        for (GuidePage.Element e : ch.elements()) {
            if (e.searchableText().toLowerCase(Locale.ROOT).contains(q)) {
                return true;
            }
        }
        return false;
    }

    private void repaginate(boolean resetPage) {
        if (activeChapter == null || font == null) {
            return;
        }
        pages = GuidePage.paginate(activeChapter.elements(), font, pageW, pageH);
        if (resetPage) {
            pageIndex = 0;
        }
        clampPage();
        remember();
    }

    private void clampPage() {
        int max = Math.max(0, pages.size() - 1);
        pageIndex = Math.clamp(pageIndex, 0, max);
        if (twoPage) {
            pageIndex = (pageIndex / 2) * 2;
        }
    }

    private void remember() {
        if (activeChapter != null) {
            rememberedChapter = activeChapter.id();
            rememberedPage = pageIndex;
        }
    }

    /** Selects a chapter by ID and resets to its first page. */
    public void selectChapter(String id) {
        activeChapter = findChapter(id);
        pendingPartId = null;
        pendingExampleId = null;
        repaginate(true);
        int idx = filtered.indexOf(activeChapter);
        if (idx >= 0 && sideH > 22) {
            ensureChapterVisible(idx);
        }
    }

    /** Jumps directly to a built-in part's card in the Part Catalog chapter. */
    public void selectPart(String partId) {
        activeChapter = findChapter("part_catalog");
        pendingPartId = partId;
        pendingExampleId = null;
        if (font != null) {
            repaginate(true);
            applyPendingJump();
        }
    }

    /** Jumps directly to an example's card in the Ready Boards catalog chapter. */
    public void selectExample(String exampleId) {
        activeChapter = findChapter("example_catalog");
        pendingExampleId = exampleId;
        pendingPartId = null;
        if (font != null) {
            repaginate(true);
            applyPendingJump();
        }
    }

    private void applyPendingJump() {
        if (pendingPartId != null) {
            String target = pendingPartId;
            pendingPartId = null;
            for (int i = 0; i < pages.size(); i++) {
                for (GuidePage.Placed placed : pages.get(i).items) {
                    if (placed.element() instanceof GuidePage.PartCard pc && pc.spec().id().equals(target)) {
                        setPage(i);
                        return;
                    }
                }
            }
        }
        if (pendingExampleId != null) {
            String target = pendingExampleId;
            pendingExampleId = null;
            for (int i = 0; i < pages.size(); i++) {
                for (GuidePage.Placed placed : pages.get(i).items) {
                    if (placed.element() instanceof GuidePage.ExampleCard ec && ec.exampleId().equals(target)) {
                        setPage(i);
                        return;
                    }
                }
            }
        }
    }

    private void jumpToSearchMatch() {
        String q = searchQuery.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) {
            return;
        }
        for (int i = 0; i < pages.size(); i++) {
            for (GuidePage.Placed placed : pages.get(i).items) {
                if (placed.element().searchableText().toLowerCase(Locale.ROOT).contains(q)) {
                    setPage(i);
                    return;
                }
            }
        }
    }

    /** Jumps to a specific 0-based page index in the current chapter. */
    public void setPage(int page) {
        pageIndex = page;
        clampPage();
        remember();
    }

    public String currentChapterId() {
        return activeChapter == null ? "" : activeChapter.id();
    }

    /** Triggers the first interactive switch/button on the currently visible page(s). */
    public boolean clickDemoSwitch() {
        int count = twoPage ? 2 : 1;
        for (int p = 0; p < count; p++) {
            int idx = pageIndex + p;
            if (idx >= 0 && idx < pages.size()) {
                for (GuidePage.Placed placed : pages.get(idx).items) {
                    LiveCircuitWidget w = placed.element().liveWidget();
                    if (w != null && w.clickFirstInteractive()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private void nextPage() {
        int step = twoPage ? 2 : 1;
        if (pageIndex + step < pages.size()) {
            pageIndex += step;
            remember();
        } else {
            int idx = filtered.indexOf(activeChapter);
            if (idx >= 0 && idx + 1 < filtered.size()) {
                activeChapter = filtered.get(idx + 1);
                repaginate(true);
            }
        }
    }

    private void prevPage() {
        int step = twoPage ? 2 : 1;
        if (pageIndex - step >= 0) {
            pageIndex -= step;
            remember();
        } else {
            int idx = filtered.indexOf(activeChapter);
            if (idx > 0) {
                activeChapter = filtered.get(idx - 1);
                repaginate(false);
                pageIndex = Math.max(0, pages.size() - 1);
                clampPage();
                remember();
            }
        }
    }

    private void stepChapter(int delta) {
        int idx = filtered.indexOf(activeChapter);
        if (idx < 0) {
            idx = 0;
        }
        int next = Math.clamp(idx + delta, 0, filtered.size() - 1);
        if (next != idx) {
            activeChapter = filtered.get(next);
            repaginate(true);
            ensureChapterVisible(next);
        }
    }

    private void ensureChapterVisible(int idx) {
        int listH = sideH - 22;
        int visible = Math.max(1, listH / 16);
        if (idx < sidebarScroll) {
            sidebarScroll = idx;
        } else if (idx >= sidebarScroll + visible) {
            sidebarScroll = idx - visible + 1;
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // Drawn manually at the start of render() so super.render() never blurs over the book.
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, 0x88101210);
        UiTheme.drawWindow(g, font, title, bookX, bookY, bookW, bookH);
        UiTheme.drawFooter(g, bookX, bookY, bookW, bookH);

        // Sidebar background & chapter list
        UiTheme.drawWell(g, sideX, sideY, sideW, sideH);

        int listTop = sideY + 20;
        int listH = sideH - 22;
        int rowH = 16;
        int visible = Math.max(1, listH / rowH);
        int maxScroll = Math.max(0, filtered.size() - visible);
        sidebarScroll = Math.clamp(sidebarScroll, 0, maxScroll);

        for (int i = 0; i < visible && sidebarScroll + i < filtered.size(); i++) {
            int idx = sidebarScroll + i;
            GuideChapters.Chapter ch = filtered.get(idx);
            int ry = listTop + i * rowH;
            boolean active = ch == activeChapter;
            boolean hovered = mouseX >= sideX + 2 && mouseX < sideX + sideW - 2
                    && mouseY >= ry && mouseY < ry + rowH;
            if (active) {
                g.fill(sideX + 2, ry, sideX + sideW - 2, ry + rowH - 1, GuidePalette.SIDEBAR_ACTIVE);
                g.fill(sideX + 2, ry, sideX + 4, ry + rowH - 1, GuidePalette.BRASS);
            } else if (hovered) {
                g.fill(sideX + 2, ry, sideX + sideW - 2, ry + rowH - 1, GuidePalette.SIDEBAR_HOVER);
            }
            String num = (allChapters.indexOf(ch) + 1) + ". ";
            String name = num + Component.translatable(ch.titleKey()).getString();
            String clipped = font.width(name) > sideW - 10
                    ? font.plainSubstrByWidth(name, sideW - 16) + ".." : name;
            g.drawString(font, clipped, sideX + 6, ry + 4,
                    active ? GuidePalette.BRASS_LIGHT : GuidePalette.SIDEBAR_TEXT, false);
        }

        // Sidebar scroll indicator
        if (maxScroll > 0) {
            int trackH = listH - 2;
            int thumbH = Math.max(14, trackH * visible / filtered.size());
            int thumbY = listTop + (trackH - thumbH) * sidebarScroll / maxScroll;
            g.fill(sideX + sideW - 3, thumbY, sideX + sideW - 1, thumbY + thumbH, GuidePalette.BRASS);
        }

        if (!twoPage) {
            UiTheme.sprite(g, "page", contentX, contentY, contentW, contentH);
        }

        List<GuidePage.TooltipHit> tooltips = new ArrayList<>();
        if (twoPage) {
            int spineX = contentX + contentW / 2;
            UiTheme.sprite(g, "page", contentX, contentY, spineX - contentX, contentH);
            UiTheme.sprite(g, "page", spineX, contentY, contentX + contentW - spineX, contentH);
            renderPage(g, pageIndex, contentX + 8, contentY + 8, mouseX, mouseY, tooltips);
            renderPage(g, pageIndex + 1, spineX + 6, contentY + 8, mouseX, mouseY, tooltips);
        } else {
            renderPage(g, pageIndex, contentX + 8, contentY + 8, mouseX, mouseY, tooltips);
        }

        boolean canPrev = pageIndex > 0 || filtered.indexOf(activeChapter) > 0;
        boolean canNext = pageIndex + (twoPage ? 2 : 1) < pages.size()
                || filtered.indexOf(activeChapter) < filtered.size() - 1;
        boolean prevHover = canPrev && inside(mouseX, mouseY, prevX, prevY, navW, navH);
        boolean nextHover = canNext && inside(mouseX, mouseY, nextX, nextY, navW, navH);

        GuidePalette.drawButton(g, prevX, prevY, navW, navH, prevHover, canPrev);
        GuidePalette.drawButton(g, nextX, nextY, navW, navH, nextHover, canNext);
        String prevText = "< " + Component.translatable("guide.create_circuit.prev").getString();
        String nextText = Component.translatable("guide.create_circuit.next").getString() + " >";
        g.drawString(font, prevText, prevX + (navW - font.width(prevText)) / 2, prevY + 3,
                canPrev ? GuidePalette.SIDEBAR_TEXT : GuidePalette.SIDEBAR_MUTED, false);
        g.drawString(font, nextText, nextX + (navW - font.width(nextText)) / 2, nextY + 3,
                canNext ? GuidePalette.SIDEBAR_TEXT : GuidePalette.SIDEBAR_MUTED, false);

        String pageLabel;
        if (twoPage && pageIndex + 1 < pages.size()) {
            pageLabel = (pageIndex + 1) + "-" + (pageIndex + 2) + " / " + pages.size();
        } else {
            pageLabel = (pageIndex + 1) + " / " + Math.max(1, pages.size());
        }
        int plw = font.width(pageLabel);
        g.drawString(font, pageLabel, contentX + (contentW - plw) / 2, prevY + 4, UiTheme.NOTE, false);

        super.render(g, mouseX, mouseY, partialTick);

        if (bannerTicks > 0 && bannerText != null) {
            int bw = Math.min(contentW - 8, font.width(bannerText) + 12);
            int bx = contentX + (contentW - bw) / 2;
            int by = contentY + contentH - 18;
            g.fill(bx, by, bx + bw, by + 14, GuidePalette.ANDESITE_DARK);
            GuidePalette.drawBorder(g, bx, by, bw, 14, GuidePalette.BRASS);
            g.drawString(font, font.plainSubstrByWidth(bannerText, bw - 8), bx + 5, by + 3, GuidePalette.SIGNAL_LIVE, false);
        }

        for (GuidePage.TooltipHit hit : tooltips) {
            if (!hit.stack().isEmpty()) {
                g.renderTooltip(font, hit.stack(), mouseX, mouseY);
            } else if (hit.text() != null) {
                g.renderTooltip(font, hit.text(), mouseX, mouseY);
            }
            break;
        }
    }

    private void renderPage(GuiGraphics g, int idx, int px, int py, int mouseX, int mouseY,
                            List<GuidePage.TooltipHit> tooltips) {
        if (idx < 0 || idx >= pages.size()) {
            return;
        }
        GuidePage page = pages.get(idx);
        for (GuidePage.Placed placed : page.items) {
            placed.element().render(g, font, px, py + placed.y(), pageW, placed.height(), mouseX, mouseY, tooltips);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (inside(mouseX, mouseY, prevX, prevY, navW, navH)) {
            prevPage();
            return true;
        }
        if (inside(mouseX, mouseY, nextX, nextY, navW, navH)) {
            nextPage();
            return true;
        }
        int listTop = sideY + 20;
        int listH = sideH - 22;
        int rowH = 16;
        if (mouseX >= sideX + 2 && mouseX < sideX + sideW - 2 && mouseY >= listTop && mouseY < listTop + listH) {
            int row = (int) ((mouseY - listTop) / rowH);
            int idx = sidebarScroll + row;
            if (idx >= 0 && idx < filtered.size()) {
                activeChapter = filtered.get(idx);
                repaginate(true);
                jumpToSearchMatch();
                return true;
            }
        }
        int count = twoPage ? 2 : 1;
        for (int p = 0; p < count; p++) {
            int idx = pageIndex + p;
            if (idx >= 0 && idx < pages.size()) {
                for (GuidePage.Placed placed : pages.get(idx).items) {
                    if (placed.element() instanceof GuidePage.ExampleCard ec && ec.hitOpenButton(mouseX, mouseY)) {
                        openExampleOnTable(ec.exampleId());
                        return true;
                    }
                    LiveCircuitWidget w = placed.element().liveWidget();
                    if (w != null && w.mouseClicked(mouseX, mouseY, button)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private void openExampleOnTable(String exampleId) {
        Design src = Examples.get(exampleId);
        if (src == null) {
            return;
        }
        if (openOnTable != null && returnTo != null && minecraft != null) {
            Design copy = src.copy();
            copy.name = Component.translatable("example.create_circuit." + exampleId).getString();
            openOnTable.accept(copy);
            minecraft.setScreen(returnTo);
        } else if (minecraft != null) {
            minecraft.keyboardHandler.setClipboard(src.toText());
            bannerText = Component.translatable("guide.create_circuit.cat.copied").getString();
            bannerTicks = 80;
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int count = twoPage ? 2 : 1;
        for (int p = 0; p < count; p++) {
            int idx = pageIndex + p;
            if (idx >= 0 && idx < pages.size()) {
                for (GuidePage.Placed placed : pages.get(idx).items) {
                    LiveCircuitWidget w = placed.element().liveWidget();
                    if (w != null && w.mouseScrolled(mouseX, mouseY, scrollY)) {
                        return true;
                    }
                }
            }
        }
        if (mouseX >= sideX && mouseX < sideX + sideW && mouseY >= sideY && mouseY < sideY + sideH) {
            sidebarScroll -= (int) Math.signum(scrollY);
            return true;
        }
        if (mouseX >= contentX && mouseX < contentX + contentW && mouseY >= contentY && mouseY < contentY + contentH) {
            if (scrollY < 0) {
                nextPage();
            } else if (scrollY > 0) {
                prevPage();
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (searchBox != null && searchBox.isFocused()) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                searchBox.setFocused(false);
                return true;
            }
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
        switch (keyCode) {
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_PAGE_UP -> {
                prevPage();
                return true;
            }
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_PAGE_DOWN -> {
                nextPage();
                return true;
            }
            case GLFW.GLFW_KEY_UP -> {
                stepChapter(-1);
                return true;
            }
            case GLFW.GLFW_KEY_DOWN -> {
                stepChapter(1);
                return true;
            }
            default -> {
                return super.keyPressed(keyCode, scanCode, modifiers);
            }
        }
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
