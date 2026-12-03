package com.fabri.ministerium;

import android.content.Context;

import org.json.JSONArray;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** Archivo personal local con escritura atómica y migración no destructiva. */
public final class StudyStore {
    private static final String FILE = "ministerium-study-v3.json";
    private static final String PREFS = "ministerium_study_migration";
    private static final String MIGRATED = "legacy_2_3_2";

    private StudyStore() {}

    public static synchronized List<StudyEntry> all(Context context) {
        List<StudyEntry> entries = read(context);
        if (entries == null) return Collections.emptyList();
        boolean migrated = migrateLegacy(context, entries);
        boolean changed = upgradeEntries(entries);
        if ((migrated || changed) && write(context, entries) && migrated) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putBoolean(MIGRATED, true).apply();
        }
        Collections.sort(entries, (left, right) -> Long.compare(right.updatedAt, left.updatedAt));
        return entries;
    }

    public static List<StudyEntry> ofType(Context context, String type) {
        List<StudyEntry> result = new ArrayList<>();
        for (StudyEntry entry : all(context)) if (type.equals(entry.type)) result.add(entry);
        return result;
    }

    public static List<StudyEntry> forSource(Context context, String sourceKey) {
        List<StudyEntry> result = new ArrayList<>();
        for (StudyEntry entry : all(context)) {
            if (sourceKey != null && sourceKey.equals(entry.sourceKey)) result.add(entry);
        }
        return result;
    }

    public static List<StudyEntry> forContentId(Context context, String contentId) {
        List<StudyEntry> result = new ArrayList<>();
        for (StudyEntry entry : all(context)) {
            if (contentId != null && contentId.equals(entry.contentId)) result.add(entry);
        }
        return result;
    }

    public static synchronized boolean save(Context context, StudyEntry entry) {
        List<StudyEntry> entries = read(context);
        if (entries == null) return false;
        long now = System.currentTimeMillis();
        if (entry.id == null || entry.id.isEmpty()) entry.id = UUID.randomUUID().toString();
        if (entry.createdAt <= 0) entry.createdAt = now;
        entry.updatedAt = now;
        if (entry.contentId == null || entry.contentId.isEmpty()
                || entry.contentId.equals(entry.sourceKey)) {
            String canonical = ContentReference.infer(entry.sourceKey, entry.reference);
            entry.contentId = canonical.isEmpty() ? entry.sourceKey : canonical;
        }
        if (entry.anchorText == null || entry.anchorText.isEmpty()) entry.anchorText = entry.quote;
        if (entry.semanticUnitId != null && !entry.semanticUnitId.isEmpty()) {
            entry.anchorVersion = StudyEntry.CURRENT_ANCHOR_VERSION;
        }
        for (int i = entries.size() - 1; i >= 0; i--) {
            if (entry.id.equals(entries.get(i).id)) entries.remove(i);
        }
        entries.add(entry);
        return write(context, entries);
    }

    public static synchronized StudyEntry delete(Context context, String id) {
        List<StudyEntry> entries = read(context);
        if (entries == null) return null;
        StudyEntry deleted = null;
        for (int i = entries.size() - 1; i >= 0; i--) {
            if (id.equals(entries.get(i).id)) deleted = entries.remove(i);
        }
        return deleted != null && write(context, entries) ? deleted : null;
    }

    private static List<StudyEntry> read(Context context) {
        List<StudyEntry> result = new ArrayList<>();
        File file = new File(context.getFilesDir(), FILE);
        if (!file.isFile()) return result;
        try (FileInputStream input = new FileInputStream(file);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
            JSONArray values = new JSONArray(new String(output.toByteArray(),
                    StandardCharsets.UTF_8));
            for (int i = 0; i < values.length(); i++) {
                result.add(StudyEntry.fromJson(values.getJSONObject(i)));
            }
        } catch (Exception unreadable) {
            return null;
        }
        return result;
    }

    private static boolean write(Context context, List<StudyEntry> entries) {
        JSONArray values = new JSONArray();
        try {
            for (StudyEntry entry : entries) values.put(entry.toJson());
            File file = new File(context.getFilesDir(), FILE);
            File temporary = new File(context.getFilesDir(), FILE + ".tmp");
            try (FileOutputStream output = new FileOutputStream(temporary)) {
                output.write(values.toString().getBytes(StandardCharsets.UTF_8));
                output.getFD().sync();
            }
            if (temporary.renameTo(file)) return true;
            temporary.delete();
        } catch (Exception ignored) {}
        return false;
    }

    private static boolean upgradeEntries(List<StudyEntry> entries) {
        boolean changed = false;
        for (StudyEntry entry : entries) {
            String canonical = ContentReference.infer(entry.sourceKey, entry.reference);
            if (canonical == null || canonical.isEmpty()) canonical = entry.sourceKey;
            if ((entry.contentId == null || entry.contentId.isEmpty()
                    || entry.contentId.equals(entry.sourceKey))
                    && !canonical.equals(entry.contentId)) {
                entry.contentId = canonical;
                changed = true;
            }
            if (entry.anchorText == null || entry.anchorText.isEmpty()) {
                entry.anchorText = entry.quote;
                changed = true;
            }
            if (entry.anchorVersion <= 0) {
                entry.anchorVersion = entry.semanticUnitId == null || entry.semanticUnitId.isEmpty()
                        ? 1 : StudyEntry.CURRENT_ANCHOR_VERSION;
                changed = true;
            }
        }
        return changed;
    }

    private static boolean migrateLegacy(Context context, List<StudyEntry> target) {
        if (context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(MIGRATED, false)) return false;
        for (ReadingMarker marker : ReadingMarkerStore.all(context)) {
            StudyEntry entry = new StudyEntry();
            entry.id = "marker:" + marker.id;
            entry.type = StudyEntry.HIGHLIGHT;
            entry.category = category(marker.source);
            entry.source = marker.source;
            entry.sourceKey = marker.sourceKey;
            entry.contentId = ContentReference.infer(marker.sourceKey, marker.citation);
            entry.reference = marker.citation;
            entry.title = marker.citation;
            entry.quote = marker.quote;
            entry.anchorText = marker.quote;
            entry.color = "gold".equals(marker.color) ? "yellow" : marker.color;
            entry.anchorVersion = 1;
            entry.createdAt = marker.createdAt > 0 ? marker.createdAt : System.currentTimeMillis();
            entry.updatedAt = entry.createdAt;
            addLegacyIfAbsent(target, entry);
        }
        for (ReflectionEntry reflection : ReflectionStore.all(context)) {
            StudyEntry entry = new StudyEntry();
            entry.id = "reflection:" + reflection.id;
            entry.type = StudyEntry.MEDITATION;
            entry.category = category(reflection.source);
            entry.source = reflection.source;
            entry.sourceKey = reflection.sourceKey;
            entry.contentId = ContentReference.infer(reflection.sourceKey, reflection.subtitle);
            entry.title = reflection.title;
            entry.reference = reflection.subtitle;
            entry.quote = reflection.quote;
            entry.anchorText = reflection.quote;
            entry.body = reflection.reflection;
            entry.anchorVersion = 1;
            entry.createdAt = System.currentTimeMillis();
            entry.updatedAt = entry.createdAt;
            addLegacyIfAbsent(target, entry);
        }
        return true;
    }

    private static void addLegacyIfAbsent(List<StudyEntry> target, StudyEntry imported) {
        for (StudyEntry existing : target) {
            if (imported.id.equals(existing.id)) return;
        }
        target.add(imported);
    }

    private static String category(String source) {
        if (source == null) return "Documentos/libros";
        String value = source.toLowerCase(java.util.Locale.ROOT);
        if (value.contains("biblia")) return "Biblia";
        if (value.contains("misa") || value.contains("lectura")) return "Lecturas del día";
        if (value.contains("liturgia") || value.contains("hora")) return "Liturgia";
        return "Documentos/libros";
    }
}
