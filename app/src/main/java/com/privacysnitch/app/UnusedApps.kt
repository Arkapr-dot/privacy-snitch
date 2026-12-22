package com.privacysnitch.app

import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val UNUSED_AFTER: Duration = Duration.ofDays(30)
private val USAGE_LOOKBACK: Duration = Duration.ofDays(730)

/** [lastOpened] is null when Android has no record of the app being opened since [UnusedState.Ready.recordsSince]. */
internal data class UnusedApp(val review: AppReview, val lastOpened: Long?)

internal sealed interface UnusedState {
    data object AccessNeeded : UnusedState
    data object Failed : UnusedState
    /** Android has kept records for too short a time to say anything. */
    data object TooEarly : UnusedState
    data class Ready(val apps: List<UnusedApp>, val recordsSince: Long) : UnusedState
}

/** A missing record means something only when the records and the app are both old enough. */
internal fun isUnused(lastOpened: Long?, installedAt: Long, recordsSince: Long, now: Long): Boolean {
    val limit = now - UNUSED_AFTER.toMillis()
    return installedAt <= limit && if (lastOpened != null) lastOpened <= limit else recordsSince <= limit
}

private fun Context.readUnusedApps(reviews: List<AppReview>, now: Long): UnusedState {
    if (!hasUsageAccess()) return UnusedState.AccessNeeded
    val manager = getSystemService(UsageStatsManager::class.java)
    // Android keeps yearly summaries for the longest time and daily ones in the greatest detail.
    val stats = listOf(UsageStatsManager.INTERVAL_YEARLY, UsageStatsManager.INTERVAL_MONTHLY, UsageStatsManager.INTERVAL_DAILY)
        .flatMap { manager.queryUsageStats(it, now - USAGE_LOOKBACK.toMillis(), now).orEmpty() }
    val since = stats.minOfOrNull { it.firstTimeStamp } ?: return UnusedState.TooEarly
    if (since > now - UNUSED_AFTER.toMillis()) return UnusedState.TooEarly
    // Android 8 and 9 report an app that was never opened with a time close to zero.
    val opened = stats.filter { it.lastTimeUsed >= since }.groupBy { it.packageName }.mapValues { (_, all) -> all.maxOf { it.lastTimeUsed } }
    val unused = reviews.filter { it.hasSensitiveGrant }.mapNotNull { review ->
        val name = review.app.packageName
        try {
            val info = packageManager.getPackageInfo(name, 0)
            val system = (info.applicationInfo?.flags ?: 0) and ApplicationInfo.FLAG_SYSTEM != 0
            if (system || !isUnused(opened[name], info.firstInstallTime, since, now)) null else UnusedApp(review, opened[name])
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    }
    return UnusedState.Ready(unused.sortedBy { it.lastOpened ?: 0 }, since)
}

@Composable
internal fun UnusedApps(reviews: List<AppReview>?, modifier: Modifier, onBack: () -> Unit, onApp: (String) -> Unit) {
    val context = LocalContext.current.applicationContext
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val state by produceState<UnusedState?>(null, reviews, lifecycle) {
        if (reviews != null) lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            value = withContext(Dispatchers.IO) {
                try {
                    context.readUnusedApps(reviews, System.currentTimeMillis())
                } catch (_: RuntimeException) {
                    UnusedState.Failed
                }
            }
        }
    }
    UnusedAppsContent(state, modifier, onBack, onApp)
}

@Composable
internal fun UnusedAppsContent(state: UnusedState?, modifier: Modifier, onBack: () -> Unit, onApp: (String) -> Unit) {
    Surface(modifier.fillMaxSize(), color = Color.White) {
        Column {
            ScreenHeader(stringResource(R.string.unused_title), onBack)
            if (state == null) {
                // Outside the list, which would otherwise forget its place when the user returns from an app.
                UnusedNote(stringResource(R.string.permission_loading), Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
                return@Column
            }
            LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)) {
                when (state) {
                    UnusedState.Failed -> item { UnusedNote(stringResource(R.string.unused_failed)) }
                    UnusedState.TooEarly -> item { UnusedNote(stringResource(R.string.unused_too_early)) }
                    UnusedState.AccessNeeded -> item {
                        UnusedNote(stringResource(R.string.unused_access_needed))
                        SettingsLink(R.string.data_usage_open_access, Settings.ACTION_USAGE_ACCESS_SETTINGS)
                    }
                    is UnusedState.Ready -> {
                        item(key = "text") {
                            UnusedNote(
                                stringResource(if (state.apps.isEmpty()) R.string.unused_none else R.string.unused_text),
                                Modifier.padding(bottom = 8.dp)
                            )
                        }
                        items(state.apps, key = { it.review.app.packageName }) { UnusedRow(it, state.recordsSince, onApp) }
                    }
                }
            }
        }
    }
}

@Composable
private fun UnusedRow(unused: UnusedApp, recordsSince: Long, onApp: (String) -> Unit) {
    val name = unused.review.app.packageName
    AppListRow(unused.review.app, onClick = { onApp(name) }) {
        UnusedNote(
            if (unused.lastOpened != null) stringResource(R.string.unused_last_opened, day(unused.lastOpened))
            else stringResource(R.string.unused_never_opened, day(recordsSince))
        )
        UnusedNote(
            stringResource(
                R.string.unused_access,
                unused.review.access.orEmpty().filter { it.grantedLabel != null }.map { stringResource(it.category.title) }.joinToString()
            )
        )
        SettingsLink(R.string.unused_settings, Settings.ACTION_APPLICATION_DETAILS_SETTINGS, name)
    }
}

@Composable
private fun UnusedNote(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

private fun day(time: Long): String = Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()).format(dayFormatter)

private val dayFormatter = DateTimeFormatter.ofPattern("d. M. yyyy", Locale.forLanguageTag("cs"))
