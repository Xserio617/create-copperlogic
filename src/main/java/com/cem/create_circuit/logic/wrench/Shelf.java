package com.cem.create_circuit.logic.wrench;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * The libraries on this computer: {@code name.wrench} for those the player wrote and
 * {@code author/name/1.2.wrench} for bolts from the internet.
 */
public final class Shelf {

    private static final String END = ".wrench";
    private static final Comparator<Library> ORDER = Comparator.comparing((Library l) -> l.name().contains("/"))
            .thenComparing(Library::name).thenComparing((a, b) -> Library.compare(b.version(), a.version()));

    private final Path folder;

    public Shelf(Path folder) {
        this.folder = folder;
    }

    /** Own ones first, then by name, the newest version first. */
    public List<Library> all() {
        if (!Files.isDirectory(folder)) {
            return List.of();
        }
        List<Library> out = new ArrayList<>();
        try (Stream<Path> files = Files.walk(folder, 3)) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                Library l = read(file);
                if (l != null) {
                    out.add(l);
                }
            }
        } catch (IOException | UncheckedIOException e) {
            return out;
        }
        out.sort(ORDER);
        return out;
    }

    private Library read(Path file) {
        String path = folder.relativize(file).toString().replace('\\', '/');
        if (!path.endsWith(END)) {
            return null;
        }
        path = path.substring(0, path.length() - END.length());
        int slash = path.lastIndexOf('/');
        String name = slash < 0 ? path : path.substring(0, slash);
        String version = slash < 0 ? "" : path.substring(slash + 1);
        if (!Library.validName(name) || name.contains("/") == version.isEmpty() || !version.isEmpty() && !Library.validVersion(version)) {
            return null;
        }
        try {
            return new Library(name, version, Files.readString(file).replace("\r", ""));
        } catch (IOException e) {
            return null; // not a text
        }
    }

    /** The newest one that fits, or null. */
    public Library find(Library.Import wanted) {
        return all().stream().filter(l -> l.fits(wanted)).findFirst().orElse(null);
    }

    private Path file(Library l) {
        if (!Library.validName(l.name()) || !l.version().isEmpty() && !Library.validVersion(l.version())) {
            throw new IllegalArgumentException(l.name());
        }
        return folder.resolve(l.version().isEmpty() ? l.name() + END : l.name() + "/" + l.version() + END);
    }

    public void save(Library l) throws IOException {
        Path file = file(l);
        Files.createDirectories(file.getParent());
        Path fresh = file.resolveSibling(file.getFileName() + ".new");
        Files.write(fresh, l.source().getBytes(StandardCharsets.UTF_8));
        Files.move(fresh, file, StandardCopyOption.REPLACE_EXISTING);
    }

    /** Takes every version away. What the player wrote only gets another ending, nobody else has it. */
    public boolean remove(String name) throws IOException {
        boolean found = false;
        for (Library l : all()) {
            if (l.name().equals(name)) {
                Path file = file(l);
                if (l.version().isEmpty()) {
                    Files.move(file, file.resolveSibling(file.getFileName() + ".old"), StandardCopyOption.REPLACE_EXISTING);
                } else {
                    Files.delete(file);
                }
                found = true;
            }
        }
        return found;
    }
}
