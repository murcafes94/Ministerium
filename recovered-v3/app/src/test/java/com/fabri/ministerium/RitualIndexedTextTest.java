package com.fabri.ministerium;

import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class RitualIndexedTextTest {
    @Test public void returnsOriginalOffsetsAcrossAccentsAndRepeatedTitles() {
        String source = "Introducción\nORACIÓN\nBendicio\u0301n\nOración final";
        RitualRepository.IndexedText text = new RitualRepository.IndexedText(source);
        int first = source.indexOf("ORACIÓN");
        int second = source.indexOf("Oración");
        assertEquals(first, text.findOccurrence("oracion", 0, 0));
        assertEquals(second, text.findOccurrence("ORACION", 1, 0));
        assertEquals(second, text.findOccurrence("oración", 0, first + 1));
        assertEquals(source.indexOf("Bendicio"), text.findOccurrence("bendición", 0, 0));
        assertEquals(-1, text.findOccurrence("oración", 2, 0));
    }
}
