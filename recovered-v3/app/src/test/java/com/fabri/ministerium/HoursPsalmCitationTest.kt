package com.fabri.ministerium

import android.graphics.Color
import android.text.Layout
import android.text.Spanned
import android.text.style.AlignmentSpan
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class HoursPsalmCitationTest {
    @Test fun sourcePsalmSentenceMovesTogetherToTheRightWithoutChangingItsText() {
        val html = RuntimeEnvironment.getApplication().assets
            .open("hours-clean/advent/OEBPS/Text/index_split_099.html").bufferedReader().use { it.readText() }
        val document = HoursV5DocumentParser.parse("Oficio de lectura", html, null, null)
        val sentence = document.blocks.single { "Para el Señor un día" in it.body }
        assertEquals(HoursPhrase.Role.SENTENCE, sentence.editorialPhrase)
        val styled = HoursPrayerTypography.format(sentence.body, sentence.type,
            Color.RED, Color.GRAY, sentence.editorialPhrase) as Spanned
        assertEquals(sentence.body, styled.toString())
        val alignment = styled.getSpans(0, styled.length, AlignmentSpan::class.java).single()
        assertEquals(Layout.Alignment.ALIGN_OPPOSITE, alignment.alignment)
        assertEquals(0, styled.getSpanStart(alignment))
        assertEquals(styled.length, styled.getSpanEnd(alignment))
        assertEquals(.85f, styled.getSpans(0, styled.length, RelativeSizeSpan::class.java).single().sizeChange, .001f)
        assertTrue(document.blocks.any { it.title == "Salmo 89" })
    }

    @Test fun multilineReferenceHasOnlyOneSizeReduction() {
        val text = "Para el Señor un día es como mil años,\ny mil años como un día.\n(2Pe 3, 8)"
        val styled = HoursPrayerTypography.format(text, HoursBlockType.REFERENCE, Color.RED, Color.GRAY) as Spanned
        assertEquals(text, styled.toString())
        assertEquals(1, styled.getSpans(0, styled.length, RelativeSizeSpan::class.java).size)
        assertEquals(1, styled.getSpans(0, styled.length, AlignmentSpan::class.java).size)
    }

    @Test fun antiphonBodyIsNotAColoredRubricInAnyPalette() {
        for (color in listOf(Color.rgb(150,53,44), Color.rgb(150,60,48), Color.rgb(231,141,128))) {
            for (type in listOf(HoursBlockType.ANTIPHON, HoursBlockType.GOSPEL_ANTIPHON)) {
                val original = "Ant. 1. A ti, Señor, levanto mi alma."
                val styled = HoursPrayerTypography.format(original, type, color, Color.GRAY) as Spanned
                assertEquals(original, styled.toString())
                val prefix = styled.getSpans(0, styled.length, ForegroundColorSpan::class.java).single()
                assertEquals(color, prefix.foregroundColor)
                assertEquals("Ant.", original.substring(styled.getSpanStart(prefix), styled.getSpanEnd(prefix)))
                assertFalse(styled.getSpans(5, styled.length, StyleSpan::class.java).any { it.style == android.graphics.Typeface.ITALIC })
                assertEquals(0, styled.getSpans(0, styled.length, AlignmentSpan::class.java).size)
            }
        }
        val rubric = HoursPrayerTypography.format("Se pueden añadir más oraciones.", HoursBlockType.RUBRIC, Color.RED, Color.GRAY) as Spanned
        assertEquals(0, rubric.getSpans(0, rubric.length, RelativeSizeSpan::class.java).size)
        assertTrue(rubric.getSpans(0, rubric.length, ForegroundColorSpan::class.java).isNotEmpty())
    }
}
