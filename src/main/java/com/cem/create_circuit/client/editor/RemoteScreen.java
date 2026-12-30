package com.cem.create_circuit.client.editor;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.item.RemoteItem;
import com.cem.create_circuit.net.Net;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/** The two items of a remote's frequency, and whether its button is held or switches on and off. */
final class RemoteScreen extends ValueScreen {

    private static final int FOUND = 6;

    private final InteractionHand hand;
    private final String[] ids = {"", ""};
    private boolean latch;
    /** The item that is being looked for, or -1. */
    private int slot = -1;
    private int scroll;
    private List<ItemStack> found = List.of();
    private EditBox box;

    RemoteScreen(InteractionHand hand, ItemStack remote) {
        super(remote.getHoverName(), Reg.REMOTE.get(), 210, 21 + 18 + FOUND * 18 + 4 + UiTheme.FOOTER);
        this.hand = hand;
        String[] now = RemoteItem.frequency(remote).split("\\|", -1);
        for (int i = 0; i < Math.min(2, now.length); i++) {
            ids[i] = now[i];
        }
        latch = RemoteItem.latches(remote);
    }

    @Override
    protected void init() {
        String text = box == null ? "" : box.getValue();
        box = new TextField(font, 0, 0, 100, 14, Component.translatable("editor.create_circuit.prop.freq_hint"));
        box.setHint(Component.translatable("editor.create_circuit.prop.freq_hint"));
        box.setMaxLength(32);
        box.setValue(text);
        box.setResponder(this::find);
        addWidget(box);
        if (slot >= 0) {
            setFocused(box);
        }
    }

    private void find(String text) {
        scroll = 0;
        found = CircuitScreen.itemsFor(text);
    }

    @Override
    void rows(GuiGraphics g) {
        int left = px + MARGIN, wide = pw - 2 * MARGIN, y = py + 21;
        box.visible = slot >= 0;
        if (slot >= 0) {
            search(g, left, y, wide);
            return;
        }
        for (int i = 0; i < 2; i++) {
            int at = i;
            ItemStack stack = CircuitScreen.itemFromId(ids[i]);
            UiTheme.drawWell(g, left, y, 18, 18);
            g.renderItem(stack, left + 1, y + 1);
            button(g, left + 20, y + 1, wide - 38, 16, font.plainSubstrByWidth(stack.isEmpty() ? "-" : stack.getHoverName().getString(), wide - 44), false, () -> {
                slot = at;
                box.visible = true; // it takes letters before it is drawn
                box.setValue("");
                find("");
                setFocused(box);
            });
            if (hovers(left + 20, y + 1, wide - 38, 16)) {
                tooltip(Component.translatable("editor.create_circuit.prop.freq_search"));
            }
            button(g, left + wide - 16, y + 1, 16, 16, "X", false, () -> choose(at, ""));
            y += 20;
        }
        y += 6;
        for (int i = 0; i < 2; i++) {
            boolean to = i == 1;
            button(g, left + i * (wide / 2 + 1), y, wide / 2 - 1, 18, Component.translatable("remote.create_circuit." + (to ? "latch" : "button")).getString(),
                    latch == to, () -> {
                        latch = to;
                        send();
                    });
        }
        g.drawWordWrap(font, Component.translatable("remote.create_circuit." + (latch ? "latch.d" : "button.d")), left, y + 24, wide, UiTheme.TEXT_MUTED);
    }

    private void search(GuiGraphics g, int x, int y, int w) {
        box.setX(x);
        box.setY(y);
        box.setWidth(w - 18);
        box.render(g, 0, 0, 0);
        button(g, x + w - 16, y, 16, 14, "X", false, () -> slot = -1);
        y += 18;
        scroll = Math.clamp(scroll, 0, Math.max(0, found.size() - FOUND));
        wheel(x, y, w, FOUND * 18, n -> scroll -= n);
        for (int i = scroll; i < Math.min(found.size(), scroll + FOUND); i++) {
            ItemStack stack = found.get(i);
            button(g, x, y, w, 17, "", false, () -> choose(slot, stack));
            g.renderItem(stack, x + 1, y);
            g.drawString(font, font.plainSubstrByWidth(stack.getHoverName().getString(), w - 24), x + 20, y + 5, UiTheme.buttonText(false, true), false);
            y += 18;
        }
        if (found.isEmpty()) {
            g.drawString(font, Component.translatable("editor.create_circuit.prop.freq_none"), x, y + 4, UiTheme.TEXT_MUTED, false);
        }
    }

    private void choose(int at, ItemStack stack) {
        choose(at, BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
    }

    private void choose(int at, String id) {
        ids[at] = id;
        slot = -1;
        setFocused(null);
        send();
    }

    private void send() {
        Net.configureRemote(hand, ids[0] + "|" + ids[1], latch);
    }

    /** While an item is looked for, letters belong to the search and Esc only leaves the search. */
    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (slot < 0) {
            return super.keyPressed(key, scan, modifiers);
        }
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            slot = -1;
            setFocused(null);
        } else if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            if (!found.isEmpty()) {
                choose(slot, found.getFirst());
            }
        } else {
            box.keyPressed(key, scan, modifiers);
        }
        return true;
    }
}
