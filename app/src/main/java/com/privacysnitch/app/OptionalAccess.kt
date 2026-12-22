package com.privacysnitch.app

import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

/** Opens the first of [intents] that this phone knows. */
internal fun Context.openFirst(intents: List<Intent>): Boolean = intents.any { intent ->
    try {
        startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}

/** Since Android 10 the switch of one app can open directly. Elsewhere the user picks the app from a list. */
private fun Context.usageAccessSettings(): List<Intent> = listOfNotNull(
    Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, Uri.fromParts("package", packageName, null)).takeIf { Build.VERSION.SDK_INT >= 29 },
    Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
)

internal fun Context.notificationsOff(): Boolean = !getSystemService(NotificationManager::class.java).areNotificationsEnabled()

/** Read again whenever the user returns, for example from the settings. */
@Composable
internal fun rememberUsageAccess(): Boolean {
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(context.hasUsageAccess()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { allowed = context.hasUsageAccess() }
    return allowed
}

/**
 * Shown in place of what needs access to usage data. [reason] says what it is for on this screen. The
 * screen replaces the request once the access is there, so a user who returns to it did not allow it.
 */
@Composable
internal fun UsageAccessRequest(@StringRes reason: Int, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var opened by rememberSaveable { mutableStateOf(false) }
    var refused by rememberSaveable { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refused = opened && !context.hasUsageAccess() }
    Column(modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.usage_access_title),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleMedium
        )
        Text(stringResource(reason), style = MaterialTheme.typography.bodyMedium)
        Text(stringResource(R.string.usage_access_scope), style = MaterialTheme.typography.bodyMedium)
        Text(stringResource(R.string.usage_access_steps), style = MaterialTheme.typography.bodyMedium)
        if (refused) {
            Text(
                stringResource(R.string.usage_access_refused), Modifier.announced(),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary
            )
        }
        Button(onClick = {
            failed = !context.openFirst(context.usageAccessSettings())
            opened = !failed
        }) { Text(stringResource(R.string.data_usage_open_access)) }
        if (failed) Text(stringResource(R.string.settings_link_error), Modifier.announced())
    }
}

/** Shown while a feature runs whose notifications Android hides. [text] says what the user misses. */
@Composable
internal fun NotificationsOff(@StringRes text: Int) {
    val context = LocalContext.current
    var failed by remember { mutableStateOf(false) }
    Column {
        Text(stringResource(text), style = MaterialTheme.typography.bodySmall)
        LinkButton(onClick = {
            failed = !context.openFirst(
                listOf(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                )
            )
        }) { Text(stringResource(R.string.notifications_open)) }
        if (failed) Text(stringResource(R.string.settings_link_error), Modifier.announced())
    }
}
