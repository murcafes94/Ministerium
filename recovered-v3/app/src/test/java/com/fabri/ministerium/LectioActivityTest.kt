package com.fabri.ministerium

import android.app.NotificationManager
import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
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
class LectioActivityTest {
    private val context get() = RuntimeEnvironment.getApplication()

    @Test fun openingFromBibleSavesEditsAndAdvancesPastEmptyFields() {
        val intent = LectioActivity.free(context, "Jn 1", "Biblia local", "bible:John:1", "Pasaje de prueba")
        val controller = Robolectric.buildActivity(LectioActivity::class.java, intent).setup()
        val activity = controller.get()
        val root = activity.findViewById<View>(android.R.id.content)
        views(root).filterIsInstance<Button>().first { it.text == "Siguiente" }.performClick()
        views(root).filterIsInstance<EditText>().single().setText("Nota de Lectio")
        views(root).filterIsInstance<Button>().first { it.text == "Siguiente" }.performClick()
        controller.pause().stop().destroy()
        val journal = LectioJournal(context)
        try {
            val record = journal.find("Nota").single()
            assertEquals(2, record.stage)
            assertEquals("", record.steps[0])
            assertEquals("Nota de Lectio", record.steps[1])
            assertEquals("Pasaje de prueba", record.passage)
            assertEquals("bible:John:1", record.anchor)
        } finally { journal.close() }
    }

    @Test fun focusRequiresGrantAndRestoresThePreviousFilter() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val shadow = shadowOf(manager)
        shadow.setNotificationPolicyAccessGranted(false)
        assertFalse(PrayerFocusController.enterExplicit(context))
        shadow.setNotificationPolicyAccessGranted(true)
        manager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS)
        try {
            assertTrue(PrayerFocusController.enterExplicit(context))
            assertEquals(NotificationManager.INTERRUPTION_FILTER_PRIORITY, manager.currentInterruptionFilter)
        } finally {
            PrayerFocusController.exit(context)
        }
        assertEquals(NotificationManager.INTERRUPTION_FILTER_ALARMS, manager.currentInterruptionFilter)
    }

    private fun views(root: View): Sequence<View> = sequence {
        yield(root)
        if (root is ViewGroup) for (index in 0 until root.childCount) yieldAll(views(root.getChildAt(index)))
    }
}
