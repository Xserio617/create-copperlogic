package com.cem.create_circuit.client.guide;

import com.cem.create_circuit.logic.Compiler;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.Netlist;
import com.cem.create_circuit.logic.PartSpec;
import com.cem.create_circuit.logic.Parts;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The last chapters of the handbook explain every part, in both languages and with boards that work. */
final class AdvancedTest {

    private static List<Topic> all() {
        return Advanced.topics().values().stream().flatMap(List::stream).toList();
    }

    @Test
    void everyPartIsExplainedOnce() {
        List<String> explained = new ArrayList<>(all().stream().filter(Topic::isPart).map(t -> t.id).toList());
        for (PartSpec spec : Parts.all()) {
            if (!explained.remove(spec.id())) {
                explained.add("missing " + spec.id());
            }
        }
        assertEquals(List.of(), explained);
        Set<String> ids = new HashSet<>();
        assertEquals(List.of(), all().stream().map(t -> t.id).filter(id -> !ids.add(id)).toList(), "twice");
    }

    @Test
    void everyTextIsThere() throws IOException {
        for (String language : List.of("en_us", "tr_tr")) {
            String json = Files.readString(Path.of("src/main/resources/assets/create_circuit/lang/" + language + ".json"));
            assertEquals("", all().stream().flatMap(t -> t.keys.stream()).distinct().filter(k -> !json.contains('"' + k + "\": \"")
                    || json.contains('"' + k + "\": \"\"")).collect(Collectors.joining("\n")), language);
        }
    }

    @Test
    void everyBoardWorks() {
        for (Topic t : all()) {
            t.boards.forEach(b -> {
                Netlist n = Compiler.compile(b.get(), Examples.SOURCE);
                assertEquals(List.of(), n.issues.stream().filter(i -> i.level() == Netlist.Level.ERROR).toList(), t.id);
            });
            t.elements.stream().filter(Topic.Tried.class::isInstance).forEach(e -> ((Topic.Tried) e).table());
        }
    }
}
