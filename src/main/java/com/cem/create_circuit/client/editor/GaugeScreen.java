package com.cem.create_circuit.client.editor;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.compat.CreateBridge;
import com.cem.create_circuit.net.Net;
import com.cem.create_circuit.world.BusNetwork;
import com.cem.create_circuit.world.DashboardGaugeBlock.Source;
import com.cem.create_circuit.world.GaugeHand;
import com.cem.create_circuit.world.GaugePanelBlock;
import com.simibubi.create.AllBlocks;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.List;
import java.util.stream.Stream;

/** What the needles of a gauge show and where their scales end. */
final class GaugeScreen extends ValueScreen {

    private static final int ROW = 19;
    private static final int[] SCALES = {15, 50, 100, 255};

    private final GaugeHand.Holder holder;
    private final BlockEntity block;
    /** Room for the names of the needles when there are several. */
    private final int tabs;
    private GaugeHand gauge;
    private int hand;
    private final List<ItemStack> icons = Stream.<ItemLike>of(AllBlocks.SPEEDOMETER, AllBlocks.FLUID_TANK, Items.COMPASS, Reg.BATTERY_BANK,
            AllBlocks.STRESSOMETER, Items.CHEST, Reg.CABLE, AllBlocks.REDSTONE_LINK).map(ItemStack::new).toList();
    private Source source;
    private int channel, max;

    GaugeScreen(GaugeHand.Holder holder, int hand) {
        super(((BlockEntity) holder).getBlockState().getBlock().getName(), ((BlockEntity) holder).getBlockState().getBlock(), 304, holder.hands().size() > 1 ? 211 : 190);
        this.holder = holder;
        block = (BlockEntity) holder;
        tabs = holder.hands().size() > 1 ? 21 : 0;
        choose(hand);
    }

    private void choose(int number) {
        hand = Math.clamp(number, 0, holder.hands().size() - 1);
        gauge = holder.hands().get(hand);
        source = gauge.source();
        channel = gauge.channel();
        max = gauge.max();
    }

    @Override
    void rows(GuiGraphics g) {
        if (block.isRemoved()) {
            onClose();
            return;
        }
        int left = px + MARGIN, wide = pw - 2 * MARGIN, w = (wide - 4) / 2;
        if (tabs > 0) {
            int n = holder.hands().size(), cell = (wide + 2) / n;
            for (int i = 0; i < n; i++) {
                int chosen = i;
                button(g, left + i * cell, py + 20, cell - 2, 17, GaugePanelBlock.name(i).getString(), hand == i, () -> choose(chosen));
            }
        }
        for (Source s : Source.values()) {
            int x = left + s.ordinal() % 2 * (w + 4), y = py + 21 + tabs + s.ordinal() / 2 * ROW;
            button(g, x, y, w, ROW - 1, "", source == s, () -> set(s, channel, s.max));
            g.renderItem(icons.get(s.ordinal()), x + 2, y + 1);
            g.drawString(font, font.plainSubstrByWidth(s.label().getString(), w - 24), x + 22, y + 5, UiTheme.buttonText(source == s, true), false);
        }
        int y = py + 21 + tabs + 4 * ROW + 4;
        switch (source) {
            case CHANNEL -> {
                g.drawString(font, Component.translatable("editor.create_circuit.module.channel"), left, y, UiTheme.TEXT_MUTED, false);
                int cell = (wide + 1) / BusNetwork.CHANNELS;
                for (int c = 0; c < BusNetwork.CHANNELS; c++) {
                    int chosen = c;
                    button(g, left + c * cell, y + 11, cell - 1, 16, Integer.toString(c), channel == c, () -> set(source, chosen, max));
                }
                wheel(left, y, wide, 27, n -> set(source, Math.clamp(channel + n, 0, BusNetwork.CHANNELS - 1), max));
            }
            case FREQUENCY -> hint(g, gauge.frequency().isEmpty() ? Component.translatable("editor.create_circuit.gauge.no_frequency")
                    : Component.translatable("remote.create_circuit.frequency", CreateBridge.name(gauge.frequency())), left, y, wide);
            default -> hint(g, Component.translatable("editor.create_circuit.gauge.touch"), left, y, wide);
        }
        y += 33;
        g.drawString(font, Component.translatable("editor.create_circuit.gauge.scale"), left, y + 4, UiTheme.TEXT_MUTED, false);
        int x = px + pw - MARGIN - SCALES.length * 32;
        for (int i = 0; i < SCALES.length; i++) {
            int end = SCALES[i];
            button(g, x + i * 32, y, 31, 16, Integer.toString(end), max == end, () -> set(source, channel, end));
        }
        reading(g, Integer.toString(max), x - 38, y, 34, UiTheme.SIGNAL);
        wheel(x - 38, y, 38 + SCALES.length * 32, 16, n -> set(source, channel, Math.clamp(max + n, 1, 255)));
        String live = Component.translatable("editor.create_circuit.gauge.value", gauge.text()).getString();
        reading(g, live, px + 8, py + ph - 22, font.width(live) + 14, UiTheme.SIGNAL);
    }

    private void hint(GuiGraphics g, Component text, int x, int y, int wide) {
        var lines = font.split(text, wide);
        for (int i = 0; i < Math.min(3, lines.size()); i++) {
            g.drawString(font, lines.get(i), x, y + i * 10, UiTheme.TEXT_MUTED, false);
        }
    }

    private void set(Source newSource, int newChannel, int newMax) {
        if (newSource != source || newChannel != channel || newMax != max) {
            source = newSource;
            channel = newChannel;
            max = newMax;
            Net.configureGauge(block.getBlockPos(), hand, source.ordinal(), channel, max);
        }
    }
}
