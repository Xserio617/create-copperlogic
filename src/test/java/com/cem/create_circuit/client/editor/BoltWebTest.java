package com.cem.create_circuit.client.editor;

import com.cem.create_circuit.logic.wrench.Rpm;
import com.cem.create_circuit.logic.wrench.Shelf;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The folder {@code bolts} behind a real web server on this computer. */
class BoltWebTest {

    @TempDir
    Path folder;

    @Test
    void boltsArriveOverTheWire() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", e -> {
            String path = e.getRequestURI().getPath().substring(1);
            Path file = Path.of("bolts").resolve(path);
            if (path.equals("moved")) {
                e.getResponseHeaders().add("Location", "/index.txt");
                e.sendResponseHeaders(302, -1);
            } else if (path.equals("huge")) {
                e.sendResponseHeaders(200, 0);
                e.getResponseBody().write(new byte[(1 << 20) + 5]);
            } else if (Files.isRegularFile(file)) {
                byte[] bytes = Files.readString(file).replace("\r", "").getBytes(StandardCharsets.UTF_8);
                e.sendResponseHeaders(200, bytes.length);
                e.getResponseBody().write(bytes);
            } else {
                e.sendResponseHeaders(404, -1);
            }
            e.close();
        });
        server.start();
        try {
            BoltWeb web = new BoltWeb("http://localhost:" + server.getAddress().getPort() + "/");
            List<String> said = new ArrayList<>();
            Rpm rpm = new Rpm(new Shelf(folder), said::add, web, Runnable::run, Runnable::run);
            rpm.run("rpm bolt xserio/math", "", () -> {
            }, () -> {
            });
            assertEquals(List.of("bolted:xserio/math|1.0"), said);
            assertEquals("xserio/math", new Shelf(folder).all().getFirst().name());
            for (String path : List.of("nothing", "moved", "huge")) {
                assertThrows(IOException.class, () -> web.get(path), path);
            }
        } finally {
            server.stop(0);
        }
        assertThrows(IOException.class, () -> new BoltWeb("http://localhost:1/").get("index.txt"));
    }
}
