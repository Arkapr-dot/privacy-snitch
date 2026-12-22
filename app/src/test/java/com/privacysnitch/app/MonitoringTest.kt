package com.privacysnitch.app

import android.app.Application
import android.app.NotificationManager
import android.os.Looper
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import java.time.Duration
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** What the privacy policy promises about the monitoring of the camera and the microphone. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26, 35], qualifiers = "w400dp-h800dp")
class MonitoringTest {
    @get:Rule
    val compose = createComposeRule()

    private val context: Application get() = RuntimeEnvironment.getApplication()

    @Before
    @After
    fun forgetStore() {
        ObservationStore::class.java.getDeclaredField("instance").apply { isAccessible = true }.set(null, null)
    }

    @Test
    fun oldRecordsDisappearEvenWhenNothingNewIsRecorded() {
        val store = ObservationStore.get(context)
        store.enabled = true
        val service = Robolectric.buildService(ObservationService::class.java).create().startCommand(0, 1)
        waitUntil { store.runningSince != null }
        // Written directly, because storing a new record would delete the old one by itself.
        store.writableDatabase.execSQL(
            "INSERT INTO observation (sensor, started, note, open) VALUES ('CAMERA', ?, 'EXPECTED', 0)",
            arrayOf<Any>(System.currentTimeMillis() - OBSERVATION_RETENTION.toMillis() - 1)
        )
        assertEquals(1, rows(store))
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofHours(1))
        waitUntil { rows(store) == 0 }
        service.destroy()
    }

    @Test
    fun openingTheAppShowsTheNotificationOfRunningMonitoringAgain() {
        val store = ObservationStore.get(context)
        store.enabled = true
        store.runningSince = 1
        val activity = Robolectric.buildActivity(MainActivity::class.java).create().start().resume()
        val started = generateSequence { shadowOf(context).nextStartedService }.map { it.component?.className }.toList()
        assertTrue(started.toString(), ObservationService::class.java.name in started)
        activity.pause().stop().destroy()
    }

    @Test
    fun hiddenNotificationIsNoticed() {
        val manager = context.getSystemService(NotificationManager::class.java)
        assertTrue(ObservationService.notificationVisible(context))
        shadowOf(manager).setNotificationsEnabled(false)
        assertFalse(ObservationService.notificationVisible(context))
    }

    @Test
    fun runningWithoutAVisibleNotificationIsSaid() {
        val state = TimelineState(true, 1, true, emptyList(), notificationVisible = false)
        compose.setContent { TimelineContent(state, Modifier, {}, {}, {}, {}, {}, {}) }
        val note = context.getString(R.string.monitor_notification_hidden)
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(note))
        compose.onNodeWithText(note).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.monitor_notification_allow)).performClick()
        val intent = shadowOf(context).nextStartedActivity
        assertEquals("android.settings.APP_NOTIFICATION_SETTINGS", intent.action)
        assertEquals(context.packageName, intent.getStringExtra("android.provider.extra.APP_PACKAGE"))
    }

    private fun rows(store: ObservationStore): Int =
        store.readableDatabase.rawQuery("SELECT COUNT(*) FROM observation", null).use { it.moveToFirst(); it.getInt(0) }

    /** Database work runs on another thread and reports back through the main one. */
    private fun waitUntil(condition: () -> Boolean) {
        repeat(200) {
            shadowOf(Looper.getMainLooper()).idle()
            if (condition()) return
            Thread.sleep(20)
        }
        assertTrue("Did not happen in time", condition())
    }
}
