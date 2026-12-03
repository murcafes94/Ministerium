package com.fabri.ministerium;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import java.util.Arrays;
import java.util.List;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class LibrarySearchTest {
    @Test public void searchesTheBundledBibleAndLabelsSuggestedMatches() throws Exception {
        Context context = RuntimeEnvironment.getApplication();
        assertEquals(Arrays.asList("amor", "caridad", "amor al prójimo"),
                LibrarySearch.relatedTerms(" AGAPE "));
        List<LibrarySearch.Match> direct = LibrarySearch.search(context, "amor", null, false, false, 80);
        assertTrue(direct.stream().anyMatch(match -> match.result.bible != null));
        assertTrue(direct.stream().allMatch(match -> match.relatedTerm.isEmpty()));
        List<LibrarySearch.Match> thematic = LibrarySearch.search(context, "amor", null, false, true, 80);
        assertTrue(thematic.stream().anyMatch(match -> match.relatedTerm.equals("caridad")));
        assertTrue(thematic.size() <= 80);
        assertTrue(thematic.get(0).relatedTerm.isEmpty());
    }

    @Test public void remembersRecentStudyQueriesAndCanClearThem() {
        Context context = RuntimeEnvironment.getApplication();
        StudySearchHistory.clear(context);
        StudySearchHistory.record(context, "amor");
        StudySearchHistory.record(context, "Mt 5, 9");
        StudySearchHistory.record(context, "Amor");
        assertEquals(Arrays.asList("Amor", "Mt 5, 9"), StudySearchHistory.read(context));
        StudySearchHistory.clear(context);
        assertTrue(StudySearchHistory.read(context).isEmpty());
    }
}
