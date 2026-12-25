package com.cem.create_circuit.logic;

import com.cem.create_circuit.logic.wrench.Wrench;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** What should hold but does not yet. Take off the annotation once it is mended. */
final class KnownBugsTest {

    @Test
    void thirtyOneBlocksMayLieInEachOther() {
        assertNull(Wrench.compile("forever\n".repeat(31) + "x = 1\n" + "end\n".repeat(31)).error());
    }

    @Test
    void wordsOfWrenchAreNoNames() {
        for (String word : new String[]{"stop", "print", "wait", "if", "while", "forever", "repeat", "define"}) {
            assertEquals("reserved:" + word, Wrench.compile(word + " = 1").error());
        }
    }

    @Test
    void hexNumbersHaveNoSign() {
        assertEquals("number:-F", Assembler.hex("-F").error());
        assertEquals("number:+F", Assembler.hex("+F").error());
    }

    @Test
    void theNearestRingsForNineHundredNinetySix() {
        assertEquals(new ColorCode(1, 0, 2), ColorCode.of(996));
        assertEquals(new ColorCode(1, 0, 3), ColorCode.of(9_990));
    }
}
