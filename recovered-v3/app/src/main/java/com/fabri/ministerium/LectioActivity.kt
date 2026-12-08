package com.fabri.ministerium

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.util.Calendar

/** The diary never shares an entry unless the user chooses an export destination. */
class LectioActivity : ThemedActivity() {
    companion object {
        private const val DAY = "lectio-date"
        private const val REF = "lectio-reference"
        private const val EDITION = "lectio-edition"
        private const val ANCHOR = "lectio-anchor"
        private const val PASSAGE = "lectio-passage"
        private const val EXPORT = 910
        @JvmStatic fun liturgical(context: Context, date: Calendar) =
            Intent(context, LectioActivity::class.java).putExtra(DAY, date.timeInMillis)
        @JvmStatic fun free(context: Context, reference: String, edition: String, anchor: String, passage: String) =
            Intent(context, LectioActivity::class.java).putExtra(REF, reference)
                .putExtra(EDITION, edition).putExtra(ANCHOR, anchor).putExtra(PASSAGE, passage.take(50_000))
    }

    private lateinit var journal: LectioJournal
    private lateinit var page: LinearLayout
    private lateinit var controls: LinearLayout
    private lateinit var content: LinearLayout
    private lateinit var scroll: ScrollView
    private var entry: LectioEntry? = null
    private var exportId: String? = null
    private var focusRequested = false
    private var focusEntered = false
    private var timer: CountDownTimer? = null
    private var silenceRemaining = 0L
    private var timerLabel: TextView? = null
    private var editorScroll = 0

    override fun onCreate(state: Bundle?) {
        ThemeUtils.apply(this)
        super.onCreate(state)
        PrayerFocusController.recoverStaleSession(this)
        journal = LectioJournal(this)
        page = column()
        NativeUi.readerPage(page)
        val margin = NativeUi.dp(this, 16)
        page.setPadding(margin, margin, margin, margin)
        controls = column()
        content = column()
        scroll = ScrollView(this).apply { addView(content) }
        page.addView(NativeUi.header(this, "Lectio divina", false))
        page.addView(controls)
        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(page)
        exportId = state?.getString("export")
        focusRequested = state?.getBoolean("focus") ?: false
        silenceRemaining = state?.getLong("remaining") ?: 0
        editorScroll = state?.getInt("scroll") ?: 0
        val restored = state?.getString("entry")?.let(journal::get)
        when {
            restored != null -> showEditor(restored)
            state != null -> showDiary()
            intent.hasExtra(PASSAGE) && !intent.getStringExtra(PASSAGE).isNullOrBlank() -> {
                chooseFree(LectioEntry(reference = intent.getStringExtra(REF).orEmpty(),
                    edition = intent.getStringExtra(EDITION).orEmpty(), anchor = intent.getStringExtra(ANCHOR).orEmpty(),
                    passage = intent.getStringExtra(PASSAGE).orEmpty()))
            }
            intent.hasExtra(DAY) -> showReadings(Calendar.getInstance().apply { timeInMillis = intent.getLongExtra(DAY, 0L) })
            else -> showDiary()
        }
    }

    override fun onResume() {
        super.onResume()
        updateFocus()
        if (silenceRemaining > 0 && entry?.state == "en curso") beginTimer(silenceRemaining)
    }

    override fun onPause() {
        timer?.cancel()
        timer = null
        leaveFocus()
        super.onPause()
    }

    override fun onSaveInstanceState(state: Bundle) {
        state.putString("entry", entry?.id)
        state.putString("export", exportId)
        state.putBoolean("focus", focusRequested)
        state.putLong("remaining", silenceRemaining)
        state.putInt("scroll", scroll.scrollY)
        super.onSaveInstanceState(state)
    }

    override fun onDestroy() {
        timer?.cancel()
        journal.close()
        super.onDestroy()
    }

    private fun showDiary() {
        entry = null
        editorScroll = 0
        focusRequested = false
        leaveFocus()
        stopTimer()
        clear()
        controls.addView(button("Lectio de hoy") { showReadings(Calendar.getInstance()) })
        controls.addView(button("Elegir pasaje en la Biblia") { startActivity(Intent(this, BibleActivity::class.java)) })
        val query = field("Buscar en mi diario", "", true)
        content.addView(query)
        val results = column()
        content.addView(results)
        fun update(term: String) {
            results.removeAllViews()
            journal.find(term).forEach { record ->
                val label = record.title.ifBlank { record.reference.ifBlank { "Lectio personal" } }
                results.addView(button((if (record.favorite) "★ " else "") + label + " · " + record.state) {
                    showEditor(record)
                })
            }
            if (results.childCount == 0) results.addView(label("No hay lectios para esta búsqueda."))
        }
        update("")
        watch(query, ::update)
    }

    private fun chooseFree(passage: LectioEntry) {
        val previous = journal.find("").filter {
            it.mode == "libre" && it.edition == passage.edition && it.passage.length < 150_000
        }.take(20)
        if (previous.isEmpty()) {
            start(passage)
            return
        }
        showDiary()
        val options = listOf("Crear una lectio nueva") + previous.map { "Añadir a " + it.title.ifBlank { it.reference } }
        AlertDialog.Builder(this).setTitle("Guardar el pasaje en Lectio")
            .setItems(options.toTypedArray()) { _, which ->
                if (which == 0) start(passage)
                else {
                    val old = previous[which - 1]
                    val joined = "${old.passage}\n\n${passage.reference}\n${passage.passage}"
                    showEditor(journal.save(old.copy(passage = joined, state = "en curso",
                        reference = listOf(old.reference, passage.reference).distinct().joinToString("; "),
                        anchor = listOf(old.anchor, passage.anchor).distinct().joinToString("\n"))))
                }
            }.setNegativeButton("Cancelar", null).show()
    }

    private fun showReadings(date: Calendar) {
        clear()
        controls.addView(button("Mi diario") { showDiary() })
        val celebration = runCatching { LiturgicalResolver.resolve(this, date).celebration }.getOrDefault("")
        val rule = LectionaryRuleEngine.resolve(this, date)
        content.addView(label(celebration))
        content.addView(label(rule.summary()))
        val readings = MissalV5Readings.load(this, date)
        if (readings == null) {
            content.addView(label("No hay lecturas locales verificadas para esta fecha."))
            return
        }
        content.addView(label(readings.sourceLabel))
        val matched = LectioSource.sameCelebration(celebration, readings.sourceCelebration)
        if (readings.sourceCelebration.isNotBlank()) content.addView(label(readings.sourceCelebration))
        if (!matched) content.addView(label(
            "La copia local no permite confirmar la celebración del calendario. Puedes usar sus pasajes en lectio libre."))
        val day = String.format(java.util.Locale.ROOT, "%04d-%02d-%02d",
            date.get(Calendar.YEAR), date.get(Calendar.MONTH) + 1, date.get(Calendar.DAY_OF_MONTH))
        for (reading in readings.readings.filter { it.body.isNotBlank() && it.id != "acclamation" }) {
            content.addView(button(listOf(reading.title, reading.reference).filter(String::isNotBlank).joinToString(" · ")) {
                start(LectioEntry(mode = if (matched) "litúrgica" else "libre",
                    celebration = if (matched) celebration else "", date = day,
                    reference = reading.reference.ifBlank { reading.title }, edition = readings.sourceLabel,
                    anchor = "leccionario:$day:${reading.id}", passage = reading.body))
            })
        }
    }

    private fun start(record: LectioEntry) { showEditor(journal.save(record.copy(state = "en curso"))) }

    private fun save(change: (LectioEntry) -> LectioEntry) {
        entry?.let {
            try { entry = journal.save(change(it)) }
            catch (_: android.database.sqlite.SQLiteException) {
                Toast.makeText(this, "No se pudo guardar el diario.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun showEditor(record: LectioEntry) {
        entry = record
        clear()
        controls.addView(button("Consultar pasaje · ${record.reference}") { showPassage() })
        controls.addView(button("Mi diario") {
            if (entry?.state == "en curso") save { it.copy(state = "pausada") }
            showDiary()
        })
        val stage = LectioStage.entries[record.stage.coerceIn(LectioStage.entries.indices)]
        val stageIndex = stage.ordinal
        content.addView(label("${record.mode} · ${record.state} · ${stageIndex + 1} de ${LectioStage.entries.size}"))
        content.addView(label(stage.title).apply { textSize = 22f })
        content.addView(label(stage.guide))
        val note = field("Escritura opcional", record.steps[stageIndex], false)
        content.addView(note)
        watch(note) { value -> save { current ->
            current.copy(steps = current.steps.toMutableList().also { it[stageIndex] = value })
        } }
        val nav = LinearLayout(this)
        if (stageIndex > 0) nav.addView(button("Anterior") { changeStage(stageIndex - 1) })
        if (stageIndex < LectioStage.entries.lastIndex) nav.addView(button("Siguiente") { changeStage(stageIndex + 1) })
        content.addView(nav)
        content.addView(button(if (record.state == "en curso") "Pausar" else "Reanudar") {
            val active = entry?.state == "en curso"
            save { it.copy(state = if (active) "pausada" else "en curso") }
            if (active) { timer?.cancel(); timer = null }
            else if (silenceRemaining > 0) beginTimer(silenceRemaining)
            updateFocus()
            entry?.let(::showEditor)
        })
        content.addView(button("Concluir sesión") {
            save { it.copy(state = "concluida") }
            stopTimer()
            leaveFocus()
            entry?.let(::showEditor)
        })
        content.addView(button("Temporizador de silencio") { chooseTimer() })
        timerLabel = label("").also(content::addView)
        renderTimer()
        content.addView(button(if (focusRequested) "Desactivar No molestar" else "Activar No molestar") {
            focusRequested = !focusRequested
            if (focusRequested && !PrayerFocusController.hasPolicyAccess(this))
                PrayerFocusController.requestPolicyAccess(this)
            updateFocus()
            entry?.let(::showEditor)
        })
        content.addView(button("Título, etiquetas y favorito") { editDetails() })
        content.addView(button("Exportar como MinisteriumTeX") { export() })
        content.addView(button("Eliminar del diario") {
            AlertDialog.Builder(this).setTitle("Eliminar esta lectio")
                .setMessage("Se eliminarán las siete etapas de este registro.")
                .setPositiveButton("Eliminar") { _, _ -> entry?.let { journal.delete(it.id) }; showDiary() }
                .setNegativeButton("Cancelar", null).show()
        })
        if (editorScroll > 0) {
            val y = editorScroll
            editorScroll = 0
            scroll.post { scroll.scrollTo(0, y) }
        }
    }

    private fun changeStage(index: Int) { save { it.copy(stage = index) }; entry?.let(::showEditor) }

    private fun showPassage() {
        val record = entry ?: return
        val body = label(record.passage).apply {
            NativeUi.readerBody(this@LectioActivity, this)
            setPadding(NativeUi.dp(this@LectioActivity, 20), NativeUi.dp(this@LectioActivity, 12),
                NativeUi.dp(this@LectioActivity, 20), NativeUi.dp(this@LectioActivity, 12))
        }
        AlertDialog.Builder(this).setTitle(record.reference)
            .setView(ScrollView(this).apply { addView(body) }).setPositiveButton("Volver", null).show()
    }

    private fun editDetails() {
        val record = entry ?: return
        val title = field("Título opcional", record.title, true)
        val tags = field("Etiquetas", record.tags, true)
        val favorite = android.widget.CheckBox(this).apply { text = "Favorito"; isChecked = record.favorite }
        val form = column().apply { addView(title); addView(tags); addView(favorite) }
        AlertDialog.Builder(this).setTitle("Detalles de la lectio").setView(form)
            .setNegativeButton("Cancelar", null).setPositiveButton("Guardar") { _, _ ->
                save { it.copy(title = title.text.toString(), tags = tags.text.toString(), favorite = favorite.isChecked) }
            }.show()
    }

    private fun updateFocus() {
        val needed = focusRequested && entry?.state == "en curso"
        if (needed && !focusEntered) focusEntered = PrayerFocusController.enterExplicit(this)
        if (!needed) leaveFocus()
    }

    private fun leaveFocus() {
        if (focusEntered) PrayerFocusController.exit(this)
        focusEntered = false
    }

    private fun chooseTimer() {
        if (entry?.state != "en curso") {
            Toast.makeText(this, "Reanuda la sesión para iniciar el silencio.", Toast.LENGTH_SHORT).show()
            return
        }
        AlertDialog.Builder(this).setTitle("Tiempo de silencio")
            .setItems(arrayOf("2 minutos", "5 minutos", "10 minutos")) { _, choice ->
                beginTimer(listOf(2L, 5L, 10L)[choice] * 60_000)
            }.setNeutralButton("Cancelar temporizador") { _, _ -> stopTimer() }
            .setNegativeButton("Cerrar", null).show()
    }

    private fun beginTimer(duration: Long) {
        timer?.cancel()
        silenceRemaining = duration
        timer = object : CountDownTimer(duration, 1000) {
            override fun onTick(left: Long) {
                silenceRemaining = left
                renderTimer()
            }
            override fun onFinish() {
                silenceRemaining = 0
                timer = null
                renderTimer()
                Toast.makeText(this@LectioActivity, "Terminó el tiempo de silencio.", Toast.LENGTH_SHORT).show()
            }
        }.start()
    }

    private fun renderTimer() {
        val seconds = (silenceRemaining + 999) / 1000
        timerLabel?.text = if (seconds == 0L) "" else String.format(java.util.Locale.ROOT,
            "Silencio · %d:%02d", seconds / 60, seconds % 60)
    }

    private fun stopTimer() {
        timer?.cancel()
        timer = null
        silenceRemaining = 0
        renderTimer()
    }

    private fun export() {
        exportId = entry?.id ?: return
        startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
            .setType("text/plain").putExtra(Intent.EXTRA_TITLE, "lectio-${exportId}.tex"), EXPORT)
    }

    @Deprecated("Android callback")
    override fun onBackPressed() {
        if (entry?.state == "en curso") save { it.copy(state = "pausada") }
        super.onBackPressed()
    }

    @Deprecated("Android callback")
    override fun onActivityResult(request: Int, result: Int, data: Intent?) {
        super.onActivityResult(request, result, data)
        if (request != EXPORT || result != RESULT_OK) return
        val uri = data?.data ?: return
        val record = exportId?.let(journal::get) ?: return
        val success = runCatching {
            requireNotNull(contentResolver.openOutputStream(uri, "wt")).bufferedWriter().use { it.write(LectioExport.tex(record)) }
        }.isSuccess
        Toast.makeText(this, if (success) "Lectio exportada." else "No se pudo exportar.", Toast.LENGTH_LONG).show()
    }

    private fun clear() { controls.removeAllViews(); content.removeAllViews(); scroll.scrollTo(0, 0) }
    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    private fun label(value: String) = TextView(this).apply {
        text = value; textSize = 16f
        setTextColor(android.graphics.Color.parseColor(ReaderVisualPalette.from(this@LectioActivity).ink))
    }
    private fun button(title: String, action: () -> Unit) = Button(this).apply {
        text = title; isAllCaps = false; setOnClickListener { action() }
    }
    private fun field(hint: String, value: String, single: Boolean) = EditText(this).apply {
        this.hint = hint; setSingleLine(single); setText(value); isSaveEnabled = false
        filters = arrayOf(android.text.InputFilter.LengthFilter(if (single) 240 else 25_000))
        if (!single) { minLines = 5; gravity = android.view.Gravity.TOP }
    }
    private fun watch(field: EditText, change: (String) -> Unit) {
        field.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { change(s?.toString().orEmpty()) }
            override fun afterTextChanged(s: Editable?) {}
        })
    }
}

internal object LectioExport {
    /** Data-only MinisteriumTeX profile. Encoded fields cannot introduce TeX commands. */
    fun tex(entry: LectioEntry): String = buildString {
        appendLine("% MinisteriumTeX lectio · formato 1 · UTF-8/Base64")
        fun field(key: String, value: String) {
            val encoded = android.util.Base64.encodeToString(value.toByteArray(Charsets.UTF_8),
                android.util.Base64.NO_WRAP)
            appendLine("\\lectiocampo{$key}{$encoded}")
        }
        field("id", entry.id)
        field("creada", entry.created.toString())
        field("editada", entry.updated.toString())
        field("titulo", entry.title)
        field("modalidad", entry.mode)
        field("celebracion", entry.celebration)
        field("fecha", entry.date)
        field("referencia", entry.reference)
        field("edicion", entry.edition)
        field("ancla", entry.anchor)
        field("estado", entry.state)
        field("paso", entry.stage.toString())
        field("pasaje", entry.passage)
        field("etiquetas", entry.tags)
        field("favorito", entry.favorite.toString())
        LectioStage.entries.forEach { field(it.name.lowercase(java.util.Locale.ROOT), entry.steps[it.ordinal]) }
    }
}


internal object LectioSource {
    fun sameCelebration(local: String, source: String): Boolean {
        fun key(label: String) = java.text.Normalizer.normalize(label, java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "").lowercase(java.util.Locale.ROOT)
            .replace(Regex("\\((?:solemnidad|fiesta|memoria(?: obligatoria| libre)?|feria)\\)"), "")
            .replace(Regex("[^a-z0-9]+"), " ").trim()
        val localKey = key(local)
        return localKey.isNotEmpty() && localKey == key(source)
    }
}
