package com.cem.create_circuit.client.editor;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.net.Net;
import com.cem.create_circuit.world.FuseBoxBlock;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

import java.util.function.IntConsumer;

/** Sets the voltage and the current at which a Fuse Box opens. */
final class FuseBoxScreen extends ValueScreen {

    private static final int[] VOLTS = {0, 60, 120, 300, 600, 1000, 2000}, AMPS = {0, 1, 5, 10, 16, 20, 40};
    private static final int ROW = 46;

    private final BlockPos pos;
    private int volts, amps;

    FuseBoxScreen(BlockPos pos, int volts, int amps) {
        super(Component.translatable("screen.create_circuit.fuse_box"), Reg.FUSE_BOX.get(), 272, 146);
        this.pos = pos;
        this.volts = volts;
        this.amps = amps;
    }

    @Override
    void rows(GuiGraphics g) {
        limit(g, py + 24, "volts", " V", volts, 10, 100, VOLTS, FuseBoxBlock.MAX_VOLTS, v -> volts = v);
        limit(g, py + 24 + ROW, "amps", " A", amps, 1, 5, AMPS, FuseBoxBlock.MAX_AMPS, v -> amps = v);
        note(g, Component.translatable("screen.create_circuit.fuse_box.note"), UiTheme.NOTE);
    }

    private void limit(GuiGraphics g, int y, String key, String unit, int now, int step, int leap, int[] ready, int max, IntConsumer set) {
        IntConsumer send = v -> {
            set.accept(Math.clamp(v, 0, max));
            Net.setFuseBox(pos, volts, amps);
        };
        g.drawString(font, Component.translatable("screen.create_circuit.fuse_box." + key), px + MARGIN, y + 4, UiTheme.TEXT, false);
        String off = Component.translatable("screen.create_circuit.off").getString();
        int right = px + pw - MARGIN;
        button(g, right - 24, y, 24, 16, "+" + leap, false, () -> send.accept(now + leap));
        button(g, right - 46, y, 20, 16, "+" + step, false, () -> send.accept(now + step));
        String value = now == 0 ? off : now + unit;
        reading(g, value, right - 96, y, 48, now == 0 ? UiTheme.TEXT_MUTED : UiTheme.SIGNAL);
        wheel(right - 144, y, 144, 16, n -> send.accept(now + n * step));
        button(g, right - 118, y, 20, 16, "-" + step, false, () -> send.accept(now - step));
        button(g, right - 144, y, 24, 16, "-" + leap, false, () -> send.accept(now - leap));
        int w = (pw - 2 * MARGIN - (ready.length - 1) * 2) / ready.length;
        for (int i = 0; i < ready.length; i++) {
            int v = ready[i];
            button(g, px + MARGIN + i * (w + 2), y + 20, w, 16, v == 0 ? off : v + unit, now == v, () -> send.accept(v));
        }
    }
}
