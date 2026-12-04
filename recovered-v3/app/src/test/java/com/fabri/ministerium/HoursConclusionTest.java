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
