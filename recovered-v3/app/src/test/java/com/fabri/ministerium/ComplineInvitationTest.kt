package com.fabri.ministerium

import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class ComplineInvitationTest {
    @Test fun spokenInvitationIsSeparateFromTheRubricAndPrecedesPenance() {
        val context = RuntimeEnvironment.getApplication()
        val data = ComplineContentRepository.load(context)
        val invitation = "Hermanos, habiendo llegado al final de esta jornada que Dios nos ha concedido, reconozcamos sinceramente nuestros pecados."
        assertEquals(invitation, ComplineContentRepository.penitentialIntroduction(data))
        assertTrue(ComplineContentRepository.examinationRubric(data).startsWith("Es muy de alabar"))
        val controller = Robolectric.buildActivity(HoursV5ComplineActivity::class.java).setup()
        val bodies = texts(controller.get().window.decorView)
        val rubricIndex = bodies.indexOfFirst { it.text.toString().startsWith("Es muy de alabar") }
        val invitationIndex = bodies.indexOfFirst { it.text.toString() == invitation }
        val penanceIndex = bodies.indexOfFirst { it.text.toString().startsWith("Yo confieso") }
        assertTrue(rubricIndex >= 0 && rubricIndex < invitationIndex && invitationIndex < penanceIndex)
        val rubric = bodies[rubricIndex].text as Spanned
        assertTrue(rubric.getSpans(0, rubric.length, ForegroundColorSpan::class.java).isNotEmpty())
        val spoken = bodies[invitationIndex].text as Spanned
        assertEquals(0, spoken.getSpans(0, spoken.length, ForegroundColorSpan::class.java).size)
        assertNotNull(bodies[invitationIndex].customSelectionActionModeCallback)
        controller.pause().stop().destroy()
    }
    @Test fun complineKeepsPsalmTextAndUsesSemanticSubtitleAlignment() {
        val context = RuntimeEnvironment.getApplication()
        val date = android.content.Intent()
            .putExtra(HoursV5ComplineActivity.EXTRA_YEAR, 2026)
            .putExtra(HoursV5ComplineActivity.EXTRA_MONTH, java.util.Calendar.DECEMBER)
            .putExtra(HoursV5ComplineActivity.EXTRA_DAY, 7)
        val controller = Robolectric.buildActivity(HoursV5ComplineActivity::class.java, date).setup()
        val data = ComplineContentRepository.load(context)
        val parts = ComplineContentRepository.formForDay(data, java.util.Calendar.MONDAY).getJSONArray("psalmody")
        val expected = (0 until parts.length()).map { parts.getJSONObject(it).getString("text").trim() }
            .filter { it.isNotEmpty() }.joinToString("\n\n")
        val body = texts(controller.get().window.decorView).single { it.text.toString() == expected }.text as Spanned
        val alignments = body.getSpans(0, body.length, android.text.style.AlignmentSpan::class.java).map { it.alignment }
        assertTrue(android.text.Layout.Alignment.ALIGN_OPPOSITE in alignments)
        assertTrue(android.text.Layout.Alignment.ALIGN_CENTER in alignments)
        assertEquals(1, body.getSpans(0, body.length, android.text.style.RelativeSizeSpan::class.java).size)
        val accent = android.graphics.Color.parseColor(ReaderVisualPalette.from(context).accent)
        val marks = body.getSpans(0, body.length, ForegroundColorSpan::class.java).filter { it.foregroundColor == accent }
        assertTrue(marks.isNotEmpty())
        assertTrue(marks.all { body.subSequence(body.getSpanStart(it), body.getSpanEnd(it)).toString() == "Ant." })
        controller.pause().stop().destroy()
    }

    private fun texts(view: View): List<TextView> = buildList {
        if (view is TextView) add(view)
        if (view is ViewGroup) for (i in 0 until view.childCount) addAll(texts(view.getChildAt(i)))
    }
}
