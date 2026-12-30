package com.cem.create_circuit.client.editor;

import com.cem.create_circuit.client.ScreenFocus;
import com.cem.create_circuit.net.Net;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Typing for the Circuit Keyboard. It sits low, so a Screen in the world stays in view. */
final class KeyboardScreen extends Screen {

    private final BlockPos pos;
    private final StringBuilder recent = new StringBuilder();
    private int blink;

    KeyboardScreen(BlockPos pos) {
        super(Component.translatable("editor.create_circuit.keyboard.title"));
        this.pos = pos;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        ScreenFocus.stop();
    }

    @Override
    public void tick() {
        blink++;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        Component hint = Component.translatable("editor.create_circuit.keyboard.hint"), esc = Component.translatable("editor.create_circuit.keyboard.esc");
        int escW = this.font.width(esc);
        int w = Math.min(this.width - 20, Math.max(280, this.font.width(hint) + escW + 32));
        int h = 62;
        int x = (this.width - w) / 2;
        int y = this.height - h - 24;

        UiTheme.drawWindow(g, this.font, this.title, x, y, w, h);
        int wx = x + 8;
        int wy = y + 22;
        int ww = w - 16;
        int wh = 18;
        UiTheme.drawWell(g, wx, wy, ww, wh);
        String shown = recent.toString();
        while (this.font.width(shown) > ww - 14 && shown.length() > 1) {
            shown = shown.substring(1);
        }
        String cursor = (blink / 10) % 2 == 0 ? "_" : " ";
        g.drawString(this.font, "> " + shown + cursor, wx + 4, wy + 5, UiTheme.SIGNAL, false);

        g.drawString(this.font, this.font.plainSubstrByWidth(hint.getString(), w - 28 - escW), x + 9, y + 46, UiTheme.TEXT_MUTED, false);
        g.drawString(this.font, esc, x + w - escW - 9, y + 46, UiTheme.BRASS, false);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (codePoint >= 32 && codePoint <= 126) {
            Net.key(pos, codePoint);
            recent.append(codePoint);
            if (recent.length() > 48) {
                recent.delete(0, recent.length() - 48);
            }
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
            Net.key(pos, 8);
            if (!recent.isEmpty()) {
                recent.deleteCharAt(recent.length() - 1);
            }
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            Net.key(pos, 10);
            recent.setLength(0);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_TAB) {
            Net.key(pos, 9);
            recent.append(' ');
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
