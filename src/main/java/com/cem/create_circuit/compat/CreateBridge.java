package com.cem.create_circuit.compat;

import com.cem.create_circuit.logic.Sim;
import com.cem.create_circuit.world.BoardRunner;
import com.simibubi.create.Create;
import com.simibubi.create.content.kinetics.speedController.SpeedControllerBlockEntity;
import com.simibubi.create.content.redstone.link.IRedstoneLinkable;
import com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler;
import com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency;
import com.simibubi.create.content.redstone.link.LinkBehaviour;
import com.simibubi.create.content.redstone.link.controller.LinkedControllerServerHandler;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.createmod.catnip.data.Couple;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.List;

/** Direct connections to Create machines. */
public final class CreateBridge {

    private CreateBridge() {
    }

    /** Sets a rotation speed controller; does nothing for other blocks and returns false. */
    public static boolean setSpeed(Level level, BlockPos pos, int rpm) {
        if (!level.isLoaded(pos) || !(level.getBlockEntity(pos) instanceof SpeedControllerBlockEntity c)) {
            return false;
        }
        if (c.targetSpeed.getValue() != rpm) {
            c.targetSpeed.setValue(rpm);
        }
        return true;
    }

    /** Reads "namespace:item|namespace:item"; unknown or missing items count as an empty slot. */
    public static Couple<Frequency> frequency(String text) {
        String[] ids = text.split("\\|", -1);
        return Couple.create(frequencySlot(ids, 0), frequencySlot(ids, 1));
    }

    private static Frequency frequencySlot(String[] ids, int i) {
        ResourceLocation id = i < ids.length ? ResourceLocation.tryParse(ids[i].strip()) : null;
        return id == null || ids[i].isBlank() ? Frequency.EMPTY
                : Frequency.of(new ItemStack(BuiltInRegistries.ITEM.get(id)));
    }

    /** The frequency of a Redstone Link as {@link #frequency} reads it, or null for other blocks. "|" when nothing is set. */
    public static String frequencyOf(Level level, BlockPos pos) {
        LinkBehaviour link = BlockEntityBehaviour.get(level, pos, LinkBehaviour.TYPE);
        return link == null ? null : id(link.getNetworkKey().getFirst()) + "|" + id(link.getNetworkKey().getSecond());
    }

    /** The same frequency with only items that exist. */
    public static String clean(String frequency) {
        Couple<Frequency> key = frequency(frequency);
        return id(key.getFirst()) + "|" + id(key.getSecond());
    }

    private static String id(Frequency slot) {
        return slot.getStack().isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(slot.getStack().getItem()).toString();
    }

    /** "Iron Ingot + Red Wool" */
    public static Component name(String frequency) {
        Couple<Frequency> key = frequency(frequency);
        ItemStack first = key.getFirst().getStack(), second = key.getSecond().getStack();
        return first.isEmpty() ? second.getHoverName() : second.isEmpty() ? first.getHoverName()
                : Component.empty().append(first.getHoverName()).append(" + ").append(second.getHoverName());
    }

    /** Sends like Create's Linked Controller; to be repeated while the button is down. */
    public static void press(Level level, Entity player, String frequency, boolean pressed) {
        LinkedControllerServerHandler.receivePressed(level, player.blockPosition(), player.getUUID(), List.of(frequency(frequency)), pressed);
    }

    /** Hears one frequency for a block of its own. */
    public static final class Receiver implements IRedstoneLinkable {
        private final BlockEntity owner;
        private final Couple<Frequency> key;
        private int received;
        private boolean alive;

        public Receiver(BlockEntity owner, String frequency) {
            this.owner = owner;
            key = frequency(frequency);
        }

        public void connect() {
            alive = true;
            Create.REDSTONE_LINK_NETWORK_HANDLER.addToNetwork(owner.getLevel(), this);
            received = heard(owner.getLevel(), this);
        }

        public void disconnect() {
            if (alive) {
                alive = false;
                Create.REDSTONE_LINK_NETWORK_HANDLER.removeFromNetwork(owner.getLevel(), this);
            }
        }

        public int received() {
            return received;
        }

        @Override
        public int getTransmittedStrength() {
            return 0;
        }

        @Override
        public void setReceivedStrength(int strength) {
            received = strength;
        }

        @Override
        public boolean isListening() {
            return true;
        }

        @Override
        public boolean isAlive() {
            return alive && !owner.isRemoved();
        }

        @Override
        public Couple<Frequency> getNetworkKey() {
            return key;
        }

        @Override
        public BlockPos getLocation() {
            return owner.getBlockPos();
        }
    }

    /** What is being sent already; Create only tells that to its own link blocks. */
    private static int heard(LevelAccessor level, IRedstoneLinkable receiver) {
        int strongest = 0;
        for (IRedstoneLinkable other : Create.REDSTONE_LINK_NETWORK_HANDLER.getNetworkOf(level, receiver)) {
            if (other != receiver && other.isAlive() && RedstoneLinkNetworkHandler.withinRange(receiver, other)) {
                strongest = Math.max(strongest, other.getTransmittedStrength());
            }
        }
        return strongest;
    }

    /**
     * A redstone link end inside a circuit. It joins the same network as Create's own links, which
     * also covers mods that use it, such as Better Computer's wireless modules.
     */
    public static final class Link implements IRedstoneLinkable {
        private final BoardRunner.Host host;
        private final Sim.Cell cell;
        private final Couple<Frequency> key;
        private final boolean listening;
        private int received;
        private int sent;
        private boolean alive;

        public Link(BoardRunner.Host host, Sim.Cell cell) {
            this.host = host;
            this.cell = cell;
            this.key = frequency(cell.part().text);
            this.listening = cell.type().equals("link_in");
        }

        public void connect() {
            alive = true;
            Create.REDSTONE_LINK_NETWORK_HANDLER.addToNetwork(host.level(), this);
            if (listening) {
                received = heard(host.level(), this);
            }
        }

        public void disconnect() {
            if (alive) {
                alive = false;
                sent = 0;
                Create.REDSTONE_LINK_NETWORK_HANDLER.removeFromNetwork(host.level(), this);
            }
        }

        public void read() {
            if (listening) {
                cell.drive(0, received > 0 ? 1 : 0);
                cell.drive(1, received);
            }
        }

        public void write() {
            if (listening) {
                return;
            }
            int v = cell.type().equals("link_aout") ? cell.in(0) & 15 : cell.in(0) != 0 ? 15 : 0;
            if (v != sent) {
                sent = v;
                Create.REDSTONE_LINK_NETWORK_HANDLER.updateNetworkOf(host.level(), this);
            }
        }

        /** Create compares ranges only when a signal changes, but a vehicle drives into them. */
        public void moved() {
            Create.REDSTONE_LINK_NETWORK_HANDLER.updateNetworkOf(host.level(), this);
        }

        @Override
        public int getTransmittedStrength() {
            return listening ? 0 : sent;
        }

        @Override
        public void setReceivedStrength(int strength) {
            received = strength;
        }

        @Override
        public boolean isListening() {
            return listening;
        }

        @Override
        public boolean isAlive() {
            return alive && !host.gone();
        }

        @Override
        public Couple<Frequency> getNetworkKey() {
            return key;
        }

        @Override
        public BlockPos getLocation() {
            return host.pos();
        }
    }
}
