package com.fabri.ministerium;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.util.Calendar;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class HoursDailyModuleTest {
    @Test public void usesTheVerifiedModuleForMissingDatesAndRejectsChangedArchives() throws Exception {
        Context context = RuntimeEnvironment.getApplication();
        ExecutorService worker = Executors.newSingleThreadExecutor();
        try {
            worker.submit(() -> {
                String date = "2027-01-02";
                String path = date + "/day/lauds.json";
                Calendar selected = Calendar.getInstance();
                selected.clear();
                selected.set(2027, Calendar.JANUARY, 2);
                assertNull(HoursDailyRepository.day(context, selected));

                File temporary = File.createTempFile("hours-daily", ".zip", context.getCacheDir());
                JSONObject hours = new JSONObject().put("lauds", path)
                        .put("vespers", "2027-01-03/day/vespers.json")
                        .put("office", date + "/day/office.json");
                JSONObject options = new JSONObject().put("id", "example")
                        .put("title", "Prueba").put("hours", hours);
                JSONObject manifest = new JSONObject().put("schema", 1).put("days",
                        new JSONObject().put(date, new JSONObject().put("date", date)
                                .put("options", new JSONArray().put(options))));
                try (ZipOutputStream zip = new ZipOutputStream(new FileOutputStream(temporary))) {
                    write(zip, "hours-daily/manifest.json", manifest);
                    write(zip, "hours-daily/" + path, new JSONObject().put("date", date)
                            .put("paragraphs", new JSONArray().put("Documento de prueba")));
                }

                String id = "hours-daily-2027-01";
                String sha256 = ContentIntegrity.sha256(temporary);
                ContentModuleDescriptor descriptor = new ContentModuleDescriptor(new JSONObject()
                        .put("id", id).put("version", "1").put("sha256", sha256)
                        .put("bytes", temporary.length()).put("jurisdiction", "EC")
                        .put("language", "es").put("license", "Test fixture"));
                File archive = ModuleArchiveStore.target(context, descriptor);
                assertTrue(temporary.renameTo(archive));
                ModuleCatalogDb.open(context).recordInstalled(descriptor);

                JSONObject day = HoursDailyRepository.day(context, selected);
                assertNotNull(day);
                assertEquals(id, day.getString("module"));
                JSONObject published = day.getJSONArray("options").getJSONObject(0).getJSONObject("hours");
                assertFalse(published.has("vespers"));
                assertFalse(published.has("office"));
                String reference = published.getString("lauds");
                HoursNativeDocument document = HoursDailyRepository.document(context, reference, date, "Laudes");
                assertEquals("Documento de prueba", document.getBlocks().get(0).getBody());

                try (RandomAccessFile file = new RandomAccessFile(archive, "rw")) {
                    file.write(0);
                }
                assertThrows(IOException.class,
                        () -> HoursDailyRepository.document(context, reference, date, "Laudes"));
                return null;
            }).get();
        } finally {
            worker.shutdownNow();
        }
    }

    @Test public void preservesEveryParagraphOfBundledLaudsAndIdentifiesItsParts() throws Exception {
        Context context = RuntimeEnvironment.getApplication();
        String date = "2026-03-09";
        String path = date + "/day/lauds.json";
        String raw;
        try (java.io.InputStream input = context.getAssets().open("hours-daily/" + path)) {
            raw = new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
        JSONArray original = new JSONObject(raw).getJSONArray("paragraphs");
        HoursNativeDocument document = HoursDailyRepository.document(context, path, date, "Laudes");
        int blockIndex = 0;
        java.util.Set<HoursBlockType> roles = java.util.EnumSet.noneOf(HoursBlockType.class);
        for (int index = 0; index < original.length(); index++) {
            String paragraph = original.getString(index).trim();
            if (paragraph.isEmpty()) continue;
            HoursBlock block = document.getBlocks().get(blockIndex++);
            roles.add(block.getType());
            assertEquals(paragraph, block.getTitle().isEmpty() ? block.getBody() : block.getTitle());
        }
        assertEquals(blockIndex, document.getBlocks().size());
        assertTrue(roles.contains(HoursBlockType.HYMN));
        assertTrue(roles.contains(HoursBlockType.ANTIPHON));
        assertTrue(roles.contains(HoursBlockType.PSALMODY));
        assertTrue(roles.contains(HoursBlockType.READING));
        assertTrue(roles.contains(HoursBlockType.RESPONSORY));
        assertTrue(roles.contains(HoursBlockType.INTERCESSIONS));
    }

    private static void write(ZipOutputStream zip, String path, JSONObject object) throws IOException {
        zip.putNextEntry(new ZipEntry(path));
        zip.write(object.toString().getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }
}
