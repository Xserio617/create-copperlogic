package com.cem.create_circuit.logic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Volts, amps and ohms that the handbook promises and no other test looks at. */
final class PowerGapTest {

    /** A battery, a resistor and an LED in a row, after some ticks. */
    private static Sim led(int volts, int ohms, int color) {
        Draft d = new Draft("led", 1, DesignSource.NONE);
        Part b = d.add("battery", 2, 2).param(volts), r = d.add("resistor", 14, 2).param(ohms), led = d.add("diode_led", 26, 2).param(color);
        d.wire(b, "+", r, "A").wire(r, "B", led, "A").wire(led, "K", b, "-");
        Sim s = new Sim(Compiler.compile(d.design, DesignSource.NONE));
        s.settle();
        return s;
    }

    @Test
    void anLedBurnsAboveFiftyMilliampsInAQuarterOfASecond() {
        Sim s = led(5, 75, 0);
        double amps = s.amps(s.cell(2));
        assertTrue(amps > 0.035 && amps < 0.045, "about 3 V over 75 ohms: " + amps);
        for (int i = 0; i < 200; i++) {
            s.tick();
        }
        assertFalse(Sim.burnt(s.cell(2)), "40 mA are allowed");
        s = led(5, 10, 0);
        for (int i = 0; i < 3; i++) {
            s.tick();
        }
        assertFalse(Sim.burnt(s.cell(2)));
        for (int i = 0; i < 3; i++) {
            s.tick();
        }
        assertTrue(Sim.burnt(s.cell(2)), "five ticks are over");
    }

    /** Red takes about 1.9 V, blue, white and violet 3 V and more. */
    @Test
    void ledColoursNeedTheirOwnVoltage() {
        for (int color = 0; color < 6; color++) {
            Sim s = led(5, 330, color);
            double left = s.amps(s.cell(1)) * 330;
            double want = color < 3 ? 1.9 + color * 0.1 : 3;
            assertEquals(want, 5 - left, 0.15, "colour " + color);
        }
    }

    @Test
    void theNearestResistorIsChosen() {
        // 470 and 680 are neighbours, 500 is closer to 470
        assertEquals(470, Analog.OHMS[Analog.nearest(Analog.OHMS, 500)]);
        assertEquals(680, Analog.OHMS[Analog.nearest(Analog.OHMS, 650)]);
        assertEquals(10, Analog.OHMS[Analog.nearest(Analog.OHMS, 0)]);
        assertEquals(1_000_000, Analog.OHMS[Analog.nearest(Analog.OHMS, 9_000_000)]);
    }

    @Test
    void aSourceThatOnlyTakesGivesNothing() {
        Grid g = new Grid(2);
        int full = g.source(0, 1, 48, 1, Grid.Flow.IN);
        g.resistor(0, 1, 47);
        g.solve();
        assertEquals(0, g.amps(full), 1e-6);
        g = new Grid(2);
        g.source(0, 1, 60, 1, Grid.Flow.BOTH);
        full = g.source(0, 1, 48, 1, Grid.Flow.IN);
        g.solve();
        assertEquals(-6, g.amps(full), 1e-6, "12 V over 2 ohms go in");
    }

    @Test
    void aChangedDiodeIsSolvedAgain() {
        Grid[] g = new Grid[3];
        for (int i = 0; i < 3; i++) {
            g[i] = new Grid(3);
            g[i].source(0, 2, 10, 1, Grid.Flow.BOTH);
            g[i].resistor(1, 2, 9);
            g[i].valve(0, 1, i == 2 ? 2 : 0.7, Double.POSITIVE_INFINITY, 1e-3);
        }
        g[0].solve();
        assertTrue(g[1].sameAs(g[0]));
        assertFalse(g[2].sameAs(g[0]), "another drop");
    }

    @Test
    void directCurrentHeatsADiodeAsMuchAsItFlows() {
        Grid g = new Grid(3);
        g.source(0, 2, 10.7, 1, Grid.Flow.BOTH);
        g.resistor(1, 2, 9);
        int diode = g.valve(0, 1, 0.7, Double.POSITIVE_INFINITY, 1e-6);
        g.solve();
        assertEquals(1, g.throughValve(diode), 1e-4, "10 V over 10 ohms");
        assertEquals(1, g.heatingValve(diode), 1e-4);
        assertEquals(0.7, g.valveWatts(diode), 1e-3);
    }

    /** 96 RPM on a battery, 192 on two in a row; each magnet adds the first strength once more. */
    @Test
    void motorFollowsVoltageAndMagnets() {
        assertEquals(96, PowerMath.motorRpm(48, 96));
        assertEquals(48, PowerMath.motorRpm(20, 96), "half the voltage, half the speed");
        assertEquals(-96, PowerMath.motorRpm(-48, 96), "swapped wires turn it round");
        assertEquals(-128, PowerMath.motorRpm(1000, -128));
        double alone = PowerMath.motorTorque(0);
        assertTrue(alone > 0);
        assertEquals(2 * alone, PowerMath.motorTorque(1), 1e-9);
        assertEquals(3 * alone, PowerMath.motorTorque(2), 1e-9);
    }

    @Test
    void bareWiresHurtFromTwentyFourVoltsUp() {
        assertEquals(0, PowerMath.shock(23.9));
        assertTrue(PowerMath.shock(24) > 0);
        assertTrue(PowerMath.shock(-24) > 0);
    }

    @Test
    void aHotWireCoolsDown() {
        double heat = 0.5;
        for (int i = 0; i < 200; i++) {
            double next = PowerMath.heat(heat, 0, PowerMath.WIRE_AMPS);
            assertTrue(next < heat || next == 0);
            heat = next;
        }
        assertEquals(0, heat);
    }

    /** Two digits and a number of zeros, worked out by hand. */
    @Test
    void ringsOfTheNearestValue() {
        int[][] cases = {{470, 4, 7, 1}, {47, 4, 7, 0}, {5, 5, 0, -1}, {1, 1, 0, -1}, {10, 1, 0, 0}, {99, 9, 9, 0}, {100, 1, 0, 1},
                {4_700, 4, 7, 2}, {1_000_000, 1, 0, 5}, {123, 1, 2, 1}, {128, 1, 3, 1}};
        for (int[] c : cases) {
            assertEquals(new ColorCode(c[1], c[2], c[3]), ColorCode.of(c[0]), c[0] + " ohms");
        }
    }

    /** Not written in the handbook: kept so that machines in old worlds stay as strong as they are. */
    @Test
    void motorStrengthStaysTheSame() {
        assertEquals(16, PowerMath.motorTorque(0), 1e-9);
        assertEquals(32, PowerMath.motorTorque(1), 1e-9);
    }

    /** Twice the voltage takes eight seconds, five times and more two seconds. */
    @Test
    void tooMuchVoltageBreaksThingsInTheTimeItSays() {
        for (double[] c : new double[][]{{2, 160}, {5, 40}, {50, 40}}) {
            double strain = 0;
            int ticks = 0;
            while (strain < 1 - 1e-9) {
                strain = PowerMath.strain(strain, c[0] * 300, 300);
                ticks++;
            }
            assertEquals(c[1], ticks, c[0] + " times the voltage");
        }
    }
}
