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
        private const val CREATE_BACKUP = 911
        private const val OPEN_BACKUP = 912
        private const val DEVICE_AUTH = 913
        private const val RELATED = "lectio-related"
        @JvmStatic fun related(context: Context, anchor: String) =
            Intent(context, LectioActivity::class.java).putExtra(RELATED, anchor)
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
    private val privacy get() = getSharedPreferences("lectio-privacy", MODE_PRIVATE)
    private var locked = false
    private var authenticating = false
    private var needsInitialScreen = true
    private var reopenId: String? = null
    private var pendingFile: Pair<Int, android.net.Uri>? = null
    private var authentication: android.os.CancellationSignal? = null
    private var privateDialog: AlertDialog? = null
    private val worker = java.util.concurrent.Executors.newSingleThreadExecutor()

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
        reopenId = state?.getString("entry")
        needsInitialScreen = state == null
        locked = privacy.getBoolean("lock", false)
        applyScreenPrivacy()
        if (locked) showLocked() else unlock()
    }

    private fun unlock() {
        locked = false
        if (privacy.getBoolean("lock", false)) {
            window.setFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE,
                android.view.WindowManager.LayoutParams.FLAG_SECURE)
        }
        val restored = reopenId?.let(journal::get)
        reopenId = null
        val initial = needsInitialScreen
        needsInitialScreen = false
        when {
            restored != null -> showEditor(restored)
            !initial -> showDiary()
            intent.hasExtra(RELATED) -> showRelated(intent.getStringExtra(RELATED).orEmpty())
            intent.hasExtra(PASSAGE) && !intent.getStringExtra(PASSAGE).isNullOrBlank() -> {
                chooseFree(LectioEntry(reference = intent.getStringExtra(REF).orEmpty(),
                    edition = intent.getStringExtra(EDITION).orEmpty(), anchor = intent.getStringExtra(ANCHOR).orEmpty(),
                    passage = intent.getStringExtra(PASSAGE).orEmpty()))
            }
            intent.hasExtra(DAY) -> showReadings(Calendar.getInstance().apply { timeInMillis = intent.getLongExtra(DAY, 0L) })
            else -> showDiary()
        }
        pendingFile?.let { (request, uri) -> pendingFile = null; handleFile(request, uri) }
        updateFocus()
        if (silenceRemaining > 0 && entry?.state == "en curso" && timer == null) beginTimer(silenceRemaining)
    }

    private fun applyScreenPrivacy() {
        val flag = android.view.WindowManager.LayoutParams.FLAG_SECURE
        if (privacy.getBoolean("screen", false) || privacy.getBoolean("lock", false)) window.addFlags(flag)
        else window.clearFlags(flag)
    }

    private fun showLocked() {
        clear()
        controls.addView(button("Desbloquear mi diario") { authenticate() })
    }

    private fun authenticate() {
        if (authenticating) return
        val keyguard = getSystemService(Context.KEYGUARD_SERVICE) as android.app.KeyguardManager
        if (!keyguard.isDeviceSecure) {
            Toast.makeText(this, "Configura un bloqueo seguro en Android para abrir el diario.", Toast.LENGTH_LONG).show()
            return
        }
        authenticating = true
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            val signal = android.os.CancellationSignal()
            authentication = signal
            android.hardware.biometrics.BiometricPrompt.Builder(this).setTitle("Desbloquear Lectio")
                .setAllowedAuthenticators(android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                .build().authenticate(signal, mainExecutor, object : android.hardware.biometrics.BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: android.hardware.biometrics.BiometricPrompt.AuthenticationResult) {
                        authenticating = false
                        authentication = null
                        if (!isFinishing && !isDestroyed) unlock()
                    }
                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        authenticating = false
                        authentication = null
                    }
                })
        } else {
            val confirmation = keyguard.createConfirmDeviceCredentialIntent("Desbloquear Lectio", null)
            if (confirmation != null) startActivityForResult(confirmation, DEVICE_AUTH)
            else authenticating = false
        }
    }

    override fun onStop() {
        if (privacy.getBoolean("lock", false) && !locked) {
            reopenId = entry?.id
            editorScroll = scroll.scrollY
            locked = true
            entry = null
            privateDialog?.dismiss()
            privateDialog = null
            showLocked()
        }
        super.onStop()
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
        state.putString("entry", entry?.id ?: reopenId)
        state.putString("export", exportId)
        state.putBoolean("focus", focusRequested)
        state.putLong("remaining", silenceRemaining)
        state.putInt("scroll", scroll.scrollY)
        super.onSaveInstanceState(state)
    }

    override fun onDestroy() {
        timer?.cancel()
        authentication?.cancel()
        worker.execute { journal.close() }
        worker.shutdown()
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
        content.addView(button("Privacidad y copias") { showPrivacy() })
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

    private fun showRelated(anchor: String) {
        clear()
        controls.addView(button("Mi diario") { showDiary() })
        content.addView(label("Lectios del mismo capítulo y edición"))
        val related = journal.related(anchor)
        if (related.isEmpty()) content.addView(label("Aún no hay registros vinculados."))
        related.forEach { record ->
            val date = java.text.DateFormat.getDateInstance().format(java.util.Date(record.created))
            content.addView(button("${record.reference} · $date") { showEditor(record) })
        }
    }

    private fun showPrivacy() {
        clear()
        controls.addView(button("Mi diario") { showDiary() })
        val keyguard = getSystemService(Context.KEYGUARD_SERVICE) as android.app.KeyguardManager
        content.addView(button(if (privacy.getBoolean("lock", false)) "Desactivar bloqueo del diario" else "Activar bloqueo del diario") {
            if (!privacy.getBoolean("lock", false) && !keyguard.isDeviceSecure) {
                Toast.makeText(this, "Configura primero un bloqueo seguro en Android.", Toast.LENGTH_LONG).show()
            } else {
                val enabled = !privacy.getBoolean("lock", false)
                privacy.edit().putBoolean("lock", enabled).apply()
                applyScreenPrivacy()
                if (enabled) { locked = true; showLocked(); authenticate() } else showPrivacy()
            }
        })
        content.addView(button(if (privacy.getBoolean("screen", false)) "Permitir capturas" else "Bloquear capturas y vistas previas") {
            privacy.edit().putBoolean("screen", !privacy.getBoolean("screen", false)).apply()
            applyScreenPrivacy()
            showPrivacy()
        })
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            content.addView(button("Guardar copia cifrada") {
                startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                    .setType("application/octet-stream").putExtra(Intent.EXTRA_TITLE, "diario-lectio.mlbx"), CREATE_BACKUP)
            })
            content.addView(button("Restaurar copia cifrada") {
                startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                    .setType("application/octet-stream"), OPEN_BACKUP)
            })
        } else content.addView(label("Las copias cifradas requieren Android 8.0 o posterior."))
    }

    private fun handleFile(request: Int, uri: android.net.Uri) {
        if (request == EXPORT) {
            val record = exportId?.let(journal::get) ?: return
            val ok = runCatching {
                requireNotNull(contentResolver.openOutputStream(uri, "wt")).bufferedWriter().use { it.write(LectioExport.tex(record)) }
            }.isSuccess
            Toast.makeText(this, if (ok) "Lectio exportada." else "No se pudo exportar.", Toast.LENGTH_LONG).show()
            return
        }
        if (android.os.Build.VERSION.SDK_INT < 26 || request !in setOf(OPEN_BACKUP, CREATE_BACKUP)) return
        val password = field("Frase secreta, mínimo 12 caracteres", "", true).apply {
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val confirm = if (request == CREATE_BACKUP) field("Repetir frase secreta", "", true).apply {
            inputType = password.inputType
        } else null
        val form = column().apply { addView(password); confirm?.let { addView(it) } }
        val dialog = AlertDialog.Builder(this).setTitle(if (confirm != null) "Cifrar mi diario" else "Abrir copia cifrada")
            .setView(form).setNegativeButton("Cancelar", null).setPositiveButton("Continuar", null).create()
        privateDialog = dialog
        dialog.window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        dialog.setOnShowListener {
            dialog.window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val input = password.text
                if (input.length < 12 || (confirm != null && !android.text.TextUtils.equals(input, confirm.text))) {
                    password.error = "Usa al menos 12 caracteres y comprueba que coincidan."
                    return@setOnClickListener
                }
                val secret = CharArray(input.length) { input[it] }
                input.clear()
                confirm?.text?.clear()
                dialog.dismiss()
                worker.execute {
                    val message = try {
                        if (request == CREATE_BACKUP) {
                            val data = LectioBackup.encrypt(journal.find(""), secret)
                            requireNotNull(contentResolver.openOutputStream(uri, "wt")).use { it.write(data) }
                            "Copia cifrada guardada."
                        } else {
                            val bytes = requireNotNull(contentResolver.openInputStream(uri)).use { inputStream ->
                                val result = java.io.ByteArrayOutputStream()
                                val block = ByteArray(8192)
                                while (true) {
                                    val count = inputStream.read(block)
                                    if (count < 0) break
                                    require(result.size() + count <= LectioBackup.LIMIT)
                                    result.write(block, 0, count)
                                }
                                result.toByteArray()
                            }
                            val restored = journal.restore(LectioBackup.decrypt(bytes, secret))
                            "Registros nuevos restaurados: $restored."
                        }
                    } catch (_: Exception) {
                        "No se pudo verificar o guardar la copia."
                    } finally { secret.fill('\u0000') }
                    runOnUiThread {
                        if (!isFinishing && !isDestroyed) Toast.makeText(this, message, Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
        dialog.show()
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
        showPrivateDialog(AlertDialog.Builder(this).setTitle(record.reference)
            .setView(ScrollView(this).apply { addView(body) }).setPositiveButton("Volver", null).create())
    }

    private fun editDetails() {
        val record = entry ?: return
        val title = field("Título opcional", record.title, true)
        val tags = field("Etiquetas", record.tags, true)
        val favorite = android.widget.CheckBox(this).apply { text = "Favorito"; isChecked = record.favorite }
        val form = column().apply { addView(title); addView(tags); addView(favorite) }
        showPrivateDialog(AlertDialog.Builder(this).setTitle("Detalles de la lectio").setView(form)
            .setNegativeButton("Cancelar", null).setPositiveButton("Guardar") { _, _ ->
                save { it.copy(title = title.text.toString(), tags = tags.text.toString(), favorite = favorite.isChecked) }
            }.create())
    }

    private fun showPrivateDialog(dialog: AlertDialog) {
        privateDialog = dialog
        if (privacy.getBoolean("lock", false) || privacy.getBoolean("screen", false)) {
            dialog.setOnShowListener { dialog.window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE) }
        }
        dialog.show()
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
        if (request == DEVICE_AUTH) {
            authenticating = false
            if (result == RESULT_OK) unlock()
            return
        }
        if (request !in setOf(EXPORT, CREATE_BACKUP, OPEN_BACKUP) || result != RESULT_OK) return
        val uri = data?.data ?: return
        if (locked) { pendingFile = request to uri; authenticate() }
        else handleFile(request, uri)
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
