package com.cem.create_circuit.logic.wrench;

import com.cem.create_circuit.logic.wrench.Node.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Adds to a program the commands it uses from its libraries, and what those need. Every name of a library
 * gets the name of the library and a dot in front, so it never meets one of the program. What comes from a
 * library has line 0.
 */
final class Linker {

    private final Map<String, Module> modules = new HashMap<>();

    private Linker() {
    }

    static Program link(Program program, List<Library> libraries) {
        Linker linker = new Linker();
        List<Module> order = new ArrayList<>();
        for (Library.Import wanted : program.imports()) {
            Library library = libraries.stream().filter(l -> l.fits(wanted)).findFirst().orElseThrow(() ->
                    new Problem(wanted.line(), "library:" + wanted.name() + (wanted.version().isEmpty() ? "" : " " + wanted.version())));
            Module module;
            try {
                module = new Module(wanted.as(), Library.read(library.source()));
            } catch (Problem e) {
                throw new Problem(wanted.line(), "library_bad:" + wanted.name() + "|" + e.line);
            }
            if (linker.modules.put(wanted.as(), module) != null) {
                throw new Problem(wanted.line(), "used:" + wanted.as());
            }
            order.add(module);
        }

        Walker own = linker.new Outside();
        List<Stmt> main = own.block(program.main());
        List<Define> defines = new ArrayList<>(program.defines().stream().map(own::define).toList());
        List<Stmt> first = new ArrayList<>();
        List<Room> lists = new ArrayList<>(program.lists());
        List<Table> tables = new ArrayList<>(program.tables());
        List<Big> bigs = new ArrayList<>(program.bigs());
        for (Module m : order) {
            m.collect();
            m.program.defines().stream().filter(d -> m.done.containsKey(d.name())).forEach(d -> defines.add(m.done.get(d.name())));
            m.program.main().stream().filter(m.starts::containsKey).forEach(s -> first.add(m.starts.get(s)));
            m.program.lists().stream().filter(l -> m.names.contains(l.name())).forEach(l -> lists.add(new Room(m.full(l.name()), l.size(), 0)));
            m.program.tables().stream().filter(t -> m.names.contains(t.name())).forEach(t -> tables.add(new Table(m.full(t.name()), t.values(), 0)));
            m.program.bigs().stream().filter(b -> m.names.contains(b.name())).forEach(b -> bigs.add(new Big(m.full(b.name()), 0)));
        }
        first.addAll(main);
        return new Program(first, defines, lists, tables, bigs, program.imports());
    }

    /** The program itself: it may only use commands of a library, never its names. */
    private final class Outside extends Walker {

        @Override
        String name(String name, int line) {
            if (name.indexOf('.') >= 0) {
                throw new Problem(line, "library_name:" + name);
            }
            return name;
        }

        @Override
        String call(String name, int line) {
            int dot = name.indexOf('.');
            if (dot < 0) {
                return name;
            }
            Module m = modules.get(name.substring(0, dot));
            if (m == null) {
                throw new Problem(line, "no_import:" + name.substring(0, dot));
            }
            String command = name.substring(dot + 1);
            Set<String> known = new TreeSet<>();
            m.program.defines().forEach(d -> known.add(m.full(d.name())));
            if (!known.contains(name)) {
                throw new Problem(line, CodeGen.hint("word", name, known));
            }
            m.calls.add(command);
            return name;
        }

        @Override
        int line(int line) {
            return line;
        }
    }

    private static final class Module extends Walker {
        final String prefix;
        final Program program;
        /** Commands and other names that are used, and what became of the commands and first values so far. */
        final Set<String> calls = new HashSet<>();
        final Set<String> names = new HashSet<>();
        final Map<String, Define> done = new HashMap<>();
        final Map<Stmt, Stmt> starts = new IdentityHashMap<>();

        Module(String prefix, Program program) {
            this.prefix = prefix;
            this.program = program;
        }

        String full(String name) {
            return prefix + "." + name;
        }

        @Override
        String name(String name, int line) {
            names.add(name);
            return full(name);
        }

        @Override
        String call(String name, int line) {
            calls.add(name);
            return full(name);
        }

        @Override
        int line(int line) {
            return 0;
        }

        /** Follows every command that is used to what it uses. */
        void collect() {
            int before;
            do {
                before = done.size() + starts.size();
                for (Define d : program.defines()) {
                    if (calls.contains(d.name()) && !done.containsKey(d.name())) {
                        done.put(d.name(), define(d));
                    }
                }
                for (Stmt s : program.main()) {
                    String name = s.body() instanceof Assign a ? a.name() : ((Put) s.body()).name();
                    if (names.contains(name) && !starts.containsKey(s)) {
                        starts.put(s, stmt(s));
                    }
                }
            } while (done.size() + starts.size() > before);
        }
    }

    /** Copies a tree with other names. */
    private abstract static class Walker {
        private Set<String> takes = Set.of();

        abstract String name(String name, int line);

        abstract String call(String name, int line);

        abstract int line(int line);

        private String place(String name, int line) {
            return takes.contains(name) ? name : name(name, line);
        }

        Define define(Define d) {
            takes = new HashSet<>(d.takes());
            Define out = new Define(call(d.name(), d.line()), d.takes(), d.big(), line(d.line()), block(d.body()));
            takes = Set.of();
            return out;
        }

        List<Stmt> block(List<Stmt> body) {
            return body.stream().map(this::stmt).toList();
        }

        Stmt stmt(Stmt s) {
            int at = s.line();
            return new Stmt(line(at), switch (s.body()) {
                case Assign a -> new Assign(place(a.name(), at), expr(a.value()));
                case Put p -> new Put(place(p.name(), at), expr(p.at()), expr(p.value()));
                case Output o -> new Output(o.port(), expr(o.value()));
                case Print p -> new Print(p.items().stream().map(i -> new Item(i.text(), expr(i.value()), i.letter())).toList());
                case If i -> new If(expr(i.condition()), block(i.yes()), block(i.no()));
                case While w -> new While(expr(w.condition()), block(w.body()));
                case Repeat r -> new Repeat(expr(r.count()), block(r.body()));
                case For f -> new For(place(f.name(), at), expr(f.from()), expr(f.to()), expr(f.step()), f.down(), block(f.body()));
                case Wait w -> new Wait(expr(w.count()), w.seconds());
                case Call c -> called(c);
                case Return r -> new Return(expr(r.value()));
                case Send t -> new Send(t.channel(), expr(t.value()));
                case Break b -> b;
                case Power p -> p;
                case Stop t -> t;
                case Go g -> g;
            });
        }

        private Call called(Call c) {
            return new Call(call(c.name(), c.line()), c.args().stream().map(this::expr).toList(), line(c.line()));
        }

        private Expr expr(Expr e) {
            return switch (e) {
                case null -> null;
                case Var v -> new Var(place(v.name(), v.line()), line(v.line()));
                case Op o -> new Op(o.op(), expr(o.a()), expr(o.b()));
                case Not n -> new Not(expr(n.a()));
                case Index i -> new Index(place(i.name(), i.line()), expr(i.at()), line(i.line()));
                case Result r -> new Result(called(r.call()));
                default -> e;
            };
        }
    }
}
