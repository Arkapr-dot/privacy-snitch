package com.privacysnitch.app

import android.app.AppOpsManager
import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import java.time.Duration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val DATA_USAGE_PERIOD: Duration = Duration.ofDays(7)

internal data class DataUsageSample(val uid: Int, val sent: Long, val received: Long, val foreground: Boolean)

internal data class DataUsage(val sent: Long, val received: Long, val sentInBackground: Long)

internal fun summarizeDataUsage(uid: Int, samples: List<DataUsageSample>): DataUsage {
    val own = samples.filter { it.uid == uid }
    return DataUsage(
        sent = own.sumOf { it.sent },
        received = own.sumOf { it.received },
        sentInBackground = own.filterNot { it.foreground }.sumOf { it.sent }
    )
}

internal sealed interface DataUsageState {
    data object Loading : DataUsageState
    data object AccessNeeded : DataUsageState
    data object Failed : DataUsageState
    data class Ready(val usage: DataUsage, val includesMobile: Boolean, val sharedUid: Boolean) : DataUsageState
}

// Without this check Android may return only Privacy Snitch's own traffic, which would look like zero.
@Suppress("DEPRECATION") // The replacement needs Android 10.
internal fun Context.hasUsageAccess(): Boolean {
    val ops = getSystemService(AppOpsManager::class.java)
    return ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), packageName) ==
        AppOpsManager.MODE_ALLOWED
}

@Suppress("DEPRECATION") // NetworkStatsManager still identifies networks by these constants.
private fun Context.readDataUsage(uid: Int, sharedUid: Boolean): DataUsageState {
    if (!hasUsageAccess()) return DataUsageState.AccessNeeded
    // Before Android 10, mobile data can only be queried with the SIM's subscriber ID.
    val includesMobile = Build.VERSION.SDK_INT >= 29
    val networks = listOfNotNull(
        ConnectivityManager.TYPE_WIFI,
        ConnectivityManager.TYPE_MOBILE.takeIf { includesMobile }
    )
    val manager = getSystemService(NetworkStatsManager::class.java)
    val end = System.currentTimeMillis()
    val start = end - DATA_USAGE_PERIOD.toMillis()
    return try {
        val samples = networks.flatMap { network ->
            // Null means that Android could not collect the statistics, not that there was no traffic.
            checkNotNull(manager.querySummary(network, null, start, end)).use { it.samples() }
        }
        DataUsageState.Ready(
            summarizeDataUsage(uid, samples),
            includesMobile,
            sharedUid
        )
    } catch (_: Exception) {
        // Besides SecurityException, some Android versions throw runtime exceptions from this service.
        DataUsageState.Failed
    }
}

internal fun NetworkStats.samples(): List<DataUsageSample> = buildList {
    val bucket = NetworkStats.Bucket()
    while (hasNextBucket()) {
        getNextBucket(bucket)
        add(
            DataUsageSample(
                appUid(bucket.uid), bucket.txBytes, bucket.rxBytes,
                foreground = bucket.state == NetworkStats.Bucket.STATE_FOREGROUND
            )
        )
    }
}

@Composable
internal fun rememberDataUsage(uid: Int?, sharedUid: Boolean): DataUsageState {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val state by produceState<DataUsageState>(DataUsageState.Loading, uid, sharedUid, lifecycle) {
        if (uid == null) return@produceState
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            value = withContext(Dispatchers.IO) { context.readDataUsage(uid, sharedUid) }
        }
    }
    return state
}

@Composable
internal fun DataUsageContent(state: DataUsageState) {
    val context = LocalContext.current
    Column(
        Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            stringResource(R.string.data_usage_title),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        when (state) {
            DataUsageState.Loading -> DataUsageNote(R.string.permission_loading)
            DataUsageState.Failed -> DataUsageNote(R.string.data_usage_failed)
            DataUsageState.AccessNeeded -> UsageAccessRequest()
            is DataUsageState.Ready -> {
                val usage = state.usage
                Text(stringResource(R.string.data_usage_sent, Formatter.formatFileSize(context, usage.sent)))
                Text(
                    stringResource(
                        R.string.data_usage_sent_background, Formatter.formatFileSize(context, usage.sentInBackground)
                    )
                )
                Text(stringResource(R.string.data_usage_received, Formatter.formatFileSize(context, usage.received)))
                DataUsageNote(
                    if (state.includesMobile) R.string.data_usage_scope else R.string.data_usage_scope_wifi
                )
                if (state.sharedUid) DataUsageNote(R.string.data_usage_shared)
                DataUsageNote(R.string.data_usage_limits)
            }
        }
    }
}

@Composable
private fun DataUsageNote(label: Int, modifier: Modifier = Modifier) {
    Text(
        stringResource(label), modifier,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** One permission serves several features, so every place that asks for it names all of them. */
@Composable
internal fun UsageAccessRequest() {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        DataUsageNote(R.string.data_usage_access)
        SettingsLink(R.string.data_usage_open_access, Settings.ACTION_USAGE_ACCESS_SETTINGS)
    }
}

@Composable
internal fun NotificationSettingsLink() {
    val packageName = LocalContext.current.packageName
    SettingsLink(R.string.monitor_notification_allow, packageName) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
    }
}

@Composable
internal fun SettingsLink(label: Int, action: String, packageName: String? = null) =
    SettingsLink(label, action to packageName) { Intent(action, packageName?.let { Uri.fromParts("package", it, null) }) }

@Composable
private fun SettingsLink(label: Int, key: Any, intent: () -> Intent) {
    val context = LocalContext.current
    var failed by remember(key) { mutableStateOf(false) }
    LinkButton(
        onClick = {
            failed = try {
                context.startActivity(intent())
                false
            } catch (_: ActivityNotFoundException) {
                true
            } catch (_: SecurityException) {
                true
            }
        }
    ) {
        Text(stringResource(label))
    }
    if (failed) DataUsageNote(R.string.settings_link_error, Modifier.announced())
}
