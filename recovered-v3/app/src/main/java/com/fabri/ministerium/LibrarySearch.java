package com.fabri.ministerium;

import android.content.Context;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

final class LibrarySearch {
    private static final String[][] TOPICS = {
            {"amor", "caridad", "ágape", "amor al prójimo"},
            {"misericordia", "perdón", "reconciliación"},
            {"eucaristía", "comunión eucarística", "santísimo sacramento"},
            {"bautismo", "iniciación cristiana", "regeneración bautismal"}
    };

    static final class Match {
        final SearchResult result;
        final String relatedTerm;

        Match(SearchResult result, String relatedTerm) {
            this.result = result;
            this.relatedTerm = relatedTerm;
        }

        String reason() {
            return relatedTerm.isEmpty() ? "Coincidencia con la consulta"
                    : "Asociación temática sugerida · " + relatedTerm;
        }
    }

    static List<Match> search(Context context, String query, String documentId, boolean magisterium,
                              boolean thematic, int limit) throws Exception {
        String cacheKey = SearchResultCache.key("magisterium:" + thematic + ":" + limit, documentId, query);
        if (magisterium) {
            List<Match> cached = SearchResultCache.get(cacheKey);
            if (cached != null) return cached;
        }
        List<String> terms = thematic ? relatedTerms(query) : Collections.emptyList();
        List<Match> matches = new ArrayList<>();
        Set<String> locations = new HashSet<>();
        int directLimit = terms.isEmpty() ? limit : limit - limit / 3;
        collect(context, query, documentId, magisterium, directLimit, "", matches, locations);
        for (int index = 0; index < terms.size(); index++) {
            int remaining = limit - matches.size();
            if (remaining == 0) break;
            String term = terms.get(index);
            int perTerm = (remaining + terms.size() - index - 1) / (terms.size() - index);
            collect(context, term, documentId, magisterium, perTerm, term, matches, locations);
        }
        if (magisterium) SearchResultCache.put(cacheKey, matches);
        return matches;
    }

    private static void collect(Context context, String query, String documentId, boolean magisterium,
                                int limit, String relatedTerm, List<Match> matches,
                                Set<String> locations) throws Exception {
        List<SearchResult> found = new ArrayList<>();
        if (!magisterium && documentId == null) {
            int bibleLimit = Math.max(1, limit / 4);
            try {
                for (BibleSearchRepository.Hit hit : BibleSearchRepository.search(
                        context, query, false, bibleLimit)) {
                    found.add(new SearchResult(hit));
                }
            } catch (Exception ignored) {
                // The other local collections remain searchable if the Bible index is unavailable.
            }
        }
        int remaining = limit - found.size();
        if (remaining > 0) {
            found.addAll(magisterium ? MagisteriumIndexRepository.search(context, query, remaining)
                    : ContentRepository.search(context, query, documentId, remaining));
        }
        for (SearchResult result : found) {
            if (locations.add(location(result))) matches.add(new Match(result, relatedTerm));
        }
    }

    static List<String> relatedTerms(String query) {
        String wanted = normalize(query);
        for (String[] topic : TOPICS) {
            List<String> alternatives = new ArrayList<>();
            boolean matched = false;
            for (String term : topic) {
                if (normalize(term).equals(wanted)) matched = true;
                else alternatives.add(term);
            }
            if (matched) return alternatives;
        }
        return Collections.emptyList();
    }

    private static String normalize(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFD).replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT).trim().replaceAll("\\s+", " ");
    }

    private static String location(SearchResult result) {
        if (result.bible != null) return "bible:" + result.bible.bookIndex + ":" + result.bible.chapterIndex;
        if (result.isCanon()) return "canon:" + result.canonNumber;
        if (result.isPrayer()) return "prayer:" + result.prayer.id;
        if (result.isRitual()) return "ritual:" + result.ritualDocument.id + ":" + result.ritualIndex;
        if (result.isLiturgicalDate()) {
            return "calendar:" + result.dateYear + ":" + result.dateMonth + ":" + result.dateDay;
        }
        if (result.isHours()) {
            return "hours:" + result.hoursVolume.id + ":"
                    + (result.isMagisterium() ? result.directFilePath + ":" + result.title : result.hoursIndex);
        }
        return "document:" + result.document.id + ":" + result.pageIndex;
    }
}
