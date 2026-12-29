package com.cem.create_circuit.client.editor;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.net.Net;
import com.cem.create_circuit.world.BusNetwork;
import com.cem.create_circuit.world.SpeakerBlock;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

import java.util.List;
import java.util.stream.Stream;

/** The instrument of a speaker, the bus channel with the notes, and how far it can be heard. */
final class SpeakerScreen extends ValueScreen {

    private static final int ROW = 19, COLUMNS = 3, ROWS = (SpeakerBlock.BY_CHANNEL + COLUMNS) / COLUMNS;

    private final BlockPos pos;
    /** The block that gives a note block the same instrument. */
    private final List<ItemStack> icons = Stream.<ItemLike>of(Items.GRASS_BLOCK, Items.STONE, Items.SAND, Items.GLASS, Items.OAK_PLANKS, Items.CLAY,
            Items.GOLD_BLOCK, Items.WHITE_WOOL, Items.PACKED_ICE, Items.BONE_BLOCK, Items.IRON_BLOCK, Items.SOUL_SAND, Items.PUMPKIN,
            Items.EMERALD_BLOCK, Items.HAY_BLOCK, Items.GLOWSTONE, Reg.CABLE).map(ItemStack::new).toList();
    private int instrument, channel, loudness;

    SpeakerScreen(BlockPos pos, int instrument, int channel, int loudness) {
        super(Component.translatable("editor.create_circuit.speaker.title"), Reg.SPEAKER.get(), 304, 21 + ROWS * ROW + 104);
        this.pos = pos;
        this.instrument = instrument;
        this.channel = channel;
        this.loudness = loudness;
    }

    @Override
    void rows(GuiGraphics g) {
        int left = px + MARGIN, wide = pw - 2 * MARGIN, w = (wide - 2 * (COLUMNS - 1)) / COLUMNS;
        for (int i = 0; i <= SpeakerBlock.BY_CHANNEL; i++) {
            int x = left + i % COLUMNS * (w + 2), y = py + 21 + i / COLUMNS * ROW, chosen = i;
            button(g, x, y, w, ROW - 1, "", instrument == i, () -> set(chosen, channel, loudness));
            g.renderItem(icons.get(i), x + 2, y + 1);
            g.drawString(font, font.plainSubstrByWidth(Component.translatable("speaker.create_circuit.instrument." + i).getString(), w - 23),
                    x + 21, y + 5, UiTheme.buttonText(instrument == i, true), false);
        }
        int y = py + 21 + ROWS * ROW + 3;
        g.drawString(font, Component.translatable("editor.create_circuit.speaker.channel"), left, y, UiTheme.TEXT_MUTED, false);
        int cell = (wide + 1) / BusNetwork.CHANNELS;
        for (int c = 0; c < BusNetwork.CHANNELS; c++) {
            int chosen = c;
            button(g, left + c * cell, y + 11, cell - 1, 16, Integer.toString(c), channel == c, () -> set(instrument, chosen, loudness));
        }
        wheel(left, y, wide, 27, n -> set(instrument, Math.clamp(channel + n, 0, BusNetwork.CHANNELS - 1), loudness));
        y += 31;
        g.drawString(font, Component.translatable("editor.create_circuit.speaker.reach"), left, y + 4, UiTheme.TEXT_MUTED, false);
        for (int i = 1; i <= SpeakerBlock.LOUDEST; i++) {
            int chosen = i;
            button(g, px + pw - MARGIN - (SpeakerBlock.LOUDEST + 1 - i) * 32, y, 31, 16, Integer.toString(i * 16), loudness == i,
                    () -> set(instrument, channel, chosen));
        }
        g.drawWordWrap(font, Component.translatable("editor.create_circuit.speaker.note"), left, y + 21, wide, UiTheme.TEXT_MUTED);
    }

    private void set(int newInstrument, int newChannel, int newLoudness) {
        if (newInstrument != instrument || newChannel != channel || newLoudness != loudness) {
            instrument = newInstrument;
            channel = newChannel;
            loudness = newLoudness;
            Net.configureSpeaker(pos, instrument, channel, loudness);
        }
    }
}
