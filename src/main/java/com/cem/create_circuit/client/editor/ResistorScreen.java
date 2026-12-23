package com.cem.create_circuit.client.editor;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.ColorCode;
import com.cem.create_circuit.net.Net;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

import java.util.function.IntFunction;

/** Chooses the rings of a resistor one by one, which also teaches how to read them. */
final class ResistorScreen extends ValueScreen {

    private static final int CELL = 22;

    private final BlockPos pos;
    private ColorCode code;

    ResistorScreen(BlockPos pos, ColorCode code) {
        super(Component.translatable("screen.create_circuit.resistor"), Reg.RESISTOR.get(), 264, 214);
        this.pos = pos;
        this.code = code;
    }

    @Override
    void rows(GuiGraphics g) {
        picture(g, px + pw / 2 - 70, py + 22);
        reading(g, code.toString(), px + pw / 2 - 40, py + 53, 80, UiTheme.SIGNAL);
        ring(g, py + 73, "first", 1, 9, code.tens(), n -> String.valueOf(n), n -> new ColorCode(n, code.ones(), code.zeros()));
        ring(g, py + 110, "second", 0, 9, code.ones(), n -> String.valueOf(n), n -> new ColorCode(code.tens(), n, code.zeros()));
        ring(g, py + 147, "third", -1, 5, code.zeros(), n -> n < 0 ? "×0.1" : "×" + (n < 3 ? String.valueOf((int) Math.pow(10, n)) : (int) Math.pow(10, n - 3) + "k"),
                n -> new ColorCode(code.tens(), code.ones(), n));
        note(g, Component.translatable("screen.create_circuit.resistor.note"), UiTheme.NOTE);
    }

    /** The resistor as it will look. */
    private void picture(GuiGraphics g, int x, int y) {
        UiTheme.sprite(g, "resistor", x, y, 140, 27);
        for (int i = 0; i < 4; i++) {
            // the first ring sits on the thick end, the others on the waist
            int at = x + (i == 0 ? 25 : 42 + i * 13 + (i == 3 ? 19 : 0)), in = i == 0 || i == 3 ? 1 : 4;
            g.fill(at, y + in, at + 8, y + 27 - in, 0xFF000000 | ColorCode.COLORS[code.ring(i)]);
        }
        UiTheme.sprite(g, "resistor_light", x, y, 140, 27);
    }

    private void ring(GuiGraphics g, int y, String key, int from, int to, int now, IntFunction<String> label, IntFunction<ColorCode> with) {
        g.drawString(font, Component.translatable("screen.create_circuit.resistor." + key), px + MARGIN, y, UiTheme.TEXT, false);
        for (int n = from; n <= to; n++) {
            int x = px + MARGIN + (n - from) * (CELL + 2), color = ColorCode.COLORS[n < 0 ? ColorCode.GOLD : n], chosen = n;
            boolean active = n == now;
            g.fill(x, y + 10, x + CELL, y + 32, active ? UiTheme.SIGNAL : hovers(x, y + 10, CELL, 22) ? UiTheme.TEXT : 0xFF0F1110);
            g.fill(x + 1, y + 11, x + CELL - 1, y + 31, 0xFF000000 | color);
            g.fill(x + 1, y + 11, x + CELL - 1, y + 12, 0x66FFFFFF);
            g.fill(x + 1, y + 12, x + 2, y + 30, 0x33FFFFFF);
            g.fill(x + 1, y + 29, x + CELL - 1, y + 31, 0x44000000);
            String text = label.apply(n);
            boolean bright = ((color >> 16 & 255) * 3 + (color >> 8 & 255) * 6 + (color & 255)) / 10 > 130;
            int wide = font.width(text);
            float fit = Math.min(1, (CELL - 3f) / wide);
            g.pose().pushPose();
            g.pose().translate(x + CELL / 2f, y + 21, 0);
            g.pose().scale(fit, fit, 1);
            g.drawString(font, text, -wide / 2, -4, bright ? UiTheme.TEXT_DARK : UiTheme.TEXT, false);
            g.pose().popPose();
            area(x, y + 10, CELL, 22, () -> {
                code = with.apply(chosen);
                Net.setResistor(pos, code);
            });
        }
    }
}
