package com.privacysnitch.app

import android.app.usage.UsageEvents
import android.content.pm.ApplicationInfo
import android.os.Build
import androidx.annotation.StringRes

internal enum class ObservedSensor(@get:StringRes val title: Int, val permission: String) {
    FRONT_CAMERA(R.string.observed_front_camera, android.Manifest.permission.CAMERA),
    BACK_CAMERA(R.string.observed_back_camera, android.Manifest.permission.CAMERA),
    CAMERA(R.string.observed_camera, android.Manifest.permission.CAMERA),
    MICROPHONE(R.string.observed_microphone, android.Manifest.permission.RECORD_AUDIO)
}

/**
 * Why the use of a sensor may or may not deserve attention. Android never tells other apps who
 * opened a sensor, so every note describes the app on screen, not the app that used the sensor.
 */
internal enum class ObservationNote(@get:StringRes val text: Int) {
    EXPECTED(R.string.note_expected),
    WORTH_A_LOOK(R.string.note_worth_a_look),
    NO_CONTEXT(R.string.note_no_context),
    APP_WITHOUT_PERMISSION(R.string.note_app_without_permission),
    NOTHING_ON_SCREEN(R.string.note_nothing_on_screen),
    SEVERAL_APPS(R.string.note_several_apps),
    SCREEN_UNKNOWN(R.string.note_screen_unknown)
}

internal data class Observation(
    val id: Long,
    val sensor: ObservedSensor,
    val startedAt: Long,
    val endedAt: Long?,
    val packageName: String?,
    val note: ObservationNote,
    /** Still running as far as the monitor knows. False with no end means the end was missed. */
    val open: Boolean = false
)

internal sealed interface ScreenApp {
    data object Unknown : ScreenApp
    data object None : ScreenApp
    data object Several : ScreenApp
    data class One(val packageName: String) : ScreenApp
}

internal data class ScreenEvent(val type: Int, val packageName: String, val className: String?)

/** Replays activity events in time order and returns what was left on screen. */
@Suppress("DEPRECATION") // The older names have the same values and exist since Android 5.
internal fun screenAppAfter(events: List<ScreenEvent>, severalAtOnce: Boolean = Build.VERSION.SDK_INT >= 29): ScreenApp {
    val resumed = linkedSetOf<Pair<String, String?>>()
    val awaitingStop = mutableMapOf<Pair<String, String?>, Int>()
    for (event in events) {
        val activity = event.packageName to event.className
        when (event.type) {
            UsageEvents.Event.MOVE_TO_FOREGROUND -> {
                // Before Android 10 only one activity could be active, even in split screen.
                if (!severalAtOnce) resumed.clear()
                resumed += activity
            }
            UsageEvents.Event.MOVE_TO_BACKGROUND -> {
                resumed -= activity
                awaitingStop[activity] = (awaitingStop[activity] ?: 0) + 1
            }
            // The stop of a paused activity may arrive late, when a newer copy of it is on screen.
            // A stop without a pause means that the pause was never written.
            ACTIVITY_STOPPED -> {
                val waiting = awaitingStop[activity] ?: 0
                if (waiting > 0) awaitingStop[activity] = waiting - 1 else resumed -= activity
            }
            DEVICE_SHUTDOWN, DEVICE_STARTUP -> resumed.clear()
        }
    }
    val packages = resumed.map { it.first }.distinct()
    return when (packages.size) {
        0 -> if (events.isEmpty()) ScreenApp.Unknown else ScreenApp.None
        1 -> ScreenApp.One(packages.single())
        else -> ScreenApp.Several
    }
}

private const val ACTIVITY_STOPPED = 23 // UsageEvents.Event.ACTIVITY_STOPPED, Android 10+
private const val DEVICE_SHUTDOWN = 26 // UsageEvents.Event.DEVICE_SHUTDOWN, Android 10+
private const val DEVICE_STARTUP = 27 // UsageEvents.Event.DEVICE_STARTUP, Android 10+

/** What is known about the single app on screen. */
internal data class ScreenAppFacts(val hasPermission: Boolean?, val category: Int, val capturesImages: Boolean)

/**
 * Expectations come only from what the app says about itself: its Play category and whether it
 * offers taking photos to other apps. Without such a hint there is no opinion.
 */
internal fun observationNote(sensor: ObservedSensor, facts: ScreenAppFacts): ObservationNote {
    if (facts.hasPermission == false) return ObservationNote.APP_WITHOUT_PERMISSION
    val camera = sensor != ObservedSensor.MICROPHONE
    if (camera && facts.capturesImages) return ObservationNote.EXPECTED
    return when (facts.category) {
        ApplicationInfo.CATEGORY_SOCIAL -> ObservationNote.EXPECTED
        ApplicationInfo.CATEGORY_IMAGE, ApplicationInfo.CATEGORY_VIDEO ->
            if (camera) ObservationNote.EXPECTED else ObservationNote.NO_CONTEXT
        ApplicationInfo.CATEGORY_AUDIO ->
            if (camera) ObservationNote.WORTH_A_LOOK else ObservationNote.EXPECTED
        // Games and maps use the back camera for augmented reality; the front one needs a reason.
        ApplicationInfo.CATEGORY_GAME, ApplicationInfo.CATEGORY_MAPS ->
            if (sensor == ObservedSensor.FRONT_CAMERA) ObservationNote.WORTH_A_LOOK else ObservationNote.NO_CONTEXT
        ApplicationInfo.CATEGORY_NEWS -> ObservationNote.WORTH_A_LOOK
        else -> ObservationNote.NO_CONTEXT
    }
}

/**
 * Turns availability callbacks into camera sessions. Opening one camera can make others
 * unavailable too, so callers collect a short burst before asking which lens it was.
 */
internal class CameraSessions {
    private val available = mutableSetOf<String>()
    private val inUse = mutableSetOf<String>()

    /** Returns true when the camera had been seen free, so the change is a real opening. */
    fun onUnavailable(id: String): Boolean {
        if (!available.remove(id)) return false
        inUse += id
        return true
    }

    /** Returns true when the last camera of a session became free. */
    fun onAvailable(id: String): Boolean {
        available += id
        return inUse.remove(id) && inUse.isEmpty()
    }

    val openIds: Set<String> get() = inUse.toSet()
}

internal enum class Lens { FRONT, BACK, OTHER }

internal fun sensorFor(lenses: Collection<Lens>): ObservedSensor = when (lenses.toSet()) {
    setOf(Lens.FRONT) -> ObservedSensor.FRONT_CAMERA
    setOf(Lens.BACK) -> ObservedSensor.BACK_CAMERA
    else -> ObservedSensor.CAMERA
}
