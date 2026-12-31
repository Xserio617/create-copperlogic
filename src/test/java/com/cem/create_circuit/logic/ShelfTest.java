package com.cem.create_circuit.logic;

import com.cem.create_circuit.logic.wrench.Library;
import com.cem.create_circuit.logic.wrench.Rpm;
import com.cem.create_circuit.logic.wrench.Shelf;
import com.cem.create_circuit.logic.wrench.Wrench;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The libraries on this computer and the commands for them. */
class ShelfTest {

    private static final String BEEP = "# Beeps\ndefine beep\noutput 0 = 1\nend";

    @TempDir
    Path folder;

    /** The internet: path to file. */
    private final Map<String, String> files = new HashMap<>();
    private Rpm.Web web;
    private final List<String> said = new ArrayList<>();

    private String run(String line, String program) {
        said.clear();
        new Rpm(new Shelf(folder), said::add, web, Runnable::run, Runnable::run).run(line, program, () -> said.add("refreshed"), () -> {
        });
        return String.join(" ", said);
    }

    @Test
    void theShelfKeepsWhatItIsGiven() throws IOException {
        Shelf shelf = new Shelf(folder.resolve("new/one"));
        assertEquals(List.of(), shelf.all());
        Library own = new Library("beep", "", BEEP);
        Library older = new Library("xserio/screen", "1.9", BEEP);
        Library newer = new Library("xserio/screen", "1.10", BEEP);
        for (Library l : List.of(older, own, newer)) {
            shelf.save(l);
        }
        assertEquals(List.of(own, newer, older), shelf.all());
        assertEquals(newer, shelf.find(Library.imports("import \"xserio/screen\"").getFirst()));
        assertEquals(older, shelf.find(Library.imports("import \"xserio/screen\" 1.9").getFirst()));
        assertThrows(IllegalArgumentException.class, () -> shelf.save(new Library("../out", "", BEEP)));
        assertThrows(IllegalArgumentException.class, () -> shelf.save(new Library("a/b", "../../1", BEEP)));
        assertTrue(shelf.remove("xserio/screen"));
        assertEquals(List.of(own), shelf.all());
    }

    @Test
    void filesThatDoNotBelongAreLeftOut() throws IOException {
        Files.writeString(folder.resolve("Bad Name.wrench"), BEEP);
        Files.writeString(folder.resolve("note.txt"), BEEP);
        Files.write(folder.resolve("bytes.wrench"), new byte[]{(byte) 0xFF, (byte) 0xFE, 0});
        Files.createDirectories(folder.resolve("a/b/c/d"));
        Files.writeString(folder.resolve("a/b/latest.wrench"), BEEP);
        Files.writeString(folder.resolve("ok.wrench"), BEEP.replace("\n", "\r\n"));
        assertEquals(List.of(new Library("ok", "", BEEP)), new Shelf(folder).all());
    }

    @Test
    void commandsWork() throws IOException {
        assertEquals("empty:", run("rpm list", ""));
        assertEquals("saved:beep", run("rpm save Beep", BEEP));
        assertEquals("line:beep ", run("list", ""));
        assertEquals("name:save", run("rpm save", BEEP));
        assertEquals("bad_name:a/b", run("rpm save a/b", BEEP));
        assertEquals("wrong:1|library_line:", run("rpm save x", "print 1"));
        assertEquals("unknown:dance", run("rpm dance", ""));
        assertEquals("refreshed", run("rpm update", ""));
        assertTrue(run("rpm", "").startsWith("help_"));
        assertTrue(run("", "").startsWith("help_"));
        assertEquals("not_here:beeep", run("rpm remove beeep", ""));
        assertEquals("removed:beep", run("rpm unbolt beep", ""));
        assertEquals("empty:", run("rpm list", ""));
        assertTrue(Files.exists(folder.resolve("beep.wrench.old")), "nobody else has the player's own library");
    }

    private void online(String... bolts) {
        web = path -> {
            if (!files.containsKey(path)) {
                throw new IOException("404");
            }
            return files.get(path).getBytes(StandardCharsets.UTF_8);
        };
        StringBuilder index = new StringBuilder("something new\n");
        for (String b : bolts) {
            String text = BEEP + "\n# " + b;
            files.put(b.replace(' ', '/') + ".wrench", text);
            index.append(b).append(' ').append(Rpm.sha256(text.getBytes(StandardCharsets.UTF_8))).append(" Beeps loud\n");
        }
        files.put("index.txt", index.toString());
    }

    @Test
    void boltsComeFromTheInternet() {
        assertEquals("off:", run("rpm bolt a/beep", ""));
        online("a/beep 1.9", "a/beep 1.10", "b/horn 2");
        assertEquals("line:a/beep 1.10  Beeps loud line:b/horn 2  Beeps loud", run("rpm search", ""));
        assertEquals("line:b/horn 2  Beeps loud", run("rpm search horn", ""));
        assertEquals("nothing:door", run("rpm search door", ""));
        assertEquals("bolted:a/beep|1.9", run("rpm bolt a/beep 1.9", ""));
        assertEquals("bolted:a/beep|1.10 refreshed", run("rpm update", ""));
        assertEquals("refreshed", run("rpm update", ""));
        assertEquals("line:a/beep 1.10 line:a/beep 1.9", run("rpm list", ""));
        assertEquals("bolted:b/horn|2", run("rpm add \"b/horn\"", ""));
        assertEquals("none:a/beep 3", run("rpm bolt a/beep 3", ""));
        assertEquals("none:beep", run("rpm bolt beep", ""));
        assertEquals("name:bolt", run("rpm bolt", ""));
        assertEquals("removed:a/beep", run("rpm unbolt a/beep", ""));
    }

    @Test
    void whatIsNotRightStaysOut() {
        online("a/beep 1.0", "a/horn 1.0");
        files.put("a/beep/1.0.wrench", BEEP + "\n# changed");
        assertEquals("damaged:a/beep", run("rpm bolt a/beep", ""));
        files.remove("a/horn/1.0.wrench");
        assertEquals("offline:", run("rpm bolt a/horn", ""));
        files.put("a/horn/1.0.wrench", "print 1");
        files.put("index.txt", "a/horn 1.0 " + Rpm.sha256("print 1".getBytes(StandardCharsets.UTF_8)) + "\n../../x 1 " + "0".repeat(64));
        assertEquals("damaged:a/horn", run("rpm bolt a/horn", ""), "not a library");
        assertEquals("none:../../x", run("rpm bolt ../../x", ""));
        files.clear();
        assertEquals("offline:", run("rpm search", ""));
        assertEquals("empty:", run("rpm list", ""));
    }

    /** The bolts that will be offered: whole, in the index and without mistakes. */
    @Test
    void ourBoltsAreRight() throws IOException {
        Path place = Path.of("bolts");
        List<Rpm.Bolt> index = Rpm.index(Files.readString(place.resolve("index.txt")));
        try (Stream<Path> all = Files.walk(place)) {
            assertEquals(all.filter(p -> p.toString().endsWith(".wrench")).count(), index.size());
        }
        for (Rpm.Bolt b : index) {
            String text = Files.readString(place.resolve(b.name()).resolve(b.version() + ".wrench")).replace("\r", "");
            assertEquals(b.sha256(), Rpm.sha256(text.getBytes(StandardCharsets.UTF_8)), b.name());
            assertEquals(b.about(), new Library(b.name(), b.version(), text).about());
            Wrench.Result r = Library.check(text);
            assertTrue(r.ok(), () -> b.name() + " " + r.errorLine() + ": " + r.error());
        }
    }

    @Test
    void ourBoltsWork() throws IOException {
        Library math = new Library("xserio/math", "1.0", Files.readString(Path.of("bolts/xserio/math/1.0.wrench")).replace("\r", ""));
        Library screen = new Library("xserio/screen", "1.0", Files.readString(Path.of("bolts/xserio/screen/1.0.wrench")).replace("\r", ""));
        String program = """
                import "xserio/math"
                import "xserio/screen" 1.0
                print "OLD"
                screen.clear
                print math.min(300, 40), " ", math.max(300, 40), " ", math.limit(5, 10, 900), " "
                print math.apart(3, 1000), " ", math.root(1000), " ", math.root(65535), line
                screen.bar 500, 1000, 8
                screen.spaces 2
                screen.clock 75
                screen.spaces 1
                screen.clock 3605""";
        Wrench.Result r = Wrench.compile(Library.join(program, List.of(math, screen)));
        assertTrue(r.ok(), () -> r.errorLine() + ": " + r.error());
        Tracer t = new Tracer(r);
        for (int i = 0; i < 100 && !t.halted(); i++) {
            t.next();
        }
        assertEquals("40 300 10 997 31 255", t.text().get(0));
        assertEquals("####----  1:15 60:05", t.text().get(1));
    }
}
