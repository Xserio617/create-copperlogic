package com.cem.create_circuit;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pictures, models, sounds and texts that the game would only miss when somebody looks or listens. */
final class AssetsTest {

    private static final Path ASSETS = Path.of("src/main/resources/assets/create_circuit"), JAVA = Path.of("src/main/java");
    private static final String OWN = "create_circuit:";
    private static final Pattern HOLE = Pattern.compile("%(\\d+\\$)?[sd]");

    // ---- sounds

    @Test
    void everySoundIsRegisteredListedAndSubtitled() throws IOException {
        JsonObject listed = json(ASSETS.resolve("sounds.json"));
        Set<String> registered = new TreeSet<>();
        found(Files.readString(JAVA.resolve("com/cem/create_circuit/Reg.java")), "= sound\\(\"([a-z_]+)\"\\)").forEach(m -> registered.add("machine." + m.group(1)));
        assertTrue(registered.size() >= 8, "found only " + registered);
        assertEquals(registered, new TreeSet<>(listed.keySet()), "registered and listed in sounds.json");
        List<String> wrong = new ArrayList<>();
        Set<String> used = new TreeSet<>();
        for (String id : listed.keySet()) {
            JsonObject sound = listed.getAsJsonObject(id);
            for (String language : List.of("en_us", "tr_tr")) {
                if (!sound.has("subtitle") || texts(language).getOrDefault(sound.get("subtitle").getAsString(), "").isBlank()) {
                    wrong.add(id + " has no subtitle in " + language);
                }
            }
            for (JsonElement e : sound.getAsJsonArray("sounds")) {
                String name = e.isJsonObject() ? e.getAsJsonObject().get("name").getAsString() : e.getAsString();
                used.add(name.substring(name.indexOf(':') + 1) + ".ogg");
                Path file = ASSETS.resolve("sounds/" + name.substring(name.indexOf(':') + 1) + ".ogg");
                if (!name.startsWith(OWN) || !Files.exists(file)) {
                    wrong.add(id + " has no file " + file);
                    continue;
                }
                checkOgg(file, wrong);
            }
        }
        assertEquals(List.of(), wrong);
        assertEquals(used, new TreeSet<>(files(ASSETS.resolve("sounds"), ".ogg").stream().map(f -> name(ASSETS.resolve("sounds"), f)).toList()), "files nobody plays");
    }

    /** Only a mono Vorbis file is heard from where it is; the last page says how long it is. */
    private static void checkOgg(Path file, List<String> wrong) throws IOException {
        byte[] all = Files.readAllBytes(file);
        String text = new String(all, StandardCharsets.ISO_8859_1);
        int head = text.indexOf("\u0001vorbis"), last = text.lastIndexOf("OggS");
        if (!text.startsWith("OggS") || head < 0) {
            wrong.add(file + " is not Ogg Vorbis");
            return;
        }
        int channels = all[head + 11], rate = number(all, head + 12);
        double seconds = (double) (number(all, last + 6) & 0xFFFFFFFFL) / rate;
        if (channels != 1 || seconds < 0.1 || seconds > 10) {
            wrong.add(file + ": " + channels + " channels, " + seconds + " s");
        }
    }

    private static int number(byte[] b, int at) {
        return b[at] & 255 | (b[at + 1] & 255) << 8 | (b[at + 2] & 255) << 16 | (b[at + 3] & 255) << 24;
    }

    // ---- models and pictures

    @Test
    void everyModelAndTextureIsThere() throws IOException {
        List<String> missing = new ArrayList<>();
        for (Path file : files(ASSETS.resolve("blockstates"), ".json")) {
            named(json(file), "model", missing, file, "models/", ".json");
        }
        for (Path file : files(ASSETS.resolve("models"), ".json")) {
            JsonObject model = json(file);
            named(model, "parent", missing, file, "models/", ".json");
            named(model, "model", missing, file, "models/", ".json");
            if (model.has("textures")) {
                for (Map.Entry<String, JsonElement> e : model.getAsJsonObject("textures").entrySet()) {
                    String at = e.getValue().getAsString();
                    if (at.startsWith(OWN) && !Files.exists(ASSETS.resolve("textures/" + at.substring(OWN.length()) + ".png"))) {
                        missing.add(ASSETS.relativize(file) + " -> texture " + at);
                    }
                }
            }
        }
        assertEquals(List.of(), missing);
    }

    /** What has a name is seen: a block has its states, a block or item in the inventory its model. */
    @Test
    void everyNamedBlockAndItemHasAModel() throws IOException {
        // The board's item has another name, two are liquids, one is the other half of a machine.
        Set<String> placedOnly = Set.of("circuit_board", "etching_acid", "molten_rosin", "utility_generator_part");
        List<String> missing = new ArrayList<>();
        int seen = 0;
        for (String key : texts("en_us").keySet()) {
            Matcher m = Pattern.compile("(block|item)\\.create_circuit\\.([a-z_0-9]+)").matcher(key);
            if (!m.matches()) {
                continue;
            }
            seen++;
            if (m.group(1).equals("block") && !Files.exists(ASSETS.resolve("blockstates/" + m.group(2) + ".json"))) {
                missing.add("blockstates/" + m.group(2));
            }
            if (!placedOnly.contains(m.group(2)) && !Files.exists(ASSETS.resolve("models/item/" + m.group(2) + ".json"))) {
                missing.add("models/item/" + m.group(2));
            }
        }
        assertTrue(seen > 50, "only " + seen);
        assertEquals(List.of(), missing);
    }

    /** The pictures the screens and the moving pictures of the handbook ask for by a whole name. */
    @Test
    void everySpriteInTheCodeIsThere() throws IOException {
        Path sprites = ASSETS.resolve("textures/gui/sprites");
        Set<String> missing = new TreeSet<>();
        int seen = 0;
        for (Path file : files(JAVA, ".java")) {
            String code = Files.readString(file);
            for (MatchResult m : found(code, "\\bsprite\\(g, \"([a-z_0-9/]+[a-z0-9])\", ").toList()) {
                seen++;
                if (!Files.exists(sprites.resolve(m.group(1) + ".png"))) {
                    missing.add(file.getFileName() + " " + m.group(1));
                }
            }
            for (MatchResult m : found(code, "\\b(?:pic|drop)\\(\"([a-z_0-9]+)\", |\\bTopic\\.(?:of|part)\\(\"[a-z_0-9]+\", \"([a-z_0-9]+)\"\\)").toList()) {
                seen++;
                String name = m.group(1) == null ? m.group(2) : m.group(1).equals("gear") ? "gear_0" : m.group(1);
                if (!Files.exists(sprites.resolve("part/" + name + ".png")) && (m.group(1) == null || !Files.exists(sprites.resolve("scene/" + name + ".png")))) {
                    missing.add(file.getFileName() + " " + name);
                }
            }
        }
        assertTrue(seen > 150, "only " + seen);
        assertEquals(Set.of(), missing);
    }

    /** One pixel that touches no other is a slip of the brush; at the lower edge it shows as white dots in the slot. */
    @Test
    void noStrayPixelBesideAnItem() throws IOException {
        List<String> stray = new ArrayList<>();
        for (Path file : files(ASSETS.resolve("textures/item"), ".png")) {
            BufferedImage image = ImageIO.read(file.toFile());
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    if (solid(image, x, y) && !hasNeighbour(image, x, y)) {
                        stray.add(file.getFileName() + " " + x + "," + y);
                    }
                }
            }
        }
        assertEquals(List.of(), stray);
    }

    private static boolean solid(BufferedImage image, int x, int y) {
        return x >= 0 && y >= 0 && x < image.getWidth() && y < image.getHeight() && image.getRGB(x, y) >>> 24 != 0;
    }

    private static boolean hasNeighbour(BufferedImage image, int x, int y) {
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                if ((dx != 0 || dy != 0) && solid(image, x + dx, y + dy)) {
                    return true;
                }
            }
        }
        return false;
    }

    // ---- texts

    @Test
    void bothLanguagesSayTheSameThings() throws IOException {
        Map<String, String> en = texts("en_us"), tr = texts("tr_tr");
        List<String> wrong = new ArrayList<>();
        en.keySet().stream().filter(k -> !tr.containsKey(k)).forEach(k -> wrong.add("not in tr_tr: " + k));
        tr.keySet().stream().filter(k -> !en.containsKey(k)).forEach(k -> wrong.add("not in en_us: " + k));
        en.forEach((key, text) -> {
            if (text.isBlank() || tr.getOrDefault(key, "-").isBlank()) {
                wrong.add("empty: " + key);
            }
            if (HOLE.matcher(text).results().count() != HOLE.matcher(tr.getOrDefault(key, text)).results().count()) {
                wrong.add("other number of %s: " + key);
            }
        });
        assertEquals("", String.join("\n", wrong));
    }

    /** Every whole key that stands in the code. Those put together from pieces end with a dot and are left out. */
    @Test
    void everyTextInTheCodeIsThere() throws IOException {
        Map<String, String> en = texts("en_us");
        Set<String> missing = new TreeSet<>();
        int seen = 0;
        for (Path file : files(JAVA, ".java")) {
            for (MatchResult m : found(Files.readString(file), "translatable\\(\"([a-z_A-Z0-9.]+\\.[a-z_A-Z0-9.]*[a-zA-Z0-9])\"[,)]").toList()) {
                if (m.group(1).contains("create_circuit")) {
                    seen++;
                    if (!en.containsKey(m.group(1))) {
                        missing.add(file.getFileName() + " " + m.group(1));
                    }
                }
            }
        }
        assertTrue(seen > 100, "only " + seen);
        assertEquals(Set.of(), missing);
    }

    // ---- help

    private static Stream<MatchResult> found(String text, String pattern) {
        return Pattern.compile(pattern).matcher(text).results();
    }

    private static List<Path> files(Path root, String end) throws IOException {
        try (Stream<Path> all = Files.walk(root)) {
            return all.filter(p -> p.toString().endsWith(end)).sorted().toList();
        }
    }

    private static String name(Path root, Path file) {
        return root.relativize(file).toString().replace('\\', '/');
    }

    private static JsonObject json(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }

    private static Map<String, String> texts(String language) throws IOException {
        Map<String, String> out = new TreeMap<>();
        json(ASSETS.resolve("lang/" + language + ".json")).entrySet().forEach(e -> out.put(e.getKey(), e.getValue().getAsString()));
        return out;
    }

    /** Looks for {@code name} at any depth and whether the file it points to exists. */
    private static void named(JsonElement in, String name, List<String> missing, Path file, String folder, String end) {
        if (in.isJsonArray()) {
            in.getAsJsonArray().forEach(e -> named(e, name, missing, file, folder, end));
        } else if (in.isJsonObject()) {
            in.getAsJsonObject().entrySet().forEach(e -> {
                JsonElement v = e.getValue();
                if (e.getKey().equals(name) && v.isJsonPrimitive()) {
                    String at = v.getAsString();
                    if (at.startsWith(OWN) && !Files.exists(ASSETS.resolve(folder + at.substring(OWN.length()) + end))) {
                        missing.add(ASSETS.relativize(file) + " -> " + at);
                    }
                } else {
                    named(v, name, missing, file, folder, end);
                }
            });
        }
    }

    /** A picture nobody names only makes the mod larger. Some names are put together in the code, those are given as patterns. */
    @Test
    void everyPictureIsUsed() throws IOException {
        StringBuilder all = new StringBuilder();
        for (Path root : List.of(JAVA, ASSETS.resolve("models"), ASSETS.resolve("blockstates"), ASSETS.resolve("particles"),
                Path.of("src/generated/resources/assets"))) {
            if (!Files.exists(root)) {
                continue;
            }
            try (Stream<Path> files = Files.walk(root)) {
                for (Path p : files.filter(p -> p.toString().endsWith(".java") || p.toString().endsWith(".json")).toList()) {
                    all.append(Files.readString(p));
                }
            }
        }
        Pattern built = Pattern.compile("gui/sprites/(book/(mini|subject)_\\w+|button_\\w+|icon/\\w+|part/\\w+|scene/(gear|wave)_\\d)|gui/turn/(cover|leaf)_\\d+|block/\\w+_(flow|connected)");
        List<String> unused = new ArrayList<>();
        try (Stream<Path> files = Files.walk(ASSETS.resolve("textures"))) {
            for (Path p : files.filter(p -> p.toString().endsWith(".png")).toList()) {
                String name = ASSETS.resolve("textures").relativize(p).toString().replace('\\', '/').replace(".png", "");
                String last = Pattern.quote(name.substring(name.lastIndexOf('/') + 1));
                if (!built.matcher(name).matches() && !Pattern.compile("[\"/:]" + last + "(\\.png)?\"").matcher(all).find()) {
                    unused.add(name);
                }
            }
        }
        assertEquals(List.of(), unused);
    }
}
