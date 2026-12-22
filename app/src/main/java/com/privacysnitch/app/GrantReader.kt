package com.privacysnitch.app

import android.Manifest
import android.app.AppOpsManager
import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.PermissionInfo
import android.os.Build
import java.util.Optional
import java.util.concurrent.ConcurrentHashMap

/** What Android's separate switch (app op) says about one permission of one app. */
internal enum class AccessSwitch { ON, OFF, DEFAULT, UNREADABLE, NONE }

/**
 * The package grant flag alone is not reliable in two cases. Settings switches such as "display
 * over other apps" override it, and apps built for Android 5.1 or older keep it on even after
 * the user turns the permission off. When the switch cannot be read, the state stays unknown.
 */
internal fun resolveGrant(
    flag: Boolean?,
    specialAccess: Boolean,
    legacyTarget: Boolean,
    switch: AccessSwitch
): Boolean? = when {
    flag == null -> null
    !specialAccess && !(legacyTarget && flag) -> flag
    else -> when (switch) {
        AccessSwitch.ON -> true
        AccessSwitch.OFF -> false
        AccessSwitch.DEFAULT -> flag
        AccessSwitch.UNREADABLE -> null
        AccessSwitch.NONE -> if (specialAccess) null else flag
    }
}

/** Before Android 14 Health Connect was a separate app and kept these grants to itself. */
internal fun resolveHealthGrant(name: String, granted: Boolean?, sdk: Int): Boolean? =
    if (sdk < 34 && granted == false && isHealthPermission(name)) null else granted

/** Reads permission grants, also from several threads. Keep one instance per scan, it remembers definitions. */
internal class GrantReader(context: Context) {
    private val packages: PackageManager = context.packageManager
    private val ops: AppOpsManager? = context.getSystemService(AppOpsManager::class.java)
    private val definitions = ConcurrentHashMap<String, Optional<PermissionInfo>>()

    fun definition(name: String): PermissionInfo? = definitions.getOrPut(name) {
        try {
            Optional.of(packages.getPermissionInfo(name, 0))
        } catch (_: PackageManager.NameNotFoundException) {
            Optional.empty()
        } catch (_: SecurityException) {
            Optional.empty()
        }
    }.orElse(null)

    fun read(info: PackageInfo): List<PermissionGrant> {
        val application = info.applicationInfo
        val legacyTarget = application != null && application.targetSdkVersion < Build.VERSION_CODES.M
        return info.permissionGrants().distinctBy { it.name }.map { grant ->
            val special = definition(grant.name).isSpecialAccess()
            val switch = if (special || (legacyTarget && grant.granted == true)) {
                readSwitch(grant.name, application?.uid, info.packageName)
            } else AccessSwitch.NONE
            val granted = resolveGrant(grant.granted, special, legacyTarget, switch)
            grant.copy(granted = resolveHealthGrant(grant.name, granted, Build.VERSION.SDK_INT))
        }
    }

    @Suppress("DEPRECATION") // The replacement does not exist on Android 11 to 15.
    private fun readSwitch(permission: String, uid: Int?, packageName: String): AccessSwitch {
        // Android 11 to 14 have the usage access switch but leave it out of permissionToOp.
        val op = AppOpsManager.permissionToOp(permission)
            ?: AppOpsManager.OPSTR_GET_USAGE_STATS.takeIf { permission == Manifest.permission.PACKAGE_USAGE_STATS }
            ?: return AccessSwitch.NONE
        // Android 8 to 10 only let system apps read another app's switches.
        if (Build.VERSION.SDK_INT < 30 || uid == null || ops == null) return AccessSwitch.UNREADABLE
        return try {
            when (ops.unsafeCheckOpRawNoThrow(op, uid, packageName)) {
                AppOpsManager.MODE_ALLOWED, AppOpsManager.MODE_FOREGROUND -> AccessSwitch.ON
                AppOpsManager.MODE_IGNORED, AppOpsManager.MODE_ERRORED -> AccessSwitch.OFF
                AppOpsManager.MODE_DEFAULT -> AccessSwitch.DEFAULT
                else -> AccessSwitch.UNREADABLE
            }
        } catch (_: RuntimeException) {
            AccessSwitch.UNREADABLE
        }
    }
}
