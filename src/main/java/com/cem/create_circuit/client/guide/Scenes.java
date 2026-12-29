package com.cem.create_circuit.client.guide;

import com.cem.create_circuit.Reg;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

import java.util.function.Supplier;

import static com.cem.create_circuit.client.guide.Stage.*;

/** The moving pictures of the handbook. Their sentences are in tools/lang/book.py. */
final class Scenes {

    private Scenes() {
    }

    private static ItemStack of(ItemLike item) {
        return new ItemStack(item);
    }

    private static ItemStack lampBoard() {
        return Reg.example("lamp");
    }

    // ---- first steps

    static Scene first() {
        return new Scene("first",
                s -> {
                    s.item(of(Reg.TABLE_ITEM), 58, 46, 44);
                    s.hand(62, 40, 1);
                    double open = s.go(1.2, 0.5);
                    if (open > 0) {
                        s.pic("screen", 116, 40, open, 0);
                        if (open == 1) {
                            s.pic("switch", 106, 40, 0.6, 0);
                            s.pic("lamp", 128, 39, 0.6, 0);
                        }
                    }
                },
                s -> {
                    s.pic("board", 76, 42, 2.4, 0);
                    s.drop("switch", 46, 44, 0.3);
                    s.drop("lamp", 108, 40, 0.9);
                    double w = s.go(1.7, 0.8);
                    if (w > 0) {
                        s.wire(COPPER, 60, 46, 60 + 38 * w, 46);
                    }
                    if (s.t > 1.5 && s.t < 3.2) {
                        s.pic("hand", 64 + 38 * w, 55);
                    }
                },
                s -> {
                    s.item(of(Reg.TRANSFER_PAPER), 34, 42, 34);
                    double go = s.go(0.5, 0.6);
                    s.pic("arrow", 70 + 6 * go, 42, go, 0);
                    s.item(of(Reg.PCB_DESIGN), 116, 42, 40 * s.go(1.1, 0.4));
                    if (s.t > 1.2 && s.t < 1.7) {
                        s.pic("spark", 134, 24);
                    }
                },
                s -> {
                    ItemStack[] row = {of(Reg.COPPER_CLAD_PLATE), of(Reg.PATTERNED_PLATE), of(Reg.BLANK_PCB), lampBoard()};
                    for (int i = 0; i < 4; i++) {
                        double show = s.go(i * 0.7, 0.35);
                        s.item(row[i], 20 + i * 37, 42, 26 * show);
                        if (i > 0) {
                            s.pic("arrow", 2 + i * 37, 42, 0.5 * show, 0);
                        }
                    }
                },
                s -> {
                    s.item(of(Items.BARREL), 52, 46, 48);
                    double in = s.go(0.3, 0.7);
                    s.item(lampBoard(), mix(110, 62, in), 44, 28);
                    boolean on = s.t > 1.6;
                    s.pic(on ? "lamp_on" : "lamp", 112, 42, 1.3, 0);
                    s.wire(on ? LIVE : COPPER, 76, 58, 112, 58);
                    if (on) {
                        s.flow(26, 76, 58, 112, 58);
                    }
                });
    }

    static Scene make() {
        return new Scene("make",
                s -> {
                    double t = s.loop(2.6), down = t < 0.5 ? t * 2 : t < 0.9 ? 1 : Math.max(0, 1 - (t - 0.9) * 2);
                    s.item(of(AllBlocks.BASIN.get()), 48, 60, 34);
                    s.item(of(t < 0.7 ? Reg.COPPER_CLAD_PLATE : Reg.PATTERNED_PLATE), 48, 48, 18);
                    s.item(of(AllBlocks.MECHANICAL_PRESS.get()), 48, 17 + 9 * down, 32);
                    s.item(of(Reg.PCB_DESIGN), 88, 30, 20);
                    s.text("+", 88, 45, TEXT);
                    s.item(of(Reg.COPPER_CLAD_PLATE), 88, 60, 20);
                    s.pic("arrow", 111, 45, 0.7, 0);
                    s.item(of(Reg.PATTERNED_PLATE), 134, 45, 24);
                },
                s -> {
                    s.item(of(AllBlocks.BASIN.get()), 48, 60, 34);
                    s.item(of(s.loop(3) < 1.6 ? Reg.PATTERNED_PLATE : Reg.BLANK_PCB), 48, 48 + Math.sin(s.t * 9), 18);
                    s.item(of(AllBlocks.MECHANICAL_MIXER.get()), 48, 20, 32);
                    for (int i = 0; i < 3; i++) {
                        double f = (s.t * 0.9 + i / 3.0) % 1;
                        s.pic("drop", 78 - 14 * f, 30 + 24 * f * f);
                    }
                    s.item(of(Reg.ETCHING_ACID.bucket.get()), 88, 26, 24);
                    s.pic("arrow", 111, 45, 0.7, 0);
                    s.item(of(Reg.BLANK_PCB), 134, 45, 24);
                },
                s -> {
                    double t = s.loop(2.4);
                    s.item(of(t < 1.4 ? Reg.BLANK_PCB : Reg.DRILLED_PCB), 62, 54, 40);
                    double shake = t < 1.4 ? Math.sin(s.t * 60) : 0;
                    s.item(of(Reg.HAND_DRILL), 82 + shake, (t < 1.4 ? 28 : 20), 30);
                    if (t < 1.4) {
                        s.pic("spark", 68, 46, 0.6 + 0.3 * Math.sin(s.t * 30), 0);
                    }
                },
                s -> {
                    s.pic("board", 62, 46, 2, 0);
                    s.item(of(Reg.PARTS_BASIC), 130, 40, 30);
                    Stage l = s.at(s.loop(4));
                    l.drop("switch", 40, 46, 0.3);
                    l.drop("resistor", 62, 40, 0.8);
                    l.drop("lamp", 86, 44, 1.3);
                },
                s -> {
                    double x = mix(38, 88, (Math.sin(s.t * 1.6) + 1) / 2);
                    s.pic("board", 62, 50, 2, 0);
                    s.pic("switch", 40, 50);
                    s.pic("resistor", 62, 44);
                    s.pic("lamp", 86, 48);
                    s.pic("spark", x, 68, 0.5 + 0.2 * Math.sin(s.t * 25), 0);
                    s.pic("smoke", x + 3, 60 - (s.t * 12) % 14, 0.6, 0);
                    s.item(of(Reg.SOLDERING_IRON), x + 14, 54, 26);
                    s.item(lampBoard(), 132, 40, 30 * s.go(1.2, 0.4));
                });
    }

    static Scene trouble() {
        return new Scene("trouble",
                s -> {
                    s.item(lampBoard(), 44, 42, 40);
                    s.item(AllItems.GOGGLES.asStack(), mix(120, 60, s.go(0.4, 0.7)), 36, 30);
                    if (s.t > 1.3) {
                        s.box(84, 24, 60, 34, 0xE0101412);
                        s.text("NO_POWER", 114, 34, LIVE);
                        s.pic("battery", 114, 48, 0.4, 90);
                    }
                },
                s -> {
                    s.pic("switch_on", 30, 24);
                    s.pic("switch", 30, 60);
                    s.text("1", 50, 16, LIVE);
                    s.text("0", 50, 68, MUTED);
                    int c = s.blink(0.6) ? RED : 0xFF7A2A20;
                    s.wire(c, 43, 26, 80, 26, 80, 62, 43, 62);
                    s.wire(c, 80, 44, 118, 44);
                    s.pic("lamp", 126, 40);
                    s.pic("spark", 80, 44, 1 + 0.3 * Math.sin(s.t * 20), s.t * 90);
                },
                s -> {
                    double t = s.loop(4);
                    s.item(of(Reg.TABLE_ITEM), 34, 46, 38);
                    boolean ok = t > 2;
                    s.pic("board", 104, 44, 1.7, 0);
                    s.wire(ok ? LIVE : COPPER, 86, 44, ok ? 120 : 98, 44);
                    if (!ok) {
                        s.wire(COPPER, 108, 44, 120, 44);
                    }
                    s.pic(ok ? "check" : "cross", 104, 20);
                    s.at(t).hand(102, 46, 1.9);
                });
    }

    // ---- electricity

    static Scene dynamo() {
        return new Scene("dynamo",
                s -> {
                    boolean on = s.loop(2.4) > 1;
                    s.pic("board", 76, 42, 2.4, 0);
                    s.pic("battery", 38, 42, 0.7, 0);
                    s.box(32, 38, 12, 14, GREEN);
                    s.wire(on ? LIVE : COPPER, 50, 44, 104, 44);
                    s.pic(on ? "lamp_on" : "lamp", 112, 40);
                },
                s -> {
                    s.pic("gear", 24, 42, 1, s.t * 120);
                    for (int i = 0; i < 2; i++) {
                        s.pic("shaft", 44 + i * 14, 42);
                    }
                    s.item(of(Reg.DYNAMO_ITEM), 74, 42, 34);
                    s.wire(COPPER, 92, 42, 112, 42);
                    s.flow(30, 92, 42, 112, 42);
                    s.item(of(Reg.RACK_ITEM), 130, 42, 34);
                },
                s -> {
                    int step = (int) (s.loop(6) / 1.5);
                    int rpm = 32 << step;
                    s.pic("gear", 34, 36, 1.2, s.t * 40 * (1 << step));
                    s.text(rpm + " RPM", 34, 66, TEXT);
                    s.pic("arrow", 68, 36, 0.8, 0);
                    s.bar(88, 26, 52, 14, (rpm / 256.0), LIVE);
                    s.text(rpm / 4 + " FE/t", 114, 52, LIVE);
                    s.text(rpm * 36 + " SU", 114, 66, MUTED, 0.8);
                },
                s -> {
                    boolean on = s.loop(4) < 1.6;
                    s.wire(on ? LIVE : DIM, 14, 42, 50, 42);
                    if (on) {
                        s.flow(26, 14, 42, 50, 42);
                    } else {
                        s.pic("cross", 30, 42);
                    }
                    s.pic("chip", 70, 42, 1.2, 0);
                    s.text("RAM " + (on ? "87" : "0"), 70, 38, on ? LIVE : MUTED, 0.7);
                    s.text("ROM \u2714", 70, 47, GREEN, 0.7);
                    s.wire(on ? LIVE : DIM, 92, 42, 114, 42);
                    s.pic(on ? "lamp_on" : "lamp", 124, 38);
                });
    }

    private static void battery(Stage s, double x, double y, double full) {
        s.pic("battery", x, y);
        s.column(x - 8, y - 10, 16, 23, full, GREEN);
        s.text("+", x - 13, y - 18, RED);
        s.text("-", x + 13, y - 18, 0xFF8CC4E0);
    }

    static Scene loop() {
        return new Scene("loop",
                s -> {
                    battery(s, 30, 46, 0.8);
                    double w = s.go(0.5, 0.9);
                    s.wire(RED, 24, 28, 24, 12, mix(24, 112, w), 12);
                    if (w == 1) {
                        s.wire(RED, 112, 12, 112, 32);
                    }
                    s.item(of(Reg.BULB_ITEM), 118, 48, 36);
                    if (s.t > 2) {
                        s.pic("cross", 70, 70);
                    }
                },
                s -> {
                    s.item(of(Reg.BULB_ITEM), 118, 48, 36);
                    battery(s, 30, 46, 0.8);
                    s.wire(RED, 24, 28, 24, 12, 112, 12, 112, 32);
                    double w = s.go(0.4, 0.8);
                    s.wire(BLUE, 124, 64, 124, 76, mix(124, 30, w), 76);
                    if (w == 1) {
                        s.wire(BLUE, 30, 76, 30, 63);
                        s.pic("lamp_on", 118, 46);
                        s.flow(34, 24, 28, 24, 12, 112, 12, 112, 32);
                        s.flow(34, 124, 64, 124, 76, 30, 76, 30, 63);
                    }
                },
                s -> {
                    double t = s.loop(3.5);
                    boolean cut = t > 1.4;
                    battery(s, 30, 46, 0.8);
                    s.pic(cut ? "lamp" : "lamp_on", 118, 46, 1.2, 0);
                    s.wire(RED, 24, 28, 24, 12, cut ? 62 : 112, 12);
                    s.wire(RED, cut ? 84 : 112, 12, 112, 12, 112, 30);
                    s.wire(BLUE, 124, 62, 124, 76, 30, 76, 30, 63);
                    if (!cut) {
                        s.flow(34, 24, 28, 24, 12, 112, 12, 112, 30);
                    }
                    s.item(of(Reg.CABLE_SCISSORS), 74, cut ? 22 : 34 - 10 * s.at(t).go(0.8, 0.5), 22);
                },
                s -> {
                    s.item(of(Reg.POWER_CORD), 24, 24, 26);
                    s.wire(RED, 46, 20, 132, 20);
                    s.wire(BLUE, 46, 27, 132, 27);
                    s.item(of(Reg.COPPER_WIRE), 24, 60, 26);
                    s.wire(COPPER, 46, 60, 132, 60);
                    s.pic("check", 142, 23, 0.8, 0);
                    if (s.t > 0.8) {
                        s.pic("spark", 90, 60, 0.8 + 0.4 * Math.sin(s.t * 22), 0);
                        s.pic("hand", 96, 70);
                    }
                });
    }

    private static void wave(Stage s, double x, double y, double w, double high, int kind) {
        s.box(x - 2, y - high - 3, w + 4, 2 * high + 6, 0xB0101814);
        s.box(x, y, w, 0.6, DIM);
        for (int i = 0; i < w; i++) {
            double v = Math.sin((i / w * 2 + s.t * 0.8) * 2 * Math.PI);
            double at = kind == 0 ? v : kind == 1 ? Math.abs(v) : 0.92;
            s.box(x + i, y - at * high - 1, 1.2, 2, kind == 0 ? 0xFF8CC4E0 : LIVE);
        }
    }

    static Scene generator() {
        return new Scene("generator",
                s -> {
                    s.pic("gear", 42, 42, 1.3, s.t * 160);
                    s.pic("magnet", 42, 10, 0.7, 180);
                    s.pic("magnet", 42, 74, 0.7, 0);
                    s.pic("magnet", 10, 42, 0.7, 90);
                    s.pic("magnet", 74, 42, 0.7, -90);
                    wave(s, 94, 34, 50, 16, 0);
                    s.text("AC", 119, 64, 0xFF8CC4E0);
                },
                s -> {
                    double swing = Math.sin(s.t * 3) * 11;
                    s.item(of(Reg.ALTERNATOR_ITEM), 24, 42, 34);
                    s.wire(COPPER, 44, 24, 128, 24);
                    s.wire(COPPER, 44, 60, 128, 60);
                    s.dots("dot_blue", swing, 13, 44, 24, 128, 24);
                    s.dots("dot_blue", -swing, 13, 44, 60, 128, 60);
                    s.text("50 Hz", 86, 42, TEXT);
                },
                s -> {
                    wave(s, 8, 42, 36, 16, 0);
                    s.pic("arrow", 57, 22, 0.6, 0);
                    s.item(of(Reg.RECTIFIER_ITEM), 76, 42, 34);
                    s.pic("arrow", 97, 22, 0.6, 0);
                    wave(s, 108, 42, 36, 16, s.loop(5) < 2.5 ? 1 : 2);
                    s.text("AC", 26, 72, 0xFF8CC4E0);
                    s.text("DC", 126, 72, LIVE);
                },
                s -> {
                    s.item(of(Reg.ALTERNATOR_ITEM), 20, 40, 28);
                    s.wire(COPPER, 34, 40, 54, 40);
                    s.dots("dot_blue", Math.sin(s.t * 3) * 8, 10, 34, 40, 54, 40);
                    s.item(of(Reg.RECTIFIER_ITEM), 68, 40, 28);
                    s.wire(RED, 82, 40, 112, 40);
                    s.flow(24, 82, 40, 112, 40);
                    battery(s, 126, 44, (s.t * 0.18) % 1.1);
                },
                s -> {
                    double v = Math.min(420, s.loop(5) * 140);
                    s.item(of(Reg.BATTERY_ITEM), 38, 44, 42);
                    s.bar(76, 30, 60, 10, v / 420, v > 300 ? RED : GREEN);
                    s.box(76 + 60 * 300 / 420.0, 26, 1.5, 18, TEXT);
                    s.text((int) v + " V", 106, 54, v > 300 ? RED : TEXT);
                    s.text("300", 119, 20, MUTED, 0.7);
                    if (v > 300) {
                        s.pic(v > 380 ? "fire" : "smoke", 38, 22 - s.loop(0.8) * 5);
                    }
                });
    }

    static Scene motor() {
        return new Scene("motor",
                s -> {
                    battery(s, 24, 46, 0.8);
                    s.wire(RED, 18, 28, 18, 14, 74, 14, 74, 28);
                    s.wire(BLUE, 30, 63, 30, 74, 74, 74, 74, 58);
                    s.flow(30, 18, 28, 18, 14, 74, 14, 74, 28);
                    s.flow(-30, 30, 63, 30, 74, 74, 74, 74, 58);
                    s.item(of(Reg.MOTOR_ITEM), 76, 43, 32);
                    s.pic("shaft", 99, 43);
                    s.pic("gear", 124, 43, 1.1, s.t * 130);
                    s.text("96 RPM", 124, 74, TEXT, 0.8);
                },
                s -> {
                    battery(s, 24, 46, 0.8);
                    s.wire(BLUE, 18, 28, 18, 14, 74, 14, 74, 28);
                    s.wire(RED, 30, 63, 30, 74, 74, 74, 74, 58);
                    s.flow(-30, 18, 28, 18, 14, 74, 14, 74, 28);
                    s.flow(30, 30, 63, 30, 74, 74, 74, 74, 58);
                    s.item(of(Reg.MOTOR_ITEM), 76, 43, 32);
                    s.pic("shaft", 99, 43);
                    s.pic("gear", 124, 43, 1.1, -s.t * 130);
                    s.text("-96 RPM", 124, 74, TEXT, 0.8);
                },
                s -> {
                    boolean on = s.loop(3) > 1.2;
                    s.item(of(Items.REDSTONE), 76, 70, 18);
                    s.wire(on ? RED : 0xFF5A1D16, 76, 62, 76, 56);
                    s.wire(on ? LIVE : COPPER, 10, 38, 60, 38);
                    s.item(of(Reg.CONTACTOR_ITEM), 76, 38, 30);
                    s.wire(on ? LIVE : COPPER, 92, 38, 112, 38);
                    if (on) {
                        s.flow(34, 10, 38, 60, 38);
                        s.flow(34, 92, 38, 112, 38);
                    }
                    s.item(of(Reg.ELECTRIC_SAW_ITEM), 130, 38 + (on ? Math.sin(s.t * 50) * 0.6 : 0), 32);
                },
                s -> {
                    double t = s.loop(4.5), amps = Math.min(16, t * 8);
                    boolean cut = t > 2;
                    s.wire(cut ? COPPER : LIVE, 8, 34, 58, 34);
                    s.item(of(Reg.FUSE_BOX_ITEM), 76, 34, 34);
                    s.wire(cut ? COPPER : LIVE, 94, 34, 144, 34);
                    if (cut) {
                        s.pic("cross", 76, 12);
                    } else {
                        s.flow(20 + amps * 4, 8, 34, 58, 34);
                        s.flow(20 + amps * 4, 94, 34, 144, 34);
                    }
                    s.bar(46, 60, 60, 8, cut ? 0 : amps / 16, amps > 12 ? RED : GREEN);
                    s.text((cut ? 0 : (int) amps) + " / 16 A", 76, 76, cut ? RED : TEXT, 0.8);
                });
    }

    static Scene meter() {
        return new Scene("meter",
                s -> {
                    battery(s, 40, 44, 0.8);
                    double a = s.go(0.4, 0.5), b = s.go(1.1, 0.5);
                    s.wire(RED, 100, 30, mix(100, 45, a), 30);
                    s.wire(BLUE, 100, 58, mix(100, 47, b), 58);
                    s.item(of(Reg.MULTIMETER), 116, 44, 44);
                    if (b == 1) {
                        s.box(92, 6, 48, 14, 0xFF101412);
                        s.text("48.0 V", 116, 13, LIVE);
                    }
                },
                s -> {
                    boolean small = s.loop(5) > 2.5;
                    battery(s, 24, 46, 0.8);
                    s.wire(COPPER, 18, 28, 18, 14, 124, 14, 124, 30);
                    s.wire(COPPER, 30, 63, 30, 74, 124, 74, 124, 58);
                    s.flow(small ? 8 : 34, 18, 28, 18, 14, 124, 14, 124, 30);
                    s.item(of(Reg.RESISTOR_ITEM), 72, 16, 26);
                    s.text(small ? "470 \u03A9" : "47 \u03A9", 72, 36, TEXT, 0.8);
                    s.text(small ? "0.1 A" : "1 A", 72, 60, LIVE);
                    s.pic(small ? "lamp" : "lamp_on", 124, 44);
                },
                s -> {
                    boolean back = s.loop(5) > 2.5;
                    s.wire(COPPER, 8, 44, 144, 44);
                    if (back) {
                        s.flow(-26, 98, 44, 144, 44);
                    } else {
                        s.flow(26, 8, 44, 144, 44);
                    }
                    s.item(of(Reg.DIODE_ITEM), 76, 44, 42);
                    s.pic("arrow", 76, 16, back ? 0.7 : 1, back ? 180 : 0);
                    s.pic(back ? "cross" : "check", 76, 72, 0.8, 0);
                },
                s -> {
                    double t = s.loop(5);
                    boolean power = t < 2.6;
                    double full = power ? Math.min(1, t / 1.6) : Math.max(0, 1 - (t - 2.6) / 2);
                    s.wire(power ? LIVE : COPPER, 6, 30, 58, 30);
                    s.pic(power ? "check" : "cross", 26, 14, 0.8, 0);
                    s.item(of(Reg.CAPACITOR_ITEM), 76, 34, 36);
                    s.bar(56, 62, 40, 8, full, GREEN);
                    s.wire(full > 0 ? LIVE : COPPER, 94, 30, 120, 30);
                    s.pic(full > 0 ? "lamp_on" : "lamp", 130, 30);
                    if (full > 0) {
                        s.flow(26, 94, 30, 120, 30);
                    }
                },
                s -> {
                    double v = (Math.sin(s.t * 1.3 - Math.PI / 2) + 1) / 2;
                    s.item(of(Reg.RHEOSTAT_ITEM), 48, 34, 44);
                    s.box(22, 64, 52, 4, 0xFF101412);
                    s.pic("dot", 22 + 52 * v, 66, 1.4, 0);
                    s.text(Integer.toString((int) (v * 255)), 48, 77, TEXT, 0.8);
                    s.wire(COPPER, 72, 34, 108, 34);
                    s.flow(4 + 36 * v, 72, 34, 108, 34);
                    s.pic("lamp", 122, 36, 1.3, 0);
                    s.pic("lamp_on", 122, 36, 1.3 * (v > 0.25 ? 1 : 0), 0);
                });
    }

    static Scene line() {
        return new Scene("line",
                s -> {
                    s.text("48 V", 22, 22, TEXT);
                    s.wire(RED, 12, 42, 140, 42);
                    s.flow(48, 12, 42, 140, 42);
                    for (int i = 0; i < 4; i++) {
                        double f = (s.t * 0.7 + i * 0.25) % 1;
                        s.pic("fire", 40 + i * 26, 34 - 10 * f, 0.7 * (1 - f), 0);
                    }
                    s.pic("lamp", 132, 62);
                    s.text("100 %", 24, 58, GREEN, 0.8);
                },
                s -> {
                    s.item(of(Reg.TRANSFORMER_ITEM), 76, 40, 44);
                    s.wire(COPPER, 6, 34, 54, 34);
                    s.wire(COPPER, 98, 34, 146, 34);
                    s.dots("dot_blue", Math.sin(s.t * 3) * 16, 8, 6, 34, 54, 34);
                    s.dots("dot_blue", Math.sin(s.t * 3) * 4, 20, 98, 34, 146, 34);
                    s.text("48 V", 26, 18, TEXT);
                    s.text("192 V", 124, 18, LIVE);
                    s.text("4", 58, 72, MUTED);
                    s.text(":", 76, 72, MUTED);
                    s.text("16", 94, 72, MUTED);
                },
                s -> {
                    for (int i = 0; i < 3; i++) {
                        double x = 24 + i * 52;
                        s.box(x - 2, 34, 4, 46, 0xFF6B4A2B);
                        s.item(of(Reg.INSULATOR_ITEM), x, 28, 20);
                    }
                    s.wire(COPPER, 4, 18, 148, 18);
                    s.flow(16, 4, 18, 148, 18);
                    s.text("4000 V", 50, 50, LIVE);
                    s.pic("check", 102, 50);
                });
    }

    static Scene led() {
        return new Scene("led",
                s -> {
                    circuit(s, "330 \u03A9", 26);
                    s.pic("lamp_on", 124, 42);
                    s.text("9 mA", 76, 58, LIVE);
                },
                s -> {
                    double t = s.loop(4);
                    boolean burnt = t > 1.6;
                    circuit(s, "10 \u03A9", burnt ? 0 : 90);
                    if (burnt) {
                        s.pic("lamp", 124, 42);
                        s.pic("smoke", 124, 30 - (t - 1.6) * 8, 1.2, 0);
                        s.pic("cross", 124, 42);
                    } else {
                        s.pic("lamp_on", 124, 42, 1 + t * 0.3, 0);
                    }
                    s.text(burnt ? "0 mA" : "> 50 mA", 76, 58, RED);
                },
                s -> {
                    double t = s.loop(4), v = 1 - Math.exp(-t * 1.4);
                    s.pic("battery", 22, 42);
                    s.column(14, 32, 16, 23, 0.8, GREEN);
                    s.wire(COPPER, 34, 42, 96, 42);
                    s.pic("resistor", 60, 42, 1.4, 0);
                    s.flow(40 * (1 - v) + 1, 34, 42, 96, 42);
                    s.pic("tank", 116, 42);
                    s.column(105, 27, 22, 28, v, LIVE);
                    s.text(String.format(java.util.Locale.ROOT, "%.1f V", 5 * v), 116, 72, TEXT, 0.8);
                });
    }

    private static void circuit(Stage s, String ohms, double speed) {
        s.wire(COPPER, 22, 24, 22, 12, 124, 12, 124, 30);
        s.wire(COPPER, 124, 54, 124, 74, 22, 74, 22, 60);
        if (speed > 0) {
            s.flow(speed, 22, 24, 22, 12, 124, 12, 124, 30);
            s.flow(speed, 124, 54, 124, 74, 22, 74, 22, 60);
        }
        s.pic("battery", 22, 42);
        s.column(14, 32, 16, 23, 0.8, GREEN);
        s.text("5 V", 46, 42, TEXT, 0.8);
        s.pic("resistor", 76, 12, 1.4, 0);
        s.text(ohms, 76, 32, TEXT, 0.8);
    }

    // ---- automation

    static Scene redstone() {
        return new Scene("redstone",
                s -> {
                    double t = s.loop(3.4);
                    boolean on = t > 1.1;
                    s.item(of(Items.LEVER), 20, 40, 30);
                    s.wire(on ? RED : 0xFF5A1D16, 36, 42, 56, 42);
                    s.item(lampBoard(), 76, 42, 38);
                    s.wire(on ? RED : 0xFF5A1D16, 96, 42, 114, 42);
                    s.item(of(Items.REDSTONE_LAMP), 130, 42, 30);
                    if (on) {
                        s.pic("lamp_on", 130, 42, 0.8, 0);
                        s.flow(26, 36, 42, 56, 42);
                        s.flow(26, 96, 42, 114, 42);
                    }
                    s.at(t).hand(20, 40, 1);
                },
                s -> {
                    int side = (int) (s.loop(5) / 1.25);
                    s.pic("board", 76, 42, 1.2, 0);
                    s.pic("arrow", 76, 14, side == 0 ? 1 : 0.6, 90);
                    s.pic("arrow", 118, 42, side == 1 ? 1 : 0.6, 180);
                    s.pic("arrow", 76, 70, side == 2 ? 1 : 0.6, -90);
                    s.pic("arrow", 34, 42, side == 3 ? 1 : 0.6, 0);
                    s.text(new String[]{"TOP", "RIGHT", "BOTTOM", "LEFT"}[side], 76, 42, LIVE, 0.7);
                },
                s -> {
                    int v = (int) (s.loop(4.8) / 0.3);
                    s.text("rs_ain", 38, 14, MUTED, 0.8);
                    for (int i = 0; i < 15; i++) {
                        s.box(12 + i * 8.6, 62 - i * 2.6, 6, 6 + i * 2.6, i < v ? RED : 0xFF33211E);
                    }
                    s.text(Integer.toString(v), 118, 14, LIVE, 1.4);
                });
    }

    static Scene sensor() {
        return new Scene("sensor",
                s -> {
                    double v = (Math.sin(s.t * 1.2) + 1) / 2;
                    s.pic("tank", 34, 42, 1.4, 0);
                    s.column(19, 22, 30, 39, v, BLUE);
                    double look = (s.t * 1.5) % 1;
                    s.pic("eye", 82, 42);
                    s.dots("dot_blue", -s.t * 20, 9, 56, 42, 70, 42);
                    s.pic("arrow", 106, 42, 0.6 + 0.05 * look, 0);
                    s.text((int) (v * 100) + "", 132, 42, LIVE, 1.6);
                },
                s -> {
                    double v = (Math.sin(s.t * 1.2) + 1) / 2;
                    boolean full = v > 0.7;
                    s.pic("tank", 30, 42, 1.4, 0);
                    s.column(15, 22, 30, 39, v, BLUE);
                    s.box(12, 22 + 39 * 0.3, 36, 1.5, RED);
                    s.pic("chip", 80, 42);
                    s.text("> 70", 80, 43, TEXT, 0.7);
                    s.wire(full ? LIVE : COPPER, 97, 42, 118, 42);
                    s.pic(full ? "lamp_on" : "lamp", 130, 38, 1.1, 0);
                },
                s -> {
                    double v = (Math.sin(s.t * 0.9) + 1) / 2;
                    s.pic("dial", 26, 38, 1.8, v * 200 - 100);
                    s.text(Integer.toString((int) (v * 255)), 26, 66, LIVE);
                    s.wire(COPPER, 44, 38, 60, 38);
                    s.item(AllBlocks.ROTATION_SPEED_CONTROLLER.asStack(), 78, 40, 32);
                    // the angle is the speed summed up, so the gear never jumps
                    s.pic("gear", 124, 40, 1.3, 130 * (s.t - Math.cos(s.t * 0.9) / 0.9));
                });
    }

    static Scene air() {
        return new Scene("air",
                s -> {
                    boolean on = s.loop(3) > 1;
                    s.item(lampBoard(), 26, 48, 34);
                    s.pic("link_out", 26, 20, 1.4, 0);
                    if (on) {
                        double f = s.t * 1.6 % 1;
                        for (int i = 0; i < 3; i++) {
                            s.pic("wave_" + (i + 1), 50 + (i + f) * 17, 24);
                        }
                    }
                    s.pic("link_in", 124, 20, 1.4, 0);
                    s.pic(on ? "lamp_on" : "lamp", 124, 50, 1.2, 0);
                },
                s -> {
                    boolean same = s.loop(5) > 2.5;
                    s.item(of(Items.REDSTONE), 24, 28, 22);
                    s.item(of(Items.LEVER), 24, 54, 22);
                    s.pic("link_out", 48, 42, 1.3, 0);
                    s.pic("link_in", 104, 42, 1.3, 0);
                    s.item(of(Items.REDSTONE), 128, 28, 22);
                    s.item(of(same ? Items.LEVER : Items.COPPER_INGOT), 128, 54, 22);
                    s.pic(same ? "check" : "cross", 76, 42);
                });
    }

    /** A picture from Create: Aeronautics, nothing without that mod. */
    static final Supplier<ItemStack> PROPELLER = () -> of(BuiltInRegistries.ITEM.get(ResourceLocation.parse("aeronautics:andesite_propeller")));

    static Scene vehicles() {
        return new Scene("vehicles",
                s -> {
                    s.box(14, 66, 100, 5, COPPER); // floor, front wall and roof of the cabin, the bow is on the right
                    s.box(109, 18, 5, 48, COPPER);
                    s.box(14, 14, 100, 4, COPPER);
                    s.item(lampBoard(), 98, 42, 24);
                    s.pic("eye", 40, 42);
                    s.pic("arrow", 66 + 5 * Math.sin(s.t * 4), 42, 0.8, 0);
                    s.item(PROPELLER.get(), 132, 42, 26);
                },
                s -> {
                    double t = s.loop(4) / 4;
                    s.pic("cross", 136, 40, 0.9, 0);
                    s.item(lampBoard(), 20 + 100 * t, 42, 28);
                    s.text("go 120, 80, -300", 76, 12, TEXT, 0.9);
                    s.text("distance " + (int) (90 * (1 - t)), 76, 72, LIVE, 0.9);
                },
                s -> {
                    boolean turn = s.loop(4) < 2;
                    s.item(lampBoard(), 40, 42, 34);
                    s.pic("arrow", 74, 42, 1, turn ? 35 : -35);
                    s.pic("cross", 104, turn ? 64 : 20, 0.9, 0);
                    s.text(turn ? "right 35" : "above 12", 122, 42, LIVE, 0.9);
                },
                s -> {
                    double tilt = 25 * Math.sin(s.t * 1.6);
                    int lean = (int) Math.abs(tilt);
                    s.pic("board", 44, 42, 1.4, tilt);
                    s.line("speed 18", 88, 24, TEXT, 0.8);
                    s.line("nose_up 4", 88, 42, TEXT, 0.8);
                    s.line((tilt < 0 ? "lean_left " : "lean_right ") + lean, 88, 60, LIVE, 0.8);
                });
    }

    static Scene belt() {
        return new Scene("belt",
                s -> {
                    double down = Math.max(0, Math.sin(s.t * 4)) * 7;
                    s.item(of(AllBlocks.BASIN.get()), 34, 60, 30);
                    s.item(of(AllBlocks.MECHANICAL_PRESS.get()), 34, 18 + down, 30);
                    s.pic("arrow", 76, 60, 0.9, 0);
                    s.item(of(Reg.PATTERNED_PLATE), 76, 36, 22);
                    s.item(of(AllBlocks.BASIN.get()), 118, 60, 30);
                    s.item(of(AllBlocks.MECHANICAL_MIXER.get()), 118, 20, 30);
                },
                s -> {
                    ItemStack[] tools = {of(Reg.HAND_DRILL), of(Reg.PARTS_BASIC), of(Reg.SOLDERING_IRON)};
                    double move = s.loop(6) / 6 * 176 - 12;
                    double shift = (s.t * 29.3) % 16;
                    for (int i = -1; i < 10; i++) {
                        s.pic("belt", i * 16 + 8 + shift, 72);
                    }
                    s.item(move < 36 ? of(Reg.BLANK_PCB) : move < 116 ? of(Reg.DRILLED_PCB) : lampBoard(), move, 60, 20);
                    for (int i = 0; i < 3; i++) {
                        double x = 36 + i * 40, near = Math.max(0, 1 - Math.abs(move - x) / 12);
                        s.item(of(AllBlocks.DEPLOYER.get()), x, 14, 24);
                        s.item(tools[i], x, 32 + 12 * near, 16);
                    }
                },
                s -> {
                    s.item(of(Items.CHEST), 122, 48, 44);
                    for (int i = 0; i < 3; i++) {
                        double f = (s.t * 0.4 + i / 3.0) % 1;
                        s.item(lampBoard(), mix(10, 112, f), 44 - Math.sin(f * Math.PI) * 24, 20 * (f > 0.9 ? (1 - f) * 10 : 1));
                    }
                });
    }

    static Scene friends() {
        return new Scene("friends",
                s -> {
                    s.pic("battery", 24, 42, 1.2, 0);
                    s.column(14, 30, 20, 27, 0.8, GREEN);
                    s.wire(COPPER, 40, 42, 96, 42);
                    s.flow(32, 40, 42, 96, 42);
                    s.text("FE", 68, 28, LIVE);
                    s.item(of(Reg.RACK_ITEM), 118, 42, 42);
                },
                s -> {
                    s.item(lampBoard(), 28, 42, 38);
                    double f = s.t * 1.6 % 1;
                    for (int i = 0; i < 3; i++) {
                        s.pic("wave_" + (i + 1), 54 + (i + f) * 13, 42);
                    }
                    s.item(AllBlocks.REDSTONE_LINK.asStack(), 120, 42, 38);
                });
    }

    // ---- circuits

    private static Scene.Gate gate(String part, boolean two, java.util.function.IntBinaryOperator rule) {
        return new Scene.Gate(part, two, rule);
    }

    static Scene gates() {
        return new Scene("gates", gate("not", false, (a, b) -> 1 - a), gate("and", true, (a, b) -> a & b),
                gate("or", true, (a, b) -> a | b), gate("xor", true, (a, b) -> a ^ b));
    }

    static Scene memory() {
        return new Scene("memory",
                s -> {
                    double t = s.loop(4.5);
                    boolean press = t > 1 && t < 1.5, kept = t > 1;
                    keeper(s, press, false, kept);
                    s.at(t).hand(22, 24, 1);
                },
                s -> {
                    double t = s.loop(4.5);
                    boolean press = t > 1 && t < 1.5, kept = t < 1;
                    keeper(s, false, press, kept);
                    s.at(t).hand(22, 60, 1);
                },
                s -> {
                    int ticks = (int) (s.t / 0.5);
                    boolean high = ticks % 2 == 1;
                    s.pic("clock", 26, 34, 1.8, 0);
                    s.wire(high ? LIVE : COPPER, 42, 34, 66, 34);
                    s.pic("chip", 84, 34);
                    s.text("+1", 84, 34, TEXT);
                    s.wire(COPPER, 101, 34, 112, 34);
                    s.text(Integer.toString((ticks + 1) / 2 % 100), 128, 34, LIVE, 1.8);
                    for (int i = 0; i < 16; i++) {
                        boolean up = (ticks - 15 + i) % 2 != 0;
                        s.box(12 + i * 8, up ? 60 : 72, 8, 1.5, up ? LIVE : DIM);
                        s.box(12 + i * 8, 60, 1.5, 13, DIM);
                    }
                });
    }

    private static void keeper(Stage s, boolean set, boolean reset, boolean kept) {
        s.pic("button", 22, 24, 1.4, 0);
        s.pic("button", 22, 60, 1.4, 0);
        s.wire(set ? LIVE : COPPER, 34, 26, 62, 26);
        s.wire(reset ? LIVE : COPPER, 34, 62, 62, 62);
        s.box(62, 14, 34, 60, 0xFF121412);
        s.box(63, 15, 32, 58, 0xFF3C423E);
        s.text("S", 69, 27, TEXT);
        s.text("R", 69, 63, TEXT);
        s.pic("latch", 81, 44, 1.2, 0);
        s.wire(kept ? LIVE : COPPER, 96, 44, 114, 44);
        if (kept) {
            s.flow(26, 96, 44, 114, 44);
        }
        s.pic(kept ? "lamp_on" : "lamp", 126, 40, 1.1, 0);
    }

    static Scene chip() {
        return new Scene("chip",
                s -> {
                    double small = s.go(1.6, 1);
                    if (small < 1) {
                        double z = 1 - 0.6 * small;
                        s.pic("board", 76, 42, 2.4 * z, 0);
                        s.pic("xor", 76 - 14 * z, 42 - 12 * z, 1.2 * z, 0);
                        s.pic("and", 76 - 14 * z, 42 + 14 * z, 1.2 * z, 0);
                        s.pic("or", 76 + 20 * z, 42, 1.2 * z, 0);
                        s.text("pin_in", 76 - 36 * z, 42, LIVE, 0.6 * z);
                        s.text("pin_out", 76 + 38 * z, 42 + 12 * z, LIVE, 0.6 * z);
                    } else {
                        s.pic("chip", 76, 42, 1.2, 0);
                        s.text("ADD", 76, 43, LIVE, 0.9);
                    }
                },
                s -> {
                    s.pic("board", 76, 42, 2.6, 0);
                    for (int i = 0; i < 4; i++) {
                        double x = 34 + i * 28;
                        if (i > 0 && s.t > i * 0.5 + 0.3) {
                            s.wire(LIVE, x - 17, 42, x - 11, 42);
                        }
                        if (s.t > i * 0.5) {
                            s.pic("chip", x, 42 - 26 * (1 - s.go(i * 0.5, 0.35)), 0.7, 0);
                        }
                    }
                    if (s.t > 2.4) {
                        s.text("4 bit", 76, 68, LIVE);
                    }
                },
                s -> {
                    double f = s.loop(4) / 4;
                    s.pic("chip", 24, 42);
                    s.pic("chip", 128, 42, s.loop(4) > 3 ? 1 : 0.001, 0);
                    s.box(46, 30, 60, 24, 0xFF101412);
                    s.line("CC3:eJx9kU1".substring(0, Math.min(11, (int) (f * 18))), 50, 42, GREEN, 0.8);
                    s.pic("arrow", 76, 66, 0.9, 0);
                });
    }

    // ---- computers

    static Scene cable() {
        return new Scene("cable",
                s -> {
                    s.item(of(Reg.RACK_ITEM), 104, 44, 60);
                    for (int i = 0; i < 3; i++) {
                        double v = s.go(0.3 + i * 0.7, 0.6);
                        if (v < 1) {
                            s.item(lampBoard(), mix(22, 92, v), 20 + i * 24, 20);
                        }
                    }
                    s.text(Math.min(3, (int) Math.max(0, (s.t + 0.4) / 0.7)) + " / 8", 104, 78, TEXT, 0.8);
                },
                s -> {
                    s.item(of(Reg.RACK_ITEM), 22, 42, 32);
                    s.item(of(Reg.SCREEN_ITEM), 130, 42, 32);
                    s.box(40, 32, 72, 20, 0xFF3C423E);
                    for (int i = 0; i < 4; i++) {
                        s.box(40, 34 + i * 4.5, 72, 2.5, new int[]{RED, LIVE, GREEN, BLUE}[i]);
                    }
                    double f = s.loop(2) / 2;
                    s.box(mix(42, 92, f), 36, 18, 12, 0xFF101412);
                    s.text("87", mix(42, 92, f) + 9, 42, LIVE);
                    s.text("bus_out", 44, 66, MUTED, 0.7);
                    s.text("bus_in", 110, 66, MUTED, 0.7);
                },
                s -> {
                    double v = (Math.sin(s.t) + 1) / 2;
                    s.pic("tank", 24, 42, 1.2, 0);
                    s.column(11, 25, 26, 33, v, BLUE);
                    s.item(of(Reg.MODULE_ITEM), 56, 42, 28);
                    s.wire(0xFF9AA09A, 72, 42, 106, 42);
                    s.flow(30, 72, 42, 106, 42);
                    s.text(Integer.toString((int) (v * 100)), 89, 28, LIVE);
                    s.item(lampBoard(), 126, 42, 36);
                });
    }

    static Scene screen() {
        return new Scene("screen",
                s -> {
                    String word = "MERHABA";
                    if (!"tr_tr".equals(net.minecraft.client.Minecraft.getInstance().getLanguageManager().getSelected())) {
                        word = "HELLO";
                    }
                    int n = (int) (s.loop(word.length() * 0.45 + 1.6) / 0.45);
                    s.pic("screen", 76, 28, 1.25, 0);
                    s.line(word.substring(0, Math.min(n, word.length())) + (s.blink(0.6) ? "_" : ""), 52, 22, GREEN, 0.9);
                    s.pic("keyboard", 76, 68, 1.1, 0);
                    if (n < word.length()) {
                        s.pic("hand", 58 + n * 23 % 40, 74 - (s.t % 0.45 < 0.12 ? 0 : 3));
                    }
                },
                s -> {
                    s.pic("screen", 76, 42, 1.9, 0);
                    String[] face = {"..####..", ".#....#.", "#.#..#.#", "#......#", "#.#..#.#", "#..##..#", ".#....#.", "..####.."};
                    int shown = (int) (s.loop(4.5) * 24);
                    for (int i = 0; i < 64 && i < shown; i++) {
                        if (face[i / 8].charAt(i % 8) == '#') {
                            s.box(50 + i % 8 * 6.5, 16 + i / 8 * 6.5, 6, 6, LIVE);
                        }
                    }
                },
                s -> {
                    double near = 1 - s.go(0.5, 0.8);
                    boolean one = near == 0;
                    for (int i = 0; i < 4; i++) {
                        double sx = i % 2 * 2 - 1, sy = i / 2 * 2 - 1;
                        s.item(of(Reg.SCREEN_ITEM), 76 + sx * (15 + 14 * near), 42 + sy * (15 + 6 * near), 30);
                    }
                    if (one) {
                        s.pic("screen", 76, 42, 1.45, 0);
                        s.text("2 x 2", 76, 42, GREEN);
                    }
                });
    }

    private static void code(Stage s, int row, String... lines) {
        s.box(4, 4, 92, 76, 0xFF101412);
        for (int i = 0; i < lines.length; i++) {
            if (i == row) {
                s.box(4, 7 + i * 12, 92, 11, 0xFF4A3B16);
            }
            s.line(lines[i], 8, 13 + i * 12, i == row ? LIVE : TEXT, 0.8);
        }
    }

    static Scene program() {
        return new Scene("program",
                s -> {
                    String[] text = {"output 0 = 1", "wait 1 second", "output 0 = 0", "wait 1 second"};
                    int row = (int) (s.loop(4.8) / 1.2);
                    code(s, row, text);
                    s.pic(row < 2 ? "lamp_on" : "lamp", 124, 40, 1.3, 0);
                    s.text("OUT0", 124, 66, MUTED, 0.8);
                },
                s -> {
                    double t = s.loop(5);
                    int turn = (int) (s.t / 1.8), row = (int) (s.t % 1.8 / 0.6);
                    code(s, new int[]{1, 2, 3}[row], "forever", "  output 0 = 1", "  wait 1 second", "  output 0 = 0", "end");
                    s.pic("gear", 124, 38, 1, s.t * 90);
                    s.text(turn + 1 + "x", 124, 66, LIVE);
                },
                s -> {
                    int v = (int) (50 + 48 * Math.sin(s.t * 1.1));
                    boolean low = v < 20;
                    code(s, low ? 2 : 1, "level = input 0", "if level < 20", "  output 0 = 1", "end");
                    s.pic("tank", 124, 34, 1.2, 0);
                    s.column(111, 17, 26, 33, v / 100.0, BLUE);
                    s.text(Integer.toString(v), 124, 66, low ? RED : LIVE);
                },
                s -> {
                    code(s, 1, "x = 0", "x = x + 1", "print x");
                    int x = (int) (s.loop(8) / 0.8);
                    s.box(108, 14, 32, 22, 0xFF3C423E);
                    s.text("x", 124, 20, MUTED, 0.8);
                    s.text(Integer.toString(x), 124, 30, LIVE);
                    s.pic("screen", 124, 60, 0.75, 0);
                    s.text(Integer.toString(x), 124, 60, GREEN);
                });
    }

    private static void machine(Stage s, int lit) {
        String[] names = {"ROM", "CPU", "RAM"};
        for (int i = 0; i < 3; i++) {
            s.pic("chip", 26 + i * 50, 30, 1.1, 0);
            s.text(names[i], 26 + i * 50, 31, i == lit ? LIVE : TEXT, 0.8);
        }
        s.wire(COPPER, 46, 30, 56, 30);
        s.wire(COPPER, 96, 30, 106, 30);
    }

    static Scene processor() {
        return new Scene("processor",
                s -> {
                    machine(s, 0);
                    double f = s.go(0.4, 1.2);
                    s.box(mix(6, 52, f), 58, 48, 13, 0xFF101412);
                    s.text("add r0, 1", mix(30, 76, f), 65, LIVE, 0.8);
                },
                s -> {
                    machine(s, 1);
                    int n = (int) (s.loop(6) / 1.2);
                    for (int i = 0; i < 4; i++) {
                        s.box(17 + i * 30, 56, 27, 20, i == 0 ? LIVE : 0xFF3C423E);
                        s.box(18 + i * 30, 57, 25, 18, 0xFF1D201E);
                        s.text("r" + i, 30 + i * 30, 62, MUTED, 0.6);
                        s.text(i == 0 ? Integer.toString(n) : "0", 30 + i * 30, 70, i == 0 ? LIVE : DIM, 0.9);
                    }
                },
                s -> {
                    machine(s, 1);
                    int n = (int) (s.loop(6) / 1.2);
                    s.wire(LIVE, 76, 46, 76, 64, 112, 64);
                    s.flow(28, 76, 46, 76, 64, 112, 64);
                    s.digit(124, 64, 1.5, n);
                    s.text("out 0, r0", 38, 64, LIVE, 0.8);
                    s.text(Integer.toString(n), 142, 64, LIVE);
                },
                s -> {
                    int row = (int) (s.loop(3.2) / 0.8);
                    code(s, row, "loop: inc r0", "  out 0, r0", "  wait 20", "  jmp loop");
                    s.pic("arrow", 118, 58 - 38 * s.at(s.loop(3.2)).go(2.4, 0.7), 1, -90);
                });
    }

    static Scene ladder() {
        return new Scene("ladder",
                s -> {
                    for (int i = 0; i < 5; i++) {
                        s.drop("nand", 28 + i * 24, 28, i * 0.3);
                    }
                    if (s.t > 1.8) {
                        s.pic("arrow", 76, 48, 0.7, 90);
                        s.text("1 bit", 76, 70, LIVE, 1.3);
                    }
                },
                s -> {
                    String[] names = {"ADD", "ALU", "REG", "PC"};
                    for (int i = 0; i < 4; i++) {
                        double v = s.go(i * 0.6, 0.35);
                        s.pic("chip", 22 + i * 36, 42 - 24 * (1 - v), v, 0);
                        if (v == 1) {
                            s.text(names[i], 22 + i * 36, 43, LIVE, 0.8);
                        }
                    }
                },
                s -> {
                    String[] names = {"ADD", "ALU", "REG", "PC"};
                    double in = s.go(0.4, 1.1);
                    if (in < 1) {
                        for (int i = 0; i < 4; i++) {
                            s.pic("chip", mix(22 + i * 36, 40, in), 42, 1 - 0.6 * in, 0);
                        }
                    } else {
                        s.pic("chip", 40, 42, 1.5, 0);
                        s.text("CPU", 40, 43, LIVE, 1.2);
                        s.wire(LIVE, 66, 42, 84, 42);
                        s.flow(26, 66, 42, 84, 42);
                        s.pic("screen", 114, 42, 1.1, 0);
                        s.line("> 2+2", 94, 36, GREEN, 0.8);
                        if (s.t > 2.4) {
                            s.line("4", 94, 46, GREEN, 0.8);
                        }
                    }
                });
    }
}
