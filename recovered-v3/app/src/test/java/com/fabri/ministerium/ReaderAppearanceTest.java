package com.fabri.ministerium;

import android.content.Context;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class ReaderAppearanceTest {
    @Test public void commonSettingsSurviveContextChanges() {
        Context context = RuntimeEnvironment.getApplication();
        ReaderPreferences.setTextZoom(context, 130);
        ReaderPreferences.setLineHeight(context, 1.65f);
        ReaderPreferences.setMargin(context, ReaderPreferences.MARGIN_WIDE);
        Context reader = new android.view.ContextThemeWrapper(context, android.R.style.Theme_Material);
        assertEquals(130, ReaderPreferences.textZoom(reader));
        assertEquals(1.65f, ReaderPreferences.lineHeight(reader), 0.001f);
        assertEquals(52, ReaderPreferences.horizontalPaddingPx(reader));
        ReaderPreferences.reset(context);
        assertEquals(28, ReaderPreferences.horizontalPaddingPx(reader));
    }

    @Test public void palettesDifferentiateAllThreeThemes() {
        Context context = RuntimeEnvironment.getApplication();
        ThemeUtils.setMode(context, ThemeUtils.LIGHT);
        assertEquals("#FFFFFF", ReaderVisualPalette.from(context).background);
        ThemeUtils.setMode(context, ThemeUtils.SEPIA);
        assertEquals("#F1E5CD", ReaderVisualPalette.from(context).background);
        assertEquals("#963C30", ReaderVisualPalette.from(context).accent);
        ThemeUtils.setMode(context, ThemeUtils.DARK);
        assertEquals("#181A1D", ReaderVisualPalette.from(context).background);
    }
}
