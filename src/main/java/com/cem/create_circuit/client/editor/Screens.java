package com.cem.create_circuit.client.editor;

import com.cem.create_circuit.logic.ColorCode;
import com.cem.create_circuit.logic.Rules;
import com.cem.create_circuit.world.BoardRunner;
import com.cem.create_circuit.world.CircuitRef;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

import java.util.List;
import java.util.Map;

/** Opens the screens of this package and forwards server answers to the one that is open. */
public final class Screens {

    private Screens() {
    }

    public static void openTable(BlockPos pos, List<String> drafts) {
        Minecraft.getInstance().setScreen(new TableScreen(pos, drafts));
    }

    public static void openEditor(BlockPos pos, List<String> drafts) {
        Minecraft.getInstance().setScreen(new CircuitScreen(pos, drafts));
    }

    public static void openRules(BlockPos pos, String name, List<Rules.Rule> rules) {
        Minecraft.getInstance().setScreen(new RuleScreen(pos, List.of(), name, rules));
    }

    public static void draft(BlockPos pos, String name, byte[] design) {
        if (Minecraft.getInstance().screen instanceof CircuitScreen screen
                && !screen.isLiveMode() && pos.equals(screen.pos())) {
            screen.receiveDraft(name, design);
        }
    }

    public static void openBoard(BlockPos pos, int slot, CircuitRef ref) {
        Minecraft.getInstance().setScreen(new CircuitScreen(pos, slot, ref));
    }

    public static void ports(BlockPos pos, int slot, BoardRunner.Status status, byte[] ports, Map<Integer, byte[]> screens) {
        if (Minecraft.getInstance().screen instanceof CircuitScreen screen
                && screen.isLiveMode() && pos.equals(screen.pos()) && slot == screen.slot()) {
            screen.receivePorts(status, ports, screens);
        }
    }

    public static void openKeyboard(BlockPos pos) {
        Minecraft.getInstance().setScreen(new KeyboardScreen(pos));
    }

    public static void openModule(BlockPos pos, int mode, int channel, int value) {
        Minecraft.getInstance().setScreen(new ModuleScreen(pos, mode, channel, value));
    }

    /** The value under an open Interface Module window changes with the world. */
    public static void moduleValue(BlockPos pos, int value) {
        if (Minecraft.getInstance().screen instanceof ModuleScreen screen && pos.equals(screen.pos())) {
            screen.receive(value);
        }
    }

    public static void openFuseBox(BlockPos pos, int volts, int amps) {
        Minecraft.getInstance().setScreen(new FuseBoxScreen(pos, volts, amps));
    }

    public static void openTransformer(BlockPos pos) {
        Minecraft.getInstance().setScreen(new TransformerScreen(pos));
    }

    public static void openResistor(BlockPos pos, ColorCode code) {
        Minecraft.getInstance().setScreen(new ResistorScreen(pos, code));
    }

    public static void result(boolean ok, String key) {
        if (Minecraft.getInstance().screen instanceof CircuitScreen screen) {
            screen.receiveResult(ok, key);
        } else if (Minecraft.getInstance().screen instanceof RuleScreen screen) {
            screen.receiveResult(ok, key);
        }
    }
}
