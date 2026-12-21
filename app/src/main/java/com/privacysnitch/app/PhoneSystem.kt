package com.privacysnitch.app

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import java.text.Collator
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class SystemApp(
    val app: AnalyzableApp,
    val updated: Boolean,
    val granted: Int,
    val unknown: Int
)

@Suppress("DEPRECATION") // The int flag overload also supports Android 8–12.
private fun Context.readVisibleSystemApps(locale: Locale): List<SystemApp> {
    val reader = GrantReader(this)
    return packageManager.getInstalledPackages(PackageManager.GET_PERMISSIONS).mapNotNull { info ->
        val application = info.applicationInfo ?: return@mapNotNull null
        val updated = application.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP != 0
        val builtIn = application.flags and ApplicationInfo.FLAG_SYSTEM != 0
        if (!updated && !builtIn) return@mapNotNull null
        val permissions = reader.read(info)
        SystemApp(
            app = AnalyzableApp(info.packageName, application.appLabel(packageManager), info.lastUpdateTime),
            updated = updated,
            granted = permissions.count { it.granted == true },
            unknown = permissions.count { it.granted == null }
        )
    }.sortedWith(
        compareBy<SystemApp, String>(Collator.getInstance(locale)) { it.app.label }
            .thenBy { it.app.packageName }
    )
}

/** The last list read, shown while a fresh one loads after returning from an app's detail. */
@Volatile
private var lastSystemApps: Pair<Locale, List<SystemApp>>? = null

@Composable
internal fun PhoneSystem(modifier: Modifier, onBack: () -> Unit, onApp: (String) -> Unit) {
    val context = LocalContext.current.applicationContext
    val locale = LocalConfiguration.current.locales[0]
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val listState = rememberLazyListState()
    val apps by produceState<Result<List<SystemApp>>?>(
        lastSystemApps?.takeIf { it.first == locale }?.let { Result.success(it.second) },
        context, locale, lifecycle
    ) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            value = withContext(Dispatchers.IO) {
                try {
                    Result.success(context.readVisibleSystemApps(locale).also { lastSystemApps = locale to it })
                } catch (failure: RuntimeException) {
                    Result.failure(failure)
                }
            }
        }
    }
    val result = apps
    Surface(modifier.fillMaxSize(), color = Color.White) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ScreenBackButton(onBack)
                Text(
                    stringResource(R.string.phone_system_title),
                    modifier = Modifier.padding(end = 20.dp).semantics { heading() },
                    style = MaterialTheme.typography.headlineSmall
                )
            }
            if (result == null) {
                SystemNote(R.string.phone_system_loading, Modifier.padding(20.dp))
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    item(key = "device") { DeviceInformation() }
                    if (Build.VERSION.SDK_INT >= 31) {
                        item(key = "observed") {
                            Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                SystemHeading(R.string.observed_title)
                                ObservedAccess()
                            }
                        }
                    }
                    item(key = "system_apps") {
                        Column(
                            Modifier.padding(top = 20.dp, bottom = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SystemHeading(R.string.phone_system_apps)
                            SystemNote(R.string.phone_system_visibility)
                            SystemNote(R.string.phone_system_limits)
                        }
                    }
                    val rows = result.getOrNull()
                    when {
                        rows == null -> item { SystemNote(R.string.phone_system_apps_failed) }
                        rows.isEmpty() -> item { SystemNote(R.string.phone_system_apps_empty) }
                        else -> items(rows, key = { it.app.packageName }) { entry ->
                            AppListRow(entry.app, onClick = { onApp(entry.app.packageName) }) {
                                Text(entry.app.packageName, style = MaterialTheme.typography.bodySmall)
                                SystemNote(
                                    if (entry.updated) R.string.phone_system_updated else R.string.phone_system_builtin
                                )
                                Text(
                                    when {
                                        entry.unknown == 0 -> stringResource(R.string.phone_system_grants, entry.granted)
                                        entry.granted > 0 -> stringResource(
                                            R.string.phone_system_partial_grants, entry.granted
                                        )
                                        else -> stringResource(R.string.phone_system_grants_unknown)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceInformation() {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SystemHeading(R.string.phone_system_device)
        SystemNote(R.string.phone_system_android_source)
        DeviceFact(R.string.phone_system_manufacturer, Build.MANUFACTURER)
        DeviceFact(R.string.phone_system_model, Build.MODEL)
        DeviceFact(R.string.phone_system_os_version, Build.VERSION.RELEASE)
        DeviceFact(R.string.phone_system_api_level, Build.VERSION.SDK_INT.toString())
        DeviceFact(R.string.phone_system_patch, Build.VERSION.SECURITY_PATCH)
    }
}

@Composable
private fun DeviceFact(@StringRes label: Int, value: String?) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(stringResource(label), style = MaterialTheme.typography.bodyMedium)
        Text(
            value?.takeUnless { it.isBlank() || it.equals(Build.UNKNOWN, ignoreCase = true) }
                ?: stringResource(R.string.phone_system_unavailable),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    HorizontalDivider()
}

@Composable
private fun SystemHeading(@StringRes label: Int) {
    Text(
        stringResource(label),
        modifier = Modifier.semantics { heading() },
        style = MaterialTheme.typography.titleMedium
    )
}

@Composable
private fun SystemNote(@StringRes label: Int, modifier: Modifier = Modifier) {
    Text(
        stringResource(label),
        modifier = modifier,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
