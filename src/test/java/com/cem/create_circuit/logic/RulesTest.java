package com.cem.create_circuit.logic;

import com.cem.create_circuit.logic.Rules.Condition;
import com.cem.create_circuit.logic.Rules.Result;
import com.cem.create_circuit.logic.Rules.Rule;
import com.cem.create_circuit.logic.Rules.Then;
import com.cem.create_circuit.logic.Rules.When;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RulesTest {

    private static final Result REDSTONE = new Result(Then.REDSTONE, 0, 0, "");

    private static Condition measured(When when, boolean above, int value, int release) {
        return new Condition(when, 0, above, value, release, "");
    }

    private static Rule rule(Result result, int hold, Condition... conditions) {
        return new Rule(false, List.of(conditions), result, hold);
    }

    /** A running circuit with its rules. */
    private static final class Bench {
        final Rules.Plan plan;
        final Sim sim;

        Bench(Rule... rules) {
            plan = Rules.plan("test", List.of(rules));
            Netlist net = Compiler.compile(plan.design(), Examples.SOURCE);
            assertFalse(net.hasErrors(), () -> net.issues.toString());
            sim = new Sim(net);
        }

        Bench feed(int rule, int condition, int value) {
            sim.cell(plan.values()[rule][condition]).drive(0, value);
            sim.tick();
            return this;
        }

        int in(String type) {
            return sim.cells().stream().filter(c -> c.type().equals(type)).findFirst().orElseThrow().in(0);
        }

        boolean active(int rule) {
            return sim.cell(plan.active()[rule]).out(0) != 0;
        }
    }

    @Test
    void refillsBelowTheLowerLimitUntilTheUpperOne() {
        for (When w : new When[]{When.FILL, When.COUNT, When.FLUID, When.ENERGY, When.SPEED}) {
            Bench b = new Bench(rule(REDSTONE, 0, measured(w, false, 20, 90)));
            assertEquals(0, b.feed(0, 0, 95).in("rs_out"));
            assertEquals(0, b.feed(0, 0, 20).in("rs_out"), "20 is not below 20");
            assertEquals(1, b.feed(0, 0, 19).in("rs_out"));
            assertEquals(1, b.feed(0, 0, 89).in("rs_out"));
            assertEquals(0, b.feed(0, 0, 90).in("rs_out"));
            assertEquals(w.mode, b.sim.cell(b.plan.values()[0][0]).part().param >> 3);
        }
    }

    @Test
    void betweenTheLimitsItWaitsForTheLowerOne() {
        for (int first : new int[]{20, 50, 89}) {
            Bench b = new Bench(rule(REDSTONE, 0, measured(When.FLUID, false, 20, 90)));
            assertEquals(0, b.feed(0, 0, first).in("rs_out"), "starts at " + first);
            assertEquals(1, b.feed(0, 0, 19).in("rs_out"));
            assertEquals(1, b.feed(0, 0, 50).in("rs_out"));
            b.sim.reset();
            assertEquals(0, b.feed(0, 0, 50).in("rs_out"), "after a power cut");
        }
        Bench empty = new Bench(rule(REDSTONE, 0, measured(When.FLUID, false, 20, 90)));
        assertEquals(1, empty.feed(0, 0, 0).in("rs_out"), "an empty tank is filled at once");
        Bench full = new Bench(rule(REDSTONE, 0, measured(When.FLUID, true, 80, 10)));
        assertEquals(0, full.feed(0, 0, 50).in("rs_out"));
    }

    @Test
    void drainsAboveTheUpperLimitUntilTheLowerOne() {
        Bench b = new Bench(rule(REDSTONE, 0, measured(When.FLUID, true, 80, 10)));
        assertEquals(0, b.feed(0, 0, 79).in("rs_out"));
        assertEquals(1, b.feed(0, 0, 80).in("rs_out"));
        assertEquals(1, b.feed(0, 0, 11).in("rs_out"));
        assertEquals(0, b.feed(0, 0, 10).in("rs_out"));
    }

    @Test
    void oneLimitSwitchesRightAway() {
        Bench b = new Bench(rule(REDSTONE, 0, measured(When.LIGHT, false, 8, 8)));
        assertEquals(1, b.feed(0, 0, 7).in("rs_out"));
        assertEquals(0, b.feed(0, 0, 8).in("rs_out"));
        assertEquals(1, b.feed(0, 0, 7).in("rs_out"));
    }

    @Test
    void signalsWorkBothWays() {
        for (When w : new When[]{When.REDSTONE, When.WIRELESS}) {
            Bench on = new Bench(rule(REDSTONE, 0, new Condition(w, 1, true, 0, 0, "a:b|c:d")));
            assertEquals(1, on.feed(0, 0, 1).in("rs_out"));
            assertEquals(0, on.feed(0, 0, 0).in("rs_out"));
            Bench off = new Bench(rule(REDSTONE, 0, new Condition(w, 1, false, 0, 0, "a:b|c:d")));
            assertEquals(0, off.feed(0, 0, 1).in("rs_out"));
            assertEquals(1, off.feed(0, 0, 0).in("rs_out"));
        }
    }

    @Test
    void buttonHoldsForTheChosenTime() {
        Bench b = new Bench(rule(REDSTONE, 5, Rules.fresh(When.BUTTON)));
        b.sim.tick();
        assertFalse(b.active(0));
        b.sim.use(b.sim.cell(b.plan.values()[0][0]), 1);
        int on = 0;
        for (int i = 0; i < 300; i++) {
            b.sim.tick();
            on += b.in("rs_out");
        }
        assertTrue(Math.abs(on - 100) <= 1, "on for " + on);
        assertEquals(1, rule(REDSTONE, 0, Rules.fresh(When.BUTTON)).hold(), "a press needs a duration");
    }

    @Test
    void timeRepeats() {
        Bench b = new Bench(rule(REDSTONE, 2, new Condition(When.TIME, 0, true, 10, 0, "")));
        int starts = 0;
        int on = 0;
        int before = 0;
        for (int i = 0; i < 2000; i++) {
            b.sim.tick();
            int now = b.in("rs_out");
            starts += now > before ? 1 : 0;
            on += now;
            before = now;
        }
        assertEquals(10, starts);
        assertTrue(Math.abs(on - 400) <= 10, "on for " + on);
    }

    @Test
    void timeAndAMeasurementOnlyFireTogether() {
        Bench b = new Bench(rule(REDSTONE, 1, new Condition(When.TIME, 0, true, 10, 0, ""), measured(When.FILL, false, 50, 50)));
        b.feed(0, 1, 80);
        int on = 0;
        for (int i = 0; i < 500; i++) {
            b.sim.tick();
            on += b.in("rs_out");
        }
        assertEquals(0, on);
        // becoming low must not fire by itself, only the next beat does
        b.feed(0, 1, 10);
        assertFalse(b.active(0));
        for (int i = 0; i < 220; i++) {
            b.sim.tick();
            on += b.in("rs_out");
        }
        assertTrue(on >= 19 && on <= 21, "on for " + on);
    }

    @Test
    void allAndAny() {
        Condition a = new Condition(When.REDSTONE, 1, true, 0, 0, "");
        Condition b = new Condition(When.REDSTONE, 2, true, 0, 0, "");
        Condition c = new Condition(When.REDSTONE, 3, true, 0, 0, "");
        for (boolean any : new boolean[]{false, true}) {
            Bench bench = new Bench(new Rule(any, List.of(a, b, c), REDSTONE, 0));
            for (int v = 0; v < 8; v++) {
                bench.feed(0, 0, v & 1).feed(0, 1, v >> 1 & 1).feed(0, 2, v >> 2);
                assertEquals(any ? v != 0 : v == 7, bench.active(0), any + " " + v);
            }
        }
    }

    @Test
    void sameOutputIsJoinedAndTheUpperSpeedWins() {
        Condition a = new Condition(When.REDSTONE, 1, true, 0, 0, "");
        Condition b = new Condition(When.REDSTONE, 2, true, 0, 0, "");
        Bench or = new Bench(rule(REDSTONE, 0, a), rule(REDSTONE, 0, b));
        assertEquals(1, or.sim.cells().stream().filter(c -> c.type().equals("rs_out")).count());
        assertEquals(1, or.feed(0, 0, 0).feed(1, 0, 1).in("rs_out"));
        assertFalse(or.active(0));
        assertTrue(or.active(1));

        Bench speed = new Bench(rule(new Result(Then.SPEED, 0, 200, ""), 0, a), rule(new Result(Then.SPEED, 0, 32, ""), 0, b));
        assertEquals(0, speed.feed(0, 0, 0).feed(1, 0, 0).in("speed_out"));
        assertEquals(32, speed.feed(1, 0, 1).in("speed_out"));
        assertEquals(200, speed.feed(0, 0, 1).in("speed_out"));
        assertEquals(200, speed.feed(1, 0, 0).in("speed_out"));
    }

    @Test
    void everyMixtureBecomesAWorkingCircuit() throws IOException {
        Random random = new Random(7);
        int worst = 0;
        for (int round = 0; round < 250; round++) {
            List<Rule> rules = new ArrayList<>();
            int count = round < 20 ? Rules.MAX_RULES : 1 + random.nextInt(Rules.MAX_RULES);
            for (int i = 0; i < count; i++) {
                List<Condition> conditions = new ArrayList<>();
                int n = round < 20 ? Rules.MAX_CONDITIONS : 1 + random.nextInt(Rules.MAX_CONDITIONS);
                for (int k = 0; k < n; k++) {
                    When w = When.values()[random.nextInt(When.values().length)];
                    conditions.add(new Condition(w, random.nextInt(7), random.nextBoolean(), random.nextInt(300),
                            random.nextInt(300), "minecraft:stone|x:" + random.nextInt(9)));
                }
                Then t = Then.values()[random.nextInt(Then.values().length)];
                rules.add(new Rule(random.nextBoolean(), conditions,
                        new Result(t, random.nextInt(7), random.nextInt(256), "a:b|x:" + random.nextInt(3)), random.nextInt(20)));
            }
            Rules.Plan plan = Rules.plan("mix", rules);
            assertFalse(Compiler.compile(plan.design(), Examples.SOURCE).hasErrors());
            Design back = Design.fromBytes(plan.design().toBytes());
            assertEquals(rules, Rules.of(back));
            assertArrayEquals(back.toBytes(), Rules.plan("mix", rules).design().toBytes(), "the same rules give the same card");
            worst = Math.max(worst, plan.design().cost(Examples.SOURCE));
        }
        System.out.println("largest rule card costs " + worst);
    }

    @Test
    void readyMadeOnesFitOnTheButtonBattery() {
        for (Rules.Template t : Rules.TEMPLATES) {
            Design d = t.rules().isEmpty() ? Examples.get(t.example()) : Rules.plan(t.id(), t.rules()).design();
            assertNotNull(d, t.id());
            if (!t.rules().isEmpty()) {
                assertTrue(d.cost(Examples.SOURCE) <= 64, t.id());
                assertEquals(0, d.size(), t.id());
            }
        }
        for (When w : When.values()) {
            assertEquals(w, Rules.fresh(w).when());
        }
    }

    @Test
    void designsWithoutRulesKeepTheirBytes() throws IOException {
        Design d = Examples.get("lamp").copy();
        String hash = d.hash();
        d.rules = Rules.toBytes(List.of(Rules.fresh()));
        assertFalse(hash.equals(d.hash()));
        assertEquals(1, Rules.of(d.copy()).size());
        d.rules = new byte[0];
        assertEquals(hash, d.hash());
        assertTrue(Rules.of(Design.fromBytes(d.toBytes())).isEmpty());
    }

    @Test
    void damagedRulesAreIgnored() {
        Design d = new Design(0);
        byte[] good = Rules.toBytes(List.of(Rules.fresh()));
        for (int cut = 1; cut < good.length; cut++) {
            d.rules = Arrays.copyOf(good, cut);
            assertTrue(Rules.of(d).isEmpty());
        }
        Random random = new Random(3);
        for (int i = 0; i < 500; i++) {
            d.rules = good.clone();
            d.rules[random.nextInt(good.length)] = (byte) random.nextInt();
            List<Rule> rules = Rules.of(d);
            if (!rules.isEmpty()) {
                Rules.plan("x", rules);
            }
        }
    }

    @Test
    void warnsAboutASignalThatHoldsItself() {
        Condition back = new Condition(When.REDSTONE, 1, true, 0, 0, "");
        assertTrue(Rules.feedsItself(List.of(rule(REDSTONE, 0, back))));
        assertFalse(Rules.feedsItself(List.of(rule(new Result(Then.REDSTONE, 6, 0, ""), 0, back))));
        assertFalse(Rules.feedsItself(List.of(rule(new Result(Then.LAMP, 0, 0, ""), 0, back))));
    }
}
