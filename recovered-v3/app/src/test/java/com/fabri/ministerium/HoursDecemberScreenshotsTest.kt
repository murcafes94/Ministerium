package com.fabri.ministerium

import android.graphics.Color
import android.text.Spanned
import android.text.Layout
import android.text.style.AlignmentSpan
import android.text.style.RelativeSizeSpan
import android.text.style.LeadingMarginSpan
import android.text.style.ForegroundColorSpan
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[28])
class HoursDecemberScreenshotsTest {
    private val context get()=RuntimeEnvironment.getApplication()
    private fun source(path:String)=context.assets.open("hours-clean/advent/OEBPS/Text/$path")
        .bufferedReader().use { it.readText() }

    @Test fun sourcePsalm100CitationAndCalendarInstructionKeepTheirDistinctRoles() {
        val doc=HoursV5DocumentParser.parse("Laudes",source("index_split_120.html"),null,null)
        val stanza=doc.blocks.single { "Voy a cantar la bondad" in it.body }
        assertEquals("The four source verses remain a stanza",4,stanza.body.lines().size)
        val citation=doc.blocks.single { "Si me amáis" in it.body }
        assertEquals(HoursPhrase.Role.SENTENCE,citation.editorialPhrase)
        val styled=HoursPrayerTypography.format(citation.body,citation.type,Color.RED,Color.GRAY,citation.editorialPhrase) as Spanned
        assertEquals(citation.body,styled.toString())
        assertEquals(Layout.Alignment.ALIGN_OPPOSITE,styled.getSpans(0,styled.length,AlignmentSpan::class.java).single().alignment)
        assertEquals(.85f,styled.getSpans(0,styled.length,RelativeSizeSpan::class.java).single().sizeChange,.001f)
        val instruction=doc.blocks.single { "El 24 de diciembre tiene" in it.body }
        assertEquals(HoursPhrase.Role.RUBRIC,instruction.editorialPhrase)
        val rubric=HoursPrayerTypography.format(instruction.body,instruction.type,Color.RED,Color.GRAY,instruction.editorialPhrase) as Spanned
        assertTrue(rubric.getSpans(0,rubric.length,ForegroundColorSpan::class.java).any { it.foregroundColor==Color.RED })
        assertEquals(instruction.body,rubric.toString())
    }
    @Test fun december22PetitionsHavePairedEditorialRolesAndDisplayOnlyContinuationMarks() {
        val doc=HoursV5DocumentParser.parse("Laudes",source("index_split_159.html"),null,null)
        val petitions=doc.blocks.filter { it.editorialPhrase==HoursPhrase.Role.PETITION }
        val continuations=doc.blocks.filter { it.editorialPhrase==HoursPhrase.Role.PETITION_CONTINUATION }
        assertEquals(4,petitions.size);assertEquals(4,continuations.size)
        val next=continuations.first()
        val styled=HoursPrayerTypography.spacing(context,next.body,false,next.editorialPhrase) as Spanned
        assertEquals(next.body,styled.toString())
        assertEquals(1,styled.getSpans(0,styled.length,LeadingMarginSpan::class.java).size)
        val free=doc.blocks.single { "Se pueden añadir algunas intenciones libres" in it.body }
        assertTrue(HoursPhrase.roles(free.body,free.type).any { it.role==HoursPhrase.Role.RUBRIC })
    }
    @Test fun benedictusVersesKeepPoeticSpacingUntilPrecesAndPreserveEveryCharacter() {
        var flow=HoursPrayerTypography.poetryAfter(HoursBlockType.CANTICLE,false)
        flow=HoursPrayerTypography.poetryAfter(HoursBlockType.TEXT,flow)
        assertTrue(flow)
        assertTrue(HoursPrayerTypography.verseBody(HoursBlockType.TEXT,flow,false))
        assertFalse(HoursPrayerTypography.verseBody(HoursBlockType.REFERENCE,flow,true))
        assertFalse(HoursPrayerTypography.verseBody(HoursBlockType.TEXT,flow,true,HoursPhrase.Role.SENTENCE))
        val originalCanticle=HoursV5DocumentParser.parse("Laudes",source("Section0005.html"),null,null)
        val caption=originalCanticle.blocks.single { "Cántico de Zacarías" in it.body }
        assertEquals(HoursPhrase.Role.PSALM_TITLE,caption.editorialPhrase)
        assertFalse(HoursPrayerTypography.poetryAfter(HoursBlockType.INTERCESSIONS,flow))
        val text="Bendito sea el Señor, Dios de Israel,\nporque ha visitado y redimido a su pueblo,\nsuscitándonos una fuerza de salvación"
        val styled=HoursPrayerTypography.spacing(context,text,true) as Spanned
        assertEquals(text,styled.toString())
        assertEquals(1,styled.getSpans(0,styled.length,LeadingMarginSpan.LeadingMarginSpan2::class.java).size)
        val block=HoursBlock(HoursBlockType.CANTICLE,"Cántico evangélico · Benedictus","Benedictus\n\n$text")
        assertEquals("",HoursPrayerTypography.title(block))
        val canticle=HoursPrayerTypography.format(block.body,block.type,Color.RED,Color.GRAY) as Spanned
        assertEquals(block.body,canticle.toString())
        assertEquals(Layout.Alignment.ALIGN_CENTER,canticle.getSpans(0,10,AlignmentSpan::class.java).first().alignment)
    }
}
