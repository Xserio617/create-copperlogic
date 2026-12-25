package com.cem.create_circuit.logic;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class GridTest {

    private static final double EPS = 1e-4;

    @Test
    void lampsInSeriesShareTheVoltageAndInParallelTheCurrent() {
        Grid series = new Grid(3);
        int battery = series.source(0, 2, 48, 1e-4, Grid.Flow.BOTH);
        series.resistor(0, 1, 100);
        series.resistor(1, 2, 100);
        series.solve();
        assertEquals(24, series.volts(0, 1), EPS);
        assertEquals(0.24, series.amps(battery), EPS);

        Grid parallel = new Grid(2);
        battery = parallel.source(0, 1, 48, 1e-4, Grid.Flow.BOTH);
        parallel.resistor(0, 1, 100);
        parallel.resistor(0, 1, 100);
        parallel.solve();
        assertEquals(48, parallel.volts(0, 1), 1e-3);
        assertEquals(0.96, parallel.amps(battery), EPS);
    }

    @Test
    void oneWireIsNoCircuit() {
        Grid g = new Grid(4);
        int battery = g.source(0, 1, 48, 0.2, Grid.Flow.BOTH);
        g.resistor(0, 2, 0.01); // plus only
        g.resistor(2, 3, 288);
        g.solve();
        assertEquals(0, g.volts(2, 3), EPS);
        assertEquals(0, g.amps(battery), EPS);
        assertEquals(48, g.volts(0, 1), EPS);
    }

    @Test
    void batteriesInSeriesAdd() {
        Grid g = new Grid(3);
        g.source(0, 1, 48, 0.2, Grid.Flow.BOTH);
        g.source(1, 2, 48, 0.2, Grid.Flow.BOTH);
        g.solve();
        assertEquals(96, g.volts(0, 2), EPS);
    }

    @Test
    void slowGeneratorDoesNotDrainTheBattery() {
        Grid g = new Grid(2);
        int generator = g.source(0, 1, 16, 0.5, Grid.Flow.OUT);
        int battery = g.source(0, 1, 48, 0.2, Grid.Flow.BOTH);
        g.solve();
        assertEquals(0, g.amps(generator), EPS);
        assertEquals(0, g.amps(battery), EPS);

        g = new Grid(2);
        generator = g.source(0, 1, 60, 0.5, Grid.Flow.OUT);
        battery = g.source(0, 1, 48, 0.2, Grid.Flow.BOTH);
        g.solve();
        assertTrue(g.amps(generator) > 10);
        assertEquals(g.amps(generator), -g.amps(battery), EPS);
    }

    @Test
    void currentIsConservedInAnyCircuit() {
        Random random = new Random(7);
        for (int run = 0; run < 200; run++) {
            int n = 2 + random.nextInt(40);
            Grid g = new Grid(n);
            int[][] ends = new int[n * 2][];
            for (int i = 0; i < ends.length; i++) {
                int a = random.nextInt(n), b = random.nextInt(n);
                ends[i] = new int[]{a, b};
                if (i % 5 == 0) {
                    g.source(a, b, random.nextInt(200), 0.2 + random.nextDouble(), Grid.Flow.BOTH);
                } else {
                    g.resistor(a, b, 0.01 + random.nextInt(500));
                }
            }
            g.solve();
            double[] sum = new double[n];
            for (int i = 0; i < ends.length; i++) {
                if (ends[i][0] != ends[i][1]) {
                    sum[ends[i][0]] += g.amps(i);
                    sum[ends[i][1]] -= g.amps(i);
                }
            }
            for (double s : sum) {
                assertEquals(0, s, 1e-3);
            }
        }
    }

    @Test
    void longLinesAreSolvedInTime() {
        int n = 2000;
        Grid g = new Grid(n);
        g.source(0, n - 1, 48, 0.2, Grid.Flow.BOTH);
        for (int i = 0; i + 1 < n; i++) {
            g.resistor(i, i + 1, 0.05);
        }
        long start = System.nanoTime();
        g.solve();
        assertTrue(System.nanoTime() - start < 500_000_000L);
        assertEquals(48 / (0.2 + 0.05 * (n - 1)), -g.amps(1), 1e-3);
    }

    @Test
    void unchangedCircuitKeepsItsSolution() {
        Grid a = new Grid(2);
        a.source(0, 1, 48, 1, Grid.Flow.BOTH);
        a.solve();
        Grid b = new Grid(2);
        b.source(0, 1, 48, 1, Grid.Flow.BOTH);
        assertTrue(b.sameAs(a));
        assertEquals(48, b.volts(0, 1), EPS);
        Grid c = new Grid(2);
        c.source(0, 1, 47, 1, Grid.Flow.BOTH);
        assertFalse(c.sameAs(a));
    }

    /** Magnets that feed on their own generator: each one helps, and 128 RPM with one reaches a battery. */
    @Test
    void magnetsExciteTheirOwnGenerator() {
        assertEquals(32, excited(128, 0), 0.5);
        assertTrue(excited(128, 1) > 50, "one: " + excited(128, 1));
        for (int m = 1; m <= 4; m++) {
            assertTrue(excited(64, m) > excited(64, m - 1) + 5);
        }
        assertTrue(excited(256, 4) < 256);
    }

    private static double excited(double rpm, int magnets) {
        double field = 0, volts = 0;
        for (int tick = 0; tick < 400; tick++) {
            Grid g = new Grid(2);
            g.wave(0, 1, PowerMath.generatorVolts(rpm, field * magnets), 0.5, PowerMath.hertz(rpm));
            for (int m = 0; m < magnets; m++) {
                g.resistor(0, 1, PowerMath.MAGNET_OHMS);
            }
            g.solve();
            volts = g.wave(0, 1);
            field += (PowerMath.field(volts / PowerMath.MAGNET_OHMS) - field) * 0.1;
        }
        return volts;
    }

    @Test
    void couplingTurnsVoltsIntoAmpsBothWays() {
        Grid down = new Grid(4);
        int source = down.wave(0, 1, 400, 1e-4, 50);
        int k = down.coupling(0, 1, 2, 3, 4, 1e-3);
        down.resistor(2, 3, 10);
        down.solve();
        assertEquals(100, down.wave(2, 3), 0.05);
        assertEquals(50, down.hertz(2), EPS);
        assertEquals(10, down.throughCoupling(k), 0.01);
        assertEquals(2.5, down.waveAmps(source), 0.01);

        Grid up = new Grid(4);
        source = up.wave(2, 3, 100, 1e-4, 50);
        up.coupling(0, 1, 2, 3, 4, 1e-3);
        up.resistor(0, 1, 400);
        up.solve();
        assertEquals(400, up.wave(0, 1), 0.1);
        assertEquals(4, up.waveAmps(source), 0.01);
    }

    @Test
    void directCurrentStopsAtTheTransformer() {
        Grid g = new Grid(4);
        int battery = g.source(0, 1, 48, 0.2, Grid.Flow.BOTH);
        g.coupling(0, 1, 2, 3, 0.25, 1e-3);
        g.resistor(2, 3, 100);
        g.solve();
        assertEquals(0, g.volts(2, 3), EPS);
        assertEquals(0, g.amps(battery), EPS);
        assertEquals(0, g.hertz(0), EPS);
    }

    /** The output is the peak of the wave less two diodes, whichever way round the two wires are. */
    @Test
    void rectifierGivesThePeak() {
        for (boolean swapped : new boolean[]{false, true}) {
            Grid g = new Grid(4);
            int generator = g.wave(0, 1, 40, 1e-4, 50);
            int k = g.bridge(swapped ? 1 : 0, swapped ? 0 : 1, 2, 3, 1e-3);
            g.resistor(2, 3, 100);
            g.solve();
            double dc = 40 * Math.sqrt(2) - 1.4;
            assertEquals(dc, g.volts(2, 3), 0.01);
            assertEquals(dc / 100, g.throughBridge(k), 1e-3);
            assertEquals(0, g.wave(2, 3), EPS, "smooth");
            assertEquals(0, g.hertz(2), EPS);
            assertTrue(g.alternates(0, 1) && !g.alternates(2, 3));
            // what comes out went in: 55.2 V times 0.55 A and the two diodes
            assertEquals((dc + 1.4) * dc / 100, 40 * g.waveAmps(generator), 0.05);
        }
    }

    /** Diodes let nothing back, and direct current passes them the right way round. */
    @Test
    void rectifierIsAOneWayStreet() {
        Grid g = new Grid(4);
        g.wave(0, 1, 30, 0.5, 50); // 42.4 V at the peak
        int k = g.bridge(0, 1, 2, 3, 0.1);
        int battery = g.source(2, 3, 48, 0.2, Grid.Flow.BOTH);
        g.solve();
        assertEquals(0, g.throughBridge(k), EPS);
        assertEquals(0, g.amps(battery), EPS);

        g = new Grid(4);
        g.source(1, 0, 48, 1e-4, Grid.Flow.BOTH); // minus at the first terminal
        g.bridge(0, 1, 2, 3, 1e-3);
        g.resistor(2, 3, 100);
        g.solve();
        assertEquals(46.6, g.volts(2, 3), 0.01);
    }

    /** From a power station to a battery: up, down, straight. */
    @Test
    void generatorTransformerRectifierBattery() {
        Grid g = new Grid(6);
        int generator = g.wave(0, 1, 256, 0.5, 51.2);
        g.coupling(0, 1, 2, 3, 6, 0.02);
        int k = g.bridge(2, 3, 4, 5, 0.5);
        int battery = g.source(4, 5, 48, 0.2, Grid.Flow.BOTH);
        g.solve();
        assertTrue(g.throughBridge(k) > 5, "charges with " + g.throughBridge(k) + " A");
        assertEquals(g.throughBridge(k), -g.amps(battery), 1e-3);
        assertTrue(g.waveAmps(generator) * 256 > g.throughBridge(k) * 48, "no power from nowhere");
        assertEquals(51.2, g.hertz(3), EPS);
    }

    /** Both kinds share a wire without disturbing each other; a meter shows the effective value of the sum. */
    @Test
    void bothKindsAddUp() {
        Grid g = new Grid(3);
        g.source(0, 1, 30, 1e-4, Grid.Flow.BOTH);
        g.wave(1, 2, 40, 1e-4, 50);
        g.resistor(0, 1, 1e6);
        int load = g.resistor(0, 2, 10);
        g.solve();
        assertEquals(40, g.wave(0, 2), 0.01);
        assertEquals(0, g.volts(0, 2), 0.01, "a generator lets no direct current pass");
        assertEquals(4, g.heatingAmps(load), 0.01);
        assertEquals(50, PowerMath.hertz(-125), EPS);
    }

    @Test
    void probesFindResistanceAndGaps() {
        Grid g = new Grid(5);
        g.resistor(0, 1, 100);
        g.resistor(1, 2, 50);
        g.resistor(0, 2, 150);
        g.source(2, 3, 48, 0.1, Grid.Flow.BOTH);
        g.solve();
        assertEquals(75, g.ohms(0, 2), 0.01);
        assertTrue(g.joined(0, 3, false));
        assertFalse(g.joined(0, 3, true), "only through the battery");
        assertFalse(g.joined(0, 4, false));
        assertEquals(Double.POSITIVE_INFINITY, g.ohms(0, 4));
    }

    @Test
    void colorRingsAsInTheTable() {
        ColorCode code = new ColorCode(4, 7, 1);
        assertEquals("470 Ω", code.toString());
        assertEquals("yellow violet brown gold", String.join(" ", ColorCode.NAMES[code.ring(0)], ColorCode.NAMES[code.ring(1)],
                ColorCode.NAMES[code.ring(2)], ColorCode.NAMES[code.ring(3)]));
        assertEquals("4.7 kΩ", new ColorCode(4, 7, 2).toString());
        assertEquals("1 MΩ", new ColorCode(1, 0, 5).toString());
        assertEquals("2.2 Ω", new ColorCode(2, 2, -1).toString());
        for (int tens = 1; tens < 10; tens++) {
            for (int zeros = -1; zeros <= 5; zeros++) {
                ColorCode c = new ColorCode(tens, 9 - tens, zeros);
                assertEquals(c, ColorCode.unpack(c.pack()));
            }
        }
        assertEquals(ColorCode.DEFAULT, ColorCode.unpack(0));
    }

    @Test
    void motorCannotFeedItsOwnGenerator() {
        assertTrue(PowerMath.MOTOR_SU < 34 && PowerMath.GENERATOR_SU > 34);
    }

    @Test
    void wiresTakeTheirRatingForEver() {
        double heat = 0;
        for (int i = 0; i < 10_000; i++) {
            heat = PowerMath.heat(heat, PowerMath.WIRE_AMPS, PowerMath.WIRE_AMPS);
        }
        assertEquals(0, heat);
        int ticks = 0;
        while (heat < 1) {
            heat = PowerMath.heat(heat, 2 * PowerMath.WIRE_AMPS, PowerMath.WIRE_AMPS);
            ticks++;
        }
        assertTrue(ticks > 100 && ticks < 200);
    }

    /** Every generator must ask for clearly more stress than a motor gives back for the same watt. */
    @Test
    void largeGeneratorsGiveNoFreePower() {
        for (double su : new double[]{PowerMath.GENERATOR_SU, PowerMath.INDUSTRIAL_SU, PowerMath.UTILITY_SU}) {
            assertTrue(su > 2 * 34);
        }
        assertTrue(PowerMath.generatorVolts(256, 4) < PowerMath.LOW_VOLTAGE, "a Workshop Generator is safe");
    }

    @Test
    void shocksGrowWithVoltage() {
        assertEquals(0, PowerMath.shock(12));
        assertEquals(1, PowerMath.shock(-48), 1e-9);
        assertEquals(2.5, PowerMath.shock(300), 1e-9);
        assertTrue(PowerMath.shock(4000) > 9 && PowerMath.shock(4000) < 10);
    }

    @Test
    void strainGrowsWithVoltageAndHeals() {
        int ticks = 0;
        double strain = 0;
        while (strain < 1) {
            strain = PowerMath.strain(strain, -600, 300);
            ticks++;
        }
        assertEquals(160, ticks, 1);
        assertEquals(0, PowerMath.strain(0, 300, 300));
        assertEquals(0.49, PowerMath.strain(0.5, 48, 300), 1e-9);
        assertEquals(0, PowerMath.strain(0, 1e6, Double.POSITIVE_INFINITY));
    }

    private static final double DROP = 0.7, NEVER = Double.POSITIVE_INFINITY;

    @Test
    void diodeLetsCurrentThroughOneWay() {
        for (boolean forward : new boolean[]{true, false}) {
            Grid g = new Grid(3);
            g.source(0, 2, 48, 0.01, Grid.Flow.BOTH);
            int diode = forward ? g.valve(0, 1, DROP, NEVER, 0.05) : g.valve(1, 0, DROP, NEVER, 0.05);
            g.resistor(1, 2, 100);
            g.solve();
            assertEquals(forward ? 47.3 : 0, g.volts(1, 2), 0.05);
            assertEquals(forward ? 0.473 : 0, g.throughValve(diode), 1e-3);
            assertEquals(forward ? 0.473 * 0.7 : 0, g.valveWatts(diode), 0.02);
        }
    }

    @Test
    void zenerHoldsItsVoltage() {
        for (double volts : new double[]{10, 24, 48, 60}) {
            Grid g = new Grid(3);
            g.source(0, 2, volts, 0.01, Grid.Flow.BOTH);
            g.resistor(0, 1, 100);
            // cathode at plus, as it is used
            int zener = g.valve(2, 1, DROP, 15, 0.05);
            g.resistor(1, 2, 1000);
            g.solve();
            assertEquals(Math.min(volts * 1000 / 1100, 15), g.volts(1, 2), 0.05);
            assertEquals(Math.min(0, -(volts - 15) / 100 + 0.015), g.throughValve(zener), 1e-3);
        }
        Grid g = new Grid(3);
        g.source(0, 2, 48, 0.01, Grid.Flow.BOTH);
        g.resistor(0, 1, 100);
        g.valve(1, 2, DROP, 15, 0.05);
        g.solve();
        assertEquals(DROP, g.volts(1, 2), 0.05); // the wrong way round it is a plain diode
    }

    /** A diode on a generator: half of the wave gets through, and with it half of the power. */
    @Test
    void oneDiodeTakesHalfOfTheWave() {
        Grid g = new Grid(3);
        int generator = g.wave(0, 2, 100, 0.01, 50);
        int diode = g.valve(0, 1, 0, NEVER, 0.01);
        g.resistor(1, 2, 100);
        g.solve();
        assertEquals(100 / Math.sqrt(2), g.seen(1, 2), 0.1);
        assertEquals(50, g.volts(1, 2), 0.1);
        assertEquals(0.5, g.throughValve(diode), 1e-3);
        assertEquals(50, 100 * g.waveAmps(generator), 0.1);
    }

    @Test
    void fourDiodesMakeARectifier() {
        for (boolean capacitor : new boolean[]{false, true}) {
            Grid g = new Grid(4);
            int generator = g.wave(0, 1, 100, 0.01, 50);
            g.valve(0, 2, DROP, NEVER, 0.01);
            g.valve(1, 2, DROP, NEVER, 0.01);
            g.valve(3, 0, DROP, NEVER, 0.01);
            g.valve(3, 1, DROP, NEVER, 0.01);
            g.resistor(2, 3, 100);
            if (capacitor) {
                g.source(2, 3, 90, 5, Grid.Flow.BOTH);
            }
            g.solve();
            assertEquals(100 - 2 * DROP, g.volts(2, 3), 0.1);
            assertEquals(0, g.wave(2, 3), 1e-3);
            double out = 98.6 * (0.986 + (capacitor ? 8.6 / 5 : 0));
            assertEquals(out, 100 * g.waveAmps(generator), out * 0.03);
        }
    }

    /** A charged capacitor is only filled at the top of the wave, so behind diodes there is more than the effective voltage. */
    @Test
    void capacitorBehindDiodesHoldsThePeak() {
        double peak = 100 * Math.sqrt(2);
        for (boolean bridge : new boolean[]{true, false}) {
            double most = peak - (bridge ? 2 : 1) * DROP, charge = 0;
            Grid g = null;
            for (int tick = 0; tick < 400; tick++) {
                g = new Grid(4);
                g.wave(0, 1, 100, 0.01, 50);
                g.resistor(2, 3, 1000);
                g.valve(0, 2, DROP, NEVER, 0.01);
                if (bridge) {
                    g.valve(1, 2, DROP, NEVER, 0.01);
                    g.valve(3, 0, DROP, NEVER, 0.01);
                    g.valve(3, 1, DROP, NEVER, 0.01);
                } else {
                    g.resistor(3, 1, 0.01);
                }
                int capacitor = g.capacitor(2, 3, charge, 0.6);
                g.solve();
                assertTrue(g.settled());
                charge -= g.amps(capacitor) * 0.5;
            }
            assertEquals(most, charge, 1);
            // no power out of nowhere: the load takes what the generator gives, but for the little the diodes keep
            double out = charge * charge / 1000, in = 100 * g.waveAmps(0);
            assertTrue(in >= out - 1e-6 && in < out * 1.03, in + " W in, " + out + " W out");
        }
    }

    /** One that hangs on the generator itself has no plus side and changes nothing behind the diode. */
    @Test
    void capacitorBeforeTheDiodeChangesNothing() {
        Grid g = new Grid(3);
        g.wave(0, 2, 100, 0.01, 50);
        g.capacitor(0, 2, 0, 5);
        g.valve(0, 1, 0, NEVER, 0.01);
        g.resistor(1, 2, 100);
        g.solve();
        assertEquals(100 / Math.sqrt(2), g.seen(1, 2), 0.3);
    }

    @Test
    void ohmmeterFindsNoWayThroughCapacitor() {
        Grid g = new Grid(2);
        g.capacitor(0, 1, 0, 5);
        assertEquals(Double.POSITIVE_INFINITY, g.ohms(0, 1));
    }

    /** A steady current that is larger than the wave on it keeps the diode open for both. */
    @Test
    void waveRidesOnDirectCurrent() {
        Grid g = new Grid(4);
        g.source(0, 1, 48, 0.01, Grid.Flow.BOTH);
        g.wave(1, 3, 10, 0.01, 50);
        g.valve(0, 2, DROP, NEVER, 0.01);
        g.resistor(2, 3, 100);
        g.solve();
        assertEquals(47.3, g.volts(2, 3), 0.1);
        assertEquals(10, Math.abs(g.wave(2, 3)), 0.1);
    }

    /** Whatever is wired together: diodes never leak backwards, nothing hangs, and power does not come from nowhere. */
    @Test
    void anyMixOfDiodesFindsItsBalance() {
        Random random = new Random(11);
        for (int run = 0; run < 3000; run++) {
            int n = 3 + random.nextInt(12);
            Grid g = new Grid(n);
            boolean waves = random.nextBoolean();
            int[][] valves = new int[2 + random.nextInt(10)][];
            for (int i = 0; i < n * 2; i++) {
                int a = random.nextInt(n), b = (a + 1 + random.nextInt(n - 1)) % n;
                if (i % 4 == 0) {
                    g.source(a, b, 1 + random.nextInt(100), 0.2, Grid.Flow.BOTH);
                } else if (i % 5 == 2 && run % 2 == 0) {
                    g.capacitor(a, b, random.nextInt(200) - 100, 0.6);
                } else if (i % 7 == 1 && waves) {
                    g.wave(a, b, 1 + random.nextInt(100), 0.5, 50);
                } else {
                    g.resistor(a, b, 1 + random.nextInt(500));
                }
            }
            for (int i = 0; i < valves.length; i++) {
                int a = random.nextInt(n), b = (a + 1 + random.nextInt(n - 1)) % n;
                double back = random.nextInt(3) == 0 ? 5 + random.nextInt(50) : NEVER;
                valves[i] = new int[]{a, b, g.valve(a, b, DROP, back, 0.05), back == NEVER ? 0 : 1};
            }
            g.solve();
            assertTrue(g.settled(), "run " + run);
            for (int[] v : valves) {
                if (v[3] == 0) {
                    double high = g.volts(v[0], v[1]) + Math.abs(g.wave(v[0], v[1]));
                    assertTrue(g.throughValve(v[2]) >= -1e-4, "run " + run);
                    assertTrue(high < DROP + 0.05 * 2 * Math.abs(g.throughValve(v[2])) + 1e-3, "run " + run + ": " + high + " V, " + g.throughValve(v[2]) + " A");
                }
                assertTrue(g.valveWatts(v[2]) >= -1e-4, "run " + run);
            }
        }
    }
}
