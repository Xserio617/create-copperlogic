package com.cem.create_circuit.logic.wrench;

import com.cem.create_circuit.logic.Design;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

/**
 * Copperlogic RPM: the commands about libraries. Those from the internet are called bolts. The place they
 * come from has {@code index.txt}, with one line {@code author/name version sha256 what it does} for every
 * version, and the texts as {@code author/name/version.wrench}. Everything this class says is
 * {@code key:detail|detail}; the key is a translation suffix.
 */
public final class Rpm {

    /** Gets a file from the place with the bolts; a path has only letters, numbers and - _ . / in it. */
    public interface Web {
        byte[] get(String path) throws IOException;
    }

    /** One version of a bolt in the index. */
    public record Bolt(String name, String version, String sha256, String about) {
    }

    private static final int MOST_FOUND = 30;

    private final Shelf shelf;
    private final Consumer<String> say;
    private final Web web;
    private final Executor background;
    private final Executor here;
    private boolean busy;

    /** {@code web} is null when downloads are switched off. It is used on {@code background}, all else happens on {@code here}. */
    public Rpm(Shelf shelf, Consumer<String> say, Web web, Executor background, Executor here) {
        this.shelf = shelf;
        this.say = say;
        this.web = web;
        this.background = background;
        this.here = here;
    }

    /**
     * {@code program} is what {@code save} keeps, {@code refresh} gives it the newest versions on the shelf
     * and {@code changed} runs whenever the shelf may have changed.
     */
    public void run(String line, String program, Runnable refresh, Runnable changed) {
        List<String> words = new ArrayList<>(List.of(line.strip().toLowerCase(Locale.ROOT).split("\\s+")));
        if (words.getFirst().equals("rpm")) {
            words.removeFirst();
        }
        String command = words.isEmpty() ? "help" : words.getFirst();
        String name = words.size() > 1 ? words.get(1).replace("\"", "") : "";
        String version = words.size() > 2 ? words.get(2) : "";
        try {
            switch (command) {
                case "", "help" -> help();
                case "list" -> list();
                case "save" -> save(name, program);
                case "search" -> online(() -> {
                    List<Bolt> index = index();
                    return () -> found(index, name);
                }, changed);
                case "bolt", "add", "install" -> {
                    if (name.isEmpty()) {
                        say.accept("name:" + command);
                    } else {
                        online(() -> bolt(name, version), changed);
                    }
                }
                case "unbolt", "remove" -> {
                    if (name.isEmpty()) {
                        say.accept("name:" + command);
                    } else {
                        say.accept((shelf.remove(name) ? "removed:" : "not_here:") + name);
                    }
                }
                case "update" -> {
                    if (web == null || shelf.all().stream().allMatch(l -> l.version().isEmpty())) {
                        refresh.run(); // nothing to ask the internet for
                    } else {
                        online(() -> update(refresh), changed);
                    }
                }
                default -> say.accept("unknown:" + command);
            }
        } catch (IOException e) {
            say.accept("disk:");
        }
        changed.run();
    }

    private void help() {
        for (String key : List.of("search", "bolt", "unbolt", "update", "list", "save")) {
            say.accept("help_" + key + ":");
        }
    }

    private void list() {
        List<Library> all = shelf.all();
        if (all.isEmpty()) {
            say.accept("empty:");
        }
        all.forEach(l -> say.accept("line:" + l.name() + " " + l.version()));
    }

    private void save(String name, String program) throws IOException {
        if (name.isEmpty()) {
            say.accept("name:save");
            return;
        }
        if (!Library.validName(name) || name.contains("/")) {
            say.accept("bad_name:" + name);
            return;
        }
        Wrench.Result r = Library.check(program);
        if (!r.ok()) {
            say.accept("wrong:" + r.errorLine() + "|" + r.error());
            return;
        }
        if (!Design.storable(program)) {
            say.accept("too_long:");
            return;
        }
        shelf.save(new Library(name, "", program));
        say.accept("saved:" + name);
    }

    // from the internet

    /** Work away from the game; what it returns is done back in it. */
    private interface Work {
        Runnable run() throws IOException;
    }

    /** What went wrong, in the words of this class. */
    private static final class Refused extends IOException {
        Refused(String message) {
            super(message);
        }
    }

    private void online(Work work, Runnable changed) {
        if (web == null) {
            say.accept("off:");
            return;
        }
        if (busy) {
            say.accept("busy:");
            return;
        }
        busy = true;
        background.execute(() -> {
            Runnable then;
            try {
                then = work.run();
            } catch (Refused e) {
                then = () -> say.accept(e.getMessage());
            } catch (IOException | RuntimeException e) {
                then = () -> say.accept("offline:");
            }
            Runnable last = then;
            here.execute(() -> {
                busy = false;
                last.run();
                changed.run();
            });
        });
    }

    private List<Bolt> index() throws IOException {
        return index(new String(web.get("index.txt"), StandardCharsets.UTF_8));
    }

    /** Lines that are not understood are left out, they may be for a later version of the mod. */
    public static List<Bolt> index(String text) {
        List<Bolt> out = new ArrayList<>();
        for (String line : text.split("\\R")) {
            String[] parts = line.strip().split("\\s+", 4);
            if (parts.length >= 3 && Library.validName(parts[0]) && parts[0].contains("/") && Library.validVersion(parts[1])
                    && parts[2].matches("[0-9a-f]{64}")) {
                out.add(new Bolt(parts[0], parts[1], parts[2], parts.length > 3 ? parts[3] : ""));
            }
        }
        return out;
    }

    private static Bolt newest(List<Bolt> index, String name) {
        return index.stream().filter(b -> b.name().equals(name)).max((a, b) -> Library.compare(a.version(), b.version())).orElse(null);
    }

    private void found(List<Bolt> index, String word) {
        List<Bolt> hits = index.stream().map(Bolt::name).distinct().sorted().map(n -> newest(index, n))
                .filter(b -> b.name().contains(word) || b.about().toLowerCase(Locale.ROOT).contains(word)).toList();
        hits.stream().limit(MOST_FOUND).forEach(b -> say.accept("line:" + b.name() + " " + b.version() + "  " + b.about()));
        if (hits.isEmpty()) {
            say.accept("nothing:" + word);
        } else if (hits.size() > MOST_FOUND) {
            say.accept("more:" + (hits.size() - MOST_FOUND));
        }
    }

    private Runnable bolt(String name, String version) throws IOException {
        List<Bolt> index = index();
        Bolt wanted = version.isEmpty() ? newest(index, name)
                : index.stream().filter(b -> b.name().equals(name) && b.version().equals(version)).findFirst().orElse(null);
        if (wanted == null) {
            throw new Refused("none:" + (name + " " + version).strip());
        }
        fetch(wanted);
        return () -> say.accept("bolted:" + wanted.name() + "|" + wanted.version());
    }

    private Runnable update(Runnable refresh) throws IOException {
        List<Bolt> index = index();
        List<Library> all = shelf.all();
        List<Bolt> fresh = new ArrayList<>();
        for (String name : all.stream().filter(l -> !l.version().isEmpty()).map(Library::name).distinct().toList()) {
            Bolt newest = newest(index, name);
            // the newest one comes first on the shelf
            String mine = all.stream().filter(l -> l.name().equals(name)).findFirst().orElseThrow().version();
            if (newest != null && Library.compare(mine, newest.version()) < 0) {
                fetch(newest);
                fresh.add(newest);
            }
        }
        return () -> {
            fresh.forEach(b -> say.accept("bolted:" + b.name() + "|" + b.version()));
            refresh.run();
        };
    }

    /** Only a text that is exactly the one in the index, and a library without mistakes, gets on the shelf. */
    private void fetch(Bolt bolt) throws IOException {
        byte[] bytes = web.get(bolt.name() + "/" + bolt.version() + ".wrench");
        String source = new String(bytes, StandardCharsets.UTF_8);
        if (!sha256(bytes).equals(bolt.sha256()) || !Design.storable(source) || !Library.check(source).ok()) {
            throw new Refused("damaged:" + bolt.name());
        }
        try {
            shelf.save(new Library(bolt.name(), bolt.version(), source));
        } catch (IOException e) {
            throw new Refused("disk:");
        }
    }

    public static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
