package com.cem.create_circuit.logic.wrench;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record Library(String name, String version, String source) {

    private static final String MARK = "#%library ";
    private static final Pattern HEAD = Pattern.compile("(?:^|\\n)#%library (\\S+) ?(\\S*)(?:\\n|$)");
    private static final Pattern NAME = Pattern.compile("(?:[a-z0-9][a-z0-9-]{0,38}/)?[a-z][a-z0-9_]{0,23}");
    private static final Pattern VERSION = Pattern.compile("\\d{1,4}(\\.\\d{1,4}){0,2}");

    private static final Set<String> SIZES = Set.of("big", "text", "memory", "variables");

    public static boolean validName(String name) {
        return NAME.matcher(name).matches();
    }

    public static boolean validVersion(String version) {
        return VERSION.matcher(version).matches();
    }

    static String shortName(String name) {
        return name.substring(name.indexOf('/') + 1);
    }

    public String about() {
        String first = source.stripLeading().split("\n", 2)[0].strip();
        return first.startsWith("#") ? first.substring(1).strip() : "";
    }

    public boolean fits(Import wanted) {
        return name.equals(wanted.name()) && (wanted.version().isEmpty() || version.equals(wanted.version()));
    }

    public record Import(String name, String version, String as, int line) {
    }

    public static List<Import> imports(String program) {
        List<Import> out = new ArrayList<>();
        String[] lines = main(program).split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            try {
                Import wanted = Parser.imported(lines[i], i + 1);
                if (wanted != null) {
                    out.add(wanted);
                }
            } catch (Node.Problem e) {
                // ##the-compiler-tells
            }
        }
        return out;
    }

    public static String main(String text) {
        Matcher m = HEAD.matcher(text);
        return m.find() ? text.substring(0, m.start()) : text;
    }

    public static List<Library> in(String text) {
        List<Library> out = new ArrayList<>();
        Matcher m = HEAD.matcher(text);
        boolean more = m.find();
        while (more) {
            String name = m.group(1);
            String version = m.group(2);
            int from = m.end();

            more = m.find(Math.max(0, from - 1));
            out.add(new Library(name, version, text.substring(from, more ? Math.max(from, m.start()) : text.length())));
        }
        return out;
    }

    public static String join(String program, List<Library> libraries) {
        StringBuilder out = new StringBuilder(program);
        for (Library l : libraries) {
            out.append('\n').append(MARK).append(l.name).append(l.version.isEmpty() ? "" : " " + l.version).append('\n').append(l.source);
        }
        return out.toString();
    }

    public static int compare(String a, String b) {
        String[] x = a.split("\\."), y = b.split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int by = Integer.compare(part(x, i), part(y, i));
            if (by != 0) {
                return by;
            }
        }
        return 0;
    }

    private static int part(String[] version, int i) {
        return i < version.length && !version[i].isEmpty() ? Integer.parseInt(version[i]) : 0;
    }

    public static Wrench.Result check(String source) {
        try {
            if (HEAD.matcher(source).find()) {
                throw new Node.Problem(1, "library_import:");
            }
            try {
                read(source, false);
            } catch (Node.Problem narrow) {
                try {
                    read(source, true);
                } catch (Node.Problem both) {
                    throw narrow;
                }
            }
            return new Wrench.Result("", new byte[0], 0, new int[0], List.of(), 0, null, false);
        } catch (Node.Problem e) {
            return new Wrench.Result("", new byte[0], 0, new int[0], List.of(), Math.max(1, e.line), e.getMessage(), false);
        }
    }

    static Node.Program read(String source, boolean wide) {
        Node.Program p = Parser.parse(source, wide);
        if (!p.imports().isEmpty()) {
            throw new Node.Problem(p.imports().getFirst().line(), "library_import:");
        }
        for (Node.Stmt s : p.main()) {
            if (!(s.body() instanceof Node.Assign) && !(s.body() instanceof Node.Put)) {
                throw new Node.Problem(s.line(), "library_line:");
            }
        }
        if (p.defines().isEmpty()) {
            throw new Node.Problem(1, "library_empty:");
        }
        try {
            CodeGen.generate(p, source, wide);
        } catch (Node.Problem e) {
            if (!SIZES.contains(e.getMessage().substring(0, e.getMessage().indexOf(':')))) {
                throw e;
            }
        }
        return p;
    }
}
