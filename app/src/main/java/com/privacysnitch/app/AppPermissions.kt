package com.privacysnitch.app

import android.graphics.Bitmap
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.graphics.drawable.toBitmap

internal data class AnalyzableApp(val packageName: String, val label: String, val iconRevision: Long = 0)

internal data class ReportedPermission(
    val name: String,
    val explanation: PermissionExplanation?,
    val systemLabel: String?,
    val systemDescription: String?,
    val granted: Boolean?,
    val implicit: Boolean
)

internal data class AppPermissionReport(
    val app: AnalyzableApp,
    val icon: Bitmap,
    val permissions: List<ReportedPermission>,
    val review: AppReview
)

@Suppress("DEPRECATION") // The int flag overload also supports Android 8–12.
internal fun PackageManager.findAnalyzableApps(ownPackageName: String): List<AnalyzableApp> {
    val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return queryIntentActivities(launcherIntent, 0)
        .map { it.activityInfo.applicationInfo }
        .filter { it.packageName != ownPackageName }
        .distinctBy { it.packageName }
        .map { AnalyzableApp(it.packageName, it.loadLabel(this).toString()) }
}

@Suppress("DEPRECATION") // The int flag overload also supports Android 8–12.
internal fun PackageManager.readAppPermissionReport(packageName: String): AppPermissionReport {
    val info = getPackageInfo(packageName, PackageManager.GET_PERMISSIONS)
    val label = info.applicationInfo?.loadLabel(this)?.toString() ?: packageName
    val icon = getApplicationIcon(packageName).toBitmap(width = 144, height = 144)
    val grants = info.permissionGrants()
    val permissions = grants.map { (name, granted, implicit) ->
        val explanation = explainPermission(name)
        val permissionInfo = if (explanation == null) findPermissionInfo(name) else null
        ReportedPermission(
            name = name,
            explanation = explanation,
            systemLabel = permissionInfo?.loadLabel(this)?.toString()?.takeIf { it.isNotBlank() && it != name },
            systemDescription = permissionInfo?.loadDescription(this)?.toString()?.takeIf { it.isNotBlank() },
            granted = granted,
            implicit = implicit
        )
    }.sortedBy { it.name }
    val app = AnalyzableApp(packageName, label, info.lastUpdateTime)
    return AppPermissionReport(
        app, icon, permissions, buildAppReview(app, grants, Build.VERSION.SDK_INT, info.applicationInfo?.targetSdkVersion)
    )
}

internal data class PermissionGrant(val name: String, val granted: Boolean?, val implicit: Boolean)

internal fun PackageInfo.permissionGrants(): List<PermissionGrant> =
    requestedPermissions.orEmpty().mapIndexed { index, name ->
        val flags = requestedPermissionsFlags?.getOrNull(index)
        PermissionGrant(
            name = name,
            granted = flags?.let { it and PackageInfo.REQUESTED_PERMISSION_GRANTED != 0 },
            implicit = Build.VERSION.SDK_INT >= 34 &&
                flags != null && flags and PackageInfo.REQUESTED_PERMISSION_IMPLICIT != 0
        )
    }

private fun PackageManager.findPermissionInfo(name: String) =
    try {
        getPermissionInfo(name, 0)
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }
