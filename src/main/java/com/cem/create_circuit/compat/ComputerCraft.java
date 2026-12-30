package com.cem.create_circuit.compat;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.Part;
import com.cem.create_circuit.logic.Sim;
import com.cem.create_circuit.world.BoardRunner;
import com.cem.create_circuit.world.BusNetwork;
import com.cem.create_circuit.world.CircuitHostEntity;
import com.cem.create_circuit.world.CircuitRef;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.peripheral.PeripheralCapability;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;

/** The "circuit_board" peripheral. This class is only loaded when CC: Tweaked is installed. */
final class ComputerCraft {

    /** One per board or rack; server thread only. */
    private static final Map<CircuitHostEntity, Peripheral> ALL = new WeakHashMap<>();

    private ComputerCraft() {
    }

    static void register(IEventBus bus) {
        bus.addListener((RegisterCapabilitiesEvent event) -> {
            event.registerBlockEntity(PeripheralCapability.get(), Reg.BOARD_ENTITY.get(), (be, side) -> of(be));
            event.registerBlockEntity(PeripheralCapability.get(), Reg.RACK_ENTITY.get(), (be, side) -> of(be));
        });
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post event) -> {
            if (event.getLevel().isClientSide) {
                return; // another thread in singleplayer
            }
            for (Peripheral p : ALL.values()) {
                CircuitHostEntity host = p.host.get();
                if (host != null && host.getLevel() == event.getLevel()) {
                    p.drive(host);
                }
            }
        });
    }

    private static Peripheral of(CircuitHostEntity host) {
        return host.getLevel() == null || host.getLevel().isClientSide ? null
                : ALL.computeIfAbsent(host, Peripheral::new);
    }

    /** Slots count from 1 like everything in Lua; channels are 0-15 as printed on the parts. */
    public static final class Peripheral implements IPeripheral {
        private final WeakReference<CircuitHostEntity> host;
        private final Set<IComputerAccess> computers = new HashSet<>();
        /** What the computers put on the bus; held until changed or until the last one leaves. */
        private final int[] bus = new int[BusNetwork.CHANNELS];

        Peripheral(CircuitHostEntity host) {
            this.host = new WeakReference<>(host);
        }

        private void drive(CircuitHostEntity h) {
            if (h.gone()) {
                return;
            }
            for (int i = 0; i < bus.length; i++) {
                if (bus[i] != 0) {
                    BusNetwork.at(h.getLevel(), h.getBlockPos()).write(h.getLevel(), i, bus[i]);
                }
            }
        }

        // computers attach and detach from their own thread
        @Override
        public synchronized void attach(IComputerAccess computer) {
            computers.add(computer);
        }

        @Override
        public synchronized void detach(IComputerAccess computer) {
            computers.remove(computer);
            if (computers.isEmpty()) {
                Arrays.fill(bus, 0);
            }
        }

        @Override
        public String getType() {
            return "circuit_board";
        }

        @Override
        public boolean equals(IPeripheral other) {
            return this == other;
        }

        private CircuitHostEntity host() throws LuaException {
            CircuitHostEntity h = host.get();
            if (h == null || h.gone()) {
                throw new LuaException("The board is gone");
            }
            return h;
        }

        private int slot(Optional<Integer> slot) throws LuaException {
            return range(slot.orElse(1), 1, host().slots(), "slot") - 1;
        }

        private static int range(int value, int min, int max, String what) throws LuaException {
            if (value < min || value > max) {
                throw new LuaException(what + " must be " + min + "-" + max);
            }
            return value;
        }

        private static int channel(int channel) throws LuaException {
            return range(channel, 0, BusNetwork.CHANNELS - 1, "channel");
        }

        private BoardRunner running(Optional<Integer> slot) throws LuaException {
            BoardRunner r = host().runner(slot(slot));
            if (r != null) {
                r.start(); // or a program would stop when somebody changes the card
            }
            if (r == null || !r.running()) {
                throw new LuaException("No running board in this slot");
            }
            return r;
        }

        @LuaFunction(mainThread = true)
        public final int getSlots() throws LuaException {
            return host().slots();
        }

        /** Name of the design, or nil for an empty slot. */
        @LuaFunction(mainThread = true)
        public final String getDesign(Optional<Integer> slot) throws LuaException {
            CircuitRef ref = host().circuit(slot(slot));
            return ref == null ? null : ref.name();
        }

        /** "ok", "no_power", "missing", "broken", "overload", "oscillating", "unsoldered" or "empty". */
        @LuaFunction(mainThread = true)
        public final String getStatus(Optional<Integer> slot) throws LuaException {
            int i = slot(slot);
            BoardRunner r = host().runner(i);
            return r != null ? r.status().name().toLowerCase(Locale.ROOT) : host().card(i).isEmpty() ? "empty" : "unsoldered";
        }

        @LuaFunction(mainThread = true)
        public final int getEnergy() throws LuaException {
            return host().energy().getEnergyStored();
        }

        @LuaFunction(mainThread = true)
        public final int getEnergyCapacity() throws LuaException {
            return host().energy().getMaxEnergyStored();
        }

        @LuaFunction(mainThread = true)
        public final int readBus(int channel) throws LuaException {
            return BusNetwork.at(host().getLevel(), host().getBlockPos()).read(host().getLevel(), channel(channel));
        }

        @LuaFunction(mainThread = true)
        public final void writeBus(int channel, int value) throws LuaException {
            host();
            bus[channel(channel)] = range(value, 0, 255, "value");
        }

        /** Value for the data input parts with this channel. */
        @LuaFunction(mainThread = true)
        public final void setInput(int channel, int value, Optional<Integer> slot) throws LuaException {
            running(slot).external(channel(channel), range(value, 0, 255, "value"));
        }

        /** Lines of the first terminal part. */
        @LuaFunction(mainThread = true)
        public final List<String> getText(Optional<Integer> slot) throws LuaException {
            return host().text(slot(slot));
        }

        /** Front panel parts: number, type, label and value of each. */
        @LuaFunction(mainThread = true)
        public final List<Map<String, Object>> getPanel(Optional<Integer> slot) throws LuaException {
            BoardRunner r = running(slot);
            List<Map<String, Object>> out = new ArrayList<>();
            List<Part> parts = r.design().parts;
            for (int i = 0; i < parts.size(); i++) {
                Sim.Cell c = r.sim().cell(i);
                if (c != null && BoardRunner.isPanel(c.type())) {
                    out.add(Map.of("id", i + 1, "type", c.type(), "label", parts.get(i).label, "value", BoardRunner.value(r.sim(), c)));
                }
            }
            return out;
        }

        /** Sets a switch (0 or 1), dial or slider (0-255), or presses a button. {@code id} is the number from getPanel. */
        @LuaFunction(mainThread = true)
        public final void setPanel(int id, int value, Optional<Integer> slot) throws LuaException {
            BoardRunner r = running(slot);
            Sim.Cell c = id < 1 || id > r.design().parts.size() ? null : r.sim().cell(id - 1);
            int amount = c == null ? 0 : range(value, 0, 255, "value") - BoardRunner.value(r.sim(), c);
            boolean done = c != null && switch (c.type()) {
                case "button" -> value == 0 || r.use(id - 1, 1);
                case "switch" -> (value != 0) == (BoardRunner.value(r.sim(), c) != 0) || r.use(id - 1, 1);
                case "dial", "pot" -> r.use(id - 1, amount);
                default -> false;
            };
            if (!done) {
                throw new LuaException("This part cannot be operated");
            }
        }
    }
}
