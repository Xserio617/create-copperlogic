package com.cem.create_circuit.client.editor;

import com.cem.create_circuit.logic.wrench.Rpm;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/** Reads bolts from the mod's own place on GitHub. Nothing about the player or the game is sent. */
final class BoltWeb implements Rpm.Web {

    private static final String PLACE = "https://raw.githubusercontent.com/Xserio617/copperlogic-bolts/main/";
    private static final int LARGEST = 1 << 20;

    private final String place;
    private HttpClient client;

    BoltWeb() {
        this(PLACE);
    }

    BoltWeb(String place) {
        this.place = place;
    }

    @Override
    public byte[] get(String path) throws IOException {
        if (client == null) {
            client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NEVER).build();
        }
        HttpRequest request = HttpRequest.newBuilder(URI.create(place + path)).timeout(Duration.ofSeconds(20)).build();
        try {
            HttpResponse<InputStream> answer = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
            try (InputStream in = answer.body()) {
                byte[] bytes = in.readNBytes(LARGEST + 1);
                if (answer.statusCode() != 200 || bytes.length > LARGEST) {
                    throw new IOException(path + ": " + answer.statusCode());
                }
                return bytes;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException(e);
        }
    }
}
