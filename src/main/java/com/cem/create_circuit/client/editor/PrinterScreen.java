package com.cem.create_circuit.client.editor;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.client.PictureFiles;
import com.cem.create_circuit.logic.PrintSize;
import com.cem.create_circuit.net.Net;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

final class PrinterScreen extends ValueScreen {

    private final BlockPos pos;
    private final int paper;
    private PictureFiles.Chosen picture;
    private boolean failed;
    private int scale = 1;

    PrinterScreen(BlockPos pos, int paper) {
        super(Component.translatable("editor.create_circuit.printer.title"), Reg.PRINTER.get(), 250, 166);
        this.pos = pos;
        this.paper = paper;
    }

    @Override
    void rows(GuiGraphics g) {
        int left = px + MARGIN, wide = pw - 2 * MARGIN, y = py + 23;
        button(g, left, y, wide, 18, Component.translatable("editor.create_circuit.printer.choose").getString(), false, () -> PictureFiles.choose(p -> {
            picture = p;
            failed = p == null;
            scale = 1;
        }));
        y += 23;
        if (picture == null) {
            g.drawWordWrap(font, Component.translatable("editor.create_circuit.printer." + (failed ? "bad" : "none")), left, y, wide,
                    failed ? UiTheme.ERROR : UiTheme.TEXT_MUTED);
        } else {
            g.drawString(font, font.plainSubstrByWidth(picture.name(), wide), left, y, UiTheme.TEXT, false);
            g.drawString(font, Component.translatable("editor.create_circuit.printer.pixels", picture.width(), picture.height()), left, y + 11,
                    UiTheme.TEXT_MUTED, false);
            PrintSize base = PrintSize.of(picture.width(), picture.height());
            int w = (wide - 4) / PrintSize.LARGEST;
            for (int i = 1; i <= PrintSize.LARGEST; i++) {
                int chosen = i;
                button(g, left + (i - 1) * (w + 2), y + 25, w, 18, base.times(i).toString(), scale == i, () -> scale = chosen);
            }
            boolean enough = paper >= PrintSize.paper(scale);
            g.drawString(font, Component.translatable("editor.create_circuit.printer.paper", PrintSize.paper(scale), paper), left, y + 50,
                    enough ? UiTheme.TEXT : UiTheme.ERROR, false);
            if (enough) {
                button(g, left, y + 63, wide, 18, Component.translatable("editor.create_circuit.printer.print").getString(), true, () -> {
                    Net.printPicture(pos, scale, picture.jpeg());
                    onClose();
                });
            }
        }
    }
}
