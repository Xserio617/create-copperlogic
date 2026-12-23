package com.cem.create_circuit.world;

import com.cem.create_circuit.logic.Grid;
import com.cem.create_circuit.logic.PowerMath;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.List;

/** What all generators share: a voltage behind a winding, and a regulator that never stalls the shaft. */
public abstract class GeneratorEntity extends KineticBlockEntity implements Electric {

    /**
     * @param idle     stress for each RPM without any load
     * @param amps     what the winding stands
     * @param ohms     resistance of the winding
     * @param su       stress for one watt
     * @param maxVolts what others on the same wires may put on its terminals
     */
    public record Winding(double idle, double amps, double ohms, double su, double maxVolts) {
    }

    private enum Limit { NONE, SHAFT, AMPS }

    private final Ports ports = new Ports(this);
    private final Winding winding;
    private double ohms;
    private Limit limit = Limit.NONE;
    private float impact;
    private int element = -1;

    protected GeneratorEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, Winding winding) {
        super(type, pos, state);
        this.winding = winding;
        ohms = winding.ohms;
        impact = (float) winding.idle;
    }

    /** Voltage without load at the present speed. */
    protected abstract double openVolts();

    /** Work of one tick, before the regulator. */
    protected abstract void update();

    /** Changes that the client must hear about. */
    protected abstract int extraState();

    @Override
    public Ports ports() {
        return ports;
    }

    public Direction.Axis shaftAxis() {
        return getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).getAxis();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        PowerGrids.join(this);
    }

    @Override
    public double maxVolts(int terminal) {
        return winding.maxVolts;
    }

    @Override
    public void stamp(Grid grid, int[] node) {
        double volts = openVolts();
        element = volts > 0 ? grid.wave(node[0], node[1], volts, ohms, PowerMath.hertz(getSpeed())) : -1;
    }

    @Override
    public void solved(Grid grid, int[] node) {
        double amps = element < 0 ? 0 : grid.waveAmps(element);
        double volts = grid.wave(node[0], node[1]);
        ports.measure(grid.seen(node[0], node[1]), amps, volts * amps);
        update();
        regulate(volts, amps);
        ports.share(limit, Math.round(impact), extraState());
    }

    /**
     * Gives way instead of delivering more than the winding stands or the shaft can turn, so a small
     * water wheel makes little power but is never stalled by its own generator.
     */
    private void regulate(double volts, double amps) {
        float speed = Math.abs(getTheoreticalSpeed());
        double free = hasNetwork() ? capacity - (stress - impact * speed) - winding.idle * speed : 0;
        double most = Math.max(0.01, free * 0.95 / winding.su / Math.max(1, volts + amps * winding.ohms));
        // for the voltage of the next tick: magnets that wake up raise it by a tenth and more in each
        ohms = Math.clamp((openVolts() - volts) / Math.min(winding.amps, most), winding.ohms, 1e5);
        limit = ohms <= winding.ohms * 1.05 ? Limit.NONE : most < winding.amps ? Limit.SHAFT : Limit.AMPS;

        // pays for what leaves the terminals and for the heat in the winding
        float now = speed == 0 ? (float) winding.idle
                : (float) (winding.idle + winding.su * amps * (volts + amps * winding.ohms) / speed);
        if (level.getGameTime() % 5 == 0 && Math.abs(now - impact) > Math.max(0.25, impact * 0.03)) {
            impact = now;
            if (hasNetwork()) {
                getOrCreateNetwork().updateStressFor(this, calculateStressApplied());
            }
        }
    }

    @Override
    public float calculateStressApplied() {
        lastStressApplied = impact;
        return impact;
    }

    @Override
    public int voltage() {
        return (int) Math.round(Math.abs(ports.volts()));
    }

    @Override
    public int powerWatts() {
        return Math.round(ports.watts());
    }

    @Override
    public boolean overloaded() {
        return limit != Limit.NONE || ports.strain() > 0;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        ports.write(tag);
        tag.putDouble("Ohms", ohms);
        tag.putInt("Limit", limit.ordinal());
        tag.putFloat("Impact", impact);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        ports.read(tag);
        ohms = Math.clamp(tag.getDouble("Ohms"), winding.ohms, 1e5);
        limit = Limit.values()[Math.clamp(tag.getInt("Limit"), 0, 2)];
        impact = tag.contains("Impact") ? tag.getFloat("Impact") : (float) winding.idle;
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        super.addToGoggleTooltip(tooltip, sneaking);
        ElectricBlock.line(tooltip, ElectricBlock.reading(ports));
        state(tooltip);
        if (limit != Limit.NONE) {
            ElectricBlock.line(tooltip, Component.translatable("goggles.create_circuit.generator." + (limit == Limit.SHAFT ? "shaft" : "amps"),
                    (int) winding.amps).withStyle(ChatFormatting.YELLOW));
        }
        ElectricBlock.strain(tooltip, this);
        return true;
    }

    /** Lines about magnets or housing for the goggles. */
    protected abstract void state(List<Component> tooltip);
}
