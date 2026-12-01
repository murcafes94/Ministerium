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
    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        throw new IllegalStateException("Migración del catálogo no definida");
    }
}
