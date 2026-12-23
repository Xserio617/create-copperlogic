package com.cem.create_circuit.logic;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ensures every built-in part and every example has full English and Turkish catalog entries. */
final class CatalogLangTest {

    private static final Pattern ENTRY = Pattern.compile("^\\s*\"([^\"]+)\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"\\s*,?\\s*$");

    @Test
    void everyPartAndExampleHasBothLanguages() throws IOException {
        Path langDir = Path.of("src/main/resources/assets/create_circuit/lang");
        Map<String, String> en = load(langDir.resolve("en_us.json"));
        Map<String, String> tr = load(langDir.resolve("tr_tr.json"));

        List<String> missing = new ArrayList<>();
        for (PartSpec spec : Parts.all()) {
            String id = spec.id();
            check(en, tr, "part.create_circuit." + id, missing);
            check(en, tr, "part.create_circuit." + id + ".desc", missing);
            check(en, tr, "catalog.create_circuit.part." + id + ".use", missing);
            check(en, tr, "catalog.create_circuit.part." + id + ".try", missing);
        }
        for (String id : Examples.ids()) {
            check(en, tr, "example.create_circuit." + id, missing);
            check(en, tr, "example.create_circuit." + id + ".desc", missing);
            check(en, tr, "catalog.create_circuit.ex." + id + ".setup", missing);
        }
        assertTrue(missing.isEmpty(), "Missing catalog translations: " + missing);
    }

    private static Map<String, String> load(Path file) throws IOException {
        Map<String, String> map = new HashMap<>();
        for (String line : Files.readAllLines(file)) {
            Matcher m = ENTRY.matcher(line);
            if (m.matches()) {
                map.put(m.group(1), m.group(2));
            }
        }
        return map;
    }

    private static void check(Map<String, String> en, Map<String, String> tr, String key, List<String> missing) {
        if (blank(en.get(key))) {
            missing.add("en_us:" + key);
        }
        if (blank(tr.get(key))) {
            missing.add("tr_tr:" + key);
        }
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }
}
