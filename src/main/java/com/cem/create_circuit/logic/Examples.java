package com.cem.create_circuit.logic;

import com.cem.create_circuit.logic.wrench.Wrench;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/** Ready designs, ordered from the first lamp to a computer built from registers. */
public final class Examples {

    /** Chip references that start with this prefix are built in and never stored in a world. */
    public static final String PREFIX = "ex:";

    private static final Map<String, Supplier<Design>> MAKERS = new LinkedHashMap<>();
    private static final Map<String, Design> READY = new HashMap<>();

    static {
        MAKERS.put("lamp", Examples::lamp);
        MAKERS.put("two_keys", Examples::twoKeys);
        MAKERS.put("switch_lock", Examples::switchLock);
        MAKERS.put("door_timer", Examples::doorTimer);
        MAKERS.put("blinker", Examples::blinker);
        MAKERS.put("traffic_light", Examples::trafficLight);
        MAKERS.put("remote_toggle", Examples::remoteToggle);
        MAKERS.put("combination_lock", Examples::combinationLock);
        MAKERS.put("running_light", Examples::runningLight);
        MAKERS.put("farm_timer", Examples::farmTimer);
        MAKERS.put("tank_keeper", Examples::tankKeeper);
        MAKERS.put("stock_alarm", Examples::stockAlarm);
        MAKERS.put("speed_dial", Examples::speedDial);
        MAKERS.put("elevator_call", Examples::elevatorCall);
        MAKERS.put("factory_brain", Examples::factoryBrain);
        MAKERS.put("tank_program", Examples::tankProgram);
        MAKERS.put("hello", Examples::hello);
        MAKERS.put("reaction_game", Examples::reactionGame);
        MAKERS.put("password_door", Examples::passwordDoor);
        MAKERS.put("typewriter", Examples::typewriter);
        MAKERS.put("power_terminal", Examples::powerTerminal);
        MAKERS.put("bouncing_dot", Examples::bouncingDot);
        MAKERS.put("pong", Examples::pong);
        MAKERS.put("first_led", Examples::firstLed);
        MAKERS.put("rc_blinker", Examples::rcBlinker);
        MAKERS.put("transistor_nand", Examples::transistorNand);
        MAKERS.put("transistor_blinker", Examples::transistorBlinker);
        MAKERS.put("nand_latch", Examples::nandLatch);
        MAKERS.put("nand_reg1", Examples::nandReg1);
        MAKERS.put("counter4", Examples::counter4);
        MAKERS.put("full_adder", Examples::fullAdder);
        MAKERS.put("adder4", Examples::adder4);
        MAKERS.put("bit_register", Examples::bitRegister);
        MAKERS.put("register8", Examples::register8);
        MAKERS.put("alu_slice", Examples::aluSlice);
        MAKERS.put("gate_alu", Examples::gateAlu);
        MAKERS.put("decoder3", Examples::decoder3);
        MAKERS.put("gate_counter", Examples::gateCounter);
        MAKERS.put("gate_cpu", Examples::gateCpu);
        MAKERS.put("modular_cpu", Examples::modularCpu);
        MAKERS.put("computer", Examples::computer);
    }

    /** Resolves only built-in chips. */
    public static final DesignSource SOURCE = ref -> ref.startsWith(PREFIX) ? get(ref.substring(PREFIX.length())) : null;

    private Examples() {
    }

    public static Iterable<String> ids() {
        return Collections.unmodifiableSet(MAKERS.keySet());
    }

    /** The shared instance; copy it before changing anything. */
    public static synchronized Design get(String id) {
        Design d = READY.get(id);
        if (d == null) {
            Supplier<Design> maker = id.startsWith(Lessons.PREFIX) ? () -> Lessons.make(id.substring(Lessons.PREFIX.length())) : MAKERS.get(id);
            d = maker == null ? null : maker.get();
            if (d != null) {
                READY.put(id, d);
            }
        }
        return d;
    }

    private static Draft draft(String name, int size) {
        return new Draft(name, size, SOURCE);
    }

    // first steps

    private static Design lamp() {
        Draft d = draft("Lamp", 0);
        Part sw = d.add("switch", 5, 9);
        Part led = d.add("led", 22, 9).param(1);
        Part out = d.add("rs_out", 22, 13);
        d.wire(sw, "Y", led, "A").wire(sw, "Y", out, "A");
        return d.design;
    }

    private static Design blinker() {
        Draft d = draft("Blinker", 0);
        Part sw = d.add("switch", 4, 9);
        Part clk = d.add("clock", 12, 8);
        Part led = d.add("led", 24, 9).param(1);
        Part out = d.add("rs_out", 24, 13);
        d.wire(sw, "Y", clk, "EN").wire(clk, "CLK", led, "A").wire(clk, "CLK", out, "A");
        return d.design;
    }

    private static Design twoKeys() {
        Draft d = draft("Two-key door", 0);
        Part a = d.add("rs_in", 3, 6).param(2).label("left");
        Part b = d.add("rs_in", 3, 12).param(3).label("right");
        Part and = d.add("and", 13, 8);
        Part led = d.add("led", 25, 9).param(2);
        Part out = d.add("rs_out", 25, 13).param(4).label("door");
        d.wire(a, "Y", and, "A").wire(b, "Y", and, "B").wire(and, "Y", led, "A").wire(and, "Y", out, "A");
        return d.design;
    }

    private static Design remoteToggle() {
        Draft d = draft("Remote toggle", 0);
        Part in = d.add("link_in", 3, 9).text("minecraft:redstone|minecraft:lever");
        Part t = d.add("toggle", 12, 9);
        Part led = d.add("led", 24, 6);
        Part out = d.add("link_out", 24, 10).text("minecraft:redstone|minecraft:lantern");
        Part rs = d.add("rs_out", 24, 14);
        d.wire(in, "Y", t, "T").wire(t, "Q", led, "A").wire(t, "Q", out, "A").wire(t, "Q", rs, "A");
        return d.design;
    }

    private static Design switchLock() {
        Draft d = draft("Switch lock", 0);
        Part s1 = d.add("switch", 2, 3).label("key 1");
        Part s2 = d.add("switch", 2, 9).label("key 2");
        Part s3 = d.add("switch", 2, 15).label("key 3");
        Part inv = d.add("not", 8, 8);
        Part a1 = d.add("and", 15, 5);
        Part a2 = d.add("and", 21, 9);
        Part led = d.add("led", 28, 6).param(2);
        Part out = d.add("rs_out", 28, 12).label("lock");
        d.wire(s1, "Y", a1, "A").wire(s2, "Y", inv, "A").wire(inv, "Y", a1, "B")
                .wire(a1, "Y", a2, "A").wire(s3, "Y", a2, "B")
                .wire(a2, "Y", led, "A").wire(a2, "Y", out, "A");
        return d.design;
    }

    /** Gated 1-bit D-latch built purely from five NAND gates. */
    private static Design nandReg1() {
        Draft d = draft("1-bit NAND register", 0);
        Part data = d.add("switch", 1, 4).label("data");
        Part en = d.add("switch", 1, 14).label("write");
        Part inv = d.add("nand", 6, 10);
        Part sGate = d.add("nand", 13, 4);
        Part rGate = d.add("nand", 13, 12);
        Part qGate = d.add("nand", 20, 5);
        Part qbGate = d.add("nand", 20, 12);
        Part led = d.add("led", 27, 6).param(2).label("Q");
        Part out = d.add("rs_out", 27, 13);
        d.wire(data, "Y", sGate, "A").wire(data, "Y", inv, "A").wire(data, "Y", inv, "B")
                .wire(en, "Y", sGate, "B").wire(en, "Y", rGate, "B").wire(inv, "Y", rGate, "A")
                .wire(sGate, "Y", qGate, "A").wire(rGate, "Y", qbGate, "B")
                .wire(qGate, "Y", qbGate, "A").wire(qbGate, "Y", qGate, "B")
                .wire(qGate, "Y", led, "A").wire(qGate, "Y", out, "A");
        return d.design;
    }

    private static Design doorTimer() {
        Draft d = draft("Door timer", 0);
        Part in = d.add("rs_in", 3, 9).param(2).label("button");
        Part hold = d.add("pulse", 12, 8).param(100);
        Part led = d.add("led", 25, 9).param(2);
        Part out = d.add("rs_out", 25, 13).param(3).label("door");
        d.wire(in, "Y", hold, "A").wire(hold, "Y", led, "A").wire(hold, "Y", out, "A");
        return d.design;
    }

    private static Design trafficLight() {
        Draft d = draft("Traffic light", 1);
        Part clk = d.add("clock", 2, 13).param(20);
        Part cnt = d.add("counter8", 9, 11);
        Part bits = d.add("split8", 19, 9);
        // eight steps: green for three, yellow for one, then the other road
        Part last = d.add("and", 28, 8).label("last step");
        Part early = d.add("not", 28, 13);
        Part first = d.add("not", 28, 18).label("main road");
        d.wire(clk, "CLK", cnt, "CLK").wire(cnt, "Q", bits, "D")
                .wire(bits, "0", last, "A").wire(bits, "1", last, "B").wire(last, "Y", early, "A").wire(bits, "2", first, "A");
        String[] roads = {"main", "side"};
        for (int i = 0; i < 2; i++) {
            Part green = d.add("and", 40, 3 + i * 17);
            Part yellow = d.add("and", 40, 9 + i * 17);
            Part lamp = d.add("led", 51, 4 + i * 17).param(2).label(roads[i]);
            Part mid = d.add("led", 51, 10 + i * 17).param(1);
            Part red = d.add("led", 51, 14 + i * 17).param(0);
            Part on = i == 0 ? first : bits;
            Part off = i == 0 ? bits : first;
            d.wire(early, "Y", green, "A").wire(on, i == 0 ? "Y" : "2", green, "B").wire(green, "Y", lamp, "A")
                    .wire(last, "Y", yellow, "A").wire(on, i == 0 ? "Y" : "2", yellow, "B").wire(yellow, "Y", mid, "A")
                    .wire(off, i == 0 ? "2" : "Y", red, "A");
        }
        return d.design;
    }

    /** The right pair of numbers opens; turn the constants to choose your own. */
    private static Design combinationLock() {
        Draft d = draft("Combination lock", 1);
        Part a = d.add("dial", 3, 5).label("first");
        Part codeA = d.add("const8", 3, 9).param(0x30).label("code 1");
        Part b = d.add("dial", 3, 14).label("second");
        Part codeB = d.add("const8", 3, 18).param(0x70).label("code 2");
        Part open = d.add("button", 3, 26).label("open");
        Part eqA = d.add("cmp8", 13, 5);
        Part eqB = d.add("cmp8", 13, 14);
        Part both = d.add("and", 25, 10);
        Part right = d.add("and", 34, 11);
        Part not = d.add("not", 25, 20);
        Part wrong = d.add("and", 34, 21);
        Part hold = d.add("pulse", 42, 11).param(60);
        Part green = d.add("led", 50, 12).param(2);
        Part door = d.add("rs_out", 50, 16).label("door");
        Part red = d.add("led", 50, 22).param(0);
        Part buzz = d.add("buzzer", 50, 26).param(4);
        d.wire(a, "Y", eqA, "A").wire(codeA, "Y", eqA, "B").wire(b, "Y", eqB, "A").wire(codeB, "Y", eqB, "B")
                .wire(eqA, "=", both, "A").wire(eqB, "=", both, "B").wire(both, "Y", right, "A").wire(both, "Y", not, "A")
                .wire(not, "Y", wrong, "A").wire(open, "Y", wrong, "B").wire(open, "Y", right, "B")
                .wire(right, "Y", hold, "A").wire(hold, "Y", green, "A").wire(hold, "Y", door, "A")
                .wire(wrong, "Y", red, "A").wire(wrong, "Y", buzz, "A");
        return d.design;
    }

    // automation

    private static Design tankKeeper() {
        Draft d = draft("Tank keeper", 0);
        Part level = d.add("sensor", 2, 7).param(1 << 3).label("tank");
        Part hys = d.add("hysteresis", 10, 6).param(30 | 90 << 8);
        Part not = d.add("not", 18, 6);
        Part led = d.add("led", 27, 3).param(2);
        Part pump = d.add("rs_out", 27, 9).label("pump");
        Part show = d.add("hex", 10, 13);
        d.wire(level, "Y", hys, "A").wire(hys, "Y", not, "A").wire(not, "Y", led, "A").wire(not, "Y", pump, "A")
                .wire(level, "Y", show, "A");
        return d.design;
    }

    private static Design speedDial() {
        Draft d = draft("Speed dial", 0);
        Part dial = d.add("dial", 4, 8).param(64).label("rpm");
        Part rev = d.add("switch", 4, 12).label("reverse");
        Part out = d.add("speed_out", 21, 8);
        Part hex = d.add("hex", 21, 4);
        d.wire(dial, "Y", out, "RPM").wire(rev, "Y", out, "REV").wire(dial, "Y", hex, "A");
        return d.design;
    }

    private static Design runningLight() {
        Draft d = draft("Running light", 1);
        Part clk = d.add("clock", 2, 6).param(4);
        Part cnt = d.add("counter8", 12, 4);
        Part nib = d.add("nibbles", 23, 5);
        Part dec = d.add("dec4", 32, 5);
        Part split = d.add("split8", 41, 4);
        d.wire(clk, "CLK", cnt, "CLK").wire(cnt, "Q", nib, "D").wire(nib, "LO", dec, "A").wire(dec, "LO", split, "D");
        for (int i = 0; i < 8; i++) {
            Part led = d.add("led", 51, 4 + i * 2).param(i % 4);
            d.wire(split, "" + i, led, "A");
        }
        // light 8 would be dark: jump back to zero through the reset input
        Part hi = d.add("split8", 41, 20);
        d.tag(dec, "HI", "high").tag(hi, "D", "high").tag(hi, "0", "wrap").tag(cnt, "RST", "wrap");
        return d.design;
    }

    private static Design farmTimer() {
        Draft d = draft("Farm timer", 0);
        Part on = d.add("switch", 1, 6).label("on");
        Part now = d.add("button", 1, 12).label("now");
        Part clk = d.add("clock", 7, 5).param(600);
        Part or = d.add("or", 14, 8);
        Part hold = d.add("pulse", 20, 8).param(40);
        Part led = d.add("led", 27, 9).param(1);
        Part out = d.add("rs_out", 27, 13).label("harvest");
        d.wire(on, "Y", clk, "EN").wire(clk, "CLK", or, "A").wire(now, "Y", or, "B").wire(or, "Y", hold, "A")
                .wire(hold, "Y", led, "A").wire(hold, "Y", out, "A");
        return d.design;
    }

    private static Design stockAlarm() {
        Draft d = draft("Stock alarm", 0);
        Part store = d.add("sensor", 1, 8).label("store");
        Part show = d.add("hex", 7, 3);
        Part enough = d.add("threshold", 7, 7).param(25);
        Part low = d.add("not", 14, 7);
        Part clk = d.add("clock", 14, 13).param(8);
        Part and = d.add("and", 21, 11);
        Part refill = d.add("rs_out", 28, 8).label("refill");
        Part led = d.add("led", 28, 12);
        Part buzz = d.add("buzzer", 28, 16);
        d.wire(store, "Y", enough, "A").wire(store, "Y", show, "A").wire(enough, ">=", low, "A").wire(low, "Y", refill, "A")
                .wire(low, "Y", and, "A").wire(clk, "CLK", and, "B").wire(and, "Y", led, "A").wire(and, "Y", buzz, "A");
        return d.design;
    }

    /** Remembers which floors were called until the lift has been there. */
    private static Design elevatorCall() {
        Draft d = draft("Elevator calls", 1);
        String[] floors = {"white", "yellow", "red"};
        Part[] calls = new Part[3];
        for (int i = 0; i < 3; i++) {
            int y = 2 + i * 11;
            String wool = "|minecraft:" + floors[i] + "_wool";
            Part call = d.add("link_in", 2, y).text("minecraft:stone_button" + wool).label("call " + (i + 1));
            Part here = d.add("link_in", 2, y + 5).text("minecraft:rail" + wool).label("floor " + (i + 1));
            calls[i] = d.add("latch", 14, y + 2);
            Part led = d.add("led", 27, y).param(i);
            Part go = d.add("link_out", 27, y + 5).text("minecraft:minecart" + wool).label("go " + (i + 1));
            d.wire(call, "Y", calls[i], "S").wire(here, "Y", calls[i], "R").wire(calls[i], "Q", led, "A").wire(calls[i], "Q", go, "A");
        }
        Part or1 = d.add("or", 36, 9);
        Part or2 = d.add("or", 44, 15);
        Part motor = d.add("rs_out", 52, 16).label("motor");
        d.wire(calls[0], "Q", or1, "A").wire(calls[1], "Q", or1, "B").wire(or1, "Y", or2, "A").wire(calls[2], "Q", or2, "B")
                .wire(or2, "Y", motor, "A");
        return d.design;
    }

    // gates

    // volts and amps

    private static Design firstLed() {
        Draft d = draft("Battery and LED", 0);
        Part battery = d.add("battery", 3, 8).rot(1);
        Part ohms = d.add("resistor", 10, 2).param(330);
        Part led = d.add("diode_led", 22, 8).rot(1);
        d.wire(battery, "+", ohms, "A").wire(ohms, "B", led, "A").wire(led, "K", battery, "-");
        return d.design;
    }

    /** The capacitor fills through the resistor until the gate turns over and empties it again. */
    private static Design rcBlinker() {
        Draft d = draft("Capacitor blinker", 0);
        Part ohms = d.add("resistor", 11, 3).param(10_000);
        Part not = d.add("not", 12, 9);
        Part farads = d.add("capacitor", 4, 13).rot(1).param(100);
        Part ground = d.add("ground", 12, 17);
        Part led = d.add("led", 25, 10).param(1).label("blink");
        d.wire(not, "Y", led, "A").wire(not, "Y", ohms, "B").wire(ohms, "A", not, "A").wire(farads, "A", not, "A").wire(farads, "B", ground, "0V");
        return d.design;
    }

    private static Design transistorNand() {
        Draft d = draft("NAND from two transistors", 1);
        Part a = d.add("switch", 2, 14).label("A"), b = d.add("switch", 2, 23).label("B");
        Part ra = d.add("resistor", 9, 13).param(10_000), rb = d.add("resistor", 9, 22).param(10_000);
        Part ta = d.add("npn", 19, 12), tb = d.add("npn", 19, 21);
        Part battery = d.add("battery", 3, 4).rot(1), pull = d.add("resistor", 13, 3).param(1000);
        Part ground = d.add("ground", 21, 29);
        Part led = d.add("led", 38, 9).param(2).label("NAND"), out = d.add("rs_out", 38, 14);
        d.wire(a, "Y", ra, "A").wire(b, "Y", rb, "A").wire(ra, "B", ta, "B").wire(rb, "B", tb, "B");
        d.wire(ta, "E", tb, "C").wire(tb, "E", ground, "0V").wire(battery, "+", pull, "A").wire(pull, "B", ta, "C");
        d.wire(ta, "C", led, "A").wire(led, "A", out, "A").wire(battery, "-", ground, "0V");
        return d.design;
    }

    /** Each transistor switches the other one off through a capacitor, which then runs empty. */
    private static Design transistorBlinker() {
        Draft d = draft("Two-transistor flasher", 1);
        Part battery = d.add("battery", 2, 6).rot(1);
        Part ledA = d.add("diode_led", 9, 7).rot(1).param(0).label("left"), ledB = d.add("diode_led", 39, 7).rot(1).param(2).label("right");
        Part loadA = d.add("resistor", 9, 14).rot(1).param(330), loadB = d.add("resistor", 39, 14).rot(1).param(330);
        Part baseA = d.add("resistor", 19, 7).rot(1).param(10_000), baseB = d.add("resistor", 29, 7).rot(1).param(10_000);
        Part capA = d.add("capacitor", 15, 17).param(100), capB = d.add("capacitor", 28, 17).param(100);
        Part a = d.add("npn", 11, 24).rot(0), b = d.add("npn", 34, 24);
        Part ground = d.add("ground", 24, 30);
        d.wire(battery, "+", ledA, "A").wire(ledA, "A", baseA, "A").wire(baseA, "A", baseB, "A").wire(baseB, "A", ledB, "A");
        d.wire(ledA, "K", loadA, "A").wire(ledB, "K", loadB, "A").wire(loadA, "B", a, "C").wire(loadB, "B", b, "C");
        d.wire(capA, "A", a, "C").wire(capB, "B", b, "C").wire(capA, "B", b, "B").wire(capB, "A", a, "B");
        d.wire(baseA, "B", b, "B").wire(baseB, "B", a, "B").wire(a, "E", ground, "0V").wire(ground, "0V", b, "E").wire(battery, "-", ground, "0V");
        return d.design;
    }

    private static Design nandLatch() {
        Draft d = draft("NAND latch", 0);
        Part set = d.add("button", 1, 4).label("set");
        Part res = d.add("button", 1, 15).label("reset");
        Part n1 = d.add("not", 7, 3);
        Part n2 = d.add("not", 7, 14);
        Part a = d.add("nand", 15, 4);
        Part b = d.add("nand", 15, 13);
        Part led = d.add("led", 26, 5).param(1);
        Part out = d.add("rs_out", 26, 9);
        d.wire(set, "Y", n1, "A").wire(res, "Y", n2, "A").wire(n1, "Y", a, "A").wire(n2, "Y", b, "B")
                .wire(a, "Y", b, "A").wire(b, "Y", a, "B").wire(a, "Y", led, "A").wire(a, "Y", out, "A");
        return d.design;
    }

    /** One-bit adder from nine NAND gates; also a chip for {@link #adder4}. */
    private static Design fullAdder() {
        Draft d = draft("Full adder", 1);
        Part a = d.add("pin_in", 1, 4).label("A");
        Part b = d.add("pin_in", 1, 12).label("B");
        Part c = d.add("pin_in", 1, 24).label("CI");
        Part n1 = d.add("nand", 9, 7);
        Part n2 = d.add("nand", 17, 3);
        Part n3 = d.add("nand", 17, 11);
        Part n4 = d.add("nand", 25, 7);
        Part n5 = d.add("nand", 32, 18);
        Part n6 = d.add("nand", 40, 14);
        Part n7 = d.add("nand", 40, 23);
        Part n8 = d.add("nand", 47, 18);
        Part n9 = d.add("nand", 40, 30);
        Part s = d.add("pin_out", 53, 12).label("S");
        Part co = d.add("pin_out", 53, 26).label("CO");
        d.wire(a, "P", n1, "A").wire(b, "P", n1, "B").wire(a, "P", n2, "A").wire(n1, "Y", n2, "B")
                .wire(n1, "Y", n3, "A").wire(b, "P", n3, "B").wire(n2, "Y", n4, "A").wire(n3, "Y", n4, "B")
                .wire(n4, "Y", n5, "A").wire(c, "P", n5, "B").wire(n4, "Y", n6, "A").wire(n5, "Y", n6, "B")
                .wire(n5, "Y", n7, "A").wire(c, "P", n7, "B").wire(n6, "Y", n8, "A").wire(n7, "Y", n8, "B")
                .wire(n8, "Y", s, "P").wire(n5, "Y", n9, "A").wire(n1, "Y", n9, "B").wire(n9, "Y", co, "P");
        return d.design;
    }

    private static Design adder4() {
        Draft d = draft("4-bit adder", 1);
        Part a = d.add("dial", 1, 4).label("a").param(5);
        Part b = d.add("dial", 1, 20).label("b").param(9);
        Part sa = d.add("split8", 8, 1);
        Part sb = d.add("split8", 8, 18);
        Part sum = d.add("merge8", 38, 6);
        Part hex = d.add("hex", 48, 12);
        d.wire(a, "Y", sa, "D").wire(b, "Y", sb, "D").wire(sum, "D", hex, "A");
        for (int i = 0; i < 4; i++) {
            Part fa = d.add("chip:" + PREFIX + "full_adder", 24, 1 + i * 8).label("bit " + i);
            d.tag(sa, "" + i, "a" + i).tag(sb, "" + i, "b" + i).tag(fa, "A", "a" + i).tag(fa, "B", "b" + i);
            if (i > 0) {
                d.tag(fa, "CI", "c" + i);
            }
            d.tag(fa, "S", "s" + i).tag(fa, "CO", "c" + (i + 1)).tag(sum, "" + i, "s" + i);
        }
        d.tag(sum, "4", "c4");
        return d.design;
    }

    /** Every flip-flop halves the frequency of the one before it. */
    private static Design counter4() {
        Draft d = draft("4-bit counter", 1);
        Part sw = d.add("switch", 1, 7).label("run");
        Part clk = d.add("clock", 6, 6).param(5);
        Part sum = d.add("merge8", 34, 17);
        Part hex = d.add("hex", 46, 24);
        d.wire(sw, "Y", clk, "EN");
        Part before = clk;
        for (int i = 0; i < 4; i++) {
            Part bit = d.add("dff", 14 + i * 10, 5).label("bit " + i);
            d.wire(bit, "/Q", bit, "D").wire(before, i == 0 ? "CLK" : "/Q", bit, "CLK");
            before = bit;
        }
        for (int i = 3; i >= 0; i--) {
            d.wire(d.design.parts.get(4 + i), "Q", sum, "" + i);
        }
        d.wire(sum, "D", hex, "A");
        return d.design;
    }

    private static Part chip(Draft d, String id, int x, int y, String label) {
        return d.add("chip:" + PREFIX + id, x, y).label(label);
    }

    /**
     * One bit of memory from NAND gates. The first latch follows the input while the clock is low, the
     * second one takes over when it rises, so the output changes exactly once per clock.
     */
    private static Design bitRegister() {
        Draft d = draft("1-bit register", 1);
        Part in = d.add("pin_in", 1, 4).label("D");
        Part en = d.add("pin_in", 1, 11).label("EN");
        Part clk = d.add("pin_in", 1, 29).label("CLK");
        // keep the old bit unless EN is set
        Part take = d.add("nand", 9, 4);
        Part off = d.add("not", 6, 14);
        Part keep = d.add("nand", 13, 14);
        Part next = d.add("nand", 18, 6).label("next");
        // first latch
        Part low = d.add("not", 9, 28);
        Part a = d.add("nand", 25, 5);
        Part b = d.add("nand", 25, 14);
        Part q1 = d.add("nand", 32, 5);
        Part n1 = d.add("nand", 32, 14).label("first");
        // second latch
        Part e = d.add("nand", 39, 5);
        Part f = d.add("nand", 39, 14);
        Part q2 = d.add("nand", 46, 5);
        Part n2 = d.add("nand", 46, 14).label("second");
        Part q = d.add("pin_out", 53, 6).label("Q");
        d.wire(in, "P", take, "A").wire(en, "P", take, "B").wire(en, "P", off, "A").wire(off, "Y", keep, "A")
                .wire(take, "Y", next, "A").wire(keep, "Y", next, "B")
                .wire(next, "Y", a, "A").wire(a, "Y", b, "A").wire(a, "Y", q1, "A").wire(b, "Y", n1, "B")
                .wire(q1, "Y", n1, "A").wire(n1, "Y", q1, "B")
                .wire(q1, "Y", e, "A").wire(n1, "Y", f, "A").wire(e, "Y", q2, "A").wire(f, "Y", n2, "B")
                .wire(q2, "Y", n2, "A").wire(n2, "Y", q2, "B").wire(q2, "Y", q, "P")
                .wire(clk, "P", low, "A").wire(low, "Y", a, "B").wire(low, "Y", b, "B")
                .wire(clk, "P", e, "B").wire(clk, "P", f, "B").wire(q2, "Y", keep, "B");
        return d.design;
    }

    private static Design register8() {
        Draft d = draft("8-bit register", 1);
        Part in = d.add("pin_in8", 1, 10).label("D");
        Part en = d.add("pin_in", 1, 23).label("EN");
        Part clk = d.add("pin_in", 1, 27).label("CLK");
        Part split = d.add("split8", 5, 3);
        Part sum = d.add("merge8", 50, 3);
        Part out = d.add("pin_out8", 52, 24).label("Q");
        d.wire(in, "P", split, "D").wire(sum, "D", out, "P").tag(en, "P", "en").tag(clk, "P", "clk");
        for (int i = 0; i < 8; i++) {
            Part bit = chip(d, "bit_register", 20 + i / 4 * 15, 3 + i % 4 * 8, "bit " + i);
            d.tag(split, "" + i, "d" + i).tag(bit, "D", "d" + i).tag(bit, "EN", "en").tag(bit, "CLK", "clk")
                    .tag(bit, "Q", "q" + i).tag(sum, "" + i, "q" + i);
        }
        return d.design;
    }

    /** One bit of an arithmetic unit. S1 S0: 00 add, 01 subtract, 10 AND, 11 OR. */
    private static Design aluSlice() {
        Draft d = draft("ALU slice", 1);
        Part a = d.add("pin_in", 1, 5).label("A");
        Part b = d.add("pin_in", 1, 10).label("B");
        Part ci = d.add("pin_in", 1, 15).label("CI");
        Part s0 = d.add("pin_in", 1, 23).label("S0");
        Part s1 = d.add("pin_in", 1, 30).label("S1");
        Part flip = d.add("xor", 11, 9).label("minus");
        Part add = chip(d, "full_adder", 22, 6, "sum");
        Part and = d.add("and", 22, 16);
        Part or = d.add("or", 22, 23);
        Part logic = d.add("mux", 33, 18);
        Part pick = d.add("mux", 43, 10);
        Part y = d.add("pin_out", 52, 12).label("Y");
        Part co = d.add("pin_out", 52, 5).label("CO");
        d.wire(a, "P", add, "A").wire(b, "P", flip, "A").wire(s0, "P", flip, "B").wire(flip, "Y", add, "B").wire(ci, "P", add, "CI")
                .wire(a, "P", and, "A").wire(b, "P", and, "B").wire(a, "P", or, "A").wire(b, "P", or, "B")
                .wire(and, "Y", logic, "A").wire(or, "Y", logic, "B").wire(s0, "P", logic, "S")
                .wire(add, "S", pick, "A").wire(logic, "Y", pick, "B").wire(s1, "P", pick, "S")
                .wire(pick, "Y", y, "P").wire(add, "CO", co, "P");
        return d.design;
    }

    private static Design gateAlu() {
        Draft d = draft("8-bit ALU", 2);
        Part a = d.add("pin_in8", 2, 12).label("A");
        Part b = d.add("pin_in8", 2, 32).label("B");
        Part s0 = d.add("pin_in", 2, 46).label("S0");
        Part s1 = d.add("pin_in", 2, 50).label("S1");
        Part sa = d.add("split8", 10, 5);
        Part sb = d.add("split8", 10, 25);
        Part sum = d.add("merge8", 74, 20);
        Part y = d.add("pin_out8", 88, 27).label("Y");
        Part co = d.add("pin_out", 88, 50).label("CO");
        d.wire(a, "P", sa, "D").wire(b, "P", sb, "D").tag(s0, "P", "s0").tag(s1, "P", "s1").wire(sum, "D", y, "P");
        for (int i = 0; i < 8; i++) {
            Part bit = chip(d, "alu_slice", 32 + i / 4 * 21, 5 + i % 4 * 14, "bit " + i);
            d.tag(sa, "" + i, "a" + i).tag(sb, "" + i, "b" + i).tag(bit, "A", "a" + i).tag(bit, "B", "b" + i)
                    // subtracting is adding the inverse and one
                    .tag(bit, "CI", i == 0 ? "s0" : "c" + i).tag(bit, "S0", "s0").tag(bit, "S1", "s1")
                    .tag(bit, "Y", "y" + i).tag(sum, "" + i, "y" + i);
            if (i < 7) {
                d.tag(bit, "CO", "c" + (i + 1));
            } else {
                d.wire(bit, "CO", co, "P");
            }
        }
        return d.design;
    }

    /** Switches on exactly one of eight lines. */
    private static Design decoder3() {
        Draft d = draft("3-bit decoder", 1);
        Part in = d.add("pin_in4", 1, 14).label("A");
        Part split = d.add("split4", 6, 11);
        d.wire(in, "P", split, "D");
        for (int i = 0; i < 3; i++) {
            Part not = d.add("not", 22, 3 + i * 5);
            d.tag(split, "" + i, "a" + i).tag(not, "A", "a" + i).tag(not, "Y", "/a" + i);
        }
        for (int i = 0; i < 4; i++) {
            Part low = d.add("and", 22, 18 + i * 4);
            d.tag(low, "A", (i & 1) != 0 ? "a0" : "/a0").tag(low, "B", (i & 2) != 0 ? "a1" : "/a1").tag(low, "Y", "low" + i);
        }
        for (int i = 0; i < 8; i++) {
            Part line = d.add("and", 40, 2 + i * 4);
            Part out = d.add("pin_out", 51, 3 + i * 4).label("" + i);
            d.tag(line, "A", "low" + (i & 3)).tag(line, "B", (i & 4) != 0 ? "a2" : "/a2").wire(line, "Y", out, "P");
        }
        return d.design;
    }

    /** Program counter: one step further on every clock, or to TO when JUMP is set. */
    private static Design gateCounter() {
        Draft d = draft("Program counter", 2);
        Part to = d.add("pin_in4", 2, 10).label("TO");
        Part jump = d.add("pin_in", 2, 20).label("JUMP");
        Part rst = d.add("pin_in", 2, 26).label("RST");
        Part clk = d.add("pin_in", 2, 32).label("CLK");
        Part split = d.add("split4", 9, 7);
        Part run = d.add("not", 9, 25);
        Part one = d.add("const1", 9, 38);
        Part sum = d.add("merge4", 82, 26);
        Part out = d.add("pin_out4", 91, 29).label("PC");
        d.wire(to, "P", split, "D").tag(jump, "P", "jump").wire(rst, "P", run, "A").tag(run, "Y", "run").tag(clk, "P", "clk")
                .tag(one, "Y", "1").wire(sum, "D", out, "P");
        for (int i = 0; i < 4; i++) {
            int y = 4 + i * 15;
            Part next = i == 0 ? d.add("not", 28, y) : d.add("xor", 28, y).label("+1");
            Part pick = d.add("mux", 40, y);
            Part and = d.add("and", 51, y + 1);
            Part bit = chip(d, "bit_register", 64, y + 1, "bit " + i);
            d.tag(split, "" + i, "to" + i).tag(next, "A", "q" + i).wire(next, "Y", pick, "A").tag(pick, "B", "to" + i)
                    .tag(pick, "S", "jump").wire(pick, "Y", and, "A").tag(and, "B", "run").wire(and, "Y", bit, "D")
                    .tag(bit, "EN", "1").tag(bit, "CLK", "clk").tag(bit, "Q", "q" + i).tag(sum, "" + i, "q" + i);
            if (i > 0) {
                d.tag(next, "B", i == 1 ? "q0" : "c" + i);
            }
            if (i > 1) {
                // all lower bits are one: carry into this bit
                Part carry = d.add("and", 28, y + 6);
                d.tag(carry, "A", i == 2 ? "q0" : "c2").tag(carry, "B", "q" + (i - 1)).tag(carry, "Y", "c" + i);
            }
        }
        return d.design;
    }

    /** Instructions of {@link #gateCpu}: high half of the byte. */
    private static final int LDA = 0, LDB = 1, ADDA = 2, SUBB = 3, SHOW = 4, GOTO = 5, GOTO_C = 6, SIGNAL = 7;

    /**
     * A processor in which even the program memory is made of gates: eight constants that take turns on
     * one shared line. The program counts through the Fibonacci numbers.
     */
    private static Design gateCpu() {
        int[][] program = {{LDA, 1}, {LDB, 0}, {SHOW, 0}, {ADDA, 0}, {GOTO_C, 7}, {SUBB, 0}, {GOTO, 2}, {SIGNAL, 0}};
        String[] names = {"A = ", "B = ", "A = A + B", "B = A - B", "show A", "go to ", "carry: ", "signal"};
        Draft d = draft("Processor from gates", 2);
        // program memory
        for (int i = 0; i < 8; i++) {
            int y = 4 + i * 5;
            int op = program[i][0];
            boolean number = names[op].endsWith(" ");
            Part cell = d.add("const8", 3, y).param(op << 4 | program[i][1])
                    .label(i + ": " + names[op] + (number ? program[i][1] : ""));
            Part gate = d.add("tri8", 14, y);
            d.wire(cell, "Y", gate, "A").tag(gate, "EN", "line" + i).tag(gate, "Y", "code");
        }
        // clock and reset
        Part run = d.add("switch", 2, 48).label("stop");
        Part go = d.add("not", 8, 47);
        Part clk = d.add("clock", 15, 47).param(4);
        Part up = d.add("const1", 2, 55);
        Part wake = d.add("delay", 8, 54).param(10);
        Part cold = d.add("not", 15, 54);
        Part again = d.add("button", 8, 60).label("restart");
        Part reset = d.add("or", 24, 55);
        d.wire(run, "Y", go, "A").wire(go, "Y", clk, "EN").tag(clk, "CLK", "clk")
                .wire(up, "Y", wake, "A").wire(wake, "Y", cold, "A").wire(cold, "Y", reset, "A").wire(again, "Y", reset, "B")
                .tag(reset, "Y", "reset");
        // which line, which instruction
        Part pc = chip(d, "gate_counter", 31, 4, "program counter");
        Part line = chip(d, "decoder3", 42, 3, "line");
        Part nib = d.add("nibbles", 31, 24);
        Part op = chip(d, "decoder3", 42, 19, "instruction");
        d.tag(pc, "TO", "arg").tag(pc, "JUMP", "jump").tag(pc, "RST", "reset").tag(pc, "CLK", "clk").wire(pc, "PC", line, "A")
                .tag(nib, "D", "code").tag(nib, "LO", "arg").wire(nib, "HI", op, "A");
        String[] kinds = {"lda", "ldb", "add", "sub", "show", "goto", "gotoc", "signal"};
        for (int i = 0; i < 8; i++) {
            d.tag(line, "" + i, "line" + i).tag(op, "" + i, kinds[i]);
        }
        // steering
        Part writeA = d.add("or", 59, 3);
        Part writeB = d.add("or", 59, 9);
        Part number = d.add("or", 59, 15);
        Part ifCarry = d.add("and", 59, 21);
        Part jump = d.add("or", 59, 27);
        d.tag(writeA, "A", "lda").tag(writeA, "B", "add").tag(writeA, "Y", "write A")
                .tag(writeB, "A", "ldb").tag(writeB, "B", "sub").tag(writeB, "Y", "write B")
                .tag(number, "A", "lda").tag(number, "B", "ldb").tag(number, "Y", "number")
                .tag(ifCarry, "A", "gotoc").tag(ifCarry, "B", "carry").tag(ifCarry, "Y", "goto if")
                .tag(jump, "A", "goto").tag(jump, "B", "goto if").tag(jump, "Y", "jump");
        // data path
        Part low = d.add("const8", 29, 46).param(15);
        Part arg = d.add("and8", 36, 44).label("number");
        Part a = chip(d, "register8", 36, 36, "A");
        Part b = chip(d, "register8", 59, 36, "B");
        Part zero = d.add("const1", 50, 57).param(0);
        Part alu = chip(d, "gate_alu", 59, 48, "add, subtract");
        Part pick = d.add("mux8", 78, 47);
        Part carry = chip(d, "bit_register", 78, 57, "carry");
        d.tag(arg, "A", "code").wire(low, "Y", arg, "B").tag(arg, "Y", "arg8")
                .tag(a, "D", "data").tag(a, "EN", "write A").tag(a, "CLK", "clk").tag(a, "Q", "A")
                .tag(b, "D", "data").tag(b, "EN", "write B").tag(b, "CLK", "clk").tag(b, "Q", "B")
                .tag(alu, "A", "A").tag(alu, "B", "B").tag(alu, "S0", "sub").wire(zero, "Y", alu, "S1")
                .wire(alu, "Y", pick, "A").tag(pick, "B", "arg8").tag(pick, "S", "number").tag(pick, "Y", "data")
                .tag(alu, "CO", "co").tag(carry, "D", "co").tag(carry, "EN", "add").tag(carry, "CLK", "clk").tag(carry, "Q", "carry");
        // front panel
        Part shown = chip(d, "register8", 80, 26, "display");
        Part hex = d.add("hex", 90, 28).label("result");
        Part hexA = d.add("hex", 82, 4).label("A");
        Part hexB = d.add("hex", 82, 8).label("B");
        Part led = d.add("led", 82, 13).param(1).label("carry");
        Part done = d.add("and", 80, 17);
        Part rs = d.add("rs_out", 90, 18).label("signal");
        d.tag(shown, "D", "A").tag(shown, "EN", "show").tag(shown, "CLK", "clk").wire(shown, "Q", hex, "A")
                .tag(hexA, "A", "A").tag(hexB, "A", "B").tag(led, "A", "carry")
                .tag(done, "A", "signal").tag(done, "B", "clk").wire(done, "Y", rs, "A");
        return d.design;
    }

    // processor

    private static Part program(Part mcu, String source) {
        Assembler.Result r = Assembler.assemble(source);
        if (!r.ok()) {
            throw new IllegalStateException("line " + r.errorLine() + ": " + r.error());
        }
        return mcu.text(source).data(r.code());
    }

    public static Part wrench(Part mcu, String source) {
        Wrench.Result r = Wrench.compile(source);
        if (!r.ok()) {
            throw new IllegalStateException("line " + r.errorLine() + ": " + r.error());
        }
        return mcu.text(Wrench.HEADER + source).data(r.code());
    }

    /** Also printed in the handbook. */
    public static final String TANK_PROGRAM = """
            # keep the tank between 20 and 90
            forever
              level = input 0
              output 1 = level
              if level < 20
                output 0 = 1    # pump on
              end
              if level > 90
                output 0 = 0    # pump off
              end
              wait 1 second
            end
            """;

    private static Design tankProgram() {
        Draft d = draft("Tank program", 1);
        Part mcu = wrench(d.add("mcu", 14, 6), TANK_PROGRAM);
        Part level = d.add("sensor", 3, 6).param(1 << 3).label("tank");
        Part bits = d.add("split8", 27, 4);
        Part led = d.add("led", 38, 4).param(2);
        Part pump = d.add("rs_out", 38, 9).label("pump");
        Part show = d.add("hex", 28, 26);
        d.wire(level, "Y", mcu, "IN0").wire(mcu, "OUT0", bits, "D").wire(mcu, "OUT1", show, "A")
                .wire(bits, "0", led, "A").wire(bits, "0", pump, "A");
        return d.design;
    }

    private static Design reactionGame() {
        Draft d = draft("Reaction game", 1);
        Part kb = d.add("keyboard", 2, 4);
        Part strobe = d.add("merge8", 10, 12);
        Part mcu = wrench(d.add("mcu", 20, 6), """
                # press any key as soon as you see GO!
                forever
                  print line, "WAIT...", line
                  early = 0
                  repeat random mod 60 + 40 times
                    if key > 0
                      early = 1
                    end
                    wait 1 tick
                  end
                  if early == 1
                    print "TOO EARLY!", line
                  else
                    play
                  end
                  wait 3 seconds
                end

                define play
                  print "GO!", line
                  score = 0
                  while score < 100 and key == 0
                    wait 1 tick
                    score = score + 1
                  end
                  output 0 = score
                  if score < 100
                    print "TICKS: ", score, line
                  else
                    print "ASLEEP?", line
                  end
                end
                """);
        Part term = d.add("terminal", 36, 6);
        Part hex = d.add("hex", 36, 16);
        d.wire(kb, "K", mcu, "IN0").wire(kb, "STB", strobe, "0").wire(strobe, "D", mcu, "IN1")
                .wire(mcu, "OUT2", term, "D").wire(mcu, "STB", term, "WR").wire(mcu, "OUT0", hex, "A");
        return d.design;
    }

    /** Also printed in the handbook. */
    public static final String PASSWORD_PROGRAM = """
            table secret = "BRASS"
            list typed 5

            forever
              print line, "PASSWORD: "
              for i = 0 to 4
                typed[i] = next_key()
                print "*"
              end
              if correct()
                print line, "OPEN"
                open_door 3
              else
                print line, "WRONG"
              end
            end

            define next_key
              k = 0
              while k == 0
                wait 1 tick
                k = key
              end
              if k >= 'a'       # small letters count too
                k = k - 32
              end
              return k
            end

            define correct
              for i = 0 to 4
                if typed[i] != secret[i]
                  return 0
                end
              end
              return 1
            end

            define open_door long
              output 0 = 1
              wait long seconds
              output 0 = 0
            end
            """;

    private static Design passwordDoor() {
        Draft d = draft("Password door", 1);
        Part kb = d.add("keyboard", 2, 4);
        Part strobe = d.add("merge8", 10, 12);
        Part mcu = wrench(d.add("mcu", 20, 6), PASSWORD_PROGRAM);
        Part term = d.add("terminal", 36, 6);
        Part bits = d.add("split8", 34, 18);
        Part led = d.add("led", 44, 18).param(1);
        Part door = d.add("rs_out", 44, 23).label("door");
        d.wire(kb, "K", mcu, "IN0").wire(kb, "STB", strobe, "0").wire(strobe, "D", mcu, "IN1")
                .wire(mcu, "OUT2", term, "D").wire(mcu, "STB", term, "WR").wire(mcu, "OUT0", bits, "D")
                .wire(bits, "0", led, "A").wire(bits, "0", door, "A");
        return d.design;
    }

    private static Design hello() {
        Draft d = draft("Hello", 0);
        Part mcu = wrench(d.add("mcu", 6, 6), """
                # prints a greeting, then counts seconds
                print "HELLO, ENGINEER!", line
                seconds_up = 0
                forever
                  wait 1 second
                  seconds_up = seconds_up + 1
                  output 0 = seconds_up   # shown on the hex display
                  print "."
                end
                """);
        Part term = d.add("terminal", 21, 11);
        Part hex = d.add("hex", 21, 6);
        d.wire(mcu, "OUT0", hex, "A").wire(mcu, "OUT2", term, "D").wire(mcu, "STB", term, "WR");
        return d.design;
    }

    private static Design typewriter() {
        Draft d = draft("Typewriter", 0);
        Part kb = d.add("keyboard", 4, 7);
        Part term = d.add("terminal", 20, 7);
        Part hex = d.add("hex", 20, 15);
        d.wire(kb, "K", term, "D").wire(kb, "STB", term, "WR").wire(kb, "K", hex, "A");
        return d.design;
    }

    /** Real interactive CLI shell on MCU: reads live grid power (PWRV/PWRL/PWRO) and switches bulbs (PACT). */
    private static Design powerTerminal() {
        Draft d = draft("Power terminal", 1);
        Part kb = d.add("keyboard", 2, 4);
        Part stb8 = d.add("merge8", 10, 12);
        Part run = d.add("const1", 2, 24).param(1);
        Part mcu = program(d.add("mcu", 20, 6), """
                ; Interactive Power Shell: P=power report, O=bulb on, F=bulb off, H=help
                        mov  r0, banner
                        call prints
                loop:   in   r1, 1          ; keyboard strobe
                        cmp  r1, 0
                        jz   idle
                        getc r0             ; read ASCII key
                        putc r0             ; echo key
                        cmp  r0, 'p'
                        jz   do_pwr
                        cmp  r0, 'P'
                        jz   do_pwr
                        cmp  r0, 'o'
                        jz   do_on
                        cmp  r0, 'O'
                        jz   do_on
                        cmp  r0, 'f'
                        jz   do_off
                        cmp  r0, 'F'
                        jz   do_off
                        cmp  r0, 'h'
                        jz   do_help
                        cmp  r0, 'H'
                        jz   do_help
                        cmp  r0, 10
                        jz   do_nl
                        jmp  idle
                do_help:
                        mov  r0, helpmsg
                        call prints
                        jmp  idle
                do_pwr:
                        pwrv r3
                        out  0, r3
                        mov  r0, vlbl
                        call prints
                        mov  r6, r3
                        call printnum
                        pwrl r4
                        mov  r0, blbl
                        call prints
                        mov  r6, r4
                        call printnum
                        pwro r5
                        mov  r0, wlbl
                        call prints
                        mov  r7, r5         ; the reading is a quarter of the watts
                        mov  r2, 25
                        div  r7, r2         ; so 25 of it are a hundred watts
                        mov  r6, r5
                        mov  r2, 25
                        mod  r6, r2
                        mov  r2, 4
                        mul  r6, r2         ; and the rest is below a hundred
                        cmp  r7, 0
                        jz   pw_rest
                        cmp  r7, 10
                        jc   pw_100
                        mov  r2, '1'
                        putc r2
                        sub  r7, 10
                pw_100: add  r7, '0'
                        putc r7
                pw_rest:
                        call pn_tens
                        mov  r0, prompt
                        call prints
                        jmp  idle
                do_on:
                        mov  r2, 1
                        pact r2
                        out  1, r2
                        mov  r0, onmsg
                        call prints
                        jmp  idle
                do_off:
                        mov  r2, 0
                        pact r2
                        out  1, r2
                        mov  r0, offmsg
                        call prints
                        jmp  idle
                do_nl:
                        mov  r0, prompt
                        call prints
                idle:   wait 1
                        jmp  loop

                ; print null-terminated string at data offset r0
                prints: lpm  r7, [r0]
                        cmp  r7, 0
                        jz   ps_end
                        putc r7
                        inc  r0
                        jmp  prints
                ps_end: ret

                ; print unsigned decimal in r6 (0..255)
                printnum:
                        mov  r7, r6
                        mov  r2, 100
                        div  r7, r2
                        cmp  r7, 0
                        jz   pn_tens
                        add  r7, '0'
                        putc r7
                        mov  r2, 100
                        mod  r6, r2
                pn_tens:
                        mov  r7, r6
                        mov  r2, 10
                        div  r7, r2
                        add  r7, '0'
                        putc r7
                        mov  r2, 10
                        mod  r6, r2
                        add  r6, '0'
                        putc r6
                        ret

                banner:  .data "COPPERLOGIC OS", 10, "> ", 0
                prompt:  .data 10, "> ", 0
                helpmsg: .data 10, "P:PWR O:ON F:OFF H:HELP", 10, "> ", 0
                vlbl:    .data 10, "V=", 0
                blbl:    .data " B=", 0
                wlbl:    .data "% W=", 0
                onmsg:   .data 10, "BULB ON", 10, "> ", 0
                offmsg:  .data 10, "BULB OFF", 10, "> ", 0
                """);
        Part term = d.add("terminal", 36, 6);
        Part hex = d.add("hex", 36, 16);
        Part state = d.add("probe", 36, 22).label("bulb");
        d.wire(kb, "K", mcu, "IN0").wire(kb, "STB", stb8, "0").wire(stb8, "D", mcu, "IN1")
                .wire(run, "Y", mcu, "RUN")
                .wire(mcu, "OUT2", term, "D").wire(mcu, "STB", term, "WR")
                .wire(mcu, "OUT0", hex, "A").wire(mcu, "OUT1", state, "A");
        return d.design;
    }

    private static Design bouncingDot() {
        Draft d = draft("Bouncing dot", 0);
        Part mcu = program(d.add("mcu", 3, 6), """
                ; r0,r1 position   r2,r3 direction
                        mov  r0, 5
                        mov  r1, 20
                        mov  r2, 1
                        mov  r3, 1
                loop:   out  0, r0
                        out  1, r1
                        mov  r4, 1
                        out  2, r4       ; draw
                        wait 1
                        mov  r4, 0
                        out  2, r4       ; erase
                        add  r0, r2
                        jz   fx
                        cmp  r0, 63
                        jne  y
                fx:     not  r2
                        inc  r2          ; negate
                y:      add  r1, r3
                        jz   fy
                        cmp  r1, 63
                        jne  loop
                fy:     not  r3
                        inc  r3
                        jmp  loop
                """);
        Part split = d.add("split8", 13, 2);
        Part px = d.add("pixels", 24, 6);
        d.wire(mcu, "OUT0", px, "X").wire(mcu, "OUT1", px, "Y").wire(mcu, "OUT2", split, "D")
                .wire(split, "0", px, "ON").wire(mcu, "STB", px, "WR");
        return d.design;
    }

    private static final String PONG_PROGRAM = """
            # PONG against the computer, first to 5
            # W up, S down, any other key stops
            table digits = 7,5,5,5,7, 2,2,2,2,2, 7,1,7,4,7,
              7,1,7,1,7, 5,5,7,1,1, 7,4,7,1,7

            forever
              mine = 0
              theirs = 0
              new_field
              any_key
              while mine < 5 and theirs < 5
                serve
                while playing == 1
                  wait 1 tick
                  steer
                  think
                  move_ball
                  if hits > 5       # long rallies get faster
                    move_ball
                  end
                end
              end
              game_over
            end

            define new_field
              output 2 = 2          # clears the screen
              output 2 = 0
              box 0, 8, 64, 1, 1
              me = 31
              you = 31
              box 2, me, 2, 10, 1
              box 60, you, 2, 10, 1
              scores
            end

            define any_key
              while key == 0
                wait 1 tick
              end
            end

            define scores
              digit 20, mine
              digit 41, theirs
            end

            define serve
              scores
              bx = 31
              by = 20 + random mod 30
              up = random mod 2
              slope = 1
              hits = 0
              going = 0
              playing = 1
              box bx, by, 2, 2, 1
              wait 15 ticks
            end

            # the player's paddle keeps going until another key
            define steer
              k = key
              if k > 0
                going = 0
                if k == 'w' or k == 'W'
                  going = 1
                end
                if k == 's' or k == 'S'
                  going = 2
                end
              end
              repeat 2 times      # twice as fast as the computer
                me = slide(2, me, going)
              end
            end

            # the computer looks late and is sometimes lazy
            define think
              way = 0
              if right == 1 and bx > 22 and random mod 5 > 0
                if by < you + 3
                  way = 1
                end
                if by > you + 6
                  way = 2
                end
              end
              you = slide(60, you, way)
            end

            define slide x, top, to_where
              if to_where == 1 and top > 9
                top = top - 1
                box x, top, 2, 1, 1
                box x, top + 10, 2, 1, 0
              end
              if to_where == 2 and top < 54
                box x, top, 2, 1, 0
                box x, top + 10, 2, 1, 1
                top = top + 1
              end
              return top
            end

            define move_ball
              if playing == 0
                return
              end
              box bx, by, 2, 2, 0
              if up == 1
                if by < 9 + slope
                  up = 0
                else
                  by = by - slope
                end
              else
                if by + slope > 62
                  up = 1
                else
                  by = by + slope
                end
              end
              if right == 1
                bx = bx + 1
                if bx == 58
                  bounce you
                end
                if bx == 62
                  mine = mine + 1
                  right = 0
                  playing = 0
                end
              else
                bx = bx - 1
                if bx == 4
                  bounce me
                end
                if bx == 0
                  theirs = theirs + 1
                  right = 1       # the next ball goes to the computer
                  playing = 0
                end
              end
              if playing == 1
                box bx, by, 2, 2, 1
              end
            end

            # the edge of a paddle sends the ball off steeply
            define bounce top
              if by + 1 >= top and by < top + 10
                right = 1 - right
                hits = hits + 1
                spot = by + 1 - top
                slope = 1
                if spot < 3
                  up = 1
                  slope = 2
                end
                if spot > 7
                  up = 0
                  slope = 2
                end
                if spot == 5
                  slope = 0
                end
              end
            end

            define game_over
              repeat 6 times
                box 20, 1, 24, 5, 0
                wait 5 ticks
                scores
                wait 5 ticks
              end
              any_key
            end

            define digit x, n
              for row = 0 to 4
                v = digits[n * 5 + row]
                dot x, row + 1, v / 4
                dot x + 1, row + 1, v / 2 mod 2
                dot x + 2, row + 1, v mod 2
              end
            end

            define box x, y, w, h, lit
              for j = y to y + h - 1
                for i = x to x + w - 1
                  dot i, j, lit
                end
              end
            end

            define dot x, y, lit
              output 0 = x
              output 1 = y
              output 2 = lit
            end
            """;

    private static Design pong() {
        Draft d = draft("Pong", 1);
        Part kb = d.add("keyboard", 2, 4);
        Part strobe = d.add("merge8", 10, 12);
        Part mcu = wrench(d.add("mcu", 20, 6), PONG_PROGRAM).param(Sim.MAX_INSTRUCTIONS);
        Part split = d.add("split8", 32, 16);
        Part px = d.add("pixels", 44, 6);
        d.wire(kb, "K", mcu, "IN0").wire(kb, "STB", strobe, "0").wire(strobe, "D", mcu, "IN1")
                .wire(mcu, "OUT0", px, "X").wire(mcu, "OUT1", px, "Y").wire(mcu, "OUT2", split, "D")
                .wire(split, "0", px, "ON").wire(split, "1", px, "CLR").wire(mcu, "STB", px, "WR");
        return d.design;
    }

    private static Design factoryBrain() {
        Draft d = draft("Factory brain", 1);
        Part store = d.add("sensor", 3, 5).param(0).label("store");
        Part speed = d.add("dial", 3, 11).param(96).label("rpm");
        Part mcu = program(d.add("mcu", 14, 5), """
                ; runs the machine until the store is full,
                ; starts again when it is half empty
                .const FULL 90
                .const LOW  50
                start:  mov  r7, run
                        call print
                busy:   in   r1, 1
                        out  1, r1       ; speed from the dial
                        wait 10
                        in   r0, 0
                        out  0, r0
                        cmp  r0, FULL
                        jb   busy
                        mov  r1, 0
                        out  1, r1       ; stop
                        mov  r7, stop
                        call print
                idle:   wait 10
                        in   r0, 0
                        out  0, r0
                        cmp  r0, LOW
                        jae  idle
                        jmp  start
                print:  lpm  r6, [r7]
                        cmp  r6, 0
                        jz   done
                        out  2, r6
                        inc  r7
                        jmp  print
                done:   ret
                run:    .data "RUNNING", 10, 0
                stop:   .data "STORE FULL", 10, 0
                """);
        Part hex = d.add("hex", 32, 2);
        Part motor = d.add("speed_out", 32, 8);
        Part term = d.add("terminal", 32, 16);
        d.wire(store, "Y", mcu, "IN0").wire(speed, "Y", mcu, "IN1").wire(mcu, "OUT0", hex, "A")
                .wire(mcu, "OUT1", motor, "RPM").wire(mcu, "OUT2", term, "D").wire(mcu, "STB", term, "WR");
        return d.design;
    }

    // the computer

    // instruction kinds of the computer: high nibble of the first ROM
    private static final int IMM = 0x10, MEM = 0x20, STORE = 0x30, JMP = 0x40, JC = 0x50, JZ = 0x60, PRINT = 0x70, FLIP = 0x80;
    // arithmetic operations of alu8: low nibble
    private static final int ADD = 0, SUB = 1, LOAD = 8;

    /**
     * An 8-bit computer without the ready-made processor: program counter, two program ROMs, RAM,
     * accumulator, flags and a decoder. It prints the Fibonacci numbers and flips a redstone output
     * after every run.
     */
    private static Design computer() {
        int a = 0, b = 1, sum = 2, tens = 3, hundreds = 4, n = 5;
        int[][] code = {
                {IMM | LOAD, 0}, {STORE, a}, {IMM | LOAD, 1}, {STORE, b},
                // 4: next number, split into digits
                {MEM | LOAD, a}, {STORE, n}, {IMM | LOAD, 0}, {STORE, hundreds}, {STORE, tens},
                // 9: hundreds
                {MEM | LOAD, n}, {IMM | SUB, 100}, {JC, 17}, {STORE, n},
                {MEM | LOAD, hundreds}, {IMM | ADD, 1}, {STORE, hundreds}, {JMP, 9},
                // 17: tens
                {MEM | LOAD, n}, {IMM | SUB, 10}, {JC, 25}, {STORE, n},
                {MEM | LOAD, tens}, {IMM | ADD, 1}, {STORE, tens}, {JMP, 17},
                // 25: print without leading zeros
                {MEM | LOAD, hundreds}, {JZ, 30}, {IMM | ADD, '0'}, {PRINT, 0}, {JMP, 32},
                {MEM | LOAD, tens}, {JZ, 35},
                {MEM | LOAD, tens}, {IMM | ADD, '0'}, {PRINT, 0},
                {MEM | LOAD, n}, {IMM | ADD, '0'}, {PRINT, 0}, {IMM | LOAD, ' '}, {PRINT, 0},
                // 40: a, b = b, a + b; stop when it no longer fits into eight bits
                {MEM | LOAD, a}, {MEM | ADD, b}, {JC, 48}, {STORE, sum},
                {MEM | LOAD, b}, {STORE, a}, {MEM | LOAD, sum}, {JMP, 51},
                // 48: end of the run
                {IMM | LOAD, 10}, {PRINT, 0}, {FLIP, 53},
                // 51
                {STORE, b}, {JMP, 4},
                {JMP, 0}, {JMP, 0},
        };
        // the end of a run falls through to 51; go around it
        code[50] = new int[]{JMP, 53};
        code[53] = new int[]{FLIP, 0};
        byte[] op = new byte[code.length];
        byte[] arg = new byte[code.length];
        for (int i = 0; i < code.length; i++) {
            op[i] = (byte) code[i][0];
            arg[i] = (byte) code[i][1];
        }
        Draft d = draft("8-bit computer", 2);
        Part clk = d.add("clock", 2, 4).param(-8).label("clock");
        Part inv = d.add("not", 14, 4);
        Part pc = d.add("counter8", 6, 12).label("program counter");
        Part opRom = d.add("rom", 25, 12).label("instruction").data(op);
        Part argRom = d.add("rom", 25, 20).label("operand").data(arg);
        Part nib = d.add("nibbles", 38, 12);
        Part dec = d.add("dec4", 48, 12);
        Part kinds = d.add("split8", 60, 6).label("kind");
        Part high = d.add("split8", 60, 24).label("kind 8+");
        Part ram = d.add("ram", 8, 28).label("memory");
        Part mux = d.add("mux8", 25, 30);
        Part alu = d.add("alu8", 38, 28);
        Part en = d.add("or", 78, 4);
        Part acc = d.add("reg8", 38, 38).label("accumulator");
        Part mf = d.add("merge8", 6, 44);
        Part flags = d.add("reg8", 20, 44).label("flags");
        Part sf = d.add("split8", 34, 47);
        Part jc = d.add("and", 78, 10);
        Part jz = d.add("and", 78, 16);
        Part or1 = d.add("or", 78, 22);
        Part or2 = d.add("or", 78, 28);
        Part wr = d.add("and", 78, 34);
        Part fl = d.add("and", 78, 40);
        Part term = d.add("terminal", 60, 44).label("screen");
        Part hex = d.add("hex", 60, 52);
        Part flip = d.add("toggle", 78, 46);
        Part led = d.add("led", 88, 52).param(2);
        Part rs = d.add("rs_out", 88, 56);

        d.wire(clk, "CLK", inv, "A").tag(inv, "Y", "/clk");
        for (Part p : new Part[]{pc, ram, acc, flags}) {
            d.tag(p, "CLK", "clk");
        }
        Part t = d.add("tag", 9, 2).label("clk");
        d.wire(clk, "CLK", t, "N");
        d.tag(pc, "D", "arg").tag(pc, "LD", "jump").tag(pc, "Q", "pc")
                .tag(opRom, "A", "pc").tag(argRom, "A", "pc").tag(argRom, "Q", "arg")
                .wire(opRom, "Q", nib, "D").tag(nib, "LO", "alu op").wire(nib, "HI", dec, "A")
                .tag(dec, "LO", "kinds").tag(dec, "HI", "kinds8").tag(kinds, "D", "kinds").tag(high, "D", "kinds8");
        String[] names = {null, "imm", "mem", "store", "jmp", "jc", "jz", "print"};
        for (int i = 1; i < 8; i++) {
            d.tag(kinds, "" + i, names[i]);
        }
        d.tag(high, "0", "flip")
                .tag(ram, "A", "arg").tag(ram, "D", "acc").tag(ram, "WE", "store").tag(ram, "Q", "ram")
                .tag(mux, "A", "ram").tag(mux, "B", "arg").tag(mux, "S", "imm")
                .tag(alu, "A", "acc").tag(alu, "OP", "alu op").wire(mux, "Y", alu, "B")
                .tag(alu, "Y", "result").tag(alu, "C", "c").tag(alu, "Z", "z")
                .tag(en, "A", "imm").tag(en, "B", "mem").tag(en, "Y", "calc")
                .tag(acc, "D", "result").tag(acc, "EN", "calc").tag(acc, "Q", "acc")
                .tag(mf, "0", "c").tag(mf, "1", "z").wire(mf, "D", flags, "D").tag(flags, "EN", "calc")
                .wire(flags, "Q", sf, "D").tag(sf, "0", "carry").tag(sf, "1", "zero")
                .tag(jc, "A", "jc").tag(jc, "B", "carry").tag(jc, "Y", "j1")
                .tag(jz, "A", "jz").tag(jz, "B", "zero").tag(jz, "Y", "j2")
                .tag(or1, "A", "j1").tag(or1, "B", "j2").tag(or1, "Y", "j3")
                .tag(or2, "A", "j3").tag(or2, "B", "jmp").tag(or2, "Y", "jump")
                .tag(wr, "A", "print").tag(wr, "B", "/clk").tag(wr, "Y", "wr")
                .tag(fl, "A", "flip").tag(fl, "B", "/clk").tag(fl, "Y", "done")
                .tag(term, "D", "acc").tag(term, "WR", "wr").tag(hex, "A", "acc")
                .tag(flip, "T", "done").wire(flip, "Q", led, "A").wire(flip, "Q", rs, "A");
        return d.design;
    }

    /**
     * Modular 8-bit CPU built from Control Unit + Register File + ALU with flags (Z/C/N/V) + Flag Register + Counter + ROM.
     * Program: R0 = 5, R0 = R0 + 10 (= 15), OUT R0 -> hex, HLT -> green LED.
     */
    private static Design modularCpu() {
        Draft d = draft("Modular CPU", 2);
        Part clk = d.add("clock", 6, 2).param(2);
        Part notHlt = d.add("not", 18, 2);
        Part runClk = d.add("and", 28, 2);
        Part pc = d.add("counter8", 6, 12).label("PC");
        Part opRom = d.add("rom", 20, 12).label("OP").data(new byte[]{
                (byte) 0x1E, // 0: ALU_IMM PASS_B (R0 = 5)
                (byte) 0x10, // 1: ALU_IMM ADD    (R0 = R0 + 10 -> 15)
                (byte) 0x90, // 2: OUT            (latch result)
                (byte) 0xF0  // 3: HLT
        });
        Part argRom = d.add("rom", 20, 26).label("ARG").data(new byte[]{5, 10, 0, 0});
        Part cu = d.add("control_unit", 36, 12).label("CU");
        Part rf = d.add("reg_file", 54, 10).label("REGS");
        Part mux = d.add("mux8", 54, 30).label("B_MUX");
        Part alu = d.add("alu8_pro", 72, 10).label("ALU+");
        Part flg = d.add("flag_reg", 72, 28).label("FLAGS");
        Part outReg = d.add("reg8", 36, 36).label("OUT");
        Part hex = d.add("hex", 54, 42).label("RES");
        Part hltLed = d.add("led", 72, 46).param(2).label("HLT");
        Part r0c = d.add("const8", 6, 38).param(0);
        Part r0n = d.add("nibbles", 14, 38);
        d.wire(r0c, "Y", r0n, "D").tag(r0n, "LO", "r0");

        // Clock gating on HLT
        d.tag(cu, "HLT", "hlt").tag(notHlt, "A", "hlt").wire(notHlt, "Y", runClk, "A")
                .wire(clk, "CLK", runClk, "B").tag(runClk, "Y", "clk");
        // PC & ROMs
        d.tag(pc, "CLK", "clk").tag(pc, "D", "arg").tag(pc, "LD", "pcld").tag(pc, "Q", "pc")
                .tag(opRom, "A", "pc").tag(argRom, "A", "pc")
                .tag(opRom, "Q", "op").tag(argRom, "Q", "arg");
        // Control Unit
        d.tag(cu, "OP", "op").tag(cu, "F", "flags").tag(cu, "CLK", "clk")
                .tag(cu, "ALU", "aluop").tag(cu, "RWE", "rwe").tag(cu, "PCLD", "pcld")
                .tag(cu, "IMM", "imm").tag(cu, "OUT", "out");
        // Register File (R0 -> A, R0 -> B, write back Y -> R0)
        d.tag(rf, "RS1", "r0").tag(rf, "RS2", "r0").tag(rf, "RD", "r0")
                .tag(rf, "D", "y").tag(rf, "WE", "rwe").tag(rf, "CLK", "clk")
                .tag(rf, "A", "ra").tag(rf, "B", "rb");
        // B operand mux (RB vs ARG)
        d.tag(mux, "A", "rb").tag(mux, "B", "arg").tag(mux, "S", "imm").tag(mux, "Y", "bval");
        // ALU and Flag Register
        d.tag(alu, "A", "ra").tag(alu, "B", "bval").tag(alu, "OP", "aluop")
                .tag(alu, "Y", "y").tag(alu, "Z", "fz").tag(alu, "C", "fc")
                .tag(alu, "N", "fn").tag(alu, "V", "fv");
        d.tag(flg, "Z", "fz").tag(flg, "C", "fc").tag(flg, "N", "fn").tag(flg, "V", "fv")
                .tag(flg, "WE", "rwe").tag(flg, "CLK", "clk").tag(flg, "F", "flags");
        // Output register + Hex + Halt LED
        d.tag(outReg, "D", "ra").tag(outReg, "EN", "out").tag(outReg, "CLK", "clk")
                .wire(outReg, "Q", hex, "A");
        d.tag(hltLed, "A", "hlt");
        return d.design;
    }
}
