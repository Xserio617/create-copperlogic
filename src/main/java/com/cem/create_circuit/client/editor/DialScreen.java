package com.cem.create_circuit.client.editor;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.net.Net;
import com.cem.create_circuit.world.Dial;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;

/** The value of a Zener diode, a capacitor or a rheostat on a slider. Shows it move when a computer does it. */
final class DialScreen extends ValueScreen {

    private static final int HANDLE = 10, TRACK = 45;

    private final BlockPos pos;
    private final String key;
    private int position, range;
    /** Ticks until the block's own value counts again; it takes a moment to hear of a change. */
    private int mine;
    private boolean dragged, unsent;

    DialScreen(BlockPos pos, Block block) {
        super(block.getName(), block, 264, block == Reg.RHEOSTAT.get() ? 126 : 102);
        this.pos = pos;
        key = "screen.create_circuit." + BuiltInRegistries.BLOCK.getKey(block).getPath();
        if (dial() instanceof Dial d) {
            position = d.dial();
            range = d.range();
        }
    }

    private Dial dial() {
        var level = Minecraft.getInstance().level;
        return level != null && level.getBlockEntity(pos) instanceof Dial d ? d : null;
    }

    @Override
    public void tick() {
        Dial d = dial();
        if (d == null) {
            onClose();
        } else if (unsent) {
            send();
        } else if (!dragged && (mine == 0 || --mine == 0)) {
            position = d.dial();
            range = d.range();
        }
    }

    private void send() {
        unsent = false;
        mine = 20;
        Net.setDial(pos, position, range);
    }

    @Override
    public void removed() {
        if (unsent) {
            send();
        }
        super.removed();
    }

    @Override
    void rows(GuiGraphics g) {
        Dial d = dial();
        if (d == null) {
            return;
        }
        boolean fine = d.dials() > 100;
        g.drawString(font, Component.translatable(key + ".value"), px + MARGIN, py + 27, UiTheme.TEXT, false);
        String text = fine && range == d.range() || !fine ? d.dialText(position) : d.ranges().get(range);
        reading(g, fine ? text + "   " + position : text, px + pw - MARGIN - 110, py + 23, 110, UiTheme.SIGNAL);

        int x = px + MARGIN, w = pw - 2 * MARGIN, y = py + TRACK;
        UiTheme.drawWell(g, x, y + 3, w, 10);
        for (int i = 0; i < d.dials() && !fine; i++) {
            g.fill(x + HANDLE / 2 + at(i, d) - 1, y + 14, x + HANDLE / 2 + at(i, d), y + 17, UiTheme.TEXT_MUTED);
        }
        int at = x + at(position, d);
        UiTheme.drawButton(g, font, at, y, HANDLE, 16, "", dragged, hovers(at, y, HANDLE, 16), true);
        wheel(px, py + 20, pw, TRACK, n -> set(position + n));

        for (int i = 0; i < d.ranges().size(); i++) {
            int chosen = i, cell = (w + 4) / d.ranges().size();
            button(g, x + i * cell, py + 72, cell - 4, 18, d.ranges().get(i), range == i, () -> {
                range = chosen;
                unsent = true;
            });
        }
        note(g, Component.translatable(key + ".note"), UiTheme.NOTE);
    }

    private int at(int step, Dial d) {
        return Math.round(step * (float) (pw - 2 * MARGIN - HANDLE) / (d.dials() - 1));
    }

    private void set(int now) {
        Dial d = dial();
        int next = d == null ? position : Math.clamp(now, 0, d.dials() - 1);
        if (next != position) {
            position = next;
            unsent = true;
        }
    }

    private void drag(double mx) {
        Dial d = dial();
        if (d != null) {
            set((int) Math.round((mx - px - MARGIN - HANDLE / 2.0) * (d.dials() - 1) / (pw - 2 * MARGIN - HANDLE)));
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && mx >= px + MARGIN && mx < px + pw - MARGIN && my >= py + TRACK && my < py + TRACK + 16) {
            dragged = true;
            drag(mx);
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragged) {
            drag(mx);
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragged = false;
        return super.mouseReleased(mx, my, button);
    }
}
