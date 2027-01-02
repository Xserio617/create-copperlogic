package com.cem.create_circuit.logic;

import com.cem.create_circuit.logic.wrench.Library;
import com.cem.create_circuit.logic.wrench.Wrench;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Numbers with a sign and eight bits behind the point, on the 16-bit processor only. */
final class FixedPointTest {

    private static int out(String source) {
        Wrench.Result r = Wrench.compile(source, true);
        assertTrue(r.ok(), () -> r.errorLine() + ": " + r.error() + "\n" + source);
        return run(r.code());
    }

    private static int run(byte[] code) {
        Mcu16 mcu = new Mcu16(new Mail(), new Course());
        int port = -1;
        for (int i = 0; i < 100; i++) {
            mcu.run(code, 1, 0, 0);
            if (mcu.outPort == 0) {
                port = mcu.outValue;
            }
        }
        return port;
    }

    private static int value(String expression, int w, int v) {
        return out("w = " + w + "\nv = " + v + "\noutput 0 = " + expression);
    }

    @Test
    void theFourCommands() {
        assertEquals(0x0180, value("fmul(w, v)", 0x0100, 0x0180));
        assertEquals(0xFF00, value("fmul(w, v)", 0xFF00, 0x0100));
        assertEquals(0xFFFF, value("fmul(w, v)", 0xFFFF, 1), "rounds down");
        assertEquals(0x0200, value("fdiv(w, v)", 0x0300, 0x0180));
        assertEquals(0xFF80, value("fdiv(w, v)", 0xFF00, 0x0200));
        assertEquals(0x7FFF, value("fdiv(w, v)", 5, 0));
        assertEquals(0x7FFF, value("fdiv(w, v)", 0, 0));
        assertEquals(0x8000, value("fdiv(w, v)", 0xFFFB, 0));
        assertEquals(1, value("sless(w, v)", 0xFFFF, 0));
        assertEquals(0, value("sless(w, v)", 0, 0xFFFF));
        assertEquals(0, value("sless(w, v)", 7, 7));
        assertEquals(0xFFFC, value("sshr(w, v)", 0xFFF0, 2));
        assertEquals(0x1FFF, value("sshr(w, v)", 0x7FFF, 2));
        assertEquals(0xFFFF, value("sshr(w, v)", 0x8000, 40));
    }

    @Test
    void randomNumbersMatchJava() {
        Random random = new Random(88);
        Assembler.Result mul = Assembler.assemble("in r1, 0\nin r2, 1\nfmul r1, r2\nout 0, r1\njmp 0", true);
        Assembler.Result div = Assembler.assemble("in r1, 0\nin r2, 1\nfdiv r1, r2\nout 0, r1\njmp 0", true);
        assertTrue(mul.ok() && div.ok(), () -> mul.error() + " " + div.error());
        Mcu16 m = new Mcu16(new Mail(), new Course()), d = new Mcu16(new Mail(), new Course());
        for (int i = 0; i < 20_000; i++) {
            short a = (short) random.nextInt(), b = (short) random.nextInt();
            for (int k = 0; k < 4; k++) {
                m.run(mul.code(), 1, a & 0xFFFF, b & 0xFFFF);
                d.run(div.code(), 1, a & 0xFFFF, b & 0xFFFF);
            }
            assertEquals(a * b >> 8 & 0xFFFF, m.outValue, a + " * " + b);
            if (b != 0) {
                assertEquals(a * 256 / b & 0xFFFF, d.outValue, a + " / " + b);
            }
            m.run(mul.code(), 1, 0, 0);
            d.run(div.code(), 1, 0, 0);
        }
    }

    @Test
    void theyStandInsideOtherExpressions() {
        assertEquals(0x0300, value("fmul(fmul(w, v), v + 1 - 1)", 0x0300, 0x0100));
        assertEquals(0x0500, value("w + fmul(w, v)", 0x0100, 0x0400));
        assertEquals(1, value("sless(w, v) and not sless(v, w)", 0xFF00, 3));
        assertEquals(9, out("x = 65535\nif sless(x, 0)\n  output 0 = 9\nend"));
        assertEquals(0x0200, out("define half a\n  return fmul(a, 128)\nend\noutput 0 = half(1024)"));
    }

    @Test
    void aProgramsOwnCommandComesFirst() {
        assertEquals(7, out("define fmul a, b\n  return a + b\nend\noutput 0 = fmul(3, 4)"));
    }

    @Test
    void librariesKeepTheRealOne() {
        Library l = new Library("lib", "", "define half a\n  return fmul(a, 128)\nend");
        String main = "import \"lib\"\ndefine fmul a, b\n  return 9\nend\noutput 0 = lib.half(1024) + fmul(1, 1)";
        assertEquals(0x0209, out(Library.join(main, java.util.List.of(l))));
    }

    @Test
    void wrongUseIsAnError() {
        assertFalse(Wrench.compile("fmul(1, 2)", true).ok());
        assertEquals("args:fmul|2|1", Wrench.compile("output 0 = fmul(1)", true).error());
        assertFalse(Wrench.compile("output 0 = fmul(1, 2)", false).ok());
        assertFalse(Assembler.assemble("fmul r1, r2", false).ok());
    }
}
