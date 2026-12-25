package com.cem.create_circuit.nettest;

import com.cem.create_circuit.Config;
import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.Reg;
import com.cem.create_circuit.client.ClientDesigns;
import com.cem.create_circuit.client.editor.CircuitScreen;
import com.cem.create_circuit.client.editor.EditorModel;
import com.cem.create_circuit.client.editor.Screens;
import com.cem.create_circuit.client.guide.GuideScreen;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.Draft;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.Part;
import com.cem.create_circuit.net.Net;
import com.cem.create_circuit.world.CircuitHostEntity;
import com.cem.create_circuit.world.CircuitRef;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import static com.cem.create_circuit.nettest.NetServer.BOARD;
import static com.cem.create_circuit.nettest.NetServer.COMPUTER;
import static com.cem.create_circuit.nettest.NetServer.GUARDED;
import static com.cem.create_circuit.nettest.NetServer.KEYS;
import static com.cem.create_circuit.nettest.NetServer.TABLE;

/**
 * A client that joins the test server by itself and plays a script. The script has its own thread and
 * waits for things to arrive; everything that touches the game runs on the game's thread. Lines start with "NET ok" or
 * "NET WRONG".
 */
@EventBusSubscriber(modid = CreateCircuit.MOD_ID, value = Dist.CLIENT)
public final class NetClient {

    private static final String SCRIPT = System.getProperty("create_circuit.net", "");
    private static final Map<String, String> ANSWERS = new ConcurrentHashMap<>();
    private static final Minecraft MC = Minecraft.getInstance();
    private static boolean started;
    private static int number;
    private static long busyUntil;
    private static int wrong;

    private NetClient() {
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        if (started || SCRIPT.isEmpty() || SCRIPT.equals("server") || !(MC.screen instanceof TitleScreen) || MC.getOverlay() != null) {
            return;
        }
        started = true;
        Thread t = new Thread(() -> {
            try {
                switch (SCRIPT) {
                    case "alone" -> alone();
                    case "stop" -> {
                        join();
                        ask("stop");
                        pause(5);
                    }
                    case "restarted" -> restarted();
                    case "first" -> first();
                    case "second" -> second();
                    case "otherworld" -> otherWorld();
                    default -> throw new IllegalStateException("no script " + SCRIPT);
                }
            } catch (Throwable e) {
                wrong++;
                CreateCircuit.LOGGER.error("NET WRONG script {} stopped", SCRIPT, e);
            }
            CreateCircuit.LOGGER.info("NET script {} finished, {} wrong", SCRIPT, wrong);
            MC.execute(MC::stop);
        }, "net script");
        t.setDaemon(true);
        t.start();
    }

    @SubscribeEvent
    public static void chat(ClientChatReceivedEvent.System event) {
        String text = event.getMessage().getString();
        if (text.startsWith("NET#")) {
            ANSWERS.put(text.substring(4, text.indexOf(' ')), text.substring(text.indexOf(' ') + 1));
            event.setCanceled(true);
        }
    }

    // scripts

    private static Design lamp(String name, int color) {
        Draft d = new Draft(name, 0, Examples.SOURCE);
        Part sw = d.add("switch", 5, 9), led = d.add("led", 22, 9).param(color), out = d.add("rs_out", 22, 13);
        d.wire(sw, "Y", led, "A").wire(sw, "Y", out, "A");
        return d.design;
    }

    /** One player goes the whole way from the handbook to a running board, leaves and comes back. */
    private static void alone() {
        join();
        ask("setup");
        ask("stand 0 creative");
        see("block entities arrive", () -> MC.level.getBlockEntity(TABLE) != null);
        same("numbers of the registries", ask("ids"), on(NetServer::ids));
        same("server config on the client", ask("config"), "" + on(Config.FREE_COST::get));

        ask("give create_circuit:" + on(() -> net.minecraft.core.registries.BuiltInRegistries.ITEM.stream()
                .filter(i -> i instanceof com.cem.create_circuit.item.GuideBookItem).map(i -> net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(i).getPath()).findFirst().orElseThrow()));
        see("handbook in the hand", () -> MC.player.getMainHandItem().getItem() instanceof com.cem.create_circuit.item.GuideBookItem);
        run(() -> MC.gameMode.useItem(MC.player, InteractionHand.MAIN_HAND));
        see("handbook opens", () -> MC.screen instanceof GuideScreen);
        pause(2);
        run(() -> MC.setScreen(null));
        ask("clear");

        Design lamp = lamp("Shared", 1);
        openEditor();
        run(() -> {
            call(MC.screen, "open", new Class[]{Design.class}, lamp.copy());
            call(MC.screen, "saveCurrentDraft", new Class[0]);
        });
        seeAnswer("design is on the table of the server", "drafts table", "Shared=" + lamp.hash());
        see("editor knows that it was saved", () -> !((EditorModel) get(MC.screen, "model")).isDirty() && ((List<?>) get(MC.screen, "drafts")).contains("Shared"));

        // a chip that is only packaged, not saved
        run(() -> {
            call(MC.screen, "open", new Class[]{Design.class}, Examples.get("full_adder").copy());
            set(MC.screen, "activeDraftName", "My adder");
            call(MC.screen, "packageCurrentAsChip", new Class[0]);
        });
        note("own chips in the palette", on(NetClient::chips));

        run(() -> Net.print(TABLE, lamp, ClientDesigns.INSTANCE));
        see("printed paper arrives", () -> MC.player.getInventory().contains(s -> s.is(Reg.PCB_DESIGN.get())));
        run(() -> MC.setScreen(null));
        same("id of the finished board", ask("finish"), lamp.hash());
        see("board in the hand", () -> MC.player.getMainHandItem().is(Reg.DRILLED_PCB.get()));
        click(BOARD.south(), Direction.NORTH);
        see("board is placed and known to the client", () -> host(BOARD) != null && host(BOARD).circuit(0) != null && host(BOARD).circuit(0).id().equals(lamp.hash()));
        runningBoardAgrees(lamp);

        ask("computer typewriter");
        see("keyboard is there", () -> MC.level.getBlockState(KEYS).is(Reg.KEYBOARD.get()) && host(COMPUTER) != null && host(COMPUTER).circuit(0) != null);
        click(KEYS, Direction.UP);
        see("keyboard window opens", () -> MC.screen != null && MC.screen.getClass().getSimpleName().equals("KeyboardScreen"));
        run(() -> "HELLO".chars().forEach(c -> MC.screen.charTyped((char) c, 0)));
        pause(3);
        run(() -> MC.setScreen(null));
        run(() -> {
            CircuitRef ref = host(COMPUTER).circuit(0);
            Screens.openBoard(COMPUTER, 0, ref);
        });
        see("text reaches the live view", () -> liveText().contains("HELLO"));
        String text = on(NetClient::liveScreen);
        String[] state = ask("board computer").split(" ");
        same("text of the computer", state[state.length - 1], Integer.toHexString(text.hashCode()));
        run(() -> MC.setScreen(null));

        // a damaged message over the real connection; the server's log says which thread took it
        send(2, new byte[]{1, 2, 3});
        send(99, new byte[0]);
        same("server still answers after damaged messages", ask("config"), "" + NetServer.FREE_COST);

        guarded(lamp);

        String board = ask("board board");
        leave();
        note("own chips after leaving", on(NetClient::chips));
        join();
        ask("stand 0 creative");
        boardAgrees("after coming back", board);
        draftComesBack(lamp);
        runningBoardAgrees(lamp);
        chipsAfterwards("the same world");
    }

    /** The server was stopped and started in between. */
    private static void restarted() {
        Design lamp = lamp("Shared", 1);
        join();
        ask("stand 0 creative");
        see("board is there", () -> host(BOARD) != null && host(BOARD).circuit(0) != null);
        boardAgrees("after the restart", ask("board board"));
        same("design of the board after the restart", ask("board board").split(" ")[0], lamp.hash());
        run(() -> Screens.openBoard(COMPUTER, 0, host(COMPUTER).circuit(0)));
        see("text of the computer survived the restart", () -> liveText().contains("HELLO"));
        run(() -> MC.setScreen(null));
        draftComesBack(lamp);
        runningBoardAgrees(lamp);
        ask("stop");
        pause(5);
    }

    /** A world where nobody packaged a chip; the client played in another one before, without being closed. */
    private static void otherWorld() {
        join();
        openEditorOf("setup");
        run(() -> {
            call(MC.screen, "open", new Class[]{Design.class}, Examples.get("full_adder").copy());
            set(MC.screen, "activeDraftName", "Chip of the first world");
            call(MC.screen, "packageCurrentAsChip", new Class[0]);
        });
        note("own chips", on(NetClient::chips));
        ask("stop");
        pause(3);
        run(() -> MC.setScreen(new TitleScreen()));
        pause(20); // the server starts again with the world "other"
        join();
        openEditorOf("setup");
        chipsAfterwards("another world");
        ask("stop");
        pause(5);
    }

    /** Player A of two. */
    private static void first() {
        join();
        ask("setup");
        ask("stand 0 creative");
        ask("mark world");
        await("second_is_here");
        Design red = lamp("Shared", 0), mine = lamp("Design", 0);
        openEditor();
        ask("mark first_open");
        await("second_open");
        save(red);
        seeAnswer("A saves Shared", "drafts table", "Shared=" + red.hash());
        save(mine);
        seeAnswer("A saves Design", "drafts table", "Design=" + mine.hash());
        ask("mark first_saved");
        await("second_saved");
        note("table after both saved", ask("drafts table"));
        run(() -> MC.setScreen(null));

        // both watch one running board
        Design lamp = lamp("Watched", 1);
        run(() -> Net.print(TABLE, lamp, ClientDesigns.INSTANCE));
        see("paper", () -> MC.player.getInventory().contains(s -> s.is(Reg.PCB_DESIGN.get())));
        ask("finish");
        see("board in the hand", () -> MC.player.getMainHandItem().is(Reg.DRILLED_PCB.get()));
        click(BOARD.south(), Direction.NORTH);
        see("board placed", () -> host(BOARD) != null && host(BOARD).circuit(0) != null);
        openLive();
        ask("mark board");
        await("second_watches");
        run(() -> Net.usePart(BOARD, 0, 0, 1));
        seeAnswer("switch of A is on at the server", "signal", "15");
        see("A sees it live", () -> panelOf(BOARD) == 1 && livePorts().equals(serverPorts()));
        ask("mark switched");
        await("second_switched");
        see("A sees what B switched off", () -> panelOf(BOARD) == 0);

        // A breaks what B looks at
        run(() -> MC.setScreen(null));
        ask("clear");
        ask("stand 0 survival");
        dig(BOARD);
        ask("mark board_gone");
        await("second_pressed");
        same("one board came out", ask("items"), "boards=1 tables=0 drawings=0");
        ask("clear");
        await("second_edits");
        dig(TABLE);
        note("things after the table broke", ask("items"));
        ask("mark table_gone");
        await("second_closed");
        same("one table came out, with its drawings once", ask("items").split(" drawings")[0], "boards=0 tables=1");
        ask("mark end");
        pause(6);
    }

    /** Player B of two. */
    private static void second() {
        join();
        await("world");
        ask("stand 2 creative");
        see("table is there", () -> MC.level.getBlockEntity(TABLE) != null);
        ask("mark second_is_here");
        await("first_open");
        openEditor();
        ask("mark second_open");
        await("first_saved");
        String before = ask("drafts table");
        note("B still thinks the table has", on(() -> get(MC.screen, "drafts").toString()));
        // closing keeps the work "never in place of a different design that has the same name"
        Design mine = lamp("Design", 3);
        run(() -> {
            call(MC.screen, "open", new Class[]{Design.class}, mine.copy());
            dirty();
        });
        run(() -> MC.screen.onClose());
        pause(2);
        String after = ask("drafts table");
        note("table before and after B closed the editor", before + "  ->  " + after);
        verdict("closing the editor of B leaves the Design of A alone", after.contains(before.substring(before.indexOf("Design="))));
        // and a save on purpose
        openEditorWith(List.of());
        save(lamp("Shared", 3));
        pause(2);
        note("message for B", on(() -> String.valueOf(get(MC.screen, "toastText"))));
        run(() -> MC.setScreen(null));
        ask("mark second_saved");

        await("board");
        see("board of A is there", () -> host(BOARD) != null && host(BOARD).circuit(0) != null);
        openLive();
        ask("mark second_watches");
        await("switched");
        see("B sees what A switched, live", () -> panelOf(BOARD) == 1 && livePorts().equals(serverPorts()));
        run(() -> Net.usePart(BOARD, 0, 0, 1));
        seeAnswer("switch of B is off at the server", "signal", "0");
        ask("mark second_switched");
        await("board_gone");
        see("board is gone for B", () -> host(BOARD) == null);
        note("window of B after the board broke", on(() -> MC.screen == null ? "closed" : MC.screen.getClass().getSimpleName() + " with " + livePorts().length() / 2 + " old values"));
        run(() -> Net.usePart(BOARD, 0, 0, 1));
        same("server lives after B pressed a switch of a board that is gone", ask("config"), "" + NetServer.FREE_COST);
        run(() -> {
            if (MC.screen != null) {
                MC.screen.onClose();
            }
        });
        ask("mark second_pressed");

        openEditor();
        run(() -> {
            call(MC.screen, "open", new Class[]{Design.class}, lamp("Work of B", 4));
            dirty();
        });
        ask("mark second_edits");
        await("table_gone");
        run(() -> MC.screen.onClose());
        pause(2);
        note("window of B after closing without a table", on(() -> MC.screen == null ? "closed, work gone" : MC.screen.getClass().getSimpleName() + ": " + get(MC.screen, "toastText")));
        verdict("work of B is not thrown away when the table is gone", on(() -> MC.screen != null));
        ask("mark second_closed");
        await("end");
        ask("stop");
        pause(3);
    }

    // parts of scripts

    private static void openEditorOf(String setup) {
        ask(setup);
        ask("stand 0 creative");
        see("table is there", () -> MC.level.getBlockEntity(TABLE) != null);
        openEditor();
    }

    /** Right-clicks the table like a player and goes on to the drawing board. */
    @SuppressWarnings("unchecked")
    private static void openEditor() {
        ask("hands"); // a board in the hand would be copied to the table instead
        see("empty hand", () -> MC.player.getMainHandItem().isEmpty());
        click(TABLE, Direction.NORTH);
        see("table window opens", () -> MC.screen != null && MC.screen.getClass().getSimpleName().equals("TableScreen"));
        openEditorWith(on(() -> (List<String>) get(MC.screen, "drafts")));
    }

    private static void openEditorWith(List<String> drafts) {
        run(() -> Screens.openEditor(TABLE, drafts));
        see("editor", () -> MC.screen instanceof CircuitScreen);
        pause(1);
    }

    private static void save(Design d) {
        run(() -> {
            call(MC.screen, "open", new Class[]{Design.class}, d.copy());
            call(MC.screen, "saveCurrentDraft", new Class[0]);
        });
    }

    private static void dirty() {
        ((EditorModel) get(MC.screen, "model")).mutateSelectedPart(p -> { });
        ((CircuitScreen) MC.screen).selectPartIndex(1);
        ((EditorModel) get(MC.screen, "model")).mutateSelectedPart(p -> p.label = "B");
    }

    private static void openLive() {
        click(BOARD, Direction.UP);
        see("live view opens", () -> MC.screen instanceof CircuitScreen && Boolean.TRUE.equals(get(MC.screen, "liveMode")) && !livePorts().isEmpty());
    }

    private static void runningBoardAgrees(Design lamp) {
        openLive();
        see("live view got the design", () -> ((EditorModel) get(MC.screen, "model")).design().parts.size() == lamp.parts.size());
        String was = ask("signal");
        run(() -> Net.usePart(BOARD, 0, 0, 1));
        seeAnswer("the switch changes the redstone of the server", "signal", was.equals("0") ? "15" : "0");
        see("panel of the client follows", () -> panelOf(BOARD) == (was.equals("0") ? 1 : 0));
        see("live values are those of the server", () -> livePorts().equals(serverPorts()));
        boardAgrees("while running", ask("board board"));
        run(() -> MC.screen.onClose());
    }

    private static String serverPorts;

    /** Asked before by {@link #see}, which cannot ask from inside the game's thread. */
    private static String serverPorts() {
        return serverPorts;
    }

    private static void boardAgrees(String when, String server) {
        see("board of client and server agree " + when, () -> {
            CircuitHostEntity h = host(BOARD);
            return h != null && h.circuit(0) != null && server.equals(h.circuit(0).id() + " " + h.status(0) + " " + HexFormat.of().formatHex(h.panel(0)));
        });
    }

    private static void draftComesBack(Design lamp) {
        openEditor();
        run(() -> call(MC.screen, "request", new Class[]{String.class, String.class}, "Shared", ""));
        see("saved design comes back from the table", () -> "Shared".equals(get(MC.screen, "ownDraft")));
        same("saved design is the same one", on(() -> ((EditorModel) get(MC.screen, "model")).design().hash()), lamp.hash());
        run(() -> MC.setScreen(null));
    }

    /** Whether the list of own chips still offers something this world cannot build. */
    private static void chipsAfterwards(String where) {
        String chips = on(NetClient::chips);
        note("own chips in " + where, chips);
        if (chips.equals("{}")) {
            return;
        }
        String id = chips.substring(1, chips.indexOf('='));
        run(() -> ClientDesigns.INSTANCE.design(id));
        pause(2);
        verdict("every chip offered in " + where + " can be used", on(() -> ClientDesigns.INSTANCE.design(id) != null));
        note("server knows it", ask("known " + id));
    }

    /** Spawn protection: the block does not open, so nothing else may change it either. */
    private static void guarded(Design d) {
        ask("tp 3.5 0.5");
        note("table near the spawn", ask("guarded"));
        see("guarded table arrives", () -> MC.level.getBlockEntity(GUARDED) != null);
        pause(1);
        run(() -> MC.gameMode.useItemOn(MC.player, InteractionHand.MAIN_HAND, new BlockHitResult(GUARDED.getCenter(), Direction.NORTH, GUARDED, false)));
        pause(2);
        same("a click on the protected table opens nothing", "" + on(() -> MC.screen == null), "true");
        run(() -> Net.saveDraft(GUARDED, "Intruder", 0, d, ClientDesigns.INSTANCE));
        pause(2);
        same("a message for the protected table changes nothing", ask("drafts guarded"), "empty");
        ask("stand 0 creative");
        see("back at the table", () -> MC.level.getBlockEntity(TABLE) != null);
        pause(1);
    }

    private static void dig(BlockPos pos) {
        run(() -> MC.gameMode.startDestroyBlock(pos, Direction.NORTH));
        for (int i = 0; i < 400 && !on(() -> MC.level.getBlockState(pos).isAir()); i++) {
            run(() -> MC.gameMode.continueDestroyBlock(pos, Direction.NORTH));
            sleep(50);
        }
        pause(1);
        same("block at " + pos.toShortString() + " is broken", "" + on(() -> MC.level.getBlockState(pos).isAir()), "true");
    }

    private static void click(BlockPos pos, Direction side) {
        run(() -> {
            MC.setScreen(null);
            MC.gameMode.useItemOn(MC.player, InteractionHand.MAIN_HAND, new BlockHitResult(pos.getCenter().relative(side, 0.45), side, pos, false));
        });
    }

    private static CircuitHostEntity host(BlockPos pos) {
        return MC.level.getBlockEntity(pos) instanceof CircuitHostEntity h ? h : null;
    }

    /** Value of the switch on the panel, which is the first part. */
    private static int panelOf(BlockPos pos) {
        return host(pos) == null || host(pos).panel(0).length == 0 ? -1 : host(pos).panel(0)[0];
    }

    private static String livePorts() {
        return HexFormat.of().formatHex((byte[]) get(MC.screen, "livePorts"));
    }

    private static String liveScreen() {
        StringBuilder out = new StringBuilder();
        ((Map<?, ?>) get(MC.screen, "liveScreens")).values().forEach(v -> out.append(HexFormat.of().formatHex((byte[]) v)));
        return out.toString();
    }

    private static String liveText() {
        return new String(HexFormat.of().parseHex(liveScreen()), java.nio.charset.StandardCharsets.ISO_8859_1);
    }

    private static String chips() {
        try {
            Field f = CircuitScreen.class.getDeclaredField("PLAYER_CHIPS");
            f.setAccessible(true);
            return f.get(null).toString();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void send(int kind, byte[] body) {
        run(() -> PacketDistributor.sendToServer(new Net.ToServer(kind, body)));
    }

    // connection

    private static void join() {
        for (int i = 0; i < 90; i++) {
            run(() -> ConnectScreen.startConnecting(new TitleScreen(), MC, ServerAddress.parseString("127.0.0.1:25599"),
                    new ServerData("net", "127.0.0.1:25599", ServerData.Type.OTHER), false, null));
            for (int k = 0; k < 40 && !on(() -> MC.player != null && MC.level != null && MC.screen == null); k++) {
                sleep(500);
                if (on(() -> MC.screen != null && MC.screen.getClass().getSimpleName().equals("DisconnectedScreen"))) {
                    note("not connected yet", on(() -> MC.screen.getNarrationMessage().getString()));
                    break;
                }
            }
            if (on(() -> MC.player != null)) {
                CreateCircuit.LOGGER.info("NET ok joined as {}", on(() -> MC.player.getScoreboardName()));
                pause(2);
                return;
            }
            run(() -> MC.setScreen(new TitleScreen()));
            pause(3);
        }
        throw new IllegalStateException("cannot join");
    }

    private static void leave() {
        run(() -> {
            MC.level.disconnect();
            MC.disconnect(new TitleScreen());
        });
        pause(2);
        CreateCircuit.LOGGER.info("NET ok left");
    }

    private static String ask(String words) {
        // the server kicks whoever sends ten commands at once and then more than one in a second
        long now = System.currentTimeMillis();
        sleep(Math.max(0, busyUntil - now - 6000));
        busyUntil = Math.max(busyUntil, now) + 1050;
        String id = "" + ++number;
        run(() -> MC.player.connection.sendCommand("nettest " + id + " " + words));
        for (int i = 0; i < 200; i++) {
            String a = ANSWERS.remove(id);
            if (a != null) {
                return a;
            }
            sleep(50);
        }
        throw new IllegalStateException("no answer to " + words);
    }

    private static void await(String mark) {
        for (int i = 0; i < 400; i++) {
            if (ask("marked " + mark).equals("true")) {
                return;
            }
            sleep(500);
        }
        throw new IllegalStateException("the other player never came to " + mark);
    }

    // tools

    private static void note(String what, Object value) {
        CreateCircuit.LOGGER.info("NET note {}: {}", what, value);
    }

    private static void verdict(String what, boolean ok) {
        if (ok) {
            CreateCircuit.LOGGER.info("NET ok {}", what);
        } else {
            wrong++;
            CreateCircuit.LOGGER.error("NET WRONG {}", what);
        }
    }

    private static void same(String what, String a, String b) {
        verdict(what + ": " + a + (a.equals(b) ? "" : " but should be " + b), a.equals(b));
    }

    private static void seeAnswer(String what, String question, String part) {
        String a = "";
        for (int i = 0; i < 20; i++) {
            a = ask(question);
            if (a.contains(part)) {
                break;
            }
            sleep(250);
        }
        verdict(what + ": " + a + (a.contains(part) ? "" : " but should have " + part), a.contains(part));
    }

    /** Waits up to ten seconds. */
    private static void see(String what, BooleanSupplier there) {
        boolean ok = false;
        for (int i = 0; i < 40 && !ok; i++) {
            if (what.contains("live")) {
                serverPorts = ask("board board").equals("none") ? "" : ask("ports");
            }
            ok = on(there::getAsBoolean);
            if (!ok) {
                sleep(250);
            }
        }
        verdict(what, ok);
    }

    private static <T> T on(Supplier<T> what) {
        return MC.submit(what).join();
    }

    private static void run(Runnable what) {
        MC.submit(what).join();
    }

    private static void pause(int seconds) {
        sleep(seconds * 1000L);
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Object get(Screen screen, String name) {
        for (Class<?> c = screen.getClass(); c != null; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f.get(screen);
            } catch (NoSuchFieldException e) {
                // in the class above
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
        throw new IllegalStateException("no field " + name + " in " + screen);
    }

    private static void set(Screen screen, String name, Object value) {
        try {
            Field f = screen.getClass().getDeclaredField(name);
            f.setAccessible(true);
            f.set(screen, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void call(Screen screen, String name, Class<?>[] types, Object... args) {
        try {
            Method m = screen.getClass().getDeclaredMethod(name, types);
            m.setAccessible(true);
            m.invoke(screen, args);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
