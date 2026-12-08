package com.fabri.ministerium;

import java.util.Arrays;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class IntegratedReadersTest {
    @Test public void canonHitOpensTheCanonReaderAtTheRightNumber() {
        android.app.Activity activity = Robolectric.buildActivity(android.app.Activity.class).setup().get();
        SearchActivity.openResult(activity, SearchResult.canon(912, "Texto de prueba"));
        android.content.Intent next = Shadows.shadowOf(activity).getNextStartedActivity();
        assertEquals(CanonLawActivity.class.getName(), next.getComponent().getClassName());
        assertEquals(912, next.getIntExtra(CanonLawActivity.EXTRA_CANON, -1));
    }

    @Test public void saintSectionsStopAtTheNextTocSiblingAndRejectUnknownAnchors() {
        EpubTocEntry first = new EpubTocEntry("Primero", "same.xhtml", "first", 2);
        EpubTocEntry second = new EpubTocEntry("Segundo", "same.xhtml", "second", 2);
        String html = "<body><h2 id='first'>Primero</h2><p>Antífona propia</p>"
                + "<h2 id='second'>Segundo</h2><p>Otro formulario</p></body>";
        assertEquals("<h2 id='first'>Primero</h2><p>Antífona propia</p>",
                SaintOfficeRepository.saintSection(Arrays.asList(first, second), 0, first, html));
        EpubTocEntry missing = new EpubTocEntry("Ausente", "same.xhtml", "unknown", 2);
        assertEquals("", SaintOfficeRepository.saintSection(Arrays.asList(missing, first), 0, missing, html));
    }
}
