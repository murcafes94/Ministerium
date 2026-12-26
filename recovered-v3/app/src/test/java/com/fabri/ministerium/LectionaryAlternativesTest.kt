package com.fabri.ministerium

import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class LectionaryAlternativesTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val date = Calendar.getInstance().apply { clear(); set(2026, 11, 12) }

    private fun source(first: String) = """
        <p>12 de diciembre del 2026<br>Nuestra Señora de Guadalupe</p>
        <p>PRIMERA LECTURA<br>$first</p>
        <p>SALMO RESPONSORIAL<br>Salmo de prueba</p>
        <p>ACLAMACIÓN ANTES DEL EVANGELIO<br>Aclamación de prueba</p>
        <p>EVANGELIO<br>Lc 1, 39-48<br>Texto de control</p>
    """.trimIndent()

    private fun store(source: String): String {
        val html = MassReadingsRepository.extract(source, date).html
        val path = MassReadingsRepository.fileFor(context, date)
        path.parentFile!!.mkdirs()
        path.writeText(html)
        return html
    }

    private fun verifyGuadalupe(source: String) {
        val original = store(source)
        val projected = MassReadingsRepository.read(context, date)
        assertEquals(original, MassReadingsRepository.fileFor(context, date).readText())
        assertEquals(projected, MassReadingsRepository.separateAlternatives(projected))
        assertEquals(2, Regex("<details ").findAll(projected).count())
        val content = requireNotNull(MissalV5Readings.load(context, date))
        val first = requireNotNull(content.reading("first_reading"))
        val other = requireNotNull(content.reading("first_reading_alt_2"))
        assertTrue(first.reference, "Isaías" in first.reference && "7, 10-14" in first.reference)
        assertTrue(other.reference, "Eclesiástico" in other.reference && "24, 23-31" in other.reference)
        assertFalse("Eclesiástico" in first.body || "O bien" in first.body || "Isaías" in other.body)
        assertTrue(first.summary.isNotEmpty() && other.summary.isNotEmpty())
        assertNotEquals(first.body, other.body)
        assertNotNull(content.reading("gospel"))
        assertEquals(content.readings.size, content.readings.distinctBy { it.id }.size)
    }

    @Test fun guadalupeHasIndependentPassagesAndAnchorsEvenOnExistingFiles() {
        verifyGuadalupe(source("[Resumen de control A]<br>Isaías 7, 10-14<br>Bloque A<br><br>" +
            "<em>O bien:</em><br><br>[Resumen de control B]<br>Eclesiástico 24, 23-31<br>Bloque B"))
        verifyGuadalupe(source("[Resumen de control A] Isaías 7, 10-14 Bloque A. O bien: " +
            "[Resumen de control B] Eclesiástico 24, 23-31 Bloque B"))
        // Optional private comparison. No web fetch or editorial text in the repository.
        System.getenv("MINISTERIUM_GUADALUPE_HTML")?.let {
            verifyGuadalupe(File(it).readText())
            println("GUADALUPE|2026-12-12|source-verified")
        }
    }

    @Test fun onlyExplicitFormsWithTheirOwnCitationsAreSeparated() {
        store(source("Forma larga:<br>Is 7, 10-14<br>Bloque A<br>O bien (forma breve):<br>Is 7, 10-11<br>Bloque B"))
        val html = MassReadingsRepository.read(context, date)
        assertTrue(html.take(1050), "Forma larga · Is 7, 10-14" in html && "Forma breve · Is 7, 10-11" in html)
        for (tail in listOf("una cosa o bien otra", "O bien:<br>sin referencia", "O bien:<br>Is 7, 10-11")) {
            val original = store(source("Is 7, 10-14<br>Bloque A<br>$tail"))
            assertEquals(original, MassReadingsRepository.read(context, date))
        }
    }
}
