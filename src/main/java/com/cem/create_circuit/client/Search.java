package com.cem.create_circuit.client;

import java.util.Locale;

public final class Search {

    private Search() {
    }

    public static String plain(String text) {
        return text.toLowerCase(Locale.ROOT).replace("\u0307", "").replace('\u0131', 'i');
    }
}
