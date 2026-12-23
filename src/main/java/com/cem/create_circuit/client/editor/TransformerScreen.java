package com.cem.create_circuit.client.editor;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.PowerMath;
import com.cem.create_circuit.net.Net;
import com.cem.create_circuit.world.TransformerBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.Locale;

/** Sets the turns of both windings of a transformer and shows what they do to the voltage right now. */
final class TransformerScreen extends ValueScreen {

    private static final int COPPER_LIGHT = 0xFFD98A5C;
    private static final int WIDTH = 300, COLUMN = 82, CORE = 72, TALL = 76, SLIDER = 10, HANDLE = 7;
    /** Ticks without a change before the block hears of it: values on the way could burn what hangs on it. */
    private static final int SETTLED = 6;

    private final BlockPos pos;
    private int high, low;
    private boolean known;
    private int unsent;
    /** Follows the mouse: 0 for the high side, 1 for the low one, -1 for none. */
    private int dragged = -1;

    TransformerScreen(BlockPos pos) {
        super(Component.translatable("screen.create_circuit.transformer"), Reg.TRANSFORMER.get(), WIDTH, 170);
        this.pos = pos;
    }

    private TransformerBlock.Entity transformer() {
        return minecraft != null && minecraft.level != null && minecraft.level.getBlockEntity(pos) instanceof TransformerBlock.Entity e ? e : null;
    }

    @Override
    public void tick() {
        if (transformer() == null) {
            onClose();
        } else if (unsent > 0 && dragged < 0 && --unsent == 0) {
            Net.setTransformer(pos, high, low);
        }
    }

    @Override
    public void removed() {
        if (unsent > 0 && transformer() != null) {
            Net.setTransformer(pos, high, low);
        }
        super.removed();
    }

    @Override
    void rows(GuiGraphics g) {
        TransformerBlock.Entity e = transformer();
        if (e == null) {
            return;
        }
        if (!known) {
            high = e.highTurns();
            low = e.lowTurns();
            known = true;
        }
        side(g, px + MARGIN, "high", high, e.ports().volts(), e.ports().amps());
        side(g, px + pw - MARGIN - COLUMN, "low", low, e.lowVolts(), e.lowAmps());
        core(g, px + (pw - CORE) / 2, py + 26);
        slider(g, 0, high);
        slider(g, 1, low);

        reading(g, high + " : " + low + (low == 1 ? "" : "  =  " + TransformerBlock.ratio(high, low)), px + pw / 2 - 55, py + 104, 110, UiTheme.SIGNAL);

        double power = e.lowVolts() * e.lowAmps();
        String way = Math.abs(power) < 0.5 ? "idle" : power > 0 ? "down" : "up";
        center(g, "screen.create_circuit.transformer." + way, py + 123, way.equals("idle") ? UiTheme.TEXT_MUTED : UiTheme.SIGNAL);
        center(g, "screen.create_circuit.transformer.hint", py + 132, UiTheme.TEXT_MUTED);
        boolean danger = Math.abs(e.lowVolts()) > PowerMath.LOW_VOLTAGE;
        note(g, Component.translatable("screen.create_circuit.transformer." + (e.wrong() ? "wrong" : danger ? "danger" : high == low ? "equal" : "note")),
                danger || e.wrong() ? UiTheme.NOTE_BAD : UiTheme.NOTE);
    }

    private void center(GuiGraphics g, String key, int y, int color) {
        Component text = Component.translatable(key);
        g.drawString(font, text, px + (pw - font.width(text)) / 2, y, color, false);
    }

    private void side(GuiGraphics g, int x, String key, int turns, double volts, double amps) {
        g.drawString(font, Component.translatable("screen.create_circuit.transformer." + key), x, py + 28, UiTheme.TEXT, false);
        UiTheme.drawWell(g, x, py + 40, COLUMN, 32);
        g.drawString(font, number(volts) + " V AC", x + 6, py + 45, UiTheme.SIGNAL, false);
        g.drawString(font, number(amps) + " A", x + 6, py + 58, UiTheme.TEXT, false);
        g.drawString(font, Component.translatable("screen.create_circuit.transformer.turns", turns), x, py + 82, COPPER_LIGHT, false);
    }

    private static String number(double value) {
        double size = Math.abs(value);
        return String.format(Locale.ROOT, size < 10 ? "%.2f" : "%.1f", size);
    }

    private int sliderX(int side) {
        int core = px + (pw - CORE) / 2;
        return side == 0 ? core - 8 - SLIDER : core + CORE + 8;
    }

    private void slider(GuiGraphics g, int side, int turns) {
        int x = sliderX(side), top = py + 26;
        UiTheme.drawWell(g, x, top, SLIDER, TALL);
        int y = top + Math.round((TransformerBlock.TURNS - turns) * (float) (TALL - HANDLE) / (TransformerBlock.TURNS - 1));
        boolean lit = dragged == side || dragged < 0 && hovers(x, top, SLIDER, TALL);
        UiTheme.sprite(g, lit ? "knob_hover" : "knob", x - 3, y - 1, 16, 9);
    }

    /** An iron core with every turn of both windings. */
    private void core(GuiGraphics g, int x, int y) {
        UiTheme.sprite(g, "core", x, y, CORE, TALL);
        winding(g, x - 3, y + TALL / 2, high);
        winding(g, x + CORE - 19, y + TALL / 2, low);
    }

    private static void winding(GuiGraphics g, int x, int middle, int turns) {
        int y = middle - turns * 3 / 2;
        for (int turn = 0; turn < turns; turn++) {
            UiTheme.sprite(g, "turn", x - 1, y + turn * 3, 24, 3);
        }
    }

    private void set(int side, int turns) {
        int before = side == 0 ? high : low;
        int now = side == 0 ? Math.clamp(turns, low, TransformerBlock.TURNS) : Math.clamp(turns, 1, high);
        if (!known || now == before) {
            return;
        }
        if (side == 0) {
            high = now;
        } else {
            low = now;
        }
        unsent = SETTLED;
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_HAT.value(), 0.8f + now * 0.04f, 0.2f));
    }

    private void drag(double my) {
        double part = (my - py - 26 - HANDLE / 2.0) / (TALL - HANDLE);
        set(dragged, TransformerBlock.TURNS - (int) Math.round(part * (TransformerBlock.TURNS - 1)));
    }

    /** The half of the window counts, so nobody has to aim at the handle. */
    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        if (scrollY == 0 || mx < px || mx >= px + pw || my < py + 20 || my >= py + 106) {
            return super.mouseScrolled(mx, my, scrollX, scrollY);
        }
        int side = mx < px + pw / 2.0 ? 0 : 1;
        set(side, (side == 0 ? high : low) + (scrollY > 0 ? 1 : -1));
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (int side = 0; side < 2 && button == 0; side++) {
            int x = sliderX(side);
            if (mx >= x - 3 && mx < x + SLIDER + 3 && my >= py + 24 && my < py + 28 + TALL) {
                dragged = side;
                drag(my);
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragged < 0) {
            return super.mouseDragged(mx, my, button, dx, dy);
        }
        drag(my);
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragged = -1;
        return super.mouseReleased(mx, my, button);
    }
}
