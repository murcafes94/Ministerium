package com.fabri.ministerium;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/** Separate metadata database; does not migrate or replace personal data. */
public final class ModuleCatalogDb extends SQLiteOpenHelper {
    public ModuleCatalogDb(Context context) { super(context, "module_catalog.db", null, 1); }
    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE modules (id TEXT PRIMARY KEY, version TEXT NOT NULL, sha256 TEXT NOT NULL, language TEXT NOT NULL, jurisdiction TEXT NOT NULL, license TEXT NOT NULL, bytes INTEGER NOT NULL, installed_at INTEGER)");
    }
    public void recordInstalled(ContentModuleDescriptor module) {
        android.content.ContentValues values = new android.content.ContentValues();
        values.put("id", module.id);
        values.put("version", module.version);
        values.put("sha256", module.sha256);
        values.put("language", module.language);
        values.put("jurisdiction", module.jurisdiction);
        values.put("license", module.license);
        values.put("bytes", module.bytes);
        values.put("installed_at", System.currentTimeMillis());
        getWritableDatabase().replaceOrThrow("modules", null, values);
    }
    public java.util.List<String> installedLabels() {
        java.util.List<String> labels = new java.util.ArrayList<>();
        try (android.database.Cursor cursor = getReadableDatabase().query("modules",
                new String[]{"id", "version"}, "installed_at IS NOT NULL", null, null, null, "id")) {
            while (cursor.moveToNext()) labels.add(cursor.getString(0) + " · " + cursor.getString(1));
        }
        return labels;
    }
    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        throw new IllegalStateException("Migración del catálogo no definida");
    }
}
