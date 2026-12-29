package com.cem.create_circuit.client.guide;

import com.cem.create_circuit.client.editor.UiTheme;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntBinaryOperator;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** Explains something in a few moving pictures with one sentence each. The reader goes on when ready. */
final class Scene implements GuidePage.Element {

    private static final int BUTTON = 14;

    /** The sentences are named after it; one that starts with a slash is the whole name. */
    private final String id;
    private final List<Consumer<Stage>> steps;
    private int step;
    private long began = -1;
    private int x, y, width, stageH, barY;

    @SafeVarargs
    Scene(String id, Consumer<Stage>... steps) {
        this.id = id;
        this.steps = List.of(steps);
    }

    String id() {
        return id;
    }

    int steps() {
        return steps.size();
    }

    String key(int step) {
        return (id.startsWith("/") ? id.substring(1) : "guide.create_circuit.scene." + id) + "." + (step + 1);
    }

    /** From the first picture on, as when the page is opened. */
    void restart() {
        show(0);
    }

    void show(int step) {
        this.step = Math.clamp(step, 0, steps.size() - 1);
        began = -1;
    }

    /** Whole pixels of the screen keep the pictures crisp. */
    private static float scale(int width) {
        float gui = (float) Minecraft.getInstance().getWindow().getGuiScale();
        return Math.max(1, (float) Math.floor(Math.min(2f, width / (float) Stage.W) * gui)) / gui;
    }

    private static int stageHeight(int width) {
        return Math.round(Stage.H * scale(width)) + 6;
    }

    private int textLines(Font font, int width) {
        int most = 1;
        for (int i = 0; i < steps.size(); i++) {
            most = Math.max(most, font.split(Component.translatable(key(i)), Math.max(40, width)).size());
        }
        return most;
    }

    @Override
    public int measure(Font font, int width, int maxPageH) {
        return stageHeight(width) + 4 + textLines(font, width) * 9 + 3 + BUTTON + 6;
    }

    @Override
    public void render(GuiGraphics g, Font font, int x, int y, int width, int height, int mouseX, int mouseY,
                       List<GuidePage.TooltipHit> tooltips) {
        long now = Util.getMillis();
        if (began < 0) {
            began = now;
        }
        this.x = x;
        this.y = y;
        this.width = width;
        stageH = stageHeight(width);
        UiTheme.sprite(g, "scene/stage", x, y, width, stageH);

        float s = scale(width);
        g.flush();
        g.enableScissor(x + 3, y + 3, x + width - 3, y + stageH - 3);
        g.pose().pushPose();
        float gui = (float) Minecraft.getInstance().getWindow().getGuiScale();
        g.pose().translate(x + Math.round((width - Stage.W * s) / 2 * gui) / gui, y + 3, 0);
        g.pose().scale(s, s, 1);
        steps.get(step).accept(new Stage(g, font, (now - began) / 1000.0, Math.max(1, Math.round(s * gui))));
        g.pose().popPose();
        g.flush();
        g.disableScissor();

        int ty = y + stageH + 4;
        for (FormattedCharSequence line : font.split(Component.translatable(key(step)), Math.max(40, width))) {
            g.drawString(font, line, x, ty, GuidePalette.INK, false);
            ty += 9;
        }

        barY = y + height - BUTTON - 6;
        int side = side();
        button(g, font, x, side, "guide.create_circuit.prev", step > 0, mouseX, mouseY);
        button(g, font, x + width - side, side, last() ? "guide.create_circuit.scene.again" : "guide.create_circuit.next", true, mouseX, mouseY);
        int dots = steps.size() * 8 - 3, dx = x + (width - dots) / 2;
        for (int i = 0; i < steps.size(); i++) {
            g.fill(dx + i * 8, barY + 4, dx + i * 8 + 5, barY + 9, GuidePalette.BRASS_DARK);
            if (i != step) {
                g.fill(dx + i * 8 + 1, barY + 5, dx + i * 8 + 4, barY + 8, i < step ? GuidePalette.BRASS_LIGHT : GuidePalette.PAGE_BG);
            }
        }
    }

    private int side() {
        return Math.min(54, width / 3);
    }

    private boolean last() {
        return step == steps.size() - 1;
    }

    private void button(GuiGraphics g, Font font, int bx, int w, String key, boolean on, int mouseX, int mouseY) {
        boolean hover = on && mouseX >= bx && mouseX < bx + w && mouseY >= barY && mouseY < barY + BUTTON;
        UiTheme.drawButton(g, font, bx, barY, w, BUTTON, Component.translatable(key).getString(), false, hover, on);
    }

    @Override
    public boolean clicked(double mx, double my) {
        if (mx < x || mx >= x + width) {
            return false;
        }
        boolean back = my >= barY && my < barY + BUTTON && mx < x + side();
        boolean on = my >= barY && my < barY + BUTTON && mx >= x + width - side() || my >= y && my < y + stageH;
        if (back && step > 0) {
            show(step - 1);
        } else if (on) {
            show(last() ? 0 : step + 1);
        } else {
            return false;
        }
        UiTheme.click();
        return true;
    }

    @Override
    public String searchableText() {
        return IntStream.range(0, steps.size()).mapToObj(i -> Component.translatable(key(i)).getString()).collect(Collectors.joining(" "));
    }

    /** Two switches that try everything, a gate and its lamp. */
    record Gate(String part, boolean two, IntBinaryOperator rule) implements Consumer<Stage> {
        @Override
        public void accept(Stage s) {
            int turn = (int) (s.t / 1.3) % (two ? 4 : 2), a = turn & 1, b = turn >> 1;
            int out = rule.applyAsInt(a, b);
            double ay = two ? 22 : 42;
            input(s, a, ay);
            if (two) {
                input(s, b, 62);
                s.wire(a == 1 ? Stage.LIVE : Stage.COPPER, 44, ay, 56, ay, 56, 36, 66, 36);
                s.wire(b == 1 ? Stage.LIVE : Stage.COPPER, 44, 62, 56, 62, 56, 47, 66, 47);
            } else {
                s.wire(a == 1 ? Stage.LIVE : Stage.COPPER, 44, ay, 64, ay);
            }
            s.wire(out == 1 ? Stage.LIVE : Stage.COPPER, 92, 42, 116, 42);
            s.pic(part, 78, 42, 2, 0);
            if (out == 1) {
                s.flow(26, 92, 42, 116, 42);
            }
            s.pic(out == 1 ? "lamp_on" : "lamp", 128, 38, 1.1, 0);
            s.text(Integer.toString(out), 128, 66, out == 1 ? Stage.LIVE : Stage.MUTED);
        }

        private static void input(Stage s, int on, double y) {
            s.pic(on == 1 ? "switch_on" : "switch", 30, y - 2);
            s.text(Integer.toString(on), 10, y, on == 1 ? Stage.LIVE : Stage.MUTED);
        }
    }
}
