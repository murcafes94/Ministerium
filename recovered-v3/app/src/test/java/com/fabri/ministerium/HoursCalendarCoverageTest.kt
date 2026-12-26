package com.fabri.ministerium

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class HoursCalendarCoverageTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private fun date(year: Int, month: Int, day: Int) = Calendar.getInstance().apply {
        clear()
        set(year, month - 1, day, 12, 0)
    }

    @Test fun eveningAndComplineHaveTheSamePrecedence() {
        for (year in 2026..2027) {
            for (day in listOf(24, 31)) {
                val eve = HoursEvening.resolve(context, date(year, 12, day))
                assertTrue(eve.first)
                assertEquals(Calendar.SATURDAY, eve.complineDay)
            }
            val christmas = HoursEvening.resolve(context, date(year, 12, 25))
            assertFalse(christmas.first)
            assertEquals(Calendar.SUNDAY, christmas.complineDay)
            if (LiturgicalCalendarRepository.hasCalendar(context, year)) {
                assertTrue(HoursEvening.resolve(context, date(year, 12, 7)).first)
                // 12 December falls on an Advent Sunday in 2027, a Saturday in 2026.
                assertEquals(year == 2027, HoursEvening.resolve(context, date(year, 12, 11)).first)
                assertEquals(Calendar.SUNDAY, HoursEvening.resolve(context, date(year, 12, 8)).complineDay)
            }
        }
        assertFalse(HoursEvening.resolve(context, date(2026, 4, 4)).first)
        assertTrue(HoursEvening.resolve(context, date(2026, 12, 19)).first)
    }

    @Test fun lentSeparatesBothReadingCyclesAndKeepsTheirResponsesUpToLauds() {
        val root = "hours-clean/lent/OEBPS/Text"
        var pages = 0
        val response = Regex("(?i)>Responsorio\\s*|>Responsorio\\u00a0")
        for (name in requireNotNull(context.assets.list(root)).filter { it.endsWith(".html") }) {
            val html = context.assets.open("$root/$name").bufferedReader().use { it.readText() }
            if (!html.contains("OFICIO DE LECTURA")) continue
            pages++
            for (year in 2026..2027) {
                val office = requireNotNull(HoursLent.office(html, year)) { name }
                assertFalse(name, "LAUDES" in office || "VÍSPERAS" in office)
                assertEquals(name, 2, response.findAll(office).count())
                if ("Año I:" in html) {
                    assertEquals(name, year == 2026, "Año II:" in office)
                    assertEquals(name, year == 2027, "Año I:" in office)
                }
            }
        }
        assertEquals(46, pages)
        val file = context.assets.open("$root/Section0014.html").bufferedReader().use { it.readText() }
        assertNull(HoursLent.office(file.replace("Año II:", ""), 2026))
        assertNull(HoursLent.office(file.replace("LAUDES", ""), 2026))
        val lauds = HoursLent.hour(file, "filepos991239")
        assertTrue("LAUDES" in lauds && "HORA INTERMEDIA" !in lauds && "VÍSPERAS" !in lauds)
        val mid = HoursLent.hour(file, "filepos1002531")
        assertTrue("HORA INTERMEDIA" in mid && "VÍSPERAS" !in mid)
        val day = date(2026, 3, 9)
        val entry = DailyHoursRepository.hoursFor(context, LiturgicalResolver.resolve(context, day).temporalOffice, day)
            .single { it.key == "office" }
        assertTrue(entry.filePath.endsWith("Section0014.html"))
    }

    @Test fun ordoAndLocalRoutesInventoryDoesNotEquateCardsWithCompleteTexts() {
        val dated = context.assets.open("hours-daily/manifest.json").bufferedReader().use {
            JSONObject(it.readText()).getJSONObject("days")
        }
        val keys = HoursV5Semantic.items().map { it.key }.toSet()
        val years = if (BuildConfig.BUNDLED_EC_2027) 2026..2027 else 2026..2026
        for (year in years) {
            val selected = date(year, 1, 1)
            var count = 0
            val localCounts = sortedMapOf<Int, Int>()
            val eligibleCounts = sortedMapOf<Int, Int>()
            while (selected.get(Calendar.YEAR) == year) {
                val iso = String.format(Locale.ROOT, "%tF", selected)
                val events = LiturgicalCalendarRepository.eventsFor(context, selected)
                val primary = events.filterNot { it.isOptionalMemorial || it.isCommemoration }
                assertEquals(iso, 1, primary.size)
                val published = dated.optJSONObject(iso)?.let { HoursPublishedPolicy.eligible(it, events) }
                val n = published?.getJSONArray("options")?.getJSONObject(0)?.getJSONObject("hours")?.length() ?: 0
                eligibleCounts[n] = (eligibleCounts[n] ?: 0) + 1
                val day = LiturgicalResolver.resolve(context, selected)
                val chosen = HoursV5OfficePolicy.resolve(day).defaultOption?.office
                val entries = DailyHoursRepository.hoursFor(context, chosen, selected)
                val available = entries.map { it.key }.toMutableSet()
                assertEquals(iso, entries.size, available.size)
                if (chosen?.isMandatoryMemorial == true || chosen?.isOptionalMemorial == true) {
                    available.addAll(DailyHoursRepository.hoursFor(context, day.temporalOffice, selected).map { it.key })
                }
                assertTrue(iso, keys.containsAll(available))
                localCounts[available.size] = (localCounts[available.size] ?: 0) + 1
                if (available.size != keys.size) println("UNAVAILABLE|$iso|${keys - available}")
                if (selected.get(Calendar.MONTH) == Calendar.DECEMBER &&
                    selected.get(Calendar.DAY_OF_MONTH) in setOf(8, 17, 21, 22, 23, 24, 25)) {
                    assertEquals(iso, keys, available)
                }
                count++
                selected.add(Calendar.DAY_OF_YEAR, 1)
            }
            assertEquals(365, count)
            println("COVERAGE|$year|eligible=$eligibleCounts|localRoutes=$localCounts")
        }
    }
}
