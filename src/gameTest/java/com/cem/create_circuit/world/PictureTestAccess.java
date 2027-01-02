package com.cem.create_circuit.world;

import net.minecraft.server.MinecraftServer;

import java.io.IOException;
import java.io.UncheckedIOException;

/** Lets the pictures for the handbook keep a print without a printer. */
public final class PictureTestAccess {

    private PictureTestAccess() {
    }

    public static String add(MinecraftServer server, byte[] jpeg) {
        try {
            return Pictures.add(server, jpeg);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
