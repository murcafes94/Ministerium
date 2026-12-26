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
        const val EXTRA_LITURGICAL_DATE = "v5_reader_liturgical_date"
        const val EXTRA_INVITATORY = "v5_reader_invitatory"
        const val EXTRA_INVITATORY_LAUDS = "v5_reader_invitatory_lauds"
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

    private var invitatory: HoursInvitatory.Form? = null
    private var invitatoryLauds: HoursNativeDocument? = null
    private var ordinaryOpening = emptyList<HoursBlock>()
    private data class Invitation(val form: HoursInvitatory.Form? = null,
                                  val lauds: HoursNativeDocument? = null,
                                  val opening: List<HoursBlock> = emptyList())
    private var selectedInvitatoryPsalm = 94
    private var firstHour = false
    private var repeatIndividualAntiphon = false

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeUtils.apply(this)
        super.onCreate(savedInstanceState)
        savedInstanceState?.getBundle("hymn-selection")?.let(hymnSelection::putAll)
        selectedInvitatoryPsalm = savedInstanceState?.getInt("invitatory-psalm", 94) ?: 94
        firstHour = savedInstanceState?.getBoolean("invitatory-first") ?: false
        repeatIndividualAntiphon = savedInstanceState?.getBoolean("invitatory-repeat") ?: false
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
            originalOffice?.let {
                restoredScroll = readerScroll.scrollY
                render(it)
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("reader-scroll", readerScroll.scrollY)
        outState.putBundle("hymn-selection", hymnSelection)
        outState.putInt("invitatory-psalm", selectedInvitatoryPsalm)
        outState.putBoolean("invitatory-first", firstHour)
        outState.putBoolean("invitatory-repeat", repeatIndividualAntiphon)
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
                    ?.let { Triple(hour.title, it, hour.key) }
            }
            if (choices.isNotEmpty()) {
                root.addView(android.widget.Button(this).apply {
                    text = "Cambiar hora"
                    isAllCaps = false
                    setOnClickListener {
                        android.app.AlertDialog.Builder(this@HoursV5ReaderActivity)
                            .setTitle("Horas de esta celebración")
                            .setItems(choices.map { it.first }.toTypedArray()) { _, index ->
                                val (name, asset, key) = choices[index]
                                val next = android.content.Intent(intent).apply {
                                    putExtra(EXTRA_TITLE, name)
                                    putExtra(EXTRA_HOUR_KEY, key)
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
        if (supportsConclusion() || conclusionHour() in setOf("invitatory", "office")) {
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

    private fun inviteContext(document: HoursNativeDocument?): Invitation {
        val hour = conclusionHour()
        if (hour !in setOf("invitatory", "lauds", "office")) return Invitation()
        val dailyAsset = value(HoursDailyRepository.EXTRA_ASSET, "")
        if (dailyAsset.isNotEmpty()) {
            val date = value(HoursDailyRepository.EXTRA_DATE, "")
            val hours = JSONObject(value(EXTRA_DAILY_HOURS, "{}"))
            fun daily(key: String): HoursNativeDocument? = hours.optString(key).takeIf(String::isNotEmpty)
                ?.let { HoursDailyRepository.document(this, it, date, "Liturgia de las Horas") }
            val invitation = if (hour == "invitatory") document else daily("invitatory")
            return Invitation(
                invitation?.let(HoursInvitatory::datedAntiphon)?.let { HoursInvitatory.form(this, it) },
                if (hour == "lauds") document else runCatching { daily("lauds") }.getOrNull(),
                if (hour == "lauds") runCatching { daily("office")?.let(HoursInvitatory::ordinaryOpeningFrom) }
                    .getOrNull().orEmpty() else emptyList()
            )
        }
        val extras = JSONObject(value(EXTRA_INVITATORY, "{}"))
        if (hour == "invitatory" && extras.length() == 0) {
            listOf(EXTRA_VOLUME_ID, EXTRA_FILE_PATH, EXTRA_FRAGMENT, EXTRA_LITURGICAL_DATE,
                EXTRA_OFFICE_RANK, EXTRA_TEMPORAL_VOLUME_ID, EXTRA_TEMPORAL_FILE_PATH,
                EXTRA_TEMPORAL_FRAGMENT, EXTRA_COMMON_VOLUME_ID, EXTRA_COMMON_FILE_PATH,
                EXTRA_COMMON_FRAGMENT).forEach { extras.put(it, value(it, "")) }
        }
        fun from(volumeKey: String, fileKey: String, fragmentKey: String): String? {
            val volume = HoursRepository.find(extras.optString(volumeKey)) ?: return null
            val path = extras.optString(fileKey)
            if (path.isEmpty()) return null
            val root = EpubUtils.ensureExtracted(applicationContext, volume)
            val file = File(root, path)
            if (!file.isFile) return null
            val fragment = extras.optString(fragmentKey)
            val html = DailyHoursRepository.scopeInlineProper(this, volume, path, fragment, read(file))
            return HoursInvitatory.localAntiphon(html, fragment)
        }
        val temporalVolume = extras.optString(EXTRA_TEMPORAL_VOLUME_ID)
            .ifEmpty { extras.optString(EXTRA_VOLUME_ID) }
        val date = extras.optString(EXTRA_LITURGICAL_DATE)
        val rank = extras.optString(EXTRA_OFFICE_RANK)
        val proper = from(EXTRA_VOLUME_ID, EXTRA_FILE_PATH, EXTRA_FRAGMENT)
        val common = if (rank.isNotEmpty()) from(EXTRA_COMMON_VOLUME_ID, EXTRA_COMMON_FILE_PATH,
            EXTRA_COMMON_FRAGMENT) else null
        val form = when {
            rank.isNotEmpty() && !proper.isNullOrBlank() && extras.optString(EXTRA_VOLUME_ID) != temporalVolume ->
                HoursInvitatory.form(this, proper)
            common != null -> HoursInvitatory.form(this, common)
            temporalVolume == "advent" && rank !in setOf("F", "S") && date.isNotEmpty() ->
                HoursInvitatory.advent(this, date)
            else -> (proper ?: if (rank in setOf("F", "S")) null else
                from(EXTRA_TEMPORAL_VOLUME_ID, EXTRA_TEMPORAL_FILE_PATH, EXTRA_TEMPORAL_FRAGMENT))
                ?.let { HoursInvitatory.form(this, it) }
        }
        val lauds = if (hour == "lauds") document else runCatching {
            val source = JSONObject(value(EXTRA_INVITATORY_LAUDS, "{}"))
            loadNativeDocument(source.optString(EXTRA_VOLUME_ID), source.optString(EXTRA_FILE_PATH),
                source.optString(EXTRA_FRAGMENT), "Laudes", source.optString(EXTRA_SCROLL_TEXT), "lauds")
        }.getOrNull()
        return Invitation(form, lauds)
    }

    private fun prepareReader(document: HoursNativeDocument): Invitation =
        runCatching { inviteContext(document) }.getOrDefault(Invitation())

    private fun renderPrepared(document: HoursNativeDocument,
                               prepared: Invitation) {
        invitatory = prepared.form
        invitatoryLauds = prepared.lauds
        ordinaryOpening = prepared.opening
        render(document)
    }

    private fun loadDocument() {
        if (conclusionHour() == "invitatory" && value(HoursDailyRepository.EXTRA_ASSET, "").isEmpty()) {
            executor.submit {
                val placeholder = HoursNativeDocument(value(EXTRA_TITLE, "Invitatorio"), emptyList())
                val prepared = prepareReader(placeholder)
                runOnUiThread {
                    if (isFinishing || isDestroyed) return@runOnUiThread
                    progress.visibility = View.GONE
                    status.text = "Biblioteca local · sin conexión"
                    renderPrepared(placeholder, prepared)
                }
            }
            return
        }
        val dailyAsset = value(HoursDailyRepository.EXTRA_ASSET, "")
        if (dailyAsset.isNotEmpty()) {
            executor.submit {
                try {
                    val document = HoursDailyRepository.document(this, dailyAsset,
                        value(HoursDailyRepository.EXTRA_DATE, ""), value(EXTRA_TITLE, "Liturgia de las Horas"))
                    val prepared = prepareReader(document)
                    runOnUiThread {
                        if (isFinishing || isDestroyed) return@runOnUiThread
                        progress.visibility = View.GONE
                        status.text = "Repositorio de Liturgia de las Horas · guardado sin conexión"
                        renderPrepared(document, prepared)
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
                    val prepared = prepareReader(document)
                    runOnUiThread {
                        if (isFinishing || isDestroyed) return@runOnUiThread
                        progress.visibility = View.GONE
                        status.text = saint.title
                        renderPrepared(document, prepared)
                    }
                    return@submit
                }
                val primary = loadNativeDocument(volumeId, filePath, fragment, title, scrollText)
                var document = primary
                var composed = false

                val temporal = if (rank !in setOf("F", "S") &&
                    temporalVolume.isNotEmpty() && temporalFile.isNotEmpty()) {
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
                val prepared = prepareReader(finalDocument)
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
                        finalComposed && usedCommon && temporal != null -> "Texto del oficio · temporal, propio y común"
                        finalComposed && usedCommon -> "Texto del oficio · propio y común"
                        finalComposed -> "Texto del oficio · temporal y propio"
                        volumeId == "sanctoral" -> "Propio del Santoral · biblioteca local"
                        else -> "Texto del oficio · sin conexión"
                    }
                    renderPrepared(finalDocument, prepared)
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
        scrollText: String,
        requestedHour: String = value(EXTRA_HOUR_KEY, "")
    ): HoursNativeDocument {
        HoursLateAdvent.document(this, value(EXTRA_LITURGICAL_DATE, ""), volumeId,
            filePath, fragment, title, requestedHour)?.let { return it }
        val volume = HoursRepository.find(volumeId)
            ?: throw IllegalStateException("Volumen del oficio no disponible.")
        if (filePath.isEmpty()) throw IllegalStateException("Ruta del oficio no disponible.")

        val root = EpubUtils.ensureExtracted(applicationContext, volume)
        val file = File(root, filePath)
        if (!file.isFile) throw IllegalStateException("El texto del oficio no está instalado.")
        val page = read(file)
        val scoped = when {
            volume.id == "lent" && requestedHour == "office" -> {
                val year = value(EXTRA_LITURGICAL_DATE, "").substringBefore('-').toIntOrNull() ?: 0
                requireNotNull(HoursLent.office(page, year)) { "No se pudo delimitar el Oficio de lectura." }
            }
            volume.id == "lent" -> HoursLent.hour(page, fragment)
            else -> DailyHoursRepository.scopeInlineProper(this, volume, filePath, fragment, page)
        }
        val psalmody = if (volume.id in setOf("sanctoral", "christmas") && requestedHour == "lauds")
            SaintOfficeRepository.expandReferencedPsalmody(root, filePath, scoped) else scoped
        val html = HoursCanticleResolver.expand(psalmody, file, root)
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
        var document = if (supportsConclusion()) {
            runCatching { HoursConclusion.apply(this, original, conclusionHour(), mode) }
                .getOrDefault(original)
        } else original
        content.removeAllViews()
        studyEntries = StudyStore.all(this).filter { StudyEntry.HIGHLIGHT == it.type }.groupBy { it.sourceKey }
        val hour = conclusionHour()
        val form = invitatory
        if (hour == "invitatory" && form == null) {
            status.text = "No se pudo verificar la antífona del Invitatorio de esta celebración."
            addEmptyState()
            return
        }
        if (form != null && hour != "invitatory") {
            content.addView(android.widget.CheckBox(this).apply {
                text = "Rezar con el Invitatorio como primera hora"
                isChecked = firstHour
                setOnCheckedChangeListener { _, checked ->
                    firstHour = checked
                    render(original)
                }
            })
        }
        if (form != null && (hour == "invitatory" || firstHour)) {
            val unrestricted = form.choices(invitatoryLauds)
            val choices = listOf(94, 99, 66, 23).filter { it in unrestricted ||
                (hour == "lauds" && HoursPsalmody.canReplaceAtLauds(document, it)) }
            if (selectedInvitatoryPsalm !in choices) selectedInvitatoryPsalm = choices.first()
            content.addView(android.widget.Button(this).apply {
                isAllCaps = false
                text = "Elegir salmo"
                contentDescription = "Elegir salmo. Seleccionado: $selectedInvitatoryPsalm"
                setOnClickListener {
                    android.app.AlertDialog.Builder(this@HoursV5ReaderActivity)
                        .setTitle("Salmo del Invitatorio")
                        .setSingleChoiceItems(choices.map { "Salmo $it" }.toTypedArray(),
                            choices.indexOf(selectedInvitatoryPsalm)) { dialog, which ->
                            selectedInvitatoryPsalm = choices[which]
                            dialog.dismiss()
                            render(original)
                        }.setNegativeButton("Cancelar", null).show()
                }
            })
            if (choices.size < 4) roleBlock(HoursBlockType.RUBRIC, "",
                "Algunas alternativas coinciden con la salmodia de Laudes.")
            if (mode == LiturgyPreferences.Mode.INDIVIDUAL) {
                content.addView(android.widget.CheckBox(this).apply {
                    text = "Repetir la antífona entre estrofas"
                    isChecked = repeatIndividualAntiphon
                    setOnCheckedChangeListener { _, checked ->
                        repeatIndividualAntiphon = checked
                        render(original)
                    }
                })
            }
            val blocks = form.blocks(selectedInvitatoryPsalm,
                mode != LiturgyPreferences.Mode.INDIVIDUAL || repeatIndividualAntiphon)
            blocks.forEach { block -> roleBlock(block.type, block.title, block.body, block.sectionId) }
            if (hour == "invitatory") {
                readerScroll.post { readerScroll.scrollTo(0, restoredScroll) }
                return
            }
        }
        if (form != null && hour in setOf("lauds", "office")) {
            document = HoursInvitatory.selectOpening(document, firstHour, ordinaryOpening)
        }
        val originalStudySlots = java.util.IdentityHashMap<HoursBlock, String>()
        if (hour == "lauds" && firstHour && form != null) {
            val counts = mutableMapOf<String, Int>()
            document.blocks.filter { it.hymns.isEmpty() && it.sectionId.isBlank() }.forEach { block ->
                if (block.title.isNotEmpty() || block.body.isNotEmpty()) {
                    if (block.type != HoursBlockType.HEADING || block.body.isNotBlank() ||
                        !block.title.trim().equals(value(EXTRA_TITLE, ""), ignoreCase = true)) {
                        originalStudySlots[block] = uniqueStudySlot(
                            "${block.type}\n${block.title}\n${block.body}", counts)
                    }
                }
            }
            document = HoursPsalmody.replaceAtLauds(document, selectedInvitatoryPsalm, form)
        }
        val psalmody = HoursPsalmody.units(document.blocks).associateBy { it.range.first }
        var group: LinearLayout? = null
        var groupEnd = -1
        var poetryFlow = false
        val sections = linkedMapOf<HoursBlockType, View>()
        val occurrences = mutableMapOf<String, Int>()
        val navigable = setOf(HoursBlockType.HYMN, HoursBlockType.PSALMODY, HoursBlockType.READING,
            HoursBlockType.FIRST_READING, HoursBlockType.SECOND_READING, HoursBlockType.CANTICLE,
            HoursBlockType.INTERCESSIONS, HoursBlockType.PRAYER, HoursBlockType.BLESSING)
        document.blocks.forEachIndexed { position, block ->
            poetryFlow = HoursPrayerTypography.poetryAfter(block.type, poetryFlow)
            if (position > groupEnd) group = null
            psalmody[position]?.let { unit ->
                group = column().also {
                    it.setPadding(0, dp(ReaderPreferences.spacing(this, ReaderPreferences.Space.UNIT)), 0, 0)
                    content.addView(it)
                }
                groupEnd = unit.range.last
            }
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
                originalStudySlots[block] ?: uniqueStudySlot("${block.type}\n${block.title}\n${block.body}", occurrences)
            }
            val title = if (block.type in setOf(HoursBlockType.GREETING, HoursBlockType.BLESSING,
                    HoursBlockType.DISMISSAL)) role(block.type) else HoursPrayerTypography.title(block)
            roleBlock(block.type, title, block.body, studySlot, group ?: content, block.editorialPsalmody, block.editorialPhrase, poetryFlow && block.type == HoursBlockType.TEXT)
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

    private fun styledBody(body: String, type: HoursBlockType,
                           editorial: HoursPhrase.Role? = null): CharSequence =
        HoursPrayerTypography.format(body, type, color(R.color.wine),
            android.graphics.Color.parseColor(ReaderVisualPalette.from(this).muted), editorial)

    private fun roleBlock(type: HoursBlockType, title: String, body: String, studySlot: String? = null,
                          parent: LinearLayout = content, markup: List<HoursPsalmodyMarkup> = emptyList(),
                          editorial: HoursPhrase.Role? = null, poetry: Boolean = false) {
        val card = column().apply {
            val before = when {
                poetry || editorial == HoursPhrase.Role.PETITION_CONTINUATION -> 0
                editorial == HoursPhrase.Role.PETITION -> ReaderPreferences.spacing(this@HoursV5ReaderActivity,ReaderPreferences.Space.UNIT)
                else -> 6
            }
            val after = if(poetry || editorial == HoursPhrase.Role.PETITION) 0 else 8
            setPadding(0, dp(before), 0, dp(after))
        }
        if (title.isNotBlank()) {
            val size = if (type == HoursBlockType.HEADING) 17 else 19
            card.addView(text(title, size, R.color.wine, true).apply {
                if ((type == HoursBlockType.PSALMODY && title.startsWith("Salmo ", true)) ||
                    (type == HoursBlockType.HEADING && parent !== content) ||
                    type == HoursBlockType.INTERCESSIONS || type == HoursBlockType.CANTICLE ||
                    editorial == HoursPhrase.Role.PSALM_TITLE) gravity = Gravity.CENTER
            })
        }
        if (body.isNotBlank()) {
            card.addView(text("", 16, R.color.ink, false).apply {
                NativeUi.readerBody(this@HoursV5ReaderActivity, this)
                if (type == HoursBlockType.REFERENCE || editorial == HoursPhrase.Role.SENTENCE) gravity = Gravity.RIGHT
                val styled = if (markup.isEmpty()) styledBody(body, type, editorial) else {
                    android.text.SpannableString(styledBody(body, type)).apply {
                        for (unit in markup) {
                            setSpan(android.text.style.StyleSpan(android.graphics.Typeface.BOLD),
                                unit.heading.first, unit.heading.last + 1, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        }
                    }
                }
                val verse = HoursPrayerTypography.verseBody(type, poetry, parent !== content, editorial)
                text = HoursPrayerTypography.spacing(this@HoursV5ReaderActivity, styled, verse, editorial)
                if (studySlot != null) bindStudy(this, studySlot)
                if (title.isNotBlank()) setPadding(0, dp(4), 0, 0)
            })
        }
        parent.addView(card, LinearLayout.LayoutParams(-1, -2))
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
