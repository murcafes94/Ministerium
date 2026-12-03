package com.fabri.ministerium;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import android.content.Context;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class Stage2ContentTest {
    @Test public void findsCommentaryIndependentlyByCanonAndContent() throws Exception {
        Context context = RuntimeEnvironment.getApplication();
        CanonCommentaryRepository.Entry entry = CanonCommentaryRepository.search(context, "can. 1", 5).get(0);
        assertEquals(1, entry.canon);
        assertTrue(CanonCommentaryRepository.search(context, "ámbito de aplicación del Codex", 5)
                .stream().anyMatch(result -> result.canon == 1));
        assertTrue(CanonCommentaryRepository.search(context, "9999", 5).isEmpty());
    }

    @Test public void retainsTheExactPrayerTextInTheReaderRepository() throws Exception {
        Context context = RuntimeEnvironment.getApplication();
        try (InputStream input = context.getAssets().open("prayers/gloria.txt");
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[1024];
            int n;
            while ((n = input.read(buffer)) != -1) output.write(buffer, 0, n);
            assertEquals(output.toString("UTF-8").trim(),
                    PrayerRepository.read(context, PrayerRepository.find("gloria")));
        }
    }
}
