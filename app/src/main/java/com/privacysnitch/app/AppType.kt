package com.privacysnitch.app

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.provider.MediaStore
import android.provider.Telephony
import android.telecom.TelecomManager
import androidx.annotation.StringRes
import androidx.core.net.toUri

/** What an app is for, as far as Android says. UNKNOWN leads to no opinion at all. */
internal enum class AppType(@get:StringRes val title: Int?) {
    GAME(R.string.type_game),
    SOCIAL(R.string.type_social),
    MESSAGES(R.string.type_messages),
    DIALER(R.string.type_dialer),
    BROWSER(R.string.type_browser),
    CAMERA(R.string.type_camera),
    IMAGE(R.string.type_image),
    VIDEO(R.string.type_video),
    AUDIO(R.string.type_audio),
    MAPS(R.string.type_maps),
    NEWS(R.string.type_news),
    PRODUCTIVITY(R.string.type_productivity),
    UNKNOWN(null)
}

/** Reads app types. Keep one instance per scan, it asks Android for each role only once. */
internal class AppTypeReader(private val context: Context) {
    private val packages = context.packageManager
    private val browsers by lazy {
        handlers(Intent(Intent.ACTION_VIEW, "https://example.com".toUri()).addCategory(Intent.CATEGORY_BROWSABLE))
    }
    private val cameras by lazy { handlers(Intent(MediaStore.ACTION_IMAGE_CAPTURE)) }
    private val messages by lazy { Telephony.Sms.getDefaultSmsPackage(context) }
    private val dialer by lazy { context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage }

    fun typeOf(application: ApplicationInfo): AppType = appType(
        application.category,
        isMessages = application.packageName == messages,
        isDialer = application.packageName == dialer,
        opensAnyWeb = opensAnyWeb(application.packageName),
        takesPhotos = application.packageName in cameras
    )

    fun typeOf(packageName: String): AppType = try {
        typeOf(packages.getApplicationInfo(packageName, 0))
    } catch (_: PackageManager.NameNotFoundException) {
        // Android may hide the app from Privacy Snitch, so nothing can be said about it.
        AppType.UNKNOWN
    }

    /** True for browsers and other apps that offer to open a link to any site. */
    fun opensAnyWeb(packageName: String): Boolean = packageName in browsers

    private fun handlers(intent: Intent): Set<String> =
        packages.queryIntentActivities(intent, PackageManager.MATCH_ALL).map { it.activityInfo.packageName }.toSet()
}

/** The role an app has in this phone says more than the category from its publisher. */
internal fun appType(
    category: Int, isMessages: Boolean, isDialer: Boolean, opensAnyWeb: Boolean, takesPhotos: Boolean
): AppType = when {
    isMessages -> AppType.MESSAGES
    isDialer -> AppType.DIALER
    opensAnyWeb -> AppType.BROWSER
    takesPhotos -> AppType.CAMERA
    else -> when (category) {
        ApplicationInfo.CATEGORY_GAME -> AppType.GAME
        ApplicationInfo.CATEGORY_SOCIAL -> AppType.SOCIAL
        ApplicationInfo.CATEGORY_IMAGE -> AppType.IMAGE
        ApplicationInfo.CATEGORY_VIDEO -> AppType.VIDEO
        ApplicationInfo.CATEGORY_AUDIO -> AppType.AUDIO
        ApplicationInfo.CATEGORY_MAPS -> AppType.MAPS
        ApplicationInfo.CATEGORY_NEWS -> AppType.NEWS
        ApplicationInfo.CATEGORY_PRODUCTIVITY -> AppType.PRODUCTIVITY
        else -> AppType.UNKNOWN
    }
}

internal enum class Expectation {
    /** The access belongs to what this type of app does. */
    EXPECTED,
    /** Some apps of this type have a known use for it. */
    POSSIBLE,
    /** The type alone does not explain it. That is a reason to look, not a finding. */
    UNCLEAR
}

internal data class AccessContext(val expectation: Expectation, @get:StringRes val reason: Int)

private class Expected(
    val expected: Set<PermissionCategory>,
    val possible: Map<PermissionCategory, Int>
)

/** Access to communication, habits or the body. Without a link to the app's type it is worth a look. */
private val personalAccess = setOf(
    PermissionCategory.CAMERA, PermissionCategory.MICROPHONE, PermissionCategory.LOCATION, PermissionCategory.CONTACTS,
    PermissionCategory.SMS, PermissionCategory.CALL_LOG, PermissionCategory.CALENDAR, PermissionCategory.BODY,
    PermissionCategory.HEALTH, PermissionCategory.USAGE, PermissionCategory.ACCESSIBILITY,
    PermissionCategory.NOTIFICATION_ACCESS
)

private val typeExpectations = mapOf(
    AppType.GAME to Expected(
        emptySet(),
        mapOf(
            PermissionCategory.LOCATION to R.string.context_game_location,
            PermissionCategory.CAMERA to R.string.context_game_camera,
            PermissionCategory.MICROPHONE to R.string.context_voice_chat,
            PermissionCategory.CONTACTS to R.string.context_find_friends,
            PermissionCategory.BODY to R.string.context_game_steps,
            PermissionCategory.HEALTH to R.string.context_game_steps
        )
    ),
    AppType.SOCIAL to Expected(
        setOf(
            PermissionCategory.CAMERA, PermissionCategory.MICROPHONE, PermissionCategory.CONTACTS, PermissionCategory.MEDIA
        ),
        mapOf(
            PermissionCategory.LOCATION to R.string.context_share_location,
            PermissionCategory.SMS to R.string.context_verify_number,
            PermissionCategory.CALL_LOG to R.string.context_verify_number,
            PermissionCategory.PHONE to R.string.context_verify_number,
            PermissionCategory.CALENDAR to R.string.context_events
        )
    ),
    AppType.MESSAGES to Expected(
        setOf(
            PermissionCategory.SMS, PermissionCategory.CONTACTS, PermissionCategory.PHONE, PermissionCategory.CAMERA,
            PermissionCategory.MICROPHONE, PermissionCategory.MEDIA
        ),
        mapOf(
            PermissionCategory.LOCATION to R.string.context_share_location,
            PermissionCategory.CALL_LOG to R.string.context_one_history,
            PermissionCategory.CALENDAR to R.string.context_events
        )
    ),
    AppType.DIALER to Expected(
        setOf(
            PermissionCategory.PHONE, PermissionCategory.CALL_LOG, PermissionCategory.CONTACTS, PermissionCategory.MICROPHONE
        ),
        mapOf(
            PermissionCategory.SMS to R.string.context_dialer_sms,
            PermissionCategory.CAMERA to R.string.context_video_call,
            PermissionCategory.LOCATION to R.string.context_nearby_places,
            PermissionCategory.CALENDAR to R.string.context_events
        )
    ),
    AppType.BROWSER to Expected(
        setOf(PermissionCategory.MEDIA),
        mapOf(
            PermissionCategory.CAMERA to R.string.context_web_request,
            PermissionCategory.MICROPHONE to R.string.context_web_request,
            PermissionCategory.LOCATION to R.string.context_web_request
        )
    ),
    AppType.CAMERA to Expected(
        setOf(PermissionCategory.CAMERA, PermissionCategory.MICROPHONE, PermissionCategory.MEDIA),
        mapOf(PermissionCategory.LOCATION to R.string.context_photo_place)
    ),
    AppType.IMAGE to Expected(
        setOf(PermissionCategory.CAMERA, PermissionCategory.MEDIA),
        mapOf(
            PermissionCategory.LOCATION to R.string.context_photo_place,
            PermissionCategory.MICROPHONE to R.string.context_video_sound,
            PermissionCategory.CONTACTS to R.string.context_share_with
        )
    ),
    AppType.VIDEO to Expected(
        setOf(PermissionCategory.MEDIA),
        mapOf(
            PermissionCategory.CAMERA to R.string.context_record_video,
            PermissionCategory.MICROPHONE to R.string.context_voice_search,
            PermissionCategory.CONTACTS to R.string.context_share_with,
            PermissionCategory.LOCATION to R.string.context_local_content
        )
    ),
    AppType.AUDIO to Expected(
        setOf(PermissionCategory.AUDIO_FILES),
        mapOf(
            PermissionCategory.MICROPHONE to R.string.context_voice_search,
            PermissionCategory.CAMERA to R.string.context_scan_code,
            PermissionCategory.LOCATION to R.string.context_local_content
        )
    ),
    AppType.MAPS to Expected(
        setOf(PermissionCategory.LOCATION),
        mapOf(
            PermissionCategory.CAMERA to R.string.context_maps_camera,
            PermissionCategory.MICROPHONE to R.string.context_voice_search,
            PermissionCategory.CONTACTS to R.string.context_addresses,
            PermissionCategory.CALENDAR to R.string.context_addresses,
            PermissionCategory.BODY to R.string.context_maps_movement
        )
    ),
    AppType.NEWS to Expected(
        emptySet(),
        mapOf(PermissionCategory.LOCATION to R.string.context_local_content)
    ),
    AppType.PRODUCTIVITY to Expected(
        setOf(PermissionCategory.CALENDAR, PermissionCategory.CONTACTS, PermissionCategory.MEDIA),
        mapOf(
            PermissionCategory.CAMERA to R.string.context_scan_documents,
            PermissionCategory.MICROPHONE to R.string.context_dictation,
            PermissionCategory.LOCATION to R.string.context_events,
            PermissionCategory.NOTIFICATION_ACCESS to R.string.context_tools,
            PermissionCategory.ACCESSIBILITY to R.string.context_tools,
            PermissionCategory.USAGE to R.string.context_tools
        )
    )
)

/** Null when there is no basis for an opinion: an unknown type, or access that says little by itself. */
internal fun accessContext(type: AppType, category: PermissionCategory): AccessContext? {
    val rules = typeExpectations[type] ?: return null
    val possible = rules.possible[category]
    return when {
        category in rules.expected -> AccessContext(Expectation.EXPECTED, R.string.context_expected)
        possible != null -> AccessContext(Expectation.POSSIBLE, possible)
        category in personalAccess -> AccessContext(Expectation.UNCLEAR, R.string.context_unclear)
        else -> null
    }
}

/**
 * The same expectations for a sensor in use. The front camera has its own rule: games and maps use
 * the back one for augmented reality and music apps for codes, so the front one needs another reason.
 */
internal fun sensorContext(type: AppType, sensor: ObservedSensor): AccessContext? {
    if (sensor == ObservedSensor.FRONT_CAMERA && type in setOf(AppType.GAME, AppType.MAPS, AppType.AUDIO)) {
        return AccessContext(Expectation.UNCLEAR, R.string.context_front_camera)
    }
    return accessContext(type, sensor.category)
}
