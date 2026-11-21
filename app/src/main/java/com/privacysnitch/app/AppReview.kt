package com.privacysnitch.app

import android.Manifest.permission
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.StringRes

internal data class AppReview(val app: AnalyzableApp, val access: List<SensitiveAccess>?) {
    val hasSensitiveGrant = access.orEmpty().any { it.grantedLabel != null }
    val hasUnknownPermissions = access == null || access.any { it.hasUnknownState }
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
        permission.ACCESS_FINE_LOCATION, permission.ACCESS_BACKGROUND_LOCATION
    ),
    CONTACTS(PermissionCategory.CONTACTS, R.string.review_contacts, permission.READ_CONTACTS, permission.WRITE_CONTACTS),
    MEDIA(
        PermissionCategory.MEDIA, R.string.review_media, permission.READ_MEDIA_IMAGES, permission.READ_MEDIA_VIDEO,
        permission.READ_MEDIA_VISUAL_USER_SELECTED, permission.READ_EXTERNAL_STORAGE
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
        val access = try {
            val info = getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS)
            summarizeSensitiveAccess(info.permissionGrants(), info.applicationInfo?.targetSdkVersion)
        } catch (_: PackageManager.NameNotFoundException) {
            null
        } catch (_: SecurityException) {
            null
        }
        onProgress(index + 1, apps.size)
        AppReview(app, access)
    }
}

private fun summarizeSensitiveAccess(
    grants: List<PermissionGrant>,
    targetSdk: Int?
): List<SensitiveAccess> {
    val byName = grants.associateBy { it.name }
    return SensitiveGroup.entries.mapNotNull { group ->
        val requested = group.permissions.mapNotNull { name ->
            // Android 13+ uses media-specific permissions for apps targeting API 33+.
            if (name == permission.READ_EXTERNAL_STORAGE && Build.VERSION.SDK_INT >= 33 &&
                targetSdk != null && targetSdk >= 33
            ) null else byName[name]
        }
        if (requested.isEmpty()) return@mapNotNull null

        val allowed = requested.filter { it.granted == true }.map { it.name }.toSet()
        val grantedLabel = when {
            allowed.isEmpty() -> null
            group == SensitiveGroup.LOCATION -> when {
                permission.ACCESS_FINE_LOCATION in allowed -> group.label
                permission.ACCESS_COARSE_LOCATION in allowed -> R.string.review_approximate_location
                else -> R.string.review_background_location
            }
            group == SensitiveGroup.MEDIA -> mediaAccessLabel(allowed, byName)
            else -> group.label
        }
        SensitiveAccess(group.category, grantedLabel, requested.any { it.granted == null })
    }
}

@StringRes
private fun mediaAccessLabel(
    allowed: Set<String>,
    byName: Map<String, PermissionGrant>
): Int {
    val images = permission.READ_MEDIA_IMAGES in allowed
    val videos = permission.READ_MEDIA_VIDEO in allowed
    val selected = permission.READ_MEDIA_VISUAL_USER_SELECTED in allowed
    return when {
        permission.READ_EXTERNAL_STORAGE in allowed -> R.string.review_media
        selected && !images && !videos -> R.string.review_selected_media
        // Compatibility mode can report a media grant while limiting access to the selection.
        selected && byName[permission.READ_MEDIA_VISUAL_USER_SELECTED]?.implicit == true ->
            R.string.review_media_scope_unclear
        images && videos -> R.string.review_media
        images && selected -> R.string.review_photos_and_selection
        videos && selected -> R.string.review_videos_and_selection
        images -> R.string.review_photos
        videos -> R.string.review_videos
        else -> R.string.review_selected_media
    }
}
