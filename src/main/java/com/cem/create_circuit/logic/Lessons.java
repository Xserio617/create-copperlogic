package com.cem.create_circuit.logic;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class Lessons {

    public static final String PREFIX = "part/";

    private static final Set<String> PRESSED = Set.of("CLK", "WR", "RST", "CLR", "T", "R");

    private static final Map<String, int[]> START = Map.of("add8", new int[]{48, 32}, "alu8", new int[]{48, 32, 0},
            "alu8_pro", new int[]{48, 32, 0}, "terminal", new int[]{'A'}, "pixels", new int[]{32, 32}, "mux8", new int[]{32, 128},
            "tri8", new int[]{32, 128}, "mcu", new int[]{16, 32});

    private static final Map<String, int[]> START_HIGH = Map.of("add16", new int[]{16, 8}, "alu16", new int[]{16, 8, 0}, "mux16", new int[]{16, 32}, "mcu16", new int[]{16, 32});
    private static final int CONTROL = 2, HELPER = 8, PART = 14, READER = 22, LAMP = 28;

    private final Draft d;
    private final List<Runnable> traces = new ArrayList<>();
    private final int left, rows;

    private Lessons(String type, int size) {
        d = new Draft("Lesson: " + type, size, Examples.SOURCE);
        left = size == 0 ? 0 : 12;
        rows = d.design.height;
    }

    static Design make(String type) {
        return switch (type) {
            case "chip1" -> chip("", 1);
            case "chip4" -> chip("4", 4);
            case "chip8" -> chip("8", 8);
            case "chip16" -> chip("16", 16);
            case "pin_in", "pin_out" -> insideChip(type, "");
            case "pin_in4", "pin_out4" -> insideChip(type, "4");
            case "pin_in8", "pin_out8" -> insideChip(type, "8");
            case "pin_in16", "pin_out16" -> insideChip(type, "16");
            case "tag", "tag4", "tag8", "tag16" -> tagged(type);
            case "tri", "tri8" -> shared(type);
            case "msg_out", "msg_in" -> messages(type);
            case "code_out", "code_in" -> programs(type);
            case "picture16" -> picture();
            case "led" -> colours();
            case "wrench" -> workshop();
            case "battery", "ground", "resistor", "pot", "capacitor", "diode", "diode_led", "npn", "pnp", "adc8", "dac8" -> volts(type);
            default -> Parts.get(type) == null ? null : around(type);
        };
    }

    private static Design messages(String type) {
        Draft d = new Draft("Lesson: " + type, 0, Examples.SOURCE);
        Part a = d.add("dial", 2, 3).label("A x16").param(5), send = d.add("button", 2, 9).label("SEND").param(5);
        Part out = d.add("msg_out", 9, 5).param(3), in = d.add("msg_in", 17, 5).param(3);
        Part y = d.add("probe", 25, 3).label("Y");
        Part stb = d.add("led", 25, 9).param(1).label("STB");
        d.wire(a, "Y", out, "A").wire(send, "Y", out, "SEND").wire(in, "Y", y, "A").wire(in, "STB", stb, "A");
        return d.design;
    }

    private static Design programs(String type) {
        Draft d = new Draft("Lesson: " + type, 0, Examples.SOURCE);
        Part send = d.add("button", 2, 3).label("SEND").param(5), out = d.add("code_out", 9, 2).param(4);
        Part in = d.add("code_in", 17, 2).param(4), ok = d.add("led", 25, 3).param(1).label("OK");
        Part mcu = d.add("mcu", 9, 9), count = d.add("probe", 25, 9).label("OUT0");
        Examples.wrench(mcu, "forever\n  n = n + 1\n  output 0 = n\n  wait 1 second\nend\n");
        d.wire(send, "Y", out, "SEND").wire(in, "OK", ok, "A").wire(mcu, "OUT0", count, "A");
        return d.design;
    }

    private static Design picture() {
        Draft d = new Draft("Lesson: picture16", 1, Examples.SOURCE);
        Part n = d.add("dial", 4, 8).label("N"), mcu = d.add("mcu16", 14, 6), chip = d.add("picture16", 36, 6);
        Examples.wrench(mcu, """
                define set r, v
                  output 0 = v
                  output 2 = r
                end
                set(2, 100)
                set(9, 10)
                forever
                  for i = 0 to 15
                    set(0, i * 10)
                    tone = 0
                    if i * 16 <= input 0
                      tone = i
                    end
                    set(8, tone)
                    set(15, 3)
                  end
                  set(15, 4)
                end
                """);
        d.wire(n, "Y", mcu, "IN0").wire(mcu, "OUT0", chip, "D").wire(mcu, "OUT2", chip, "REG").wire(mcu, "STB", chip, "WR");
        return d.design;
    }

    private static Design workshop() {
        Draft d = new Draft("Lesson: wrench", 0, Examples.SOURCE);
        Part a = d.add("dial", 1, 4).label("IN0"), b = d.add("dial", 1, 9).label("IN1"), mcu = d.add("mcu", 8, 4);
        Part x = d.add("probe", 26, 2).label("OUT0"), y = d.add("probe", 26, 6).label("OUT1"), screen = d.add("terminal", 21, 12);
        d.wire(a, "Y", mcu, "IN0").wire(b, "Y", mcu, "IN1").wire(mcu, "OUT0", x, "A").wire(mcu, "OUT1", y, "A");
        d.wire(mcu, "OUT2", screen, "D").wire(mcu, "STB", screen, "WR");
        return d.design;
    }

    private static Design around(String type) {
        PartSpec spec = Parts.get(type);
        List<Port> in = spec.ports().stream().filter(p -> !p.output()).toList();
        List<Port> out = spec.ports().stream().filter(Port::output).toList();

        in = in.stream().filter(p -> !p.name().equals("RUN") && !p.name().equals("PG")).toList();
        int most = Math.max(in.size(), out.size());
        Lessons l = new Lessons(type, most > 5 ? 1 : 0);
        Part part = l.add(type, PART, (l.rows - spec.height(0)) / 2);
        prepare(part);
        int dial = 0;
        for (int i = 0; i < in.size(); i++) {
            Port port = in.get(i);
            int start = port.width() == 1 ? 0 : (START.containsKey(type) ? START : START_HIGH).getOrDefault(type, new int[8])[dial++];
            l.control(port, l.row(i, in.size()), start, type.equals("latch"), part);
        }
        for (int i = 0; i < out.size(); i++) {
            l.reader(out.get(i), l.row(i, out.size()), i, part);
        }
        return l.finish();
    }

    private static void prepare(Part part) {
        switch (part.type) {
            case "link_in", "link_out" -> part.text("minecraft:redstone|minecraft:book");
            case "link_aout" -> part.text("minecraft:redstone|minecraft:paper");
            case "bus_in", "bus_out" -> part.param(3);
            case "rom" -> {

                StringBuilder hex = new StringBuilder();
                for (int a = 0; a < 256; a++) {
                    hex.append(String.format("%02X ", (a >> 4) * (a >> 4)));
                }
                part.text = hex.toString().strip();
                part.data = Assembler.hex(part.text).code();
            }
            case "rom16" -> {

                StringBuilder hex = new StringBuilder();
                for (int a = 0; a < 256; a++) {
                    hex.append(String.format("%04X ", (a >> 4) * 1000));
                }
                part.text = hex.toString().strip();
                part.data = Assembler.words(part.text).code();
            }
            case "mcu", "mcu16" -> Examples.wrench(part, """
                    forever
                      output 0 = input 0 + input 1
                      if input 0 > input 1
                        output 1 = 1
                      else
                        output 1 = 0
                      end
                    end
                    """);
            default -> {
            }
        }
    }

    private Lessons wire(Part a, String from, Part b, String to) {
        traces.add(() -> d.wire(a, from, b, to));
        return this;
    }

    private Design finish() {
        traces.forEach(Runnable::run);
        return d.design;
    }

    private Part add(String type, int x, int y) {
        return d.add(type, left + x, y);
    }

    private int row(int i, int count) {
        return (rows - (count - 1) * 4) / 2 + i * 4;
    }

    private void control(Port port, int y, int start, boolean press, Part to) {
        if (port.width() == 1) {
            Part c = add(press || PRESSED.contains(port.name()) ? "button" : "switch", CONTROL, y).label(port.name());
            wire(c, "Y", to, port.name());
            return;
        }
        if (port.width() == 16 && port.name().equals("A") && to.type.endsWith("m16")) {

            wire(add("dial", CONTROL, y).param(start).label("A"), "Y", to, "A");
            return;
        }

        Part c = add("dial", CONTROL, y).param(start).label(port.name() + (port.width() == 4 ? " x16" : port.width() == 16 ? " x256" : ""));
        if (port.width() == 4) {
            Part half = add("nibbles", HELPER, y - 1);
            wire(c, "Y", half, "D").wire(half, "HI", to, port.name());
        } else if (port.width() == 16) {
            Part whole = add("merge16", HELPER, y - 1);
            wire(c, "Y", whole, "HI").wire(whole, "D", to, port.name());
        } else {
            wire(c, "Y", to, port.name());
        }
    }

    private void reader(Port port, int y, int colour, Part from) {
        Part r = add(port.width() == 1 ? "led" : port.width() == 16 ? "probe16" : "probe", LAMP, y).label(port.name());
        if (port.width() == 1) {
            r.param(colour % 6);
        }
        if (port.width() == 4) {
            Part whole = add("byte", READER, y - 1);
            wire(from, port.name(), whole, "LO").wire(whole, "D", r, "A");
        } else {
            wire(from, port.name(), r, "A");
        }
    }

    private static Design shared(String type) {
        Lessons l = new Lessons(type, 0);
        String wide = type.equals("tri") ? "switch" : "dial";
        Part a = l.add(wide, CONTROL, 3).label("A"), b = l.add(wide, CONTROL, 15).label("B");
        Part en = l.add("switch", CONTROL, 9).label("EN");
        Part not = l.add("not", 8, 11);
        Part first = l.add(type, 16, 4), second = l.add(type, 16, 12);
        Part end = l.add(type.equals("tri") ? "led" : "probe", LAMP, 9).label("Y");
        if (!type.equals("tri")) {
            a.param(START.get(type)[0]);
            b.param(START.get(type)[1]);
        }
        l.wire(a, "Y", first, "A").wire(en, "Y", first, "EN").wire(en, "Y", not, "A").wire(not, "Y", second, "EN");
        l.wire(b, "Y", second, "A").wire(first, "Y", end, "A").wire(second, "Y", end, "A");
        return l.finish();
    }

    private static Design tagged(String type) {
        Lessons l = new Lessons(type, 0);
        Part from = l.add(type.equals("tag") ? "switch" : "dial", CONTROL, 5).label(type.equals("tag16") ? "A x256" : "A");
        Part to = l.add(type.equals("tag") ? "led" : type.equals("tag16") ? "probe16" : "probe", LAMP, 14).label("Y");
        if (type.equals("tag4")) {
            Part half = l.add("nibbles", HELPER, 4), whole = l.add("byte", READER, 13);
            l.d.tag(half, "HI", "line").tag(whole, "LO", "line");
            l.wire(from, "Y", half, "D").wire(whole, "D", to, "A");
        } else if (type.equals("tag16")) {
            Part whole = l.add("merge16", HELPER, 4);
            l.d.tag(whole, "D", "line").tag(to, "A", "line");
            l.wire(from, "Y", whole, "HI");
        } else {
            l.d.tag(from, "Y", "line").tag(to, "A", "line");
        }
        return l.finish();
    }

    private static Design volts(String type) {
        Lessons l = new Lessons(type, 0);
        Part a = switch (type) {
            case "battery" -> l.add("battery", 3, 8).rot(1);
            case "npn" -> l.add("switch", CONTROL, 13).label("A");
            case "pnp" -> l.add("switch", CONTROL, 6).label("A");
            case "pot", "adc8" -> l.add("battery", 3, 4).rot(1);
            case "capacitor" -> l.add("button", CONTROL, 5).label("T");
            case "diode" -> l.add("switch", CONTROL, 3).label("A");
            case "dac8" -> l.add("dial", CONTROL, 5).label("D");
            default -> l.add("switch", CONTROL, 9).label("A");
        };
        switch (type) {
            case "battery" -> {
                Part ohms = l.add("resistor", 11, 3), led = l.add("diode_led", 24, 8).rot(1).label("Y");
                l.wire(a, "+", ohms, "A").wire(ohms, "B", led, "A").wire(led, "K", a, "-");
            }
            case "resistor" -> {
                Part ground = l.add("ground", 29, 18);
                int[] ohms = {330, 2200, 10_000};
                for (int i = 0; i < ohms.length; i++) {
                    Part r = l.add("resistor", 9, 3 + i * 6).param(ohms[i]);
                    Part led = l.add("diode_led", 18, 3 + i * 6).param(i).label("" + (char) ('X' + i));
                    l.wire(a, "Y", r, "A").wire(r, "B", led, "A").wire(led, "K", ground, "0V");
                }
            }
            case "pot", "adc8" -> {
                Part slider = l.add("pot", 11, 3).label("W"), adc = l.add("adc8", 17, 14), number = l.add("probe", LAMP, 14).label("Y");
                l.wire(a, "+", slider, "A").wire(slider, "B", a, "-").wire(slider, "W", adc, "A").wire(adc, "D", number, "A");
            }
            case "capacitor" -> {
                Part diode = l.add("diode", 8, 5), farads = l.add("capacitor", 15, 11).rot(1).param(1000);
                Part ohms = l.add("resistor", 18, 5).param(1000), led = l.add("diode_led", 27, 8).rot(1).param(1).label("Y"), ground = l.add("ground", 21, 18);
                l.wire(a, "Y", diode, "A").wire(diode, "K", farads, "A").wire(diode, "K", ohms, "A").wire(ohms, "B", led, "A");
                l.wire(led, "K", ground, "0V").wire(farads, "B", ground, "0V");
            }
            case "diode" -> {
                Part b = l.add("switch", CONTROL, 14).label("B");
                Part first = l.add("diode", 9, 3), second = l.add("diode", 9, 14);
                Part ohms = l.add("resistor", 18, 8), led = l.add("diode_led", 27, 10).rot(1).label("Y"), ground = l.add("ground", 21, 18);
                l.wire(a, "Y", first, "A").wire(b, "Y", second, "A").wire(first, "K", ohms, "A").wire(second, "K", ohms, "A");
                l.wire(ohms, "B", led, "A").wire(led, "K", ground, "0V");
            }
            case "diode_led" -> {
                Part ground = l.add("ground", 27, 18);
                for (int i = 0; i < 2; i++) {
                    Part r = l.add("resistor", 8, 4 + i * 9), led = l.add("diode_led", 18, 4 + i * 9).rot(i * 2).param(i).label(i == 0 ? "Y" : "Z");
                    l.wire(a, "Y", r, "A").wire(r, "B", led, i == 0 ? "A" : "K").wire(led, i == 0 ? "K" : "A", ground, "0V");
                }
            }
            case "npn" -> {
                Part battery = l.add("battery", 3, 3).rot(1), load = l.add("resistor", 9, 3), led = l.add("diode_led", 18, 3).label("Y");
                Part base = l.add("resistor", 9, 13).param(10_000), t = l.add("npn", 19, 12), ground = l.add("ground", 21, 18);
                l.wire(battery, "+", load, "A").wire(load, "B", led, "A").wire(led, "K", t, "C").wire(a, "Y", base, "A").wire(base, "B", t, "B");
                l.wire(t, "E", ground, "0V").wire(battery, "-", ground, "0V");
            }
            case "pnp" -> {
                Part battery = l.add("battery", 3, 13).rot(1);
                Part base = l.add("resistor", 9, 6).param(10_000), t = l.add("pnp", 18, 5);
                Part load = l.add("resistor", 24, 11).rot(1), led = l.add("diode_led", 17, 14).rot(1).label("Y"), ground = l.add("ground", 11, 18);
                l.wire(battery, "+", t, "E").wire(a, "Y", base, "A").wire(base, "B", t, "B").wire(t, "C", load, "A").wire(load, "B", led, "A");
                l.wire(led, "K", ground, "0V").wire(battery, "-", ground, "0V");
            }
            case "dac8" -> {
                Part dac = l.add("dac8", 9, 5), ohms = l.add("resistor", 18, 5), led = l.add("diode_led", 27, 8).rot(1).label("Y"), ground = l.add("ground", 21, 17);
                l.wire(a, "Y", dac, "D").wire(dac, "A", ohms, "A").wire(ohms, "B", led, "A").wire(led, "K", ground, "0V");
            }
            default -> {
                Part ohms = l.add("resistor", 9, 9), led = l.add("diode_led", 18, 9).label("Y"), ground = l.add("ground", 27, 16);
                l.wire(a, "Y", ohms, "A").wire(ohms, "B", led, "A").wire(led, "K", ground, "0V");
            }
        }
        return l.finish();
    }

    private static Design colours() {
        Lessons l = new Lessons("led", 0);
        Part sw = l.add("switch", CONTROL, 9).label("A");
        for (int i = 0; i < 6; i++) {
            l.wire(sw, "Y", l.add("led", i < 3 ? 14 : 24, 3 + i % 3 * 6).param(i), "A");
        }
        return l.finish();
    }

    private static Design chip(String suffix, int width) {
        Lessons l = new Lessons("chip" + width, 0);
        Part in = l.add("pin_in" + suffix, CONTROL, 9).label("IN"), out = l.add("pin_out" + suffix, LAMP, 9).label("OUT");
        if (width == 4) {
            Part split = l.add("split4", 6, 6), merge = l.add("merge4", 20, 6);
            l.wire(in, "P", split, "D").wire(merge, "D", out, "P");
            for (int bit = 0; bit < 4; bit++) {
                Part not = l.add("not", 14, 2 + bit * 4);
                l.wire(split, "" + bit, not, "A").wire(not, "Y", merge, "" + bit);
            }
        } else if (width == 16) {
            Part split = l.add("split16", 8, 8), merge = l.add("merge16", 21, 8);
            l.wire(in, "P", split, "D").wire(merge, "D", out, "P");
            for (String half : new String[]{"LO", "HI"}) {
                Part not = l.add("not8", PART, half.equals("LO") ? 5 : 12);
                l.wire(split, half, not, "A").wire(not, "Y", merge, half);
            }
        } else {
            Part not = l.add("not" + suffix, PART, 8);
            l.wire(in, "P", not, "A").wire(not, "Y", out, "P");
        }
        return l.finish();
    }

    private static Design insideChip(String type, String suffix) {
        int width = suffix.isEmpty() ? 1 : Integer.parseInt(suffix);
        Lessons l = new Lessons(type, 0);
        Part chip = l.add(Parts.CHIP_PREFIX + Examples.PREFIX + PREFIX + "chip" + width, PART, 8).label("FLIP");
        l.control(new Port("IN", width, false, 0, 0), 9, 0, false, chip);
        l.reader(new Port("OUT", width, true, 0, 0), 9, 0, chip);
        return l.finish();
    }
}
