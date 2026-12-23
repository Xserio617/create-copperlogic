package com.cem.create_circuit.client.editor;

import net.createmod.catnip.gui.element.GuiGameElement;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/** A small window over the world for the values of one block. Subclasses draw rows and add buttons to them. */
abstract class ValueScreen extends Screen {

    private record Button(int x, int y, int w, int h, Runnable action) {
        boolean has(double mx, double my) {
            return mx >= x && my >= y && mx < x + w && my < y + h;
        }
    }

    private record Wheel(int x, int y, int w, int h, IntConsumer add) {
    }

    static final int MARGIN = 10;

    private final int panelWidth, panelHeight;
    private final List<Button> buttons = new ArrayList<>();
    private final List<Wheel> wheels = new ArrayList<>();
    int px, py, pw, ph;
    private int mouseX, mouseY;

    private final ItemStack block;
    private Component tip;

    /** The block stands beside the window when there is room. */
    ValueScreen(Component title, ItemLike block, int width, int height) {
        super(title);
        this.block = new ItemStack(block);
        panelWidth = width;
        panelHeight = height;
    }

    /** Draws everything inside the window; {@link #px} and {@link #py} are its corner. */
    abstract void rows(GuiGraphics g);

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** The window draws its own background; the game would blur the world again on top of it. */
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        pw = Math.min(width - 16, panelWidth);
        ph = panelHeight;
        px = (width - pw) / 2;
        py = Math.max(2, (height - ph) / 2);
        buttons.clear();
        wheels.clear();
        tip = null;
        g.fill(0, 0, width, height, 0x88000000);
        UiTheme.drawWindow(g, font, title, px, py, pw, ph);
        UiTheme.drawFooter(g, px, py, pw, ph);
        if (px + pw + 100 < width) {
            GuiGameElement.of(block).scale(5).at(px + pw + 8, py + ph - 84, -200).render(g);
        }
        rows(g);
        int x = px + pw - 24, y = py + ph - 23;
        button(g, x, y, 18, 18, "", false, this::onClose);
        UiTheme.icon(g, "check", x + 3, y + 3, UiTheme.TEXT);
        if (tip != null) {
            g.renderTooltip(font, font.split(tip, 200), mouseX, mouseY);
        }
    }

    void tooltip(Component text) {
        tip = text;
    }

    void button(GuiGraphics g, int x, int y, int w, int h, String label, boolean active, Runnable action) {
        UiTheme.drawButton(g, font, x, y, w, h, label, active, hovers(x, y, w, h), true);
        area(x, y, w, h, action);
    }

    /** A place to click on that has been drawn already. */
    void area(int x, int y, int w, int h, Runnable action) {
        buttons.add(new Button(x, y, w, h, action));
    }

    /** The mouse wheel changes a value here by single steps, or by ten with Shift. */
    void wheel(int x, int y, int w, int h, IntConsumer add) {
        wheels.add(new Wheel(x, y, w, h, add));
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        for (Wheel w : List.copyOf(wheels)) {
            if (scrollY != 0 && mx >= w.x && my >= w.y && mx < w.x + w.w && my < w.y + w.h) {
                w.add.accept((scrollY > 0 ? 1 : -1) * (hasShiftDown() ? 10 : 1));
                return true;
            }
        }
        return super.mouseScrolled(mx, my, scrollX, scrollY);
    }

    boolean hovers(int x, int y, int w, int h) {
        return mouseX >= x && mouseY >= y && mouseX < x + w && mouseY < y + h;
    }

    /** Up to two lines on the footer. */
    void note(GuiGraphics g, Component text, int color) {
        var lines = font.split(text, pw - 38);
        int n = Math.min(2, lines.size());
        for (int i = 0; i < n; i++) {
            g.drawString(font, lines.get(i), px + 8, py + ph - (n == 1 ? 17 : 22) + i * 10, color, false);
        }
        if (lines.size() > n && hovers(px, py + ph - UiTheme.FOOTER, pw - 30, UiTheme.FOOTER)) {
            tooltip(text);
        }
    }

    /** A value in its own little display. */
    void reading(GuiGraphics g, String text, int x, int y, int w, int color) {
        UiTheme.drawWell(g, x, y, w, 16);
        g.drawString(font, text, x + (w - font.width(text) + 1) / 2, y + 4, color, false);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            for (Button b : List.copyOf(buttons)) {
                if (b.has(mx, my)) {
                    b.action.run();
                    UiTheme.click();
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    /** The inventory key closes it, as in other blocks. */
    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (minecraft != null && minecraft.options.keyInventory.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }
}
