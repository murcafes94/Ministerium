package com.fabri.ministerium

import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/** Native reader for Ministerium 5 Liturgia de las Horas. No WebView. */
class HoursV5ReaderActivity : ThemedActivity() {

    companion object {
        const val EXTRA_VOLUME_ID = "v5_hours_reader_volume"
        const val EXTRA_FILE_PATH = "v5_hours_reader_file"
        const val EXTRA_FRAGMENT = "v5_hours_reader_fragment"
        const val EXTRA_TITLE = "v5_hours_reader_title"
        const val EXTRA_SUBTITLE = "v5_hours_reader_subtitle"
        const val EXTRA_SCROLL_TEXT = "v5_hours_reader_scroll"
        const val EXTRA_DAILY_HOURS = "v5_reader_daily_hours"
        const val EXTRA_SAINT_VOLUME = "v5_hours_reader_saint_volume"
        const val EXTRA_SAINT_INDEX = "v5_hours_reader_saint_index"
        const val EXTRA_SAINT_TITLE = "v5_hours_reader_saint_title"
        const val EXTRA_HOUR_KEY = "v5_hours_reader_hour_key"
        const val EXTRA_OFFICE_RANK = "v5_hours_reader_office_rank"
        const val EXTRA_TEMPORAL_VOLUME_ID = "v5_hours_reader_temporal_volume"
        const val EXTRA_TEMPORAL_FILE_PATH = "v5_hours_reader_temporal_file"
        const val EXTRA_TEMPORAL_FRAGMENT = "v5_hours_reader_temporal_fragment"
        const val EXTRA_TEMPORAL_SCROLL_TEXT = "v5_hours_reader_temporal_scroll"
        const val EXTRA_COMMON_VOLUME_ID = "v5_hours_reader_common_volume"
        const val EXTRA_COMMON_FILE_PATH = "v5_hours_reader_common_file"
        const val EXTRA_COMMON_FRAGMENT = "v5_hours_reader_common_fragment"
        const val EXTRA_COMMON_TITLE = "v5_hours_reader_common_title"
    }

    private val executor: ExecutorService = Executors.newSingleThreadExecutor()
    private lateinit var readerScroll: ScrollView
    private var restoredScroll = 0
    private val hymnSelection = Bundle()
    private lateinit var content: LinearLayout
    private lateinit var progress: ProgressBar
    private lateinit var status: TextView
    private lateinit var sectionButton: android.widget.Button

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeUtils.apply(this)
        super.onCreate(savedInstanceState)
        savedInstanceState?.getBundle("hymn-selection")?.let(hymnSelection::putAll)
        restoredScroll = savedInstanceState?.getInt("reader-scroll") ?: intent.getIntExtra("restore_scroll_y", 0)
        setContentView(buildScreen())
        loadDocument()
    }

    override fun onResume() {
        super.onResume()
        if (::content.isInitialized) NativeUi.refreshReader(findViewById(android.R.id.content))
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("reader-scroll", readerScroll.scrollY)
        outState.putBundle("hymn-selection", hymnSelection)
        super.onSaveInstanceState(outState)
    }

    override fun onPause() {
        if (::readerScroll.isInitialized) {
            val extras = JSONObject()
            intent.extras?.let { bundle -> bundle.keySet().forEach { key ->
                if (key != "restore_scroll_y") extras.put(key, bundle.get(key))
            } }
            ContinueReadingStore.save(this, "hours", value(EXTRA_TITLE, "Liturgia de las Horas"),
                HoursV5ReaderActivity::class.java, extras, readerScroll.scrollY)
        }
        super.onPause()
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }

    private fun buildScreen(): View {
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            NativeUi.readerPage(this)
        }

        readerScroll = scroll
        val root = column().apply {
            setPadding(dp(22), dp(18), dp(22), dp(34))
        }
        NativeUi.addCenteredRoot(scroll, root, 820)

        val title = value(EXTRA_TITLE, "Liturgia de las Horas")
        root.addView(NativeUi.header(this, title, true))

        val subtitle = value(EXTRA_SUBTITLE, "")
        if (subtitle.isNotEmpty()) {
            root.addView(text(subtitle, 13, R.color.muted, false).apply {
                setPadding(0, 0, 0, dp(12))
            })
        }

        val alternatives = runCatching { JSONObject(value(EXTRA_DAILY_HOURS, "")) }.getOrNull()
        if (alternatives != null) {
            val current = value(HoursDailyRepository.EXTRA_ASSET, "")
            val choices = HoursV5Semantic.items().mapNotNull { hour ->
                alternatives.optString(hour.key).takeIf { it.isNotEmpty() && it != current }
                    ?.let { hour.title to it }
            }
            if (choices.isNotEmpty()) {
                root.addView(android.widget.Button(this).apply {
                    text = "Cambiar hora"
                    isAllCaps = false
                    setOnClickListener {
                        android.app.AlertDialog.Builder(this@HoursV5ReaderActivity)
                            .setTitle("Horas de esta celebración")
                            .setItems(choices.map { it.first }.toTypedArray()) { _, index ->
                                val (name, asset) = choices[index]
                                val next = android.content.Intent(intent).apply {
                                    putExtra(EXTRA_TITLE, name)
                                    putExtra(HoursDailyRepository.EXTRA_ASSET, asset)
                                    removeExtra("restore_scroll_y")
                                }
                                startActivity(next)
                                finish()
                            }
                            .setNegativeButton("Cancelar", null).show()
                    }
                })
            }
        }

        status = text("Preparando el oficio…", 12, R.color.muted, false).apply {
            setPadding(0, 0, 0, dp(14))
        }
        root.addView(status)

        progress = ProgressBar(this)
        root.addView(progress, LinearLayout.LayoutParams(dp(32), dp(32)).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            setMargins(0, dp(6), 0, dp(16))
        })

        sectionButton = android.widget.Button(this).apply {
            text = "Ir a una sección"
            isAllCaps = false
            visibility = View.GONE
        }
        root.addView(sectionButton)
        content = column()
        root.addView(content)
        return scroll
    }

    private fun loadDocument() {
        val dailyAsset = value(HoursDailyRepository.EXTRA_ASSET, "")
        if (dailyAsset.isNotEmpty()) {
            executor.submit {
                try {
                    val document = HoursDailyRepository.document(this, dailyAsset,
                        value(HoursDailyRepository.EXTRA_DATE, ""), value(EXTRA_TITLE, "Liturgia de las Horas"))
                    runOnUiThread {
                        if (isFinishing || isDestroyed) return@runOnUiThread
                        progress.visibility = View.GONE
                        status.text = "Repositorio de Liturgia de las Horas · guardado sin conexión"
                        render(document)
                    }
                } catch (_: Exception) {
                    runOnUiThread {
                        if (isFinishing || isDestroyed) return@runOnUiThread
                        progress.visibility = View.GONE
                        status.text = "No se pudo abrir el oficio de esta fecha."
                        addEmptyState()
                    }
                }
            }
            return
        }
        val volumeId = value(EXTRA_VOLUME_ID, "")
        val filePath = value(EXTRA_FILE_PATH, "")
        val fragment = value(EXTRA_FRAGMENT, "")
        val title = value(EXTRA_TITLE, "Liturgia de las Horas")
        val scrollText = value(EXTRA_SCROLL_TEXT, "")
        val hourKey = value(EXTRA_HOUR_KEY, "")
        val rank = value(EXTRA_OFFICE_RANK, "")
        val temporalVolume = value(EXTRA_TEMPORAL_VOLUME_ID, "")
        val temporalFile = value(EXTRA_TEMPORAL_FILE_PATH, "")
        val temporalFragment = value(EXTRA_TEMPORAL_FRAGMENT, "")
        val temporalScroll = value(EXTRA_TEMPORAL_SCROLL_TEXT, "")
        val commonVolume = value(EXTRA_COMMON_VOLUME_ID, "")
        val commonFile = value(EXTRA_COMMON_FILE_PATH, "")
        val commonFragment = value(EXTRA_COMMON_FRAGMENT, "")
        val commonTitle = value(EXTRA_COMMON_TITLE, "Común")

        executor.submit {
            try {
                val saintVolume = HoursRepository.find(value(EXTRA_SAINT_VOLUME, ""))
                if (saintVolume != null) {
                    val baseVolume = HoursRepository.find(temporalVolume) ?: error("Falta el temporal.")
                    val base = HourEntry(hourKey, title, "", baseVolume,
                        temporalFile, temporalFragment, temporalScroll, true)
                    val saint = HoursLink(saintVolume, intent.getIntExtra(EXTRA_SAINT_INDEX, -1),
                        value(EXTRA_SAINT_TITLE, ""), "", "", rank)
                    val choice = if (commonFile.isNotEmpty()) {
                        CommonOfficeChoice(commonTitle, commonFile, commonFragment)
                    } else null
                    val document = HoursV5DocumentParser.memorial(this, base, saint, choice)
                    runOnUiThread {
                        if (isFinishing || isDestroyed) return@runOnUiThread
                        progress.visibility = View.GONE
                        status.text = saint.title
                        render(document)
                    }
                    return@submit
                }
                val primary = loadNativeDocument(volumeId, filePath, fragment, title, scrollText)
                var document = primary
                var composed = false

                val temporal = if (temporalVolume.isNotEmpty() && temporalFile.isNotEmpty()) {
                    loadNativeDocument(temporalVolume, temporalFile, temporalFragment, title, temporalScroll)
                } else null

                val common = if (commonVolume.isNotEmpty() && commonFile.isNotEmpty()) {
                    loadNativeDocument(commonVolume, commonFile, commonFragment, commonTitle, "")
                } else null

                if (rank.isNotEmpty() && (temporal != null || common != null)) {
                    document = HoursV5Composition.compose(hourKey, rank, temporal, primary, common)
                    composed = true
                }

                val finalDocument = document
                val finalComposed = composed
                val usedCommon = common != null
                runOnUiThread {
                    if (isFinishing) return@runOnUiThread
                    progress.visibility = View.GONE
                    if (finalDocument.blocks.isEmpty()) {
                        status.text = "No se encontró contenido estructurado para este oficio."
                        addEmptyState()
                        return@runOnUiThread
                    }
                    status.text = when {
                        finalComposed && usedCommon -> "Texto del oficio · temporal, propio y común"
                        finalComposed -> "Texto del oficio · temporal y propio"
                        else -> "Texto del oficio · sin conexión"
                    }
                    render(finalDocument)
                }
            } catch (_: Exception) {
                runOnUiThread {
                    if (isFinishing) return@runOnUiThread
                    progress.visibility = View.GONE
                    status.text = "No se pudo abrir este oficio sin conexión."
                    roleBlock(
                        HoursBlockType.HEADING,
                        "Contenido no disponible",
                        "Ministerium no sustituirá este oficio con contenido de otra celebración."
                    )
                }
            }
        }
    }

    private fun loadNativeDocument(
        volumeId: String,
        filePath: String,
        fragment: String,
        title: String,
        scrollText: String
    ): HoursNativeDocument {
        val volume = HoursRepository.find(volumeId)
            ?: throw IllegalStateException("Volumen del oficio no disponible.")
        if (filePath.isEmpty()) throw IllegalStateException("Ruta del oficio no disponible.")

        val root = EpubUtils.ensureExtracted(applicationContext, volume)
        val file = File(root, filePath)
        if (!file.isFile) throw IllegalStateException("El texto del oficio no está instalado.")
        val html = HoursCanticleResolver.expand(read(file), file, root)
        return HoursV5DocumentParser.parse(title, html, fragment, scrollText, file, root)
    }

    private fun render(document: HoursNativeDocument) {
        content.removeAllViews()
        val sections = linkedMapOf<HoursBlockType, View>()
        val navigable = setOf(HoursBlockType.HYMN, HoursBlockType.PSALMODY, HoursBlockType.READING,
            HoursBlockType.FIRST_READING, HoursBlockType.SECOND_READING, HoursBlockType.CANTICLE,
            HoursBlockType.INTERCESSIONS, HoursBlockType.PRAYER)
        document.blocks.forEachIndexed { position, block ->
            if (block.hymns.isNotEmpty()) {
                hymnBlock(position.toString(), block.hymns)
                if (HoursBlockType.HYMN !in sections) sections[HoursBlockType.HYMN] = content.getChildAt(content.childCount - 1)
                return@forEachIndexed
            }
            if (block.title.isEmpty() && block.body.isEmpty()) return@forEachIndexed
            if (block.type == HoursBlockType.HEADING && block.body.isBlank() &&
                block.title.trim().equals(value(EXTRA_TITLE, ""), ignoreCase = true)) return@forEachIndexed
            roleBlock(block.type, HoursPrayerTypography.title(block), block.body)
            if (block.type in navigable && block.type !in sections) {
                sections[block.type] = content.getChildAt(content.childCount - 1)
            }
        }
        sectionButton.visibility = if (sections.size > 1) View.VISIBLE else View.GONE
        sectionButton.setOnClickListener {
            val entries = sections.entries.toList()
            android.app.AlertDialog.Builder(this)
                .setTitle("Secciones del oficio")
                .setItems(entries.map { role(it.key) }.toTypedArray()) { _, index ->
                    val target = entries[index].value
                    val bounds = android.graphics.Rect()
                    target.getDrawingRect(bounds)
                    readerScroll.offsetDescendantRectToMyCoords(target, bounds)
                    readerScroll.smoothScrollTo(0, bounds.top)
                }.setNegativeButton("Cerrar", null).show()
        }
        readerScroll.post { readerScroll.scrollTo(0, restoredScroll) }
    }

    private fun hymnBlock(slot: String, hymns: List<HoursHymn>) {
        val card = column().apply { NativeUi.readerPanel(this) }
        val body = text("", 16, R.color.ink, false).apply {
            NativeUi.readerBody(this@HoursV5ReaderActivity, this)
        }
        card.addView(text("Himno", 18, R.color.wine, true))
        if (hymns.size > 1) {
            val choice = android.widget.Button(this, null, android.R.attr.borderlessButtonStyle).apply {
                isAllCaps = false
                setTextColor(color(R.color.wine))
                minHeight = dp(48)
                minimumHeight = dp(48)
                contentDescription = "Elegir himno"
            }
            val hymnTitle = text("", 16, R.color.ink, true)
            hymnTitle.setTextColor(android.graphics.Color.parseColor(ReaderVisualPalette.from(this).ink))
            var selected = hymnSelection.getInt(slot).coerceIn(hymns.indices)
            fun select(index: Int) {
                selected = index
                hymnSelection.putInt(slot, index)
                choice.text = "A elección"
                choice.contentDescription = "Elegir himno. Seleccionado: ${hymns[index].title}"
                hymnTitle.text = hymns[index].title
                body.text = styledBody(hymns[index].text, HoursBlockType.HYMN)
            }
            select(selected)
            choice.setOnClickListener {
                android.app.AlertDialog.Builder(this)
                    .setTitle("Elegir himno")
                    .setSingleChoiceItems(hymns.map { it.title }.toTypedArray(), selected) { dialog, index ->
                        select(index)
                        dialog.dismiss()
                    }
                    .setNegativeButton("Cerrar", null)
                    .show()
            }
            card.addView(choice, LinearLayout.LayoutParams(-2, -2))
            card.addView(hymnTitle)
        } else {
            body.text = styledBody(hymns.first().text, HoursBlockType.HYMN)
        }
        card.addView(body)
        content.addView(card)
    }

    private fun role(type: HoursBlockType): String = when (type) {
        HoursBlockType.HYMN -> "HIMNO"
        HoursBlockType.ANTIPHON -> "ANTÍFONA"
        HoursBlockType.GOSPEL_ANTIPHON -> "ANTÍFONA EVANGÉLICA"
        HoursBlockType.PSALMODY -> "SALMODIA"
        HoursBlockType.FIRST_READING -> "PRIMERA LECTURA"
        HoursBlockType.SECOND_READING -> "SEGUNDA LECTURA"
        HoursBlockType.READING -> "LECTURA"
        HoursBlockType.RESPONSORY -> "RESPONSORIO"
        HoursBlockType.CANTICLE -> "CÁNTICO"
        HoursBlockType.INTERCESSIONS -> "PRECES"
        HoursBlockType.PRAYER -> "ORACIÓN"
        HoursBlockType.HEADING -> "SECCIÓN"
        HoursBlockType.RUBRIC -> "RÚBRICA"
        HoursBlockType.REFERENCE -> "REFERENCIA BÍBLICA"
        HoursBlockType.TEXT -> "TEXTO"
    }

    private fun styledBody(body: String, type: HoursBlockType): CharSequence =
        HoursPrayerTypography.format(body, type, color(R.color.wine),
            android.graphics.Color.parseColor(ReaderVisualPalette.from(this).muted))

    private fun roleBlock(type: HoursBlockType, title: String, body: String) {
        val card = column().apply { NativeUi.readerPanel(this) }
        if (title.isNotBlank()) {
            val size = if (type == HoursBlockType.HEADING) 17 else 19
            card.addView(text(title, size, R.color.wine, true))
        }
        if (body.isNotBlank()) {
            card.addView(text("", 16, R.color.ink, false).apply {
                NativeUi.readerBody(this@HoursV5ReaderActivity, this)
                text = styledBody(body, type)
                if (title.isNotBlank()) setPadding(0, dp(4), 0, 0)
            })
        }
        content.addView(card, LinearLayout.LayoutParams(-1, -2))
    }

    private fun addEmptyState() {
        roleBlock(
            HoursBlockType.HEADING,
            "Oficio sin contenido legible",
            "La estructura se mantuvo aislada para evitar mezclar temporal, santoral o comunes incorrectos."
        )
    }

    private fun read(file: File): String {
        FileInputStream(file).use { input: InputStream ->
            ByteArrayOutputStream().use { output ->
                val buffer = ByteArray(8192)
                while (true) {
                    val count = input.read(buffer)
                    if (count == -1) break
                    output.write(buffer, 0, count)
                }
                return String(output.toByteArray(), StandardCharsets.UTF_8)
            }
        }
    }

    private fun value(key: String, fallback: String): String {
        val raw = intent.getStringExtra(key)?.trim().orEmpty()
        return raw.ifEmpty { fallback }
    }

    private fun column() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = LinearLayout.LayoutParams(-1, -2)
    }

    private fun text(value: String, sp: Int, colorRes: Int, bold: Boolean) = TextView(this).apply {
        text = value
        textSize = sp.toFloat()
        setTextColor(color(colorRes))
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    @Suppress("DEPRECATION")
    private fun color(res: Int): Int = resources.getColor(res)

    private fun dp(value: Int): Int = Math.round(value * resources.displayMetrics.density)
}
