package com.cem.create_circuit.logic;

import com.cem.create_circuit.logic.wrench.Library;
import com.cem.create_circuit.logic.wrench.Wrench;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Compiles Wrench programs and runs them on the real processor with a terminal and a keyboard. */
final class WrenchTest {

    private static final class Machine {
        final Sim sim;

        Machine(String source) {
            Wrench.Result r = Wrench.compile(source);
            assertTrue(r.ok(), () -> r.errorLine() + ": " + r.error() + "\n" + source);
            Draft d = new Draft("wrench", 1, DesignSource.NONE);
            Part kb = d.add("keyboard", 2, 4);
            Part merge = d.add("merge8", 10, 12);
            Part mcu = d.add("mcu", 20, 6).text(Wrench.HEADER + source).data(r.code());
            mcu.param = Sim.MAX_INSTRUCTIONS;
            Part term = d.add("terminal", 36, 6);
            d.wire(kb, "K", mcu, "IN0").wire(kb, "STB", merge, "0").wire(merge, "D", mcu, "IN1")
                    .wire(mcu, "OUT2", term, "D").wire(mcu, "STB", term, "WR");
            sim = new Sim(Compiler.compile(d.design, DesignSource.NONE));
        }

        Machine ticks(int n) {
            for (int i = 0; i < n; i++) {
                sim.tick();
            }
            return this;
        }

        Sim.Cell cell(String type) {
            return sim.cells().stream().filter(c -> c.type().equals(type)).findFirst().orElseThrow();
        }

        int out(int port) {
            return cell("mcu").out(port);
        }

        List<String> text() {
            return Sim.lines(cell("terminal").memory());
        }
    }

    private static int value(String expression) {
        return new Machine("a = 7\nb = 3\nz = 0\nbig = 250\noutput 0 = " + expression).ticks(2).out(0);
    }

    private static void fails(int line, String error, String source) {
        Wrench.Result r = Wrench.compile(source);
        assertEquals(error, r.error(), source);
        assertEquals(line, r.errorLine(), source);
    }

    @Test
    void valuesFollowTheUsualRules() {
        assertEquals(13, value("a + b * 2"));
        assertEquals(20, value("(a + b) * 2"));
        assertEquals(2, value("a / b"));
        assertEquals(1, value("a mod b"));
        assertEquals(1, value("a - b - 3"));
        assertEquals(4, value("big + 10"));
        assertEquals(252, value("b - a"));
        assertEquals(255, value("a / z"));
        assertEquals(7, value("a mod z"));
        assertEquals(42 + 65, value("0x2A + 'A'"));
        assertEquals(5, value("0b101"));
    }

    @Test
    void comparisonsAgreeWithJavaForConstantsAndVariables() {
        int[] samples = {0, 1, 3, 7, 254, 255};
        StringBuilder src = new StringBuilder();
        for (int a : samples) {
            for (int b : samples) {
                for (String op : List.of("<", ">", "<=", ">=", "==", "!=")) {
                    boolean want = switch (op) {
                        case "<" -> a < b;
                        case ">" -> a > b;
                        case "<=" -> a <= b;
                        case ">=" -> a >= b;
                        case "==" -> a == b;
                        default -> a != b;
                    };
                    // every way the compiler can meet a comparison
                    for (String c : List.of("x " + op + " y", "x " + op + " " + b, a + " " + op + " y", a + " " + op + " " + b)) {
                        src.setLength(0);
                        src.append("x = ").append(a).append("\ny = ").append(b).append("\noutput 0 = ").append(c)
                                .append("\nif not ").append(c).append("\noutput 1 = 1\nelse\noutput 1 = 2\nend\n");
                        Machine m = new Machine(src.toString()).ticks(2);
                        assertEquals(want ? 1 : 0, m.out(0), a + ": " + c + " " + b);
                        assertEquals(want ? 2 : 1, m.out(1), a + ": not " + c + " " + b);
                    }
                }
            }
        }
    }

    @Test
    void randomExpressionsMatchJava() {
        Random random = new Random(42);
        for (int i = 0; i < 400; i++) {
            int[] want = new int[1];
            String e = expression(random, 3, want);
            assertEquals(want[0], value(e), e);
        }
    }

    private static String expression(Random random, int depth, int[] value) {
        if (depth == 0 || random.nextInt(5) == 0) {
            switch (random.nextInt(5)) {
                case 0 -> {
                    value[0] = 7;
                    return "a";
                }
                case 1 -> {
                    value[0] = 3;
                    return "b";
                }
                case 2 -> {
                    value[0] = 0;
                    return "z";
                }
                case 3 -> {
                    value[0] = 250;
                    return "big";
                }
                default -> {
                    value[0] = random.nextInt(256);
                    return Integer.toString(value[0]);
                }
            }
        }
        if (random.nextInt(8) == 0) {
            String a = expression(random, depth - 1, value);
            value[0] = value[0] == 0 ? 1 : 0;
            return "(not " + a + ")";
        }
        String left = expression(random, depth - 1, value);
        int a = value[0];
        String right = expression(random, depth - 1, value);
        int b = value[0];
        String[] ops = {"+", "-", "*", "/", "mod", "<", ">", "<=", ">=", "==", "!=", "and", "or"};
        String op = ops[random.nextInt(ops.length)];
        value[0] = switch (op) {
            case "+" -> a + b & 255;
            case "-" -> a - b & 255;
            case "*" -> a * b & 255;
            case "/" -> b == 0 ? 255 : a / b;
            case "mod" -> b == 0 ? a : a % b;
            case "<" -> a < b ? 1 : 0;
            case ">" -> a > b ? 1 : 0;
            case "<=" -> a <= b ? 1 : 0;
            case ">=" -> a >= b ? 1 : 0;
            case "==" -> a == b ? 1 : 0;
            case "!=" -> a != b ? 1 : 0;
            case "and" -> a != 0 && b != 0 ? 1 : 0;
            default -> a != 0 || b != 0 ? 1 : 0;
        };
        return "(" + left + " " + op + " " + right + ")";
    }

    @Test
    void choicesAndLoops() {
        String grade = """
                IF x < 10 THEN      # words may be big or small
                  output 0 = 1
                else if x < 20
                  output 0 = 2
                else
                  output 0 = 3
                end
                """;
        assertEquals(1, new Machine("x = 5\n" + grade).ticks(2).out(0));
        assertEquals(2, new Machine("x = 15\n" + grade).ticks(2).out(0));
        assertEquals(3, new Machine("X = 25\n" + grade).ticks(2).out(0));

        assertEquals(12, new Machine("""
                n = 0
                repeat 3 times
                  repeat 4
                    n = n + 1
                  end
                end
                repeat 0 times
                  n = 99
                end
                output 0 = n
                """).ticks(2).out(0));
        assertEquals(55, new Machine("""
                i = 1
                sum = 0
                while i <= 10
                  sum = sum + i
                  i = i + 1
                end
                output 0 = sum
                stop
                output 0 = 1
                """).ticks(2).out(0));
    }

    @Test
    void waitingTakesTheTimeItSays() {
        String count = "forever\n n = n + 1\n output 0 = n\n wait %s\nend";
        assertEquals(10, new Machine(count.formatted("1 tick")).ticks(10).out(0));
        assertEquals(10, new Machine(count.formatted("")).ticks(10).out(0));
        assertEquals(3, new Machine(count.formatted("1 second")).ticks(41).out(0));
        // longer than one wait instruction, and a time worked out by the program
        assertEquals(1, new Machine(count.formatted("20 seconds")).ticks(400).out(0));
        assertEquals(2, new Machine(count.formatted("20 seconds")).ticks(401).out(0));
        assertEquals(1, new Machine("t = 5\n" + count.formatted("t ticks")).ticks(5).out(0));
        assertEquals(2, new Machine("t = 5\n" + count.formatted("t ticks")).ticks(6).out(0));
        assertEquals(1, new Machine("wait 0 ticks\noutput 0 = 1").ticks(1).out(0));
    }

    @Test
    void printsTextNumbersAndLetters() {
        List<String> text = new Machine("""
                a = 0
                print "a; b # 'c'", line
                print a, " ", 7, " ", 10, " ", 99, " ", 100, " ", 105, " ", 255, line
                print letter 'O', letter a + 75, "", "!"
                """).ticks(3).text();
        assertEquals("a; b # 'c'", text.get(0));
        assertEquals("0 7 10 99 100 105 255", text.get(1));
        assertEquals("OK!", text.get(2));
    }

    @Test
    void definedCommandsCallEachOther() {
        Machine m = new Machine("""
                twice
                output 0 = n
                define twice
                  add
                  add
                end
                define add
                  n = n + 5
                end
                """).ticks(2);
        assertEquals(10, m.out(0));
    }

    @Test
    void aKeyIsSeenOnce() {
        Machine m = new Machine("""
                forever
                  k = key
                  if k > 0
                    print letter k
                    n = n + 1
                    output 0 = n
                  end
                  wait 1 tick
                end
                """);
        for (char c : "wrench".toCharArray()) {
            m.sim.type(c);
        }
        m.ticks(30);
        assertEquals("wrench", m.text().get(0));
        assertEquals(6, m.out(0));
    }

    @Test
    void powerIsReadAndSwitched() {
        Machine m = new Machine("output 0 = battery\noutput 1 = volts - watts\nif battery < 30\npower on\nelse\npower off\nend");
        m.sim.setPowerTelemetry(48, 20, 8);
        m.ticks(2);
        assertEquals(20, m.out(0));
        assertEquals(40, m.out(1));
        assertEquals(1, m.sim.consumePowerAction());
    }

    @Test
    void listsHoldValuesAndStayInTheirPlace() {
        Machine m = new Machine("""
                list a 5
                list b 3
                n = 77
                for i = 0 to 9       # 5 to 9 are outside and must do nothing
                  a[i] = i * 2 + 1
                end
                b[2] = a[4]
                a[a[0]] = 40
                output 0 = a[1] + b[2] + b[0]
                output 1 = n + a[i]
                """).ticks(3);
        assertEquals(49, m.out(0));
        assertEquals(77, m.out(1));
    }

    @Test
    void tablesAreReadFromTheProgram() {
        String table = "table t = 10, 20, 0x1E,\n  \"AB\", 2 * 3\ni = %s\noutput 0 = t[i]\noutput 1 = t[1]";
        int[] want = {10, 20, 30, 65, 66, 6, 0};
        for (int i = 0; i < want.length; i++) {
            Machine m = new Machine(table.formatted(i)).ticks(2);
            assertEquals(want[i], m.out(0), "place " + i);
            assertEquals(20, m.out(1));
        }
        assertEquals("OK", new Machine("table t = 1, 2, 3\nif t[2] == 3\nprint \"OK\"\nend").ticks(2).text().get(0));
    }

    @Test
    void countingStopsAtTheLastValue() {
        String count = "%s\n n = n + 1\n s = s + i\nend\noutput 0 = n\noutput 1 = s";
        Object[][] cases = {
                {"for i = 1 to 10", 10, 55}, {"for i = 10 down to 1", 10, 55}, {"for i = 3 to 3", 1, 3},
                {"for i = 4 to 3", 0, 0}, {"for i = 3 down to 4", 0, 0}, {"for i = 0 to 10 step 5", 3, 15},
                {"for i = 1 to 10 step 4", 3, 15}, {"for i = 250 to 255", 6, 1515 & 255}, {"for i = 3 down to 0", 4, 6},
                {"for i = 250 to 255 step 4", 2, 504 & 255}, {"a = 2\nb = 6\nfor i = a to b step a", 3, 12},
                {"a = 255\nfor i = 254 to a", 2, 509 & 255}, {"a = 0\nfor i = 2 down to a", 3, 3}};
        for (Object[] c : cases) {
            Machine m = new Machine(count.formatted(c[0])).ticks(5);
            assertEquals(c[1], m.out(0), c[0].toString());
            assertEquals(c[2], m.out(1), c[0].toString());
        }
    }

    @Test
    void breakLeavesTheInnermostLoop() {
        Machine m = new Machine("""
                for i = 1 to 3
                  forever
                    n = n + 1
                    if n mod 4 == 0
                      break
                    end
                  end
                end
                repeat 9 times
                  k = k + 1
                  while k == 5
                    break
                  end
                  if k == 6
                    break
                  end
                end
                output 0 = n
                output 1 = k
                """).ticks(3);
        assertEquals(12, m.out(0));
        assertEquals(6, m.out(1));
    }

    @Test
    void commandsTakeAndReturnValues() {
        Machine m = new Machine("""
                x = 100
                beep 3, 5
                beep(1, 2)
                beep (1 + 1) * 2, x - 99
                output 0 = n
                output 1 = add(1, add(2, add(3, 4))) + 2 * add(x, most(7, 9)) - x
                define beep x, y
                  n = n + x * y
                  x = 0
                end
                define add(a, b)
                  return a + b
                end
                define most a, b
                  if a > b
                    return a
                  end
                  return b
                end
                """).ticks(3);
        assertEquals(21, m.out(0));
        assertEquals(10 + 218 - 100, m.out(1));
        // a command that ends without a value gives 0
        assertEquals(5, new Machine("output 0 = f(1) + f(0)\ndefine f a\nif a\nreturn 5\nend\nend").ticks(2).out(0));
        assertEquals(1, new Machine("go\noutput 0 = n\ndefine go\nn = 1\nreturn\nn = 2\nend").ticks(2).out(0));
    }

    /** Runs the program and puts {@code r}, a big number, together again. */
    private static int big(String program) {
        Machine m = new Machine(program + "\noutput 0 = r / 256\noutput 1 = r").ticks(20);
        return m.out(0) << 8 | m.out(1);
    }

    private static int bigValue(String expression) {
        return big("big r, w, m, o\na = 7\nz = 0\nw = 1000\nm = 65535\no = 256\nr = " + expression);
    }

    @Test
    void bigNumbersFollowTheUsualRules() {
        assertEquals(1007, bigValue("w + a"));
        assertEquals(993, bigValue("w - a"));
        assertEquals(7000, bigValue("a * w"));
        assertEquals(142, bigValue("w / a"));
        assertEquals(6, bigValue("w mod a"));
        assertEquals(9, bigValue("m + 10"));
        assertEquals(65535, bigValue("z - 1"));
        assertEquals(65535, bigValue("w / z"));
        assertEquals(1000, bigValue("w mod z"));
        assertEquals(1, bigValue("m / 40000"));
        assertEquals(25535, bigValue("m mod 40000"));
        assertEquals(40000, bigValue("40000"));
        assertEquals(0x1234, bigValue("0x1234"));
        assertEquals(1750, bigValue("a * 250"), "small numbers do not overflow on the way to a big one");
        assertEquals(1, bigValue("w > a and not (w < 256)"));
        assertEquals(65535, big("big r\nr = 65535"));
        assertEquals(500, big("big r = 499\nr = r + 1"));
    }

    @Test
    void randomBigExpressionsMatchJava() {
        Random random = new Random(16);
        for (int i = 0; i < 600; i++) {
            int[] want = new int[1];
            String e = bigExpression(random, 4, want);
            assertEquals(want[0], bigValue(e), e);
        }
    }

    private static String bigExpression(Random random, int depth, int[] value) {
        if (depth == 0 || random.nextInt(6) == 0) {
            String[] names = {"a", "z", "w", "m", "o"};
            int[] values = {7, 0, 1000, 65535, 256};
            int n = random.nextInt(7);
            value[0] = n < 5 ? values[n] : random.nextInt(n == 5 ? 256 : 65536);
            return n < 5 ? names[n] : Integer.toString(value[0]);
        }
        String left = bigExpression(random, depth - 1, value);
        int a = value[0];
        String right = bigExpression(random, depth - 1, value);
        int b = value[0];
        String[] ops = {"+", "-", "*", "/", "mod"};
        String op = ops[random.nextInt(ops.length)];
        value[0] = switch (op) {
            case "+" -> a + b & 65535;
            case "-" -> a - b & 65535;
            case "*" -> a * b & 65535;
            case "/" -> b == 0 ? 65535 : a / b;
            default -> b == 0 ? a : a % b;
        };
        return "(" + left + " " + op + " " + right + ")";
    }

    @Test
    void bigComparisonsAgreeWithJava() {
        int[] samples = {0, 1, 255, 256, 257, 511, 512, 65280, 65535};
        for (int a : samples) {
            for (int b : samples) {
                for (String op : List.of("<", ">", "<=", ">=", "==", "!=")) {
                    boolean want = switch (op) {
                        case "<" -> a < b;
                        case ">" -> a > b;
                        case "<=" -> a <= b;
                        case ">=" -> a >= b;
                        case "==" -> a == b;
                        default -> a != b;
                    };
                    for (String c : List.of("x " + op + " y", "x " + op + " " + b, a + " " + op + " y")) {
                        Machine m = new Machine("big x, y\nx = " + a + "\ny = " + b + "\noutput 0 = " + c
                                + "\nif not " + c + "\noutput 1 = 1\nelse\noutput 1 = 2\nend").ticks(2);
                        assertEquals(want ? 1 : 0, m.out(0), a + ": " + c + " " + b);
                        assertEquals(want ? 2 : 1, m.out(1), a + ": not " + c + " " + b);
                    }
                }
            }
        }
        assertEquals(1, new Machine("big x\nx = 256\nif x\noutput 0 = 1\nend").ticks(2).out(0));
        assertEquals(0, new Machine("big x\nif x\noutput 0 = 1\nend").ticks(2).out(0));
    }

    @Test
    void bigNumbersArePrinted() {
        for (int n : new int[]{0, 7, 10, 99, 100, 255, 256, 1000, 1005, 9999, 10000, 40302, 65535}) {
            assertEquals(n + "!", new Machine("big n\nn = " + n + "\nprint n, \"!\"").ticks(20).text().getFirst());
        }
        assertEquals("300 5", new Machine("a = 5\nprint 300, \" \", a").ticks(20).text().getFirst());
    }

    @Test
    void bigNumbersCount() {
        assertEquals(300, big("big r\nrepeat 300 times\nr = r + 1\nend"));
        assertEquals(700, big("big r, n = 700\nrepeat n times\nr = r + 1\nend"));
        assertEquals(45150, big("big r, i\nfor i = 1 to 300\nr = r + i\nend"));
        assertEquals(1500, big("big r, i\nfor i = 500 down to 0 step 100\nr = r + i\nend"));
        assertEquals(65535, big("big r, i\nfor i = 65533 to 65535\nr = i\nend"), "stops at the end instead of starting over");
        assertEquals(256, big("big r, n = 300\nfor i = 0 to n\nr = r + 1\nend"), "a small name ends at 255");
        Machine m = new Machine("output 0 = 1\nwait 300 ticks\noutput 0 = 2");
        assertEquals(1, m.ticks(290).out(0));
        assertEquals(2, m.ticks(20).out(0));
    }

    @Test
    void commandsTakeAndReturnBigNumbers() {
        assertEquals(1300, big("big r\nr = add(1000, 300)\ndefine add big a, big b\nreturn a + b\nend"));
        assertEquals(1006, big("big r\nr = add(1000, 6)\ndefine add big a, b\nreturn a + b\nend"));
        assertEquals(1111, big("big r\nr = 1 + twice(5) + 100 + twice(500)\ndefine twice big a\nreturn a * 2\nend"));
        assertEquals(6000, big("big r\nr = six(1000, 1000, 1000, 1000, 1000, 500 * 2)\n"
                + "define six big a, big b, big c, big d, big e, big f\nreturn a + b + c + d + e + f\nend"));
        assertEquals(4000, big("big r\nr = twice(twice(1000))\ndefine twice big a\nreturn a * 2\nend"));
        assertEquals(0, big("big r\nr = f(0)\ndefine f a\nif a\nreturn 1000\nend\nend"));
        assertEquals(7, new Machine("big n = 1000\noutput 0 = 2 + f(3)\ndefine f a\nreturn n / 200\nend").ticks(9).out(0));
    }

    @Test
    void bigAndSmallMixInOneLine() {
        String start = "big w = 1000\na = 7\nlist t 9\nt[3] = 40\noutput 0 = ";
        assertEquals(8, new Machine(start + "a + (w * a > 6999)").ticks(9).out(0));
        assertEquals(47, new Machine(start + "a + t[w * 3 / 1000]").ticks(9).out(0));
        assertEquals(54, new Machine(start + "a + (a + t[w / (300 + 33)])").ticks(9).out(0));
        assertEquals(11, new Machine(start + "a + (a - (a - (a - (a - (w mod 996)))))").ticks(9).out(0));
        assertEquals(12, new Machine(start + "a + f(w * 5)\ndefine f big x\nreturn x / w\nend").ticks(9).out(0));
        // the last command changes nothing the first ones hold
        assertEquals(7 * 256 + 232 & 255, new Machine(start + "a * 256 + f(w)\ndefine f big x\nx = x * x / x\nreturn w\nend").ticks(9).out(0));
    }

    @Test
    void smallPlacesTakeTheLowHalf() {
        assertEquals(1000 % 256, new Machine("big n = 1000\nx = n\noutput 0 = x").ticks(2).out(0));
        assertEquals(100, new Machine("big n = 1000\nx = n / 10\noutput 0 = x").ticks(2).out(0));
        assertEquals(9, new Machine("big n = 2\nlist a 4\na[n] = 9\noutput 0 = a[n]").ticks(2).out(0));
        assertEquals(0, new Machine("big n = 258\nlist a 4\na[2] = 9\na[n] = 5\noutput 0 = a[n]\noutput 1 = a[2]").ticks(2).out(0));
        assertEquals(9, new Machine("big n = 258\nlist a 4\na[2] = 9\na[n] = 5\noutput 1 = a[2]").ticks(2).out(1));
    }

    private static final Library BOX = new Library("box", "", """
            # Counts and draws
            list seen 4
            table sign = "<>"
            table never = "0123456789"
            big total = 1000
            speed = 3
            n = 5
            seen[1] = 7
            define add x
              total = total + x * speed
              return total
            end
            define open
              print letter sign[0]
            end
            define both x
              n = n + 1
              open
              return add(x) + n
            end
            define unused
              list_of = 9
              print "THIS TEXT IS NOT THERE"
            end
            define get
              return seen[1]
            end""");

    private static String with(String program, Library... libraries) {
        return Library.join(program, List.of(libraries));
    }

    @Test
    void importedCommandsWork() {
        String p = "import \"box\"\nn = 1\nbig r = box.add(100)\noutput 0 = r / 256\noutput 1 = r";
        Machine m = new Machine(with(p, BOX)).ticks(9);
        assertEquals(1300, m.out(0) << 8 | m.out(1), "1000 + 100 * 3");
        assertEquals(7, new Machine(with("import \"box\"\noutput 0 = box.get()", BOX)).ticks(9).out(0));
        m = new Machine(with("import \"box\" as b\nn = 1\nbig r\nr = b.both(1)\nb.open\noutput 0 = n\noutput 1 = r mod 256", BOX)).ticks(9);
        assertEquals(1, m.out(0), "the n of the library is another one");
        assertEquals((1003 + 6) % 256, m.out(1));
        assertEquals("<<", m.text().getFirst());
    }

    @Test
    void onlyWhatIsUsedIsAdded() {
        Wrench.Result r = Wrench.compile(with("import \"box\"\nbox.open", BOX));
        assertTrue(r.ok(), r.error());
        assertFalse(r.asm().contains("THIS TEXT"));
        assertEquals("[]", r.memory().toString());
        Wrench.Result none = Wrench.compile(with("import \"box\"\noutput 0 = 1", BOX));
        assertArrayEquals(Wrench.compile("output 0 = 1").code(), none.code());
        r = Wrench.compile(with("import \"box\"\nx = box.get()", BOX));
        assertEquals(List.of("x", "box.seen"), r.memory().stream().map(Wrench.Slot::name).sorted(java.util.Comparator.reverseOrder()).toList());
    }

    @Test
    void namesOfLibrariesNeverMeet() {
        Library a = new Library("a_b", "", "c = 1\ndefine get\nreturn c\nend");
        Library b = new Library("a", "", "b_c = 2\ndefine get\nreturn b_c\nend\ndefine b_get\nreturn 9\nend");
        Library c = new Library("xserio/a", "1.2", "b_c = 3\ndefine get\nreturn b_c\nend");
        Machine m = new Machine(with("import \"a_b\"\nimport \"a\"\nimport \"xserio/a\" 1.2 as other\na_b_c = 7\na_b = 8\n"
                + "output 0 = a_b.get() + a.get() * 10 + other.get() * 40\noutput 1 = a_b_c * 10 + a_b", a, b, c)).ticks(9);
        assertEquals(1 + 20 + 120, m.out(0));
        assertEquals(78, m.out(1));
    }

    @Test
    void librariesAreKeptBehindTheProgram() {
        Library two = new Library("xserio/two", "1.2", "define f\nend\n");
        Library empty = new Library("empty", "", "");
        String text = with("a = 1\n", BOX, empty, two);
        assertEquals("a = 1\n", Library.main(text));
        assertEquals(List.of(BOX, empty, two), Library.in(text));
        assertEquals(List.of(), Library.in("a = 1"));
        assertEquals("Counts and draws", BOX.about());
        assertTrue(Library.compare("1.9", "1.10") < 0);
        assertEquals(0, Library.compare("1", "1.0.0"));
        assertEquals("[Import[name=xserio/two, version=1.2, as=two, line=2], Import[name=box, version=, as=b, line=4]]",
                Library.imports("a = 1\nimport \"Xserio/two\" 1.2 # new\nimport \"\nimport \"box\" as b").toString());
    }

    @Test
    void mistakesWithLibraries() {
        fails(2, "library:box", "a = 1\nimport \"box\"");
        fails(1, "library:box 1.2", with("import \"box\" 1.2", BOX));
        fails(1, "library_word:Bad name".toLowerCase(java.util.Locale.ROOT), "import \"Bad name\"");
        fails(1, "library_word:../../x", "import \"../../x\"");
        fails(1, "version:1.2.3.4", "import \"box\" 1.2.3.4");
        fails(1, "quote:", "import \"box");
        fails(2, "used:box", with("import \"box\"\nimport \"box\"", BOX));
        fails(2, "outside:import", with("forever\nimport \"box\"\nend", BOX));
        fails(2, "word_hint:box.opn|box.open", with("import \"box\"\nbox.opn", BOX));
        fails(2, "library_name:box.speed", with("import \"box\"\nbox.speed = 4", BOX));
        fails(1, "no_import:box", "box.open");
        fails(1, "dot:a.b", "define a.b\nend");
        fails(2, "args:box.add|1|0", with("import \"box\"\nbox.add", BOX));
        fails(2, "library_bad:l|3", with("a = 1\nimport \"l\"", new Library("l", "", "define f\nend\nx = = 1")));
        fails(2, "library_bad:l|1", with("a = 1\nimport \"l\"", new Library("l", "", "print 5")));
        String much = "define f\n" + "print 1, 2, 3, 4, 5, 6, 7, 8, 9\n".repeat(200) + "end";
        assertEquals(2, Wrench.compile(with("a = 1\nimport \"l\"\nl.f", new Library("l", "", "list a 200\nlist b 200\ndefine f\na[0] = b[0]\nend"))).errorLine());
        assertTrue(Wrench.compile(with("a = 1\nimport \"l\"\nl.f", new Library("l", "", much))).error().startsWith("big:"));
        assertNull(Library.check(BOX.source()).error());
        assertEquals("library_line:", Library.check("define f\nend\nforever\nend").error());
        assertEquals(3, Library.check("define f\nend\nforever\nend").errorLine());
        assertEquals("library_empty:", Library.check("").error());
        assertEquals("library_import:", Library.check("import \"box\"\ndefine f\nend").error());
        assertEquals("library_import:", Library.check(with("define f\nend", BOX)).error());
    }

    @Test
    void importIsStillFreeAsAName() {
        assertEquals(6, new Machine("import = 5\noutput 0 = import + 1").ticks(2).out(0));
        assertEquals(5, new Machine("import\noutput 0 = n\ndefine import\nn = 5\nend").ticks(2).out(0));
    }

    @Test
    void theTracerStepsOverLibraries() {
        Tracer t = new Tracer(Wrench.compile(with("import \"box\"\nx = box.get()\ny = 1", BOX)));
        assertEquals(2, t.line());
        t.next();
        assertEquals(3, t.line());
    }

    @Test
    void bigIsStillFreeAsAName() {
        assertEquals(6, new Machine("big = 5\noutput 0 = big + 1").ticks(2).out(0));
        assertEquals(3, new Machine("big 3\noutput 0 = n\ndefine big a\nn = n + a\nend").ticks(2).out(0));
        assertEquals(5, new Machine("output 0 = f(5)\ndefine f big\nreturn big\nend").ticks(2).out(0));
    }

    @Test
    void mistakesWithBigNumbers() {
        fails(1, "range:65536", "big a = 65536");
        fails(2, "range:300", "big a\nb = 300");
        fails(1, "range:300", "list a 300");
        fails(1, "range:300", "table t = 300");
        fails(1, "range:300", "for i = 1 to 300\nend");
        fails(2, "outside:big", "forever\nbig a\nend");
        fails(2, "used:a", "big a\nbig a");
        fails(2, "used:a", "list a 4\nbig a");
        fails(1, "both:a", "big a\ndefine a\nend");
        fails(1, "unexpected:3", "big a 3");
    }

    @Test
    void bigNamesAreShownWhole() {
        List<Wrench.Slot> memory = Wrench.compile("big a, b\nc = 1").memory();
        assertEquals(List.of("a", "b", "c"), memory.stream().map(Wrench.Slot::name).toList());
        Tracer t = new Tracer(Wrench.compile("big a = 1000\nb = 7"));
        t.next();
        t.next();
        assertEquals(1000, t.value(Wrench.compile("big a = 1000\nb = 7").memory().get(0), 0));
        assertEquals(List.of(true, true, false), memory.stream().map(Wrench.Slot::big).toList());
    }

    @Test
    void newWordsAreStillFreeAsNames() {
        assertEquals(15, new Machine("list = 1\ntable = 2\nfor = 3\nbreak = 4\nreturn = 5\noutput 0 = list+table+for+break+return")
                .ticks(2).out(0));
        assertEquals(6, new Machine("to = 3\nstep = 1\nfor i = to down to step step step\nn = n + i\nend\noutput 0 = n").ticks(2).out(0));
        assertEquals(8, new Machine("break\nlist\noutput 0 = n\ndefine break\nn = n + 3\nend\ndefine list\nn = n + 5\nend").ticks(2).out(0));
    }

    @Test
    void mistakesWithTheNewWords() {
        fails(1, "list_hint:snke|snake", "snke[0] = 1\nlist snake 4");
        fails(1, "list:q", "a = q[1]");
        fails(2, "index:a|3", "list a 4\na[4] = 1");
        fails(2, "index:t|1", "table t = 1, 2\nb = t[2]");
        fails(2, "brackets:a", "list a 4\na = 1");
        fails(2, "brackets:a", "list a 4\nb = a");
        fails(2, "fixed:t", "table t = 1\nt[0] = 1");
        fails(2, "fixed:t", "table t = 1\nt = 1");
        fails(2, "used:a", "list a 4\nlist a 4");
        fails(2, "used:a", "list a 4\ndefine f a\nend");
        fails(1, "list_size:a", "list a 0");
        fails(2, "list_size:a", "n = 4\nlist a n");
        fails(2, "constant:", "n = 4\ntable t = n");
        fails(2, "outside:list", "forever\nlist a 4\nend");
        fails(2, "memory:300|256", "list a 200\nlist b 100");
        fails(1, "step:", "for i = 1 to 5 step 0\nend");
        fails(1, "expected:to", "for i = 1\nend");
        fails(1, "no_end:for", "for i = 1 to 5");
        fails(1, "break_outside:", "break");
        fails(1, "return_outside:", "return 5");
        fails(1, "args:f|1|2", "f 1, 2\ndefine f a\nend");
        fails(1, "no_value:f", "a = f()\ndefine f\nend");
        fails(1, "parens:f", "a = f\ndefine f\nreturn 1\nend");
        fails(1, "recursion:f", "define f a\nreturn f(a - 1)\nend");
        fails(1, "twice:a", "define f a, a\nend");
        fails(1, "text:300|256", "table t = " + "1, ".repeat(299) + "1");
    }

    @Test
    void theTracerFollowsTheLines() {
        Tracer t = new Tracer(Wrench.compile("""
                list a 3
                n = 5
                for i = 0 to 1
                  a[i] = twice(n)
                  wait 1 second
                end
                k = key
                print "DONE ", k, line
                define twice x
                  return x * 2
                end
                """));
        List<Integer> lines = new java.util.ArrayList<>();
        t.press('A');
        while (!t.halted() && lines.size() < 40) {
            lines.add(t.line());
            t.next();
        }
        assertEquals("[2, 3, 4, 10, 4, 5, 3, 4, 10, 4, 5, 3, 7, 8]", lines.toString());
        assertEquals(40, t.ticks());
        assertEquals("DONE 65", t.text().get(0));
        Wrench.Slot a = Wrench.compile("n = 1\nlist a 3").memory().get(1);
        assertEquals("Slot[name=a, address=1, size=3, big=false]", a.toString());
        t.reset();
        for (int i = 0; i < 45; i++) {
            t.tick(100);
        }
        assertEquals("DONE 0", t.text().get(0));
    }

    @Test
    void mistakesNameTheLineAndTheReason() {
        fails(2, "name_hint:levl|level", "level = 1\noutput 0 = levl");
        fails(1, "name:xyzzy", "output 0 = xyzzy");
        fails(1, "word_hint:prnt|print", "prnt \"hi\"");
        fails(3, "word_hint:flsh|flash", "define flash\nend\nflsh");
        fails(2, "no_end:if", "a = 1\nif a > 0\noutput 0 = 1");
        fails(2, "no_end:else", "a = 1\nif a > 0\nelse\noutput 0 = 1");
        fails(1, "extra_end:", "end");
        fails(1, "extra_else:", "else");
        fails(1, "range:300", "a = 300");
        fails(1, "range:99999999999", "a = 99999999999");
        fails(1, "number:12ab", "a = 12ab");
        fails(1, "negative:", "a = -5");
        fails(1, "unfinished:", "a =");
        fails(1, "unexpected:3", "a = 2 3");
        fails(1, "expected:)", "a = (2 + 3");
        fails(1, "port:2", "output 3 = 1");
        fails(1, "port:1", "a = input 2");
        fails(1, "wait_unit:", "wait 5");
        fails(1, "quote:", "print \"hi");
        fails(1, "char:$", "a = $");
        fails(1, "text_value:", "a = \"hi\"");
        fails(1, "reserved:key", "key = 3");
        fails(1, "reserved:line", "define line\nend");
        fails(2, "define_inside:", "forever\ndefine a\nend\nend");
        fails(3, "twice:a", "define a\nend\ndefine a\nend");
        fails(3, "both:a", "define a\nend\na = 1");
        fails(1, "recursion:a", "define a\nb\nend\ndefine b\na\nend");
        fails(1, "depth:", "x = 1\n".strip() + " + (x+(x+(x+(x+(x+(x+(x+x)))))))");
    }

    @Test
    void limitsAreReportedInsteadOfCrashing() {
        fails(1, "big:2401|1920", "a = 1\n".repeat(1200));
        fails(3, "text:303|256", ("print \"" + "x".repeat(99) + "%s\"\n").repeat(3).formatted("1", "2", "3"));
        StringBuilder many = new StringBuilder();
        for (int i = 0; i < 257; i++) {
            many.append('v').append(i).append(" = 1\n");
        }
        fails(257, "variables:256", many.toString());
        StringBuilder chain = new StringBuilder("d0\n");
        for (int i = 0; i < 20; i++) {
            chain.append("define d").append(i).append('\n').append(i < 19 ? "d" + (i + 1) : "stop").append("\nend\n");
        }
        assertTrue(Wrench.compile(chain.toString()).error().startsWith("calls:"));
        assertEquals("nested:", Wrench.compile("forever\n".repeat(5000)).error());
        assertEquals("depth:", Wrench.compile("a = " + "(".repeat(5000)).error());
    }

    @Test
    void anyTextGivesAResult() {
        String[] words = {"if", "else", "end", "forever", "repeat", "define", "a", "b", "=", "3", "+", "(", ")", "\n", "\n", "\"",
                "print", "output", "0", "wait", "ticks", ",", "key", "not", "<", "'", "$", "line", "and", "power", "on", "#",
                "big", "300", "import", "\"lib\"", "lib.x", "list", "table", "for", "to", "down", "step", "break", "return", "[", "]", "a", "b"};
        Random random = new Random(7);
        for (int i = 0; i < 20_000; i++) {
            StringBuilder s = new StringBuilder();
            for (int k = random.nextInt(25); k >= 0; k--) {
                s.append(words[random.nextInt(words.length)]).append(' ');
            }
            Wrench.compile(s.toString());
        }
    }

    @Test
    void tankProgramSwitchesAtItsLimits() {
        Sim s = new Sim(Compiler.compile(Examples.get("tank_program"), Examples.SOURCE));
        Sim.Cell sensor = s.cells().stream().filter(c -> c.type().equals("sensor")).findFirst().orElseThrow();
        Sim.Cell pump = s.cells().stream().filter(c -> c.type().equals("rs_out")).findFirst().orElseThrow();
        int[] level = {10, 50, 91, 50, 19};
        int[] want = {1, 1, 0, 0, 1};
        for (int i = 0; i < level.length; i++) {
            sensor.drive(0, level[i]);
            for (int k = 0; k < 25; k++) {
                s.tick();
            }
            assertEquals(want[i], pump.in(0), "at " + level[i]);
        }
    }

    @Test
    void reactionGameCountsTheTicks() {
        Sim s = new Sim(Compiler.compile(Examples.get("reaction_game"), Examples.SOURCE));
        Sim.Cell screen = s.cells().stream().filter(c -> c.type().equals("terminal")).findFirst().orElseThrow();
        for (int i = 0; i < 120 && !String.join("|", Sim.lines(screen.memory())).contains("GO!"); i++) {
            s.tick();
        }
        for (int i = 0; i < 8; i++) {
            s.tick();
        }
        s.type('x');
        for (int i = 0; i < 5; i++) {
            s.tick();
        }
        String text = String.join("|", Sim.lines(screen.memory()));
        assertTrue(text.matches(".*GO!\\|TICKS: (8|9|10)\\|.*"), text);
    }

    @Test
    void passwordDoorOpensForTheRightWordOnly() {
        Sim s = new Sim(Compiler.compile(Examples.get("password_door"), Examples.SOURCE));
        Sim.Cell screen = s.cells().stream().filter(c -> c.type().equals("terminal")).findFirst().orElseThrow();
        Sim.Cell door = s.cells().stream().filter(c -> c.type().equals("rs_out")).findFirst().orElseThrow();
        s.tick(); // the program asks first
        s.tick();
        for (String word : List.of("BRASH", "brass", "wrong", "BRASS")) {
            word.chars().forEach(c -> s.type((char) c));
            int open = 0;
            for (int i = 0; i < 100; i++) {
                s.tick();
                open += door.in(0);
            }
            assertEquals(word.equalsIgnoreCase("brass") ? 60 : 0, open, word + " " + Sim.lines(screen.memory()));
        }
    }

    /** A game of Pong: a player who follows the ball gets it back, one who sleeps loses. */
    @Test
    void pongCanBePlayed() {
        for (boolean awake : new boolean[]{false, true}) {
            Sim s = new Sim(Compiler.compile(Examples.get("pong"), Examples.SOURCE));
            Sim.Cell screen = s.cells().stream().filter(c -> c.type().equals("pixels")).findFirst().orElseThrow();
            for (int i = 0; i < 20; i++) {
                s.tick();
            }
            String field = picture(screen.memory());
            assertEquals(64 + 20 + 20 + 12 * 2, field.chars().filter(c -> c == '#').count(), field);
            s.type(' ');
            int returned = 0, last = 0, before = 0, ticks = 0;
            StringBuilder ball = new StringBuilder();
            while (ticks++ < 4000 && score(screen.memory(), 41) < 5 && score(screen.memory(), 20) < 5) {
                s.tick();
                int at = ball(screen.memory()), paddle = paddle(screen.memory());
                int x = at & 255, y = at >> 8;
                if (at > 0) {
                    if (x > last && last <= 6 && x - last < 5 && last > 0) {
                        returned++;
                    }
                    last = x;
                }
                int want = !awake || at == 0 ? ' ' : y < paddle + 4 ? 'w' : y > paddle + 5 ? 's' : ' ';
                if (want != before && ticks % 2 == 0) {
                    s.type(want);
                    before = want;
                }
            }
            assertTrue(awake ? returned > 5 && score(screen.memory(), 20) > 0 : returned == 0 && score(screen.memory(), 41) == 5, picture(screen.memory()));
            assertTrue(!s.overloaded(), "too much work for one tick");
        }
    }

    private static boolean lit(byte[] m, int x, int y) {
        int i = y * Sim.PIXELS + x;
        return (m[i >> 3] >> (i & 7) & 1) != 0;
    }

    private static String picture(byte[] m) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < Sim.PIXELS * Sim.PIXELS; i++) {
            b.append(lit(m, i % Sim.PIXELS, i / Sim.PIXELS) ? '#' : '.').append(i % Sim.PIXELS == Sim.PIXELS - 1 ? "\n" : "");
        }
        return b.toString();
    }

    /** Upper left corner of the ball between the paddles as x + 256 y, or 0. */
    private static int ball(byte[] m) {
        for (int i = 9 * Sim.PIXELS; i < Sim.PIXELS * Sim.PIXELS; i++) {
            int x = i % Sim.PIXELS;
            if (x > 3 && x < 60 && lit(m, x, i / Sim.PIXELS)) {
                return x + 256 * (i / Sim.PIXELS);
            }
        }
        return 0;
    }

    private static int paddle(byte[] m) {
        int y = 9;
        while (y < 54 && !(lit(m, 2, y) && lit(m, 2, y + 9))) {
            y++;
        }
        return y;
    }

    /** The digit at this place, told apart by its rows; -1 while it is being drawn. */
    private static int score(byte[] m, int x) {
        int v = 0;
        for (int y = 1; y < 6; y++) {
            for (int i = 0; i < 3; i++) {
                v = v * 2 + (lit(m, x + i, y) ? 1 : 0);
            }
        }
        return List.of(0b111101101101111, 0b010010010010010, 0b111001111100111, 0b111001111001111, 0b101101111001001, 0b111100111001111).indexOf(v);
    }

    /** Every error the compiler can name needs a sentence, or the player sees a raw key. */
    @Test
    void everyErrorHasASentence() throws IOException {
        String en = Files.readString(Path.of("src/main/resources/assets/create_circuit/lang/en_us.json"));
        Set<String> keys = new TreeSet<>();
        for (String f : List.of("Parser", "CodeGen", "Linker", "Library")) {
            String src = Files.readString(Path.of("src/main/java/com/cem/create_circuit/logic/wrench/" + f + ".java"));
            Matcher m = Pattern.compile("\"([a-z][a-z_]*):\"").matcher(src);
            while (m.find()) {
                keys.add(m.group(1));
            }
        }
        keys.addAll(List.of("word", "word_hint", "name", "name_hint", "list", "list_hint"));
        assertTrue(keys.size() > 25, keys.toString());
        keys.removeIf(k -> en.contains("\"wrench.create_circuit." + k + "\""));
        assertEquals("[]", keys.toString());
    }

    @Test
    void shownAssemblyIsTheWholeProgram() {
        Wrench.Result r = Wrench.compile("forever\n  output 0 = input 0 + 1  # next\n  print \"hi\"\nend");
        assertArrayEquals(r.code(), Assembler.assemble(r.asm()).code());
        assertTrue(r.asm().contains("; output 0 = input 0 + 1"), r.asm());
        assertTrue(Wrench.isWrench(Wrench.HEADER + "a = 1"));
        assertEquals("a = 1", Wrench.source(Wrench.HEADER + "a = 1"));
        assertEquals("mov r1, 1", Wrench.source("mov r1, 1"));
    }

    @Test
    void namesWithAnUnderscoreStayApart() {
        Machine m = new Machine("_repeat1 = 7\nrepeat 3 times\nx = x + 1\nend\noutput 0 = _repeat1\noutput 1 = x").ticks(2);
        assertEquals(7, m.out(0));
        assertEquals(3, m.out(1));
        m = new Machine("_limit1 = 7\nn = 3\nfor i = 1 to n\nx = x + 1\nend\noutput 0 = _limit1").ticks(2);
        assertEquals(7, m.out(0));
        m = new Machine("_keep0_1 = 7\na = 2\noutput 1 = a + twice(3)\noutput 0 = _keep0_1\ndefine twice v\nreturn v * 2\nend").ticks(2);
        assertEquals(7, m.out(0));
        assertEquals(8, m.out(1));
        assertEquals(List.of("_a", "__b", "c"), Wrench.compile("_a = 1\n__b = 2\nc = 3\nrepeat 2 times\nend").memory().stream().map(Wrench.Slot::name).toList());
        fails(2, "name_hint:_lamb|_lamp", "_lamp = 1\noutput 0 = _lamb");
    }

    @Test
    void endlessLinesAndChainsAreRefused() {
        for (int n : new int[]{1_000, 100_000}) {
            fails(2, "depth:", "a = 1\nb = 1" + " + a".repeat(n));
            fails(2, "depth:", "a = 1\nb = a" + " and a".repeat(n));
            assertEquals("nested:", Wrench.compile("a = 1\nif a == 2\n" + "else if a == 3\n".repeat(n) + "end").error());
        }
        assertTrue(Wrench.compile("a = 1\nb = 1" + " + a".repeat(100)).ok());
        assertTrue(Wrench.compile("a = 1\nif a == 2\n" + "else if a == 3\nb = 1\n".repeat(200) + "end").ok());
    }
}
