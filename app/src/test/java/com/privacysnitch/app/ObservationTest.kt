package com.privacysnitch.app

import android.app.usage.UsageEvents.Event
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ObservationTest {
    private fun shown(app: String, screen: String = "Main") = ScreenEvent(Event.ACTIVITY_RESUMED, app, screen)
    private fun hidden(app: String, screen: String = "Main") = ScreenEvent(Event.ACTIVITY_PAUSED, app, screen)

    @Test
    fun screenAppFollowsSwitchesAndAdmitsWhatIsNotKnown() {
        assertEquals(ScreenApp.Unknown, screenAppAfter(emptyList()))
        assertEquals(ScreenApp.One("game"), screenAppAfter(listOf(shown("home"), hidden("home"), shown("game"))))
        assertEquals(
            ScreenApp.One("game"),
            screenAppAfter(listOf(shown("game"), hidden("game"), shown("game", "Second")))
        )
        assertEquals(ScreenApp.None, screenAppAfter(listOf(shown("game"), hidden("game"))))
        val both = listOf(shown("game"), shown("chat"))
        assertEquals(ScreenApp.Several, screenAppAfter(both, severalAtOnce = true))
        assertEquals(ScreenApp.One("chat"), screenAppAfter(both, severalAtOnce = false))
        // The stop of an older copy of the same activity arrives after the new copy is shown.
        val stopped = ScreenEvent(Event.ACTIVITY_STOPPED, "game", shown("game").className)
        assertEquals(
            ScreenApp.One("game"), screenAppAfter(listOf(shown("game"), hidden("game"), shown("game"), stopped))
        )
        // A stop without a written pause still means that the activity is gone.
        assertEquals(ScreenApp.None, screenAppAfter(listOf(shown("game"), stopped)))
        // A restart ends everything even when no pause was written.
        assertEquals(ScreenApp.None, screenAppAfter(listOf(shown("game"), ScreenEvent(Event.DEVICE_STARTUP, "android", null))))
    }

    @Test
    fun otherEventsAloneDoNotMeanAnEmptyScreen() {
        // An app opened before the period that was read leaves only events such as shown notifications.
        val other = ScreenEvent(Event.CONFIGURATION_CHANGE, "android", null)
        assertEquals(ScreenApp.Unknown, screenAppAfter(listOf(other)))
        assertEquals(ScreenApp.One("game"), screenAppAfter(listOf(other, shown("game"), other)))
    }

    private fun note(sensor: ObservedSensor, type: AppType, permission: Boolean? = true) =
        observationNote(sensor, ScreenAppFacts(permission, type))

    @Test
    fun frontCameraInAGameIsWorthALookButBackCameraIsNot() {
        assertEquals(ObservationNote.WORTH_A_LOOK, note(ObservedSensor.FRONT_CAMERA, AppType.GAME))
        assertEquals(ObservationNote.POSSIBLE, note(ObservedSensor.BACK_CAMERA, AppType.GAME))
        assertEquals(ObservationNote.POSSIBLE, note(ObservedSensor.CAMERA, AppType.GAME))
        assertEquals(ObservationNote.EXPECTED, note(ObservedSensor.FRONT_CAMERA, AppType.SOCIAL))
        assertEquals(ObservationNote.EXPECTED, note(ObservedSensor.FRONT_CAMERA, AppType.CAMERA))
    }

    @Test
    fun appWithoutThePermissionOrATypeIsNeverSuspected() {
        for (sensor in ObservedSensor.entries) {
            assertEquals(ObservationNote.APP_WITHOUT_PERMISSION, note(sensor, AppType.GAME, permission = false))
            assertEquals(ObservationNote.NO_CONTEXT, note(sensor, AppType.UNKNOWN, permission = null))
        }
    }

    @Test
    fun cameraUnavailableFromTheStartIsNotReportedAsAnOpening() {
        val sessions = CameraSessions()
        assertFalse(sessions.onUnavailable("0"))
        assertFalse(sessions.onAvailable("0"))
        assertTrue(sessions.onUnavailable("0"))
    }

    @Test
    fun sessionEndsWhenTheLastCameraIsFreeAndMixedLensesStayUnspecified() {
        val sessions = CameraSessions()
        sessions.onAvailable("0")
        sessions.onAvailable("1")
        assertTrue(sessions.onUnavailable("1"))
        assertTrue(sessions.onUnavailable("0"))
        assertEquals(setOf("0", "1"), sessions.openedIds)
        assertFalse(sessions.onAvailable("0"))
        assertTrue(sessions.onAvailable("1"))
        // A quick switch to the other lens starts a new session and leaves the first one as it was.
        assertTrue(sessions.onUnavailable("1"))
        val first = sessions.openedIds
        assertTrue(sessions.onAvailable("1"))
        assertTrue(sessions.onUnavailable("0"))
        assertEquals(setOf("1"), first)
        assertEquals(setOf("0"), sessions.openedIds)
        assertEquals(ObservedSensor.FRONT_CAMERA, sensorFor(listOf(Lens.FRONT, Lens.FRONT)))
        assertEquals(ObservedSensor.CAMERA, sensorFor(listOf(Lens.FRONT, Lens.BACK)))
    }
}
