package com.cem.create_circuit.world;

import com.cem.create_circuit.Config;
import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.compat.CreateBridge;
import com.cem.create_circuit.compat.Sensors;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.Mail;
import com.cem.create_circuit.logic.Netlist;
import com.cem.create_circuit.logic.Part;
import com.cem.create_circuit.logic.PartSpec;
import com.cem.create_circuit.logic.Parts;
import com.cem.create_circuit.logic.Port;
import com.cem.create_circuit.logic.Readout;
import com.cem.create_circuit.logic.Sim;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

public final class BoardRunner {

    public interface Host {
        ServerLevel level();

        BlockPos pos();

        Direction front();

        Direction up();

        boolean draw(int fe);

        void redstoneChanged();

        boolean gone();

        default BusNetwork bus() {
            return BusNetwork.at(level(), pos());
        }

        default Direction turned(Direction side) {
            return side;
        }

        default boolean drive(int rpm) {
            return false;
        }

        default boolean travels() {
            return false;
        }

        default boolean aboard() {
            return travels();
        }

        default Vec3 place() {
            return Vec3.atCenterOf(pos());
        }

        default Vec3 ahead() {
            return Vec3.atLowerCornerOf((front().getAxis().isVertical() ? up() : front().getOpposite()).getNormal());
        }

        default Vec3 roof() {
            return new Vec3(0, 1, 0);
        }
    }

    public enum Status { OK, NO_POWER, MISSING, BROKEN, OVERLOAD, OSCILLATING }

    private static final int SENSOR_INTERVAL = 4;

    private static final int MAX_SPEED = 400;
    private static final ResourceLocation AUTOPILOT = ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, "autopilot");

    private final Host host;
    private final int slot;
    private final CircuitRef ref;
    private Sim sim;
    private Status status = Status.OK;
    private boolean running;

    private boolean tried;
    private boolean waited;

    private boolean fresh;
    private Vec3 lastPlace;
    private long lastMove;
    private double speed;

    private byte[] loaded;
    private final int[] redstone = new int[Side.values().length];
    private final List<Sim.Cell> inputs = new ArrayList<>();
    private final List<Sim.Cell> outputs = new ArrayList<>();
    private final List<Sim.Cell> screens = new ArrayList<>();
    private final List<Sim.Cell> buzzers = new ArrayList<>();
    private final List<CreateBridge.Link> links = new ArrayList<>();
    private final int[] external = new int[BusNetwork.CHANNELS];

    private final Set<Sim.Cell> absent = Collections.newSetFromMap(new IdentityHashMap<>());
    private boolean typed;
    private boolean computes;
    private boolean mails;
    private int age;

    public BoardRunner(Host host, int slot, CircuitRef ref, byte[] state) {
        this.host = host;
        this.slot = slot;
        this.ref = ref;
        loaded = state;
        DesignLibrary lib = DesignLibrary.get(host.level().getServer());
        Netlist netlist = lib.netlist(ref.id());
        if (netlist == null || netlist.hasErrors()) {
            status = netlist == null ? Status.MISSING : Status.BROKEN;
            return;
        }
        sim = new Sim(netlist);
        if (state != null && state.length > 0) {
            sim.load(state);
        }
        for (Sim.Cell c : sim.cells()) {
            switch (c.type()) {
                case "rs_in", "rs_ain", "sensor", "bus_in", "data_in" -> inputs.add(c);
                case "rs_out", "rs_aout", "speed_out", "bus_out" -> outputs.add(c);
                case "link_in", "link_out", "link_aout" -> links.add(new CreateBridge.Link(host, c));
                case "terminal", "pixels", "picture16" -> screens.add(c);
                case "keyboard" -> typed = true;
                case "mcu", "mcu16" -> computes = mails = true;
                case "msg_out", "msg_in", "code_out", "code_in" -> mails = true;
                case "buzzer" -> buzzers.add(c);
                default -> {
                }
            }
        }
        age = host.pos().hashCode() & 3;
    }

    public CircuitRef ref() {
        return ref;
    }

    public Host host() {
        return host;
    }

    public int slot() {
        return slot;
    }

    public Sim sim() {
        return sim;
    }

    public Status status() {
        return status;
    }

    boolean waited() {
        return waited;
    }

    public boolean running() {
        return running;
    }

    public List<Sim.Cell> screens() {
        return screens;
    }

    public boolean hasKeyboard() {
        return typed;
    }

    public byte[] save() {
        return loaded != null ? loaded : sim == null || !running && !sim.reprogrammed() ? new byte[0] : sim.save();
    }

    public int demand() {
        return !Config.NEEDS_POWER.get() || ref.cost() <= Config.FREE_COST.get() ? 0
                : (ref.cost() + Config.COST_PER_FE.get() - 1) / Config.COST_PER_FE.get();
    }

    public int redstone(Side side) {
        return Math.max(redstone[side.ordinal()], redstone[Side.ANY.ordinal()]);
    }

    public void external(int channel, int value) {
        external[channel & BusNetwork.CHANNELS - 1] = value & 255;
    }

    public void start() {
        if (!tried) {
            tick();
        }
    }

    public void tick() {
        tried = true;
        if (sim == null) {
            return;
        }
        ServerLevel level = host.level();
        if (!host.draw(demand())) {
            if (running) {
                stop();
            }
            status = Status.NO_POWER;
            return;
        }
        if (!running) {
            running = true;
            fresh = true;
            loaded = null;
            for (CreateBridge.Link l : links) {
                l.connect();
            }
        }
        if (!Budget.start(level, waited)) {
            waited = true;

            writeBus(level);
            return;
        }
        waited = false;
        read(level);
        if (computes) {
            readPowerTelemetry(level);
            Vec3 place = host.place(), ahead = host.ahead();
            sim.course().at(place.x, place.y, place.z, Math.toDegrees(Math.atan2(-ahead.x, ahead.z)));
            move(level.getGameTime(), place, ahead, host.roof());
        }
        sim.tick();
        applyPowerAction(level);
        write(level);
        if (mails) {
            post(level);
        }
        Budget.stop();
        status = sim.overloaded() ? Status.OVERLOAD : sim.oscillating() ? Status.OSCILLATING : Status.OK;
        age++;
    }

    private void move(long now, Vec3 place, Vec3 ahead, Vec3 roof) {
        long ticks = now - lastMove;
        if (lastPlace == null || ticks > 40) {
            speed = 0;
        } else if (ticks > 0) {
            double fresh = place.distanceTo(lastPlace) * 20 / ticks;

            speed = fresh > MAX_SPEED ? 0 : speed + (fresh - speed) * 0.3;
        }
        if (ticks != 0) {
            lastPlace = place;
            lastMove = now;
        }
        double nose = Math.toDegrees(Math.asin(Math.clamp(ahead.y, -1, 1)));
        double lean = Math.toDegrees(Math.atan2(-ahead.cross(roof).y, roof.y));
        sim.course().moves(speed, nose, lean);
        if (age % 20 == 0 && sim.course().underWay() && host.aboard()) {
            var done = host.level().getServer().getAdvancements().get(AUTOPILOT);
            for (ServerPlayer p : host.level().players()) {
                if (done != null && p.distanceToSqr(place) < 64 * 64) {
                    p.getAdvancements().award(done, "done");
                }
            }
        }
    }

    private void post(ServerLevel level) {
        List<Mail.Packet> sent = sim.mail().takeSent();
        if (sent.isEmpty()) {
            return;
        }
        for (BoardRunner r : host.bus().runners(level)) {
            if (r != this && r.sim != null && r.running && r.mails) {
                sent.forEach(r.sim.mail()::deliver);
            }
        }
    }

    private void readPowerTelemetry(ServerLevel level) {
        int maxV = 0;
        int maxBat = 0;
        int maxW = 0;
        BlockPos origin = host.pos();
        for (Direction d : Direction.values()) {
            BlockPos np = origin.relative(d);
            if (!level.isLoaded(np)) {
                continue;
            }
            if (level.getBlockEntity(np) instanceof PowerNode node) {
                maxV = Math.max(maxV, node.voltage());
                maxW = Math.max(maxW, node.powerWatts());
                if (node.batteryPercent() >= 0) {
                    maxBat = Math.max(maxBat, node.batteryPercent());
                }
            }
        }
        sim.setPowerTelemetry(maxV, maxBat, Math.min(255, maxW / 4));
    }

    private void applyPowerAction(ServerLevel level) {
        int act = sim.consumePowerAction();
        if (act < 0) {
            return;
        }
        BlockPos origin = host.pos();
        for (Direction d : Direction.values()) {
            BlockPos np = origin.relative(d);
            if (level.isLoaded(np) && level.getBlockEntity(np) instanceof PowerNode node) {
                node.setRemoteLevel(act);
            }
        }
    }

    private BlockPos neighbour(int param) {
        return host.pos().relative(direction(param));
    }

    private Direction direction(int param) {
        return host.turned(Side.of(param).resolve(host.front(), host.up()));
    }

    private void read(ServerLevel level) {
        for (Sim.Cell c : inputs) {
            int param = c.part().param;
            switch (c.type()) {
                case "rs_in" -> c.drive(0, signal(level, param) > 0 ? 1 : 0);
                case "rs_ain" -> c.drive(0, signal(level, param));
                case "bus_in" -> c.drive(0, host.bus().read(level, param));
                case "data_in" -> c.drive(0, external[param & BusNetwork.CHANNELS - 1]);
                case "sensor" -> {
                    if (fresh || age % SENSOR_INTERVAL == 0) {
                        int v = sense(level, param);
                        found(c, v >= 0);
                        c.drive(0, Math.max(0, v));
                    }
                }
                default -> {
                }
            }
        }
        for (CreateBridge.Link l : links) {
            l.read();
        }
        fresh = false;
    }

    private int signal(ServerLevel level, int param) {
        if (Side.of(param) != Side.ANY) {
            Direction d = direction(param);
            return level.getSignal(host.pos().relative(d), d);
        }
        return level.getBestNeighborSignal(host.pos());
    }

    private int sense(ServerLevel level, int param) {
        int mode = param >> 3 & 15;
        if (Side.of(param) != Side.ANY) {
            Direction d = direction(param);
            return Sensors.read(level, host.pos().relative(d), d.getOpposite(), mode);
        }
        if (mode == Sensors.Mode.LIGHT.ordinal()) {
            return Sensors.read(level, host.pos(), host.turned(host.front()), mode);
        }

        for (int s = 1; s < Side.values().length; s++) {
            Direction d = direction(s);
            int v = Sensors.read(level, host.pos().relative(d), d.getOpposite(), mode);
            if (v >= 0) {
                return v;
            }
        }
        return -1;
    }

    private void found(Sim.Cell c, boolean there) {
        if (there) {
            absent.remove(c);
        } else {
            absent.add(c);
        }
    }

    private void write(ServerLevel level) {
        int[] rs = new int[redstone.length];
        for (Sim.Cell c : outputs) {
            int param = c.part().param;
            int side = Side.of(param).ordinal();
            switch (c.type()) {
                case "rs_out" -> rs[side] = Math.max(rs[side], c.in(0) != 0 ? 15 : 0);
                case "rs_aout" -> rs[side] = Math.max(rs[side], c.in(0) & 15);
                case "speed_out" -> {
                    int rpm = c.in(1) != 0 ? -c.in(0) : c.in(0);
                    found(c, setSpeed(level, param, rpm));
                }
                default -> {
                }
            }
        }
        writeBus(level);
        for (CreateBridge.Link l : links) {
            l.write();
            if (host.travels() && age % 10 == 0) {
                l.moved();
            }
        }
        for (Sim.Cell c : buzzers) {
            if (c.in(0) != 0 && age % 4 == 0) {
                level.playSound(null, host.pos(), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.BLOCKS, 0.6f,
                        (float) Math.pow(2, (Math.clamp(c.part().param, 0, 24) - 12) / 12.0));
            }
        }
        if (!Arrays.equals(rs, redstone)) {
            System.arraycopy(rs, 0, redstone, 0, rs.length);
            host.redstoneChanged();
        }
    }

    private boolean setSpeed(ServerLevel level, int param, int rpm) {
        if (host.drive(rpm)) {
            return true;
        }
        if (Side.of(param) != Side.ANY) {
            return CreateBridge.setSpeed(level, neighbour(param), rpm);
        }
        boolean any = false;
        for (Direction d : Direction.values()) {
            any |= CreateBridge.setSpeed(level, host.pos().relative(d), rpm);
        }
        return any;
    }

    private void writeBus(ServerLevel level) {
        for (Sim.Cell c : outputs) {
            if (c.type().equals("bus_out")) {
                host.bus().write(level, c.part().param, c.in(0));
            }
        }
    }

    private void stop() {
        running = false;
        for (Sim.Cell c : outputs) {
            if (c.type().equals("speed_out")) {
                setSpeed(host.level(), c.part().param, 0);
            }
        }
        sim.reset();
        close();
        if (Arrays.stream(redstone).anyMatch(v -> v != 0)) {
            Arrays.fill(redstone, 0);
            host.redstoneChanged();
        }
    }

    public void close() {
        for (CreateBridge.Link l : links) {
            l.disconnect();
        }
        running = false;
    }

    // ##what-clients-see

    public byte[] panel() {
        if (sim == null) {
            return new byte[0];
        }
        Design d = design();
        byte[] out = new byte[d.parts.size()];
        if (running) {
            for (int i = 0; i < out.length; i++) {
                Sim.Cell c = sim.cell(i);
                if (c != null && isPanel(c.type())) {
                    out[i] = (byte) value(sim, c);
                }
            }
        }
        return out;
    }

    public byte[] why() {
        Design d = sim == null || !running ? null : design();
        if (d == null) {
            return new byte[0];
        }
        int[] parts = Readout.of(ref.id(), d).parts();
        byte[] out = new byte[parts.length * 2];
        for (int i = 0; i < parts.length; i++) {
            Sim.Cell c = sim.cell(parts[i]);
            if (c != null) {
                out[2 * i] = (byte) (absent.contains(c) ? 0 : 1);
                out[2 * i + 1] = (byte) (Parts.get(c.type()).ports().stream().anyMatch(Port::output) ? c.out(0) : c.in(0));
            }
        }
        return out;
    }

    public static boolean isPanel(String type) {
        return switch (type) {
            case "switch", "button", "dial", "led", "hex", "probe", "probe16", "pot", "diode_led" -> true;
            default -> false;
        };
    }

    public static int value(Sim sim, Sim.Cell c) {
        return switch (c.type()) {
            case "switch", "button", "dial" -> c.out(0);
            case "pot", "diode_led" -> sim.look(c);
            case "probe16" -> Math.min(255, c.in(0));
            default -> c.in(0);
        };
    }

    public static final short BURNT = Short.MIN_VALUE;

    public byte[] ports() {
        if (sim == null) {
            return new byte[0];
        }
        int n = 0;
        int[][] nets = sim.netlist().portNet;
        for (int[] p : nets) {
            n += p.length;
        }
        byte[] out = new byte[n];
        int k = 0;
        for (int[] p : nets) {
            for (int net : p) {
                out[k++] = (byte) (running ? sim.net(net) : 0);
            }
        }
        return running ? withVolts(out, nets) : out;
    }

    private byte[] withVolts(byte[] levels, int[][] nets) {
        ByteBuffer more = ByteBuffer.allocate(levels.length * 4 + nets.length * 2).put(levels);
        for (int[] p : nets) {
            for (int net : p) {
                double v = sim.volts(net);
                if (!Double.isNaN(v)) {
                    more.putShort(hundredths(v * 100));
                }
            }
        }
        for (int i = 0; i < nets.length; i++) {
            Sim.Cell c = sim.cell(i);
            if (c != null && Parts.get(c.type()).category() == PartSpec.Category.ANALOG) {
                more.putShort(Sim.burnt(c) ? BURNT : c.type().equals("pot") ? (short) sim.look(c) : hundredths(sim.amps(c) * 10_000));
            }
        }
        for (int[] p : nets) {
            for (int net : p) {
                if (sim.netlist().width[net] > 8) {
                    more.put((byte) (sim.net(net) >> 8));
                }
            }
        }
        return Arrays.copyOf(more.array(), more.position());
    }

    private static short hundredths(double value) {
        return (short) Math.clamp(Math.round(value), -32_000L, 32_000L);
    }

    public Design design() {
        return DesignLibrary.get(host.level().getServer()).design(ref.id());
    }

    public boolean use(int partIndex, int amount) {
        Sim.Cell c = sim == null || !running ? null : sim.cell(partIndex);
        if (c == null) {
            return false;
        }
        Part p = c.part();
        if (!p.type.equals("switch") && !p.type.equals("button") && !Parts.turns(p.type)) {
            return false;
        }
        sim.use(c, Math.clamp(amount, -255, 255));
        return true;
    }

    public PartSpec spec(Part part) {
        return Parts.resolve(part, DesignLibrary.get(host.level().getServer()));
    }
}
