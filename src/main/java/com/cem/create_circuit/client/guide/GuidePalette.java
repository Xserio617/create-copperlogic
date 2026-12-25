package com.cem.create_circuit.client.guide;

import com.cem.create_circuit.client.editor.UiTheme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Colours of the handbook. */
final class GuidePalette {

    // Workshop frame & brass accents
    static final int ANDESITE_DARK = 0xFF3A3D39;
    static final int ANDESITE = 0xFF5B5E5A;
    static final int ANDESITE_LIGHT = 0xFF747873;
    static final int BRASS_DARK = 0xFF8C682B;
    static final int BRASS = 0xFFC79A4B;
    static final int BRASS_LIGHT = 0xFFE3BE76;

    // Sidebar & parchment pages
    static final int SIDEBAR_BG = 0xFF2E312E;
    static final int SIDEBAR_HOVER = 0xFF3D413C;
    static final int SIDEBAR_ACTIVE = 0xFF494333;
    static final int SIDEBAR_TEXT = 0xFFE6DEC8;
    static final int SIDEBAR_MUTED = 0xFFA7A295;

    static final int PAGE_BG = 0xFFEDE3CE;
    static final int PAGE_ALT = 0xFFE4D8BF;
    static final int PAGE_BORDER = 0xFFB8A98A;
    static final int INK = 0xFF28221C;
    static final int INK_MUTED = 0xFF5A5044;
    static final int CALLOUT_BG = 0xFFE2D4B7;

    static final int CODE_BG = 0xFF1D2320;
    static final int CODE_BORDER = 0xFF47504A;
    static final int CODE_TEXT = 0xFFE6DEC8;
    static final int CODE_COMMENT = 0xFF8BA38F;

    static final int BOARD_BG = 0xFF16352B;
    static final int BOARD_GRID = 0xFF1E4438;
    static final int BOARD_BORDER = 0xFF2A5848;
    static final int COPPER_TOP = 0xFFC9743A;
    static final int COPPER_BOTTOM = 0xFF4C86A8;
    static final int SIGNAL_LIVE = 0xFFFFC24A;
    static final int SIGNAL_ERROR = 0xFFD9483B;
    static final int PART_BODY = 0xFF2C302D;
    static final int PART_ACTIVE = 0xFF463B25;

    private GuidePalette() {
    }

    static void drawBorder(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    static void drawButton(GuiGraphics g, int x, int y, int w, int h, boolean hovered, boolean enabled) {
        UiTheme.drawButton(g, x, y, w, h, false, hovered, enabled);
    }

    /** One line of small text that gets smaller still before anything of it is cut off. */
    static void small(GuiGraphics g, Font font, String key, int x, int y, int room, int color) {
        String text = Component.translatable(key).getString();
        float s = Math.clamp((float) room / Math.max(1, font.width(text)), 0.6f, 0.8f);
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(s, s, 1);
        g.drawString(font, font.plainSubstrByWidth(text, (int) (room / s)), 0, 0, color, false);
        g.pose().popPose();
    }
}
