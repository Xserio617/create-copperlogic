package com.cem.create_circuit.net;

import com.cem.create_circuit.Config;
import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.Reg;
import com.cem.create_circuit.item.Fabrication;
import com.cem.create_circuit.logic.Compiler;
import com.cem.create_circuit.logic.ColorCode;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.DesignSource;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.Part;
import com.cem.create_circuit.logic.PartSpec;
import com.cem.create_circuit.logic.Parts;
import com.cem.create_circuit.logic.Sim;
import com.cem.create_circuit.world.Aim;
import com.cem.create_circuit.world.BoardRunner;
import com.cem.create_circuit.world.CircuitHostEntity;
import com.cem.create_circuit.world.CircuitRef;
import com.cem.create_circuit.world.DesignLibrary;
import com.cem.create_circuit.world.KeyboardBlock;
import com.cem.create_circuit.world.FuseBoxBlock;
import com.cem.create_circuit.world.ModuleBlock;
import com.cem.create_circuit.world.ResistorBlock;
import com.cem.create_circuit.world.ScreenBlock;
import com.cem.create_circuit.world.TableBlock;
import com.cem.create_circuit.world.TransformerBlock;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * All network traffic. Two payloads, each with a kind and a body; the methods here are the only
 * place that knows the layouts. Everything from a client is checked for reach and size.
 */
public final class Net {

    /** What the client does with messages. Set by client code only, so servers never load it. */
    public interface Client {
        void openTable(BlockPos pos, List<String> drafts);

        /** Answer to {@link #loadDraft}. */
        void draft(BlockPos pos, String name, byte[] design);

        /** Answer to {@link #requestDesign}; null when the server does not know the id. */
        void design(String id, byte[] design);

        void openBoard(BlockPos pos, int slot, CircuitRef ref);

        void panel(BlockPos pos, int slot, BoardRunner.Status status, byte[] values);

        /** What the goggles explain, see {@link BoardRunner#why()}. */
        void why(BlockPos pos, int slot, byte[] values);

        /** Live view: one byte per port in part order, and the memory of screen parts by part index. */
        void ports(BlockPos pos, int slot, BoardRunner.Status status, byte[] ports, Map<Integer, byte[]> screens);

        void screen(BlockPos pos, boolean pixels, byte[] content);

        void openKeyboard(BlockPos pos);

        void openModule(BlockPos pos, int mode, int channel, int value);

        void moduleValue(BlockPos pos, int value);

        void openFuseBox(BlockPos pos, int volts, int amps);

        void openResistor(BlockPos pos, ColorCode code);

        void openTransformer(BlockPos pos);

        /** Result of save or print; {@code key} ends a translation key "result.create_circuit.". */
        void result(boolean ok, String key);

        void openGuide();
    }

    public static Client client;

    private static final int CHUNK = 30_000;
    private static final int MAX_UPLOAD = 2 * 1024 * 1024;
    private static final int MAX_CHIPS = 256;
    private static final double REACH = 10;

    private static final int S_UPLOAD = 0, S_LOAD = 1, S_DELETE = 2, S_DESIGN = 3, S_WATCH = 4, S_USE = 5, S_KEY = 6, S_MODULE = 7, S_FUSE_BOX = 8,
            S_RESISTOR = 9, S_TRANSFORMER = 10, S_READ_MODULE = 11, S_AIM = 12;
    private static final int C_TABLE = 0, C_DRAFT = 1, C_DESIGN = 2, C_BOARD = 3, C_PANEL = 4, C_PORTS = 5, C_SCREEN = 6,
            C_KEYBOARD = 7, C_MODULE = 8, C_RESULT = 9, C_WHY = 10, C_MODULE_VALUE = 11;
    private static final int UP_SAVE = 0, UP_PRINT = 1;

    private Net() {
    }

    // payloads

    public record ToServer(int kind, byte[] body) implements CustomPacketPayload {
        static final Type<ToServer> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, "to_server"));
        static final StreamCodec<ByteBuf, ToServer> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, ToServer::kind,
                ByteBufCodecs.byteArray(32_000), ToServer::body, ToServer::new);

        @Override
        public Type<ToServer> type() {
            return TYPE;
        }
    }

    public record ToClient(int kind, byte[] body) implements CustomPacketPayload {
        static final Type<ToClient> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, "to_client"));
        static final StreamCodec<ByteBuf, ToClient> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, ToClient::kind,
                ByteBufCodecs.byteArray(1_000_000), ToClient::body, ToClient::new);

        @Override
        public Type<ToClient> type() {
            return TYPE;
        }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("9")
                .playToServer(ToServer.TYPE, ToServer.CODEC, Net::onServer)
                .playToClient(ToClient.TYPE, ToClient.CODEC, Net::onClient);
    }

    private static byte[] body(Consumer<FriendlyByteBuf> writer) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        writer.accept(buf);
        byte[] out = new byte[buf.readableBytes()];
        buf.readBytes(out);
        buf.release();
        return out;
    }

    private static void up(int kind, Consumer<FriendlyByteBuf> writer) {
        PacketDistributor.sendToServer(new ToServer(kind, body(writer)));
    }

    private static void down(ServerPlayer player, int kind, Consumer<FriendlyByteBuf> writer) {
        PacketDistributor.sendToPlayer(player, new ToClient(kind, body(writer)));
    }

    private static void around(BlockEntity be, int kind, Consumer<FriendlyByteBuf> writer) {
        if (be.getLevel() instanceof ServerLevel level) {
            PacketDistributor.sendToPlayersTrackingChunk(level, new ChunkPos(be.getBlockPos()),
                    new ToClient(kind, body(writer)));
        }
    }

    // client to server

    /** Stores the design on the table under a name. {@code source} supplies the chips it contains. */
    public static void saveDraft(BlockPos table, String name, Design design, DesignSource source) {
        upload(UP_SAVE, table, name, design, source);
    }

    /** Prints the design on transfer paper. */
    public static void print(BlockPos table, Design design, DesignSource source) {
        upload(UP_PRINT, table, design.name, design, source);
    }

    private static void upload(int action, BlockPos table, String name, Design design, DesignSource source) {
        List<String> chips = DesignLibrary.dependencies(design, source);
        byte[] all = body(b -> {
            b.writeByte(action);
            b.writeBlockPos(table);
            b.writeUtf(name, 64);
            b.writeByteArray(design.toBytes());
            List<byte[]> data = new ArrayList<>();
            for (String id : chips) {
                Design d = source.design(id);
                if (d != null) {
                    data.add(d.toBytes());
                }
            }
            b.writeVarInt(data.size());
            data.forEach(b::writeByteArray);
        });
        for (int at = 0; at < all.length; at += CHUNK) {
            int from = at;
            int to = Math.min(all.length, at + CHUNK);
            up(S_UPLOAD, b -> {
                b.writeBoolean(from == 0);
                b.writeBoolean(to == all.length);
                b.writeBytes(all, from, to - from);
            });
        }
    }

    public static void loadDraft(BlockPos table, String name) {
        up(S_LOAD, b -> b.writeBlockPos(table).writeUtf(name, 64));
    }

    public static void deleteDraft(BlockPos table, String name) {
        up(S_DELETE, b -> b.writeBlockPos(table).writeUtf(name, 64));
    }

    public static void requestDesign(String id) {
        up(S_DESIGN, b -> b.writeUtf(id, 64));
    }

    public static void watch(BlockPos pos, int slot, boolean on) {
        up(S_WATCH, b -> b.writeBlockPos(pos).writeVarInt(slot).writeBoolean(on));
    }

    /** Ctrl was pressed or let go; it counts when a block is placed. */
    public static void aim(boolean held) {
        up(S_AIM, b -> b.writeBoolean(held));
    }

    public static void usePart(BlockPos pos, int slot, int part, int amount) {
        up(S_USE, b -> b.writeBlockPos(pos).writeVarInt(slot).writeVarInt(part).writeInt(amount));
    }

    /** ASCII code; 8 is backspace, 10 enter. */
    public static void key(BlockPos keyboard, int code) {
        up(S_KEY, b -> b.writeBlockPos(keyboard).writeByte(code));
    }

    public static void configureModule(BlockPos pos, int mode, int channel) {
        up(S_MODULE, b -> b.writeBlockPos(pos).writeVarInt(mode).writeVarInt(channel));
    }

    /** Asks for the value the module works with now. */
    public static void readModule(BlockPos pos) {
        up(S_READ_MODULE, b -> b.writeBlockPos(pos));
    }

    /** Limits at which it opens; 0 for none. */
    public static void setFuseBox(BlockPos pos, int volts, int amps) {
        up(S_FUSE_BOX, b -> b.writeBlockPos(pos).writeVarInt(volts).writeVarInt(amps));
    }

    public static void setResistor(BlockPos pos, ColorCode code) {
        up(S_RESISTOR, b -> b.writeBlockPos(pos).writeVarInt(code.pack()));
    }

    public static void setTransformer(BlockPos pos, int highTurns, int lowTurns) {
        up(S_TRANSFORMER, b -> b.writeBlockPos(pos).writeVarInt(highTurns).writeVarInt(lowTurns));
    }

    private static final Map<UUID, ByteArrayOutputStream> UPLOADS = new HashMap<>();
    /** Designs created per player in the current minute; stops a client from flooding the world save. */
    private static final Map<UUID, long[]> QUOTA = new HashMap<>();
    private static final int BYTES_PER_MINUTE = 8 * 1024 * 1024;

    private static void onServer(ToServer message, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        FriendlyByteBuf b = new FriendlyByteBuf(Unpooled.wrappedBuffer(message.body()));
        try {
            handle(message.kind(), b, player);
        } catch (RuntimeException | IOException e) {
            UPLOADS.remove(player.getUUID());
            CreateCircuit.LOGGER.warn("Bad message {} from {}: {}", message.kind(), player.getScoreboardName(), e.toString());
        }
    }

    /** Drops an unfinished upload. The quota stays, or logging in again would reset it. */
    public static void left(ServerPlayer player) {
        UPLOADS.remove(player.getUUID());
        Aim.hold(player, false);
    }

    private static <T> T at(ServerPlayer player, BlockPos pos, Class<T> type) {
        return player.level().isLoaded(pos) && player.canInteractWithBlock(pos, REACH)
                && type.isInstance(player.level().getBlockEntity(pos)) ? type.cast(player.level().getBlockEntity(pos)) : null;
    }

    private static void handle(int kind, FriendlyByteBuf b, ServerPlayer player) throws IOException {
        switch (kind) {
            case S_UPLOAD -> {
                boolean first = b.readBoolean();
                boolean last = b.readBoolean();
                if (first) {
                    UPLOADS.put(player.getUUID(), new ByteArrayOutputStream());
                }
                ByteArrayOutputStream all = UPLOADS.get(player.getUUID());
                if (all == null) {
                    return;
                }
                if (all.size() + b.readableBytes() > MAX_UPLOAD) {
                    throw new IOException("upload too large");
                }
                b.readBytes(all, b.readableBytes());
                if (last) {
                    UPLOADS.remove(player.getUUID());
                    received(all.toByteArray(), player);
                }
            }
            case S_LOAD -> {
                BlockPos pos = b.readBlockPos();
                String name = b.readUtf(64);
                TableBlock.Entity table = at(player, pos, TableBlock.Entity.class);
                byte[] data = table == null ? null : table.drafts().get(name);
                if (data != null) {
                    down(player, C_DRAFT, o -> o.writeBlockPos(pos).writeUtf(name).writeByteArray(data));
                }
            }
            case S_DELETE -> {
                TableBlock.Entity table = at(player, b.readBlockPos(), TableBlock.Entity.class);
                if (table != null) {
                    table.delete(b.readUtf(64));
                }
            }
            case S_DESIGN -> {
                String id = b.readUtf(64);
                byte[] data = DesignLibrary.get(player.server).bytes(id);
                down(player, C_DESIGN, o -> o.writeUtf(id).writeByteArray(data == null ? new byte[0] : data));
            }
            case S_WATCH -> {
                CircuitHostEntity host = at(player, b.readBlockPos(), CircuitHostEntity.class);
                if (host != null) {
                    host.watch(player, b.readVarInt(), b.readBoolean());
                }
            }
            case S_AIM -> Aim.hold(player, b.readBoolean());
            case S_USE -> {
                CircuitHostEntity host = at(player, b.readBlockPos(), CircuitHostEntity.class);
                BoardRunner r = host == null ? null : host.runner(b.readVarInt());
                if (r != null) {
                    r.use(b.readVarInt(), b.readInt());
                }
            }
            case S_KEY -> {
                BlockPos pos = b.readBlockPos();
                if (player.level().isLoaded(pos) && player.canInteractWithBlock(pos, REACH)
                        && player.level().getBlockState(pos).getBlock() instanceof KeyboardBlock) {
                    KeyboardBlock.type(player.level(), pos, b.readUnsignedByte());
                }
            }
            case S_MODULE -> {
                ModuleBlock.Entity module = at(player, b.readBlockPos(), ModuleBlock.Entity.class);
                if (module != null) {
                    module.configure(b.readVarInt(), b.readVarInt());
                }
            }
            case S_READ_MODULE -> {
                ModuleBlock.Entity module = at(player, b.readBlockPos(), ModuleBlock.Entity.class);
                if (module != null) {
                    down(player, C_MODULE_VALUE, o -> o.writeBlockPos(module.getBlockPos()).writeVarInt(module.value()));
                }
            }
            case S_FUSE_BOX -> {
                FuseBoxBlock.Entity fuses = at(player, b.readBlockPos(), FuseBoxBlock.Entity.class);
                if (fuses != null) {
                    fuses.setLimits(b.readVarInt(), b.readVarInt());
                }
            }
            case S_RESISTOR -> {
                ResistorBlock.Entity resistor = at(player, b.readBlockPos(), ResistorBlock.Entity.class);
                if (resistor != null) {
                    resistor.setCode(ColorCode.unpack(b.readVarInt()));
                }
            }
            case S_TRANSFORMER -> {
                TransformerBlock.Entity transformer = at(player, b.readBlockPos(), TransformerBlock.Entity.class);
                if (transformer != null) {
                    transformer.setTurns(b.readVarInt(), b.readVarInt());
                }
            }
            default -> throw new IOException("unknown kind");
        }
    }

    private static void received(byte[] data, ServerPlayer player) throws IOException {
        long[] quota = QUOTA.computeIfAbsent(player.getUUID(), p -> new long[2]);
        long minute = player.server.getTickCount() / 1200;
        if (quota[0] != minute) {
            quota[0] = minute;
            quota[1] = 0;
        }
        quota[1] += data.length;
        if (quota[1] > BYTES_PER_MINUTE) {
            result(player, false, "too_fast");
            return;
        }
        FriendlyByteBuf b = new FriendlyByteBuf(Unpooled.wrappedBuffer(data));
        int action = b.readByte();
        BlockPos pos = b.readBlockPos();
        String name = b.readUtf(64).strip();
        Design design = Design.fromBytes(b.readByteArray(Design.MAX_BYTES));
        TableBlock.Entity table = at(player, pos, TableBlock.Entity.class);
        if (table == null) {
            result(player, false, "too_far");
            return;
        }
        DesignLibrary lib = DesignLibrary.get(player.server);
        int n = b.readVarInt();
        if (n > MAX_CHIPS) {
            throw new IOException("too many chips");
        }
        for (int i = 0; i < n; i++) {
            lib.add(Design.fromBytes(b.readByteArray(Design.MAX_BYTES)));
        }
        if (action == UP_SAVE) {
            boolean ok = table.save(name.isEmpty() ? "Design" : name, design);
            result(player, ok, ok ? "saved" : "table_full");
        } else if (action == UP_PRINT) {
            print(player, lib, design);
        }
    }

    private static void print(ServerPlayer player, DesignLibrary lib, Design design) {
        String problem = printProblem(design, lib);
        if (problem != null) {
            result(player, false, problem);
            return;
        }
        if (!player.hasInfiniteMaterials()) {
            int slot = player.getInventory().findSlotMatchingItem(new ItemStack(Reg.TRANSFER_PAPER.get()));
            if (slot < 0) {
                result(player, false, "need_paper");
                return;
            }
            player.getInventory().getItem(slot).shrink(1);
        }
        ItemStack paper = new ItemStack(Reg.PCB_DESIGN.get());
        paper.set(Reg.CIRCUIT.get(), CircuitRef.of(lib.add(design), design, lib));
        Fabrication.give(player, paper);
        result(player, true, "printed");
    }

    /** Null when the design may be printed. */
    public static String printProblem(Design design, DesignSource source) {
        if (design.parts.isEmpty()) {
            return "empty";
        }
        if (Compiler.compile(design, source).hasErrors()) {
            return "has_errors";
        }
        return Config.GATES_ONLY.get() && !gatesOnly(design, source, 0) ? "gates_only" : null;
    }

    private static boolean gatesOnly(Design design, DesignSource source, int depth) {
        for (Part p : design.parts) {
            if (p.isChip()) {
                Design inner = source.design(p.chipRef());
                if (p.chipRef().startsWith(Examples.PREFIX) || inner == null || depth > Compiler.MAX_DEPTH
                        || !gatesOnly(inner, source, depth + 1)) {
                    return false;
                }
                continue;
            }
            PartSpec spec = Parts.get(p.type);
            boolean allowed = switch (spec.category()) {
                case LOGIC, WIRING, PANEL, ANALOG, WORLD, TIME -> true;
                // screens and keyboards are devices, not logic
                case COMPUTER -> !p.type.equals("mcu");
                default -> false;
            };
            if (!allowed) {
                return false;
            }
        }
        return true;
    }

    // server to client

    public static void openTable(ServerPlayer player, TableBlock.Entity table) {
        List<String> names = new ArrayList<>(table.drafts().keySet());
        down(player, C_TABLE, b -> {
            b.writeBlockPos(table.getBlockPos());
            b.writeCollection(names, FriendlyByteBuf::writeUtf);
        });
    }

    public static void openBoard(ServerPlayer player, BlockPos pos, int slot, CircuitRef ref) {
        down(player, C_BOARD, b -> {
            b.writeBlockPos(pos).writeVarInt(slot);
            CircuitRef.STREAM_CODEC.encode(b, ref);
        });
    }

    public static void sendPanel(CircuitHostEntity host, int slot) {
        around(host, C_PANEL, b -> b.writeBlockPos(host.getBlockPos()).writeVarInt(slot)
                .writeEnum(host.status(slot)).writeByteArray(host.panel(slot)));
    }

    public static void sendWhy(CircuitHostEntity host, int slot) {
        around(host, C_WHY, b -> b.writeBlockPos(host.getBlockPos()).writeVarInt(slot).writeByteArray(host.why(slot)));
    }

    public static void sendPorts(ServerPlayer player, BoardRunner runner) {
        down(player, C_PORTS, b -> {
            b.writeBlockPos(runner.host().pos()).writeVarInt(runner.slot()).writeEnum(runner.status());
            b.writeByteArray(runner.ports());
            List<Sim.Cell> screens = runner.running() ? runner.screens() : List.of();
            List<Sim.Cell> own = screens.stream().filter(c -> c.top() >= 0 && runner.sim().cell(c.top()) == c).toList();
            b.writeVarInt(own.size());
            for (Sim.Cell c : own) {
                b.writeVarInt(c.top()).writeByteArray(c.memory());
            }
        });
    }

    public static void sendScreen(ScreenBlock.Entity screen) {
        around(screen, C_SCREEN, b -> b.writeBlockPos(screen.getBlockPos()).writeBoolean(screen.pixels())
                .writeBytes(body(o -> o.writeByteArray(screen.content()))));
    }

    public static void openKeyboard(ServerPlayer player, BlockPos pos) {
        down(player, C_KEYBOARD, b -> b.writeBlockPos(pos));
    }

    public static void openModule(ServerPlayer player, BlockPos pos, int mode, int channel, int value) {
        down(player, C_MODULE, b -> b.writeBlockPos(pos).writeVarInt(mode).writeVarInt(channel).writeVarInt(value));
    }

    private static void result(ServerPlayer player, boolean ok, String key) {
        down(player, C_RESULT, b -> b.writeBoolean(ok).writeBytes(utf(key)));
    }

    private static byte[] utf(String s) {
        return body(b -> b.writeUtf(s));
    }

    private static void onClient(ToClient message, IPayloadContext context) {
        FriendlyByteBuf b = new FriendlyByteBuf(Unpooled.wrappedBuffer(message.body()));
        switch (message.kind()) {
            case C_TABLE -> client.openTable(b.readBlockPos(), b.readList(FriendlyByteBuf::readUtf));
            case C_DRAFT -> client.draft(b.readBlockPos(), b.readUtf(), b.readByteArray());
            case C_DESIGN -> {
                String id = b.readUtf();
                byte[] data = b.readByteArray();
                client.design(id, data.length == 0 ? null : data);
            }
            case C_BOARD -> client.openBoard(b.readBlockPos(), b.readVarInt(), CircuitRef.STREAM_CODEC.decode(b));
            case C_PANEL -> client.panel(b.readBlockPos(), b.readVarInt(), b.readEnum(BoardRunner.Status.class), b.readByteArray());
            case C_WHY -> client.why(b.readBlockPos(), b.readVarInt(), b.readByteArray());
            case C_PORTS -> {
                BlockPos pos = b.readBlockPos();
                int slot = b.readVarInt();
                BoardRunner.Status status = b.readEnum(BoardRunner.Status.class);
                byte[] ports = b.readByteArray();
                Map<Integer, byte[]> screens = new HashMap<>();
                for (int n = b.readVarInt(); n > 0; n--) {
                    screens.put(b.readVarInt(), b.readByteArray());
                }
                client.ports(pos, slot, status, ports, screens);
            }
            case C_SCREEN -> client.screen(b.readBlockPos(), b.readBoolean(), b.readByteArray());
            case C_KEYBOARD -> client.openKeyboard(b.readBlockPos());
            case C_MODULE -> client.openModule(b.readBlockPos(), b.readVarInt(), b.readVarInt(), b.readVarInt());
            case C_MODULE_VALUE -> client.moduleValue(b.readBlockPos(), b.readVarInt());
            case C_RESULT -> client.result(b.readBoolean(), b.readUtf());
            default -> CreateCircuit.LOGGER.warn("Unknown message kind {}", message.kind());
        }
    }
}
