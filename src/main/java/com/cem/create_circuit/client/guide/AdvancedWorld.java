package com.cem.create_circuit.client.guide;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.Draft;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.Part;
import com.simibubi.create.AllBlocks;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

import java.util.List;

import static com.cem.create_circuit.client.guide.Stage.*;

/** Parts that touch the world around the board. */
final class AdvancedWorld {

    /** What the setting of a side means, see {@link com.cem.create_circuit.world.Side}. */
    private static final int BACK = 1, LEFT = 2, RIGHT = 3, TOP = 4;
    /** Modes of the sensor, shifted to where its setting keeps them. */
    private static final int FLUID = 1 << 3, LIGHT = 8 << 3;
    private static final int DARK_RED = 0xFF5A1D16, STONE = 0xFF6A6E6C, STONE_EDGE = 0xFF454A48, CABLE = 0xFF3C423E;
    private static final String[] WAVES = {"wave_1", "wave_2", "wave_3"};
    private static final int[] LANES = {RED, LIVE, GREEN, BLUE};

    private AdvancedWorld() {
    }

    static List<Topic> topics() {
        return List.of(sides(), redstoneIn(), redstoneOut(), strengthIn(), strengthOut(), linkIn(), linkOut(), linkStrength(),
                sensor(), speed(), busIn(), busOut(), msgOut(), msgIn(), codeOut(), codeIn(), course(), dataIn());
    }

    // ---- drawing

    private static ItemStack of(ItemLike item) {
        return new ItemStack(item);
    }

    private static void card(Stage s, double x, double y, double size) {
        s.item(Reg.example("lamp"), x, y, size);
    }

    /** {@link Draw#block} with the id of the part above it. */
    private static void part(Stage s, String id, String pic, double x, double y, double w, double h, String in, String out, int... values) {
        Draw.block(s, null, pic, x, y, w, h, in, out, values);
        s.text(id, x, y - h / 2 - 6, MUTED, 0.7);
    }

    /** Redstone dust between things; it glows and runs while there is a signal. */
    private static void dust(Stage s, boolean on, double... at) {
        s.wire(on ? RED : DARK_RED, at);
        if (on) {
            s.flow(26, at);
        }
    }

    /** Fifteen bars, one for each step of the strength; 60 wide. */
    private static void strength(Stage s, int value, double x, double y) {
        for (int i = 0; i < 15; i++) {
            double h = 3 + i * 0.6;
            s.box(x - 30 + i * 4, y + 6 - h, 3, h, i < value ? RED : 0xFF33211E);
        }
    }

    private static void fourBits(Stage s, int value, double x, double y) {
        for (int i = 0; i < 4; i++) {
            int bit = 3 - i;
            boolean on = (value >> bit & 1) == 1;
            double left = x - 40 + i * 20;
            s.box(left + 1, y - 8, 18, 15, 0xFF121412);
            s.box(left + 2, y - 7, 16, 13, on ? LIVE : CABLE);
            s.text(on ? "1" : "0", left + 10.5, y, on ? 0xFF121412 : MUTED, 0.9);
            s.text(Integer.toString(1 << bit), left + 10, y + 13, on ? LIVE : DIM, 0.7);
        }
    }

    private static void waves(Stage s, boolean on, double from, double y) {
        if (on) {
            double f = s.t * 1.6 % 1;
            for (int i = 0; i < 3; i++) {
                s.pic(WAVES[i], from + (i + f) * 11, y, 0.8, 0);
            }
        }
    }

    private static void tank(Stage s, double x, double y, double full) {
        s.pic("tank", x, y);
        s.column(x - 11, y - 14, 22, 28, full, BLUE);
    }

    private static void lamp(Stage s, boolean on, double x, double y, double size) {
        s.pic(on ? "lamp_on" : "lamp", x, y, size, 0);
    }

    private static void redstoneLamp(Stage s, boolean on, double x, double y, double size) {
        s.item(of(Items.REDSTONE_LAMP), x, y, size);
        if (on) {
            s.pic("lamp_on", x, y, size / 34, 0);
        }
    }

    /** The ribbon cable with its first four channels; a value may travel in one of them. */
    private static void cable(Stage s, double x0, double x1, double y, int lane, String value, double way) {
        s.box(x0, y - 12, x1 - x0, 24, CABLE);
        for (int i = 0; i < 4; i++) {
            s.box(x0, y - 9.5 + i * 5.5, x1 - x0, 2.5, i == lane || lane < 0 ? LANES[i] : DIM);
        }
        if (value != null) {
            double x = mix(x0 + 10, x1 - 10, way);
            s.box(x - 9, y - 6, 18, 12, 0xFF101412);
            s.text(value, x + 0.5, y, LIVE, 0.9);
        }
    }

    /** Runs from 0 to 15 and stays there for a moment. */
    private static int climb(Stage s) {
        return Math.min(15, (int) (s.loop(6) / 0.32));
    }

    private static double swing(Stage s, double speed) {
        return (1 - Math.cos(s.t * speed)) / 2;
    }

    // ---- boards

    private static Draft draft(String name) {
        return new Draft(name, 0, Examples.SOURCE);
    }

    private static Design clutchBoard() {
        Draft d = draft("Press switch");
        Part lever = d.add("rs_in", 3, 9).param(LEFT).label("lever");
        Part not = d.add("not", 12, 9);
        Part led = d.add("led", 24, 6).param(2);
        Part clutch = d.add("rs_out", 24, 12).param(RIGHT).label("clutch");
        d.wire(lever, "Y", not, "A").wire(not, "Y", clutch, "A").wire(lever, "Y", led, "A");
        return d.design;
    }

    private static Design doorbellBoard() {
        Draft d = draft("Hidden door");
        Part button = d.add("button", 3, 9).label("open");
        Part hold = d.add("pulse", 12, 8).param(60);
        Part led = d.add("led", 24, 6).param(2);
        Part door = d.add("rs_out", 24, 12).param(BACK).label("door");
        d.wire(button, "Y", hold, "A").wire(hold, "Y", led, "A").wire(hold, "Y", door, "A");
        return d.design;
    }

    private static Design leverSpeedBoard() {
        Draft d = draft("Lever speed");
        Part lever = d.add("rs_ain", 2, 8).param(LEFT).label("lever");
        Part times16 = d.add("byte", 10, 7);
        Part speed = d.add("speed_out", 22, 7).param(BACK);
        Part show = d.add("probe", 22, 14).label("RPM");
        d.wire(lever, "Y", times16, "HI").wire(times16, "D", speed, "RPM").wire(times16, "D", show, "A");
        return d.design;
    }

    /** A dial stands in for the lever, so that the table can be worked out. */
    private static Design timesSixteen() {
        Draft d = draft("Times 16");
        Part dial = d.add("dial", 2, 8).label("S x16");
        Part half = d.add("nibbles", 8, 7);
        Part whole = d.add("byte", 18, 7);
        Part show = d.add("probe", 27, 8).label("D");
        d.wire(dial, "Y", half, "D").wire(half, "HI", whole, "HI").wire(whole, "D", show, "A");
        return d.design;
    }

    private static Design counterBoard() {
        Draft d = draft("Parcel counter");
        Part seen = d.add("rs_in", 2, 9).param(LEFT).label("parcel");
        Part count = d.add("counter8", 9, 6);
        Part half = d.add("nibbles", 19, 7);
        Part out = d.add("rs_aout", 27, 7).param(RIGHT).label("tube");
        Part show = d.add("probe", 27, 14).label("all");
        d.wire(seen, "Y", count, "CLK").wire(count, "Q", half, "D").wire(half, "LO", out, "A").wire(count, "Q", show, "A");
        return d.design;
    }

    private static Design bySixteen() {
        Draft d = draft("By 16");
        Part dial = d.add("dial", 2, 9).label("D");
        Part half = d.add("nibbles", 8, 8);
        Part low = d.add("byte", 17, 4), high = d.add("byte", 17, 12);
        Part showLow = d.add("probe", 27, 5).label("LO"), showHigh = d.add("probe", 27, 13).label("HI");
        d.wire(dial, "Y", half, "D").wire(half, "LO", low, "LO").wire(half, "HI", high, "LO");
        d.wire(low, "D", showLow, "A").wire(high, "D", showHigh, "A");
        return d.design;
    }

    private static Design throttleBoard() {
        Draft d = draft("Wireless throttle");
        Part in = d.add("link_in", 2, 7).text("minecraft:copper_ingot|minecraft:lever").label("lever");
        Part times16 = d.add("byte", 11, 8);
        Part speed = d.add("speed_out", 22, 8).param(BACK);
        Part led = d.add("led", 22, 3).param(2);
        d.wire(in, "S", times16, "HI").wire(times16, "D", speed, "RPM").wire(in, "Y", led, "A");
        return d.design;
    }

    private static Design farTankBoard() {
        Draft d = draft("Far tank");
        Part level = d.add("sensor", 2, 7).param(BACK | FLUID).label("tank");
        Part marks = d.add("hysteresis", 10, 6).param(30 | 90 << 8);
        Part led = d.add("led", 24, 3).param(2);
        Part stop = d.add("link_out", 23, 9).text("minecraft:iron_ingot|minecraft:redstone").label("full");
        d.wire(level, "Y", marks, "A").wire(marks, "Y", led, "A").wire(marks, "Y", stop, "A");
        return d.design;
    }

    private static Design gaugeBoard() {
        Draft d = draft("Tank gauge");
        Part level = d.add("rs_ain", 3, 7).param(LEFT).label("tank");
        Part out = d.add("link_aout", 22, 7).text("minecraft:gold_ingot|minecraft:clock").label("gauge");
        Part whole = d.add("byte", 12, 12);
        Part show = d.add("probe", 22, 13);
        d.wire(level, "Y", out, "A").wire(level, "Y", whole, "LO").wire(whole, "D", show, "A");
        return d.design;
    }

    /** A dial instead of the sensor and a lamp instead of the pump. */
    private static Design pumpTrial() {
        Draft d = draft("Pump trial");
        Part level = d.add("dial", 2, 8).label("tank").param(64);
        Part marks = d.add("hysteresis", 9, 7).param(30 | 90 << 8);
        Part not = d.add("not", 18, 7);
        Part pump = d.add("led", 27, 8).param(2).label("pump");
        d.wire(level, "Y", marks, "A").wire(marks, "Y", not, "A").wire(not, "Y", pump, "A");
        return d.design;
    }

    private static Design streetLight() {
        Draft d = draft("Street light");
        Part light = d.add("sensor", 2, 8).param(TOP | LIGHT).label("sky");
        Part day = d.add("threshold", 11, 7).param(8);
        Part night = d.add("not", 19, 7);
        Part lamp = d.add("rs_out", 27, 8).param(RIGHT).label("lamp");
        Part show = d.add("probe", 11, 14);
        d.wire(light, "Y", day, "A").wire(day, ">=", night, "A").wire(night, "Y", lamp, "A").wire(light, "Y", show, "A");
        return d.design;
    }

    private static Design twoSpeeds() {
        Draft d = draft("Two speeds");
        Part slow = d.add("const8", 2, 3).param(32);
        Part fast = d.add("const8", 2, 8).param(192);
        Part pick = d.add("switch", 2, 12).label("FAST");
        Part back = d.add("switch", 2, 16).label("BACK");
        Part mux = d.add("mux8", 11, 6);
        Part speed = d.add("speed_out", 22, 7);
        Part show = d.add("probe", 22, 3).label("RPM");
        d.wire(slow, "Y", mux, "A").wire(fast, "Y", mux, "B").wire(pick, "Y", mux, "S").wire(mux, "Y", speed, "RPM")
                .wire(back, "Y", speed, "REV").wire(mux, "Y", show, "A");
        return d.design;
    }

    private static Design senderBoard() {
        Draft d = draft("Store sender");
        Part store = d.add("sensor", 3, 8).param(BACK).label("store");
        Part out = d.add("bus_out", 22, 8).param(3);
        Part show = d.add("probe", 22, 13);
        d.wire(store, "Y", out, "A").wire(store, "Y", show, "A");
        return d.design;
    }

    private static Design receiverBoard() {
        Draft d = draft("Store receiver");
        Part in = d.add("bus_in", 2, 8).param(3);
        Part full = d.add("threshold", 11, 7).param(90);
        Part led = d.add("led", 26, 4);
        Part stop = d.add("rs_out", 26, 9).param(RIGHT).label("stop");
        Part show = d.add("hex", 11, 13);
        d.wire(in, "Y", full, "A").wire(full, ">=", led, "A").wire(full, ">=", stop, "A").wire(in, "Y", show, "A");
        return d.design;
    }

    private static Design joined() {
        Draft d = draft("Two writers");
        Part a = d.add("dial", 3, 5).label("A"), b = d.add("dial", 3, 13).label("B");
        Part or = d.add("or8", 13, 8);
        Part show = d.add("probe", 25, 9).label("bus");
        d.wire(a, "Y", or, "A").wire(b, "Y", or, "B").wire(or, "Y", show, "A");
        return d.design;
    }

    private static Design computerSpeed() {
        Draft d = draft("Computer speed");
        Part rpm = d.add("data_in", 2, 5).param(0).label("rpm");
        Part way = d.add("data_in", 2, 12).param(1).label("reverse");
        Part any = d.add("threshold", 11, 11).param(1);
        Part speed = d.add("speed_out", 22, 6).param(BACK);
        Part show = d.add("probe", 22, 2);
        d.wire(rpm, "Y", speed, "RPM").wire(way, "Y", any, "A").wire(any, ">=", speed, "REV").wire(rpm, "Y", show, "A");
        return d.design;
    }

    // ---- sides

    private static Topic sides() {
        return Topic.of("world_sides", "rs_in")
                .scene("scene", AdvancedWorld::fourEdges, AdvancedWorld::onWall, AdvancedWorld::onFloor, AdvancedWorld::wrongSide)
                .text("what")
                .heading("#setting").text("setting")
                .table("@h.side | @h.wall", "@t.back | @w.back", "@t.front | @w.front", "@t.left | @w.left", "@t.right | @w.right",
                        "@t.top | @w.top", "@t.bottom | @w.bottom")
                .heading("h.floor").text("floor")
                .table("@h.side | @h.lies", "@t.back | @f.back", "@t.front | @f.front", "@t.top | @f.top", "@t.bottom | @f.bottom",
                        "@t.left | @f.left", "@t.right | @f.right")
                .text("ceiling")
                .heading("h.any").text("any")
                .table("@h.part | @h.anymeans", "rs_in, rs_ain | @a.in", "rs_out, rs_aout | @a.out", "sensor | @a.sensor", "speed_out | @a.speed")
                .heading("h.rack").text("rack")
                .heading("#use").text("use")
                .note("wrong");
    }

    private static void fourEdges(Stage s) {
        int side = (int) (s.loop(5) / 1.25);
        s.pic("board", 76, 42, 1.2, 0);
        s.pic("lamp", 76, 42, 0.7, 0);
        s.pic("arrow", 32, 42, side == 0 ? 1 : 0.6, 180);
        s.pic("arrow", 120, 42, side == 1 ? 1 : 0.6, 0);
        s.pic("arrow", 76, 14, side == 2 ? 1 : 0.6, -90);
        s.pic("arrow", 76, 70, side == 3 ? 1 : 0.6, 90);
    }

    private static void blocks(Stage s, double x, double y, int across, int down) {
        for (int i = 0; i < across; i++) {
            for (int k = 0; k < down; k++) {
                s.box(x + i * 24, y + k * 24, 24, 24, STONE_EDGE);
                s.box(x + i * 24 + 1, y + k * 24 + 1, 22, 22, STONE);
            }
        }
    }

    private static void onWall(Stage s) {
        boolean back = s.loop(3) < 1.5;
        blocks(s, 36, 6, 1, 3);
        s.box(60, 30, 5, 24, GREEN);
        s.pic("arrow", 48, 42, back ? 1 : 0.6, 180);
        s.pic("arrow", 84, 42, back ? 0.6 : 1, 0);
        s.pic("eye", 126, 42);
    }

    private static void onFloor(Stage s) {
        blocks(s, 40, 6, 3, 3);
        s.pic("board", 76, 42);
        s.pic("arrow", 76, 17, 0.8 + 0.15 * Math.sin(s.t * 5), -90);
        s.pic("eye", 76, 70);
    }

    private static void wrongSide(Stage s) {
        double t = s.loop(6);
        boolean left = t < 3, on = t % 3 > 1;
        double x = left ? 18 : 134;
        s.pic("board", 76, 42, 1.2, 0);
        s.pic("arrow", 58, 51, 0.5, 180);
        lamp(s, left && on, 80, 40, 0.8);
        s.item(of(Items.LEVER), x, 42, 26);
        dust(s, on, left ? 32 : 104, 42, left ? 50 : 120, 42);
        if (on) {
            s.pic(left ? "check" : "cross", 76, 13);
        }
        s.at(t % 3).hand(x, 42, 0.9);
    }

    // ---- redstone

    private static Topic redstoneIn() {
        return Topic.part("rs_in", "rs_in")
                .scene("scene", AdvancedWorld::leverIn, AdvancedWorld::anyStrength, AdvancedWorld::throughWall)
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .table("@h.power | rs_in | rs_ain", "0 | 0 | 0", "1 | 1 | 1", "7 | 1 | 7", "15 | 1 | 15")
                .text("reads")
                .heading("#setting").text("setting")
                .practice()
                .heading("#use").text("use")
                .board("board", AdvancedWorld::clutchBoard)
                .example("two_keys").example("door_timer")
                .note("wrong")
                .see(sides());
    }

    private static void leverIn(Stage s) {
        double t = s.loop(4);
        boolean on = t > 1.1;
        s.item(of(Items.LEVER), 18, 44, 28);
        dust(s, on, 34, 44, 57, 44);
        part(s, "rs_in", "rs_in", 78, 44, 40, 36, "", "Y", on ? 1 : 0);
        lamp(s, on, 137, 40, 0.7);
        s.at(t).hand(18, 44, 1);
    }

    private static void anyStrength(Stage s) {
        int v = climb(s);
        strength(s, v, 38, 44);
        s.text(Integer.toString(v), 38, 22, v > 0 ? RED : MUTED, 1.4);
        part(s, "rs_in", "rs_in", 98, 44, 40, 36, "", "Y", v > 0 ? 1 : 0);
        dust(s, v > 0, 70, 44, 77, 44);
    }

    private static void throughWall(Stage s) {
        double t = s.loop(4);
        boolean on = t > 1.1;
        s.item(of(Items.LEVER), 16, 42, 26);
        s.item(of(Items.STONE), 46, 42, 34);
        s.item(Reg.example("lamp"), 82, 42, 32);
        s.wire(on ? LIVE : COPPER, 100, 42, 118, 42);
        lamp(s, on, 132, 40, 0.9);
        if (on) {
            s.pic("arrow", 46, 16, 0.8, 0);
        }
        s.at(t).hand(16, 42, 1);
    }

    private static Topic redstoneOut() {
        return Topic.part("rs_out", "rs_out")
                .scene("scene", AdvancedWorld::lampOut, AdvancedWorld::fullPower, AdvancedWorld::backPower, AdvancedWorld::everySide)
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .table("A | @h.power", "0 | 0", "1 | 15")
                .text("strong")
                .heading("#setting").text("setting")
                .practice()
                .heading("#use").text("use")
                .board("board", AdvancedWorld::doorbellBoard)
                .example("door_timer").example("farm_timer")
                .note("wrong").note("echo")
                .see(sides());
    }

    private static void lampOut(Stage s) {
        double t = s.loop(4);
        boolean on = t > 1.1;
        s.pic(on ? "switch_on" : "switch", 16, 44);
        part(s, "rs_out", "rs_out", 74, 44, 40, 36, "A", "", on ? 1 : 0);
        dust(s, on, 95, 44, 114, 44);
        redstoneLamp(s, on, 131, 44, 28);
        s.at(t).hand(16, 46, 1);
    }

    private static void fullPower(Stage s) {
        boolean on = s.loop(3) > 1;
        part(s, "rs_out", "rs_out", 50, 40, 40, 36, "A", "", on ? 1 : 0);
        strength(s, on ? 15 : 0, 112, 40);
        s.text(on ? "15" : "0", 112, 20, on ? RED : MUTED, 1.4);
    }

    private static void backPower(Stage s) {
        boolean on = s.loop(3) > 0.8;
        for (int row = 0; row < 2; row++) {
            double y = row == 0 ? 22 : 62;
            boolean lit = on && row == 0;
            card(s, 22, y, 26);
            s.pic("arrow", 46, y, 0.7, 0);
            s.item(of(Items.STONE), 72, y, 28);
            redstoneLamp(s, lit, 102, y, 26);
            if (on) {
                s.pic(row == 0 ? "check" : "cross", 134, y);
            }
        }
    }

    private static void everySide(Stage s) {
        boolean on = s.loop(2.4) > 0.8;
        double[][] ends = {{58, 42, 32, 42}, {94, 42, 120, 42}, {76, 28, 76, 16}, {76, 56, 76, 68}};
        for (double[] e : ends) {
            dust(s, on, e);
        }
        card(s, 76, 42, 32);
        for (double[] e : ends) {
            lamp(s, on, e[2] == 76 ? 76 : e[2] < 76 ? 22 : 130, e[2] == 76 ? e[3] < 42 ? 11 : 73 : 42, e[2] == 76 ? 0.45 : 0.8);
        }
    }

    private static Topic strengthIn() {
        return Topic.part("rs_ain", "rs_in")
                .scene("scene", AdvancedWorld::analogLever, AdvancedWorld::strengthBits, AdvancedWorld::strongest, AdvancedWorld::timesSpeed)
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .heading("h.numbers").text("numbers")
                .table("@h.signal | @h.range", "rs_in, rs_out | 0, 1", "rs_ain, rs_aout | @r.four", "sensor, bus_in | @r.eight")
                .text("widen")
                .tried(AdvancedWorld::timesSixteen, "D", "S=0", "S=1", "S=4", "S=8", "S=15")
                .heading("#setting").text("setting")
                .practice()
                .heading("#use").text("use")
                .board("board", AdvancedWorld::leverSpeedBoard)
                .note("wrong")
                .see(sides());
    }

    private static void analogLever(Stage s) {
        int v = climb(s);
        s.item(AllBlocks.ANALOG_LEVER.asStack(), 20, 36, 28);
        dust(s, v > 0, 36, 36, 73, 36);
        s.text(Integer.toString(v), 54, 24, v > 0 ? RED : MUTED, 1);
        part(s, "rs_ain", "rs_in", 94, 36, 40, 36, "", "Y", v);
        strength(s, v, 76, 70);
    }

    private static void strengthBits(Stage s) {
        int v = (int) (s.loop(12.8) / 0.8);
        s.text(Integer.toString(v), 76, 20, LIVE, 1.8);
        fourBits(s, v, 76, 50);
    }

    private static void strongest(Stage s) {
        int[] v = {3, 12, 7, 0};
        double[][] ends = {{58, 42, 34, 42}, {94, 42, 118, 42}, {76, 27, 76, 18}, {76, 57, 76, 66}};
        for (int i = 0; i < 4; i++) {
            dust(s, v[i] > 0, ends[i][2], ends[i][3], ends[i][0], ends[i][1]);
            double x = i == 0 ? 24 : i == 1 ? 130 : 76, y = i == 2 ? 10 : i == 3 ? 74 : 42;
            boolean best = i == 1;
            s.text(Integer.toString(v[i]), x, y, best ? LIVE : MUTED, best ? 1.3 + 0.2 * Math.sin(s.t * 5) : 0.9);
        }
        s.pic("board", 76, 42, 0.8, 0);
        s.text("12", 76, 42, LIVE, 1.1);
    }

    private static void timesSpeed(Stage s) {
        int v = (int) Math.round(swing(s, 0.8) * 15);
        part(s, "byte", null, 58, 42, 40, 40, "LO HI", "D", 0, v, v * 16);
        s.text("x16", 58, 42, TEXT, 0.8);
        // the angle is the speed summed up, so the gear never jumps
        s.pic("gear", 131, 42, 0.9, 110 * (s.t - Math.sin(s.t * 0.8) / 0.8));
    }

    private static Topic strengthOut() {
        return Topic.part("rs_aout", "rs_out")
                .scene("scene", AdvancedWorld::tubeOut, AdvancedWorld::onOrLevel, AdvancedWorld::fromByte)
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .heading("h.fit").text("fit")
                .tried(AdvancedWorld::bySixteen, "LO HI", "D=7", "D=15", "D=16", "D=100", "D=255")
                .text("which")
                .heading("#setting").text("setting")
                .practice()
                .heading("#use").text("use")
                .board("board", AdvancedWorld::counterBoard)
                .note("wrong")
                .see(sides());
    }

    private static void tubeOut(Stage s) {
        int v = climb(s);
        part(s, "rs_aout", "rs_out", 58, 36, 40, 36, "A", "", v);
        dust(s, v > 0, 79, 36, 102, 36);
        s.item(AllBlocks.ORANGE_NIXIE_TUBE.asStack(), 118, 38, 30);
        s.text(Integer.toString(v), 118, 13, LIVE, 1.3);
        strength(s, v, 76, 70);
    }

    private static void onOrLevel(Stage s) {
        int v = climb(s);
        s.text("rs_out", 30, 22, MUTED, 0.8);
        strength(s, v > 0 ? 15 : 0, 90, 22);
        s.text(v > 0 ? "15" : "0", 134, 22, v > 0 ? LIVE : MUTED);
        s.text("rs_aout", 30, 58, MUTED, 0.8);
        strength(s, v, 90, 58);
        s.text(Integer.toString(v), 134, 58, v > 0 ? LIVE : MUTED);
    }

    private static void fromByte(Stage s) {
        int v = (int) Math.round(swing(s, 0.7) * 255);
        part(s, "nibbles", null, 62, 38, 42, 40, "D", "LO HI", v, v & 15, v >> 4);
        dust(s, v > 15, 114, 48, 122, 48);
        s.text(">RS", 134, 48, TEXT, 0.9);
        strength(s, v >> 4, 76, 72);
    }

    // ---- links

    private static Topic linkIn() {
        return Topic.part("link_in", "link_in")
                .scene("scene", AdvancedWorld::airIn, AdvancedWorld::airStrength, AdvancedWorld::sameItems, AdvancedWorld::twoSenders)
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .table("@h.air | Y | S", "0 | 0 | 0", "1 | 1 | 1", "9 | 1 | 9", "15 | 1 | 15")
                .heading("h.freq").text("freq")
                .table("@h.sender | link_in | @h.hears", "@q.pair | @q.pair | @q.same", "@q.pair | @q.swapped | @q.turned", "@q.pair | @q.half | @q.missing", "@q.none | @q.none | @q.empty")
                .heading("#setting")
                .scene("editor", s -> slots(s, false), s -> slots(s, true))
                .text("setting")
                .practice()
                .heading("#use").text("use")
                .board("board", AdvancedWorld::throttleBoard)
                .example("remote_toggle").example("elevator_call")
                .note("wrong");
    }

    private static void airIn(Stage s) {
        boolean on = s.loop(3) > 1;
        s.item(AllBlocks.REDSTONE_LINK.asStack(), 20, 42, 32);
        waves(s, on, 38, 42);
        part(s, "link_in", "link_in", 92, 42, 40, 44, "", "Y S", on ? 1 : 0, on ? 15 : 0);
    }

    private static void airStrength(Stage s) {
        int v = climb(s);
        s.item(AllBlocks.REDSTONE_LINK.asStack(), 20, 36, 30);
        waves(s, v > 0, 38, 36);
        part(s, "link_in", "link_in", 92, 36, 40, 40, "", "Y S", v > 0 ? 1 : 0, v);
        strength(s, v, 40, 70);
    }

    private static void sameItems(Stage s) {
        int step = (int) (s.loop(6) / 2);
        ItemLike[] first = {Items.REDSTONE, Items.LEVER, Items.REDSTONE}, second = {Items.LEVER, Items.REDSTONE, Items.COPPER_INGOT};
        s.item(of(Items.REDSTONE), 20, 28, 22);
        s.item(of(Items.LEVER), 20, 56, 22);
        s.pic("link_out", 46, 42, 1.3, 0);
        s.pic("link_in", 106, 42, 1.3, 0);
        s.item(of(first[step]), 132, 28, 22);
        s.item(of(second[step]), 132, 56, 22);
        s.pic(step == 0 ? "check" : "cross", 76, 42);
    }

    private static void twoSenders(Stage s) {
        for (int i = 0; i < 2; i++) {
            double y = i == 0 ? 22 : 62;
            s.item(AllBlocks.REDSTONE_LINK.asStack(), 32, y, 26);
            s.text(i == 0 ? "4" : "11", 11, y, i == 0 ? MUTED : LIVE, 1);
            waves(s, true, 48, i == 0 ? 30 : 54);
        }
        part(s, "link_in", "link_in", 102, 42, 36, 40, "", "Y S", 1, 11);
    }

    /** The two places of the frequency in the window of the part. */
    private static void slots(Stage s, boolean second) {
        double t = s.loop(4);
        boolean set = t > 1.2;
        ItemLike held = second ? Items.LEVER : Items.COPPER_INGOT;
        s.box(44, 8, 100, 68, 0xFF121412);
        s.box(45, 9, 98, 66, CABLE);
        for (int i = 0; i < 2; i++) {
            double y = 27 + i * 30;
            boolean full = i == 0 ? second || set : second && set;
            s.box(51, y - 11, 22, 22, 0xFF121412);
            s.box(78, y - 9, 40, 18, 0xFF56605A);
            s.box(122, y - 9, 16, 18, 0xFF56605A);
            s.text("X", 130, y, TEXT, 0.9);
            s.text(Integer.toString(i + 1), 98, y, TEXT, 0.9);
            if (full) {
                s.item(of(i == 0 ? Items.COPPER_INGOT : Items.LEVER), 62, y, 18);
            }
        }
        s.item(of(held), 22, 42, 26);
        s.at(t).hand(104, second ? 57 : 27, 1.1);
    }

    private static Topic linkOut() {
        return Topic.part("link_out", "link_out")
                .scene("scene", AdvancedWorld::airOut, AdvancedWorld::manyHear, AdvancedWorld::farAway)
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .table("A | @h.air", "0 | 0", "1 | 15")
                .text("range")
                .heading("#setting").text("setting")
                .practice()
                .heading("#use").text("use")
                .board("board", AdvancedWorld::farTankBoard)
                .example("remote_toggle").example("elevator_call")
                .note("wrong");
    }

    private static void airOut(Stage s) {
        double t = s.loop(4);
        boolean on = t > 1.1;
        s.pic(on ? "switch_on" : "switch", 16, 44);
        part(s, "link_out", "link_out", 68, 44, 34, 36, "A", "", on ? 1 : 0);
        waves(s, on, 87, 44);
        s.item(AllBlocks.REDSTONE_LINK.asStack(), 134, 52, 28);
        lamp(s, on, 134, 20, 0.8);
        s.at(t).hand(16, 46, 1);
    }

    private static void manyHear(Stage s) {
        boolean on = s.loop(2.6) > 0.9;
        card(s, 22, 42, 34);
        s.pic("link_out", 22, 14, 1.1, 0);
        waves(s, on, 48, 42);
        for (int i = 0; i < 3; i++) {
            double y = 15 + i * 27;
            s.item(AllBlocks.REDSTONE_LINK.asStack(), 102, y, 22);
            lamp(s, on, 132, y, 0.75);
        }
    }

    private static void farAway(Stage s) {
        double way = s.go(0.4, 4);
        int blocks = (int) mix(20, 320, way);
        boolean hears = blocks < 256;
        s.pic("link_out", 16, 40, 1.4, 0);
        double x = mix(56, 124, way);
        waves(s, hears, 32, 40);
        s.item(AllBlocks.REDSTONE_LINK.asStack(), x + 10, 40, 26);
        s.wire(DIM, 16, 62, x + 10, 62);
        s.text(Integer.toString(blocks), (x + 26) / 2, 71, hears ? LIVE : RED);
        s.pic(hears ? "check" : "cross", 134, 13);
    }

    private static Topic linkStrength() {
        return Topic.part("link_aout", "link_out")
                .scene("scene", AdvancedWorld::airLevel, AdvancedWorld::tankGauge, AdvancedWorld::loudest)
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .table("A | @h.air | link_in Y | link_in S", "0 | 0 | 0 | 0", "6 | 6 | 1 | 6", "15 | 15 | 1 | 15")
                .text("loudest")
                .heading("#setting").text("setting")
                .practice()
                .heading("#use").text("use")
                .board("board", AdvancedWorld::gaugeBoard)
                .note("wrong")
                .see(linkIn());
    }

    private static void airLevel(Stage s) {
        int v = climb(s);
        part(s, "link_aout", "link_out", 54, 36, 38, 36, "A", "", v);
        waves(s, v > 0, 78, 36);
        s.item(AllBlocks.REDSTONE_LINK.asStack(), 128, 42, 30);
        s.text(Integer.toString(v), 128, 16, LIVE, 1.3);
        strength(s, v, 76, 72);
    }

    private static void tankGauge(Stage s) {
        double full = swing(s, 0.9);
        int v = full <= 0 ? 0 : 1 + (int) Math.floor(full * 14);
        tank(s, 20, 42, full);
        card(s, 50, 42, 28);
        waves(s, true, 68, 42);
        s.item(AllBlocks.ORANGE_NIXIE_TUBE.asStack(), 126, 50, 30);
        s.text(Integer.toString(v), 126, 20, LIVE, 1.5);
    }

    private static void loudest(Stage s) {
        for (int i = 0; i < 2; i++) {
            double y = i == 0 ? 22 : 62;
            card(s, 34, y, 26);
            s.text(i == 0 ? "5" : "12", 11, y, i == 0 ? MUTED : LIVE, 1);
            waves(s, true, 54, i == 0 ? 30 : 54);
        }
        s.item(AllBlocks.REDSTONE_LINK.asStack(), 106, 42, 30);
        s.text("12", 134, 42, LIVE, 1.5);
    }

    // ---- sensor

    private static Topic sensor() {
        return Topic.part("sensor", "sensor")
                .scene("scene", AdvancedWorld::lookTank, AdvancedWorld::manyThings, AdvancedWorld::fiveTimes, AdvancedWorld::search)
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .heading("h.modes").text("modes")
                .table("@h.mode | Y | @h.tells",
                        "@m.items | 0-100 | @d.items", "@m.fluid | 0-100 | @d.fluid", "@m.energy | 0-100 | @d.energy", "@m.speed | 0-255 | @d.speed",
                        "@m.stress | 0-100 | @d.stress", "@m.comparator | 0-15 | @d.comparator", "@m.reversed | 0, 1 | @d.reversed",
                        "@m.count | 0-255 | @d.count", "@m.light | 0-15 | @d.light", "@m.voltage | 0-255 | @d.voltage", "@m.vehicle | 0-255 | @d.vehicle")
                .note("percent")
                .heading("h.blocks")
                .table("@h.block | @h.choose",
                        "@b.chest | @c.chest", "@b.tank | @c.tank", "@b.basin | @c.basin", "@b.battery | @c.battery", "@b.shaft | @c.shaft",
                        "@b.gauge | @c.gauge", "@b.meter | @c.meter", "@b.composter | @c.composter", "@b.air | @c.air", "@b.vehicle | @c.vehicle")
                .heading("h.zero")
                .table("@h.mode | @h.least | @h.most",
                        "@m.items | @z.empty | @x.items", "@m.fluid | @z.empty | @x.fluid", "@m.energy | @z.empty | @x.energy",
                        "@m.speed | @z.still | @x.speed", "@m.stress | @z.free | @x.stress", "@m.comparator | @z.empty | @x.comparator",
                        "@m.reversed | @z.usual | @x.reversed", "@m.count | @z.empty | @x.count", "@m.light | @z.dark | @x.light",
                        "@m.voltage | @z.none | @x.voltage", "@m.vehicle | @z.near | @x.vehicle")
                .heading("#setting").text("setting").text("order")
                .practice()
                .heading("#use").text("use")
                .scene("pump", s -> pump(s, 0.85, 0.32, false), s -> pump(s, 0.3, 0.88, true), s -> pump(s, 0.9, 0.35, false))
                .text("marks")
                .tried(AdvancedWorld::pumpTrial, "pump", "tank=20", "tank=60", "tank=95", "tank=95 tank=60", "tank=95 tank=30", "tank=20 tank=60")
                .example("tank_keeper").example("stock_alarm")
                .heading("h.light").text("light")
                .board("board", AdvancedWorld::streetLight)
                .note("wrong").note("nothing")
                .see(sides());
    }

    private static void lookTank(Stage s) {
        double v = swing(s, 1.1);
        tank(s, 20, 42, v);
        s.dots("dot_blue", -s.t * 20, 8, 38, 42, 52, 42);
        s.pic("eye", 48, 24, 0.9, 0);
        part(s, "sensor", "sensor", 84, 42, 40, 36, "", "Y", (int) (v * 100));
    }

    private static void manyThings(Stage s) {
        ItemStack[] what = {of(Items.CHEST), AllBlocks.FLUID_TANK.asStack(), of(Reg.BATTERY_ITEM), AllBlocks.LARGE_COGWHEEL.asStack(), of(Items.TORCH)};
        String[] number = {"62", "40", "75", "64", "14"}, unit = {"%", "%", "%", "RPM", "0-15"};
        double t = s.loop(9);
        int i = (int) (t / 1.8);
        s.item(what[i], 30, 42, 38 * s.at(t % 1.8).go(0, 0.3));
        s.pic("eye", 76, 42, 1.1, 0);
        s.pic("arrow", 102, 42, 0.6, 0);
        s.text(number[i], 129, 38, LIVE, 1.7);
        s.text(unit[i], 129, 56, MUTED, 0.8);
    }

    private static void fiveTimes(Stage s) {
        Draw.wave(s, "IN", 26, t -> (Math.sin(t * 1.9) + 1) / 2);
        Draw.wave(s, "Y", 56, t -> (Math.sin(Math.floor(t * 5) / 5 * 1.9) + 1) / 2);
    }

    private static void search(Stage s) {
        int now = Math.min(3, 1 + (int) (s.loop(5) / 0.9));
        s.pic("board", 70, 42);
        double[][] at = {{70, 42}, {34, 42}, {106, 42}, {70, 15}, {70, 69}, {94, 64}};
        for (int i = 0; i < 6; i++) {
            boolean here = i + 1 == now;
            s.text(Integer.toString(i + 1), at[i][0], at[i][1], here ? LIVE : MUTED, here ? 1.5 : 0.9);
        }
        s.item(of(Items.CHEST), 130, 42, 28);
        if (now == 3) {
            s.pic("check", 130, 16);
        }
    }

    private static void pump(Stage s, double from, double to, boolean on) {
        double level = mix(from, to, s.go(0.4, 3.4));
        boolean runs = on ? level < 0.88 : level <= 0.32;
        tank(s, 26, 42, level);
        s.box(12, 28 + 28 * 0.1, 28, 1, GREEN);
        s.box(12, 28 + 28 * 0.7, 28, 1, RED);
        s.text("90", 48, 31, GREEN, 0.7);
        s.text("30", 48, 48, RED, 0.7);
        s.text(Integer.toString((int) Math.round(level * 100)), 76, 42, LIVE, 1.4);
        s.pic("gear", 124, 42, 1, runs ? s.t * 160 : 0);
        lamp(s, runs, 124, 14, 0.6);
        s.wire(BLUE, 26, 21, 26, 10, 104, 10);
        if (runs) {
            s.dots("drop", s.t * 30, 16, 104, 10, 26, 10);
        }
    }

    // ---- speed

    private static Topic speed() {
        return Topic.part("speed_out", "speed_out")
                .scene("scene", AdvancedWorld::dialSpeed, AdvancedWorld::otherWay, AdvancedWorld::standsStill, AdvancedWorld::losesPower)
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .table("RPM | REV | @h.controller", "0 | 0 | @v.zero", "64 | 0 | 64 RPM", "64 | 1 | -64 RPM", "255 | 0 | 255 RPM", "255 | 1 | -255 RPM")
                .heading("h.which").text("which")
                .heading("h.build")
                .scene("build", s -> build(s, 1), s -> build(s, 2), s -> build(s, 3))
                .text("build")
                .heading("#setting").text("setting")
                .practice()
                .heading("#use").text("use")
                .board("board", AdvancedWorld::twoSpeeds)
                .tried(AdvancedWorld::twoSpeeds, "RPM", "FAST=0", "FAST=1")
                .example("speed_dial").example("factory_brain")
                .note("wrong").note("last")
                .see(strengthIn()).see(sides());
    }

    private static void drive(Stage s, int rpm, int rev, double angle) {
        part(s, "speed_out", "speed_out", 58, 44, 42, 40, "RPM REV", "", rpm, rev);
        s.wire(DIM, 80, 44, 90, 44);
        s.item(AllBlocks.ROTATION_SPEED_CONTROLLER.asStack(), 104, 44, 26);
        s.pic("gear", 134, 44, 0.8, angle);
    }

    private static void dialSpeed(Stage s) {
        drive(s, (int) Math.round(swing(s, 0.9) * 255), 0, 130 * (s.t - Math.sin(s.t * 0.9) / 0.9));
    }

    private static void otherWay(Stage s) {
        double t = s.loop(4);
        boolean back = t >= 2;
        drive(s, 64, back ? 1 : 0, (back ? 4 - t : t) * 130);
        s.pic("arrow", 134, 16, 0.8, back ? 180 : 0);
    }

    private static void standsStill(Stage s) {
        double t = s.loop(4);
        drive(s, t < 2 ? 96 : 0, 0, Math.min(t, 2) * 160);
        if (t >= 2) {
            s.pic("cross", 134, 16, 0.8, 0);
        }
    }

    private static void losesPower(Stage s) {
        boolean dead = s.loop(5) > 2;
        s.pic("battery", 22, 42, 0.9, 0);
        s.column(15, 34, 14, 20, dead ? 0 : 0.7, GREEN);
        card(s, 60, 42, 32);
        if (dead) {
            s.pic("cross", 60, 42);
        }
        s.item(AllBlocks.ROTATION_SPEED_CONTROLLER.asStack(), 96, 42, 28);
        s.text(dead ? "0" : "96", 96, 17, dead ? MUTED : LIVE);
        s.pic("gear", 130, 42, 1, Math.min(s.loop(5), 2) * 160);
    }

    /** What belongs around the controller; the newest of the things falls into its place. */
    private static void build(Stage s, int things) {
        s.pic("gear", 20, 56, 0.9, s.t * 60);
        s.pic("shaft", 43, 56);
        s.pic("shaft", 57, 56);
        s.item(AllBlocks.ROTATION_SPEED_CONTROLLER.asStack(), 80, 56 - (things == 1 ? 30 * (1 - s.go(0.3, 0.5)) : 0), 32);
        if (things > 1) {
            s.pic("gear", 80, 24 - (things == 2 ? 20 * (1 - s.go(0.3, 0.5)) : 0), 1.1, s.t * 110);
        }
        if (things > 2) {
            card(s, mix(142, 114, s.go(0.3, 0.6)), 56, 28);
            s.text("RPM", 128, 24, LIVE, 0.9);
        }
    }

    // ---- bus

    private static Topic busIn() {
        return Topic.part("bus_in", "wiring")
                .scene("scene", AdvancedWorld::fromCable, AdvancedWorld::channels, AdvancedWorld::tickLater, AdvancedWorld::module)
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .heading("h.cable").text("cable")
                .table("@h.block | @h.bus", "@n.cable | @o.cable", "@n.card | @o.card", "@n.rack | @o.rack", "@n.module | @o.module", "@n.screen | @o.screen")
                .heading("#setting").text("setting")
                .practice()
                .heading("#use").text("use")
                .board("board", AdvancedWorld::receiverBoard)
                .heading("h.module").text("module")
                .note("wrong");
    }

    private static void fromCable(Stage s) {
        double t = s.loop(3);
        int value = t > 1.4 ? 87 : 0;
        cable(s, 8, 72, 42, -1, t < 1.6 ? "87" : null, t / 1.6);
        part(s, "bus_in", "wiring", 94, 42, 40, 36, "", "Y", value);
    }

    private static void channels(Stage s) {
        int[] v = {12, 200, 0, 87};
        int now = (int) (s.loop(6) / 1.5);
        for (int i = 0; i < 4; i++) {
            double y = 15 + i * 18;
            s.text(Integer.toString(i), 9, y, i == now ? TEXT : DIM, 0.9);
            s.box(18, y - 5, 50, 10, i == now ? LANES[i] : CABLE);
            s.text(Integer.toString(v[i]), 43.5, y, i == now ? 0xFF121412 : MUTED, 0.9);
        }
        s.pic("arrow", 78, 15 + now * 18, 0.6, 0);
        part(s, "bus_in", null, 98, 42, 28, 30, "", "Y", v[now]);
        s.text("B" + now + ">", 95, 42, TEXT, 0.8);
    }

    private static void tickLater(Stage s) {
        String[] out = {"5", "8", "8", "2", "0"}, in = {"0", "5", "8", "8", "2"};
        int now = (int) (s.loop(5));
        s.text("OUT", 16, 32, MUTED, 0.8);
        s.text("IN", 16, 60, MUTED, 0.8);
        for (int i = 0; i < 5; i++) {
            double x = 42 + i * 23;
            s.text(Integer.toString(i + 1), x, 12, i == now ? TEXT : DIM, 0.8);
            for (int row = 0; row < 2; row++) {
                double y = 32 + row * 28;
                s.box(x - 9, y - 9, 18, 18, i == now ? LIVE : 0xFF121412);
                s.box(x - 8, y - 8, 16, 16, CABLE);
                if (i <= now) {
                    s.text(row == 0 ? out[i] : in[i], x + 0.5, y, i == now ? LIVE : MUTED);
                }
            }
        }
    }

    private static void module(Stage s) {
        double v = swing(s, 1);
        tank(s, 20, 42, v);
        s.item(of(Reg.MODULE_ITEM), 50, 42, 26);
        cable(s, 66, 108, 42, 3, Integer.toString((int) (v * 100)), s.loop(1.4) / 1.4);
        card(s, 128, 42, 32);
    }

    private static Topic busOut() {
        return Topic.part("bus_out", "wiring")
                .scene("scene", AdvancedWorld::toCable, AdvancedWorld::rackCards, AdvancedWorld::twoWriters, AdvancedWorld::falls)
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .heading("h.two").text("two")
                .tried(AdvancedWorld::joined, "bus", "A=16 B=0", "A=16 B=32", "A=3 B=5", "A=200 B=200", "A=255 B=1")
                .text("turns")
                .heading("#setting").text("setting")
                .practice()
                .heading("#use").text("use")
                .board("board", AdvancedWorld::senderBoard)
                .heading("h.eight").text("eight")
                .note("wrong")
                .see(busIn());
    }

    private static void toCable(Stage s) {
        double t = s.loop(3);
        part(s, "bus_out", "wiring", 52, 42, 40, 36, "A", "", 87);
        cable(s, 73, 144, 42, -1, t > 0.5 && t < 2.4 ? "87" : null, (t - 0.5) / 1.9);
    }

    private static void rackCards(Stage s) {
        int from = (int) (s.loop(4) / 2);
        s.item(of(Reg.RACK_ITEM), 30, 42, 44);
        for (int i = 0; i < 3; i++) {
            card(s, 78, 15 + i * 27, 22);
            s.text("42", 104, 15 + i * 27, i == from ? TEXT : LIVE, i == from ? 0.9 : 0.9 + 0.15 * Math.sin(s.t * 6));
            s.pic(i == from ? "link_out" : "check", 130, 15 + i * 27, i == from ? 0.8 : 0.7, 0);
        }
        s.wire(LIVE, 60, 15, 60, 69);
    }

    private static void twoWriters(Stage s) {
        int phase = (int) (s.loop(6) / 2);
        int v = phase == 0 ? 3 : phase == 1 ? 5 : 7;
        s.text(phase == 0 ? "A = 3" : phase == 1 ? "B = 5" : "3 | 5 = 7", 76, 18, phase == 2 ? LIVE : TEXT, 1.1);
        Draw.bits(s, v, 76, 48);
    }

    private static void falls(Stage s) {
        double t = s.loop(4);
        boolean dead = t > 2;
        card(s, 30, 42, 34);
        cable(s, 50, 106, 42, 3, dead ? "0" : "87", dead ? 1 : t / 2);
        if (dead) {
            s.pic("cross", 30, 42);
        }
        s.text(dead ? "0" : "87", 128, 42, dead ? MUTED : LIVE, 1.6);
    }

    // ---- from board to board

    /** Two boards on a cable, and what travels from the left one to the right one. */
    private static void mail(Stage s, String pic, boolean back) {
        double t = s.loop(3), way = Math.clamp((t - 0.4) / 1.8, 0, 1);
        cable(s, 34, 118, 42, -1, null, 0);
        card(s, 24, 42, 34);
        card(s, 128, 42, 34);
        s.pic(pic, 44 + 64 * (back ? 1 - way : way), 42, 0.8, 0);
    }

    private static void queue(Stage s) {
        int taken = (int) s.loop(4);
        for (int i = taken; i < 4; i++) {
            s.pic("msg_out", 40 + 24 * (i - taken), 42, 0.9, 0);
        }
        s.text(taken == 0 ? "-" : Integer.toString(taken * 10), 16, 42, LIVE, 1.2);
    }

    private static void words(Stage s, String... lines) {
        s.box(12, 42 - lines.length * 6 - 4, 128, lines.length * 12 + 8, 0xFF1C211F);
        for (int i = 0; i < lines.length; i++) {
            s.text(lines[i], 76, 42 - lines.length * 6 + 6 + i * 12, TEXT, 0.9);
        }
    }

    private static Topic msgOut() {
        return Topic.part("msg_out", "msg_out")
                .scene("scene", s -> mail(s, "msg_out", false), AdvancedWorld::queue, s -> words(s, "send 3, 42", "x = receive(3)"))
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .heading("h.wrench").text("wrench").code("send 3, 42", "", "if waiting(3) > 0", "  x = receive(3)", "end")
                .heading("#setting").text("setting")
                .practice()
                .note("wrong")
                .see(busOut());
    }

    private static Topic msgIn() {
        return Topic.part("msg_in", "msg_in")
                .scene("scene", s -> mail(s, "msg_out", false), AdvancedWorld::queue)
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .practice()
                .heading("#use").text("use")
                .note("wrong")
                .see(msgOut());
    }

    private static Topic codeOut() {
        return Topic.part("code_out", "code_out")
                .scene("scene", s -> mail(s, "code_out", false), s -> {
                    for (int i = 0; i < 3; i++) {
                        card(s, 128, 15 + i * 27, 22);
                        s.pic("code_in", 60 + 40 * Math.min(1, s.loop(2)), 15 + i * 27, 0.7, 0);
                    }
                    card(s, 26, 42, 34);
                })
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .practice()
                .heading("#use").text("use")
                .see(msgOut());
    }

    private static Topic codeIn() {
        return Topic.part("code_in", "code_in")
                .scene("scene", s -> mail(s, "code_in", false), s -> {
                    s.pic("mcu", 76, 42, 2, 0);
                    s.pic(s.loop(2) > 1 ? "lamp_on" : "lamp", 128, 42, 0.8, 0);
                })
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .practice()
                .note("wrong")
                .see(codeOut());
    }

    private static Topic course() {
        return Topic.of("course", "mcu")
                .scene("scene", s -> words(s, "go 120, 80, -300"), s -> {
                    double t = s.loop(4) / 4;
                    s.pic("cross", 136, 20, 0.7, 0);
                    card(s, 20 + 108 * t, 66 - 42 * t, 26);
                    s.text("distance " + (int) (90 * (1 - t)), 60, 14, LIVE, 0.9);
                }, s -> words(s, "right 35", "above 12"))
                .text("what")
                .table("@word | #meaning", "distance | @w.distance", "left, right | @w.turn", "above, below | @w.climb", "heading | @w.heading",
                        "speed | @w.speed", "nose_up, nose_down | @w.nose", "lean_left, lean_right | @w.lean")
                .heading("#how").text("how")
                .heading("h.example").text("example")
                .code("go 120, 80, -300", "forever", "  output 0 = distance > 4", "  if right > 5", "    output 1 = 1", "  else if left > 5",
                        "    output 1 = 2", "  else", "    output 1 = 0", "  end", "  output 2 = above > 1", "  wait 2 ticks", "end")
                .text("after")
                .heading("h.asm").table("@word | #meaning", "goal 0, r | @a.goal", "nav r, 0 | @a.nav", "nav r, 6 | @a.place")
                .note("wrong");
    }

    // ---- numbers from other mods

    private static Topic dataIn() {
        return Topic.part("data_in", "chip")
                .scene("scene", AdvancedWorld::typed, AdvancedWorld::rightChannel, AdvancedWorld::holds)
                .text("what")
                .heading("#pins").pins()
                .heading("#how").text("how")
                .heading("h.source").text("source")
                .code("local k = peripheral.find(", "  \"circuit_board\")", "k.setInput(0, 96)")
                .text("call")
                .table("@h.word | #meaning", "0 | @w.channel", "96 | @w.value", "3 | @w.slot")
                .heading("#setting").text("setting")
                .practice()
                .heading("#use").text("use")
                .code("local k = peripheral.find(", "  \"circuit_board\")", "while true do", "  local n = tonumber(read())",
                        "  if n and n >= 0", "    and n <= 255 then", "    k.setInput(0, n)", "  end", "end")
                .text("run")
                .board("board", AdvancedWorld::computerSpeed)
                .heading("h.which").text("which")
                .note("wrong").note("lost")
                .see(busIn());
    }

    private static void typed(Stage s) {
        double t = s.loop(4);
        boolean there = t > 2;
        s.pic("screen", 34, 42);
        s.text(t < 0.6 ? "_" : t < 1 ? "4" : "42", 34, 39, GREEN, 1.1);
        s.wire(DIM, 62, 42, 72, 42);
        if (t > 1.3) {
            s.flow(30, 62, 42, 72, 42);
        }
        part(s, "data_in", "chip", 96, 42, 36, 36, "", "Y", there ? 42 : 0);
    }

    private static void rightChannel(Stage s) {
        boolean there = s.loop(3) > 1;
        s.text("setInput(2, 90)", 76, 10, GREEN, 0.9);
        for (int i = 1; i <= 3; i++) {
            double y = 12 + i * 18;
            boolean on = there && i == 2;
            s.box(40, y - 7, 34, 14, 0xFF121412);
            s.box(41, y - 6, 32, 12, CABLE);
            s.text("D" + i + ">", 57, y, TEXT, 0.8);
            s.wire(on ? LIVE : COPPER, 74, y, 96, y);
            s.text(on ? "90" : "0", 108, y, on ? LIVE : MUTED, 0.9);
            if (i == 2) {
                s.pic("arrow", 24, y, 0.8, 0);
            }
        }
    }

    private static void holds(Stage s) {
        double t = s.loop(6);
        int v = t < 3 ? 42 : 7;
        boolean sends = t % 3 < 0.8;
        s.pic("screen", 34, 42);
        if (sends) {
            s.text(Integer.toString(v), 34, 39, GREEN, 1.1);
            s.flow(30, 62, 42, 72, 42);
        }
        part(s, "data_in", "chip", 96, 42, 36, 36, "", "Y", v);
    }
}
