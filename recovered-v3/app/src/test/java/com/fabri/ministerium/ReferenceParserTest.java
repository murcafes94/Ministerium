package com.fabri.ministerium;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import android.content.Context;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class ReferenceParserTest {
    @Test public void parsesParenthesizedReferencesFromReaders() {
        Context context = RuntimeEnvironment.getApplication();
        assertEquals(1324, ReferenceParser.parse(context, "(cf. CEC\u00a01324)").number);
        assertEquals(915, ReferenceParser.parse(context, "(can.\u202f915)").number);
        ReferenceParser.Target bible = ReferenceParser.parse(context, "(cf. Jn\u00a03,16–18)");
        assertEquals(ReferenceParser.Kind.BIBLE, bible.kind);
        assertEquals(2, bible.chapterIndex);
        assertEquals(16, bible.verseStart);
        assertEquals(18, bible.verseEnd);
        assertNull(ReferenceParser.parse(context, "Jn 3,18–16"));
        assertNull(ReferenceParser.parse(context, "Jn 3,0"));
    }
}
