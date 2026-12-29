package com.cem.create_circuit.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class SearchTest {

    @Test
    void turkishLettersAreFoundInAnyCase() {
        String[][] pairs = {{"ışık", "Işık Sensörü"}, {"IŞIK", "ışık"}, {"istasyon", "İstasyon"}, {"İSTASYON", "istasyon"}, {"ısıtıcı", "Elektrikli ISITICI"},
                {"şönt", "Şönt Direnç"}, {"led", "LED"}, {"mini", "MINI"}};
        for (String[] p : pairs) {
            assertTrue(Search.plain(p[1]).contains(Search.plain(p[0])), p[0] + " in " + p[1]);
        }
        assertEquals("abc 12", Search.plain("ABC 12"));
    }
}
