package com.fabri.ministerium

import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.Calendar
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class Lit001RegressionTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val date get() = Calendar.getInstance().apply { clear(); set(2026, Calendar.DECEMBER, 8, 12, 0) }

    @Test fun reorderedPublicationCannotSelectOrRestoreTheFeria() {
        val published = org.json.JSONObject("""
            {"options":[
              {"id":"sync/2026/dic/08/1","title":"Del propio del Tiempo"},
              {"id":"sync/2026/dic/08","title":"La Inmaculada Concepción de la Santísima Virgen María"}
            ]}
        """)
        val events = LiturgicalCalendarRepository.eventsFor(context, date)
        val eligible = requireNotNull(HoursPublishedPolicy.eligible(published, events)).getJSONArray("options")
        assertEquals(1, eligible.length())
        assertEquals("sync/2026/dic/08", eligible.getJSONObject(0).getString("id"))
        published.put("options", org.json.JSONArray().put(published.getJSONArray("options").getJSONObject(0)))
        assertNull(HoursPublishedPolicy.eligible(published, events))
    }

    @Test fun importedFormRendersOfflineAfterReaderRecreation() {
        // The upstream December corpus is provided by the private validation build.
        org.junit.Assume.assumeTrue(context.assets.list("hours-daily/2026-12-08")?.isNotEmpty() == true)
        val day = requireNotNull(HoursDailyRepository.day(context, date))
        val options = day.getJSONArray("options")
        assertEquals(1, options.length())
        val hours = options.getJSONObject(0).getJSONObject("hours")
        fun render(hour: String, expected: List<String>, forbidden: List<String>) {
            val intent = android.content.Intent(context, HoursV5ReaderActivity::class.java)
                .putExtra(HoursDailyRepository.EXTRA_ASSET, hours.getString(hour))
                .putExtra(HoursDailyRepository.EXTRA_DATE, "2026-12-08")
                .putExtra(HoursV5ReaderActivity.EXTRA_HOUR_KEY, hour)
                .putExtra(HoursV5ReaderActivity.EXTRA_DAILY_HOURS, hours.toString())
            fun text(view: android.view.View): Sequence<String> = when (view) {
                is android.widget.TextView -> sequenceOf(view.text.toString())
                is android.view.ViewGroup -> (0 until view.childCount).asSequence().flatMap { text(view.getChildAt(it)) }
                else -> emptySequence()
            }
            repeat(2) {
                org.robolectric.Robolectric.buildActivity(HoursV5ReaderActivity::class.java, intent)
                    .setup().use { controller ->
                        var rendered = ""
                        val deadline = System.nanoTime() + 5_000_000_000L
                        do {
                            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                            rendered = text(controller.get().findViewById(android.R.id.content)).joinToString("\n")
                            if (expected.all { it in rendered }) break
                            Thread.sleep(20)
                        } while (System.nanoTime() < deadline)
                        assertTrue(rendered.take(850), expected.all { it in rendered })
                        assertTrue(rendered.take(850), forbidden.none { it in rendered })
                    }
            }
        }
        render("invitatory", listOf("concebida sin pecado"), listOf("Al Rey que viene"))
        render("lauds", listOf("Virgen inmaculada"), listOf("Salmo 42", "Salmo 126"))
        render("vespers", listOf("Salmo 121", "Salmo 126"), listOf("Salmo 48"))
    }

    @Test fun auditPublicationAgainstTheOfflineOrdo() {
        val contents = context.assets.open("hours-daily/manifest.json")
            .bufferedReader().use { it.readText() }
        val manifest = org.json.JSONObject(contents)
        org.junit.Assume.assumeTrue(manifest.optString("commit") == "898e863473432b0a11d4041dc52b18ba522d1e23")
        val days = manifest.getJSONObject("days")
        for (key in days.keys().asSequence().sorted()) {
            val fields = key.split('-').map(String::toInt)
            val selected = Calendar.getInstance().apply {
                clear()
                set(fields[0], fields[1] - 1, fields[2], 12, 0)
            }
            val events = LiturgicalCalendarRepository.eventsFor(context, selected)
            val forms = HoursPublishedPolicy.eligible(days.getJSONObject(key), events)?.getJSONArray("options")
            val ids = if (forms == null) "" else (0 until forms.length()).joinToString(";") {
                forms.getJSONObject(it).getString("id")
            }
            println("LIT001-ORDO|$key|$ids")
        }
    }

    @Test fun localProperHasIsolatedLaudsAndSecondVespers() {
        val day = LiturgicalResolver.resolve(context, date)
        val proper = requireNotNull(HoursV5OfficePolicy.resolve(day).defaultOption).office
        val hours = DailyHoursRepository.hoursFor(context, proper, date).associateBy { it.key }
        assertTrue("Available: " + hours.mapValues { it.value.fragment },
            hours.containsKey("lauds") && hours.containsKey("vespers"))
        fun blocks(key: String): String {
            val entry = hours.getValue(key)
            val root = EpubUtils.ensureExtracted(context, entry.volume)
            val file = File(root, entry.filePath)
            val html = DailyHoursRepository.scopeInlineProper(context, entry.volume, entry.filePath, entry.fragment, file.readText())
            return HoursV5DocumentParser.parse(entry.title, html, entry.fragment, entry.scrollText,
                file, root).blocks.joinToString("\n") { it.title + "\n" + it.body }
        }
        val evening = blocks("vespers")
        assertTrue(evening.take(450), "Salmo 121" in evening && "Salmo 126" in evening)
        assertFalse("I Vespers leaked into II Vespers", "Pongo hostilidad entre ti y la mujer, entre tu linaje" in evening)
        assertFalse("Next celebration leaked into Vespers", "SAN JUAN DIEGO" in evening.uppercase())
        assertFalse("Vespers leaked into Lauds", "Salmo 126" in blocks("lauds"))
    }
}
