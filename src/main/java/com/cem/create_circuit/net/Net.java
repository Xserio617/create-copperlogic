package com.cem.create_circuit.net;

import net.minecraft.world.InteractionHand;
import com.cem.create_circuit.item.RemoteItem;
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
import com.cem.create_circuit.logic.Tuning;
import com.cem.create_circuit.world.Aim;
import com.cem.create_circuit.world.BoardRunner;
import com.cem.create_circuit.world.CircuitHostEntity;
import com.cem.create_circuit.world.CircuitRef;
import com.cem.create_circuit.world.DesignLibrary;
import com.cem.create_circuit.world.KeyboardBlock;
import com.cem.create_circuit.world.FuseBoxBlock;
import com.cem.create_circuit.world.GaugeHand;
import com.cem.create_circuit.world.ModuleBlock;
import com.cem.create_circuit.world.SpeakerBlock;
import com.cem.create_circuit.world.Dial;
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
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * All network traffic. Two payloads, each with a kind and a body; the methods here are the only
 * place that knows the layouts. Everything from a client is checked for reach, permission and size.
 */
public final class Net {

    /** What the client does with messages. Set by client code only, so servers never load it. */
    public interface Client {
        /** {@code drafts}: names on the table and their {@link TableBlock.Entity#mark marks}. */
        void openTable(BlockPos pos, Map<String, Integer> drafts);

        /** The player's own chips, name to id. */
        void chips(Map<String, String> chips);

        /** Answer to {@link #loadDraft}. */
        void draft(BlockPos pos, String name, byte[] design);

        /** Answer to {@link #requestDesign}; null when the server does not know the id. */
        void design(String id, byte[] design);

        /** {@code program}: the part whose code opens at once, or -1. */
        void openBoard(BlockPos pos, int slot, CircuitRef ref, int program);

        void panel(BlockPos pos, int slot, BoardRunner.Status status, byte[] values);

        /** What the goggles explain, see {@link BoardRunner#why()}. */
        void why(BlockPos pos, int slot, byte[] values);

        /** Live view: one byte per port in part order, and the memory of screen parts by part index. */
        void ports(BlockPos pos, int slot, BoardRunner.Status status, byte[] ports, Map<Integer, byte[]> screens);

        void screen(BlockPos pos, boolean pixels, byte[] content);

        /** {@code screen} is the Screen to look at while typing, or null. */
        void openKeyboard(BlockPos pos, BlockPos screen);

        void openModule(BlockPos pos, int mode, int channel, int value);

        void moduleValue(BlockPos pos, int value);

        void openGauge(BlockPos pos, int hand);

        void openSpeaker(BlockPos pos, int instrument, int channel, int loudness);

        void openRemote(InteractionHand hand);

        void openFuseBox(BlockPos pos, int volts, int amps);

        void openResistor(BlockPos pos, ColorCode code);

        void openTransformer(BlockPos pos);

        void openDial(BlockPos pos);

        /**
         * Result of save or print; {@code key} ends a translation key "result.create_circuit.". After a save
         * {@code name} is what the drawing asked for as {@code asked} is called now, and {@code mark} its mark.
         */
        void result(boolean ok, String key, String asked, String name, int mark);

        void openGuide();
    }

    public static Client client;

    private static final int CHUNK = 30_000;
    private static final int MAX_UPLOAD = 2 * 1024 * 1024;
    private static final int MAX_CHIPS = 256;
    private static final double REACH = 10;

    private static final int S_UPLOAD = 0, S_LOAD = 1, S_DELETE = 2, S_DESIGN = 3, S_WATCH = 4, S_USE = 5, S_KEY = 6, S_MODULE = 7, S_FUSE_BOX = 8,
            S_RESISTOR = 9, S_TRANSFORMER = 10, S_READ_MODULE = 11, S_AIM = 12, S_DIAL = 13, S_DROP_CHIP = 14,
            S_GAUGE = 15, S_SPEAKER = 16, S_REMOTE = 17;
    private static final int C_TABLE = 0, C_DRAFT = 1, C_DESIGN = 2, C_BOARD = 3, C_PANEL = 4, C_PORTS = 5, C_SCREEN = 6,
            C_KEYBOARD = 7, C_MODULE = 8, C_RESULT = 9, C_WHY = 10, C_MODULE_VALUE = 11, C_CHIPS = 12,
            C_GAUGE = 13, C_SPEAKER = 14, C_REMOTE = 15;
    private static final int UP_SAVE = 0, UP_PRINT = 1, UP_CHIP = 2, UP_TUNE = 3;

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
        event.registrar("13")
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

    /**
     * Stores the design on the table under a name. {@code source} supplies the chips it contains. {@code seen} is
     * the mark of the drawing that may be replaced, 0 for none; another one stays and this gets a number.
     */
    public static void saveDraft(BlockPos table, String name, int seen, Design design, DesignSource source) {
        upload(UP_SAVE, table, name, seen, design, source);
    }

    /** Keeps the design as a chip of this player. */
    public static void saveChip(BlockPos table, String name, Design design, DesignSource source) {
        upload(UP_CHIP, table, name, 0, design, source);
    }

    public static void dropChip(String name) {
        up(S_DROP_CHIP, b -> b.writeUtf(name, 64));
    }

    /** Prints the design on transfer paper. */
    public static void print(BlockPos table, Design design, DesignSource source) {
        upload(UP_PRINT, table, design.name, 0, design, source);
    }

    /** Writes the programs and settings of the design on the board there, which has the design {@code id} now. */
    public static void tune(BlockPos board, int slot, String id, Design design) {
        upload(UP_TUNE, board, id, slot, design, ref -> null);
    }

    private static void upload(int action, BlockPos table, String name, int seen, Design design, DesignSource source) {
        List<String> chips = DesignLibrary.dependencies(design, source);
        byte[] all = body(b -> {
            b.writeByte(action);
            b.writeBlockPos(table);
            b.writeUtf(name, 64);
            b.writeInt(seen);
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

    /** Ctrl, or Shift with it, was pressed or let go; it counts when a block is placed. */
    public static void aim(int aim) {
        up(S_AIM, b -> b.writeByte(aim));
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

    public static void configureGauge(BlockPos pos, int hand, int source, int channel, int max) {
        up(S_GAUGE, b -> b.writeBlockPos(pos).writeVarInt(hand).writeVarInt(source).writeVarInt(channel).writeVarInt(max));
    }

    public static void configureRemote(InteractionHand hand, String frequency, boolean latch) {
        up(S_REMOTE, b -> b.writeEnum(hand).writeUtf(frequency).writeBoolean(latch));
    }

    public static void configureSpeaker(BlockPos pos, int instrument, int channel, int loudness) {
        up(S_SPEAKER, b -> b.writeBlockPos(pos).writeVarInt(instrument).writeVarInt(channel).writeVarInt(loudness));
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

    public static void setDial(BlockPos pos, int position, int range) {
        up(S_DIAL, b -> b.writeBlockPos(pos).writeVarInt(position).writeVarInt(range));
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
        THROUGH.remove(player.getUUID());
        Aim.hold(player, Aim.OFF);
    }

    private static <T> T at(ServerPlayer player, BlockPos pos, Class<T> type) {
        return player.level().isLoaded(pos) && player.canInteractWithBlock(pos, REACH)
                && type.isInstance(player.level().getBlockEntity(pos)) ? type.cast(player.level().getBlockEntity(pos)) : null;
    }

    /** Board and Screen of the players who opened a board from a Screen; it may be out of their reach. */
    private static final Map<UUID, BlockPos[]> THROUGH = new HashMap<>();

    /** The board or rack there, if the player reaches it or stands at a Screen of its network. */
    private static CircuitHostEntity host(ServerPlayer player, BlockPos pos) {
        CircuitHostEntity near = at(player, pos, CircuitHostEntity.class);
        BlockPos[] way = THROUGH.get(player.getUUID());
        if (near != null || way == null || !way[0].equals(pos)) {
            return near;
        }
        ScreenBlock.Entity screen = at(player, way[1], ScreenBlock.Entity.class);
        return screen != null && screen.controller().reaches(pos) && player.level().getBlockEntity(pos) instanceof CircuitHostEntity e ? e : null;
    }

    /** Whether this player may use what stands there, like a lever. The game asks the same before a click. */
    private static boolean mayUse(ServerPlayer player, BlockPos pos) {
        return !player.isSpectator() && player.level().mayInteract(player, pos);
    }

    /** Whether this player may change settings and drawings; not in adventure mode, like a repeater. */
    private static boolean mayChange(ServerPlayer player, BlockPos pos) {
        return player.mayBuild() && mayUse(player, pos);
    }

    private static <T> T used(ServerPlayer player, BlockPos pos, Class<T> type) {
        return mayUse(player, pos) ? at(player, pos, type) : null;
    }

    private static <T> T changed(ServerPlayer player, BlockPos pos, Class<T> type) {
        return mayChange(player, pos) ? at(player, pos, type) : null;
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
                TableBlock.Entity table = changed(player, b.readBlockPos(), TableBlock.Entity.class);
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
                CircuitHostEntity host = host(player, b.readBlockPos());
                if (host != null) {
                    host.watch(player, b.readVarInt(), b.readBoolean());
                }
            }
            case S_AIM -> Aim.hold(player, b.readByte());
            case S_USE -> {
                CircuitHostEntity host = used(player, b.readBlockPos(), CircuitHostEntity.class);
                BoardRunner r = host == null ? null : host.runner(b.readVarInt());
                if (r != null) {
                    r.use(b.readVarInt(), b.readInt());
                }
            }
            case S_KEY -> {
                BlockPos pos = b.readBlockPos();
                if (player.level().isLoaded(pos) && player.canInteractWithBlock(pos, REACH) && mayUse(player, pos)
                        && player.level().getBlockState(pos).getBlock() instanceof KeyboardBlock) {
                    KeyboardBlock.type(player.level(), pos, b.readUnsignedByte());
                }
            }
            case S_MODULE -> {
                ModuleBlock.Entity module = changed(player, b.readBlockPos(), ModuleBlock.Entity.class);
                if (module != null) {
                    module.configure(b.readVarInt(), b.readVarInt());
                }
            }
            case S_GAUGE -> {
                GaugeHand.Holder gauge = changed(player, b.readBlockPos(), GaugeHand.Holder.class);
                if (gauge != null) {
                    gauge.configure(b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt());
                }
            }
            case S_REMOTE -> {
                ItemStack remote = player.getItemInHand(b.readEnum(InteractionHand.class));
                if (remote.is(Reg.REMOTE.get())) {
                    RemoteItem.configure(player, remote, b.readUtf(), b.readBoolean());
                }
            }
            case S_SPEAKER -> {
                SpeakerBlock.Entity speaker = changed(player, b.readBlockPos(), SpeakerBlock.Entity.class);
                if (speaker != null) {
                    speaker.configure(b.readVarInt(), b.readVarInt(), b.readVarInt());
                }
            }
            case S_READ_MODULE -> {
                ModuleBlock.Entity module = at(player, b.readBlockPos(), ModuleBlock.Entity.class);
                if (module != null) {
                    down(player, C_MODULE_VALUE, o -> o.writeBlockPos(module.getBlockPos()).writeVarInt(module.value()));
                }
            }
            case S_FUSE_BOX -> {
                FuseBoxBlock.Entity fuses = changed(player, b.readBlockPos(), FuseBoxBlock.Entity.class);
                if (fuses != null) {
                    fuses.setLimits(b.readVarInt(), b.readVarInt());
                }
            }
            case S_RESISTOR -> {
                ResistorBlock.Entity resistor = changed(player, b.readBlockPos(), ResistorBlock.Entity.class);
                if (resistor != null) {
                    resistor.setCode(ColorCode.unpack(b.readVarInt()));
                }
            }
            case S_DIAL -> {
                if (changed(player, b.readBlockPos(), BlockEntity.class) instanceof Dial dial && dial.dials() > 1) {
                    dial.setDial(b.readVarInt(), b.readVarInt());
                }
            }
            case S_TRANSFORMER -> {
                TransformerBlock.Entity transformer = changed(player, b.readBlockPos(), TransformerBlock.Entity.class);
                if (transformer != null) {
                    transformer.setTurns(b.readVarInt(), b.readVarInt());
                }
            }
            case S_DROP_CHIP -> {
                DesignLibrary.get(player.server).dropChip(player.getUUID(), b.readUtf(64));
                sendChips(player);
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
            result(player, false, "too_fast", "", "", 0);
            return;
        }
        FriendlyByteBuf b = new FriendlyByteBuf(Unpooled.wrappedBuffer(data));
        int action = b.readByte();
        BlockPos pos = b.readBlockPos();
        String name = b.readUtf(64).strip();
        int seen = b.readInt();
        Design design = Design.fromBytes(b.readByteArray(Design.MAX_BYTES));
        if (action == UP_TUNE) {
            tuned(player, pos, seen, name, design);
            return;
        }
        TableBlock.Entity table = at(player, pos, TableBlock.Entity.class);
        if (table == null) {
            result(player, false, "too_far", name, name, 0);
            return;
        }
        if (!(action == UP_SAVE ? mayChange(player, pos) : mayUse(player, pos))) {
            result(player, false, "not_allowed", name, name, 0);
            return;
        }
        int n = b.readVarInt();
        if (n > MAX_CHIPS) {
            throw new IOException("too many chips");
        }
        // the library never gets smaller, so chips go there only once the design is taken
        Map<String, Design> chips = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            Design chip = Design.fromBytes(b.readByteArray(Design.MAX_BYTES));
            chips.put(chip.hash(), chip);
        }
        DesignLibrary lib = DesignLibrary.get(player.server);
        switch (action) {
            case UP_SAVE -> save(player, table, name.isEmpty() ? "Design" : name, seen, design, lib, chips);
            case UP_PRINT -> print(player, TableBlock.creative(player.level(), pos), lib, design, chips);
            case UP_CHIP -> {
                List<Design> needed = needed(design, lib, chips);
                if (!lib.room(needed, design)) {
                    result(player, false, "library_full", "", "", 0);
                    return;
                }
                boolean ok = lib.keepChip(player.getUUID(), name.isEmpty() ? "Chip" : name, design);
                if (ok) {
                    needed.forEach(lib::add);
                }
                sendChips(player);
                result(player, ok, ok ? "chip" : "chips_full", "", "", 0);
            }
            default -> throw new IOException("unknown action");
        }
    }

    private static void tuned(ServerPlayer player, BlockPos pos, int slot, String id, Design wanted) {
        CircuitHostEntity host = host(player, pos);
        CircuitRef ref = host == null || slot < 0 || slot >= host.slots() ? null : host.circuit(slot);
        DesignLibrary lib = DesignLibrary.get(player.server);
        Design board = ref == null || !ref.id().equals(id) ? null : lib.design(id);
        Design next = board == null ? null : Tuning.apply(board, wanted);
        String wrong = next == null ? "tune_gone" : !mayChange(player, pos) ? "tune_not_allowed"
                : Compiler.compile(next, lib).hasErrors() && !Compiler.compile(board, lib).hasErrors() ? "tune_errors"
                : !lib.room(List.of(), next) ? "library_full" : null;
        if (wrong != null) {
            result(player, false, wrong, id, "", 0);
            return;
        }
        String now = lib.add(next);
        if (now.equals(id)) { // nothing is different, so the board keeps running
            result(player, true, "tuned", id, now, 0);
            return;
        }
        ItemStack card = host.card(slot).copy();
        card.set(Reg.CIRCUIT.get(), new CircuitRef(now, ref.name(), ref.parts(), ref.cost()));
        host.setCard(slot, card);
        result(player, true, "tuned", id, now, 0);
    }

    /** The chips of an upload that the design really contains; anything else would lie in the library for ever. */
    private static List<Design> needed(Design design, DesignLibrary lib, Map<String, Design> chips) {
        List<Design> out = new ArrayList<>();
        for (String ref : DesignLibrary.dependencies(design, ref -> chips.containsKey(ref) ? chips.get(ref) : lib.design(ref))) {
            if (chips.containsKey(ref)) {
                out.add(chips.get(ref));
            }
        }
        return out;
    }

    private static void save(ServerPlayer player, TableBlock.Entity table, String name, int seen, Design design,
                             DesignLibrary lib, Map<String, Design> chips) {
        byte[] there = table.drafts().get(name);
        // somebody else has saved under this name since the player looked
        boolean beside = there != null && TableBlock.Entity.mark(there) != seen && !Arrays.equals(there, design.toBytes());
        String as = beside ? table.freeName(name) : name;
        if (beside) {
            design.name = as;
        }
        List<Design> needed = needed(design, lib, chips);
        if (!lib.room(needed, null)) {
            result(player, false, "library_full", name, name, 0);
            return;
        }
        if (!table.save(as, design)) {
            result(player, false, "table_full", name, name, 0);
            return;
        }
        needed.forEach(lib::add);
        result(player, true, beside ? "saved_beside" : "saved", name, as, TableBlock.Entity.mark(table.drafts().get(as)));
    }

    private static void print(ServerPlayer player, boolean finished, DesignLibrary lib, Design design, Map<String, Design> chips) {
        String problem = printProblem(design, ref -> chips.containsKey(ref) ? chips.get(ref) : lib.design(ref));
        if (problem != null) {
            result(player, false, problem, "", "", 0);
            return;
        }
        List<Design> needed = needed(design, lib, chips);
        if (!lib.room(needed, design)) {
            result(player, false, "library_full", "", "", 0);
            return;
        }
        if (!finished && !player.hasInfiniteMaterials()) {
            int slot = player.getInventory().findSlotMatchingItem(new ItemStack(Reg.TRANSFER_PAPER.get()));
            if (slot < 0) {
                result(player, false, "need_paper", "", "", 0);
                return;
            }
            player.getInventory().getItem(slot).shrink(1);
        }
        needed.forEach(lib::add);
        CircuitRef ref = CircuitRef.of(lib.add(design), design, lib);
        ItemStack made = finished ? Reg.finished(ref) : new ItemStack(Reg.PCB_DESIGN.get());
        made.set(Reg.CIRCUIT.get(), ref);
        Fabrication.give(player, made);
        result(player, true, finished ? "made" : "printed", "", "", 0);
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
        sendChips(player);
        Map<String, Integer> marks = new LinkedHashMap<>();
        table.drafts().forEach((name, data) -> marks.put(name, TableBlock.Entity.mark(data)));
        down(player, C_TABLE, b -> {
            b.writeBlockPos(table.getBlockPos());
            b.writeMap(marks, FriendlyByteBuf::writeUtf, FriendlyByteBuf::writeInt);
        });
    }

    private static void sendChips(ServerPlayer player) {
        Map<String, String> chips = DesignLibrary.get(player.server).chips(player.getUUID());
        down(player, C_CHIPS, b -> b.writeMap(chips, (o, s) -> o.writeUtf(s), (o, s) -> o.writeUtf(s)));
    }

    public static void openBoard(ServerPlayer player, BlockPos pos, int slot, CircuitRef ref) {
        openBoard(player, pos, slot, ref, -1);
    }

    /** Opens the program of a board for somebody at a Screen. */
    public static void openProgram(ServerPlayer player, BlockPos screen, BoardRunner runner, int program) {
        BlockPos board = runner.host().pos();
        THROUGH.put(player.getUUID(), new BlockPos[]{board, screen});
        openBoard(player, board, runner.slot(), runner.ref(), program);
    }

    private static void openBoard(ServerPlayer player, BlockPos pos, int slot, CircuitRef ref, int program) {
        down(player, C_BOARD, b -> {
            b.writeBlockPos(pos).writeVarInt(slot);
            CircuitRef.STREAM_CODEC.encode(b, ref);
            b.writeVarInt(program + 1);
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
        BlockPos screen = KeyboardBlock.screenFor(player, pos);
        down(player, C_KEYBOARD, b -> {
            b.writeBlockPos(pos).writeBoolean(screen != null);
            if (screen != null) {
                b.writeBlockPos(screen);
            }
        });
    }

    public static void openModule(ServerPlayer player, BlockPos pos, int mode, int channel, int value) {
        down(player, C_MODULE, b -> b.writeBlockPos(pos).writeVarInt(mode).writeVarInt(channel).writeVarInt(value));
    }

    public static void openGauge(ServerPlayer player, BlockPos pos, int hand) {
        down(player, C_GAUGE, b -> b.writeBlockPos(pos).writeVarInt(hand));
    }

    public static void openRemote(ServerPlayer player, InteractionHand hand) {
        down(player, C_REMOTE, b -> b.writeEnum(hand));
    }

    public static void openSpeaker(ServerPlayer player, BlockPos pos, int instrument, int channel, int loudness) {
        down(player, C_SPEAKER, b -> b.writeBlockPos(pos).writeVarInt(instrument).writeVarInt(channel).writeVarInt(loudness));
    }

    private static void result(ServerPlayer player, boolean ok, String key, String asked, String name, int mark) {
        down(player, C_RESULT, b -> {
            b.writeBoolean(ok);
            b.writeUtf(key).writeUtf(asked).writeUtf(name).writeInt(mark);
        });
    }

    private static void onClient(ToClient message, IPayloadContext context) {
        FriendlyByteBuf b = new FriendlyByteBuf(Unpooled.wrappedBuffer(message.body()));
        switch (message.kind()) {
            case C_TABLE -> client.openTable(b.readBlockPos(), b.readMap(LinkedHashMap::new, FriendlyByteBuf::readUtf, FriendlyByteBuf::readInt));
            case C_CHIPS -> client.chips(b.readMap(LinkedHashMap::new, FriendlyByteBuf::readUtf, FriendlyByteBuf::readUtf));
            case C_DRAFT -> client.draft(b.readBlockPos(), b.readUtf(), b.readByteArray());
            case C_DESIGN -> {
                String id = b.readUtf();
                byte[] data = b.readByteArray();
                client.design(id, data.length == 0 ? null : data);
            }
            case C_BOARD -> client.openBoard(b.readBlockPos(), b.readVarInt(), CircuitRef.STREAM_CODEC.decode(b), b.readVarInt() - 1);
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
            case C_KEYBOARD -> client.openKeyboard(b.readBlockPos(), b.readBoolean() ? b.readBlockPos() : null);
            case C_MODULE -> client.openModule(b.readBlockPos(), b.readVarInt(), b.readVarInt(), b.readVarInt());
            case C_GAUGE -> client.openGauge(b.readBlockPos(), b.readVarInt());
            case C_REMOTE -> client.openRemote(b.readEnum(InteractionHand.class));
            case C_SPEAKER -> client.openSpeaker(b.readBlockPos(), b.readVarInt(), b.readVarInt(), b.readVarInt());
            case C_MODULE_VALUE -> client.moduleValue(b.readBlockPos(), b.readVarInt());
            case C_RESULT -> client.result(b.readBoolean(), b.readUtf(), b.readUtf(), b.readUtf(), b.readInt());
            default -> CreateCircuit.LOGGER.warn("Unknown message kind {}", message.kind());
        }
    }
}
