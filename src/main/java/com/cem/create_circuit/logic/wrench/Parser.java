package com.cem.create_circuit.logic.wrench;

import com.cem.create_circuit.logic.Mail;
import com.cem.create_circuit.logic.wrench.Lexer.Kind;
import com.cem.create_circuit.logic.wrench.Lexer.Token;
import com.cem.create_circuit.logic.wrench.Node.*;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/** One command per line; blocks run until their {@code end}. */
final class Parser {

    private static final Token EOL = new Token(Kind.SYMBOL, "", 0, 0);
    private static final Set<String> SOURCES = Set.of("key", "random", "volts", "battery", "watts");
    static final Set<String> COMMANDS = new TreeSet<>(Set.of("output", "print", "wait", "stop", "power", "if", "else",
            "end", "while", "forever", "repeat", "define", "for", "list", "table", "big", "import", "break", "return", "send", "go"));
    private static final int MAX_NESTING = 32;
    /** Signs in one value and "else if" in one chain; far more than fits on a line or in a processor. */
    private static final int MAX_SIGNS = 200, MAX_CHAIN = 500;

    private final List<List<Token>> lines = new ArrayList<>();
    private final List<Define> defines = new ArrayList<>();
    private final List<Room> lists = new ArrayList<>();
    private final List<Table> tables = new ArrayList<>();
    private final List<Big> bigs = new ArrayList<>();
    private final List<Library.Import> imports = new ArrayList<>();
    /** Names of all defined commands, also of those further down. */
    private final Set<String> own = new HashSet<>();
    private List<Token> now = List.of();
    private int row = -1;
    private int col;
    private int nesting;
    /** Of values in brackets, counted apart from the blocks around them. */
    private int brackets;
    private int signs;
    private int chain;
    private int loops;
    private boolean inDefine;

    private Parser(String source) {
        for (String line : source.split("\n", -1)) {
            List<Token> tokens = new ArrayList<>(Lexer.tokens(line));
            tokens.removeIf(t -> t.kind() == Kind.COMMENT);
            lines.add(tokens);
            if (tokens.size() > 1 && tokens.get(0).is("define")) {
                own.add(tokens.get(1).text());
            }
        }
        for (List<Token> line : lines) {
            Token first = line.size() == 1 || !line.isEmpty() && line.get(0).is("big") ? line.get(0) : EOL;
            if (Lexer.STARTERS.contains(first.text()) && own.contains(first.text())) {
                line.set(0, new Token(Kind.NAME, first.text(), first.start(), first.end()));
            }
        }
    }

    static Program parse(String source) {
        Parser p = new Parser(source);
        List<Stmt> main = p.block(0, null);
        return new Program(main, p.defines, p.lists, p.tables, p.bigs, p.imports);
    }

    /** What one line asks for, or null when it is something else. */
    static Library.Import imported(String text, int line) {
        Parser p = new Parser(text);
        p.nextLine();
        p.row = line - 1;
        return p.accept("import") ? p.imported() : null;
    }

    /** {@code import "author/screen" 1.2 as s}, from behind the first word. */
    private Library.Import imported() {
        if (peek().kind() != Kind.TEXT) {
            throw unexpected();
        }
        String name = now.get(col++).text().toLowerCase(Locale.ROOT);
        if (!Library.validName(name)) {
            throw problem("library_word:" + name);
        }
        String version = "";
        if (peek().kind() == Kind.NUMBER) {
            version = now.get(col++).text();
            if (!Library.validVersion(version)) {
                throw problem("version:" + version);
            }
        }
        String as = accept("as") ? name() : Library.shortName(name);
        endOfLine();
        return new Library.Import(name, version, as, row + 1);
    }

    // lines

    private boolean nextLine() {
        do {
            row++;
        } while (row < lines.size() && lines.get(row).isEmpty());
        now = row < lines.size() ? lines.get(row) : List.of();
        col = 0;
        return row < lines.size();
    }

    private Token peek() {
        return col < now.size() ? now.get(col) : EOL;
    }

    private boolean accept(String word) {
        if (peek().is(word)) {
            col++;
            return true;
        }
        return false;
    }

    private Problem problem(String message) {
        return new Problem(row + 1, message);
    }

    /** What stands here instead of what was expected. */
    private Problem unexpected() {
        Token t = peek();
        if (t.kind() == Kind.BAD) {
            return problem(t.text().equals("\"") || t.text().equals("'") ? "quote:" : "char:" + t.text());
        }
        return t == EOL ? problem("unfinished:") : problem("unexpected:" + t.text());
    }

    private void expect(String word) {
        if (!accept(word)) {
            throw peek().kind() == Kind.BAD ? unexpected() : problem("expected:" + word);
        }
    }

    private void endOfLine() {
        if (peek() != EOL) {
            throw unexpected();
        }
    }

    // commands

    /**
     * Reads commands up to {@code end}, which it leaves consumed; {@code else} stays for the caller.
     * {@code opener} is null for the program itself.
     */
    private List<Stmt> block(int openedAt, String opener) {
        List<Stmt> out = new ArrayList<>();
        if (++nesting > MAX_NESTING) {
            throw problem("nested:");
        }
        while (nextLine()) {
            if (opener != null && peek().is("else") && opener.equals("if")) {
                nesting--;
                return out;
            }
            if (accept("end")) {
                if (opener == null) {
                    throw problem("extra_end:");
                }
                endOfLine();
                nesting--;
                return out;
            }
            if (accept("define")) {
                if (peek().is("=")) {
                    throw problem("reserved:define");
                }
                if (opener != null) {
                    throw problem("define_inside:");
                }
                define();
            } else if (peek().is("list") || peek().is("table") || peek().is("big") || peek().is("import")) {
                if (opener != null) {
                    throw problem("outside:" + peek().text());
                }
                if (accept("import")) {
                    imports.add(imported());
                } else if (accept("big")) {
                    big(out);
                } else if (peek().is("list")) {
                    list();
                } else {
                    table();
                }
            } else {
                out.add(command());
            }
        }
        if (opener != null) {
            throw new Problem(openedAt, "no_end:" + opener);
        }
        nesting--;
        return out;
    }

    private void define() {
        int line = row + 1;
        String name = name();
        List<String> takes = new ArrayList<>();
        Set<String> big = new HashSet<>();
        boolean brackets = accept("(");
        if (peek() != EOL && !peek().is(")")) {
            do {
                boolean wide = accept("big");
                String value = name();
                if (wide) {
                    big.add(value);
                }
                if (takes.contains(value)) {
                    throw problem("twice:" + value);
                }
                takes.add(value);
            } while (accept(","));
        }
        if (brackets) {
            expect(")");
        }
        endOfLine();
        inDefine = true;
        defines.add(new Define(name, takes, big, line, block(line, "define")));
        inDefine = false;
    }

    /** {@code big a, b = 1000}; a first value is stored where the line stands. */
    private void big(List<Stmt> out) {
        do {
            String name = name();
            bigs.add(new Big(name, row + 1));
            if (accept("=")) {
                out.add(new Stmt(row + 1, new Assign(name, expr())));
            }
        } while (accept(","));
        endOfLine();
    }

    /** A value that is known already and has to fit one place of RAM; null when it is not known. */
    private Integer small() {
        Integer value = CodeGen.constant(expr());
        if (value != null && value > 255) {
            throw problem("range:" + value);
        }
        return value;
    }

    private void list() {
        col++;
        String name = name();
        Integer size = small();
        endOfLine();
        if (size == null || size == 0) {
            throw problem("list_size:" + name);
        }
        lists.add(new Room(name, size, row + 1));
    }

    /** The values may go on in the next line after a comma. */
    private void table() {
        col++;
        int line = row + 1;
        String name = name();
        expect("=");
        List<Integer> values = new ArrayList<>();
        do {
            if (peek() == EOL && !values.isEmpty()) {
                nextLine();
            }
            if (peek().kind() == Kind.TEXT) {
                peek().text().chars().forEach(c -> values.add(c & 255));
                col++;
            } else {
                Integer value = small();
                if (value == null) {
                    throw problem("constant:");
                }
                values.add(value);
            }
        } while (accept(","));
        endOfLine();
        if (values.isEmpty()) {
            throw problem("unfinished:");
        }
        tables.add(new Table(name, values, line));
    }

    private List<Stmt> loop(int line, String opener) {
        loops++;
        List<Stmt> body = block(line, opener);
        loops--;
        return body;
    }

    private String name() {
        Token t = peek();
        if (t.kind() == Kind.KEYWORD) {
            throw problem("reserved:" + t.text());
        }
        if (t.kind() != Kind.NAME) {
            throw unexpected();
        }
        if (t.text().indexOf('.') >= 0) {
            throw problem("dot:" + t.text());
        }
        col++;
        return t.text();
    }

    private Stmt command() {
        int line = row + 1;
        Token t = peek();
        if (t.kind() == Kind.NAME) {
            col++;
            if (accept("=")) {
                Expr value = expr();
                endOfLine();
                return new Stmt(line, new Assign(t.text(), value));
            }
            if (accept("[")) {
                Expr at = expr();
                expect("]");
                expect("=");
                Expr value = expr();
                endOfLine();
                return new Stmt(line, new Put(t.text(), at, value));
            }
            if (peek() != EOL && !own.contains(t.text()) && (t.text().equals("send") || t.text().equals("go"))) {
                Body body = t.text().equals("send") ? send() : go();
                endOfLine();
                return new Stmt(line, body);
            }
            if (peek() != EOL && !own.contains(t.text()) && t.text().indexOf('.') < 0) {
                // "prnt x" is a misspelled command, not a call
                Set<String> known = new TreeSet<>(COMMANDS);
                known.addAll(own);
                throw new Problem(line, CodeGen.hint("word", t.text(), known));
            }
            Call call = new Call(t.text(), arguments(), line);
            endOfLine();
            return new Stmt(line, call);
        }
        if (t.kind() != Kind.KEYWORD) {
            throw unexpected();
        }
        col++;
        if (peek().is("=")) {
            throw new Problem(line, "reserved:" + t.text());
        }
        Body body = switch (t.text()) {
            case "output" -> {
                int port = port(3);
                expect("=");
                yield new Output(port, expr());
            }
            case "print" -> print();
            case "wait" -> waiting();
            case "stop" -> new Stop();
            case "power" -> {
                boolean on = accept("on");
                if (!on) {
                    expect("off");
                }
                yield new Power(on);
            }
            case "if" -> condition(line);
            case "while" -> {
                Expr c = expr();
                accept("do");
                endOfLine();
                yield new While(c, loop(line, "while"));
            }
            case "forever" -> {
                endOfLine();
                yield new While(new Num(1), loop(line, "forever"));
            }
            case "repeat" -> {
                Expr n = expr();
                if (!accept("times")) {
                    accept("time");
                }
                endOfLine();
                yield new Repeat(n, loop(line, "repeat"));
            }
            case "for" -> {
                String name = name();
                expect("=");
                Expr from = expr();
                boolean down = accept("down");
                expect("to");
                Expr to = expr();
                Expr step = accept("step") ? expr() : null;
                if (step != null && Integer.valueOf(0).equals(CodeGen.constant(step))) {
                    throw problem("step:");
                }
                endOfLine();
                yield new For(name, from, to, step, down, loop(line, "for"));
            }
            case "break" -> {
                if (loops == 0) {
                    throw problem("break_outside:");
                }
                yield new Break();
            }
            case "return" -> {
                if (!inDefine) {
                    throw problem("return_outside:");
                }
                yield new Return(peek() == EOL ? null : expr());
            }
            case "else" -> throw new Problem(line, "extra_else:");
            default -> {
                if (peek().is("=")) {
                    throw new Problem(line, "reserved:" + t.text());
                }
                throw new Problem(line, "unexpected:" + t.text());
            }
        };
        endOfLine();
        return new Stmt(line, body);
    }

    /** {@code send 3, x}; the channel comes first, as in {@code output 0 = x}. */
    private Send send() {
        int start = col;
        if (accept("(")) {
            int channel = port(Mail.CHANNELS);
            expect(",");
            Expr value = expr();
            if (accept(")") && peek() == EOL) {
                return new Send(channel, value);
            }
            col = start;
        }
        int channel = port(Mail.CHANNELS);
        expect(",");
        return new Send(channel, expr());
    }

    /** {@code go 120, 64, -300}, with or without brackets. */
    private Go go() {
        boolean bracket = accept("(");
        int x = place();
        expect(",");
        int y = place();
        expect(",");
        int z = place();
        if (bracket) {
            expect(")");
        }
        return new Go(x, y, z);
    }

    /** A whole number that may be large and below zero. */
    private int place() {
        boolean minus = accept("-");
        Token t = peek();
        if (t.kind() != Kind.NUMBER) {
            throw t.kind() == Kind.BAD || t == EOL ? unexpected() : problem("place:");
        }
        col++;
        try {
            int v = Integer.parseInt(t.text());
            if (v <= Short.MAX_VALUE) {
                return minus ? -v : v;
            }
        } catch (NumberFormatException e) {
            // too long or not a number
        }
        throw problem("place:");
    }

    /** {@code beep 3, 5} and {@code beep(3, 5)} mean the same. */
    private List<Expr> arguments() {
        if (peek() == EOL) {
            return List.of();
        }
        int start = col;
        int depth = brackets;
        if (accept("(")) {
            try {
                List<Expr> inside = bracketed();
                if (peek() == EOL) {
                    return inside;
                }
            } catch (Problem e) {
                // the bracket belongs to the first value, as in beep (a + b) * 2
            }
            col = start;
            brackets = depth;
        }
        return values();
    }

    private List<Expr> values() {
        List<Expr> out = new ArrayList<>();
        do {
            out.add(expr());
        } while (accept(","));
        return out;
    }

    /** Values up to the closing bracket; the opening one is read already. */
    private List<Expr> bracketed() {
        if (accept(")")) {
            return List.of();
        }
        List<Expr> out = values();
        expect(")");
        return out;
    }

    private If condition(int line) {
        Expr c = expr();
        accept("then");
        endOfLine();
        List<Stmt> yes = block(line, "if");
        List<Stmt> no = List.of();
        if (accept("else")) {
            if (accept("if")) {
                // "else if" shares the end of the first if
                int at = row + 1;
                if (++chain > MAX_CHAIN) {
                    throw problem("nested:");
                }
                no = List.of(new Stmt(at, condition(at)));
                chain--;
            } else {
                endOfLine();
                no = block(line, "else");
            }
        }
        return new If(c, yes, no);
    }

    private Print print() {
        List<Item> items = new ArrayList<>();
        do {
            if (peek().kind() == Kind.TEXT) {
                items.add(new Item(peek().text(), null, false));
                col++;
            } else if (accept("line")) {
                items.add(new Item("\n", null, false));
            } else if (accept("letter")) {
                items.add(new Item(null, expr(), true));
            } else {
                items.add(new Item(null, expr(), false));
            }
        } while (accept(","));
        return new Print(items);
    }

    private Wait waiting() {
        if (peek() == EOL) {
            return new Wait(new Num(1), false);
        }
        Expr n = expr();
        boolean seconds = accept("second") || accept("seconds");
        if (!seconds && !accept("tick") && !accept("ticks")) {
            throw peek() == EOL ? problem("wait_unit:") : unexpected();
        }
        return new Wait(n, seconds);
    }

    private int port(int count) {
        Token t = peek();
        if (t.kind() == Kind.NUMBER) {
            int n = number(t.text());
            if (n < count) {
                col++;
                return n;
            }
        }
        throw t.kind() == Kind.BAD ? unexpected() : problem("port:" + (count - 1));
    }

    // values

    private Expr expr() {
        if (brackets == 0) {
            signs = 0;
        }
        if (++brackets > MAX_NESTING) {
            throw problem("depth:");
        }
        Expr a = and();
        while (accept("or")) {
            a = op("or", a, and());
        }
        brackets--;
        return a;
    }

    private Op op(String sign, Expr a, Expr b) {
        if (++signs > MAX_SIGNS) {
            throw problem("depth:");
        }
        return new Op(sign, a, b);
    }

    private Expr and() {
        Expr a = not();
        while (accept("and")) {
            a = op("and", a, not());
        }
        return a;
    }

    private Expr not() {
        boolean flip = false;
        while (accept("not")) {
            flip = !flip;
        }
        return flip ? new Not(comparison()) : comparison();
    }

    private Expr comparison() {
        Expr a = sum();
        for (String op : List.of("<=", ">=", "==", "!=", "<", ">", "=")) {
            if (accept(op)) {
                Expr b = sum();
                return new Op(op.equals("=") ? "==" : op, a, b);
            }
        }
        return a;
    }

    private Expr sum() {
        Expr a = product();
        while (true) {
            if (accept("+")) {
                a = op("+", a, product());
            } else if (accept("-")) {
                a = op("-", a, product());
            } else {
                return a;
            }
        }
    }

    private Expr product() {
        Expr a = atom();
        while (true) {
            if (accept("*")) {
                a = op("*", a, atom());
            } else if (accept("/")) {
                a = op("/", a, atom());
            } else if (accept("mod")) {
                a = op("mod", a, atom());
            } else {
                return a;
            }
        }
    }

    private Expr atom() {
        Token t = peek();
        if (t.kind() == Kind.NUMBER) {
            col++;
            return new Num(number(t.text()));
        }
        if (t.kind() == Kind.NAME) {
            col++;
            boolean count = t.text().equals("waiting");
            if (peek().is("(") && !own.contains(t.text()) && (count || t.text().equals("receive"))) {
                col++;
                int channel = port(Mail.CHANNELS);
                expect(")");
                return new Line(channel, count);
            }
            if (accept("(")) {
                return new Result(new Call(t.text(), bracketed(), row + 1));
            }
            if (accept("[")) {
                Expr at = expr();
                expect("]");
                return new Index(t.text(), at, row + 1);
            }
            return new Var(t.text(), row + 1);
        }
        if (accept("(")) {
            Expr e = expr();
            expect(")");
            return e;
        }
        if (accept("input")) {
            return new Source("input" + port(2));
        }
        if (t.kind() == Kind.KEYWORD && SOURCES.contains(t.text())) {
            col++;
            return new Source(t.text());
        }
        if (t.is("-")) {
            throw problem("negative:");
        }
        if (t.kind() == Kind.TEXT) {
            throw problem("text_value:");
        }
        throw unexpected();
    }

    private int number(String s) {
        int v;
        try {
            v = s.startsWith("0x") ? Integer.parseInt(s.substring(2), 16)
                    : s.startsWith("0b") ? Integer.parseInt(s.substring(2), 2) : Integer.parseInt(s);
        } catch (NumberFormatException e) {
            boolean big = s.chars().allMatch(c -> c >= '0' && c <= '9');
            throw problem((big ? "range:" : "number:") + s);
        }
        if (v > 65535) {
            throw problem("range:" + s);
        }
        return v;
    }
}
