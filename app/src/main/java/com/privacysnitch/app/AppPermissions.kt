package com.privacysnitch.app

import android.graphics.Bitmap
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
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
    /** Null before Android 14, which does not tell added permissions from requested ones. */
    val implicit: Boolean?,
    val grantMethod: PermissionGrantMethod,
    val definedBy: String?,
    val specialAccess: Boolean = false
)

internal data class AppPermissionReport(
    val app: AnalyzableApp,
    val icon: Bitmap?,
    val permissions: List<ReportedPermission>,
    val review: AppReview,
    val uid: Int? = null,
    val sharedUid: Boolean = false,
    val readAt: Instant = Instant.now()
)

@Suppress("DEPRECATION") // The int flag overload also supports Android 8–12.
internal fun PackageManager.launcherApplications(ownPackageName: String): List<ApplicationInfo> {
    val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return queryIntentActivities(launcherIntent, 0)
        .map { it.activityInfo.applicationInfo }
        .filter { it.packageName != ownPackageName }
        .distinctBy { it.packageName }
}

internal fun PackageManager.findAnalyzableApps(ownPackageName: String): List<AnalyzableApp> =
    launcherApplications(ownPackageName).map { AnalyzableApp(it.packageName, it.appLabel(this)) }

@Suppress("DEPRECATION") // The int flag overload also supports Android 8–12.
internal fun Context.readAppPermissionReport(packageName: String): AppPermissionReport {
    val manager = packageManager
    val info = manager.getPackageInfo(packageName, PackageManager.GET_PERMISSIONS)
    val application = info.applicationInfo
    val reader = GrantReader(this)
    val grants = reader.read(info)
    val permissions = grants.map { (name, granted, implicit) ->
        val explanation = explainPermission(name)
        val definition = reader.definition(name)
        ReportedPermission(
            name = name,
            explanation = explanation,
            systemLabel = definition?.takeIf { explanation == null }?.loadLabel(manager)?.toString()?.takeIf { it.isNotBlank() && it != name },
            systemDescription = definition?.takeIf { explanation == null }?.loadDescription(manager)?.toString()?.takeIf { it.isNotBlank() },
            granted = granted,
            implicit = implicit,
            grantMethod = definition.grantMethod(),
            definedBy = definition?.packageName,
            specialAccess = definition.isSpecialAccess()
        )
    }.sortedBy { it.name }
    val app = AnalyzableApp(packageName, application?.appLabel(manager) ?: packageName, info.lastUpdateTime)
    return AppPermissionReport(
        app, manager.loadAppIcon(packageName, 144), permissions,
        buildAppReview(
            app, grants, Build.VERSION.SDK_INT, application?.targetSdkVersion,
            readEnabledServices().accessFor(packageName),
            application?.let(AppTypeReader(this)::typeOf) ?: AppType.UNKNOWN
        ),
        application?.uid,
        // Android may hide the other packages of a shared UID, so the declaration counts too.
        sharedUid = info.sharedUserId != null ||
            application != null && manager.getPackagesForUid(application.uid).orEmpty().size > 1
    )
}

internal fun ApplicationInfo.appLabel(manager: PackageManager): String =
    loadLabel(manager).toString().trim().ifEmpty { packageName }

/** Some icons cannot be drawn into a bitmap. That must not hide the app or its permissions. */
internal fun PackageManager.loadAppIcon(packageName: String, size: Int): Bitmap? =
    try {
        getApplicationIcon(packageName).toBitmap(width = size, height = size)
    } catch (_: PackageManager.NameNotFoundException) {
        null
    } catch (_: RuntimeException) {
        null
    }

internal data class PermissionGrant(val name: String, val granted: Boolean?, val implicit: Boolean?)

internal fun PackageInfo.permissionGrants(): List<PermissionGrant> =
    requestedPermissions.orEmpty().mapIndexed { index, name ->
        val flags = requestedPermissionsFlags?.getOrNull(index)
        PermissionGrant(
            name = name,
            granted = flags?.let { it and PackageInfo.REQUESTED_PERMISSION_GRANTED != 0 },
            implicit = flags?.takeIf { Build.VERSION.SDK_INT >= 34 }
                ?.let { it and PackageInfo.REQUESTED_PERMISSION_IMPLICIT != 0 }
        )
    }

@Suppress("DEPRECATION") // Android 8.0 and 8.1 expose the combined value.
internal fun PermissionInfo?.isSpecialAccess(): Boolean {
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
