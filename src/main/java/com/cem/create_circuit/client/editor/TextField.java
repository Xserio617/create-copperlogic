package com.cem.create_circuit.client.editor;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/** The game's text field in the look of the other screens. */
public final class TextField extends EditBox {

    public TextField(Font font, int x, int y, int width, int height, Component message) {
        super(font, x, y, width, height, message);
    }

    @Override
    public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (!isVisible()) {
            return;
        }
        int x = getX(), y = getY(), w = getWidth();
        UiTheme.drawWell(g, x, y, w, height);
        if (isFocused()) {
            UiTheme.drawOutline(g, x, y, w, height, UiTheme.BRASS);
        }
        // the frame of the game goes away, its margins have to stay
        setBordered(false);
        setX(x + 4);
        setY(y + (height - 7) / 2);
        setWidth(w - 8);
        super.renderWidget(g, mouseX, mouseY, partialTick);
        setX(x);
        setY(y);
        setWidth(w);
        setBordered(true);
    }
}
