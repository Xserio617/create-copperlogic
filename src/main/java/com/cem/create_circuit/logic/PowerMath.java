package com.cem.create_circuit.logic;

public final class PowerMath {

    public static final double NOMINAL = 48;

    public static final double GENERATOR_SU = 144;
    public static final double MOTOR_SU = 32;

    public static final double INDUSTRIAL_SU = 96;
    public static final double UTILITY_SU = 72;

    public static final double LOW_VOLTAGE = 300;

    public static final double RECTIFIER_VOLTAGE = 1000;

    public static final double HIGH_VOLTAGE = 4000;

    public static final double SAFE_VOLTAGE = 24;

    public static final double EXPLODES_AT = 3;

    public static final double WIRE_AMPS = 20;
    public static final double WIRE_OHMS = 0.01;
    public static final double MAGNET_OHMS = 480;

    public static final int POLE_PAIRS = 24;

    public static final double PEAK = Math.sqrt(2);

    public static final double DIODES = 1.4;

    private PowerMath() {
    }

    public static double hertz(double rpm) {
        return Math.abs(rpm) * POLE_PAIRS / 60;
    }

    public static double field(double amps) {
        return amps / Math.sqrt(amps * amps + 0.05 * 0.05);
    }

    public static double generatorVolts(double rpm, double field) {
        return Math.abs(rpm) * (0.25 + 0.1875 * field);
    }

    public static final int MOTOR_RPM = 128;
    public static final double MOTOR_VOLTS = 40;

    public static double motorRpm(double volts, int target) {
        return target * Math.clamp(volts / MOTOR_VOLTS, -1, 1);
    }

    public static double motorTorque(double field) {
        return 16 * (1 + field);
    }

    public static double shock(double volts) {
        return Math.abs(volts) < SAFE_VOLTAGE ? 0 : Math.sqrt(Math.abs(volts) / NOMINAL);
    }

    public static double heat(double now, double amps, double rated) {
        double load = amps * amps / (rated * rated);
        return Math.clamp(load > 1 ? now + (load - 1) / 400 : now - 0.01, 0, 1);
    }

    public static double strain(double now, double volts, double rated) {
        double over = Math.abs(volts) / rated - 1;
        return Math.clamp(over > 0 ? now + Math.min(over, 4) / 160 : now - 0.01, 0, 1);
    }
}
