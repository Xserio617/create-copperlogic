package com.cem.create_circuit.client;

import com.cem.create_circuit.client.editor.Screens;
import com.cem.create_circuit.client.guide.GuideScreen;
import com.cem.create_circuit.logic.ColorCode;
import com.cem.create_circuit.net.Net;
import com.cem.create_circuit.world.BoardRunner;
import com.cem.create_circuit.world.CircuitHostEntity;
import com.cem.create_circuit.world.CircuitRef;
import com.cem.create_circuit.world.ScreenBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

import java.util.Map;

final class ClientNet implements Net.Client {

    @Override
    public void openTable(BlockPos pos, Map<String, Integer> drafts) {
        Screens.openTable(pos, drafts);
    }

    @Override
    public void chips(Map<String, String> chips) {
        Screens.chips(chips);
    }

    @Override
    public void draft(BlockPos pos, String name, byte[] design) {
        Screens.draft(pos, name, design);
    }

    @Override
    public void design(String id, byte[] design) {
        ClientDesigns.INSTANCE.receive(id, design);
    }

    @Override
    public void openBoard(BlockPos pos, int slot, CircuitRef ref, int program) {
        Screens.openBoard(pos, slot, ref, program);
    }

    @Override
    public void panel(BlockPos pos, int slot, BoardRunner.Status status, byte[] values) {
        if (Minecraft.getInstance().level != null
                && Minecraft.getInstance().level.getBlockEntity(pos) instanceof CircuitHostEntity host) {
            host.acceptPanel(slot, status, values);
        }
    }

    @Override
    public void why(BlockPos pos, int slot, byte[] values) {
        if (Minecraft.getInstance().level != null
                && Minecraft.getInstance().level.getBlockEntity(pos) instanceof CircuitHostEntity host) {
            host.acceptWhy(slot, values);
        }
    }

    @Override
    public void ports(BlockPos pos, int slot, BoardRunner.Status status, byte[] ports, Map<Integer, byte[]> screens) {
        Screens.ports(pos, slot, status, ports, screens);
    }

    @Override
    public void screen(BlockPos pos, ScreenBlock.Kind kind, byte[] content) {
        if (Minecraft.getInstance().level != null
                && Minecraft.getInstance().level.getBlockEntity(pos) instanceof ScreenBlock.Entity screen) {
            screen.accept(kind, content);
        }
    }

    @Override
    public void openKeyboard(BlockPos pos, BlockPos screen) {
        Screens.openKeyboard(pos);
        if (screen != null) {
            ScreenFocus.start(screen);
        }
    }

    @Override
    public void openModule(BlockPos pos, int mode, int channel, int value) {
        Screens.openModule(pos, mode, channel, value);
    }

    @Override
    public void moduleValue(BlockPos pos, int value) {
        Screens.moduleValue(pos, value);
    }

    @Override
    public void openGauge(BlockPos pos, int hand) {
        Screens.openGauge(pos, hand);
    }

    @Override
    public void openRemote(net.minecraft.world.InteractionHand hand) {
        Screens.openRemote(hand);
    }

    @Override
    public void openPrinter(BlockPos pos, int paper) {
        Screens.openPrinter(pos, paper);
    }

    @Override
    public void picture(String id, byte[] jpeg) {
        com.cem.create_circuit.client.render.PrintRenderer.accept(id, jpeg);
    }

    @Override
    public void openSpeaker(BlockPos pos, int instrument, int channel, int loudness) {
        Screens.openSpeaker(pos, instrument, channel, loudness);
    }

    @Override
    public void openFuseBox(BlockPos pos, int volts, int amps) {
        Screens.openFuseBox(pos, volts, amps);
    }

    @Override
    public void openDial(BlockPos pos) {
        Screens.openDial(pos);
    }

    @Override
    public void openResistor(BlockPos pos, ColorCode code) {
        Screens.openResistor(pos, code);
    }

    @Override
    public void openTransformer(BlockPos pos) {
        Screens.openTransformer(pos);
    }

    @Override
    public void result(boolean ok, String key, String asked, String name, int mark) {
        Screens.result(ok, key, asked, name, mark);
    }

    @Override
    public void openGuide() {
        Minecraft.getInstance().setScreen(new GuideScreen());
    }
}
