package com.cem.create_circuit.world;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.PowerMath;
import net.minecraft.world.item.Item;

public enum WireKind {
    COPPER(1, 24, PowerMath.LOW_VOLTAGE, PowerMath.WIRE_AMPS, PowerMath.WIRE_OHMS),
    CORD(2, 24, PowerMath.LOW_VOLTAGE, PowerMath.WIRE_AMPS, PowerMath.WIRE_OHMS),
    HIGH_VOLTAGE(2, 64, PowerMath.HIGH_VOLTAGE, 2 * PowerMath.WIRE_AMPS, PowerMath.WIRE_OHMS / 2);

    public final int cores;

    public final double reach;

    public final double volts, amps;
    private final double ohmsPerBlock;

    WireKind(int cores, double reach, double volts, double amps, double ohmsPerBlock) {
        this.cores = cores;
        this.reach = reach;
        this.volts = volts;
        this.amps = amps;
        this.ohmsPerBlock = ohmsPerBlock;
    }

    public double ohms(double blocks) {
        return ohmsPerBlock * Math.max(1, blocks);
    }

    public Item item() {
        return switch (this) {
            case COPPER -> Reg.COPPER_WIRE.get();
            case CORD -> Reg.POWER_CORD.get();
            case HIGH_VOLTAGE -> Reg.HIGH_VOLTAGE_LINE.get();
        };
    }
}
