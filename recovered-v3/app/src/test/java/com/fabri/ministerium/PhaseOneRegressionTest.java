package com.fabri.ministerium;

import org.junit.Test;
import java.util.Arrays;
import java.util.List;
import static org.junit.Assert.*;

public class PhaseOneRegressionTest {
    @Test public void dictionaryStartsWithExactAndPrefixBeforeSubstring() {
        BibleDictionaryRepository.Entry faith = term("Fe");
        BibleDictionaryRepository.Entry happy = term("Feliz");
        BibleDictionaryRepository.Entry prophet = term("Profeta");
        List<BibleDictionaryRepository.Entry> index = Arrays.asList(faith, happy, prophet);
        assertEquals(Arrays.asList(faith, happy, prophet),
                BibleDictionaryRepository.searchSorted(index, "  FÉ ", 10));
        assertEquals(Arrays.asList(faith), BibleDictionaryRepository.searchSorted(index, "fe", 1));
        assertTrue(BibleDictionaryRepository.searchSorted(index, "", 10).isEmpty());
    }

    @Test public void welcomeOnlyAutomaticallyOpensOnNewInstall() {
        assertTrue(WelcomeTour.shouldOffer(false, 1000L, 1000L));
        assertFalse(WelcomeTour.shouldOffer(false, 1000L, 2000L));
        assertFalse(WelcomeTour.shouldOffer(true, 1000L, 1000L));
    }

    private static BibleDictionaryRepository.Entry term(String term) {
        return new BibleDictionaryRepository.Entry(term, "sample.xhtml", "");
    }
}
