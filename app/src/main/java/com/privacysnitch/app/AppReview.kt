package com.privacysnitch.app

import android.Manifest.permission
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.StringRes
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive

internal data class AppReview(
    val app: AnalyzableApp,
    val access: List<SensitiveAccess>?,
    val type: AppType = AppType.UNKNOWN
) {
    val hasUnknownPermissions = access == null || access.any { it.hasUnknownState }
    /** Granted access that the type of the app does not explain by itself. */
    val unclearAccess = access.orEmpty().filter {
        it.grantedLabel != null && accessContext(type, it.category)?.expectation == Expectation.UNCLEAR
    }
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
    ACCOUNTS(PermissionCategory.ACCOUNTS, R.string.review_accounts, permission.GET_ACCOUNTS),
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
        PermissionNames.BODY_SENSORS_BACKGROUND, PermissionNames.ACTIVITY_RECOGNITION
    ),
    /** Matched by [isHealthPermission], because the set of permissions keeps growing. */
    HEALTH(PermissionCategory.HEALTH, R.string.review_health),
    USAGE(PermissionCategory.USAGE, R.string.review_usage, permission.PACKAGE_USAGE_STATS),
    BLUETOOTH(
        PermissionCategory.BLUETOOTH, R.string.review_bluetooth,
        PermissionNames.BLUETOOTH_SCAN, PermissionNames.BLUETOOTH_CONNECT, PermissionNames.BLUETOOTH_ADVERTISE,
        PermissionNames.UWB_RANGING, PermissionNames.NEARBY_WIFI_DEVICES, PermissionNames.RANGING,
        PermissionNames.ACCESS_LOCAL_NETWORK
    ),
    MEDIA(
        PermissionCategory.MEDIA, R.string.review_media, PermissionNames.READ_MEDIA_IMAGES, PermissionNames.READ_MEDIA_VIDEO,
        PermissionNames.READ_MEDIA_VISUAL_USER_SELECTED, permission.READ_EXTERNAL_STORAGE,
        PermissionNames.MANAGE_EXTERNAL_STORAGE
    ),
    AUDIO_FILES(PermissionCategory.AUDIO_FILES, R.string.review_audio_files, PermissionNames.READ_MEDIA_AUDIO)
}

private const val PARALLEL_READS = 3

/**
 * Reads permissions of a few apps side by side. Labels are read one after another next to them, because
 * reading them from several threads took longer. [onProgress] comes from several threads and out of order.
 */
internal suspend fun Context.findAppReviews(
    onProgress: (Int, Int) -> Unit
): List<AppReview> = coroutineScope {
    val context = this@findAppReviews
    val apps = packageManager.launcherApplications(packageName)
    val reader = GrantReader(context)
    val services = readEnabledServices()
    val types = AppTypeReader(context)
    onProgress(0, apps.size)
    val done = AtomicInteger()
    val readers = Dispatchers.IO.limitedParallelism(PARALLEL_READS)
    val labels = async(Dispatchers.IO) {
        apps.map { application ->
            ensureActive()
            application.appLabel(packageManager)
        }
    }
    val reviews = apps.map { application ->
        async(readers) {
            val app = AnalyzableApp(application.packageName, label = application.packageName)
            val review = try {
                packageManager.readAppReview(app, reader, services, types)
            } catch (_: PackageManager.NameNotFoundException) {
                AppReview(app, null)
            } catch (_: RuntimeException) {
                // One unreadable app must not end the whole scan.
                AppReview(app, null)
            }
            onProgress(done.incrementAndGet(), apps.size)
            review
        }
    }
    val names = labels.await()
    reviews.awaitAll().mapIndexed { index, review -> review.copy(app = review.app.copy(label = names[index])) }
}

@Suppress("DEPRECATION") // Keep the overload that also supports Android 8–12.
private fun PackageManager.readAppReview(
    app: AnalyzableApp, reader: GrantReader, services: EnabledServices, types: AppTypeReader
): AppReview {
    val info = getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS)
    return buildAppReview(
        app.copy(iconRevision = info.lastUpdateTime), reader.read(info),
        Build.VERSION.SDK_INT, info.applicationInfo?.targetSdkVersion, services.accessFor(app.packageName),
        info.applicationInfo?.let(types::typeOf) ?: AppType.UNKNOWN
    )
}

private val bluetoothPermissions =
    setOf(PermissionNames.BLUETOOTH_SCAN, PermissionNames.BLUETOOTH_CONNECT, PermissionNames.BLUETOOTH_ADVERTISE)

/** Permissions that decide the wording of [SensitiveAccess.grantedLabel] in their category. */
internal fun shapesSensitiveAccess(name: String): Boolean =
    isHealthPermission(name) || SensitiveGroup.entries.any { name in it.permissions }

internal fun buildAppReview(
    app: AnalyzableApp,
    grants: List<PermissionGrant>,
    sdk: Int,
    targetSdk: Int?,
    services: List<SensitiveAccess> = emptyList(),
    type: AppType = AppType.UNKNOWN
): AppReview = AppReview(app, services + summarizeSensitiveAccess(grants, sdk, targetSdk), type)

internal fun summarizeSensitiveAccess(
    grants: List<PermissionGrant>,
    sdk: Int,
    targetSdk: Int?
): List<SensitiveAccess> {
    val byName = grants.associateBy { it.name }
    return SensitiveGroup.entries.mapNotNull { group ->
        if (group == SensitiveGroup.BLUETOOTH && sdk < 31) return@mapNotNull null
        val names = if (group == SensitiveGroup.HEALTH) byName.keys.filter(::isHealthPermission) else group.permissions.asList()
        val requested = names.mapNotNull { name ->
            // Android 13+ uses media-specific permissions for apps targeting API 33+.
            val supported = when (name) {
                PermissionNames.ACCESS_BACKGROUND_LOCATION, PermissionNames.ACTIVITY_RECOGNITION -> sdk >= 29
                PermissionNames.BODY_SENSORS_BACKGROUND -> sdk >= 33
                PermissionNames.READ_MEDIA_IMAGES, PermissionNames.READ_MEDIA_VIDEO,
                PermissionNames.READ_MEDIA_AUDIO, PermissionNames.NEARBY_WIFI_DEVICES -> sdk >= 33
                PermissionNames.MANAGE_EXTERNAL_STORAGE -> sdk >= 30
                PermissionNames.RANGING -> sdk >= 36
                PermissionNames.ACCESS_LOCAL_NETWORK -> sdk >= 37
                PermissionNames.READ_MEDIA_VISUAL_USER_SELECTED -> sdk >= 34
                permission.READ_EXTERNAL_STORAGE -> sdk < 33 || targetSdk == null || targetSdk < 33
                else -> true
            }
            if (supported) byName[name] else null
        }
        if (requested.isEmpty()) return@mapNotNull null

        val allowed = requested.filter { it.granted == true }.map { it.name }.toSet()
        val unknown = requested.filter { it.granted == null }.map { it.name }.toSet()
        val background = PermissionNames.ACCESS_BACKGROUND_LOCATION in allowed
        val grantedLabel = when {
            allowed.isEmpty() -> null
            group == SensitiveGroup.LOCATION -> when {
                permission.ACCESS_FINE_LOCATION in allowed ->
                    if (background) R.string.review_precise_location_background else R.string.review_precise_location
                permission.ACCESS_COARSE_LOCATION in allowed && permission.ACCESS_FINE_LOCATION in unknown ->
                    R.string.review_location_scope_unknown
                permission.ACCESS_COARSE_LOCATION in allowed ->
                    if (background) R.string.review_approximate_location_background else R.string.review_approximate_location
                else -> R.string.review_background_location
            }
            group == SensitiveGroup.BLUETOOTH && allowed.none { it in bluetoothPermissions } -> R.string.review_nearby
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
        PermissionNames.MANAGE_EXTERNAL_STORAGE in allowed -> R.string.review_all_files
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
