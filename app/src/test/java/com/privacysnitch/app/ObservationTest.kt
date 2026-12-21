package com.privacysnitch.app

import android.app.usage.UsageEvents.Event
import android.content.pm.ApplicationInfo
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

    private fun note(sensor: ObservedSensor, category: Int, permission: Boolean? = true, captures: Boolean = false) =
        observationNote(sensor, ScreenAppFacts(permission, category, captures))

    @Test
    fun frontCameraInAGameIsWorthALookButBackCameraIsNot() {
        val game = ApplicationInfo.CATEGORY_GAME
        assertEquals(ObservationNote.WORTH_A_LOOK, note(ObservedSensor.FRONT_CAMERA, game))
        assertEquals(ObservationNote.NO_CONTEXT, note(ObservedSensor.BACK_CAMERA, game))
        assertEquals(ObservationNote.NO_CONTEXT, note(ObservedSensor.CAMERA, game))
        assertEquals(ObservationNote.EXPECTED, note(ObservedSensor.FRONT_CAMERA, ApplicationInfo.CATEGORY_SOCIAL))
    }

    @Test
    fun appWithoutThePermissionOrACategoryIsNeverSuspected() {
        for (sensor in ObservedSensor.entries) {
            assertEquals(
                ObservationNote.APP_WITHOUT_PERMISSION, note(sensor, ApplicationInfo.CATEGORY_GAME, permission = false)
            )
            assertEquals(ObservationNote.NO_CONTEXT, note(sensor, ApplicationInfo.CATEGORY_UNDEFINED, permission = null))
        }
        assertEquals(
            ObservationNote.EXPECTED, note(ObservedSensor.FRONT_CAMERA, ApplicationInfo.CATEGORY_GAME, captures = true)
        )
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
        assertEquals(setOf("0", "1"), sessions.openIds)
        assertFalse(sessions.onAvailable("0"))
        assertTrue(sessions.onAvailable("1"))
        assertEquals(ObservedSensor.FRONT_CAMERA, sensorFor(listOf(Lens.FRONT, Lens.FRONT)))
        assertEquals(ObservedSensor.CAMERA, sensorFor(listOf(Lens.FRONT, Lens.BACK)))
    }
}
