package com.cem.create_circuit.client.guide;

import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.Draft;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.Part;

import java.util.List;

import static com.cem.create_circuit.client.guide.Stage.MUTED;
import static com.cem.create_circuit.client.guide.Stage.TEXT;

final class AdvancedSixteen {

    private AdvancedSixteen() {
    }

    static List<Topic> topics() {
        return List.of(sixteen(), merge16(), split16(), tag16(), pinIn16(), pinOut16(), const16(), probe16(), reg16(), counter16(),
                add16(), alu16(), cmp16(), mux16(), rom16(), ram16(), mcu16(), picture16());
    }

    private static Topic sixteen() {
        return Topic.of("sixteen", "math")
                .scene("scene",
                        s -> halves(s, 1000),
                        s -> {
                            int n = 253 + (int) s.loop(6);
                            s.text(Integer.toString(n), 76, 40, TEXT, 1.6);
                            s.text(n / 256 + " x 256 + " + n % 256, 76, 62, MUTED, 0.8);
                        })
                .text("what")
                .heading("join").text("join.text")
                .table("@have | @want | @take", "8 | 16 | merge16", "16 | 8 | split16", "1 | 16 | @bits")
                .heading("sum").board("sum.board", AdvancedSixteen::sum)
                .tried(AdvancedSixteen::sum, "S", "A=100 B=50", "A=200 B=100", "A=255 B=255")
                .text("sum.text")
                .note("wrong");
    }

    private static Topic merge16() {
        return Topic.part("merge16", "chip")
                .scene("scene", s -> {
                    int hi = (int) s.loop(5);
                    Draw.block(s, null, null, 76, 40, 44, 40, "LO HI", "D", 44, hi, hi * 256 + 44);
                })
                .text("what").heading("#pins").pins().heading("#how").text("how")
                .tried("D", "LO=44 HI=0", "LO=44 HI=1", "LO=232 HI=3", "LO=255 HI=255")
                .practice().heading("#use").text("use").note("wrong");
    }

    private static Topic split16() {
        return Topic.part("split16", "chip")
                .scene("scene", s -> {
                    int n = 254 + (int) s.loop(5);
                    Draw.block(s, null, null, 76, 40, 44, 40, "D", "LO HI", n, n & 255, n >> 8);
                })
                .text("what").heading("#pins").pins().heading("#how").text("how")
                .practice().heading("#use").text("use").note("wrong");
    }

    private static Topic tag16() {
        return Topic.part("tag16", "chip")
                .text("what").heading("#pins").pins().heading("#how").text("how")
                .practice().note("wrong");
    }

    private static Topic pinIn16() {
        return Topic.part("pin_in16", "chip")
                .text("what").heading("#pins").pins().heading("#how").text("how")
                .practice().heading("#use").text("use");
    }

    private static Topic pinOut16() {
        return Topic.part("pin_out16", "chip")
                .text("what").heading("#pins").pins().heading("#how").text("how")
                .practice();
    }

    private static Topic const16() {
        return Topic.part("const16", "chip")
                .text("what").heading("#pins").pins().heading("#setting").text("setting")
                .practice().heading("#use").text("use");
    }

    private static Topic probe16() {
        return Topic.part("probe16", "chip")
                .text("what").heading("#pins").pins().heading("#how").text("how")
                .practice().note("wrong");
    }

    private static Topic reg16() {
        return Topic.part("reg16", "ram")
                .scene("scene", s -> {
                    double t = s.loop(4);
                    Draw.block(s, null, "ram", 76, 40, 48, 56, "D EN CLK RST", "Q", 4096, 1, t > 1 && t < 1.6 ? 1 : 0, 0, t > 1 ? 4096 : 0);
                })
                .text("what").heading("#pins").pins().heading("#how").text("how")
                .practice()
                .heading("total").board("total.board", AdvancedSixteen::total)
                .tried(AdvancedSixteen::total, "Q", "CLK!", "CLK! ~12 CLK!", "CLK! ~12 CLK! ~12 CLK!")
                .text("total.text").note("wrong");
    }

    private static Topic counter16() {
        return Topic.part("counter16", "ram")
                .scene("scene", s -> {
                    int n = (int) s.loop(6), q = 65532 + n & 0xFFFF;
                    Draw.block(s, null, "ram", 76, 40, 48, 64, "D EN CLK LD RST", "Q CO", 0, 1, s.loop(1) < 0.4 ? 1 : 0, 0, 0, q, q == 65535 ? 1 : 0);
                })
                .text("what").heading("#pins").pins().heading("#how").text("how")
                .practice()
                .heading("time").board("time.board", AdvancedSixteen::seconds).text("time.text");
    }

    private static Topic add16() {
        return Topic.part("add16", "math")
                .scene("scene", s -> {
                    int a = 1000 * (int) s.loop(6);
                    Draw.block(s, "+", null, 76, 40, 44, 48, "A B CI", "S CO", a, 250, 0, a + 250, 0);
                })
                .text("what").heading("#pins").pins().heading("#how").text("how")
                .tried("S CO", "A=16 B=8 CI=0", "A=16 B=8 CI=1", "A=240 B=16 CI=0")
                .practice().heading("#use").text("use").note("wrong");
    }

    private static Topic alu16() {
        return Topic.part("alu16", "math")
                .text("what").heading("#pins").pins()
                .heading("ops").table("OP | Y", "0 | A + B", "1 | A - B", "2 | A AND B", "3 | A OR B", "4 | A XOR B", "5 | NOT A", "6 | A x 2", "7 | A / 2",
                        "8 | B", "9 | A", "10 | A x B", "11 | A / B", "12 | @rest", "13 | A + 1", "14 | A - 1", "15 | 0")
                .heading("#how").text("how")
                .tried("Y C Z", "A=16 B=8 OP=0", "A=16 B=8 OP=1", "A=8 B=16 OP=1", "A=16 B=16 OP=1", "A=16 B=8 OP=11")
                .practice().note("wrong");
    }

    private static Topic cmp16() {
        return Topic.part("cmp16", "math")
                .text("what").heading("#pins").pins().heading("#how").text("how")
                .tried("< = >", "A=4 B=8", "A=8 B=8", "A=8 B=4")
                .practice().heading("#use").text("use");
    }

    private static Topic mux16() {
        return Topic.part("mux16", "chip")
                .text("what").heading("#pins").pins().heading("#how").text("how")
                .tried("Y", "S=0", "S=1")
                .practice().heading("#use").text("use");
    }

    private static Topic rom16() {
        return Topic.part("rom16", "ram")
                .text("what").heading("#pins").pins().heading("#setting").text("setting")
                .tried("Q", "A=0", "A=48", "A=240")
                .practice().heading("#use").text("use").note("wrong");
    }

    private static Topic ram16() {
        return Topic.part("ram16", "ram")
                .scene("scene", s -> {
                    double t = s.loop(4);
                    Draw.block(s, null, "ram", 76, 40, 48, 56, "A D WE CLK", "Q", 5000, 20480, 1, t > 1 && t < 1.6 ? 1 : 0, t > 1 ? 20480 : 0);
                })
                .text("what").heading("#pins").pins().heading("#how").text("how")
                .practice().heading("#use").text("use").note("wrong");
    }

    private static Topic mcu16() {
        return Topic.part("mcu16", "mcu")
                .scene("scene", s -> {
                    int a = 1000 * (1 + (int) s.loop(6));
                    Draw.block(s, null, "mcu", 76, 40, 72, 48, "IN0 IN1", "OUT0", a, 250, a + 250);
                })
                .text("what").heading("#pins").pins()
                .heading("size").table("@here | @old | @wide", "@number | 255 | 65535", "@ram | 256 | 65536", "@steps | 1920 | 8192", "@text | 256 | 16000",
                        "@calls | 16 | 64", "@speed | 2000 | 20000")
                .heading("#how").text("how")
                .practice()
                .heading("count").board("count.board", AdvancedSixteen::counter).text("count.text")
                .note("wrong");
    }

    private static Topic picture16() {
        return Topic.part("picture16", "pixels")
                .scene("scene", s -> {
                    int n = (int) s.loop(6);
                    Draw.block(s, null, "pixels", 76, 40, 56, 48, "D REG WR", "", n * 3, 8, s.loop(1) < 0.4 ? 1 : 0);
                })
                .text("what").heading("#pins").pins().heading("#how").text("how")
                .heading("registers").table("REG | @what.col", "0 | @r0", "1, 2 | @r1", "3 | @r3", "4, 5, 6 | @r4", "7 | @r7", "8, 9 | @r8",
                        "10, 11, 12 | @r10", "13 | @r13", "14 | @r14", "15 | @r15", "16, 17 | @r16", "18 | @r18", "19, 20 | @r19", "21, 22 | @r21",
                        "23, 24 | @r23", "25 | @r25")
                .heading("commands").table("15 | @what.col", "1 | @c1", "2 | @c2", "3 | @c3", "4 | @c4", "5 | @c5", "6 | @c6",
                        "7 | @c7", "8 | @c8")
                .practice()
                .heading("cartridge").text("cartridge.text")
                .note("wrong");
    }

    private static void halves(Stage s, int n) {
        s.text(n + " = " + (n >> 8) + " x 256 + " + (n & 255), 76, 11, TEXT, 0.9);
        for (int row = 0; row < 2; row++) {
            s.text(row == 0 ? "HI" : "LO", 9, 31 + 28 * row, MUTED, 0.7);
            Draw.bits(s, row == 0 ? n >> 8 : n & 255, 82, 31 + 28 * row);
        }
    }

    private static Design sum() {
        Draft d = new Draft("Wide sum", 0, Examples.SOURCE);
        Part a = d.add("dial", 1, 4).param(200).label("A"), b = d.add("dial", 1, 13).param(100).label("B");
        Part wa = d.add("merge16", 7, 3), wb = d.add("merge16", 7, 12), add = d.add("add16", 16, 6), s = d.add("probe16", 27, 7).label("S");
        d.wire(a, "Y", wa, "LO").wire(b, "Y", wb, "LO").wire(wa, "D", add, "A").wire(wb, "D", add, "B").wire(add, "S", s, "A");
        return d.design;
    }

    private static Design total() {
        Draft d = new Draft("Total", 0, Examples.SOURCE);
        Part step = d.add("const16", 1, 8).param(1000), add = d.add("add16", 7, 5), reg = d.add("reg16", 17, 5);
        Part press = d.add("button", 1, 16).label("CLK"), q = d.add("probe16", 27, 8).label("Q");
        d.wire(step, "Y", add, "B").wire(add, "S", reg, "D").wire(press, "Y", reg, "CLK").wire(reg, "Q", q, "A").wire(reg, "Q", add, "A");
        return d.design;
    }

    private static Design counter() {
        Draft d = new Draft("Wide count", 0, Examples.SOURCE);
        Part mcu = d.add("mcu16", 8, 5), q = d.add("probe16", 27, 5).label("OUT0");
        Examples.wrench(mcu, "forever\n  n = n + 100\n  output 0 = n\n  wait 5 ticks\nend\n");
        d.wire(mcu, "OUT0", q, "A");
        return d.design;
    }

    private static Design seconds() {
        Draft d = new Draft("Seconds", 0, Examples.SOURCE);
        Part clock = d.add("clock", 2, 8).param(10), count = d.add("counter16", 12, 5), q = d.add("probe16", 26, 7).label("Q");
        d.wire(clock, "CLK", count, "CLK").wire(count, "Q", q, "A");
        return d.design;
    }
}
