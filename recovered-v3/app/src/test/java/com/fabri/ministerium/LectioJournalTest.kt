package com.fabri.ministerium

import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class LectioJournalTest {
    private val context get() = RuntimeEnvironment.getApplication()

    @Test fun reopeningKeepsSeparateStagesAndUpdatedSearch() {
        val first = LectioEntry(title = "Una lectio", reference = "Jn 1", anchor = "bible:John:1",
            passage = "Texto seleccionado", steps = List(7) { if (it == 2) "mediación" else "" })
        val original = LectioJournal(context)
        try { original.save(first) } finally { original.close() }
        val journal = LectioJournal(context)
        try {
            assertEquals(first.steps, journal.get(first.id)?.steps)
            assertEquals(first.passage, journal.get(first.id)?.passage)
            assertEquals(first.id, journal.find("mediación").single().id)
            journal.save(first.copy(steps = List(7) { if (it == 5) "compromiso" else "" },
                state = "pausada", stage = 5, favorite = true))
            assertTrue(journal.find("mediación").isEmpty())
            assertEquals(first.id, journal.find("compromiso").single().id)
            assertEquals(5, journal.get(first.id)?.stage)
            journal.delete(first.id)
            assertTrue(journal.find("compromiso").isEmpty())
        } finally { journal.close() }
    }

    @Test fun foreignCelebrationCannotBeTreatedAsLocalProper() {
        assertFalse(LectioSource.sameCelebration("Santa Marianita de Jesús", "Feria de Pascua"))
        assertFalse(LectioSource.sameCelebration("Domingo II de Adviento", ""))
        assertTrue(LectioSource.sameCelebration("Inmaculada Concepción", "INMACULADA CONCEPCIÓN (SOLEMNIDAD)"))
    }

    @Test fun exportEncodesPersonalTextRatherThanInterpretingItAsTex() {
        val personal = "\\input{otro} % prueba"
        val record = LectioEntry(steps = List(7) { if (it == 2) personal else "" })
        val export = LectioExport.tex(record)
        assertFalse(export.contains(personal))
        val expected = android.util.Base64.encodeToString(personal.toByteArray(), android.util.Base64.NO_WRAP)
        assertTrue(export.contains("\\lectiocampo{meditatio}{$expected}"))
    }
}
