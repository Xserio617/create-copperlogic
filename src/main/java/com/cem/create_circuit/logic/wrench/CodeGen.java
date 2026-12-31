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
 * r1 to r7 from the bottom up, and r0 only carries arguments to the print helpers and what a command
 * returns. No register keeps anything from one command to the next.
 *
 * <p>A big number takes two registers or two places in RAM, the low half first. A value is worked
 * out big when anything in it is big or when it goes to a big place.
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
    /** Assembly names whose value is big. */
    private final Set<String> bigs = new HashSet<>();
    /** Defined commands and whether they return a big number. */
    private final Map<String, Boolean> givesBig = new HashMap<>();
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
    private boolean printsBig;
    private boolean multipliesBig;
    private boolean dividesBig;
    /** Halves set aside in RAM right now. */
    private int held;

    private CodeGen(String source) {
        this.source = source.split("\n", -1);
    }

    /** {@code lines} has the source line of every instruction, 0 for helpers and libraries. */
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
        for (Big b : program.bigs()) {
            claim(b.name(), b.line(), lists.containsKey(b.name()) || tables.containsKey(b.name()) || bigs.contains(variable(b.name())));
            reserveBig(variable(b.name()), b.line());
        }
        declare(program.main());
        for (Define d : program.defines()) {
            inside = d;
            for (String value : d.takes()) {
                claim(value, d.line(), lists.containsKey(value) || tables.containsKey(value));
                if (d.big().contains(value)) {
                    reserveBig(variable(value), d.line());
                } else {
                    reserve(variable(value), d.line());
                }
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
            String plain = plain(name.substring(name.indexOf('_') + 1));
            Room list = name.startsWith("_") ? lists.get(plain) : null;
            String owner = "";
            for (Map.Entry<String, Integer> d : numbers.entrySet()) {
                if (name.startsWith("p" + d.getValue() + "_")) {
                    owner = d.getKey() + ".";
                }
            }
            slots.add(new Wrench.Slot(owner + plain, address, list == null ? 0 : list.size(), bigs.contains(name)));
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
        return inside != null && inside.takes().contains(name) ? "p" + numbers.get(inside.name()) + "_" + name : "_" + word(name);
    }

    /** The assembler knows no dots. A name never starts with a number, so this one is not taken. */
    private static String word(String name) {
        int dot = name.indexOf('.');
        return dot < 0 ? name : dot + name.substring(0, dot) + "_" + name.substring(dot + 1);
    }

    private static String plain(String word) {
        int digits = 0;
        while (digits < word.length() && Character.isDigit(word.charAt(digits))) {
            digits++;
        }
        if (digits == 0) {
            return word;
        }
        int dot = digits + Integer.parseInt(word.substring(0, digits));
        return word.substring(digits, dot) + "." + word.substring(dot + 1);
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
        return "do_" + word(name);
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

    private static String high(String name) {
        return HIDDEN + "high_" + name;
    }

    private void reserveBig(String name, int at) {
        bigs.add(name);
        reserve(name, at);
        reserve(high(name), at);
    }

    private boolean isBig(String name) {
        return bigs.contains(variable(name));
    }

    /** Whether a value can be larger than 255. */
    private boolean big(Expr e) {
        return switch (e) {
            case Num n -> n.value() > 255;
            case Var v -> isBig(v.name());
            case Op o -> !logical(o) && (big(o.a()) || big(o.b()));
            case Node.Result r -> givesBig(r.call().name());
            case null, default -> false;
        };
    }

    private boolean givesBig(String command) {
        Define d = defines.get(command);
        Boolean known = givesBig.get(command);
        if (d == null || known != null) {
            return d != null && known;
        }
        givesBig.put(command, false); // a command that runs itself is refused elsewhere
        Define around = inside;
        inside = d;
        boolean big = returnsBig(d.body());
        inside = around;
        givesBig.put(command, big);
        return big;
    }

    private boolean returnsBig(List<Stmt> body) {
        return body.stream().anyMatch(s -> switch (s.body()) {
            case Return r -> big(r.value());
            case If i -> returnsBig(i.yes()) || returnsBig(i.no());
            case While w -> returnsBig(w.body());
            case Repeat r -> returnsBig(r.body());
            case For f -> returnsBig(f.body());
            default -> false;
        });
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
            // multiplying and dividing big numbers takes a call of its own
            case Op o -> Math.max(!bigs.isEmpty() && "* / mod".contains(o.op()) ? 1 : 0, Math.max(calls(o.a(), known), calls(o.b(), known)));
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
            variables.keySet().stream().filter(v -> v.startsWith("_")).forEach(v -> known.add(plain(v.substring(1))));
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
        if (at > 0) { // a library has no lines here
            out.append("; ").append(source[at - 1].strip()).append('\n');
        }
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
                evalFor(isBig(a.name()), a.value(), 1);
                store(variable(a.name()), 1);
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
                if (big(r.count())) {
                    reserveBig(counter, line);
                    evalBig(r.count(), 1);
                    store(counter, 1);
                    label(top);
                    load(counter, 1);
                    op("mov", "r3, r1");
                    op("or", "r3, r2");
                    op("jz", end);
                    lessOne(1);
                    store(counter, 1);
                    loop(r.body(), end);
                    op("jmp", top);
                    label(end);
                    return;
                }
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
        if (isBig(f.name()) || big(f.from()) || big(f.to()) || f.step() != null && big(f.step())) {
            countBig(f);
            return;
        }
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

    private void countBig(For f) {
        String counter = variable(f.name());
        boolean wide = isBig(f.name());
        String top = newLabel();
        String end = newLabel();
        Integer last = constant(f.to(), true);
        if (last != null && last > 255 && !wide) {
            throw new Problem(line, "range:" + last);
        }
        String limit = HIDDEN + "limit" + ++counters;
        evalFor(wide, f.from(), 1);
        if (last == null) {
            reserveBig(limit, line);
            if (!wide) {
                op("mov", "r2, 0");
            }
            evalBig(f.to(), 3);
            store(limit, 3);
        }
        store(counter, 1);
        label(top);
        load(counter, 1);
        if (!wide) {
            op("mov", "r2, 0");
        }
        if (last == null) {
            load(limit, 3);
        } else {
            half(3, last);
        }
        compare(f.down() ? 1 : 3, f.down() ? 3 : 1);
        op("jb", end);
        loop(f.body(), end);
        load(counter, 1);
        if (!wide) {
            op("mov", "r2, 0");
        }
        evalBig(f.step() == null ? new Num(1) : f.step(), 3);
        // past 0 or the largest number the count is over, or it would start again on the other side
        if (f.down()) {
            compare(1, 3);
            op("jb", end);
            subtract(1);
        } else {
            op("add", "r1, r3");
            op("adc", "r2, r4");
            op("jc", end);
            if (!wide) {
                op("cmp", "r2, 0");
                op("jne", end);
            }
        }
        store(counter, 1);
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
            op("st", "[" + (variables.get("_" + word(p.name())) + at) + "], r1");
            return;
        }
        // a place outside the list must not hit another name
        String skip = newLabel();
        place(p.at(), 2, skip);
        op("cmp", "r2, " + list.size());
        op("jae", skip);
        op("add", "r2, _" + p.name());
        op("st", "[r2], r1");
        label(skip);
    }

    /** Works out a place in a list; one beyond 255 is outside of any. */
    private void place(Expr at, int r, String outside) {
        if (big(at)) {
            evalBig(at, r);
            op("cmp", "r" + (r + 1) + ", 0");
            op("jne", outside);
        } else {
            eval(at, r);
        }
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
                    ? "[" + (variables.get("_" + word(i.name())) + at) + "]" : table.values().get(at).toString()));
            return;
        }
        String outside = newLabel();
        String end = newLabel();
        place(i.at(), r, outside);
        if (size < 256) {
            op("cmp", "r" + r + ", " + size);
            op("jae", outside);
        }
        op("add", "r" + r + ", _" + i.name());
        op(list != null ? "ld" : "lpm", "r" + r + ", [r" + r + "]");
        if (size < 256 || big(i.at())) {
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
        List<String> places = d.takes().stream().map(t -> "p" + numbers.get(d.name()) + "_" + t).toList();
        if (d.big().isEmpty()) {
            for (int i = 0; i < places.size(); i++) {
                eval(c.args().get(i), r + i);
            }
            for (int i = 0; i < places.size(); i++) {
                op("st", "[" + places.get(i) + "], r" + (r + i));
            }
        } else {
            // big ones would not fit into the registers next to each other
            List<String> waiting = new ArrayList<>();
            for (int i = 0; i < places.size(); i++) {
                boolean wide = bigs.contains(places.get(i));
                evalFor(wide, c.args().get(i), r);
                if (i < places.size() - 1) {
                    waiting.add(hold(r));
                    if (wide) {
                        waiting.add(hold(r + 1));
                    }
                } else {
                    store(places.get(i), r);
                }
            }
            int next = 0;
            for (int i = 0; i < places.size() - 1; i++) {
                op("ld", "r" + r + ", [" + waiting.get(next++) + "]");
                if (bigs.contains(places.get(i))) {
                    op("ld", "r" + (r + 1) + ", [" + waiting.get(next++) + "]");
                }
                store(places.get(i), r);
            }
            held -= waiting.size();
        }
        aside(r, true);
        op("call", routine(d.name()));
        aside(r, false);
    }

    private String own(String kind) {
        return HIDDEN + kind + (inside == null ? 0 : numbers.get(inside.name())) + "_";
    }

    /** Stores the registers below r before a call, or gets them back after it. */
    private void aside(int r, boolean out) {
        for (int k = 1; k < r; k++) {
            String name = own("keep") + k;
            reserve(name, line);
            if (out) {
                op("st", "[" + name + "], r" + k);
            } else {
                op("ld", "r" + k + ", [" + name + "]");
            }
        }
    }

    /** Puts a register aside in RAM; whoever takes it back lowers {@link #held}. */
    private String hold(int r) {
        String name = own("hold") + ++held;
        reserve(name, line);
        op("st", "[" + name + "], r" + r);
        return name;
    }

    /** The way out of a defined command; a value travels in r0, the high half of a big one in r7. */
    private void leave(Define d, Expr value) {
        boolean wide = givesBig(d.name());
        if (value != null) {
            evalFor(wide, value, 1);
            op("mov", "r0, r1");
            if (wide) {
                op("mov", "r7, r2");
            }
        } else if (giving.contains(d.name())) {
            op("mov", "r0, 0");
            if (wide) {
                op("mov", "r7, 0");
            }
        }
        op("ret");
    }

    private void waiting(Wait w) {
        int unit = w.seconds() ? 20 : 1;
        Integer n = constant(w.count(), true);
        if (n != null && n * unit <= 255) {
            if (n > 0) {
                op("wait", Integer.toString(n * unit));
            }
            return;
        }
        String top = newLabel();
        String end = newLabel();
        if (big(w.count())) {
            evalBig(w.count(), 1);
            label(top);
            op("mov", "r3, r1");
            op("or", "r3, r2");
            op("jz", end);
            op("wait", Integer.toString(unit));
            lessOne(1);
            op("jmp", top);
            label(end);
            return;
        }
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
            if (item.text() == null && !item.letter() && big(item.value())) {
                evalBig(item.value(), 1);
                op("call", "print_big");
                printsBig = true;
            } else if (item.text() == null) {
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
        if (printsBig) {
            printBig();
        }
        if (multipliesBig) {
            out.append("\n; r5, r6 = r1, r2 times r3, r4: adds the first number once for every bit of the second\n");
            label("times_big");
            op("mov", "r5, 0");
            op("mov", "r6, 0");
            label("times_bit");
            op("mov", "r7, r3");
            op("or", "r7, r4");
            op("jz", "times_end");
            op("shr", "r4");
            op("mov", "r7, 0");
            op("jnc", "times_low");
            op("mov", "r7, 128");
            label("times_low");
            op("shr", "r3");
            op("jnc", "times_next");
            op("add", "r5, r1");
            op("adc", "r6, r2");
            label("times_next");
            op("or", "r3, r7");
            op("add", "r1, r1");
            op("adc", "r2, r2");
            op("jmp", "times_bit");
            label("times_end");
            op("ret");
        }
        if (dividesBig) {
            out.append("\n; r1, r2 divided by r3, r4, the rest in r5, r6: long division, one bit after the other\n");
            label("divide_big");
            op("mov", "r5, 0");
            op("mov", "r6, 0");
            op("mov", "r7, 16");
            label("divide_bit");
            op("add", "r1, r1");
            op("adc", "r2, r2");
            op("adc", "r5, r5");
            op("adc", "r6, r6");
            op("jc", "divide_take");
            op("cmp", "r6, r4");
            op("jne", "divide_fits");
            op("cmp", "r5, r3");
            label("divide_fits");
            op("jb", "divide_next");
            label("divide_take");
            op("sub", "r5, r3");
            op("jnc", "divide_high");
            op("dec", "r6");
            label("divide_high");
            op("sub", "r6, r4");
            op("inc", "r1");
            label("divide_next");
            op("dec", "r7");
            op("jnz", "divide_bit");
            op("ret");
        }
    }

    /** Counts how often 10000, 1000, 100, 10 and 1 fit; r6 is 0 until the first digit that is not a zero in front. */
    private void printBig() {
        out.append("\n; prints r1, r2 as a number without zeros in front\n");
        label("print_big");
        op("mov", "r6, 0");
        half(3, 10000);
        label("big_digit");
        op("mov", "r5, 0");
        label("big_more");
        op("cmp", "r2, r4");
        op("jne", "big_fits");
        op("cmp", "r1, r3");
        label("big_fits");
        op("jb", "big_show");
        op("sub", "r1, r3");
        op("jnc", "big_high");
        op("dec", "r2");
        label("big_high");
        op("sub", "r2, r4");
        op("inc", "r5");
        op("jmp", "big_more");
        label("big_show");
        op("add", "r6, r5");
        op("cmp", "r6, 0");
        op("jz", "big_zero");
        op("add", "r5, '0'");
        op("putc", "r5");
        label("big_zero");
        int[] from = {10000 >> 8, 1000 >> 8, 100, 10};
        int[] to = {1000, 100, 10, 1};
        for (int i = 0; i < from.length; i++) {
            String no = i < 3 ? "big_step" + (i + 1) : "big_end";
            op("cmp", (i < 2 ? "r4, " : "r3, ") + from[i]);
            op("jne", no);
            half(3, to[i]);
            if (i == 3) {
                op("inc", "r6"); // the last digit always shows
            }
            op("jmp", "big_digit");
            label(no);
        }
        op("ret");
    }

    // big numbers, in register r and the one above

    private void half(int r, int value) {
        op("mov", "r" + r + ", " + (value & 255));
        op("mov", "r" + (r + 1) + ", " + (value >> 8));
    }

    private void load(String name, int r) {
        op("ld", "r" + r + ", [" + name + "]");
        if (bigs.contains(name)) {
            op("ld", "r" + (r + 1) + ", [" + high(name) + "]");
        }
    }

    private void store(String name, int r) {
        op("st", "[" + name + "], r" + r);
        if (bigs.contains(name)) {
            op("st", "[" + high(name) + "], r" + (r + 1));
        }
    }

    private void lessOne(int r) {
        String done = newLabel();
        op("dec", "r" + r);
        op("jnc", done);
        op("dec", "r" + (r + 1));
        label(done);
    }

    /** Sets the flags as if both numbers were compared whole. */
    private void compare(int a, int b) {
        String settled = newLabel();
        op("cmp", "r" + (a + 1) + ", r" + (b + 1));
        op("jne", settled);
        op("cmp", "r" + a + ", r" + b);
        label(settled);
    }

    /** Takes the number in r + 2 from the one in r. */
    private void subtract(int r) {
        String done = newLabel();
        op("sub", "r" + r + ", r" + (r + 2));
        op("jnc", done);
        op("dec", "r" + (r + 1));
        label(done);
        op("sub", "r" + (r + 1) + ", r" + (r + 3));
    }

    private void evalFor(boolean big, Expr e, int r) {
        if (big) {
            evalBig(e, r);
        } else {
            eval(e, r);
        }
    }

    /** Works out both numbers, the first in r and the second in r + 2. */
    private void evalBoth(Expr a, Expr b, int r) {
        evalBig(a, r);
        if (constant(b, true) != null || b instanceof Var) {
            evalBig(b, r + 2);
            return;
        }
        // the second may need every register, so the first waits in RAM
        String low = hold(r);
        String high = hold(r + 1);
        evalBig(b, r);
        op("mov", "r" + (r + 2) + ", r" + r);
        op("mov", "r" + (r + 3) + ", r" + (r + 1));
        op("ld", "r" + r + ", [" + low + "]");
        op("ld", "r" + (r + 1) + ", [" + high + "]");
        held -= 2;
    }

    /** Leaves the whole value in registers r and r + 1; registers above may change. */
    private void evalBig(Expr e, int r) {
        if (r > 6) {
            throw new Problem(line, "depth:");
        }
        Integer known = constant(e, true);
        if (known != null) {
            half(r, known);
            return;
        }
        if (e instanceof Var v && big(e)) {
            load(variable(v.name()), r);
            return;
        }
        if (e instanceof Node.Result c && big(e)) {
            call(c.call(), r);
            op("mov", "r" + (r + 1) + ", r7");
            op("mov", "r" + r + ", r0");
            return;
        }
        if (!(e instanceof Op o) || logical(e)) {
            eval(e, r);
            op("mov", "r" + (r + 1) + ", 0");
            return;
        }
        if (r > 4) {
            throw new Problem(line, "depth:");
        }
        Integer b = constant(o.b(), true);
        boolean plus = o.op().equals("+");
        if (b != null && b < 256 && (plus || o.op().equals("-"))) {
            String done = newLabel();
            evalBig(o.a(), r);
            op(plus ? "add" : "sub", "r" + r + ", " + b);
            op("jnc", done);
            op(plus ? "inc" : "dec", "r" + (r + 1));
            label(done);
            return;
        }
        evalBoth(o.a(), o.b(), r);
        switch (o.op()) {
            case "+" -> {
                op("add", "r" + r + ", r" + (r + 2));
                op("adc", "r" + (r + 1) + ", r" + (r + 3));
            }
            case "-" -> subtract(r);
            default -> {
                // the helpers use every register
                aside(r, true);
                for (int k = 0; k < 4 && r > 1; k++) {
                    op("mov", "r" + (1 + k) + ", r" + (r + k));
                }
                boolean times = o.op().equals("*");
                op("call", times ? "times_big" : "divide_big");
                multipliesBig |= times;
                dividesBig |= !times;
                int from = o.op().equals("/") ? 1 : 5;
                // the way up starts at the top, so that no half is written over before it is read
                boolean up = from < r;
                for (int k : up ? new int[]{1, 0} : new int[]{0, 1}) {
                    if (from != r) {
                        op("mov", "r" + (r + k) + ", r" + (from + k));
                    }
                }
                aside(r, false);
            }
        }
    }

    // values

    /** The value when it is known already, worked out exactly as the processor would. */
    static Integer constant(Expr e) {
        return constant(e, false);
    }

    /** {@code big} when the value goes to a big place, so that it is worked out big. */
    private static Integer constant(Expr e, boolean big) {
        if (e instanceof Num n) {
            return n.value();
        }
        if (e instanceof Not n) {
            Integer a = constant(n.a());
            return a == null ? null : a == 0 ? 1 : 0;
        }
        if (e instanceof Op o) {
            boolean wide = !logical(o) && big || large(o.a()) || large(o.b());
            Integer x = constant(o.a(), wide);
            Integer y = constant(o.b(), wide);
            if (x == null || y == null) {
                return null;
            }
            int a = x;
            int b = y;
            int most = wide ? 65535 : 255;
            return switch (o.op()) {
                case "+" -> a + b & most;
                case "-" -> a - b & most;
                case "*" -> a * b & most;
                case "/" -> b == 0 ? most : a / b;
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

    /** Whether a written number in it is larger than 255. */
    private static boolean large(Expr e) {
        return e instanceof Num n ? n.value() > 255 : e instanceof Op o && !logical(o) && (large(o.a()) || large(o.b()));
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
            if (known > 255) {
                throw new Problem(line, "range:" + known);
            }
            op("mov", "r" + r + ", " + known);
            return;
        }
        if (big(e)) {
            evalBig(e, r); // the low half is what fits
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
                    String bare = v.name().substring(v.name().indexOf('.') + 1); // a library puts its name in front
                    if (COURSE.containsKey(bare)) {
                        op("nav", "r" + r + ", " + COURSE.get(bare));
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
        if ((!(e instanceof Op) || !logical(e)) && big(e)) {
            evalBig(e, r);
            op("or", "r" + r + ", r" + (r + 1));
            op(when ? "jnz" : "jz", to);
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
        Integer b = constant(o.b());
        if (big(o.a()) || big(o.b())) {
            if (r > 4) {
                throw new Problem(line, "depth:");
            }
            evalBoth(o.a(), o.b(), r);
            compare(swap ? r + 2 : r, swap ? r : r + 2);
        } else if (b != null && !swap) {
            eval(o.a(), r);
            op("cmp", "r" + r + ", " + b);
        } else {
            eval(o.a(), r);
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
