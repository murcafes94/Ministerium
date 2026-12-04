package com.fabri.ministerium

import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class HoursInvitatoryRegressionTest {
    private val context get() = RuntimeEnvironment.getApplication()

    @Test fun decemberFourthUsesOneFormWithoutDatedAssetsAndSeventeenthChangesAntiphon() {
        val decemberFourth = Calendar.getInstance().apply { clear(); set(2026, Calendar.DECEMBER, 4) }
        assertNull(HoursDailyRepository.day(context, decemberFourth))
        val early = HoursInvitatory.advent(context, "2026-12-04")
        assertEquals(early.antiphon, HoursInvitatory.advent(context, "2026-12-16").antiphon)
        assertTrue(early.antiphon.startsWith("Al Rey que viene"))
        assertTrue(HoursInvitatory.advent(context, "2026-12-17").antiphon.startsWith("El Señor está cerca"))
        val contents = asset("advent/OEBPS/Text/Section0003.html")
        assertEquals(2, Regex("abre mis labios").findAll(contents).count())
        assertEquals(early.antiphon, HoursInvitatory.localAntiphon(contents, "filepos1477098"))
        for (number in listOf(94, 99, 66, 23)) {
            val blocks = early.blocks(number, false)
            assertEquals(listOf("Salmo $number"), blocks.filter { it.type == HoursBlockType.PSALMODY }.map { it.title })
            assertEquals(1, blocks.count { it.body.contains("abre mis labios") })
            assertEquals(1, blocks.count { it.body.startsWith("Gloria al Padre") })
            assertEquals(2, blocks.count { it.body == early.antiphon })
            assertFalse(blocks.any { it.body.contains("El Señor está cerca") })
            assertTrue(early.blocks(number, true).count { it.body == early.antiphon } > 2)
        }
    }

    @Test fun localChristmasLentEasterAndOrdinaryFormsUseTheirOwnAntiphon() {
        val cases = listOf(
            Triple("christmas/OEBPS/Text/Invitatorios.html", "filepos824956", "A Cristo, que por nosotros ha nacido"),
            Triple("lent/OEBPS/Text/index_split_015.html", "filepos2387934", "A Cristo, el Señor"),
            Triple("easter/OEBPS/Text/index_split_015.html", "filepos2175662", "Verdaderamente ha resucitado"),
            Triple("ordinary/OEBPS/Text/index_split_099.html", "", "Venid, adoremos al Señor")
        )
        for ((file, anchor, expected) in cases) {
            assertTrue(file, HoursInvitatory.localAntiphon(asset(file), anchor)?.startsWith(expected) == true)
        }
    }

    @Test fun distinctDatedCelebrationsKeepTheirOwnLocalAntiphons() {
        val date = "2026-01-25"
        val temporal = HoursDailyRepository.document(context, "$date/day/invitatory.json", date, "Invitatorio")
        val feast = HoursDailyRepository.document(context, "$date/1/invitatory.json", date, "Invitatorio")
        assertTrue(HoursInvitatory.datedAntiphon(temporal)?.startsWith("Venid, aclamemos") == true)
        assertTrue(HoursInvitatory.datedAntiphon(feast)?.contains("conversión del Maestro") == true)
    }

    @Test fun firstHourReplacesTheOpeningAndKeepsReadingUnitsAndLaudsCollisionPolicy() {
        for (name in listOf("Laudes", "Oficio de lectura")) {
            val hymn = HoursBlock(HoursBlockType.HYMN, "Himno", "Texto", "existing.hymn")
            val laudsPsalm = HoursBlock(HoursBlockType.PSALMODY, "Salmo 99", "Texto", "existing.psalm")
            val office = HoursNativeDocument(name, listOf(
                HoursBlock(HoursBlockType.TEXT, "", "V. Dios mío, ven en mi auxilio"),
                HoursBlock(HoursBlockType.TEXT, "", "R. Señor, date prisa en socorrerme"), hymn, laudsPsalm))
            assertEquals(listOf(hymn, laudsPsalm), HoursInvitatory.withoutOpening(office).blocks)
            assertEquals(listOf(94, 66, 23), HoursInvitatory.form(context, "Antífona")
                .choices(office))
        }
    }

    @Test fun datedLaudsDoesNotPrayThePackagedInvitatoryWhenItIsNotTheFirstHour() {
        val date = "2026-01-25"
        val lauds = HoursDailyRepository.document(context, "$date/day/lauds.json", date, "Laudes")
        val office = HoursDailyRepository.document(context, "$date/day/office.json", date, "Oficio")
        val opening = HoursInvitatory.ordinaryOpeningFrom(office)
        assertTrue(opening.isNotEmpty())
        val result = HoursInvitatory.selectOpening(lauds, false, opening)
        assertFalse(result.blocks.any { it.body.contains("abre mis labios") })
        assertTrue(result.blocks.any { it.body.contains("Dios mío, ven en mi auxilio") })
        assertFalse(HoursInvitatory.withoutOpening(office).blocks.any {
            it.body.contains("abre mis labios") || it.body.contains("Dios mío, ven en mi auxilio")
        })
    }

    @Test fun memorialAndSolemnityKeepTheirDatedAntiphons() {
        for ((date, text) in listOf("2026-08-04" to "Pastor supremo", "2026-03-19" to "solemnidad de san José")) {
            val document = HoursDailyRepository.document(context, "$date/day/invitatory.json", date, "Invitatorio")
            assertTrue(HoursInvitatory.datedAntiphon(document)?.contains(text) == true)
        }
    }

    private fun asset(path: String): String =
        context.assets.open("hours-clean/$path").bufferedReader().use { it.readText() }
}
