package com.cem.create_circuit.client;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.client.editor.UiTheme;
import com.cem.create_circuit.compat.Compat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Says once that the handbook has a page about the vehicles of Create: Aeronautics. */
final class AeronauticsNote implements Toast {

    private static final long SHOWN = 7000;
    private final Component title = Component.translatable("toast.create_circuit.aeronautics");
    private final Component text = Component.translatable("toast.create_circuit.aeronautics.d");

    static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.screen == null && Compat.AERONAUTICS && !ClientConfig.AERONAUTICS_NOTE.get()) {
            ClientConfig.remember(ClientConfig.AERONAUTICS_NOTE, true);
            mc.getToasts().addToast(new AeronauticsNote());
        }
    }

    @Override
    public int width() {
        var font = Minecraft.getInstance().font;
        return 38 + Math.max(font.width(title), font.width(text));
    }

    @Override
    public Visibility render(GuiGraphics g, ToastComponent toasts, long time) {
        UiTheme.drawPanel(g, 0, 0, width(), height());
        g.renderFakeItem(new ItemStack(Reg.GUIDE_BOOK.get()), 8, 8);
        g.drawString(toasts.getMinecraft().font, title, 30, 7, UiTheme.BRASS_LIGHT, false);
        g.drawString(toasts.getMinecraft().font, text, 30, 18, UiTheme.TEXT, false);
        return time < SHOWN * toasts.getNotificationDisplayTimeMultiplier() ? Visibility.SHOW : Visibility.HIDE;
    }
}
