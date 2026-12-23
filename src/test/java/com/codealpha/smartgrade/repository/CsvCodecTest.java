package com.codealpha.smartgrade.repository;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CsvCodecTest {
    @Test
    void roundTripsCommasQuotesAndEmptyCells() {
        List<String> fields = List.of("R,1", "Ada \"Ace\" Lovelace", "", "plain");

        assertEquals(fields, CsvCodec.parseRecord(CsvCodec.encodeRecord(fields)));
    }

    @Test
    void rejectsLineBreaksAndMalformedQuotes() {
        assertThrows(IllegalArgumentException.class,
                () -> CsvCodec.encodeRecord(List.of("Ada\nLovelace")));
        assertThrows(IllegalArgumentException.class, () -> CsvCodec.parseRecord("\"unfinished"));
        assertThrows(IllegalArgumentException.class, () -> CsvCodec.parseRecord("bad\"quote"));
        assertThrows(IllegalArgumentException.class, () -> CsvCodec.parseRecord("\"quoted\"tail"));
    }
}
