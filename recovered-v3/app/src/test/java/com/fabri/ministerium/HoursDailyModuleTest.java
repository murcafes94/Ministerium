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
                        .put("title", "Santos Basilio Magno y Gregorio de Nacianzo, obispos y doctores de la Iglesia")
                        .put("hours", hours);
                // A module cannot replace an obligatory memorial by an unrelated office.
                LiturgicalEvent memorial = new LiturgicalEvent(date, options.getString("title"), "M", "I", "");
                JSONObject unrelated = new JSONObject(options.toString()).put("title", "Prueba");
                assertNull(HoursPublishedPolicy.eligible(
                        new JSONObject().put("options", new JSONArray().put(unrelated)),
                        java.util.Collections.singletonList(memorial)));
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

    @Test public void editorialHoursPreserveEveryParagraphAcrossTwoSeasons() throws Exception {
        Context context = RuntimeEnvironment.getApplication();
        for (String date : new String[]{"2026-03-09", "2026-05-06"}) {
            for (String hour : new String[]{"lauds", "vespers", "office"}) {
                String path = date + "/day/" + hour + ".json";
                String raw;
                try (java.io.InputStream input = context.getAssets().open("hours-daily/" + path)) {
                    raw = new String(input.readAllBytes(), StandardCharsets.UTF_8);
                }
                JSONArray original = new JSONObject(raw).getJSONArray("paragraphs");
                HoursNativeDocument document = HoursDailyRepository.document(context, path, date, hour);
                java.util.StringJoiner expected = new java.util.StringJoiner("\n\n");
                java.util.StringJoiner assembled = new java.util.StringJoiner("\n\n");
                java.util.Set<String> ids = new java.util.HashSet<>();
                for (int index = 0; index < original.length(); index++) expected.add(original.getString(index));
                for (HoursBlock block : document.getBlocks()) {
                    assertTrue(block.getSectionId().startsWith(date + "." + hour + "."));
                    assertTrue(ids.add(block.getSectionId()));
                    assembled.add(block.getBody());
                }
                assertEquals(expected.toString(), assembled.toString());
                assertEquals(1L, document.getBlocks().stream()
                        .filter(block -> block.getType() == HoursBlockType.HYMN).count());
                if ("office".equals(hour)) {
                    assertEquals(HoursBlockType.FIRST_READING, document.getBlocks().get(3).getType());
                    assertEquals(HoursBlockType.RESPONSORY, document.getBlocks().get(4).getType());
                    assertEquals(HoursBlockType.SECOND_READING, document.getBlocks().get(5).getType());
                    assertEquals(HoursBlockType.RESPONSORY, document.getBlocks().get(6).getType());
                }
            }
        }
    }

    private static void write(ZipOutputStream zip, String path, JSONObject object) throws IOException {
        zip.putNextEntry(new ZipEntry(path));
        zip.write(object.toString().getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }
}
