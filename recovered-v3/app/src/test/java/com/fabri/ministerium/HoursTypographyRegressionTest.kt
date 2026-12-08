package com.fabri.ministerium

import android.graphics.Color
import android.text.Annotation
import android.text.Spanned
import android.text.style.ReplacementSpan
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class HoursTypographyRegressionTest {
    private val context get() = RuntimeEnvironment.getApplication()

    @Test fun localVespersPreservesSelectionOffsetsAndCorrectsThePrintedResponse() {
        val source = context.assets.open("hours-clean/advent/OEBPS/Text/index_split_033.html")
            .bufferedReader().use { it.readText() }
        val document = HoursV5DocumentParser.parse("Vísperas", source, null, null)
        val block = document.blocks.first { "(R Aleluya." in it.body }
        val styled = HoursPrayerTypography.format(block.body, block.type, Color.RED, Color.GRAY) as Spanned
        assertEquals(block.body, styled.toString())
        assertEquals(1, styled.getSpans(0, styled.length, ReplacementSpan::class.java).size)
        assertTrue(document.blocks.any { it.editorialPhrase == HoursPhrase.Role.COMMON_RESPONSE })
        assertTrue(document.blocks.any { it.editorialPhrase == HoursPhrase.Role.PETITION_CONTINUATION })
        val line = "Aleluya.\nLa salvación y la gloria.\n(R Aleluya.\nPorque sus juicios son justos.\nR. Aleluya, aleluya"
        val roles = HoursPhrase.roles(line, HoursBlockType.CANTICLE).map { it.role }
        assertTrue(HoursPhrase.Role.SUNG_RESPONSE in roles)
        assertTrue(HoursPhrase.Role.FINAL_RESPONSE in roles)
    }

    @Test fun decemberEighthSelectsTheImmaculateConceptionInTheLocalCalendar() {
        val date = java.util.Calendar.getInstance().apply {
            clear()
            set(2026, java.util.Calendar.DECEMBER, 8, 12, 0)
        }
        val day = LiturgicalResolver.resolve(context, date)
        val selected = requireNotNull(HoursV5OfficePolicy.resolve(day).defaultOption).office
        assertTrue(selected.title, selected.title.contains("INMACULADA", ignoreCase = true))
        assertTrue(selected.isFeastOrSolemnity)
    }

    @Test fun intercessionsRubricsKeepOriginalTextAndSpacingPersistsIndependently() {
        val original = "Se pueden añadir algunas intenciones libres.\nSe pueden añadir más oraciones."
        val styled = HoursPrayerTypography.format(original, HoursBlockType.INTERCESSIONS, Color.RED, Color.GRAY) as Spanned
        assertEquals(original, styled.toString())
        assertEquals(listOf("RUBRIC", "RUBRIC"), styled.getSpans(0, styled.length, Annotation::class.java).map { it.value })
        ReaderPreferences.setSpacing(context, ReaderPreferences.Space.BEFORE, 14)
        ReaderPreferences.setSpacing(context, ReaderPreferences.Space.AFTER, 2)
        assertEquals(14, ReaderPreferences.spacing(context, ReaderPreferences.Space.BEFORE))
        assertEquals(2, ReaderPreferences.spacing(context, ReaderPreferences.Space.AFTER))
        assertEquals(original, HoursPrayerTypography.spacing(context, styled, false).toString())
    }
}
