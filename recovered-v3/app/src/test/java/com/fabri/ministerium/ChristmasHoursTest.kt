package com.fabri.ministerium

import android.content.Intent
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class ChristmasHoursTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private fun date(year: Int, day: Int) = Calendar.getInstance().apply {
        clear()
        set(year, Calendar.DECEMBER, day, 12, 0)
    }
    private fun entry(year: Int, day: Int, key: String): HourEntry {
        val date = date(year, day)
        val office = requireNotNull(HoursV5OfficePolicy.resolve(LiturgicalResolver.resolve(context, date)).defaultOption)
        return DailyHoursRepository.hoursFor(context, office.office, date).single { it.key == key }
    }

    private fun visible(view: View): String = when (view) {
        is TextView -> view.text.toString()
        is ViewGroup -> (0 until view.childCount).joinToString("\n") { visible(view.getChildAt(it)) }
        else -> ""
    }

    private fun read(year: Int, day: Int, key: String): String {
        val h = entry(year, day, key)
        val intent = Intent().apply {
            putExtra(HoursV5ReaderActivity.EXTRA_VOLUME_ID, h.volume.id)
            putExtra(HoursV5ReaderActivity.EXTRA_FILE_PATH, h.filePath)
            putExtra(HoursV5ReaderActivity.EXTRA_FRAGMENT, h.fragment)
            putExtra(HoursV5ReaderActivity.EXTRA_TITLE, h.title)
            putExtra(HoursV5ReaderActivity.EXTRA_HOUR_KEY, key)
            putExtra(HoursV5ReaderActivity.EXTRA_SCROLL_TEXT, h.scrollText)
            putExtra(HoursV5ReaderActivity.EXTRA_LITURGICAL_DATE, String.format(Locale.ROOT, "%04d-12-%02d", year, day))
        }
        Robolectric.buildActivity(HoursV5ReaderActivity::class.java, intent).setup().use { controller ->
            val end = System.nanoTime() + 15_000_000_000L
            val view = controller.get().window.decorView
            do {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                val text = visible(view)
                if (text.length > 800 || text.contains("No se pudo abrir")) return text
                Thread.sleep(20)
            } while (System.nanoTime() < end)
            return visible(view)
        }
    }

    @Test fun christmasLaudsResolvesTheThreeLinksAndTheUnfragmentedBenedictus() {
        val lauds = read(2026, 25, "lauds")
        for (line in listOf("por ti madrugo", "Bendiga la tierra", "Cantad al Señor un cántico nuevo",
                "porque ha visitado y redimido", "Hb 1, 1-2")) assertTrue(line, line in lauds)
        assertFalse("se toman del domingo I" in lauds)
    }

    @Test fun christmasMiddleHoursRetainSharedPsalmsAndOnlyTheirOwnReading() {
        val refs = mapOf("terce" to "Tt 2, 11-12", "sext" to "1Jn 4, 9", "none" to "Hch 10, 36")
        for ((key, reference) in refs) {
            val text = read(2026, 25, key)
            assertEquals(key, listOf(reference), refs.values.filter { it in text })
            for (psalm in listOf("Salmo 18 B", "Salmo 46", "Salmo 47")) assertTrue("$key: $psalm", psalm in text)
            assertTrue(key, "divinidad de aquel" in text)
        }
    }

    @Test fun immaculateConceptionStartsOnTheSeventhWithoutAmbroseOrSecondVespers() {
        val eve = entry(2026, 7, "vespers")
        assertEquals("sanctoral", eve.volume.id)
        assertEquals("filepos2092631", eve.fragment)
        val text = read(2026, 7, "vespers")
        assertTrue("Tú eres toda hermosa" in text)
        assertFalse("Mística Rosa" in text || "Salmo 121" in text)
        assertEquals("filepos2125766", entry(2026, 8, "vespers").fragment)
    }

    @Test fun christmasHasPrecedenceOverHolyFamilyOnSaturdayAndNewYearStartsOnThe31st() {
        for (year in 2026..2027) {
            assertTrue(entry(year, 24, "vespers").filePath.endsWith("index_split_001.html"))
            assertTrue(entry(year, 25, "vespers").filePath.endsWith("index_split_005.html"))
            assertTrue(entry(year, 31, "vespers").filePath.endsWith("index_split_034.html"))
        }
        assertTrue(entry(2026, 26, "vespers").filePath.endsWith("index_split_006.html"))
    }
}
