package com.cem.create_circuit.client.editor;

import com.cem.create_circuit.logic.ColorCode;
import com.cem.create_circuit.logic.Rules;
import com.cem.create_circuit.world.BoardRunner;
import com.cem.create_circuit.world.CircuitRef;
import com.cem.create_circuit.world.GaugeHand;
import com.cem.create_circuit.world.TableBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Opens the screens of this package and forwards server answers to the one that is open. */
public final class Screens {

    /** Marks of the drawings as this player last saw them on the open table, by name. */
    private static final Map<String, Integer> SEEN = new HashMap<>();
    /** The player's own chips, name to id. The server keeps them. */
    static final Map<String, String> CHIPS = new LinkedHashMap<>();

    private Screens() {
    }

    public static void openTable(BlockPos pos, Map<String, Integer> drafts) {
        SEEN.clear();
        SEEN.putAll(drafts);
        Minecraft.getInstance().setScreen(new TableScreen(pos, List.copyOf(drafts.keySet())));
    }

    public static void chips(Map<String, String> chips) {
        CHIPS.clear();
        CHIPS.putAll(chips);
    }

    static int seen(String name) {
        return SEEN.getOrDefault(name, 0);
    }

    public static void openEditor(BlockPos pos, List<String> drafts) {
        Minecraft.getInstance().setScreen(new CircuitScreen(pos, drafts));
    }

    public static void openRules(BlockPos pos, String name, List<Rules.Rule> rules) {
        Minecraft.getInstance().setScreen(new RuleScreen(pos, List.of(), name, null, rules));
    }

    public static void draft(BlockPos pos, String name, byte[] design) {
        SEEN.put(name, TableBlock.Entity.mark(design));
        if (Minecraft.getInstance().screen instanceof CircuitScreen screen
                && !screen.isLiveMode() && pos.equals(screen.pos())) {
            screen.receiveDraft(name, design);
        }
    }

    public static void openBoard(BlockPos pos, int slot, CircuitRef ref) {
        openBoard(pos, slot, ref, -1);
    }

    /** {@code program}: the part whose code opens at once, or -1. */
    public static void openBoard(BlockPos pos, int slot, CircuitRef ref, int program) {
        Minecraft.getInstance().setScreen(new CircuitScreen(pos, slot, ref, program));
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

    /** The client knows a gauge, its settings are drawn on the needle. */
    public static void openGauge(BlockPos pos, int hand) {
        if (Minecraft.getInstance().level.getBlockEntity(pos) instanceof GaugeHand.Holder gauge) {
            Minecraft.getInstance().setScreen(new GaugeScreen(gauge, hand));
        }
    }

    public static void openRemote(net.minecraft.world.InteractionHand hand) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.getItemInHand(hand).is(com.cem.create_circuit.Reg.REMOTE.get())) {
            mc.setScreen(new RemoteScreen(hand, mc.player.getItemInHand(hand)));
        }
    }

    public static void openSpeaker(BlockPos pos, int instrument, int channel, int loudness) {
        Minecraft.getInstance().setScreen(new SpeakerScreen(pos, instrument, channel, loudness));
    }

    public static void openFuseBox(BlockPos pos, int volts, int amps) {
        Minecraft.getInstance().setScreen(new FuseBoxScreen(pos, volts, amps));
    }

    public static void openTransformer(BlockPos pos) {
        Minecraft.getInstance().setScreen(new TransformerScreen(pos));
    }

    public static void openDial(BlockPos pos) {
        Minecraft.getInstance().setScreen(new DialScreen(pos, Minecraft.getInstance().level.getBlockState(pos).getBlock()));
    }

    public static void openResistor(BlockPos pos, ColorCode code) {
        Minecraft.getInstance().setScreen(new ResistorScreen(pos, code));
    }

    public static void result(boolean ok, String key, String asked, String name, int mark) {
        if (ok && mark != 0) {
            SEEN.put(name, mark);
        }
        if (Minecraft.getInstance().screen instanceof CircuitScreen screen) {
            screen.receiveResult(ok, key, asked, name);
        } else if (Minecraft.getInstance().screen instanceof RuleScreen screen) {
            screen.receiveResult(ok, key, asked, name);
        }
    }
}
