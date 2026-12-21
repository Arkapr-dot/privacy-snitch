package com.privacysnitch.app

import android.Manifest.permission
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.StringRes
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal data class AppReview(
    val app: AnalyzableApp,
    val access: List<SensitiveAccess>?,
    val hasUnknownPermissions: Boolean = access == null || access.any { it.hasUnknownState }
) {
    val hasSensitiveGrant = access.orEmpty().any { it.grantedLabel != null }
}

internal data class SensitiveAccess(
    val category: PermissionCategory,
    @get:StringRes val grantedLabel: Int?,
    val hasUnknownState: Boolean
)

private enum class SensitiveGroup(
    val category: PermissionCategory,
    @get:StringRes val label: Int,
    vararg val permissions: String
) {
    MICROPHONE(PermissionCategory.MICROPHONE, R.string.review_microphone, permission.RECORD_AUDIO),
    CAMERA(PermissionCategory.CAMERA, R.string.review_camera, permission.CAMERA),
    LOCATION(
        PermissionCategory.LOCATION, R.string.review_location, permission.ACCESS_COARSE_LOCATION,
        permission.ACCESS_FINE_LOCATION, PermissionNames.ACCESS_BACKGROUND_LOCATION
    ),
    CONTACTS(PermissionCategory.CONTACTS, R.string.review_contacts, permission.READ_CONTACTS, permission.WRITE_CONTACTS),
    SMS(
        PermissionCategory.SMS, R.string.review_sms, permission.READ_SMS, permission.RECEIVE_SMS,
        permission.RECEIVE_MMS, permission.RECEIVE_WAP_PUSH, permission.SEND_SMS
    ),
    @Suppress("DEPRECATION") // Still grants access on Android 8 and 9, and apps still request it.
    CALL_LOG(
        PermissionCategory.CALL_LOG, R.string.review_call_log, permission.READ_CALL_LOG,
        permission.WRITE_CALL_LOG, permission.PROCESS_OUTGOING_CALLS
    ),
    PHONE(
        PermissionCategory.PHONE, R.string.review_phone, permission.READ_PHONE_STATE,
        permission.READ_PHONE_NUMBERS, permission.CALL_PHONE, permission.ANSWER_PHONE_CALLS
    ),
    CALENDAR(PermissionCategory.CALENDAR, R.string.review_calendar, permission.READ_CALENDAR, permission.WRITE_CALENDAR),
    BODY(
        PermissionCategory.BODY, R.string.review_body, permission.BODY_SENSORS,
        PermissionNames.BODY_SENSORS_BACKGROUND, PermissionNames.ACTIVITY_RECOGNITION,
        PermissionNames.HEALTH_HEART_RATE, PermissionNames.HEALTH_OXYGEN_SATURATION, PermissionNames.HEALTH_SKIN_TEMPERATURE
    ),
    BLUETOOTH(
        PermissionCategory.BLUETOOTH, R.string.review_bluetooth,
        PermissionNames.BLUETOOTH_SCAN, PermissionNames.BLUETOOTH_CONNECT, PermissionNames.BLUETOOTH_ADVERTISE
    ),
    MEDIA(
        PermissionCategory.MEDIA, R.string.review_media, PermissionNames.READ_MEDIA_IMAGES, PermissionNames.READ_MEDIA_VIDEO,
        PermissionNames.READ_MEDIA_VISUAL_USER_SELECTED, permission.READ_EXTERNAL_STORAGE
    )
}

@Suppress("DEPRECATION") // Keep the overload that also supports Android 8–12.
internal suspend fun PackageManager.findAppReviews(
    ownPackageName: String,
    onProgress: suspend (Int, Int) -> Unit
): List<AppReview> {
    val apps = findAnalyzableApps(ownPackageName)
    onProgress(0, apps.size)
    return apps.mapIndexed { index, app ->
        currentCoroutineContext().ensureActive()
        val review = try {
            readAppReview(app)
        } catch (_: PackageManager.NameNotFoundException) {
            AppReview(app, null)
        } catch (_: SecurityException) {
            AppReview(app, null)
        }
        onProgress(index + 1, apps.size)
        review
    }
}

@Suppress("DEPRECATION")
private fun PackageManager.readAppReview(app: AnalyzableApp): AppReview {
    val info = getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS)
    return buildAppReview(
        app.copy(iconRevision = info.lastUpdateTime), info.permissionGrants(),
        Build.VERSION.SDK_INT, info.applicationInfo?.targetSdkVersion
    )
}

internal fun buildAppReview(
    app: AnalyzableApp,
    grants: List<PermissionGrant>,
    sdk: Int,
    targetSdk: Int?
): AppReview = AppReview(
    app, summarizeSensitiveAccess(grants, sdk, targetSdk), grants.any { it.granted == null }
)

internal fun summarizeSensitiveAccess(
    grants: List<PermissionGrant>,
    sdk: Int,
    targetSdk: Int?
): List<SensitiveAccess> {
    val byName = grants.associateBy { it.name }
    return SensitiveGroup.entries.mapNotNull { group ->
        if (group == SensitiveGroup.BLUETOOTH && sdk < 31) return@mapNotNull null
        val requested = group.permissions.mapNotNull { name ->
            // Android 13+ uses media-specific permissions for apps targeting API 33+.
            val supported = when (name) {
                PermissionNames.ACCESS_BACKGROUND_LOCATION, PermissionNames.ACTIVITY_RECOGNITION -> sdk >= 29
                PermissionNames.BODY_SENSORS_BACKGROUND -> sdk >= 33
                PermissionNames.HEALTH_HEART_RATE, PermissionNames.HEALTH_OXYGEN_SATURATION,
                PermissionNames.HEALTH_SKIN_TEMPERATURE -> sdk >= 36
                PermissionNames.READ_MEDIA_IMAGES, PermissionNames.READ_MEDIA_VIDEO -> sdk >= 33
                PermissionNames.READ_MEDIA_VISUAL_USER_SELECTED -> sdk >= 34
                permission.READ_EXTERNAL_STORAGE -> sdk < 33 || targetSdk == null || targetSdk < 33
                else -> true
            }
            if (supported) byName[name] else null
        }
        if (requested.isEmpty()) return@mapNotNull null

        val allowed = requested.filter { it.granted == true }.map { it.name }.toSet()
        val unknown = requested.filter { it.granted == null }.map { it.name }.toSet()
        val grantedLabel = when {
            allowed.isEmpty() -> null
            group == SensitiveGroup.LOCATION -> when {
                permission.ACCESS_FINE_LOCATION in allowed -> R.string.review_precise_location
                permission.ACCESS_COARSE_LOCATION in allowed && permission.ACCESS_FINE_LOCATION in unknown ->
                    R.string.review_location_scope_unknown
                permission.ACCESS_COARSE_LOCATION in allowed -> R.string.review_approximate_location
                else -> R.string.review_background_location
            }
            group == SensitiveGroup.MEDIA -> mediaAccessLabel(allowed, unknown, sdk, byName)
            else -> group.label
        }
        SensitiveAccess(group.category, grantedLabel, unknown.isNotEmpty())
    }
}

@StringRes
private fun mediaAccessLabel(
    allowed: Set<String>,
    unknown: Set<String>,
    sdk: Int,
    requested: Map<String, PermissionGrant>
): Int {
    val selectionGrant = requested[PermissionNames.READ_MEDIA_VISUAL_USER_SELECTED]
    val images = PermissionNames.READ_MEDIA_IMAGES in allowed
    val videos = PermissionNames.READ_MEDIA_VIDEO in allowed
    val selected = PermissionNames.READ_MEDIA_VISUAL_USER_SELECTED in allowed
    return when {
        permission.READ_EXTERNAL_STORAGE in allowed -> R.string.review_legacy_storage
        // A foreign package's grant flags cannot distinguish a full grant from Android 14's
        // temporary compatibility grant. Keep the confirmed grant separate from its scope.
        unknown.isNotEmpty() || (sdk >= 34 && (images || videos) && selectionGrant?.implicit != false) ->
            R.string.review_media_scope_unclear
        selected && !images && !videos -> R.string.review_selected_media
        images && videos -> R.string.review_media
        images && selected && PermissionNames.READ_MEDIA_VIDEO in requested -> R.string.review_photos_and_selection
        videos && selected && PermissionNames.READ_MEDIA_IMAGES in requested -> R.string.review_videos_and_selection
        images -> R.string.review_photos
        videos -> R.string.review_videos
        else -> R.string.review_selected_media
    }
}
