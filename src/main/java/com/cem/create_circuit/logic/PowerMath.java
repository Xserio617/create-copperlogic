package com.cem.create_circuit.logic;

/** The numbers behind generators, motors, magnets and wires. One watt for one tick is one FE. */
public final class PowerMath {

    /** What batteries hold and bulbs and motors are made for. */
    public static final double NOMINAL = 48;
    /**
     * Stress a generator or a dynamo needs for one watt. Making electricity is heavy work on purpose: motors,
     * ours and those of other mods, give at most 34 SU for a watt, so a motor can never keep its own generator running.
     */
    public static final double GENERATOR_SU = 144;
    public static final double MOTOR_SU = 32;
    /** Large machines waste less, but still ask for more than twice of what a motor gives back. */
    public static final double INDUSTRIAL_SU = 96;
    public static final double UTILITY_SU = 72;
    /**
     * What batteries, motors, magnets, sockets, bare wires and cords stand. The Workshop Generator stays below it even with four
     * magnets at full speed; the large generators do not.
     */
    public static final double LOW_VOLTAGE = 300;
    /** What a rectifier stands: a line has to pass a transformer first. */
    public static final double RECTIFIER_VOLTAGE = 1000;
    /** What transformers and high-voltage lines stand. */
    public static final double HIGH_VOLTAGE = 4000;
    /** Less than this cannot be felt. */
    public static final double SAFE_VOLTAGE = 24;
    /** From this many times the allowed voltage on, things explode instead of burning. */
    public static final double EXPLODES_AT = 3;
    /** A bare wire or one core of a cord carries this much for ever. */
    public static final double WIRE_AMPS = 20;
    public static final double WIRE_OHMS = 0.01;
    public static final double MAGNET_OHMS = 480;

    /** A generator with 24 pairs of poles makes 50 Hz at 125 RPM, as slow machines in water power stations do. */
    public static final int POLE_PAIRS = 24;
    /** Peak of a sine wave over its effective value; the capacitor of a rectifier holds the peak. */
    public static final double PEAK = Math.sqrt(2);
    /** Lost in a rectifier, because the current always passes two diodes. */
    public static final double DIODES = 1.4;

    private PowerMath() {
    }

    public static double hertz(double rpm) {
        return Math.abs(rpm) * POLE_PAIRS / 60;
    }

    /** Field of an electromagnet, 0..1. The iron saturates: twice the current is far from twice the field. */
    public static double field(double amps) {
        return amps / Math.sqrt(amps * amps + 0.05 * 0.05);
    }

    /** Voltage of a generator without load. A small permanent magnet inside gives the first part. */
    public static double generatorVolts(double rpm, double field) {
        return Math.abs(rpm) * (0.25 + 0.1875 * field);
    }

    /** The fastest a motor can be set to, and the voltage it needs to keep its speed. */
    public static final int MOTOR_RPM = 128;
    public static final double MOTOR_VOLTS = 40;

    /** Speed of a motor that is set to {@code target}; swapped wires turn it round. */
    public static double motorRpm(double volts, int target) {
        return target * Math.clamp(volts / MOTOR_VOLTS, -1, 1);
    }

    /** Stress capacity of a motor for each RPM. */
    public static double motorTorque(double field) {
        return 16 * (1 + field);
    }

    /** Damage of one touch of a bare wire, in half hearts: 1 at 48 V, 2.5 at 300 V, 9 at 4000 V. */
    public static double shock(double volts) {
        return Math.abs(volts) < SAFE_VOLTAGE ? 0 : Math.sqrt(Math.abs(volts) / NOMINAL);
    }

    /**
     * Next temperature of something that may carry {@code rated} amps, from 0 (cold) to 1 (gives up).
     * Twice the rated current takes about seven seconds; a short circuit takes a moment.
     */
    public static double heat(double now, double amps, double rated) {
        double load = amps * amps / (rated * rated);
        return Math.clamp(load > 1 ? now + (load - 1) / 400 : now - 0.01, 0, 1);
    }

    /**
     * Next strain of something made for {@code rated} volts, from 0 to 1 (gives up). Twice the voltage
     * takes eight seconds, five times and more two seconds.
     */
    public static double strain(double now, double volts, double rated) {
        double over = Math.abs(volts) / rated - 1;
        return Math.clamp(over > 0 ? now + Math.min(over, 4) / 160 : now - 0.01, 0, 1);
    }
}
