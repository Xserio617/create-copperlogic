package com.cem.create_circuit.client.editor;

import com.cem.create_circuit.CreateCircuit;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;

import java.util.HashMap;
import java.util.Map;

/**
 * Colours of the screens and the pieces they are put together from. Light always comes from the top left.
 */
public final class UiTheme {

    // Core brass-workshop palette
    public static final int FRAME = 0xFF5B5E5A;
    public static final int FRAME_LIGHT = 0xFF7B807A;
    public static final int FRAME_DARK = 0xFF353835;

    public static final int PANEL = 0xFF2A2D2B;
    public static final int PANEL_DEEP = 0xFF1D201E;
    public static final int PANEL_HOVER = 0xFF393E3B;
    public static final int PANEL_ACTIVE = 0xFF454B47;

    public static final int BRASS = 0xFFC79A4B;
    public static final int BRASS_LIGHT = 0xFFE3BA6C;
    public static final int BRASS_DARK = 0xFF7E5D24;

    public static final int BOARD = 0xFF16352B;
    public static final int BOARD_GRID = 0xFF1D4438;
    public static final int BOARD_GRID_MAJOR = 0xFF265748;
    public static final int BOARD_EDGE = 0xFF0E231C;

    public static final int COPPER_TOP = 0xFFC9743A;
    public static final int COPPER_TOP_DIM = 0x66C9743A;
    public static final int COPPER_BOT = 0xFF4C86A8;
    public static final int COPPER_BOT_DIM = 0x664C86A8;

    public static final int SIGNAL = 0xFFFFC24A;
    public static final int SIGNAL_GLOW = 0x55FFC24A;
    public static final int ERROR = 0xFFD9483B;
    public static final int WARN = 0xFFE3A438;
    public static final int OK = 0xFF59B86B;

    public static final int TEXT = 0xFFEAE6DC;
    public static final int TEXT_MUTED = 0xFF9C988E;
    public static final int TEXT_DARK = 0xFF1A1C1A;

    public static final int TEXT_OFF = 0xFF6E726C;
    public static final int TEXT_LIT = 0xFF2B1C06;
    public static final int TITLE_TEXT = 0xFF3A1808;
    /** On the stone of a footer. */
    public static final int NOTE = 0xFF262926;
    public static final int NOTE_BAD = 0xFF7A140C;

    public static final int TITLE = 16, FOOTER = 27;

    private static final Map<String, ResourceLocation> SPRITES = new HashMap<>();

    private UiTheme() {
    }

    /** The strip above and below the circuit editor. */
    public static void drawFrame(GuiGraphics g, int x, int y, int w, int h) {
        sprite(g, "bar", x, y, w, h);
    }

    public static void drawPanel(GuiGraphics g, int x, int y, int w, int h) {
        sprite(g, "panel", x, y, w, h);
    }

    /** Deep recessed box for inputs, readings and lists. */
    public static void drawWell(GuiGraphics g, int x, int y, int w, int h) {
        sprite(g, "well", x, y, w, h);
    }

    /** Menus and hints that float above the rest. */
    public static void drawModal(GuiGraphics g, int x, int y, int w, int h) {
        sprite(g, "popup", x - 1, y - 1, w + 2, h + 2);
    }

    /** A window with its name on a copper bar of {@link #TITLE} pixels. */
    public static void drawWindow(GuiGraphics g, Font font, Component title, int x, int y, int w, int h) {
        g.fill(x + 3, y + 3, x + w + 3, y + h + 3, 0x55000000);
        sprite(g, "window", x, y, w, h);
        g.drawString(font, title, x + (w - font.width(title)) / 2, y + 4, TITLE_TEXT, false);
    }

    /** The stone strip of {@link #FOOTER} pixels at the bottom of a window. */
    public static void drawFooter(GuiGraphics g, int x, int y, int w, int h) {
        sprite(g, "footer", x + 2, y + h - FOOTER, w - 4, FOOTER - 2);
    }

    /** One of the pictures of textures/gui/sprites, drawn in design/aseprite/gui. */
    public static void sprite(GuiGraphics g, String name, int x, int y, int w, int h) {
        if (w > 0 && h > 0) {
            RenderSystem.enableBlend();
            g.blitSprite(SPRITES.computeIfAbsent(name, n -> ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, n)), x, y, w, h);
        }
    }

    /** A tool picture of 12 x 12 in the given colour. */
    public static void icon(GuiGraphics g, String name, int x, int y, int color) {
        g.setColor((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, 1);
        sprite(g, "icon/" + name, x, y, 12, 12);
        g.setColor(1, 1, 1, 1);
    }

    public static void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
    }

    public static void drawOutline(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    public static void drawButton(GuiGraphics g, Font font, int x, int y, int w, int h,
                                  String label, boolean active, boolean hovered, boolean enabled) {
        drawButton(g, x, y, w, h, active, hovered, enabled);
        String clipped = font.plainSubstrByWidth(label, Math.max(4, w - 4));
        g.drawString(font, clipped, x + (w - font.width(clipped) + 1) / 2, y + (h - 7) / 2, buttonText(active, enabled), false);
    }

    public static void drawButton(GuiGraphics g, int x, int y, int w, int h, boolean active, boolean hovered, boolean enabled) {
        sprite(g, !enabled ? "button_off" : "button" + (active ? "_lit" : "") + (hovered ? "_hover" : ""), x, y, w, h);
    }

    public static int buttonText(boolean active, boolean enabled) {
        return !enabled ? TEXT_OFF : active ? TEXT_LIT : TEXT;
    }

    /** Error or warning badge with icon (never colour alone). */
    public static void drawBadge(GuiGraphics g, Font font, int x, int y, boolean error, String text) {
        int bg = error ? ERROR : WARN;
        int w = Math.max(12, font.width(text) + 12);
        g.fill(x, y, x + w, y + 11, bg);
        drawOutline(g, x, y, w, 11, 0xFF1A1C1A);
        g.drawString(font, error ? "!" : "?", x + 3, y + 2, TEXT_DARK, false);
        g.drawString(font, text, x + 10, y + 2, TEXT_DARK, false);
    }

    /** Draws a thick pixel line using Bresenham's algorithm. */
    public static void drawLine(GuiGraphics g, int x0, int y0, int x1, int y1, int color) {
        int dx = Math.abs(x1 - x0);
        int dy = Math.abs(y1 - y0);
        int sx = x0 < x1 ? 1 : -1;
        int sy = y0 < y1 ? 1 : -1;
        int err = dx - dy;
        int x = x0;
        int y = y0;
        while (true) {
            g.fill(x, y, x + 1, y + 1, color);
            if (x == x1 && y == y1) {
                break;
            }
            int e2 = 2 * err;
            if (e2 > -dy) {
                err -= dy;
                x += sx;
            }
            if (e2 < dx) {
                err += dx;
                y += sy;
            }
        }
    }
}
