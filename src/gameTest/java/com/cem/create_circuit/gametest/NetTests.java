package com.cem.create_circuit.gametest;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.ColorCode;
import com.cem.create_circuit.logic.Compiler;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.Part;
import com.cem.create_circuit.logic.Parts;
import com.cem.create_circuit.logic.PartSpec;
import com.cem.create_circuit.net.Net;
import com.cem.create_circuit.world.BoardRunner;
import com.cem.create_circuit.world.CircuitHostEntity;
import com.cem.create_circuit.world.CircuitRef;
import com.cem.create_circuit.world.DesignLibrary;
import com.cem.create_circuit.world.RackBlock;
import com.cem.create_circuit.world.TableBlock;
import com.mojang.authlib.GameProfile;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.border.WorldBorder;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.handling.ServerPayloadContext;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;

import static com.cem.create_circuit.gametest.WorldTests.ROOM;
import static com.cem.create_circuit.gametest.WorldTests.board;
import static com.cem.create_circuit.gametest.WorldTests.check;
import static com.cem.create_circuit.gametest.WorldTests.eq;
import static com.cem.create_circuit.gametest.WorldTests.item;
import static com.cem.create_circuit.gametest.WorldTests.link;
import static com.cem.create_circuit.gametest.WorldTests.part;

/**
 * What a client may make the server do. The messages are written by hand here, as a changed client would, and go into
 * the same handler as real ones; the players are fake, with a connection that keeps what the server answers.
 * NetServer and NetClient do the rest with a real server and real clients.
 */
@GameTestHolder(CreateCircuit.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NetTests {

    private static final int UPLOAD = 0, LOAD = 1, DELETE = 2, DESIGN = 3, WATCH = 4, USE = 5, KEY = 6, MODULE = 7, FUSE_BOX = 8,
            RESISTOR = 9, TRANSFORMER = 10, READ_MODULE = 11, AIM = 12, DIAL = 13, DROP_CHIP = 14,
            GAUGE = 15, SPEAKER = 16, KINDS = 19;
    private static final int C_DRAFT = 1, C_DESIGN = 2, C_PORTS = 5, C_RESULT = 9;
    private static final BlockPos TABLE = new BlockPos(1, 2, 1), BOARD = new BlockPos(4, 3, 4);

    private NetTests() {
    }

    // players and messages

    private static final class Guest extends FakePlayer {
        final List<Net.ToClient> got = new ArrayList<>();

        Guest(GameTestHelper t, BlockPos at, GameType mode) {
            super(t.getLevel(), new GameProfile(UUID.randomUUID(), "guest"));
            connection = new ServerGamePacketListenerImpl(server, new Connection(PacketFlow.SERVERBOUND), this,
                    CommonListenerCookie.createInitial(getGameProfile(), false)) {
                @Override
                public void send(Packet<?> packet) {
                    if (packet instanceof ClientboundCustomPayloadPacket p && p.payload() instanceof Net.ToClient m) {
                        got.add(m);
                    }
                }

                @Override
                public void send(Packet<?> packet, PacketSendListener listener) {
                    send(packet);
                }
            };
            setPos(t.absolutePos(at).getCenter());
            setGameMode(mode);
        }

        /** Last word of the server about a save or print, or "". */
        String result() {
            String key = "";
            for (Net.ToClient m : got) {
                if (m.kind() == C_RESULT) {
                    FriendlyByteBuf b = new FriendlyByteBuf(Unpooled.wrappedBuffer(m.body()));
                    b.readBoolean();
                    key = b.readUtf();
                }
            }
            return key;
        }

        long count(int kind) {
            return got.stream().filter(m -> m.kind() == kind).count();
        }

        int papers() {
            return getInventory().countItem(Reg.PCB_DESIGN.get());
        }
    }

    private static Guest guest(GameTestHelper t) {
        return new Guest(t, new BlockPos(3, 2, 3), GameType.SURVIVAL);
    }

    private static byte[] body(Consumer<FriendlyByteBuf> writer) {
        FriendlyByteBuf b = new FriendlyByteBuf(Unpooled.buffer());
        writer.accept(b);
        byte[] out = new byte[b.readableBytes()];
        b.readBytes(out);
        return out;
    }

    /** Hands a message to the handler that the real connection calls. What it throws would reach the server. */
    private static void receive(Guest from, int kind, byte[] body) {
        try {
            var handler = Net.class.getDeclaredMethod("onServer", Net.ToServer.class, IPayloadContext.class);
            handler.setAccessible(true);
            Net.ToServer message = new Net.ToServer(kind, body);
            handler.invoke(null, message, new ServerPayloadContext(from.connection, message.type().id()));
        } catch (InvocationTargetException e) {
            throw new IllegalStateException("message " + kind + " reached the server's loop: " + e.getCause(), e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void send(Guest from, int kind, Consumer<FriendlyByteBuf> writer) {
        receive(from, kind, body(writer));
    }

    /** @param action 0 save, 1 print */
    private static byte[] upload(BlockPos table, int action, String name, byte[] design, List<byte[]> chips) {
        return upload(table, action, name, 0, design, chips);
    }

    private static byte[] upload(BlockPos table, int action, String name, int seen, byte[] design, List<byte[]> chips) {
        return body(b -> {
            b.writeByte(action);
            b.writeBlockPos(table);
            b.writeUtf(name);
            b.writeInt(seen);
            b.writeByteArray(design);
            b.writeVarInt(chips.size());
            chips.forEach(b::writeByteArray);
        });
    }

    private static void sendUpload(Guest from, byte[] all) {
        for (int at = 0; at < all.length; at += 30_000) {
            sendPiece(from, all, at, Math.min(all.length, at + 30_000));
        }
    }

    private static void sendPiece(Guest from, byte[] all, int at, int to) {
        send(from, UPLOAD, b -> b.writeBoolean(at == 0).writeBoolean(to == all.length).writeBytes(all, at, to - at));
    }

    private static void save(Guest from, BlockPos table, String name, Design d) {
        sendUpload(from, upload(table, 0, name, d.toBytes(), List.of()));
    }

    private static TableBlock.Entity table(GameTestHelper t) {
        t.setBlock(TABLE, Reg.TABLE.get());
        return t.getBlockEntity(TABLE);
    }

    /** A drawing that differs from others by its color. */
    private static Design lamp(int color) {
        return link(part("switch"), "Y", part("led", color), "A");
    }

    // settings of a card in a board

    private static String tune(Guest from, GameTestHelper t, BlockPos board, int slot, String id, Design wanted) {
        sendUpload(from, upload(t.absolutePos(board), 3, id, slot, wanted.toBytes(), List.of()));
        return from.result();
    }

    @GameTest(template = ROOM)
    public static void settingsOfACardChangeInPlace(GameTestHelper t) {
        Guest p = guest(t);
        Part link = part("link_out");
        link.text = "minecraft:lever|";
        CircuitHostEntity board = board(t, BOARD, Direction.NORTH, link(part("const1", 1), "Y", link, "A"));
        CircuitRef old = board.circuit(0);
        DesignLibrary lib = DesignLibrary.get(t.getLevel().getServer());
        Design wanted = lib.design(old.id()).copy();
        eq(t, "tuned", tune(p, t, BOARD, 0, old.id(), wanted), "the same again");
        eq(t, old.id(), board.circuit(0).id(), "nothing changed");
        wanted.parts.get(0).param = 0;
        wanted.parts.get(1).text = "minecraft:clock|minecraft:lantern";
        wanted.parts.get(1).label = "other";
        eq(t, "tuned", tune(p, t, BOARD, 0, old.id(), wanted), "answer");
        CircuitRef now = board.circuit(0);
        check(t, !now.id().equals(old.id()) && now.name().equals(old.name()) && now.cost() == old.cost(), "the card keeps its name and price");
        check(t, board.ready(0), "the card is still soldered");
        Design d = lib.design(now.id());
        eq(t, "minecraft:clock|minecraft:lantern", d.parts.get(1).text, "frequency");
        eq(t, 0, d.parts.get(0).param, "constant");
        eq(t, "", d.parts.get(1).label, "names are printed on the board");
        eq(t, "minecraft:lever|", lib.design(old.id()).parts.get(1).text, "other cards of the old design");

        eq(t, "tune_gone", tune(p, t, BOARD, 0, old.id(), wanted), "a design that is no longer there");
        eq(t, "tune_gone", tune(p, t, BOARD, 7, now.id(), wanted), "no such slot");
        eq(t, "tune_gone", tune(p, t, BOARD, 0, now.id(), lamp(1)), "another board");
        p.setGameMode(GameType.ADVENTURE);
        Design more = d.copy();
        more.parts.get(0).param = 1;
        eq(t, "tune_not_allowed", tune(p, t, BOARD, 0, now.id(), more), "adventure mode");
        p.setGameMode(GameType.SURVIVAL);
        p.setPos(t.absolutePos(BOARD).getCenter().add(40, 0, 0));
        eq(t, "tune_gone", tune(p, t, BOARD, 0, now.id(), more), "far away");
        eq(t, now.id(), board.circuit(0).id(), "refused changes");
        t.succeed();
    }

    @GameTest(template = ROOM)
    public static void aRackCardChangesAlone(GameTestHelper t) {
        Guest p = guest(t);
        t.setBlock(BOARD, Reg.RACK.get());
        CircuitHostEntity rack = t.getBlockEntity(BOARD);
        Design d = link(part("const1", 1), "Y", part("bus_out", 2), "A");
        rack.setCard(1, item(t, d));
        rack.setCard(5, item(t, d));
        String id = rack.circuit(1).id();
        Design wanted = d.copy();
        wanted.parts.get(1).param = 9;
        eq(t, "tuned", tune(p, t, BOARD, 5, id, wanted), "answer");
        eq(t, id, rack.circuit(1).id(), "the other card");
        eq(t, 9, DesignLibrary.get(t.getLevel().getServer()).design(rack.circuit(5).id()).parts.get(1).param, "channel");
        t.succeed();
    }

    /** Sneaking at a Screen opens the program of the board, also when only the Screen can be reached. */
    @GameTest(template = ROOM)
    public static void aScreenOpensTheProgram(GameTestHelper t) {
        Guest p = guest(t);
        CircuitHostEntity board = board(t, BOARD, Direction.UP, Examples.get("pong"));
        BlockPos screen = BOARD.west();
        t.setBlock(screen, Reg.SCREEN.get());
        board.energy().receiveEnergy(20_000, false);
        t.runAfterDelay(10, () -> {
            var center = t.absolutePos(screen).getCenter();
            double away = 0;
            while (p.canInteractWithBlock(t.absolutePos(BOARD), 10)) {
                p.setPos(center.add(-(away += 0.1), 0, 0));
            }
            Design d = DesignLibrary.get(t.getLevel().getServer()).design(board.circuit(0).id());
            Design wanted = d.copy();
            int mcu = -1;
            for (int i = 0; i < wanted.parts.size(); i++) {
                mcu = wanted.parts.get(i).type.equals("mcu") ? i : mcu;
            }
            wanted.parts.get(mcu).param = 77;
            eq(t, "tune_gone", tune(p, t, BOARD, 0, board.circuit(0).id(), wanted), "without the Screen");
            p.setShiftKeyDown(true);
            t.getBlockState(screen).useWithoutItem(t.getLevel(), p, new net.minecraft.world.phys.BlockHitResult(center, Direction.NORTH, t.absolutePos(screen), false));
            Net.ToClient open = p.got.stream().filter(m -> m.kind() == 3).findFirst().orElse(null);
            check(t, open != null, "no program opened");
            FriendlyByteBuf b = new FriendlyByteBuf(Unpooled.wrappedBuffer(open.body()));
            eq(t, t.absolutePos(BOARD), b.readBlockPos(), "board");
            b.readVarInt();
            CircuitRef.STREAM_CODEC.decode(b);
            eq(t, mcu, b.readVarInt() - 1, "processor");
            eq(t, "tuned", tune(p, t, BOARD, 0, board.circuit(0).id(), wanted), "through the Screen");
            t.setBlock(screen, Blocks.AIR);
            wanted.parts.get(mcu).param = 78;
            eq(t, "tune_gone", tune(p, t, BOARD, 0, board.circuit(0).id(), wanted), "the Screen is gone");
            t.succeed();
        });
    }

    // reach

    /** A message and what shows whether it did something. */
    private record Act(int kind, byte[] body, Supplier<String> state) {
    }

    private static String tag(GameTestHelper t, BlockPos pos) {
        BlockEntity be = t.getBlockEntity(pos);
        return be.saveWithFullMetadata(t.getLevel().registryAccess()).toString();
    }

    /** One of everything that listens to messages, and for each message the smallest thing it changes. */
    private static List<Act> acts(GameTestHelper t, Guest p) {
        TableBlock.Entity table = table(t);
        table.save("old", lamp(1));
        BlockPos module = new BlockPos(6, 2, 1), fuses = new BlockPos(6, 2, 3), resistor = new BlockPos(6, 2, 5),
                transformer = new BlockPos(1, 2, 5), dial = new BlockPos(1, 2, 7), gauge = new BlockPos(6, 2, 7), speaker = new BlockPos(3, 2, 7), keys = new BlockPos(4, 2, 6), typed = new BlockPos(5, 2, 6);
        t.setBlock(module, Reg.MODULE.get());
        t.setBlock(fuses, Reg.FUSE_BOX.get());
        t.setBlock(resistor, Reg.RESISTOR.get());
        t.setBlock(transformer, Reg.TRANSFORMER.get());
        t.setBlock(dial, Reg.RHEOSTAT.get());
        t.setBlock(keys, Reg.KEYBOARD.get());
        t.setBlock(gauge, Reg.DASHBOARD_GAUGE.get());
        t.setBlock(speaker, Reg.SPEAKER.get());
        CircuitHostEntity board = board(t, BOARD, Direction.NORTH, lamp(1));
        CircuitHostEntity typewriter = board(t, typed, Direction.UP, Examples.get("typewriter"));
        for (CircuitHostEntity h : List.of(board, typewriter)) {
            h.energy().receiveEnergy(20_000, false);
            h.serverTick();
        }
        Supplier<String> answers = () -> "" + p.got.size();
        List<Act> out = new ArrayList<>();
        out.add(new Act(UPLOAD, body(b -> b.writeBoolean(true).writeBoolean(true)
                .writeBytes(upload(t.absolutePos(TABLE), 0, "new", lamp(2).toBytes(), List.of()))), () -> table.drafts().keySet().toString()));
        out.add(new Act(LOAD, body(b -> b.writeBlockPos(t.absolutePos(TABLE)).writeUtf("old")), answers));
        out.add(new Act(DELETE, body(b -> b.writeBlockPos(t.absolutePos(TABLE)).writeUtf("old")), () -> table.drafts().keySet().toString()));
        out.add(new Act(WATCH, body(b -> b.writeBlockPos(t.absolutePos(BOARD)).writeVarInt(0).writeBoolean(true)), () -> watchers(board).toString()));
        out.add(new Act(USE, body(b -> b.writeBlockPos(t.absolutePos(BOARD)).writeVarInt(0).writeVarInt(0).writeInt(1)),
                () -> "" + board.runner(0).sim().save()[0] + java.util.Arrays.hashCode(board.runner(0).sim().save())));
        out.add(new Act(KEY, body(b -> b.writeBlockPos(t.absolutePos(keys)).writeByte('A')), () -> "" + java.util.Arrays.hashCode(typewriter.runner(0).sim().save())));
        out.add(new Act(MODULE, body(b -> b.writeBlockPos(t.absolutePos(module)).writeVarInt(1).writeVarInt(5)), () -> tag(t, module)));
        out.add(new Act(READ_MODULE, body(b -> b.writeBlockPos(t.absolutePos(module))), answers));
        out.add(new Act(FUSE_BOX, body(b -> b.writeBlockPos(t.absolutePos(fuses)).writeVarInt(33).writeVarInt(7)), () -> tag(t, fuses)));
        out.add(new Act(RESISTOR, body(b -> b.writeBlockPos(t.absolutePos(resistor)).writeVarInt(new ColorCode(2, 2, 3).pack())), () -> tag(t, resistor)));
        out.add(new Act(TRANSFORMER, body(b -> b.writeBlockPos(t.absolutePos(transformer)).writeVarInt(9).writeVarInt(3)), () -> tag(t, transformer)));
        out.add(new Act(DIAL, body(b -> b.writeBlockPos(t.absolutePos(dial)).writeVarInt(3).writeVarInt(1)), () -> tag(t, dial)));
        out.add(new Act(GAUGE, body(b -> b.writeBlockPos(t.absolutePos(gauge)).writeVarInt(0).writeVarInt(1).writeVarInt(3).writeVarInt(80)), () -> tag(t, gauge)));
        out.add(new Act(SPEAKER, body(b -> b.writeBlockPos(t.absolutePos(speaker)).writeVarInt(5).writeVarInt(3).writeVarInt(4)), () -> tag(t, speaker)));
        return out;
    }

    private static Map<?, ?> watchers(CircuitHostEntity host) {
        try {
            var f = CircuitHostEntity.class.getDeclaredField("watchers");
            f.setAccessible(true);
            return (Map<?, ?>) f.get(host);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Names the kinds of messages that change something for this player. */
    private static List<Integer> works(GameTestHelper t, Guest p) {
        List<Integer> out = new ArrayList<>();
        for (Act a : acts(t, p)) {
            String before = a.state.get();
            receive(p, a.kind, a.body);
            if (!before.equals(a.state.get())) {
                out.add(a.kind);
            }
        }
        return out;
    }

    /** Every message that names a block works beside it and does nothing from far away. */
    @GameTest(template = ROOM)
    public static void messagesNeedReach(GameTestHelper t) {
        List<Integer> all = List.of(UPLOAD, LOAD, DELETE, WATCH, USE, KEY, MODULE, READ_MODULE, FUSE_BOX, RESISTOR, TRANSFORMER, DIAL, GAUGE, SPEAKER);
        eq(t, all, works(t, guest(t)), "messages that work beside the blocks");
        Guest far = new Guest(t, new BlockPos(3, 30, 3), GameType.SURVIVAL);
        eq(t, List.of(), works(t, far).stream().filter(k -> k != UPLOAD).toList(), "messages that work from 25 blocks away");
        eq(t, "too_far", far.result(), "answer to a save from far away");
        t.succeed();
    }

    /** The far corner of the world is not loaded by a message either. */
    @GameTest(template = ROOM)
    public static void messagesLoadNoChunks(GameTestHelper t) {
        Guest p = guest(t);
        BlockPos away = t.absolutePos(BOARD).offset(5000, 0, 5000);
        for (int kind = 0; kind < KINDS; kind++) {
            if (kind != UPLOAD && kind != AIM && kind != DESIGN && kind != DROP_CHIP) {
                send(p, kind, b -> b.writeBlockPos(away).writeVarInt(0).writeVarInt(0).writeInt(1));
            }
        }
        sendUpload(p, upload(away, 0, "x", lamp(1).toBytes(), List.of()));
        check(t, !t.getLevel().isLoaded(away), "a message loaded a chunk");
        t.succeed();
    }

    @GameTest(template = ROOM)
    public static void messagesNeedTheRightBlock(GameTestHelper t) {
        Guest p = guest(t);
        for (Act a : acts(t, p)) {
            FriendlyByteBuf b = new FriendlyByteBuf(Unpooled.wrappedBuffer(a.body));
            BlockPos at = a.kind == UPLOAD ? t.absolutePos(TABLE) : b.readBlockPos();
            for (var block : List.of(Blocks.CHEST, Blocks.AIR, Blocks.STONE)) {
                t.getLevel().setBlockAndUpdate(at, block.defaultBlockState());
                int before = p.got.size();
                receive(p, a.kind, a.body);
                check(t, a.kind == UPLOAD || p.got.size() == before, "kind " + a.kind + " answered for " + block);
            }
            eq(t, a.kind == UPLOAD ? "too_far" : p.result(), p.result(), "answer without a table");
        }
        t.succeed();
    }

    /** A spectator cannot pull a lever; here the messages ask nobody. */
    @GameTest(template = ROOM)
    public static void spectatorsChangeNothing(GameTestHelper t) {
        Guest p = new Guest(t, new BlockPos(3, 2, 3), GameType.SPECTATOR);
        check(t, p.isSpectator(), "the guest is a spectator");
        eq(t, List.of(), works(t, p).stream().filter(k -> k != LOAD && k != WATCH && k != READ_MODULE).toList(), "messages by which a spectator changes the world");
        t.succeed();
    }

    /** Like a repeater, whose delay cannot be set in adventure mode. */
    @GameTest(template = ROOM)
    public static void adventurersSetNothing(GameTestHelper t) {
        Guest p = new Guest(t, new BlockPos(3, 2, 3), GameType.ADVENTURE);
        check(t, !p.mayBuild(), "the guest may not build");
        eq(t, List.of(), works(t, p).stream().filter(List.of(UPLOAD, DELETE, MODULE, FUSE_BOX, RESISTOR, TRANSFORMER, DIAL, GAUGE, SPEAKER)::contains).toList(),
                "messages by which somebody in adventure mode changes settings");
        t.succeed();
    }

    /** Where the server lets nobody touch blocks (spawn protection, world border) messages must not either. */
    @GameTest(template = ROOM)
    public static void protectedPlacesStayUntouched(GameTestHelper t) {
        Guest p = guest(t);
        WorldBorder border = t.getLevel().getWorldBorder();
        double size = border.getSize(), x = border.getCenterX(), z = border.getCenterZ();
        List<Integer> done;
        boolean closed;
        try {
            border.setCenter(t.absolutePos(BOARD).getX() + 1000, t.absolutePos(BOARD).getZ());
            border.setSize(10);
            closed = !t.getLevel().mayInteract(p, t.absolutePos(TABLE));
            done = works(t, p);
        } finally {
            border.setCenter(x, z);
            border.setSize(size);
        }
        check(t, closed, "the server says that nobody may touch the table");
        eq(t, List.of(), done.stream().filter(k -> k != LOAD && k != WATCH && k != READ_MODULE).toList(), "messages that change it all the same");
        t.succeed();
    }

    // damaged and hostile messages

    /** Nothing a client sends may leave the handler as an exception; that would stop the server or the player. */
    @GameTest(template = ROOM, timeoutTicks = 200)
    public static void garbageStaysInTheHandler(GameTestHelper t) {
        Guest p = guest(t);
        List<Act> acts = acts(t, p);
        Random random = new Random(7);
        for (int round = 0; round < 40; round++) {
            for (int kind = -1; kind <= KINDS; kind++) {
                byte[] junk = new byte[random.nextInt(60)];
                random.nextBytes(junk);
                receive(p, kind, junk);
            }
            for (Act a : acts) {
                byte[] bent = java.util.Arrays.copyOf(a.body, random.nextInt(a.body.length + 1));
                for (int i = 0; i < 1 + random.nextInt(3) && bent.length > 8; i++) {
                    bent[8 + random.nextInt(bent.length - 8)] = (byte) random.nextInt(); // the place stays right
                }
                receive(p, a.kind, bent);
            }
        }
        for (int[] v : new int[][]{{Integer.MIN_VALUE, Integer.MAX_VALUE}, {-1, -1}, {Integer.MAX_VALUE, Integer.MIN_VALUE}}) {
            for (Act a : acts) {
                if (a.kind != UPLOAD && a.kind != LOAD && a.kind != DELETE) {
                    BlockPos at = new FriendlyByteBuf(Unpooled.wrappedBuffer(a.body)).readBlockPos();
                    send(p, a.kind, b -> b.writeBlockPos(at).writeVarInt(v[0]).writeVarInt(v[1]).writeInt(v[0]));
                    send(p, a.kind, b -> b.writeBlockPos(at).writeVarInt(0).writeVarInt(v[0]).writeInt(v[1]));
                }
            }
        }
        // the blocks have to live on with what was set
        t.runAtTickTime(20, t::succeed);
    }

    /** The connection itself refuses a body of more than 32000 bytes, before anything is stored. */
    @GameTest(template = ROOM)
    @SuppressWarnings("unchecked")
    public static void bodyIsBounded(GameTestHelper t) throws ReflectiveOperationException {
        var f = Net.ToServer.class.getDeclaredField("CODEC");
        f.setAccessible(true);
        StreamCodec<ByteBuf, Net.ToServer> codec = (StreamCodec<ByteBuf, Net.ToServer>) f.get(null);
        for (int size : new int[]{32_000, 32_001, 5_000_000, Integer.MAX_VALUE, -1}) {
            FriendlyByteBuf b = new FriendlyByteBuf(Unpooled.buffer());
            b.writeVarInt(UPLOAD).writeVarInt(size).writeBytes(new byte[Math.clamp(size, 0, 40_000)]);
            boolean read = true;
            try {
                codec.decode(b);
            } catch (RuntimeException e) {
                read = false;
            }
            eq(t, size == 32_000, read, "a body of " + size + " bytes is read");
        }
        t.succeed();
    }

    @GameTest(template = ROOM)
    public static void uploadsAreBounded(GameTestHelper t) {
        TableBlock.Entity table = table(t);
        BlockPos at = t.absolutePos(TABLE);
        Guest p = guest(t);
        save(p, at, "good", lamp(1));
        eq(t, "saved", p.result(), "answer");
        // a piece without a beginning
        send(p, UPLOAD, b -> b.writeBoolean(false).writeBoolean(true).writeBytes(upload(at, 0, "late", lamp(1).toBytes(), List.of())));
        // more than two megabytes: thrown away as a whole, also the end that comes after it
        sendUpload(p, java.util.Arrays.copyOf(upload(at, 0, "large", lamp(1).toBytes(), List.of()), 2_200_000));
        // too many chips, a chip list longer than the message, a design that is none
        List<byte[]> chips = new ArrayList<>();
        for (int i = 0; i < 257; i++) {
            chips.add(lamp(1).toBytes());
        }
        sendUpload(p, upload(at, 0, "chips", lamp(1).toBytes(), chips));
        sendUpload(p, body(b -> b.writeByte(0).writeBlockPos(at).writeUtf("short").writeByteArray(lamp(1).toBytes()).writeVarInt(200)));
        sendUpload(p, upload(at, 0, "none", new byte[]{1, 2, 3}, List.of()));
        sendUpload(p, upload(at, 0, "n".repeat(65), lamp(1).toBytes(), List.of()));
        eq(t, List.of("good"), List.copyOf(table.drafts().keySet()), "drawings on the table");
        // and the next good one works again
        save(p, at, "  ", lamp(2));
        eq(t, List.of("good", "Design"), List.copyOf(table.drafts().keySet()), "drawings on the table");
        t.succeed();
    }

    /** Eight megabytes in a minute are enough for anybody. */
    @GameTest(template = ROOM)
    public static void uploadsAreCounted(GameTestHelper t) {
        table(t);
        Guest p = guest(t);
        byte[] big = java.util.Arrays.copyOf(upload(t.absolutePos(TABLE), 0, "big", lamp(1).toBytes(), List.of()), 2_000_000);
        for (int i = 0; i < 4; i++) {
            sendUpload(p, big);
        }
        eq(t, "saved", p.result(), "answer to the first eight megabytes");
        sendUpload(p, big);
        eq(t, "too_fast", p.result(), "answer to the ninth");
        // the other player has a count of his own
        Guest q = guest(t);
        save(q, t.absolutePos(TABLE), "other", lamp(1));
        eq(t, "saved", q.result(), "answer to somebody else");
        t.succeed();
    }

    @GameTest(template = ROOM)
    public static void tableIsBounded(GameTestHelper t) {
        TableBlock.Entity table = table(t);
        Guest p = guest(t);
        for (int i = 0; i < 60; i++) {
            save(p, t.absolutePos(TABLE), "d" + i, lamp(1));
        }
        eq(t, TableBlock.Entity.MAX_DRAFTS, table.drafts().size(), "drawings on a full table");
        eq(t, "table_full", p.result(), "answer");
        int seen = TableBlock.Entity.mark(table.drafts().get("d3"));
        sendUpload(p, upload(t.absolutePos(TABLE), 0, "d3", seen, lamp(2).toBytes(), List.of()));
        eq(t, "saved", p.result(), "answer to a drawing that is already there");
        t.succeed();
    }

    /** The library is saved with the world and never gets smaller, so it should only take what is used. */
    @GameTest(template = ROOM)
    public static void refusedUploadsLeaveNothing(GameTestHelper t) {
        TableBlock.Entity table = table(t);
        for (int i = 0; i < TableBlock.Entity.MAX_DRAFTS; i++) {
            table.save("d" + i, lamp(1));
        }
        Design chip = lamp(1);
        chip.name = "refused " + UUID.randomUUID().toString().substring(0, 12); // the library outlives a test run
        check(t, DesignLibrary.get(t.getLevel().getServer()).bytes(chip.hash()) == null, "the chip is new");
        Guest p = guest(t);
        sendUpload(p, upload(t.absolutePos(TABLE), 0, "one more", lamp(1).toBytes(), List.of(chip.toBytes())));
        eq(t, "table_full", p.result(), "answer");
        check(t, DesignLibrary.get(t.getLevel().getServer()).bytes(chip.hash()) == null, "The chip of a refused drawing stays in the world for ever");
        // and a chip that the drawing does not contain is not kept either
        DesignLibrary lib = DesignLibrary.get(t.getLevel().getServer());
        table.delete("d0");
        Design with = many(chip.hash(), 1), other = lamp(1);
        other.name = "unused " + UUID.randomUUID().toString().substring(0, 12);
        sendUpload(p, upload(t.absolutePos(TABLE), 0, "one more", with.toBytes(), List.of(chip.toBytes(), other.toBytes())));
        eq(t, "saved", p.result(), "answer with room on the table");
        check(t, lib.bytes(chip.hash()) != null, "The chip of the drawing is missing");
        check(t, lib.bytes(other.hash()) == null, "A chip that nothing uses stays in the world for ever");
        // the library has an end
        Design big = new Design(2);
        java.util.Random random = new java.util.Random(1);
        for (int i = 0; i < 100; i++) {
            Part p1 = new Part("rom", 0, 0);
            random.nextBytes(p1.data = new byte[Design.MAX_DATA]);
            big.parts.add(p1);
        }
        check(t, lib.room(List.of(big), null), "One large chip should fit");
        check(t, !lib.room(java.util.Collections.nCopies(1300, big), null), "1000 MB should not fit");
        check(t, lib.room(List.of(chip), null), "What is known needs no room");
        t.succeed();
    }

    private static byte[] deflated(byte[] raw) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (DeflaterOutputStream d = new DeflaterOutputStream(out, new Deflater(9))) {
            d.write(raw);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return out.toByteArray();
    }

    private static byte[] raw(Design d) {
        try (InflaterInputStream in = new InflaterInputStream(new ByteArrayInputStream(d.toBytes()))) {
            return in.readAllBytes();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Examples with random bytes and numbers in them. What the reader accepts has to run on a board: an exception there
     * would stop the server, and again each time the world is loaded.
     */
    @GameTest(template = ROOM, timeoutTicks = 400)
    public static void hostileDesignsRunSafely(GameTestHelper t) {
        CircuitHostEntity host = board(t, BOARD, Direction.NORTH, lamp(1));
        Random random = new Random(11);
        int[] odd = {Integer.MIN_VALUE, -1_000_000, -65, -1, 0, 1, 255, 256, 4096, 1_000_000, Integer.MAX_VALUE};
        int[] ran = {0};
        List<Design> hostile = new ArrayList<>();
        for (PartSpec spec : Parts.all()) {
            for (int v : odd) {
                Design d = new Design(0);
                d.parts.add(new Part(spec.id(), 31, 19).param(v).text("a|b:c d|\u0000").label("\uD800"));
                d.parts.add(new Part(spec.id(), 2, 2).param(v).text("minecraft:|:").label(""));
                d.parts.get(0).data = new byte[8192];
                random.nextBytes(d.parts.get(0).data);
                hostile.add(d);
            }
        }
        for (String id : Examples.ids()) {
            for (int k = 0; k < 4; k++) {
                Design d = Examples.get(id).copy();
                for (Part p : d.parts) {
                    if (random.nextInt(3) == 0) {
                        p.param = odd[random.nextInt(odd.length)];
                        p.rot = random.nextInt(4);
                        p.data = new byte[random.nextInt(300)];
                        random.nextBytes(p.data);
                    }
                }
                for (int i = 0; i < 40; i++) {
                    d.copper[random.nextInt(2)][random.nextInt(d.width * d.height)] = (byte) random.nextInt();
                }
                hostile.add(d);
                byte[] raw = raw(Examples.get(id));
                for (int i = 0; i < 3; i++) {
                    raw[raw.length - 1 - random.nextInt(Math.min(raw.length - 40, 400))] = (byte) random.nextInt();
                }
                try {
                    hostile.add(Design.fromBytes(deflated(raw)));
                } catch (IOException e) {
                    // refused, which is right
                }
            }
        }
        for (Design made : hostile) {
            Design d;
            try {
                d = Design.fromBytes(made.toBytes());
            } catch (IOException e) {
                continue;
            }
            String what = "a design with " + d.parts.stream().map(p -> p.type + " " + p.param).distinct().limit(6).toList();
            try {
                Net.printProblem(d, DesignLibrary.get(t.getLevel().getServer()));
                host.setCard(0, item(t, d));
                host.energy().receiveEnergy(20_000, false);
                host.serverTick();
                BoardRunner r = host.runner(0);
                if (r.sim() != null) {
                    ran[0]++;
                    for (int i = 0; i < 12; i++) {
                        r.use(random.nextInt(-3, d.parts.size() + 3), random.nextInt());
                        r.sim().type(random.nextInt(256));
                        r.sim().tick();
                    }
                    r.ports();
                    r.panel();
                    r.why();
                    tag(t, BOARD);
                    host.serverTick();
                }
            } catch (RuntimeException | StackOverflowError e) {
                throw new IllegalStateException(what + " stops the server: " + e, e);
            }
        }
        check(t, ran[0] > 400, "only " + ran[0] + " of " + hostile.size() + " designs ran");
        t.succeed();
    }

    @GameTest(template = ROOM)
    public static void hugeDesignsAreRefused(GameTestHelper t) {
        // 600 parts whose type is 65535 letters: 39 megabytes in a few kilobytes
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] head = raw(new Design(0));
        out.write(head, 0, head.length - 2);
        out.write(2);
        out.write(88);
        for (int i = 0; i < 600; i++) {
            out.write(255);
            out.write(255);
            out.writeBytes("a".repeat(65535).getBytes(StandardCharsets.US_ASCII));
        }
        byte[] bomb = deflated(out.toByteArray());
        check(t, bomb.length < 60_000, "the bomb is small: " + bomb.length);
        TableBlock.Entity table = table(t);
        Guest p = guest(t);
        long start = System.nanoTime();
        for (int i = 0; i < 20; i++) {
            sendUpload(p, upload(t.absolutePos(TABLE), 0, "bomb", bomb, List.of()));
        }
        long ms = (System.nanoTime() - start) / 1_000_000;
        check(t, table.drafts().isEmpty(), "the bomb was saved");
        check(t, ms < 1000, "20 bombs took " + ms + " ms");
        t.succeed();
    }

    /**
     * Chips in chips multiply. The Compiler stops at 24000 parts, but a chip it does not know is not counted, only
     * reported, once for every place where it is used.
     */
    @GameTest(template = ROOM, timeoutTicks = 1200)
    public static void nestedChipsCannotStallTheServer(GameTestHelper t) {
        table(t);
        Guest p = guest(t);
        Design inner = new Design(2);
        for (int i = 0; i < Design.MAX_PARTS; i++) {
            inner.parts.add(new Part("chip:0", i % 90, i % 60));
        }
        Design middle = many(inner.hash(), 38), outer = many(middle.hash(), Design.MAX_PARTS);
        outer.name = "outer";
        byte[] all = upload(t.absolutePos(TABLE), 1, "x", outer.toBytes(), List.of(inner.toBytes(), middle.toBytes()));
        long start = System.nanoTime();
        sendUpload(p, all);
        long ms = (System.nanoTime() - start) / 1_000_000;
        eq(t, "has_errors", p.result(), "answer to the print");
        // counted, because the time depends on the computer
        int issues = Compiler.compile(outer, DesignLibrary.get(t.getLevel().getServer())).issues.size();
        CreateCircuit.LOGGER.info("NET nested chips: {} bytes, {} ms, {} problems", all.length, ms, issues);
        check(t, issues <= Compiler.MAX_NODES, "One message of " + all.length + " bytes made " + issues + " problems and held the server for " + ms + " ms");
        t.succeed();
    }

    private static Design many(String chip, int count) {
        Design d = new Design(2);
        for (int i = 0; i < count; i++) {
            d.parts.add(new Part("chip:" + chip, i % 90, i % 60));
        }
        return d;
    }

    /** What is taken from a client must be readable again, or the drawing is gone. */
    @GameTest(template = ROOM)
    public static void acceptedDesignsStayReadable(GameTestHelper t) {
        TableBlock.Entity table = table(t);
        Design d = new Design(0);
        d.parts.add(new Part("mcu", 2, 2).text("x".repeat(20_000)));
        byte[] raw = raw(d);
        for (int i = 0; i < raw.length; i++) {
            raw[i] = raw[i] == 'x' ? (byte) 0xFF : raw[i];
        }
        Guest p = guest(t);
        sendUpload(p, upload(t.absolutePos(TABLE), 0, "odd", deflated(raw), List.of()));
        if (p.result().equals("saved")) {
            try {
                Design.fromBytes(table.drafts().get("odd"));
            } catch (IOException e) {
                t.fail("The table said \"saved\", but the drawing cannot be read: " + e.getMessage());
            }
        }
        t.succeed();
    }

    // two players

    /** Pieces of two uploads that arrive in turns belong to their senders, and leaving drops what is unfinished. */
    @GameTest(template = ROOM)
    public static void uploadsDoNotMix(GameTestHelper t) {
        TableBlock.Entity table = table(t);
        Guest a = guest(t), b = guest(t);
        byte[] ofA = upload(t.absolutePos(TABLE), 0, "A", lamp(1).toBytes(), List.of()), ofB = upload(t.absolutePos(TABLE), 0, "B", lamp(2).toBytes(), List.of());
        sendPiece(a, ofA, 0, 20);
        sendPiece(b, ofB, 0, 30);
        sendPiece(a, ofA, 20, ofA.length);
        sendPiece(b, ofB, 30, ofB.length);
        check(t, java.util.Arrays.equals(lamp(1).toBytes(), table.drafts().get("A")), "drawing of A");
        check(t, java.util.Arrays.equals(lamp(2).toBytes(), table.drafts().get("B")), "drawing of B");
        byte[] third = upload(t.absolutePos(TABLE), 0, "C", lamp(1).toBytes(), List.of());
        sendPiece(a, third, 0, 20);
        Net.left(a);
        sendPiece(a, third, 20, third.length);
        eq(t, 2, table.drafts().size(), "drawings after A left in the middle of the third");
        t.succeed();
    }

    /** Two people have the table open; the second to save does not know what the first one saved. */
    @GameTest(template = ROOM)
    public static void laterSaveDoesNotReplaceSilently(GameTestHelper t) {
        TableBlock.Entity table = table(t);
        Guest a = guest(t), b = guest(t);
        Net.openTable(a, table);
        Net.openTable(b, table);
        save(a, t.absolutePos(TABLE), "Door", lamp(1));
        save(b, t.absolutePos(TABLE), "Door", lamp(2));
        boolean kept = table.drafts().values().stream().anyMatch(d -> java.util.Arrays.equals(d, lamp(1).toBytes()));
        check(t, kept || !b.result().equals("saved"), "The drawing of A is gone and B was only told \"" + b.result() + "\"");
        eq(t, "saved_beside", b.result(), "answer to B");
        eq(t, 2, table.drafts().size(), "drawings on the table");
        // whoever has seen the newest one may replace it
        int seen = TableBlock.Entity.mark(table.drafts().get("Door"));
        sendUpload(a, upload(t.absolutePos(TABLE), 0, "Door", seen, lamp(3).toBytes(), List.of()));
        eq(t, "saved", a.result(), "answer to A");
        check(t, java.util.Arrays.equals(table.drafts().get("Door"), lamp(3).toBytes()), "A cannot save its own drawing again");
        eq(t, 2, table.drafts().size(), "drawings on the table");
        t.succeed();
    }

    /** The list of own chips stays on the server, one for each player, also over a restart. */
    @GameTest(template = ROOM)
    public static void ownChipsAreKept(GameTestHelper t) {
        table(t);
        Guest a = guest(t), b = guest(t);
        sendUpload(a, upload(t.absolutePos(TABLE), 2, "Lamp", lamp(1).toBytes(), List.of()));
        DesignLibrary lib = DesignLibrary.get(t.getLevel().getServer());
        eq(t, java.util.Map.of("Lamp", lamp(1).hash()), lib.chips(a.getUUID()), "chips of A");
        eq(t, java.util.Map.of(), lib.chips(b.getUUID()), "chips of B");
        var tag = lib.save(new net.minecraft.nbt.CompoundTag(), t.getLevel().registryAccess());
        eq(t, 1, tag.getCompound("chips").getList(a.getUUID().toString(), 10).size(), "chips in the file");
        send(a, 14, o -> o.writeUtf("Lamp"));
        eq(t, java.util.Map.of(), lib.chips(a.getUUID()), "chips of A at the end");
        t.succeed();
    }

    /** One breaks the table while the other still draws: one table drops, with each drawing once. */
    @GameTest(template = ROOM, timeoutTicks = 60)
    public static void brokenTableTakesNoSave(GameTestHelper t) {
        TableBlock.Entity table = table(t);
        Guest a = guest(t), b = guest(t);
        save(a, t.absolutePos(TABLE), "Door", lamp(1));
        byte[] late = upload(t.absolutePos(TABLE), 0, "Late", lamp(2).toBytes(), List.of());
        sendPiece(b, late, 0, 20);
        t.getLevel().destroyBlock(t.absolutePos(TABLE), true, a);
        sendPiece(b, late, 20, late.length);
        eq(t, "too_far", b.result(), "answer to B");
        List<ItemStack> tables = lying(t, Reg.TABLE_ITEM.get());
        eq(t, 1, tables.size(), "tables on the ground");
        eq(t, List.of("Door"), tables.get(0).getOrDefault(Reg.DRAWINGS.get(), List.<TableBlock.Kept>of()).stream().map(TableBlock.Kept::name).toList(), "drawings in it");
        eq(t, 1, table.drafts().size(), "drawings in the old table");
        t.succeed();
    }

    private static List<ItemStack> lying(GameTestHelper t, Item item) {
        return t.getEntities(EntityType.ITEM).stream().map(ItemEntity::getItem).filter(s -> s.is(item)).toList();
    }

    /** Both see the same values, and a board that is taken away under them is no trouble. */
    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void twoWatchOneBoard(GameTestHelper t) {
        CircuitHostEntity host = board(t, BOARD, Direction.NORTH, lamp(1));
        Guest a = guest(t), b = guest(t);
        // the board looks for its watchers among the players of the level
        t.getLevel().addFreshEntity(a);
        t.getLevel().addFreshEntity(b);
        t.getLevel().players().add(a);
        t.getLevel().players().add(b);
        for (Guest p : List.of(a, b)) {
            send(p, WATCH, o -> o.writeBlockPos(t.absolutePos(BOARD)).writeVarInt(0).writeBoolean(true));
        }
        Runnable away = () -> {
            for (Guest p : List.of(a, b)) {
                t.getLevel().players().remove(p);
                p.discard();
            }
        };
        t.runAtTickTime(6, () -> send(a, USE, o -> o.writeBlockPos(t.absolutePos(BOARD)).writeVarInt(0).writeVarInt(0).writeInt(1)));
        t.runAtTickTime(12, () -> {
            try {
                eq(t, 1, (int) host.panel(0)[0], "switch after A pressed it");
                check(t, a.count(C_PORTS) > 2, "A gets live values");
                eq(t, a.count(C_PORTS), b.count(C_PORTS), "messages with live values for A and B");
                check(t, java.util.Arrays.equals(a.got.getLast().body(), b.got.getLast().body()), "both get the same values");
                t.setBlock(BOARD, Blocks.AIR);
                send(b, USE, o -> o.writeBlockPos(t.absolutePos(BOARD)).writeVarInt(0).writeVarInt(0).writeInt(1));
                eq(t, 1, lying(t, Reg.DRILLED_PCB.get()).size(), "boards on the ground");
                a.got.clear();
                b.got.clear();
            } catch (RuntimeException e) {
                away.run();
                throw e;
            }
        });
        t.runAtTickTime(20, () -> {
            away.run();
            eq(t, 0L, a.count(C_PORTS) + b.count(C_PORTS), "live values of a board that is gone");
            t.succeed();
        });
    }

    // printing

    @GameTest(template = ROOM)
    public static void printingCostsPaper(GameTestHelper t) {
        table(t);
        BlockPos at = t.absolutePos(TABLE);
        Guest p = guest(t);
        byte[] print = upload(at, 1, "x", lamp(1).toBytes(), List.of());
        sendUpload(p, print);
        eq(t, "need_paper", p.result(), "answer without paper");
        eq(t, 0, p.papers(), "printed for nothing");
        p.getInventory().add(new ItemStack(Reg.TRANSFER_PAPER.get(), 2));
        for (int i = 0; i < 3; i++) {
            sendUpload(p, print);
        }
        eq(t, 2, p.papers(), "printed with two sheets");
        eq(t, 0, p.getInventory().countItem(Reg.TRANSFER_PAPER.get()), "sheets left");
        sendUpload(p, upload(at, 1, "x", new Design(0).toBytes(), List.of()));
        eq(t, "empty", p.result(), "answer to an empty drawing");
        // the numbers on the item come from the server's own count, not from the client
        CircuitRef ref = p.getInventory().items.stream().filter(s -> s.is(Reg.PCB_DESIGN.get())).findFirst().orElseThrow().get(Reg.CIRCUIT.get());
        eq(t, lamp(1).cost(Examples.SOURCE), ref.cost(), "cost on the paper");
        t.succeed();
    }

    /** The creative table skips every step, but not the check of the design. */
    @GameTest(template = ROOM)
    public static void creativeTableGivesFinishedBoards(GameTestHelper t) {
        t.setBlock(TABLE, Reg.CREATIVE_TABLE.get());
        BlockPos at = t.absolutePos(TABLE);
        Guest p = guest(t);
        sendUpload(p, upload(at, 1, "x", new Design(0).toBytes(), List.of()));
        eq(t, "empty", p.result(), "answer to an empty drawing");
        eq(t, 0, p.getInventory().countItem(Reg.DRILLED_PCB.get()), "boards from an empty drawing");
        sendUpload(p, upload(at, 1, "x", lamp(1).toBytes(), List.of()));
        eq(t, "made", p.result(), "answer without paper");
        eq(t, 0, p.papers(), "printed papers");
        ItemStack board = p.getInventory().items.stream().filter(s -> s.is(Reg.DRILLED_PCB.get())).findFirst().orElseThrow();
        eq(t, true, board.getOrDefault(Reg.SOLDERED.get(), false), "soldered");
        eq(t, lamp(1).cost(Examples.SOURCE), board.get(Reg.CIRCUIT.get()).cost(), "cost on the board");
        // it goes into a rack like any other board, and drawings stay on this table too
        t.setBlock(TABLE.above(2), Reg.RACK.get());
        RackBlock.Entity rack = (RackBlock.Entity) t.getBlockEntity(TABLE.above(2));
        rack.setCard(0, board);
        eq(t, true, rack.circuit(0) != null, "board in the rack");
        save(p, at, "Door", lamp(1));
        eq(t, 1, ((TableBlock.Entity) t.getBlockEntity(TABLE)).drafts().size(), "drawings on the table");
        t.succeed();
    }

    /** Designs are found by their content only, and nothing is said about others. */
    @GameTest(template = ROOM)
    public static void unknownDesignsAreAnsweredEmpty(GameTestHelper t) {
        Guest p = guest(t);
        for (String id : List.of("000000000000000000000000", "", "../level", "example:none")) {
            p.got.clear();
            send(p, DESIGN, b -> b.writeUtf(id));
            eq(t, 1L, p.count(C_DESIGN), "answers for \"" + id + "\"");
            FriendlyByteBuf b = new FriendlyByteBuf(Unpooled.wrappedBuffer(p.got.get(0).body()));
            eq(t, id, b.readUtf(), "asked for");
            eq(t, 0, b.readByteArray().length, "bytes");
        }
        t.succeed();
    }

    @GameTest(template = ROOM)
    public static void draftsComeBackAsSaved(GameTestHelper t) {
        table(t);
        Guest a = guest(t), b = guest(t);
        save(a, t.absolutePos(TABLE), "Door", lamp(1));
        send(b, LOAD, o -> o.writeBlockPos(t.absolutePos(TABLE)).writeUtf("Door"));
        eq(t, 1L, b.count(C_DRAFT), "answers");
        FriendlyByteBuf o = new FriendlyByteBuf(Unpooled.wrappedBuffer(b.got.getLast().body()));
        eq(t, t.absolutePos(TABLE), o.readBlockPos(), "table");
        eq(t, "Door", o.readUtf(), "name");
        check(t, java.util.Arrays.equals(lamp(1).toBytes(), o.readByteArray()), "content");
        t.succeed();
    }
}
