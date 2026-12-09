package com.fabri.ministerium

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import java.io.File
import java.util.Calendar
import java.util.UUID
import java.util.concurrent.Executors
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlertDialog

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class Lit001LocalLibraryTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val date get() = Calendar.getInstance().apply { clear(); set(2026, Calendar.DECEMBER, 8, 12, 0) }

    @Test fun forcingTheLibraryUsesTheProperInEveryHourDespiteAnAvailableDatedOffice() {
        installDatedVespersFixture()
        context.getSharedPreferences("hours_source_v5", Context.MODE_PRIVATE).edit()
            .putBoolean("library", false).apply()
        Robolectric.buildActivity(HoursV5Activity::class.java, hubIntent()).setup().use { controller ->
            val hub = controller.get()
            await("formulario fechado inicial") {
                views(hub).firstOrNull { it.text.startsWith("Fuente: repositorio diario") }
            }
            val source = views(hub).single { it.contentDescription == "Elegir fuente de los oficios" }
            source.performClick()
            val choices = ShadowAlertDialog.getLatestAlertDialog().listView
            val local = (0 until choices.count).single { index ->
                choices.adapter.getItem(index).toString().contains("Solo biblioteca local")
            }
            choices.performItemClick(View(hub), local, choices.adapter.getItemId(local))
            assertLocalSolemnity(hub)

            verifyHour(hub, "Invitatorio",
                listOf("antífona del Invitatorio de esta celebración"),
                listOf("Al Rey que viene", "Celebremos a María, concebida sin pecado"))
            verifyHour(hub, "Oficio de lectura",
                listOf("Ninguno del ser humano", "Salmo 23", "Salmo 45", "Salmo 86", "Señor, Dios eterno"),
                listOf("Pureza inmaculada", "Mística Rosa de intocados pétalos"))
            verifyHour(hub, "Laudes",
                listOf("Pureza inmaculada", "Salmo 62", "Salmo 149", "Virgen inmaculada"),
                listOf("Salmo 48", "Salmo 126"))
            verifyHour(hub, "Tercia",
                listOf("Vive el Señor, que ha realizado conmigo su misericordia", "Dios nos eligió",
                    "Salmo 119", "Salmo 120", "Salmo 121"),
                listOf("En Cristo hemos sido agraciados", "Cristo amó a su Iglesia"))
            verifyHour(hub, "Sexta",
                listOf("El Señor se complace en ti", "En Cristo hemos sido agraciados",
                    "Salmo 122", "Salmo 123", "Salmo 124"),
                listOf("Dios nos eligió", "Cristo amó a su Iglesia"))
            verifyHour(hub, "Nona",
                listOf("El Señor me ha llamado en la justicia", "Cristo amó a su Iglesia",
                    "Salmo 125", "Salmo 126", "Salmo 127"),
                listOf("Dios nos eligió", "En Cristo hemos sido agraciados"))
            val vespers = openHour(hub, "Vísperas")
            assertEquals("filepos2125766", vespers.getStringExtra(HoursV5ReaderActivity.EXTRA_FRAGMENT))
            verifyReader(vespers,
                listOf("Mística Rosa de intocados pétalos", "Toda hermosa eres, María", "Salmo 121", "Salmo 126"),
                listOf("Salmo 48", "No podéis servir a Dios y al dinero", "Documento sintético fechado"))
            val compline = openHour(hub, "Completas")
            assertEquals(HoursV5ComplineActivity::class.java.name, compline.component?.className)
            Robolectric.buildActivity(HoursV5ComplineActivity::class.java, compline).setup().use {
                verifyText(it.get(), listOf("Después de las II Vísperas", "Inmaculada", "Salmo 90"),
                    listOf("Completas no disponibles"))
            }
        }

        Robolectric.buildActivity(HoursV5Activity::class.java).setup().use { controller ->
            val reopened = controller.get()
            assertLocalSolemnity(reopened)
            assertTrue(renderedText(reopened).contains("8 de diciembre de 2026", ignoreCase = true))
            val saved = requireNotNull(ContinueReadingStore.forModule(context, "hours"))
            assertEquals("filepos2125766", saved.extras.getString(HoursV5ReaderActivity.EXTRA_FRAGMENT))
            assertEquals("sanctoral", saved.extras.getString(HoursV5ReaderActivity.EXTRA_VOLUME_ID))
            assertEquals("2026-12-08", saved.extras.getString(HoursV5ReaderActivity.EXTRA_LITURGICAL_DATE))
            assertFalse(saved.extras.has(HoursDailyRepository.EXTRA_ASSET))
            assertTrue(ContinueReadingStore.open(reopened, saved))
            val restored = requireNotNull(shadowOf(reopened).nextStartedActivity)
            verifyReader(restored, listOf("Salmo 121", "Salmo 126"), listOf("Salmo 48"))
        }
    }

    @Test fun unavailableProperReadingsDoNotFallBackToTheFeria() {
        val temporal = HoursNativeDocument("Oficio ferial", listOf(
            HoursBlock(HoursBlockType.FIRST_READING, "Primera lectura", "Texto ferial"),
            HoursBlock(HoursBlockType.RESPONSORY, "Responsorio", "Respuesta ferial")
        ))
        for (rank in listOf("S", "F")) {
            assertTrue(HoursV5Composition.compose("office", rank, temporal, null).blocks.isEmpty())
        }
    }

    @Test fun optionalMemorialRemainsAvailableAlongsideTheFeria() {
        val februaryThird = Calendar.getInstance().apply { clear(); set(2026, Calendar.FEBRUARY, 3, 12, 0) }
        val office = HoursV5OfficePolicy.resolve(LiturgicalResolver.resolve(context, februaryThird))
        assertEquals(HoursOfficeSource.TEMPORAL, office.defaultOption?.source)
        assertTrue(office.options.any { it.source == HoursOfficeSource.PROPER &&
            it.title.contains("San Blas", ignoreCase = true) })
    }

    @Test fun previouslyStoredAnnotationsStillPointToTheSameAntiphon() {
        val antiphon = "Ant. 1. Toda hermosa eres, María, y en ti no se encuentra la mancha original."
        val quote = "Toda hermosa eres, María"
        val start = antiphon.indexOf(quote)
        val temporal = LiturgicalResolver.resolve(context, date).temporalOffice
        val temporalFile = DailyHoursRepository.hoursFor(context, temporal, date)
            .firstOrNull { it.key == "vespers" }?.filePath.orEmpty()
        // Stable IDs used by the local reader before this update.
        val identity = listOf("sanctoral", "OEBPS/Text/Diciembre.html", "filepos2125766",
            "vespers", temporalFile, "", "", "", "-1").joinToString("\n")
        val documentId = "hours-v5:" + idFor(identity)
        val unitId = "$documentId:" + idFor("ANTIPHON\nAntífona\n$antiphon") + ":1"

        val ids = mapOf(StudyEntry.NOTE to "lit001-note", StudyEntry.BOOKMARK to "lit001-bookmark",
            StudyEntry.HIGHLIGHT to "lit001-highlight")
        ids.forEach { (type, id) ->
            val entry = StudyEntry().apply {
                this.id = id
                this.type = type
                sourceKey = unitId
                semanticUnitId = unitId
                contentId = documentId
                anchorText = quote
                this.quote = quote
                startOffset = start
                endOffset = start + quote.length
            }
            assertTrue(StudyStore.save(context, entry))
        }
        context.getSharedPreferences("hours_source_v5", Context.MODE_PRIVATE).edit()
            .putBoolean("library", true).apply()
        Robolectric.buildActivity(HoursV5Activity::class.java, hubIntent()).setup().use { controller ->
            val hub = controller.get()
            assertLocalSolemnity(hub)
            val vespers = openHour(hub, "Vísperas")
            repeat(2) {
                Robolectric.buildActivity(HoursV5ReaderActivity::class.java, vespers).setup().use {
                    verifyText(it.get(), listOf("Salmo 121", antiphon), emptyList())
                    val matches = views(it.get()).filter { view -> view.text.toString() == antiphon }
                    assertTrue(matches.any { view ->
                        "lit001-highlight" in TextViewReaderChrome.highlightIdsAt(view.text, start)
                    })
                }
            }
        }
        val saved = StudyStore.forSource(context, unitId).associateBy { it.type }
        assertEquals(ids, saved.mapValues { it.value.id })
        assertTrue(saved.values.all {
            it.semanticUnitId == unitId && it.anchorText == quote &&
                it.startOffset == start && it.endOffset == start + quote.length
        })
    }

    private fun verifyHour(hub: HoursV5Activity, title: String, expected: List<String>, forbidden: List<String>) {
        val intent = openHour(hub, title)
        assertEquals("sanctoral", intent.getStringExtra(HoursV5ReaderActivity.EXTRA_VOLUME_ID))
        assertEquals("S", intent.getStringExtra(HoursV5ReaderActivity.EXTRA_OFFICE_RANK))
        assertEquals("2026-12-08", intent.getStringExtra(HoursV5ReaderActivity.EXTRA_LITURGICAL_DATE))
        verifyReader(intent, expected, forbidden)
    }

    private fun verifyReader(intent: Intent, expected: List<String>, forbidden: List<String>) {
        Robolectric.buildActivity(HoursV5ReaderActivity::class.java, intent).setup().use {
            verifyText(it.get(), expected, forbidden)
        }
    }

    private fun assertLocalSolemnity(hub: HoursV5Activity) {
        verifyText(hub, listOf("Fuente: solo biblioteca local", "Fuente activa: propio del santoral", "Inmaculada"),
            listOf("Oficios publicados para"))
        assertFalse(views(hub).single { it.text.startsWith("Oficio:") }.isEnabled)
    }

    private fun openHour(hub: HoursV5Activity, title: String): Intent {
        val label = await(title) { views(hub).firstOrNull { it.text.toString() == title } }
        val card = label.parent as View
        assertTrue("$title no está habilitada", card.isEnabled)
        assertTrue("$title no abrió su lector", card.performClick())
        return requireNotNull(shadowOf(hub).nextStartedActivity).also {
            assertNull(it.getStringExtra(HoursDailyRepository.EXTRA_ASSET))
        }
    }

    private fun verifyText(activity: Activity, expected: List<String>, forbidden: List<String>) {
        val rendered = await("texto $expected en ${activity.localClassName}", {
            renderedText(activity).take(600)
        }) {
            renderedText(activity).takeIf { text -> expected.all { text.contains(it, ignoreCase = true) } }
        }
        forbidden.forEach { assertFalse("Texto ajeno: $it", rendered.contains(it, ignoreCase = true)) }
    }

    private fun renderedText(activity: Activity): String = views(activity).joinToString("\n") { it.text }

    private fun views(activity: Activity): List<TextView> = views(activity.findViewById<View>(android.R.id.content))

    private fun views(view: View): List<TextView> = when (view) {
        is TextView -> listOf(view)
        is ViewGroup -> (0 until view.childCount).flatMap { views(view.getChildAt(it)) }
        else -> emptyList()
    }

    private fun <T : Any> await(target: String, diagnostics: () -> String = { "" }, check: () -> T?): T {
        val until = System.nanoTime() + 10_000_000_000L
        do {
            shadowOf(Looper.getMainLooper()).idle()
            check()?.let { return it }
            Thread.sleep(20)
        } while (System.nanoTime() < until)
        error("No se encontró $target. ${diagnostics()}")
    }

    private fun hubIntent(): Intent = Intent(context, HoursV5Activity::class.java)
        .putExtra(HoursV5Activity.EXTRA_YEAR, 2026)
        .putExtra(HoursV5Activity.EXTRA_MONTH, Calendar.DECEMBER)
        .putExtra(HoursV5Activity.EXTRA_DAY, 8)

    private fun installDatedVespersFixture() {
        val worker = Executors.newSingleThreadExecutor()
        try {
            worker.submit {
                val key = "2026-12-08"
                val path = "$key/day/vespers.json"
                val celebration = requireNotNull(LiturgicalResolver.primaryEvent(
                    LiturgicalCalendarRepository.eventsFor(context, date))).summary
                val option = JSONObject().put("id", "lit001-test").put("title", celebration)
                    .put("hours", JSONObject().put("vespers", path))
                val manifest = JSONObject().put("schema", 1).put("days", JSONObject().put(key,
                    JSONObject().put("date", key).put("options", JSONArray().put(option))))
                val file = File.createTempFile("lit001", ".zip", context.cacheDir)
                ZipOutputStream(file.outputStream()).use { zip ->
                    fun write(name: String, json: JSONObject) {
                        zip.putNextEntry(ZipEntry("hours-daily/$name"))
                        zip.write(json.toString().toByteArray(Charsets.UTF_8))
                        zip.closeEntry()
                    }
                    write("manifest.json", manifest)
                    write(path, JSONObject().put("date", key).put("hour", "vespers")
                        .put("paragraphs", JSONArray().put("Documento sintético fechado")))
                }
                val descriptor = ContentModuleDescriptor(JSONObject().put("id", "hours-daily-2026-12")
                    .put("version", "1").put("sha256", ContentIntegrity.sha256(file)).put("bytes", file.length())
                    .put("jurisdiction", "EC").put("language", "es").put("license", "Test fixture"))
                assertTrue(file.renameTo(ModuleArchiveStore.target(context, descriptor)))
                ModuleCatalogDb.open(context).recordInstalled(descriptor)
                val published = requireNotNull(HoursDailyRepository.day(context, date))
                assertTrue(published.getJSONArray("options").getJSONObject(0)
                    .getJSONObject("hours").getString("vespers").isNotEmpty())
            }.get()
        } finally {
            worker.shutdownNow()
        }
    }

    private fun idFor(text: String): String = UUID.nameUUIDFromBytes(text.toByteArray(Charsets.UTF_8)).toString()
}
