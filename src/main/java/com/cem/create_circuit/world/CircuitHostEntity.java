package com.cem.create_circuit.world;

import com.cem.create_circuit.compat.Vessels;
import com.cem.create_circuit.Reg;
import com.cem.create_circuit.client.WhyText;
import com.cem.create_circuit.logic.Sim;
import com.cem.create_circuit.net.Net;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.energy.IEnergyStorage;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Shared by the single board and the rack: holds cards, energy and their running circuits. */
public abstract class CircuitHostEntity extends BlockEntity
        implements BoardRunner.Host, BusNetwork.Host, IHaveGoggleInformation {

    private static final int WATCH_RANGE = 24;

    protected final NonNullList<ItemStack> cards;
    private final BoardRunner[] runners;
    private final byte[][] saved;
    private final byte[][] panels;
    private final BoardRunner.Status[] statuses;
    private final byte[][] why;
    private final int[] redstone = new int[6];
    private final Map<UUID, Integer> watchers = new HashMap<>();
    private final int capacity;
    private int energy;
    private int age;
    private boolean unloaded;
    /** False until the signal that was saved has been compared with what the circuits say now. */
    private boolean settled;
    private boolean turned;

    /** Takes energy only. Handing it back out would let two storages push it back and forth forever. */
    private final IEnergyStorage input = new IEnergyStorage() {
        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            int taken = Math.clamp(amount, 0, capacity - energy);
            if (!simulate && taken > 0) {
                energy += taken;
                setChanged();
            }
            return taken;
        }

        @Override
        public int extractEnergy(int amount, boolean simulate) {
            return 0;
        }

        @Override
        public int getEnergyStored() {
            return energy;
        }

        @Override
        public int getMaxEnergyStored() {
            return capacity;
        }

        @Override
        public boolean canExtract() {
            return false;
        }

        @Override
        public boolean canReceive() {
            return true;
        }
    };

    protected CircuitHostEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int slots, int capacity) {
        super(type, pos, state);
        this.capacity = capacity;
        cards = NonNullList.withSize(slots, ItemStack.EMPTY);
        runners = new BoardRunner[slots];
        saved = new byte[slots][];
        panels = new byte[slots][];
        Arrays.fill(panels, new byte[0]);
        why = new byte[slots][];
        Arrays.fill(why, new byte[0]);
        statuses = new BoardRunner.Status[slots];
        Arrays.fill(statuses, BoardRunner.Status.OK);
    }

    public IEnergyStorage energy() {
        return input;
    }

    public int slots() {
        return cards.size();
    }

    public ItemStack card(int slot) {
        return cards.get(slot);
    }

    public CircuitRef circuit(int slot) {
        return cards.get(slot).get(Reg.CIRCUIT.get());
    }

    public boolean ready(int slot) {
        return circuit(slot) != null && cards.get(slot).getOrDefault(Reg.SOLDERED.get(), false);
    }

    public void setCard(int slot, ItemStack stack) {
        drop(slot);
        saved[slot] = null;
        cards.set(slot, stack);
        changed();
        updateRedstone();
    }

    private void drop(int slot) {
        if (runners[slot] != null) {
            runners[slot].close();
            runners[slot] = null;
        }
    }

    protected void changed() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    // running

    public BoardRunner runner(int slot) {
        if (slot < 0 || slot >= runners.length || !(level instanceof ServerLevel) || !ready(slot)) {
            return null;
        }
        if (runners[slot] == null) {
            runners[slot] = new BoardRunner(this, slot, circuit(slot), saved[slot]);
            saved[slot] = null;
        }
        return runners[slot];
    }

    @Override
    public List<BoardRunner> runners() {
        List<BoardRunner> out = new ArrayList<>();
        for (int i = 0; i < runners.length; i++) {
            BoardRunner r = runner(i);
            if (r != null) {
                out.add(r);
            }
        }
        return out;
    }

    public void serverTick() {
        boolean any = false, waited = false;
        for (int i = 0; i < runners.length; i++) {
            BoardRunner r = runner(i);
            if (r != null) {
                r.tick();
                any = true;
                waited |= r.waited();
            }
        }
        if (any) {
            // state is written with the chunk; without this an idle looking chunk would not be saved
            level.blockEntityChanged(worldPosition);
        }
        if (!settled && !waited) {
            settled = true;
            updateRedstone();
            if (turned) { // even the same signals now go through other blocks
                turned = false;
                for (Direction d : Direction.values()) {
                    level.updateNeighborsAt(worldPosition.relative(d), getBlockState().getBlock());
                }
            }
        }
        if (age++ % 2 == 0) {
            sync();
        }
    }

    private void sync() {
        for (int i = 0; i < runners.length; i++) {
            BoardRunner r = runners[i];
            byte[] panel = r == null ? new byte[0] : r.panel();
            BoardRunner.Status status = r == null ? BoardRunner.Status.OK : r.status();
            if (!Arrays.equals(panel, panels[i]) || status != statuses[i]) {
                panels[i] = panel;
                statuses[i] = status;
                Net.sendPanel(this, i);
            }
            if (age % 10 == 1) {
                byte[] now = r == null ? new byte[0] : r.why();
                if (!Arrays.equals(now, why[i])) {
                    why[i] = now;
                    Net.sendWhy(this, i);
                }
            }
        }
        watchers.entrySet().removeIf(e -> {
            BoardRunner r = runner(e.getValue());
            if (r == null || !(level.getPlayerByUUID(e.getKey()) instanceof ServerPlayer p)
                    || p.distanceToSqr(worldPosition.getCenter()) > WATCH_RANGE * WATCH_RANGE) {
                return true;
            }
            Net.sendPorts(p, r);
            return false;
        });
    }

    public void watch(ServerPlayer player, int slot, boolean on) {
        if (on) {
            watchers.put(player.getUUID(), slot);
        } else {
            watchers.remove(player.getUUID());
        }
    }

    // client view

    public byte[] panel(int slot) {
        return panels[slot];
    }

    public BoardRunner.Status status(int slot) {
        return statuses[slot];
    }

    public void acceptPanel(int slot, BoardRunner.Status status, byte[] panel) {
        if (slot >= 0 && slot < panels.length) {
            panels[slot] = panel;
            statuses[slot] = status;
        }
    }

    /** See {@link BoardRunner#why()}. */
    public byte[] why(int slot) {
        return why[slot];
    }

    public void acceptWhy(int slot, byte[] values) {
        if (slot >= 0 && slot < why.length) {
            why[slot] = values;
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        boolean shown = false;
        for (int i = 0; i < cards.size(); i++) {
            CircuitRef ref = circuit(i);
            if (ref == null) {
                continue;
            }
            shown = true;
            boolean ok = ready(i) && statuses[i] == BoardRunner.Status.OK;
            tooltip.add(Component.literal("    ").append(Component.literal(ref.name()).withStyle(ChatFormatting.WHITE)));
            tooltip.add(Component.literal("     ").append(Component.translatable("status.create_circuit."
                            + (ready(i) ? statuses[i].name().toLowerCase(Locale.ROOT) : "unsoldered"))
                    .withStyle(ok ? ChatFormatting.GREEN : ChatFormatting.GOLD)));
            // a full rack would cover the screen
            if (ready(i) && (cards.size() == 1 || sneaking)) {
                WhyText.add(tooltip, ref, why[i]);
            }
        }
        return shown;
    }

    // on a vehicle

    private MovingBoards.Ride ride;

    /** Runs without a place in the world, as cargo of a contraption. */
    void board(MovingBoards.Ride ride) {
        this.ride = ride;
        setLevel(ride.context().world);
    }

    /** One tick aboard; clients are not told, they keep the picture from the start of the ride. */
    void rideTick() {
        runners().forEach(BoardRunner::tick);
    }

    @Override
    public BusNetwork bus() {
        return ride == null ? BoardRunner.Host.super.bus() : ride.bus();
    }

    @Override
    public Direction turned(Direction side) {
        return ride == null ? side : ride.turned(side);
    }

    @Override
    public boolean drive(int rpm) {
        return ride != null && ride.drive(rpm);
    }

    @Override
    public boolean travels() {
        return ride != null;
    }

    @Override
    public boolean aboard() {
        return ride != null || Vessels.aboard(level, worldPosition.getCenter());
    }

    @Override
    public Vec3 place() {
        return ride == null ? Vessels.place(level, worldPosition.getCenter()) : ride.context().position;
    }

    @Override
    public Vec3 ahead() {
        Vec3 way = BoardRunner.Host.super.ahead();
        return ride == null ? Vessels.way(level, worldPosition.getCenter(), way) : ride.context().rotation.apply(way);
    }

    @Override
    public Vec3 roof() {
        Vec3 way = BoardRunner.Host.super.roof();
        return ride == null ? Vessels.way(level, worldPosition.getCenter(), way) : ride.context().rotation.apply(way);
    }

    // circuit host

    @Override
    public ServerLevel level() {
        return (ServerLevel) level;
    }

    @Override
    public BlockPos pos() {
        return ride == null ? worldPosition : BlockPos.containing(ride.context().position);
    }

    @Override
    public boolean gone() {
        return unloaded || isRemoved();
    }

    @Override
    public boolean draw(int fe) {
        if (ride != null) {
            return true; // the vehicle feeds its boards
        }
        if (energy < fe) {
            return false;
        }
        energy -= fe;
        return true;
    }

    @Override
    public void redstoneChanged() {
        updateRedstone();
    }

    /** The block was turned; its entity learns that only after the block, so the signals follow in the next tick. */
    void turned() {
        turned = true;
        settled = false;
    }

    private void updateRedstone() {
        if (ride != null) {
            return; // the blocks around it are cargo and feel nothing
        }
        int[] now = new int[6];
        for (Direction d : Direction.values()) {
            Side side = Side.facing(d, front(), up());
            for (BoardRunner r : runners) {
                if (r != null) {
                    now[d.ordinal()] = Math.max(now[d.ordinal()], r.redstone(side));
                }
            }
        }
        if (level == null || Arrays.equals(now, redstone)) {
            return;
        }
        System.arraycopy(now, 0, redstone, 0, 6);
        level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
        // the carrying block passes a signal on, like behind a lever
        level.updateNeighborsAt(worldPosition.relative(front().getOpposite()), getBlockState().getBlock());
    }

    /** Signal towards a neighbour in the given world direction. */
    public int signal(Direction towards) {
        return redstone[towards.ordinal()];
    }

    // storage

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, cards, registries);
        tag.putInt("Energy", energy);
        tag.putIntArray("Signal", redstone);
        for (int i = 0; i < runners.length; i++) {
            byte[] state = runners[i] != null ? runners[i].save() : saved[i];
            if (state != null && state.length > 0) {
                tag.putByteArray("State" + i, state);
            }
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        cards.clear();
        ContainerHelper.loadAllItems(tag, cards, registries);
        energy = Math.clamp(tag.getInt("Energy"), 0, capacity);
        settled = false;
        int[] signal = tag.getIntArray("Signal");
        System.arraycopy(signal, 0, redstone, 0, Math.min(6, signal.length));
        for (int i = 0; i < runners.length; i++) {
            drop(i);
            saved[i] = tag.contains("State" + i) ? tag.getByteArray("State" + i) : null;
        }
        if (tag.contains("Panel0")) {
            for (int i = 0; i < runners.length; i++) {
                panels[i] = tag.getByteArray("Panel" + i);
                why[i] = tag.getByteArray("Why" + i);
                statuses[i] = BoardRunner.Status.values()[Math.clamp(tag.getByte("Status" + i), 0,
                        BoardRunner.Status.values().length - 1)];
            }
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        ContainerHelper.saveAllItems(tag, cards, registries);
        for (int i = 0; i < runners.length; i++) {
            tag.putByteArray("Panel" + i, panels[i]);
            tag.putByteArray("Why" + i, why[i]);
            tag.putByte("Status" + i, (byte) statuses[i].ordinal());
        }
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        close();
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        unloaded = true;
        close();
        if (!level.isClientSide) {
            BusNetwork.changed(level, worldPosition);
        }
    }

    private void close() {
        for (int i = 0; i < runners.length; i++) {
            if (runners[i] != null) {
                saved[i] = runners[i].save();
                runners[i].close();
                runners[i] = null;
            }
        }
    }

    /** First screen part of a slot, for display links and computers. */
    public List<String> text(int slot) {
        BoardRunner r = runner(slot);
        if (r == null) {
            return List.of();
        }
        for (Sim.Cell c : r.screens()) {
            if (c.type().equals("terminal")) {
                return Sim.lines(c.memory());
            }
        }
        return List.of();
    }
}
