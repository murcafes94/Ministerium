package com.fabri.ministerium;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Dao;
import androidx.room.Database;
import androidx.room.Entity;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.PrimaryKey;
import androidx.room.Query;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;
import java.util.ArrayList;
import java.util.List;

@Database(entities = ModuleCatalogDb.Module.class, version = 2, exportSchema = true)
public abstract class ModuleCatalogDb extends RoomDatabase {
    static final String NAME = "module_catalog.db";
    private static ModuleCatalogDb instance;

    static final Migration MIGRATE_1_2 = new Migration(1, 2) {
        @Override public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE modules_v2 (id TEXT NOT NULL PRIMARY KEY, version TEXT NOT NULL, "
                    + "sha256 TEXT NOT NULL, language TEXT NOT NULL, jurisdiction TEXT NOT NULL, "
                    + "license TEXT NOT NULL, bytes INTEGER NOT NULL, installed_at INTEGER)");
            db.execSQL("INSERT INTO modules_v2 SELECT id, version, sha256, language, jurisdiction, "
                    + "license, bytes, installed_at FROM modules");
            db.execSQL("DROP TABLE modules");
            db.execSQL("ALTER TABLE modules_v2 RENAME TO modules");
        }
    };

    public static synchronized ModuleCatalogDb open(Context context) {
        if (instance == null) {
            instance = Room.databaseBuilder(context.getApplicationContext(), ModuleCatalogDb.class, NAME)
                    .addMigrations(MIGRATE_1_2)
                    .build();
        }
        return instance;
    }

    public abstract Modules modules();

    public void recordInstalled(ContentModuleDescriptor descriptor) {
        modules().save(installedRow(descriptor));
    }

    static Module installedRow(ContentModuleDescriptor descriptor) {
        Module row = new Module();
        row.id = descriptor.id;
        row.version = descriptor.version;
        row.sha256 = descriptor.sha256;
        row.language = descriptor.language;
        row.jurisdiction = descriptor.jurisdiction;
        row.license = descriptor.license;
        row.bytes = descriptor.bytes;
        row.installedAt = System.currentTimeMillis();
        return row;
    }

    public List<String> installedLabels() {
        List<String> labels = new ArrayList<>();
        for (Module module : modules().installed()) labels.add(module.id + " · " + module.version);
        return labels;
    }

    @Dao
    public interface Modules {
        @Query("SELECT * FROM modules WHERE installed_at IS NOT NULL ORDER BY id")
        List<Module> installed();

        @Query("SELECT * FROM modules WHERE id = :id AND installed_at IS NOT NULL LIMIT 1")
        Module installedById(String id);

        @Insert(onConflict = OnConflictStrategy.REPLACE)
        void save(Module module);
    }

    @Entity(tableName = "modules")
    public static class Module {
        @PrimaryKey @NonNull public String id = "";
        @NonNull public String version = "";
        @NonNull public String sha256 = "";
        @NonNull public String language = "";
        @NonNull public String jurisdiction = "";
        @NonNull public String license = "";
        public long bytes;
        @ColumnInfo(name = "installed_at") public Long installedAt;
    }
}
