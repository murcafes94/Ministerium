package com.fabri.ministerium;

import android.app.Activity;
import android.text.Html;
import android.text.SpannableString;
import android.text.style.ClickableSpan;
import android.widget.TextView;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class BibleRelatedReferencesTest {
    @Test public void genesisRelatedLinksOpenExactVersesFromTheInstalledEdition() throws Exception {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        List<BibleRepository.Book> books = BibleRepository.books(activity);
        File root = EpubUtils.ensureExtracted(activity, HoursRepository.BIBLE);
        File editorialIndex = new File(root, "text/part0198.html");
        String html = new String(java.nio.file.Files.readAllBytes(editorialIndex.toPath()),
                java.nio.charset.StandardCharsets.UTF_8);
        String source = BibleReaderActivity.extractBlock(html, "m16");
        List<BibleRelatedReferences.Citation> clicked = new ArrayList<>();
        SpannableString linked = BibleReaderActivity.linkReferences(
                Html.fromHtml(source, Html.FROM_HTML_MODE_LEGACY), books, clicked::add);
        ClickableSpan[] spans = linked.getSpans(0, linked.length(), ClickableSpan.class);
        Arrays.sort(spans, java.util.Comparator.comparingInt(linked::getSpanStart));
        String[] names = {"Gn", "Qo", "Qo", "Sb", "Sal", "Jb", "Jb", "1 Co"};
        int[] chapters = {2, 3, 12, 15, 104, 34, 33, 15};
        Integer[][] verses = {{7}, {20, 21}, {7}, {8, 11}, {29, 30}, {14, 15}, {4}, {45}};
        assertEquals(names.length, spans.length);
        for (int i = 0; i < spans.length; i++) {
            spans[i].onClick(new TextView(activity));
            BibleRelatedReferences.Citation citation = clicked.get(i);
            assertEquals(linked.subSequence(linked.getSpanStart(spans[i]), linked.getSpanEnd(spans[i]))
                    .toString(), citation.original);
            assertEquals(ReferenceParser.findBook(books, names[i]), citation.bookIndex);
            assertEquals(chapters[i], citation.chapter);
            BibleRelatedReferences.Passage passage = BibleRelatedReferences.load(root, books, citation);
            assertNotNull(citation.original, passage);
            assertEquals(Arrays.asList(verses[i]), new ArrayList<>(passage.verses.keySet()));
            for (String text : passage.verses.values()) assertFalse(text.isEmpty());
        }
        BibleRelatedReferences parser = new BibleRelatedReferences(books);
        assertNull(BibleRelatedReferences.load(root, books, parser.parse("Gn 2 999", "")));
    }

    @Test public void inheritedChapterRangesAndFollowingVersesUseOnlyInstalledMarkers() {
        BibleRepository.Book book = new BibleRepository.Book("Gn", "Génesis", "", java.util.Collections.emptyList());
        BibleRelatedReferences parser = new BibleRelatedReferences(java.util.Collections.singletonList(book));
        assertEquals(2, parser.parse("Gn 2 7a", "x#v027").chapter);
        BibleRelatedReferences.Citation inherited = parser.parse("8-10.12ss", "x#v028");
        assertEquals(2, inherited.chapter);
        java.util.Map<Integer, String> verses = new java.util.TreeMap<>();
        for (int i = 1; i <= 14; i++) verses.put(i, "Texto");
        assertEquals(Arrays.asList(8, 9, 10, 12, 13, 14), BibleRelatedReferences.select(inherited.expression, verses));
        assertTrue(BibleRelatedReferences.select("999", verses).isEmpty());
    }
}
