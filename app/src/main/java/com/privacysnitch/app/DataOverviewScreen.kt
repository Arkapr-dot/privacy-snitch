package com.privacysnitch.app

import android.os.Process
import android.provider.Settings
import android.text.format.Formatter
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal enum class DataFilter(@param:StringRes val label: Int, val kind: DataSourceKind?) {
    ALL(R.string.data_overview_all, null),
    SYSTEM(R.string.data_overview_system, DataSourceKind.SYSTEM),
    INSTALLED(R.string.data_overview_installed, DataSourceKind.INSTALLED)
}

@Composable
internal fun DataOverviewScreen(modifier: Modifier, onBack: () -> Unit, onApp: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var period by rememberSaveable { mutableStateOf(DataPeriod.WEEK) }
    var filter by rememberSaveable { mutableStateOf(DataFilter.ALL) }
    val state by produceState<DataOverviewState>(DataOverviewState.Loading, period, lifecycle) {
        // Amounts for the previous period must not stay under the new one.
        value = DataOverviewState.Loading
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            value = withContext(Dispatchers.IO) { context.readDataOverview(period) }
        }
    }
    DataOverviewContent(state, period, filter, modifier, onBack, { period = it }, { filter = it }, onApp)
}

@Composable
internal fun DataOverviewContent(
    state: DataOverviewState,
    period: DataPeriod,
    filter: DataFilter,
    modifier: Modifier,
    onBack: () -> Unit,
    onPeriod: (DataPeriod) -> Unit,
    onFilter: (DataFilter) -> Unit,
    onApp: (String) -> Unit
) {
    Surface(modifier.fillMaxSize(), color = Color.White) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ScreenBackButton(onBack)
                Text(
                    stringResource(R.string.data_overview_title),
                    modifier = Modifier.padding(end = 20.dp).semantics { heading() },
                    style = MaterialTheme.typography.headlineSmall
                )
            }
            LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)) {
                when (state) {
                    DataOverviewState.Loading -> {
                        item(key = "period") { PeriodChoice(period, onPeriod) }
                        item(key = "loading") { OverviewNote(stringResource(R.string.permission_loading)) }
                    }
                    DataOverviewState.Failed -> {
                        item(key = "period") { PeriodChoice(period, onPeriod) }
                        item(key = "failed") { OverviewNote(stringResource(R.string.data_usage_failed)) }
                    }
                    DataOverviewState.AccessNeeded -> item(key = "access") {
                        OverviewNote(stringResource(R.string.data_usage_access))
                        SettingsLink(R.string.data_usage_open_access, Settings.ACTION_USAGE_ACCESS_SETTINGS)
                    }
                    is DataOverviewState.Ready -> {
                        val overview = state.overview
                        val shown = overview.sources.filter { filter.kind == null || it.kind == filter.kind }
                        val most = shown.maxOfOrNull { it.usage.sent } ?: 0
                        item(key = "period") { PeriodChoice(period, onPeriod) }
                        item(key = "summary") { OverviewSummary(overview) }
                        item(key = "filter") {
                            FlowRow(
                                Modifier.padding(top = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DataFilter.entries.forEach { choice ->
                                    FilterChip(
                                        selected = choice == filter,
                                        onClick = { onFilter(choice) },
                                        label = { Text(stringResource(choice.label)) }
                                    )
                                }
                            }
                        }
                        if (shown.isEmpty()) {
                            item(key = "empty") { OverviewNote(stringResource(R.string.data_overview_empty)) }
                        }
                        items(shown, key = { it.uid }) { source -> SourceRow(source, most, onApp) }
                    }
                }
            }
        }
    }
}

@Composable
private fun PeriodChoice(selected: DataPeriod, onSelect: (DataPeriod) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        DataPeriod.entries.forEach { period ->
            FilterChip(
                selected = period == selected,
                onClick = { onSelect(period) },
                label = { Text(stringResource(period.label)) }
            )
        }
    }
}

@Composable
private fun OverviewSummary(overview: DataOverview) {
    val context = LocalContext.current
    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            stringResource(R.string.data_overview_summary),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleMedium
        )
        DataSourceKind.entries.forEach { kind ->
            val sent = overview.sentBy(kind)
            if (sent > 0 || kind == DataSourceKind.SYSTEM || kind == DataSourceKind.INSTALLED) {
                Text(stringResource(kind.summary, Formatter.formatFileSize(context, sent)))
            }
        }
        OverviewNote(
            stringResource(
                if (overview.includesMobile) R.string.data_usage_scope else R.string.data_usage_scope_wifi
            )
        )
        OverviewNote(stringResource(R.string.data_overview_limits))
    }
}

private val DataSourceKind.summary: Int
    get() = when (this) {
        DataSourceKind.SYSTEM -> R.string.data_overview_sum_system
        DataSourceKind.INSTALLED -> R.string.data_overview_sum_installed
        DataSourceKind.UNKNOWN -> R.string.data_overview_sum_unknown
        DataSourceKind.REMOVED -> R.string.data_overview_sum_removed
        DataSourceKind.TETHERING -> R.string.data_overview_sum_tethering
    }

@Composable
private fun SourceRow(source: DataSource, most: Long, onApp: (String) -> Unit) {
    val context = LocalContext.current
    var expanded by rememberSaveable(source.uid) { mutableStateOf(false) }
    val apps = source.apps
    val icon = apps.find { it.packageName == "android" } ?: apps.firstOrNull()
    val row = AnalyzableApp(icon?.packageName.orEmpty(), source.title(), icon?.iconRevision ?: 0)
    AppListRow(
        row,
        onClick = when {
            apps.isEmpty() -> null
            apps.size == 1 && !source.systemPart -> ({ onApp(apps.single().packageName) })
            else -> ({ expanded = !expanded })
        }
    ) {
        Text(stringResource(R.string.data_usage_sent, Formatter.formatFileSize(context, source.usage.sent)))
        SentBar(source.usage.sent, most)
        // Android's own processes are never shown on the screen as apps, so the split says nothing about them.
        if (!source.systemPart && source.usage.sentInBackground > 0) {
            OverviewNote(
                stringResource(
                    R.string.data_usage_sent_background,
                    Formatter.formatFileSize(context, source.usage.sentInBackground)
                )
            )
        }
        OverviewNote(
            stringResource(R.string.data_usage_received, Formatter.formatFileSize(context, source.usage.received))
        )
        source.description()?.let { OverviewNote(it) }
        if (apps.size > 1 || (source.systemPart && apps.isNotEmpty())) {
            OverviewNote(pluralStringResource(R.plurals.data_overview_shared, apps.size, apps.size))
        } else if (source.sharedUid) {
            OverviewNote(stringResource(R.string.data_usage_shared))
        }
    }
    if (expanded) {
        Column(Modifier.padding(start = 52.dp)) {
            apps.forEach { app ->
                AppListRow(app, onClick = { onApp(app.packageName) }) { OverviewNote(app.packageName) }
            }
        }
    }
}

@Composable
private fun SentBar(sent: Long, most: Long) {
    if (most <= 0) return
    Box(
        Modifier.fillMaxWidth().height(4.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(2.dp))
    ) {
        Box(
            Modifier.fillMaxWidth(sent.toFloat() / most).height(4.dp)
                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp))
        )
    }
}

@Composable
private fun DataSource.title(): String = when {
    kind == DataSourceKind.REMOVED -> stringResource(R.string.data_overview_removed)
    kind == DataSourceKind.TETHERING -> stringResource(R.string.data_overview_tethering)
    systemPart -> systemPartName(appId(uid))?.let { stringResource(it) }
        ?: apps.firstOrNull()?.label
        ?: stringResource(R.string.data_overview_system_part)
    apps.size > 1 -> stringResource(R.string.data_overview_and_others, apps.first().label)
    else -> apps.firstOrNull()?.label ?: stringResource(R.string.data_overview_unnamed)
}

@Composable
private fun DataSource.description(): String? = when {
    systemPart -> stringResource(R.string.data_overview_system_part_note, uid)
    kind == DataSourceKind.SYSTEM -> stringResource(R.string.phone_system_builtin)
    kind == DataSourceKind.UNKNOWN -> stringResource(R.string.data_overview_unnamed_note, uid)
    else -> null
}

private fun systemPartName(appId: Int): Int? = when (appId) {
    0 -> R.string.data_overview_uid_root
    Process.SYSTEM_UID -> R.string.data_overview_uid_system
    Process.PHONE_UID -> R.string.data_overview_uid_phone
    1002 -> R.string.data_overview_uid_bluetooth
    1013 -> R.string.data_overview_uid_media
    1021 -> R.string.data_overview_uid_gps
    1051 -> R.string.data_overview_uid_dns
    1073 -> R.string.data_overview_uid_network
    else -> null
}

@Composable
private fun OverviewNote(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
