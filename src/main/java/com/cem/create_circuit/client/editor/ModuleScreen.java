package com.cem.create_circuit.client.editor;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.net.Net;
import com.cem.create_circuit.world.ModuleBlock;
import com.simibubi.create.AllBlocks;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

import java.util.List;
import java.util.stream.Stream;

/** What an Interface Module reads or drives, and on which bus channel. */
final class ModuleScreen extends ValueScreen {

    private static final int ROW = 19, CHANNELS = 16, ASK_EVERY = 5;

    private final BlockPos pos;
    private final List<ItemStack> icons = Stream.<ItemLike>of(Items.CHEST, AllBlocks.FLUID_TANK, Reg.BATTERY_BANK, AllBlocks.SPEEDOMETER,
            AllBlocks.STRESSOMETER, Items.COMPARATOR, AllBlocks.GEARSHIFT, Items.HOPPER, Items.LANTERN, Reg.VOLTMETER,
            Items.REDSTONE_TORCH, Items.REDSTONE_LAMP, AllBlocks.ROTATION_SPEED_CONTROLLER, AllBlocks.LARGE_COGWHEEL, Reg.RHEOSTAT, Items.COMPASS).map(ItemStack::new).toList();
    private int mode, channel, value, age;

    ModuleScreen(BlockPos pos, int mode, int channel, int value) {
        super(Component.translatable("editor.create_circuit.module.title"), Reg.MODULE.get(), 304, 218 + ROW);
        this.pos = pos;
        this.mode = Math.clamp(mode, 0, ModuleBlock.MODES - 1);
        this.channel = channel & CHANNELS - 1;
        this.value = value;
    }

    BlockPos pos() {
        return pos;
    }

    void receive(int now) {
        value = now;
    }

    @Override
    public void tick() {
        if (++age % ASK_EVERY == 0) {
            Net.readModule(pos);
        }
    }

    @Override
    void rows(GuiGraphics g) {
        int w = (pw - 2 * MARGIN - 4) / 2;
        for (int i = 0; i < ModuleBlock.MODES; i++) {
            int x = px + MARGIN + i % 2 * (w + 4), y = py + 21 + i / 2 * ROW, chosen = i;
            button(g, x, y, w, ROW - 1, "", mode == i, () -> configure(chosen, channel));
            g.renderItem(icons.get(i), x + 2, y + 1);
            g.drawString(font, font.plainSubstrByWidth(Component.translatable("module.create_circuit.mode." + i).getString(), w - 24),
                    x + 22, y + 5, UiTheme.buttonText(mode == i, true), false);
        }
        int y = py + 21 + (ModuleBlock.MODES + 1) / 2 * ROW + 3;
        g.drawString(font, Component.translatable("editor.create_circuit.module.channel"), px + MARGIN, y, UiTheme.TEXT_MUTED, false);
        int cell = (pw - 2 * MARGIN + 1) / CHANNELS;
        for (int c = 0; c < CHANNELS; c++) {
            int chosen = c;
            button(g, px + MARGIN + c * cell, y + 11, cell - 1, 16, Integer.toString(c), channel == c, () -> configure(mode, chosen));
        }
        wheel(px + MARGIN, y, pw - 2 * MARGIN, 27, n -> configure(mode, Math.clamp(channel + n, 0, CHANNELS - 1)));
        String live = Component.translatable("editor.create_circuit.module.value", value, String.format("0x%02X", value & 255)).getString();
        reading(g, live, px + 8, py + ph - 22, font.width(live) + 14, UiTheme.SIGNAL);
    }

    private void configure(int newMode, int newChannel) {
        if (newMode != mode || newChannel != channel) {
            mode = newMode;
            channel = newChannel;
            Net.configureModule(pos, mode, channel);
        }
    }
}
