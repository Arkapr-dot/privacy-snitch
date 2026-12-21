package com.privacysnitch.app

import android.graphics.Bitmap
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.PermissionInfo
import android.os.Build
import androidx.core.graphics.drawable.toBitmap
import java.time.Instant

internal data class AnalyzableApp(val packageName: String, val label: String, val iconRevision: Long = 0)

internal data class ReportedPermission(
    val name: String,
    val explanation: PermissionExplanation?,
    val systemLabel: String?,
    val systemDescription: String?,
    val granted: Boolean?,
    val implicit: Boolean,
    val grantMethod: PermissionGrantMethod,
    val definedBy: String?,
    val specialAccess: Boolean = false
)

internal data class AppPermissionReport(
    val app: AnalyzableApp,
    val icon: Bitmap,
    val permissions: List<ReportedPermission>,
    val review: AppReview,
    val uid: Int? = null,
    val readAt: Instant = Instant.now()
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
    val permissions = grants.distinctBy { it.name }.map { (name, granted, implicit) ->
        val explanation = explainPermission(name)
        val permissionInfo = findPermissionInfo(name)
        val specialAccess = permissionInfo.isSpecialAccess()
        ReportedPermission(
            name = name,
            explanation = explanation,
            systemLabel = permissionInfo?.takeIf { explanation == null }?.loadLabel(this)?.toString()?.takeIf { it.isNotBlank() && it != name },
            systemDescription = permissionInfo?.takeIf { explanation == null }?.loadDescription(this)?.toString()?.takeIf { it.isNotBlank() },
            granted = reportedGrant(granted, specialAccess),
            implicit = implicit,
            grantMethod = permissionInfo.grantMethod(),
            definedBy = permissionInfo?.packageName,
            specialAccess = specialAccess
        )
    }.sortedBy { it.name }
    val app = AnalyzableApp(packageName, label, info.lastUpdateTime)
    return AppPermissionReport(
        app, icon, permissions,
        buildAppReview(app, grants, Build.VERSION.SDK_INT, info.applicationInfo?.targetSdkVersion),
        info.applicationInfo?.uid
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
    } catch (_: SecurityException) {
        null
    }

// Settings switches such as "display over other apps" live in app ops. The package grant flag
// can stay off while the switch is on, so a missing grant is not evidence of denied access.
internal fun reportedGrant(granted: Boolean?, specialAccess: Boolean): Boolean? =
    if (specialAccess && granted == false) null else granted

@Suppress("DEPRECATION") // Android 8.0 and 8.1 expose the combined value.
private fun PermissionInfo?.isSpecialAccess(): Boolean {
    if (this == null) return false
    val flags = if (Build.VERSION.SDK_INT >= 28) protectionFlags else protectionLevel
    return flags and PermissionInfo.PROTECTION_FLAG_APPOP != 0
}

internal enum class PermissionGrantMethod(val title: Int) {
    USER(R.string.grant_user),
    TECHNICAL(R.string.grant_technical),
    SPECIAL(R.string.grant_special),
    UNKNOWN(R.string.grant_unknown)
}

@Suppress("DEPRECATION") // Android 8.0 and 8.1 expose the combined value.
private fun PermissionInfo?.grantMethod(): PermissionGrantMethod {
    if (this == null) return PermissionGrantMethod.UNKNOWN
    val base = if (Build.VERSION.SDK_INT >= 28) protection else protectionLevel and PermissionInfo.PROTECTION_MASK_BASE
    val flags = if (Build.VERSION.SDK_INT >= 28) protectionFlags else protectionLevel and PermissionInfo.PROTECTION_MASK_FLAGS
    return when (base) {
        PermissionInfo.PROTECTION_DANGEROUS -> PermissionGrantMethod.USER
        PermissionInfo.PROTECTION_NORMAL -> if (flags == 0) PermissionGrantMethod.TECHNICAL else PermissionGrantMethod.SPECIAL
        PermissionInfo.PROTECTION_SIGNATURE,
        PermissionInfo.PROTECTION_SIGNATURE_OR_SYSTEM,
        PermissionInfo.PROTECTION_INTERNAL -> PermissionGrantMethod.SPECIAL
        else -> PermissionGrantMethod.UNKNOWN
    }
}
