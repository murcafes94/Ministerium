package com.fabri.ministerium

import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class HoursPsalmodyTest {
    private val context get() = RuntimeEnvironment.getApplication()

    @Test fun datedFormsBoundEachPsalmAndCanticleByItsOwnAntiphon() {
        for ((date, option) in listOf("2026-01-04" to "day", "2026-03-09" to "day",
                "2026-04-05" to "day", "2026-08-04" to "day", "2026-01-25" to "1",
                "2026-03-19" to "day")) {
            val doc = HoursDailyRepository.document(context, "$date/$option/lauds.json", date, "Laudes")
            val units = HoursPsalmody.units(doc.blocks)
            val editorial = doc.blocks.flatMap { it.editorialPsalmody }
            assertTrue("$date/$option", units.isNotEmpty() || editorial.size == 3)
            for (block in doc.blocks.filter { it.editorialPsalmody.isNotEmpty() }) {
                assertEquals("2026-03-09.lauds.salmodia", block.sectionId)
                assertTrue(block.body.substring(block.editorialPsalmody.first().heading).startsWith("Salmo 83"))
            }
            assertTrue(units.zipWithNext().all { (left, right) -> left.range.last < right.range.first })
            for (unit in units) {
                assertEquals(HoursBlockType.ANTIPHON, doc.blocks[unit.range.first].type)
                assertEquals(HoursBlockType.ANTIPHON, doc.blocks[unit.range.last].type)
            }
        }
    }

    @Test fun substituteOnlyCompleteMatchingPsalmAndKeepAntiphonsAndAnchoredReading() {
        val first = HoursBlock(HoursBlockType.ANTIPHON, "", "Ant. 1. Aclamemos.", "lauds.ant.first")
        val last = HoursBlock(HoursBlockType.ANTIPHON, "", "Ant. Aclamemos.", "lauds.ant.last")
        val reading = HoursBlock(HoursBlockType.READING, "", "Lectura", "lauds.reading")
        val doc = HoursNativeDocument("Laudes", listOf(first,
            HoursBlock(HoursBlockType.PSALMODY, "Salmo 99", ""),
            HoursBlock(HoursBlockType.TEXT, "", "Texto del salmo"), last, reading))
        val form = HoursInvitatory.advent(context, "2026-12-04")
        assertTrue(HoursPsalmody.canReplaceAtLauds(doc, 99))
        val result = HoursPsalmody.replaceAtLauds(doc, 99, form)
        assertSame(first, result.blocks.first())
        assertSame(last, result.blocks[result.blocks.lastIndex - 1])
        assertSame(reading, result.blocks.last())
        assertEquals(94, HoursPsalmody.units(result.blocks).single().psalm)
        val uncertain = doc.copy(blocks = doc.blocks.filter { it !== last })
        assertFalse(HoursPsalmody.canReplaceAtLauds(uncertain, 99))
        assertSame(uncertain, HoursPsalmody.replaceAtLauds(uncertain, 99, form))
    }
}
