package com.cem.create_circuit.client.editor;

import com.cem.create_circuit.CreateCircuit;
import net.minecraft.FileUtil;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;
import java.util.function.Supplier;

final class DesignFiles {

    private static final String END = ".txt";

    private static final long LARGEST = 4 << 20;

    private DesignFiles() {
    }

    private static Path folder() {
        return Minecraft.getInstance().gameDirectory.toPath().toAbsolutePath().normalize().resolve("circuits");
    }

    static void save(String name, String text, Consumer<String> done) {

        String wish = FileUtil.sanitizeName(name.isBlank() ? "Design" : name).replaceAll("['`\"]", "_");
        ask(() -> choose(true, folder().resolve(wish + END).toString()), path -> {
            Path file = path.getFileName().toString().contains(".") ? path : path.resolveSibling(path.getFileName() + END);
            try {
                Files.writeString(file, text);
                done.accept(file.getFileName().toString());
            } catch (IOException e) {
                CreateCircuit.LOGGER.warn("Could not write a design file", e);
                done.accept(null);
            }
        });
    }

    static void open(Consumer<String> done) {
        ask(() -> choose(false, folder() + folder().getFileSystem().getSeparator()), path -> done.accept(read(path)));
    }

    static String read(Path file) {
        try {
            return Files.isRegularFile(file) && Files.size(file) <= LARGEST ? Files.readString(file) : "";
        } catch (IOException e) {
            return "";
        }
    }

    private static void ask(Supplier<String> window, Consumer<Path> then) {
        try {
            Files.createDirectories(folder());
        } catch (IOException e) {
            CreateCircuit.LOGGER.warn("Could not make the folder for design files", e);
        }
        Util.ioPool().execute(() -> {
            String chosen = window.get();
            if (chosen != null) {
                Minecraft.getInstance().execute(() -> then.accept(Path.of(chosen)));
            }
        });
    }

    private static String choose(boolean save, String start) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            PointerBuffer kinds = stack.mallocPointer(1).put(stack.UTF8("*" + END)).flip();
            String title = Component.translatable("editor.create_circuit." + (save ? "file.save" : "file.open")).getString();
            return save ? TinyFileDialogs.tinyfd_saveFileDialog(title, start, kinds, null)
                    : TinyFileDialogs.tinyfd_openFileDialog(title, start, kinds, null, false);
        }
    }
}
