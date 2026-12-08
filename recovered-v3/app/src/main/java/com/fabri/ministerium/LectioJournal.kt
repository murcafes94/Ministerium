package com.fabri.ministerium

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray
import java.util.Locale
import java.util.UUID

internal enum class LectioStage(val title: String, val guide: String) {
    INVOCACION("Invocación al Espíritu Santo", "Pide al Espíritu Santo luz y disposición para escuchar."),
    LECTIO("Lectio", "Lee con calma. ¿Qué dice el pasaje?"),
    MEDITATIO("Meditatio", "Detente en una palabra o frase. ¿Qué ilumina de tu vida?"),
    ORATIO("Oratio", "Responde a Dios con tus propias palabras."),
    CONTEMPLATIO("Contemplatio", "Permanece en silencio ante Dios."),
    ACTIO("Actio", "Si lo deseas, escribe un compromiso concreto."),
    CONCLUSION("Oración conclusiva (opcional)", "Concluye agradeciendo o con una oración elegida por ti.")
}

internal data class LectioEntry(
    val id: String = UUID.randomUUID().toString(),
    val created: Long = System.currentTimeMillis(),
    val updated: Long = created,
    val title: String = "",
    val mode: String = "libre",
    val celebration: String = "",
    val date: String = "",
    val reference: String = "",
    val edition: String = "",
    val anchor: String = "",
    val passage: String = "",
    val steps: List<String> = List(LectioStage.entries.size) { "" },
    val stage: Int = 0,
    val state: String = "pausada",
    val tags: String = "",
    val favorite: Boolean = false
)

internal class LectioJournal(context: Context) :
    SQLiteOpenHelper(context.applicationContext, "private-lectio.db", null, 1) {

    override fun onConfigure(db: SQLiteDatabase) {
        db.rawQuery("PRAGMA secure_delete=ON", null).use { it.moveToFirst() }
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE lectio (
            id TEXT PRIMARY KEY, created INTEGER NOT NULL, updated INTEGER NOT NULL,
            title TEXT NOT NULL, mode TEXT NOT NULL, celebration TEXT NOT NULL, date TEXT NOT NULL,
            reference TEXT NOT NULL, edition TEXT NOT NULL, anchor TEXT NOT NULL, passage TEXT NOT NULL,
            steps TEXT NOT NULL, stage INTEGER NOT NULL, state TEXT NOT NULL,
            tags TEXT NOT NULL, favorite INTEGER NOT NULL, search TEXT NOT NULL)""")
        db.execSQL("CREATE INDEX lectio_recent ON lectio(favorite DESC, updated DESC)")
        try {
            db.execSQL("CREATE VIRTUAL TABLE lectio_search USING fts5(search, content='lectio', content_rowid='rowid')")
            db.execSQL("CREATE TRIGGER lectio_insert AFTER INSERT ON lectio BEGIN INSERT INTO lectio_search(rowid,search) VALUES(new.rowid,new.search); END")
            db.execSQL("CREATE TRIGGER lectio_delete AFTER DELETE ON lectio BEGIN INSERT INTO lectio_search(lectio_search,rowid,search) VALUES('delete',old.rowid,old.search); END")
            db.execSQL("""CREATE TRIGGER lectio_update AFTER UPDATE OF search ON lectio BEGIN
                INSERT INTO lectio_search(lectio_search,rowid,search) VALUES('delete',old.rowid,old.search);
                INSERT INTO lectio_search(rowid,search) VALUES(new.rowid,new.search); END""")
        } catch (error: SQLiteException) {
            // SQLite on older Android builds may omit FTS5.
            if (error.message?.contains("no such module: fts5", true) != true) throw error
        }
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        error("Migración del diario no disponible: $oldVersion a $newVersion")
    }

    fun save(entry: LectioEntry): LectioEntry = writeEntry(entry.copy(updated = System.currentTimeMillis()))

    fun restore(records: List<LectioEntry>): Int {
        val db = writableDatabase
        db.beginTransaction()
        try {
            var restored = 0
            for (record in records) if (get(record.id) == null) {
                writeEntry(record)
                restored++
            }
            db.setTransactionSuccessful()
            return restored
        } finally { db.endTransaction() }
    }

    fun related(anchor: String): List<LectioEntry> {
        if (anchor.isBlank()) return emptyList()
        return readableDatabase.rawQuery(
            "SELECT * FROM lectio WHERE instr(char(10) || anchor, char(10) || ? || '#') > 0 ORDER BY updated DESC",
            arrayOf(anchor)
        ).use { cursor -> buildList { while (cursor.moveToNext()) add(decode(cursor)) } }
    }

    private fun writeEntry(record: LectioEntry): LectioEntry {
        val values = ContentValues().apply {
            put("id", record.id); put("created", record.created); put("updated", record.updated)
            put("title", record.title); put("mode", record.mode); put("celebration", record.celebration)
            put("date", record.date); put("reference", record.reference); put("edition", record.edition)
            put("anchor", record.anchor); put("passage", record.passage)
            put("steps", JSONArray(record.steps).toString()); put("stage", record.stage)
            put("state", record.state); put("tags", record.tags); put("favorite", record.favorite)
            put("search", (listOf(record.title, record.reference, record.celebration, record.tags) +
                record.steps).joinToString("\n").lowercase(Locale.ROOT))
        }
        val db = writableDatabase
        db.beginTransaction()
        try {
            if (db.update("lectio", values, "id=?", arrayOf(record.id)) == 0)
                db.insertOrThrow("lectio", null, values)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return record
    }

    fun get(id: String): LectioEntry? =
        readableDatabase.rawQuery("SELECT * FROM lectio WHERE id=?", arrayOf(id)).use { cursor ->
            if (cursor.moveToFirst()) decode(cursor) else null
        }

    fun find(query: String): List<LectioEntry> {
        val terms = Regex("[\\p{L}\\p{N}]+").findAll(query.lowercase(Locale.ROOT)).map { it.value }.take(12).toList()
        val db = readableDatabase
        val hasFts = db.rawQuery("SELECT 1 FROM sqlite_master WHERE name='lectio_search'", null)
            .use { it.moveToFirst() }
        val where = when {
            terms.isEmpty() -> ""
            hasFts -> "WHERE rowid IN (SELECT rowid FROM lectio_search WHERE lectio_search MATCH ?)"
            else -> "WHERE " + terms.joinToString(" AND ") { "search LIKE ?" }
        }
        val args = if (hasFts && terms.isNotEmpty()) arrayOf(terms.joinToString(" AND ") { "\"$it\"*" })
            else terms.map { "%$it%" }.toTypedArray()
        return db.rawQuery("SELECT * FROM lectio $where ORDER BY favorite DESC, updated DESC", args).use { c ->
            buildList { while (c.moveToNext()) add(decode(c)) }
        }
    }

    fun delete(id: String) { writableDatabase.delete("lectio", "id=?", arrayOf(id)) }

    private fun decode(c: android.database.Cursor): LectioEntry {
        fun string(key: String) = c.getString(c.getColumnIndexOrThrow(key))
        fun long(key: String) = c.getLong(c.getColumnIndexOrThrow(key))
        val steps = JSONArray(string("steps"))
        return LectioEntry(string("id"), long("created"), long("updated"), string("title"), string("mode"),
            string("celebration"), string("date"), string("reference"), string("edition"), string("anchor"),
            string("passage"), List(LectioStage.entries.size) { steps.optString(it) }, long("stage").toInt(),
            string("state"), string("tags"), long("favorite") != 0L)
    }
}
