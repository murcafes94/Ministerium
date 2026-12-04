package com.fabri.ministerium;

import android.graphics.Color;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.assertEquals;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class HoursPrayerTypographyTest {
    @Test public void hidesOnlyTheRedundantAntiphonTitle() {
        HoursBlock antiphon = new HoursBlock(HoursBlockType.ANTIPHON, "Antífona", "Ant. 1. Texto");
        assertEquals("", HoursPrayerTypography.title(antiphon));
        assertEquals("Ant. 1. Texto", antiphon.getBody());
        assertEquals(HoursBlockType.ANTIPHON, antiphon.getType());
        assertEquals("Salmo 50", HoursPrayerTypography.title(
                new HoursBlock(HoursBlockType.PSALMODY, "Salmo 50", "Texto")));
    }

    @Test public void stylesSymbolsAndCitationsWithoutChangingCharacters() {
        String original = "℣. Texto\n℟ Respuesta\n† Bendición\n(Cf. Ef 4, 23-24)";
        Spanned result = (Spanned) HoursPrayerTypography.format(
                original, HoursBlockType.TEXT, Color.RED, Color.GRAY);
        assertEquals(original, result.toString());
        assertEquals(4, result.getSpans(0, result.length(), ForegroundColorSpan.class).length);
    }
}
