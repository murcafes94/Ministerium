package com.fabri.ministerium;

import android.content.Context;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class HoursConclusionTest {
    @Test public void checksNineCombinationsAgainstBundledForms() throws Exception {
        Context context = RuntimeEnvironment.getApplication();
        String date = "2026-03-09";
        for (String hour : new String[]{"lauds", "vespers", "compline"}) {
            HoursNativeDocument original = HoursDailyRepository.document(
                    context, date + "/day/" + hour + ".json", date, hour);
            for (LiturgyPreferences.Mode mode : LiturgyPreferences.Mode.values()) {
                HoursNativeDocument result = HoursConclusion.apply(context, original, hour, mode);
                List<HoursBlock> conclusions = result.getBlocks().stream()
                        .filter(block -> block.getType() == HoursBlockType.GREETING
                                || block.getType() == HoursBlockType.BLESSING
                                || block.getType() == HoursBlockType.DISMISSAL)
                        .collect(Collectors.toList());
                assertEquals(hour + " / " + mode, HoursConclusion.formulas(context, hour, mode), conclusions);
                assertEquals(result, HoursConclusion.apply(context, result, hour, mode));
                String text = result.getBlocks().stream().map(HoursBlock::getBody)
                        .collect(Collectors.joining("\n"));
                if ("compline".equals(hour)) {
                    assertTrue(text.contains("una noche tranquila y una santa muerte"));
                    assertTrue(text.contains("Madre del Redentor"));
                    assertFalse(text.contains("Podéis ir en paz"));
                } else {
                    assertTrue(text.contains("Señor, purifica y protege siempre"));
                    assertEquals(mode == LiturgyPreferences.Mode.ORDAINED,
                            text.contains("Podéis ir en paz"));
                    assertEquals(mode != LiturgyPreferences.Mode.ORDAINED,
                            text.contains("El Señor nos bendiga"));
                }
            }
        }
    }

    @Test public void appliesTheConclusionsAcrossAllBundledDatesAndVariants() throws Exception {
        Context context = RuntimeEnvironment.getApplication();
        org.json.JSONObject manifest;
        try (java.io.InputStream input = context.getAssets().open("hours-daily/manifest.json")) {
            manifest = new org.json.JSONObject(new String(input.readAllBytes(),
                    java.nio.charset.StandardCharsets.UTF_8));
        }
        org.json.JSONObject days = manifest.getJSONObject("days");
        int checked = 0;
        java.util.Iterator<String> dates = days.keys();
        while (dates.hasNext()) {
            String date = dates.next();
            org.json.JSONArray options = days.getJSONObject(date).getJSONArray("options");
            for (int index = 0; index < options.length(); index++) {
                org.json.JSONObject hours = options.getJSONObject(index).getJSONObject("hours");
                for (String hour : new String[]{"lauds", "vespers", "compline"}) {
                    String path = hours.optString(hour);
                    if (path.isEmpty()) continue;
                    HoursNativeDocument original = HoursDailyRepository.document(context, path, date, hour);
                    HoursNativeDocument ordered = HoursConclusion.apply(context, original, hour,
                            LiturgyPreferences.Mode.ORDAINED);
                    assertEquals(path, "compline".equals(hour) ? 1L : 3L, ordered.getBlocks().stream()
                            .filter(block -> block.getType() == HoursBlockType.GREETING
                                    || block.getType() == HoursBlockType.BLESSING
                                    || block.getType() == HoursBlockType.DISMISSAL).count());
                    checked++;
                }
            }
        }
        assertTrue(checked > 1000);
    }

    @Test public void keepsAnUnidentifiedEditorialEndingIntact() {
        Context context = RuntimeEnvironment.getApplication();
        List<HoursBlock> blocks = java.util.Arrays.asList(
                new HoursBlock(HoursBlockType.PRAYER, "Oración", "Oración propia."),
                new HoursBlock(HoursBlockType.HEADING, "CONCLUSIÓN", ""),
                new HoursBlock(HoursBlockType.TEXT, "", "V. El Señor esté con ustedes."),
                HoursConclusion.formulas(context, "lauds", LiturgyPreferences.Mode.INDIVIDUAL).get(0));
        HoursNativeDocument source = new HoursNativeDocument("Laudes", blocks);
        assertEquals(source, HoursConclusion.apply(context, source, "lauds", LiturgyPreferences.Mode.ORDAINED));
    }

    @Test public void keepsTheNightAntiphonCatalogSeparateFromEaster() throws Exception {
        Context context = RuntimeEnvironment.getApplication();
        org.json.JSONObject corpus = ComplineContentRepository.load(context);
        int ordinary = ComplineContentRepository.marianAntiphons(corpus, false).length();
        org.json.JSONArray paschal = ComplineContentRepository.marianAntiphons(corpus, true);
        assertEquals(1, paschal.length());
        assertEquals("Regina caeli", paschal.getJSONObject(0).getString("title"));
        assertEquals(ordinary, ComplineContentRepository.marianAntiphons(corpus, false).length());
    }

    @Test public void defaultsToIndividualAndPersistsAllThreeModes() {
        Context context = RuntimeEnvironment.getApplication();
        assertEquals(LiturgyPreferences.Mode.INDIVIDUAL, LiturgyPreferences.mode(context));
        for (LiturgyPreferences.Mode mode : LiturgyPreferences.Mode.values()) {
            LiturgyPreferences.setMode(context, mode);
            assertEquals(mode, LiturgyPreferences.mode(context));
        }
    }
}
