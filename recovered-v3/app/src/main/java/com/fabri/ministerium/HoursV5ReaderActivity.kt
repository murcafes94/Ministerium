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
    private var studyEntries = emptyMap<String, List<StudyEntry>>()
    private lateinit var content: LinearLayout
    private lateinit var progress: ProgressBar
    private lateinit var status: TextView
    private lateinit var sectionButton: android.widget.Button
    private var originalOffice: HoursNativeDocument? = null
    private var modeButton: android.widget.Button? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeUtils.apply(this)
        super.onCreate(savedInstanceState)
        savedInstanceState?.getBundle("hymn-selection")?.let(hymnSelection::putAll)
        restoredScroll = savedInstanceState?.getInt("reader-scroll") ?: intent.getIntExtra("restore_scroll_y", 0)
        setContentView(buildScreen())
        loadDocument()
    }

    private lateinit var readerRoot: LinearLayout

    override fun onResume() {
        super.onResume()
        if (::content.isInitialized) {
            NativeUi.refreshReader(findViewById(android.R.id.content))
            applyReaderWidth()
        }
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

    private fun applyReaderWidth() {
        val maximum = dp(ReaderPreferences.maximumColumnWidthCss(this))
        val width = minOf(resources.displayMetrics.widthPixels, maximum)
        val margin = minOf(dp(ReaderPreferences.horizontalPaddingPx(this)), width / 8)
        readerRoot.setPadding(margin, readerRoot.paddingTop, margin, readerRoot.paddingBottom)
        if (readerRoot.layoutParams.width != width) {
            readerRoot.layoutParams = readerRoot.layoutParams.apply { this.width = width }
        }
    }

    private fun buildScreen(): View {
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            NativeUi.readerPage(this)
        }

        readerScroll = scroll
        val root = column().apply {
            setPadding(0, dp(18), 0, dp(34))
        }
        readerRoot = root
        NativeUi.addCenteredRoot(scroll, root, ReaderPreferences.maximumColumnWidthCss(this))
        applyReaderWidth()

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
        if (supportsConclusion()) {
            modeButton = android.widget.Button(this).apply {
                isAllCaps = false
                text = LiturgyPreferences.mode(this@HoursV5ReaderActivity).label
                setOnClickListener {
                    LiturgyPreferences.choose(this@HoursV5ReaderActivity) {
                        restoredScroll = readerScroll.scrollY
                        originalOffice?.let(::render)
                    }
                }
            }.also(root::addView)
        }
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

    // The current signed-module schema does not identify the liturgical edition.
    private fun supportsConclusion(): Boolean = HoursConclusion.supports(conclusionHour()) &&
        !value(HoursDailyRepository.EXTRA_ASSET, "").startsWith(HoursDailyRepository.MODULE_PREFIX)

    private fun conclusionHour(): String =
        value(HoursDailyRepository.EXTRA_ASSET, "").substringAfterLast('/').substringBefore('.')
            .ifEmpty { value(EXTRA_HOUR_KEY, "") }

    private fun render(original: HoursNativeDocument) {
        originalOffice = original
        val mode = LiturgyPreferences.mode(this)
        modeButton?.text = mode.label
        val document = if (supportsConclusion()) {
            runCatching { HoursConclusion.apply(this, original, conclusionHour(), mode) }
                .getOrDefault(original)
        } else original
        content.removeAllViews()
        studyEntries = StudyStore.all(this).filter { StudyEntry.HIGHLIGHT == it.type }.groupBy { it.sourceKey }
        val sections = linkedMapOf<HoursBlockType, View>()
        val occurrences = mutableMapOf<String, Int>()
        val navigable = setOf(HoursBlockType.HYMN, HoursBlockType.PSALMODY, HoursBlockType.READING,
            HoursBlockType.FIRST_READING, HoursBlockType.SECOND_READING, HoursBlockType.CANTICLE,
            HoursBlockType.INTERCESSIONS, HoursBlockType.PRAYER, HoursBlockType.BLESSING)
        document.blocks.forEachIndexed { position, block ->
            if (block.hymns.isNotEmpty()) {
                val studySlot = uniqueStudySlot(block.hymns.joinToString("\n") { it.title }, occurrences)
                hymnBlock(position.toString(), studySlot, block.hymns)
                if (HoursBlockType.HYMN !in sections) sections[HoursBlockType.HYMN] = content.getChildAt(content.childCount - 1)
                return@forEachIndexed
            }
            if (block.title.isEmpty() && block.body.isEmpty()) return@forEachIndexed
            if (block.type == HoursBlockType.HEADING && block.body.isBlank() &&
                block.title.trim().equals(value(EXTRA_TITLE, ""), ignoreCase = true)) return@forEachIndexed
            val studySlot = block.sectionId.ifBlank {
                uniqueStudySlot("${block.type}\n${block.title}\n${block.body}", occurrences)
            }
            val title = if (block.type in setOf(HoursBlockType.GREETING, HoursBlockType.BLESSING,
                    HoursBlockType.DISMISSAL)) role(block.type) else HoursPrayerTypography.title(block)
            roleBlock(block.type, title, block.body, studySlot)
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

    private fun hymnBlock(slot: String, studySlot: String, hymns: List<HoursHymn>) {
        val card = column().apply { setPadding(0, dp(6), 0, dp(8)) }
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
                showHymn(body, studySlot, hymns[index])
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
            showHymn(body, studySlot, hymns.first())
        }
        card.addView(body)
        content.addView(card)
    }

    private fun showHymn(body: TextView, slot: String, hymn: HoursHymn) {
        body.text = styledBody(hymn.text, HoursBlockType.HYMN)
        bindStudy(body, "$slot:${studyId(hymn.title)}", refresh = true)
    }

    private fun bindStudy(view: TextView, slot: String, refresh: Boolean = false) {
        val context = studyContext(slot)
        val entries = if (refresh) StudyStore.forSource(this, context.sourceKey)
            else studyEntries[context.sourceKey].orEmpty()
        TextViewReaderChrome.attachStudy(this, view, context, entries)
    }

    private fun uniqueStudySlot(key: String, occurrences: MutableMap<String, Int>): String {
        val id = studyId(key)
        val occurrence = (occurrences[id] ?: 0) + 1
        occurrences[id] = occurrence
        return "$id:$occurrence"
    }

    private fun studyId(value: String): String =
        java.util.UUID.nameUUIDFromBytes(value.toByteArray(Charsets.UTF_8)).toString()

    private fun studyContext(slot: String): ReaderContext {
        val daily = value(HoursDailyRepository.EXTRA_ASSET, "")
        val identity = if (daily.isNotEmpty()) {
            // Signed archive digests can change when a module is updated.
            if (daily.startsWith(HoursDailyRepository.MODULE_PREFIX)) {
                "module:" + daily.removePrefix(HoursDailyRepository.MODULE_PREFIX).substringAfter(':')
            } else daily
        } else listOf(EXTRA_VOLUME_ID, EXTRA_FILE_PATH, EXTRA_FRAGMENT, EXTRA_HOUR_KEY,
            EXTRA_TEMPORAL_FILE_PATH, EXTRA_SAINT_VOLUME, EXTRA_COMMON_FILE_PATH,
            EXTRA_COMMON_FRAGMENT).joinToString("\n") { value(it, "") } +
            "\n" + intent.getIntExtra(EXTRA_SAINT_INDEX, -1)
        val document = "hours-v5:" + studyId(identity)
        val title = value(EXTRA_TITLE, "Liturgia de las Horas")
        return ReaderContext("Liturgia de las Horas", "$document:$slot", document, title,
            value(EXTRA_SUBTITLE, title), "Liturgia de las Horas", true, true)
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
        HoursBlockType.GREETING -> "Saludo"
        HoursBlockType.BLESSING -> "Bendición"
        HoursBlockType.DISMISSAL -> "Despedida"
        HoursBlockType.HEADING -> "SECCIÓN"
        HoursBlockType.RUBRIC -> "RÚBRICA"
        HoursBlockType.REFERENCE -> "REFERENCIA BÍBLICA"
        HoursBlockType.TEXT -> "TEXTO"
    }

    private fun styledBody(body: String, type: HoursBlockType): CharSequence =
        HoursPrayerTypography.format(body, type, color(R.color.wine),
            android.graphics.Color.parseColor(ReaderVisualPalette.from(this).muted))

    private fun roleBlock(type: HoursBlockType, title: String, body: String, studySlot: String? = null) {
        val card = column().apply { setPadding(0, dp(6), 0, dp(8)) }
        if (title.isNotBlank()) {
            val size = if (type == HoursBlockType.HEADING) 17 else 19
            card.addView(text(title, size, R.color.wine, true))
        }
        if (body.isNotBlank()) {
            card.addView(text("", 16, R.color.ink, false).apply {
                NativeUi.readerBody(this@HoursV5ReaderActivity, this)
                text = styledBody(body, type)
                if (studySlot != null) bindStudy(this, studySlot)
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
