package com.privacysnitch.app

import android.content.pm.ApplicationInfo
import android.content.pm.ComponentInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * The privacy policy, the store text and the Data safety answers rest on this list. A library can add to
 * the merged manifest without anyone noticing, so a new line here means checking those texts first.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PlayManifestTest {
    @Suppress("DEPRECATION")
    private val info: PackageInfo = RuntimeEnvironment.getApplication().run {
        packageManager.getPackageInfo(
            packageName,
            PackageManager.GET_PERMISSIONS or PackageManager.GET_ACTIVITIES or PackageManager.GET_SERVICES or
                PackageManager.GET_RECEIVERS or PackageManager.GET_PROVIDERS or PackageManager.MATCH_DISABLED_COMPONENTS
        )
    }

    @Test
    fun asksOnlyForWhatTheStoreTextsDescribe() {
        assertEquals(
            setOf(
                "android.permission.PACKAGE_USAGE_STATS",
                "android.permission.FOREGROUND_SERVICE",
                "android.permission.FOREGROUND_SERVICE_SPECIAL_USE",
                "android.permission.POST_NOTIFICATIONS",
                "android.permission.RECEIVE_BOOT_COMPLETED",
                // From androidx.core. It protects the app's own broadcasts and opens nothing.
                "com.privacysnitch.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"
            ),
            info.requestedPermissions.orEmpty().toSet()
        )
    }

    @Test
    fun otherAppsReachOnlyTheMainScreen() {
        val components = listOf<Array<out ComponentInfo>?>(info.activities, info.services, info.receivers, info.providers)
            .flatMap { it.orEmpty().asList() }
        val open = components.filter { it.exported && permissionOf(it) == null }.map { it.name }.toSet()
        // Compose adds these two to debug builds only.
        val debugOnly = setOf("androidx.compose.ui.tooling.PreviewActivity", "androidx.activity.ComponentActivity")
        assertEquals(setOf(MainActivity::class.java.name), open - debugOnly)
    }

    @Test
    fun backupIsOff() {
        assertEquals(0, checkNotNull(info.applicationInfo).flags and ApplicationInfo.FLAG_ALLOW_BACKUP)
    }

    private fun permissionOf(component: ComponentInfo): String? = when (component) {
        is android.content.pm.ActivityInfo -> component.permission // Also describes receivers.
        is ServiceInfo -> component.permission
        is android.content.pm.ProviderInfo -> component.readPermission
        else -> null
    }
}
