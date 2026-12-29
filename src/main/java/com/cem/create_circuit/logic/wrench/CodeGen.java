package com.cem.create_circuit.logic.wrench;

import com.cem.create_circuit.logic.Course;
import com.cem.create_circuit.logic.Mcu;
import com.cem.create_circuit.logic.wrench.Node.*;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * Turns the tree into assembly a player can read. Variables live in RAM, values are worked out in
 * r1 to r7 from the bottom up, and r0 only carries arguments to the two print helpers. No register
 * keeps anything from one command to the next.
 */
final class CodeGen {

    /** Instructions that fit in front of the text page. */
    static final int MAX_STEPS = Mcu.DATA / 2;
    private static final int MEMORY = 256;
    /** Words about the way to the place set with go and about the vehicle, as {@link Course} reads them; a variable of that name wins. */
    static final Map<String, Integer> COURSE = Map.ofEntries(Map.entry("distance", Course.DISTANCE), Map.entry("left", Course.LEFT),
            Map.entry("right", Course.RIGHT), Map.entry("above", Course.ABOVE), Map.entry("below", Course.BELOW),
            Map.entry("heading", Course.HEADING), Map.entry("speed", Course.SPEED), Map.entry("nose_up", Course.NOSE_UP),
            Map.entry("nose_down", Course.NOSE_DOWN), Map.entry("lean_left", Course.LEAN_LEFT), Map.entry("lean_right", Course.LEAN_RIGHT));
    private static final int MAX_TEXT = 256;
    /** In front of names of its own in RAM; those of the player begin with _ or the number of a command. */
    private static final String HIDDEN = "t_";
    /** Return addresses the processor remembers. */
    private static final int MAX_CALLS = 16;

    private final String[] source;
    private final StringBuilder out = new StringBuilder();
    /** Assembly name to RAM address. */
    private final Map<String, Integer> variables = new LinkedHashMap<>();
    private final Map<String, String> texts = new LinkedHashMap<>();
    private final Map<String, Define> defines = new LinkedHashMap<>();
    private final Map<String, Room> lists = new LinkedHashMap<>();
    private final Map<String, Table> tables = new LinkedHashMap<>();
    /** Defined commands that return a value somewhere. */
    private final Set<String> giving = new HashSet<>();
    private final Map<String, Integer> numbers = new HashMap<>();
    /** Ends of the loops around the current command, innermost first. */
    private final Deque<String> loops = new ArrayDeque<>();
    /** The command being generated, null in the program itself. */
    private Define inside;
    private final List<Integer> sourceLines = new ArrayList<>();
    private int ram;
    private int steps;
    private int labels;
    private int counters;
    private int line;
    private boolean printsText;
    private boolean printsNumbers;

    private CodeGen(String source) {
        this.source = source.split("\n", -1);
    }

    /** {@code lines} has the source line of every instruction, 0 for the print helpers. */
    record Output(String asm, int steps, int[] lines, List<Wrench.Slot> memory) {
    }

    static Output generate(Program program, String source) {
        return new CodeGen(source).run(program);
    }

    private Output run(Program program) {
        for (Define d : program.defines()) {
            if (defines.put(d.name(), d) != null) {
                throw new Problem(d.line(), "twice:" + d.name());
            }
            numbers.put(d.name(), defines.size());
            if (gives(d.body())) {
                giving.add(d.name());
            }
        }
        program.tables().forEach(t -> claim(t.name(), t.line(), tables.put(t.name(), t) != null));
        program.lists().forEach(l -> claim(l.name(), l.line(), tables.containsKey(l.name()) || lists.put(l.name(), l) != null));
        declare(program.main());
        for (Define d : program.defines()) {
            inside = d;
            for (String value : d.takes()) {
                claim(value, d.line(), lists.containsKey(value) || tables.containsKey(value));
                reserve(variable(value), d.line());
            }
            declare(d.body());
        }
        inside = null;
        for (Room l : program.lists()) {
            variables.put(variable(l.name()), ram);
            ram += l.size();
            if (ram > MEMORY) {
                throw new Problem(l.line(), "memory:" + ram + "|" + MEMORY);
            }
        }
        checkCalls(program);

        block(program.main());
        op("hlt");
        for (Define d : program.defines()) {
            out.append('\n');
            comment(d.line());
            label(routine(d.name()));
            inside = d;
            block(d.body());
            line = d.line();
            leave(d, null);
        }
        line = 0;
        helpers();
        if (steps > MAX_STEPS) {
            throw new Problem(1, "big:" + steps + "|" + MAX_STEPS);
        }

        StringBuilder head = new StringBuilder();
        variables.forEach((name, address) -> head.append(".const ").append(name).append(' ').append(address).append('\n'));
        int total = textSize();
        if (total > MAX_TEXT) {
            // only tables can get here, a text is counted where it stands
            throw new Problem(program.tables().getLast().line(), "text:" + total + "|" + MAX_TEXT);
        }
        if (!texts.isEmpty() || !tables.isEmpty()) {
            out.append('\n');
            tables.values().forEach(this::values);
            texts.forEach((text, name) -> out.append(name).append(": .data ").append(data(text)).append('\n'));
        }
        return new Output(head.append(out).toString(), steps, sourceLines.stream().mapToInt(i -> i).toArray(), memory());
    }

    /** Everything in RAM the player gave a name to. */
    private List<Wrench.Slot> memory() {
        List<Wrench.Slot> slots = new ArrayList<>();
        variables.forEach((name, address) -> {
            if (name.startsWith(HIDDEN)) {
                return;
            }
            String plain = name.substring(name.indexOf('_') + 1);
            Room list = name.startsWith("_") ? lists.get(plain) : null;
            String owner = "";
            for (Map.Entry<String, Integer> d : numbers.entrySet()) {
                if (name.startsWith("p" + d.getValue() + "_")) {
                    owner = d.getKey() + ".";
                }
            }
            slots.add(new Wrench.Slot(owner + plain, address, list == null ? 0 : list.size()));
        });
        return slots;
    }

    private int textSize() {
        return texts.keySet().stream().mapToInt(k -> k.length() + 1).sum()
                + tables.values().stream().mapToInt(t -> t.values().size()).sum();
    }

    private void values(Table t) {
        for (int i = 0; i < t.values().size(); i += 16) {
            List<Integer> row = t.values().subList(i, Math.min(i + 16, t.values().size()));
            out.append(i == 0 ? variable(t.name()) + ": " : "        ").append(".data ")
                    .append(row.stream().map(String::valueOf).collect(Collectors.joining(", "))).append('\n');
        }
    }

    // names

    /** What a command takes is its own; every other name is shared by the whole program. */
    private String variable(String name) {
        return inside != null && inside.takes().contains(name) ? "p" + numbers.get(inside.name()) + "_" + name : "_" + name;
    }

    private void claim(String name, int at, boolean taken) {
        if (taken) {
            throw new Problem(at, "used:" + name);
        }
        if (defines.containsKey(name)) {
            throw new Problem(at, "both:" + name);
        }
    }

    private static boolean gives(List<Stmt> body) {
        return body.stream().anyMatch(s -> switch (s.body()) {
            case Return r -> r.value() != null;
            case If i -> gives(i.yes()) || gives(i.no());
            case While w -> gives(w.body());
            case Repeat r -> gives(r.body());
            case For f -> gives(f.body());
            default -> false;
        });
    }

    private static String routine(String name) {
        return "do_" + name;
    }

    private void declare(List<Stmt> body) {
        for (Stmt s : body) {
            switch (s.body()) {
                case Assign a -> name(a.name(), s.line());
                case For f -> {
                    name(f.name(), s.line());
                    declare(f.body());
                }
                case If i -> {
                    declare(i.yes());
                    declare(i.no());
                }
                case While w -> declare(w.body());
                case Repeat r -> declare(r.body());
                default -> {
                }
            }
        }
    }

    private void name(String name, int at) {
        if (defines.containsKey(name)) {
            throw new Problem(at, "both:" + name);
        }
        if (lists.containsKey(name)) {
            throw new Problem(at, "brackets:" + name);
        }
        if (tables.containsKey(name)) {
            throw new Problem(at, "fixed:" + name);
        }
        reserve(variable(name), at);
    }

    private void reserve(String name, int at) {
        if (variables.putIfAbsent(name, ram) == null && ++ram > MEMORY) {
            throw new Problem(at, lists.isEmpty() ? "variables:" + MEMORY : "memory:" + ram + "|" + MEMORY);
        }
    }

    /** Every call must lead somewhere, never back to itself, and fit the return stack. */
    private void checkCalls(Program program) {
        Map<String, Integer> depth = new HashMap<>();
        program.defines().forEach(d -> depth(d, depth));
        calls(program.main(), depth);
    }

    private int depth(Define d, Map<String, Integer> known) {
        Integer n = known.get(d.name());
        if (n != null) {
            if (n < 0) {
                throw new Problem(d.line(), "recursion:" + d.name());
            }
            return n;
        }
        known.put(d.name(), -1);
        int deepest = calls(d.body(), known);
        known.put(d.name(), deepest);
        return deepest;
    }

    private int calls(List<Stmt> body, Map<String, Integer> known) {
        int deepest = 0;
        for (Stmt s : body) {
            int n = switch (s.body()) {
                case Call c -> calls(c, known);
                case Assign a -> calls(a.value(), known);
                case Put p -> Math.max(calls(p.at(), known), calls(p.value(), known));
                case Node.Output o -> calls(o.value(), known);
                case Print p -> {
                    int most = 1;
                    for (Item i : p.items()) {
                        most = Math.max(most, calls(i.value(), known));
                    }
                    yield most;
                }
                case If i -> Math.max(calls(i.condition(), known), Math.max(calls(i.yes(), known), calls(i.no(), known)));
                case While w -> Math.max(calls(w.condition(), known), calls(w.body(), known));
                case Repeat r -> Math.max(calls(r.count(), known), calls(r.body(), known));
                case For f -> Math.max(Math.max(calls(f.from(), known), calls(f.to(), known)),
                        Math.max(calls(f.step(), known), calls(f.body(), known)));
                case Wait w -> calls(w.count(), known);
                case Return r -> calls(r.value(), known);
                case Node.Send t -> calls(t.value(), known);
                default -> 0;
            };
            if (n > MAX_CALLS) {
                throw new Problem(s.line(), "calls:" + MAX_CALLS);
            }
            deepest = Math.max(deepest, n);
        }
        return deepest;
    }

    private int calls(Expr e, Map<String, Integer> known) {
        return switch (e) {
            case Op o -> Math.max(calls(o.a(), known), calls(o.b(), known));
            case Not n -> calls(n.a(), known);
            case Index i -> calls(i.at(), known);
            case Node.Result r -> {
                int n = calls(r.call(), known);
                if (!giving.contains(r.call().name())) {
                    throw new Problem(r.call().line(), "no_value:" + r.call().name());
                }
                yield n;
            }
            case null, default -> 0;
        };
    }

    private int calls(Call c, Map<String, Integer> known) {
        Define d = defines.get(c.name());
        if (d == null) {
            throw unknown(c.name(), c.line(), true);
        }
        if (d.takes().size() != c.args().size()) {
            throw new Problem(c.line(), "args:" + c.name() + "|" + d.takes().size() + "|" + c.args().size());
        }
        int deepest = 1 + depth(d, known);
        for (Expr a : c.args()) {
            deepest = Math.max(deepest, calls(a, known));
        }
        return deepest;
    }

    private Problem unknown(String name, int at, boolean command) {
        Set<String> known = new TreeSet<>();
        if (command) {
            known.addAll(defines.keySet());
            known.addAll(Parser.COMMANDS);
        } else {
            variables.keySet().stream().filter(v -> v.startsWith("_")).forEach(v -> known.add(v.substring(1)));
            if (inside != null) {
                known.addAll(inside.takes());
            }
            known.addAll(List.of("key", "random", "volts", "battery", "watts"));
            known.addAll(COURSE.keySet());
        }
        return new Problem(at, hint(command ? "word" : "name", name, known));
    }

    /** The error for a word nobody knows, with the closest known one if it looks like a slip. */
    static String hint(String key, String name, Set<String> known) {
        String best = null;
        int least = Math.min(3, name.length());
        for (String k : known) {
            int d = distance(name, k);
            if (d < least) {
                least = d;
                best = k;
            }
        }
        return best == null ? key + ":" + name : key + "_hint:" + name + "|" + best;
    }

    private static int distance(String a, String b) {
        int[] row = new int[b.length() + 1];
        for (int j = 0; j < row.length; j++) {
            row[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            int corner = row[0];
            row[0] = i;
            for (int j = 1; j < row.length; j++) {
                int above = row[j];
                row[j] = Math.min(Math.min(above, row[j - 1]) + 1, corner + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1));
                corner = above;
            }
        }
        return row[b.length()];
    }

    // text out

    private void op(String text) {
        out.append("        ").append(text).append('\n');
        sourceLines.add(line);
        steps++;
    }

    private void op(String name, String args) {
        op(String.format("%-4s %s", name, args));
    }

    private void label(String name) {
        out.append(name).append(":\n");
    }

    private String newLabel() {
        return "L" + ++labels;
    }

    private void comment(int at) {
        out.append("; ").append(source[at - 1].strip()).append('\n');
    }

    // commands

    private void block(List<Stmt> body) {
        int around = line;
        for (Stmt s : body) {
            line = s.line();
            comment(line);
            statement(s.body());
        }
        line = around;
    }

    private void loop(List<Stmt> body, String end) {
        loops.push(end);
        block(body);
        loops.pop();
    }

    private void statement(Body body) {
        switch (body) {
            case Assign a -> {
                eval(a.value(), 1);
                op("st", "[" + variable(a.name()) + "], r1");
            }
            case Put p -> put(p);
            case For f -> count(f);
            case Break b -> op("jmp", loops.element());
            case Return r -> leave(inside, r.value());
            case Node.Output o -> {
                eval(o.value(), 1);
                op("out", o.port() + ", r1");
            }
            case Print p -> print(p);
            case If i -> {
                String no = newLabel();
                jump(i.condition(), no, false, 1);
                block(i.yes());
                if (i.no().isEmpty()) {
                    label(no);
                } else {
                    String end = newLabel();
                    op("jmp", end);
                    label(no);
                    block(i.no());
                    label(end);
                }
            }
            case While w -> {
                String top = newLabel();
                String end = newLabel();
                label(top);
                jump(w.condition(), end, false, 1);
                loop(w.body(), end);
                op("jmp", top);
                label(end);
            }
            case Repeat r -> {
                // the counter sits in RAM, the commands inside may use every register
                String counter = HIDDEN + "repeat" + ++counters;
                reserve(counter, line);
                String top = newLabel();
                String end = newLabel();
                eval(r.count(), 1);
                op("st", "[" + counter + "], r1");
                label(top);
                op("ld", "r1, [" + counter + "]");
                op("cmp", "r1, 0");
                op("jz", end);
                op("dec", "r1");
                op("st", "[" + counter + "], r1");
                loop(r.body(), end);
                op("jmp", top);
                label(end);
            }
            case Wait w -> waiting(w);
            case Power p -> {
                op("mov", "r1, " + (p.on() ? 1 : 0));
                op("pact", "r1");
            }
            case Stop s -> op("hlt");
            case Node.Send s -> {
                eval(s.value(), 1);
                op("send", s.channel() + ", r1");
            }
            case Node.Go g -> {
                int i = 0;
                for (int v : new int[]{g.x(), g.y(), g.z()}) {
                    op("mov", "r1, " + (v & 255));
                    op("goal", i++ + ", r1");
                    op("mov", "r1, " + (v >> 8 & 255));
                    op("goal", i++ + ", r1");
                }
            }
            case Call c -> call(c, 1);
        }
    }

    private void count(For f) {
        String counter = "[" + variable(f.name()) + "]";
        String top = newLabel();
        String end = newLabel();
        Integer last = constant(f.to());
        String limit = null;
        eval(f.from(), 1);
        if (last == null) {
            limit = HIDDEN + "limit" + ++counters;
            reserve(limit, line);
            eval(f.to(), 2);
            op("st", "[" + limit + "], r2");
        }
        op("st", counter + ", r1");
        label(top);
        op("ld", "r1, " + counter);
        if (last == null) {
            op("ld", "r2, [" + limit + "]");
            op("cmp", f.down() ? "r1, r2" : "r2, r1");
            op("jb", end);
        } else if (f.down() ? last > 0 : last < 255) {
            op("cmp", "r1, " + (f.down() ? last : last + 1));
            op(f.down() ? "jb" : "jae", end);
        }
        loop(f.body(), end);
        Integer step = f.step() == null ? Integer.valueOf(1) : constant(f.step());
        op("ld", "r1, " + counter);
        if (step == null) {
            eval(f.step(), 2);
        }
        op(f.down() ? "sub" : "add", "r1, " + (step == null ? "r2" : step.toString()));
        // past 0 or 255 the count is over, or it would start again on the other side
        op("jc", end);
        op("st", counter + ", r1");
        op("jmp", top);
        label(end);
    }

    private void put(Put p) {
        if (tables.containsKey(p.name())) {
            throw new Problem(line, "fixed:" + p.name());
        }
        Room list = lists.get(p.name());
        if (list == null) {
            throw noList(p.name(), line);
        }
        eval(p.value(), 1);
        Integer at = constant(p.at());
        if (at != null) {
            check(p.name(), at, list.size(), line);
            op("st", "[" + (variables.get("_" + p.name()) + at) + "], r1");
            return;
        }
        // a place outside the list must not hit another name
        String skip = newLabel();
        eval(p.at(), 2);
        op("cmp", "r2, " + list.size());
        op("jae", skip);
        op("add", "r2, _" + p.name());
        op("st", "[r2], r1");
        label(skip);
    }

    private void index(Index i, int r) {
        Room list = lists.get(i.name());
        Table table = tables.get(i.name());
        if (list == null && table == null) {
            throw noList(i.name(), i.line());
        }
        int size = list != null ? list.size() : table.values().size();
        Integer at = constant(i.at());
        if (at != null) {
            check(i.name(), at, size, i.line());
            op(list != null ? "ld" : "mov", "r" + r + ", " + (list != null
                    ? "[" + (variables.get("_" + i.name()) + at) + "]" : table.values().get(at).toString()));
            return;
        }
        eval(i.at(), r);
        String outside = newLabel();
        String end = newLabel();
        if (size < 256) {
            op("cmp", "r" + r + ", " + size);
            op("jae", outside);
        }
        op("add", "r" + r + ", _" + i.name());
        op(list != null ? "ld" : "lpm", "r" + r + ", [r" + r + "]");
        if (size < 256) {
            op("jmp", end);
            label(outside);
            op("mov", "r" + r + ", 0");
            label(end);
        }
    }

    private static void check(String name, int at, int size, int line) {
        if (at >= size) {
            throw new Problem(line, "index:" + name + "|" + (size - 1));
        }
    }

    private Problem noList(String name, int at) {
        Set<String> known = new TreeSet<>(lists.keySet());
        known.addAll(tables.keySet());
        return new Problem(at, hint("list", name, known));
    }

    /**
     * Runs a defined command. Its values are all worked out before the first one is stored, because
     * working them out may run the same command. What it returns ends up in register r, and the
     * registers below r keep what they hold.
     */
    private void call(Call c, int r) {
        Define d = defines.get(c.name());
        for (int i = 0; i < c.args().size(); i++) {
            eval(c.args().get(i), r + i);
        }
        for (int i = 0; i < c.args().size(); i++) {
            op("st", "[p" + numbers.get(d.name()) + "_" + d.takes().get(i) + "], r" + (r + i));
        }
        String keep = HIDDEN + "keep" + (inside == null ? 0 : numbers.get(inside.name())) + "_";
        for (int k = 1; k < r; k++) {
            reserve(keep + k, line);
            op("st", "[" + keep + k + "], r" + k);
        }
        op("call", routine(d.name()));
        for (int k = 1; k < r; k++) {
            op("ld", "r" + k + ", [" + keep + k + "]");
        }
    }

    /** The way out of a defined command; a value travels in r0. */
    private void leave(Define d, Expr value) {
        if (value != null) {
            eval(value, 1);
            op("mov", "r0, r1");
        } else if (giving.contains(d.name())) {
            op("mov", "r0, 0");
        }
        op("ret");
    }

    private void waiting(Wait w) {
        int unit = w.seconds() ? 20 : 1;
        Integer n = constant(w.count());
        if (n != null && n * unit <= 255) {
            if (n > 0) {
                op("wait", Integer.toString(n * unit));
            }
            return;
        }
        String top = newLabel();
        String end = newLabel();
        eval(w.count(), 1);
        label(top);
        op("cmp", "r1, 0");
        op("jz", end);
        op("wait", Integer.toString(unit));
        op("dec", "r1");
        op("jmp", top);
        label(end);
    }

    private void print(Print p) {
        for (Item item : p.items()) {
            if (item.text() == null) {
                eval(item.value(), 1);
                if (item.letter()) {
                    op("putc", "r1");
                } else {
                    op("mov", "r0, r1");
                    op("call", "print_number");
                    printsNumbers = true;
                }
            } else if (item.text().length() == 1) {
                op("mov", "r1, " + (item.text().charAt(0) & 255));
                op("putc", "r1");
            } else if (!item.text().isEmpty()) {
                op("mov", "r0, " + text(item.text()));
                op("call", "print_text");
                printsText = true;
            }
        }
    }

    private String text(String s) {
        String name = texts.computeIfAbsent(s, k -> "text" + (texts.size() + 1));
        int total = textSize();
        if (total > MAX_TEXT) {
            throw new Problem(line, "text:" + total + "|" + MAX_TEXT);
        }
        return name;
    }

    private static String data(String s) {
        return "\"" + s + "\", 0";
    }

    private void helpers() {
        if (printsText) {
            out.append("\n; prints the text that starts at r0\n");
            label("print_text");
            op("lpm", "r1, [r0]");
            op("cmp", "r1, 0");
            op("jz", "text_end");
            op("putc", "r1");
            op("inc", "r0");
            op("jmp", "print_text");
            label("text_end");
            op("ret");
        }
        if (printsNumbers) {
            out.append("\n; prints r0 as a number without zeros in front\n");
            label("print_number");
            op("mov", "r3, 100");
            op("cmp", "r0, r3");
            op("jae", "digits");
            op("mov", "r3, 10");
            op("cmp", "r0, r3");
            op("jae", "digits");
            op("mov", "r3, 1");
            label("digits");
            op("mov", "r1, r0");
            op("div", "r1, r3");
            op("add", "r1, '0'");
            op("putc", "r1");
            op("mod", "r0, r3");
            op("mov", "r2, 10");
            op("div", "r3, r2");
            op("jnz", "digits");
            op("ret");
        }
    }

    // values

    /** The value when it is known already, worked out exactly as the processor would. */
    static Integer constant(Expr e) {
        if (e instanceof Num n) {
            return n.value();
        }
        if (e instanceof Not n) {
            Integer a = constant(n.a());
            return a == null ? null : a == 0 ? 1 : 0;
        }
        if (e instanceof Op o) {
            Integer x = constant(o.a());
            Integer y = constant(o.b());
            if (x == null || y == null) {
                return null;
            }
            int a = x;
            int b = y;
            return switch (o.op()) {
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
        }
        return null;
    }

    private static boolean logical(Expr e) {
        return e instanceof Not || e instanceof Op o && "< > <= >= == != and or".contains(o.op());
    }

    /** Leaves the value in register r; registers above r may change. */
    private void eval(Expr e, int r) {
        if (r > 7) {
            throw new Problem(line, "depth:");
        }
        Integer known = constant(e);
        if (known != null) {
            op("mov", "r" + r + ", " + known);
            return;
        }
        if (logical(e)) {
            String no = newLabel();
            String end = newLabel();
            jump(e, no, false, r);
            op("mov", "r" + r + ", 1");
            op("jmp", end);
            label(no);
            op("mov", "r" + r + ", 0");
            label(end);
            return;
        }
        switch (e) {
            case Var v -> {
                if (lists.containsKey(v.name()) || tables.containsKey(v.name())) {
                    throw new Problem(v.line(), "brackets:" + v.name());
                }
                if (defines.containsKey(v.name())) {
                    throw new Problem(v.line(), "parens:" + v.name());
                }
                if (!variables.containsKey(variable(v.name()))) {
                    if (COURSE.containsKey(v.name())) {
                        op("nav", "r" + r + ", " + COURSE.get(v.name()));
                        return;
                    }
                    throw unknown(v.name(), v.line(), false);
                }
                op("ld", "r" + r + ", [" + variable(v.name()) + "]");
            }
            case Source s -> source(s.name(), r);
            case Node.Line l -> op(l.count() ? "mail" : "recv", "r" + r + ", " + l.channel());
            case Index i -> index(i, r);
            case Node.Result c -> {
                call(c.call(), r);
                op("mov", "r" + r + ", r0");
            }
            case Op o -> {
                eval(o.a(), r);
                String name = switch (o.op()) {
                    case "+" -> "add";
                    case "-" -> "sub";
                    case "*" -> "mul";
                    case "/" -> "div";
                    default -> "mod";
                };
                Integer b = constant(o.b());
                if (b != null && (name.equals("add") || name.equals("sub"))) {
                    op(name, "r" + r + ", " + b);
                } else {
                    eval(o.b(), r + 1);
                    op(name, "r" + r + ", r" + (r + 1));
                }
            }
            default -> throw new IllegalStateException(e.toString());
        }
    }

    private void source(String name, int r) {
        switch (name) {
            case "input0" -> op("in", "r" + r + ", 0");
            case "input1" -> op("in", "r" + r + ", 1");
            case "random" -> op("rnd", "r" + r);
            case "volts" -> op("pwrv", "r" + r);
            case "battery" -> op("pwrl", "r" + r);
            case "watts" -> op("pwro", "r" + r);
            default -> {
                // a key counts only while the keyboard says so on input 1
                String none = newLabel();
                op("in", "r" + r + ", 1");
                op("cmp", "r" + r + ", 0");
                op("jz", none);
                op("getc", "r" + r);
                label(none);
            }
        }
    }

    /** Jumps to the label if the condition turns out as {@code when}; otherwise goes on with the next line. */
    private void jump(Expr e, String to, boolean when, int r) {
        Integer known = constant(e);
        if (known != null) {
            if (known != 0 == when) {
                op("jmp", to);
            }
            return;
        }
        if (e instanceof Not n) {
            jump(n.a(), to, !when, r);
            return;
        }
        if (!(e instanceof Op o) || !logical(e)) {
            eval(e, r);
            op("cmp", "r" + r + ", 0");
            op(when ? "jnz" : "jz", to);
            return;
        }
        if (o.op().equals("and") || o.op().equals("or")) {
            // "and" is settled by the first false, "or" by the first true
            boolean settles = o.op().equals("or");
            if (settles == when) {
                jump(o.a(), to, when, r);
                jump(o.b(), to, when, r);
            } else {
                String skip = newLabel();
                jump(o.a(), skip, settles, r);
                jump(o.b(), to, when, r);
                label(skip);
            }
            return;
        }
        // the processor knows "below" and "equal"; a > b is b < a
        boolean swap = o.op().equals(">") || o.op().equals("<=");
        eval(o.a(), r);
        Integer b = constant(o.b());
        if (b != null && !swap) {
            op("cmp", "r" + r + ", " + b);
        } else {
            eval(o.b(), r + 1);
            op("cmp", swap ? "r" + (r + 1) + ", r" + r : "r" + r + ", r" + (r + 1));
        }
        String yes = switch (o.op()) {
            case "<", ">" -> "jb";
            case ">=", "<=" -> "jae";
            case "==" -> "je";
            default -> "jne";
        };
        String no = switch (yes) {
            case "jb" -> "jae";
            case "jae" -> "jb";
            case "je" -> "jne";
            default -> "je";
        };
        op(when ? yes : no, to);
    }
}
