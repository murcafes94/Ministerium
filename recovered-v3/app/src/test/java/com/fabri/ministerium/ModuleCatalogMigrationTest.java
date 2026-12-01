package com.fabri.ministerium;

import static org.junit.Assert.assertEquals;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import androidx.room.Room;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class ModuleCatalogMigrationTest {
    @Test public void retainsPreviouslyInstalledModule() {
        Context context = RuntimeEnvironment.getApplication();
        String name = "migration-catalog-test.db";
        context.deleteDatabase(name);
        try {
            try (SQLiteDatabase legacy = context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null)) {
                legacy.execSQL("CREATE TABLE modules (id TEXT PRIMARY KEY, version TEXT NOT NULL, "
                        + "sha256 TEXT NOT NULL, language TEXT NOT NULL, jurisdiction TEXT NOT NULL, "
                        + "license TEXT NOT NULL, bytes INTEGER NOT NULL, installed_at INTEGER)");
                legacy.execSQL("INSERT INTO modules VALUES ('sample', '1', 'hash', "
                        + "'es', 'EC', 'license', 23, 1234)");
                legacy.setVersion(1);
            }
            ModuleCatalogDb catalog = Room.databaseBuilder(context, ModuleCatalogDb.class, name)
                    .addMigrations(ModuleCatalogDb.MIGRATE_1_2)
                    .allowMainThreadQueries()
                    .build();
            try {
                ModuleCatalogDb.Module restored = catalog.modules().installed().get(0);
                assertEquals("sample", restored.id);
                assertEquals("1", restored.version);
                assertEquals("hash", restored.sha256);
                assertEquals("es", restored.language);
                assertEquals("EC", restored.jurisdiction);
                assertEquals("license", restored.license);
                assertEquals(23L, restored.bytes);
                assertEquals(Long.valueOf(1234), restored.installedAt);
            } finally {
                catalog.close();
            }
        } finally {
            context.deleteDatabase(name);
        }
    }
}
