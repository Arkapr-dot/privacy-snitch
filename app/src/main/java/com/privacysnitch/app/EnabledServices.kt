package com.privacysnitch.app

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * Two of the widest kinds of access are not permissions the app requests, so the permission list
 * never mentions them. Null means that Android did not answer.
 */
internal data class EnabledServices(val accessibility: Set<String>?, val notifications: Set<String>?)

internal fun Context.readEnabledServices(): EnabledServices {
    val accessibility = try {
        getSystemService(AccessibilityManager::class.java)
            ?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            ?.mapNotNull { it.resolveInfo?.serviceInfo?.packageName }?.toSet()?.plus(switchedOn(Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES))
    } catch (_: RuntimeException) {
        null
    }
    val notifications = try {
        // NotificationManagerCompat reads the same setting, but keeps its last answer when the setting is gone.
        switchedOn("enabled_notification_listeners")
    } catch (_: RuntimeException) {
        null
    }
    return EnabledServices(accessibility, notifications)
}

/**
 * Packages of the services in a system setting. For accessibility it completes the manager, which lists
 * only services that are connected right now. One that is switched on is missing there after a restart of
 * the phone or its own crash, which would look like access removed and granted again.
 */
private fun Context.switchedOn(setting: String): Set<String> =
    Settings.Secure.getString(contentResolver, setting).orEmpty()
        .split(':').mapNotNull { ComponentName.unflattenFromString(it)?.packageName }.toSet()

/** An app that does not have the service on gets no entry, because it may not offer one at all. */
internal fun EnabledServices.accessFor(packageName: String): List<SensitiveAccess> =
    listOfNotNull(
        serviceAccess(PermissionCategory.ACCESSIBILITY, R.string.review_accessibility, accessibility, packageName),
        serviceAccess(PermissionCategory.NOTIFICATION_ACCESS, R.string.review_notification_access, notifications, packageName)
    )

private fun serviceAccess(
    category: PermissionCategory,
    @StringRes label: Int,
    enabled: Set<String>?,
    packageName: String
): SensitiveAccess? = when {
    enabled == null -> SensitiveAccess(category, null, hasUnknownState = true)
    packageName in enabled -> SensitiveAccess(category, label, hasUnknownState = false)
    else -> null
}

/** Shows only services that are on, or whose state could not be read. */
@Composable
internal fun EnabledServiceRow(access: SensitiveAccess) {
    val accessibility = access.category == PermissionCategory.ACCESSIBILITY
    Column(
        Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            stringResource(access.category.title),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleSmall
        )
        Text(
            stringResource(if (access.grantedLabel != null) R.string.service_enabled else R.string.permission_status_unavailable),
            style = MaterialTheme.typography.bodySmall
        )
        Text(stringResource(if (accessibility) R.string.service_accessibility_text else R.string.service_notifications_text))
        SettingsLink(
            if (accessibility) R.string.service_accessibility_open else R.string.service_notifications_open,
            if (accessibility) Settings.ACTION_ACCESSIBILITY_SETTINGS else Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS
        )
        HorizontalDivider()
    }
}

internal fun AppReview.enabledServices(): List<SensitiveAccess> = access.orEmpty().filter {
    it.category == PermissionCategory.ACCESSIBILITY || it.category == PermissionCategory.NOTIFICATION_ACCESS
}
