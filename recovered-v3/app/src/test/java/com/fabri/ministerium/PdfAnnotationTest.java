package com.fabri.ministerium;

import static org.junit.Assert.assertEquals;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class PdfAnnotationTest {
    @Test public void preservesPdfCoordinatesAndAcceptsOlderEntries() throws Exception {
        StudyEntry mark = new StudyEntry();
        mark.sourceKey = "pdf:example.pdf:2";
        mark.style = "underline";
        mark.pdfLine = "0.1,0.2,0.3,0.4";
        StudyEntry restored = StudyEntry.fromJson(mark.toJson());
        assertEquals(mark.sourceKey, restored.sourceKey);
        assertEquals(mark.pdfLine, restored.pdfLine);
        assertEquals("", StudyEntry.fromJson(new JSONObject().put("title", "Nota previa")).pdfLine);
    }
}
