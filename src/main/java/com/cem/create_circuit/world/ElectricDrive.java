package com.cem.create_circuit.world;

import com.cem.create_circuit.logic.Grid;
import com.cem.create_circuit.logic.PowerMath;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.motor.KineticScrollValueBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * The motor inside an electric machine. Takes AC and DC. The player sets the speed on the machine itself, and
 * while there is work it draws the power a shaft with the stress {@code su} would carry.
 */
public final class ElectricDrive {

    /** Nothing turns up to the first voltage; from the second on the machine has its full speed. */
    public static final double LOWEST_VOLTS = 20, FULL_VOLTS = 40;
    private static final double IDLE_WATTS = 2;
    private static final double OPEN = 1e-3;
    /** Smaller steps than this are left out, or a wobbling voltage would restart the machine all the time. */
    private static final int STEP = 8;

    final Ports ports;
    private final KineticBlockEntity be;
    private final double su;
    private ScrollValueBehaviour speed;
    private int rpm;
    private boolean enabled = true;
    private double siemens = OPEN;

    /** @param su stress for each RPM */
    ElectricDrive(KineticBlockEntity be, double su) {
        this.be = be;
        this.su = su;
        ports = new Ports(be);
    }

    void addTo(List<BlockEntityBehaviour> behaviours, ValueBoxTransform slot) {
        speed = new KineticScrollValueBehaviour(Component.translatable("machine.create_circuit.speed"), be, slot).between(-256, 256);
        speed.value = 128;
        behaviours.add(speed);
    }

    public int rpm() {
        return rpm;
    }

    public void setTarget(int rpm) {
        speed.setValue(rpm);
    }

    void enable(boolean on) {
        if (enabled != on) {
            enabled = on;
            be.setChanged();
        }
    }

    /** What the machine draws while it works at a speed. */
    public double watts(int rpm) {
        return IDLE_WATTS + su * Math.abs(rpm) / PowerMath.MOTOR_SU;
    }

    void stamp(Grid grid, int[] node) {
        if (enabled) {
            grid.resistor(node[0], node[1], 1 / siemens);
        }
    }

    void solved(Grid grid, int[] node, boolean busy) {
        double volts = Math.abs(grid.seen(node[0], node[1]));
        double amps = enabled ? volts * siemens : 0;
        ports.measure(volts, amps, volts * amps);

        int target = speed.getValue();
        double part = enabled ? Math.clamp((volts - LOWEST_VOLTS) / (FULL_VOLTS - LOWEST_VOLTS), 0, 1) : 0;
        int wanted = part == 1 ? target : (int) Math.round(target * part / STEP) * STEP;
        if (wanted != rpm && be.getLevel().getGameTime() % 10 == 0) {
            float before = be.getSpeed();
            rpm = wanted;
            be.onSpeedChanged(before);
            be.sendData();
        }

        double watts = busy ? watts(rpm) : IDLE_WATTS;
        double next = volts < LOWEST_VOLTS / 2 ? OPEN : Math.clamp(watts / (volts * volts), OPEN, 2);
        siemens += (next - siemens) * 0.2;
        if (Math.abs(next - siemens) < siemens * 1e-3) {
            siemens = next;
        }
        ports.share(enabled, rpm);
    }

    void write(CompoundTag tag) {
        ports.write(tag);
        tag.putInt("Rpm", rpm);
        tag.putBoolean("Enabled", enabled);
        tag.putDouble("Siemens", siemens);
    }

    void read(CompoundTag tag) {
        ports.read(tag);
        rpm = tag.getInt("Rpm");
        enabled = !tag.contains("Enabled") || tag.getBoolean("Enabled");
        siemens = tag.contains("Siemens") ? Math.clamp(tag.getDouble("Siemens"), OPEN, 2) : OPEN;
    }

    void tooltip(List<Component> tooltip) {
        ElectricBlock.line(tooltip, be.getBlockState().getBlock().getName().withStyle(ChatFormatting.WHITE));
        ElectricBlock.line(tooltip, ElectricBlock.reading(ports));
        ElectricBlock.line(tooltip, Component.translatable("goggles.create_circuit.machine.drive", Math.abs(rpm), Math.abs(speed.getValue()),
                Math.round(watts(speed.getValue()))).withStyle(ChatFormatting.GRAY));
        if (!enabled) {
            ElectricBlock.line(tooltip, Component.translatable("goggles.create_circuit.power.off").withStyle(ChatFormatting.RED));
        } else if (rpm != speed.getValue()) {
            ElectricBlock.line(tooltip, Component.translatable("goggles.create_circuit.machine.weak", (int) FULL_VOLTS).withStyle(ChatFormatting.YELLOW));
        }
        ElectricBlock.strain(tooltip, (Electric) be);
    }
}
