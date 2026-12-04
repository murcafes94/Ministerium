package com.fabri.ministerium;

import android.os.Build;
import android.text.Html;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Parses the citations printed by the locally installed Bible edition. */
final class BibleRelatedReferences {
    private static final Pattern BOOK = Pattern.compile("^((?:[1-3]\\s*)?\\p{L}+(?:\\s+\\p{L}+)*)\\.?\\s*(?=\\d)");
    private static final Pattern CHAPTER = Pattern.compile("^(\\d{1,3})(?:\\s*[, :]\\s*(.+))?$");
    private static final Pattern VERSE = Pattern.compile(
            "^(\\d{1,3})([a-d]|ss?|f{1,2})?[+p]?(?:\\s*[-–—]\\s*(\\d{1,3})([a-d])?)?$",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern MARKER = Pattern.compile(
            "(?is)<sup\\b[^>]*\\bid=[\"'](v\\d+)[\"'][^>]*>\\s*(\\d{1,3})\\s*</sup>");

    static final class Citation {
        final String original;
        final int bookIndex;
        final int chapter;
        final String expression;

        Citation(String original, int bookIndex, int chapter, String expression) {
            this.original = original;
            this.bookIndex = bookIndex;
            this.chapter = chapter;
            this.expression = expression;
        }
    }

    static final class Passage {
        final int chapterIndex;
        final Map<Integer, String> verses;

        Passage(int chapterIndex, Map<Integer, String> verses) {
            this.chapterIndex = chapterIndex;
            this.verses = Collections.unmodifiableMap(verses);
        }
    }

    private final List<BibleRepository.Book> books;
    private int book = -1;
    private int chapter = -1;

    BibleRelatedReferences(List<BibleRepository.Book> books) {
        this.books = books;
    }

    Citation parse(String original, String editorialHref) {
        String text = original.replaceFirst("^[\\s↑↓↗✱*†‡]+", "")
                .replaceFirst("[;.,\\s]+$", "").replace('\u00a0', ' ').trim();
        Matcher named = BOOK.matcher(text);
        boolean explicitBook = named.find();
        if (explicitBook) {
            book = ReferenceParser.findBook(books, named.group(1)
                    .replaceFirst("^([1-3])(?=\\p{L})", "$1 "));
            chapter = -1;
            text = text.substring(named.end()).trim();
        }
        if (book < 0) return null;
        Matcher part = CHAPTER.matcher(text);
        if (part.matches()) {
            int number = Integer.parseInt(part.group(1));
            if (part.group(2) != null || explicitBook || chapter < 0
                    || editorialHref.matches(".*#c\\d+")) {
                chapter = number;
                return new Citation(original, book, chapter, part.group(2) == null ? "" : part.group(2));
            }
        }
        return chapter > 0 && !text.isEmpty() ? new Citation(original, book, chapter, text) : null;
    }

    static Passage load(File root, List<BibleRepository.Book> books, Citation citation) throws Exception {
        List<BibleRepository.Chapter> chapters = books.get(citation.bookIndex).chapters;
        for (int index = 0; index < chapters.size(); index++) {
            BibleRepository.Chapter current = chapters.get(index);
            if (current.number != citation.chapter) continue;
            BibleRepository.Chapter next = index + 1 < chapters.size() ? chapters.get(index + 1) : null;
            String html = BibleChapterDocument.from(root, current.file, current.fragment, current.number,
                    next == null ? null : next.file, next == null ? null : next.fragment,
                    next == null ? -1 : next.number);
            Map<Integer, String> available = readVerses(html, current.number);
            List<Integer> wanted = select(citation.expression, available);
            if (wanted.isEmpty()) return null;
            Map<Integer, String> verses = new TreeMap<>();
            for (int verse : wanted) verses.put(verse, available.get(verse));
            return new Passage(index, verses);
        }
        return null;
    }

    private static Map<Integer, String> readVerses(String html, int chapter) {
        TreeMap<Integer, String> verses = new TreeMap<>();
        Matcher marker = MARKER.matcher(html);
        int start = -1;
        int previous = -1;
        String prefix = String.format(java.util.Locale.ROOT, "v%02d", chapter);
        while (marker.find()) {
            if (start >= 0) verses.put(previous, verseText(html.substring(start, marker.start())));
            int verse = Integer.parseInt(marker.group(2));
            if (marker.group(1).equals(prefix + verse)) {
                start = marker.end();
                previous = verse;
            } else {
                start = -1;
            }
        }
        if (start >= 0) verses.put(previous, verseText(html.substring(start)));
        return verses;
    }

    private static String verseText(String html) {
        // Strip note links and their markers, while retaining the biblical text.
        String plain = html.replaceAll("(?is)<a\\b[^>]*href=[\"'][^\"']*ref[\"'][^>]*>.*?</a>", "");
        int heading = plain.indexOf("<h");
        if (heading >= 0) plain = plain.substring(0, heading);
        return (Build.VERSION.SDK_INT >= 24 ? Html.fromHtml(plain, Html.FROM_HTML_MODE_LEGACY)
                : Html.fromHtml(plain)).toString().trim();
    }

    static List<Integer> select(String expression, Map<Integer, String> available) {
        if (available.isEmpty()) return Collections.emptyList();
        if (expression.isEmpty()) return new ArrayList<>(available.keySet());
        List<Integer> selected = new ArrayList<>();
        for (String part : expression.split("[.,]")) {
            Matcher unit = VERSE.matcher(part.trim());
            if (!unit.matches()) return Collections.emptyList();
            int first = Integer.parseInt(unit.group(1));
            if (!available.containsKey(first)) return Collections.emptyList();
            String suffix = unit.group(2) == null ? "" : unit.group(2).toLowerCase(java.util.Locale.ROOT);
            int last = unit.group(3) == null ? first : Integer.parseInt(unit.group(3));
            if ("s".equals(suffix) || "f".equals(suffix)) last = first + 1;
            if ("ss".equals(suffix) || "ff".equals(suffix)) last = Collections.max(available.keySet());
            if (last < first || !available.containsKey(last)) return Collections.emptyList();
            for (int verse : available.keySet()) {
                if (verse >= first && verse <= last && !selected.contains(verse)) selected.add(verse);
            }
        }
        return selected;
    }
}
