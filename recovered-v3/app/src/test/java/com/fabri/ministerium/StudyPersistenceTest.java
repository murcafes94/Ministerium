package com.fabri.ministerium;

import static org.junit.Assert.*;
import android.content.Context;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class StudyPersistenceTest {
    @Test public void editsTheSameNoteThenDeletesIt() {
        Context context = RuntimeEnvironment.getApplication();
        StudyEntry note = new StudyEntry();
        note.title = "Primera";
        assertTrue(StudyStore.save(context, note));
        note.title = "Editada";
        assertTrue(StudyStore.save(context, note));
        assertEquals(1, StudyStore.all(context).size());
        assertEquals("Editada", StudyStore.all(context).get(0).title);
        assertEquals(note.id, StudyStore.delete(context, note.id).id);
        assertTrue(StudyStore.all(context).isEmpty());
    }

    @Test public void preservesUnreadableStorageAndDoesNotMarkMigrationComplete() throws Exception {
        Context context = RuntimeEnvironment.getApplication();
        File file = new File(context.getFilesDir(), "ministerium-study-v3.json");
        byte[] broken = "{contenido incompleto".getBytes(StandardCharsets.UTF_8);
        Files.write(file.toPath(), broken);
        assertTrue(StudyStore.all(context).isEmpty());
        assertFalse(StudyStore.save(context, new StudyEntry()));
        assertNull(StudyStore.delete(context, "item"));
        assertArrayEquals(broken, Files.readAllBytes(file.toPath()));
        assertFalse(context.getSharedPreferences("ministerium_study_migration", Context.MODE_PRIVATE)
                .getBoolean("legacy_2_3_2", false));
    }
}
