package com.fabri.ministerium

import android.app.NotificationManager
import android.content.Context
import android.view.WindowManager
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class LectioPrivacyTest {
    private val context get() = RuntimeEnvironment.getApplication()

    @Test fun encryptedBackupRejectsTamperingAndWrongPasswordAndRestoresWithoutOverwrite() {
        val password = "una frase secreta larga".toCharArray()
        val text = "oración privada para la prueba"
        val source = LectioEntry(anchor = "biblia#12", steps = List(7) { if (it == 3) text else "" })
        val encrypted = LectioBackup.encrypt(listOf(source), password)
        assertFalse(encrypted.toString(Charsets.UTF_8).contains(text))
        assertFalse(encrypted.contentEquals(LectioBackup.encrypt(listOf(source), password)))
        val tampered = encrypted.copyOf().also { it[it.lastIndex] = (it.last().toInt() xor 1).toByte() }
        assertTrue(runCatching { LectioBackup.decrypt(tampered, password) }.isFailure)
        assertTrue(runCatching { LectioBackup.decrypt(encrypted, "otra clave diferente".toCharArray()) }.isFailure)
        val restored = LectioBackup.decrypt(encrypted, password)
        LectioJournal(context).also { journal ->
            try {
                assertEquals(1, journal.restore(restored))
                assertEquals(text, journal.get(source.id)?.steps?.get(3))
                journal.save(source.copy(title = "Versión local"))
                assertEquals(0, journal.restore(restored))
                assertEquals("Versión local", journal.get(source.id)?.title)
                assertEquals(listOf(source.id), journal.related("biblia").map { it.id })
                assertTrue(journal.related("bib").isEmpty())
            } finally { journal.close() }
        }
    }

    @Test fun lockBlocksInitialContentAndSetsSecureWindow() {
        val prefs = context.getSharedPreferences("lectio-privacy", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("lock", true).commit()
        val controller = Robolectric.buildActivity(LectioActivity::class.java,
            LectioActivity.free(context, "Jn 1", "Edición local", "biblia#1", "Texto de prueba")).setup()
        try {
            assertNotEquals(0, controller.get().window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE)
            val journal = LectioJournal(context)
            try { assertTrue(journal.find("").isEmpty()) } finally { journal.close() }
        } finally {
            controller.pause().stop().destroy()
            prefs.edit().clear().commit()
        }
    }

    @Test fun prayerFocusKeepsManualChangesAndRecoversAStaleSession() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        shadowOf(manager).setNotificationPolicyAccessGranted(true)
        manager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS)
        assertTrue(PrayerFocusController.enterExplicit(context))
        manager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_NONE)
        PrayerFocusController.exit(context)
        assertEquals(NotificationManager.INTERRUPTION_FILTER_NONE, manager.currentInterruptionFilter)

        val prefs = context.getSharedPreferences("prayer_focus", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("session_active", true)
            .putInt("previous_filter", NotificationManager.INTERRUPTION_FILTER_ALARMS).commit()
        manager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
        shadowOf(manager).setNotificationPolicyAccessGranted(false)
        PrayerFocusController.recoverStaleSession(context)
        assertTrue(prefs.getBoolean("session_active", false))
        shadowOf(manager).setNotificationPolicyAccessGranted(true)
        PrayerFocusController.recoverStaleSession(context)
        assertEquals(NotificationManager.INTERRUPTION_FILTER_ALARMS, manager.currentInterruptionFilter)
        assertFalse(prefs.getBoolean("session_active", true))
    }
}
