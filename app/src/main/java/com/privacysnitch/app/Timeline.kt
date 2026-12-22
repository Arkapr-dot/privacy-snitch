package com.privacysnitch.app

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class TimelineEntry(
    val observation: Observation, val appLabel: String?, val accepted: Boolean, val type: AppType = AppType.UNKNOWN
) {
    val worthALook = observation.note == ObservationNote.WORTH_A_LOOK && !accepted
}

internal data class TimelineState(
    val enabled: Boolean,
    val runningSince: Long?,
    val usageAccess: Boolean,
    /** Null when the records could not be read. */
    val entries: List<TimelineEntry>?,
    val communication: Map<LocalDate, String> = emptyMap(),
    /** False when Android hides the notification that says monitoring is running. */
    val notificationVisible: Boolean = true
)

private fun Context.readTimeline(store: ObservationStore): TimelineState {
    val accepted = store.accepted()
    val labels = mutableMapOf<String, String>()
    val reader = AppTypeReader(this)
    val types = mutableMapOf<String, AppType>()
    return TimelineState(
        enabled = store.enabled,
        runningSince = store.runningSince,
        usageAccess = hasUsageAccess(),
        entries = store.recent(System.currentTimeMillis())?.map { observation ->
            val name = observation.packageName
            TimelineEntry(
                observation,
                appLabel = name?.let { labels.getOrPut(it) { packageManager.appLabel(it) } },
                accepted = name != null && (name to observation.sensor) in accepted.orEmpty(),
                type = name?.let { types.getOrPut(it) { reader.typeOf(it) } } ?: AppType.UNKNOWN
            )
        },
        communication = NetworkFeature.dailySummaries(this),
        notificationVisible = ObservationService.notificationVisible(this)
    )
}

@Composable
internal fun Timeline(modifier: Modifier, onBack: () -> Unit, onApp: (String) -> Unit, onNetwork: () -> Unit) {
    val context = LocalContext.current
    val store = remember { ObservationStore.get(context) }
    val revision by store.revision.collectAsState()
    val networkRevision = NetworkFeature.revision()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val scope = rememberCoroutineScope()
    var switched by remember { mutableStateOf(0) }
    val state by produceState<TimelineState?>(null, revision, networkRevision, switched, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            value = withContext(Dispatchers.IO) { context.readTimeline(store) }
        }
    }
    // Monitoring works without the permission; only its notifications stay hidden.
    val askForNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val turnOn = {
        store.enabled = true
        ObservationService.start(context)
        if (Build.VERSION.SDK_INT >= 33) askForNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        switched++
    }
    var consent by rememberSaveable { mutableStateOf(false) }
    if (consent) ConsentDialog(
        R.string.monitor_switch,
        listOf(R.string.monitor_consent_what, R.string.monitor_consent_background, R.string.monitor_consent_keep),
        onAgree = { consent = false; turnOn() },
        onDismiss = { consent = false }
    )
    TimelineContent(
        state = state,
        modifier = modifier,
        onBack = onBack,
        onApp = onApp,
        onNetwork = onNetwork,
        onEnabled = { enabled ->
            if (enabled) consent = true else {
                store.enabled = false
                ObservationService.stop(context)
                switched++
            }
        },
        onAccept = { entry ->
            val name = entry.observation.packageName
            if (name != null) scope.launch {
                val stored = withContext(Dispatchers.IO) { store.accept(name, entry.observation.sensor, !entry.accepted) }
                if (!stored) context.showNotice(R.string.records_not_changed)
            }
        },
        onClear = {
            scope.launch {
                if (!withContext(Dispatchers.IO) { store.clear() }) context.showNotice(R.string.records_not_cleared)
            }
        }
    )
}

@Composable
internal fun TimelineContent(
    state: TimelineState?,
    modifier: Modifier,
    onBack: () -> Unit,
    onApp: (String) -> Unit,
    onNetwork: () -> Unit,
    onEnabled: (Boolean) -> Unit,
    onAccept: (TimelineEntry) -> Unit,
    onClear: () -> Unit
) {
    var onlyWorthALook by rememberSaveable { mutableStateOf(false) }
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    if (confirmClear) ClearDialog(
        R.string.timeline_clear, R.string.timeline_clear_text,
        onClear = { confirmClear = false; onClear() }, onDismiss = { confirmClear = false }
    )

    val days = remember(state, onlyWorthALook) {
        val entries = state?.entries.orEmpty().filter { !onlyWorthALook || it.worthALook }
            .groupBy { Instant.ofEpochMilli(it.observation.startedAt).atZone(ZoneId.systemDefault()).toLocalDate() }
        val communication = if (onlyWorthALook) emptyMap() else state?.communication.orEmpty()
        (entries.keys + communication.keys).sortedDescending().associateWith { entries[it].orEmpty() }
    }
    Page(stringResource(R.string.timeline_title), modifier) {
        Column {
            ScreenHeader(stringResource(R.string.timeline_title), onBack)
            if (state == null) {
                Text(stringResource(R.string.permission_loading), Modifier.padding(pagePadding(top = 20.dp)))
                return@Column
            }
            LazyColumn(contentPadding = pagePadding()) {
                item(key = "monitor") { MonitorSwitch(state, onEnabled) }
                if (!state.entries.isNullOrEmpty()) item(key = "filters") {
                    FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !onlyWorthALook, onClick = { onlyWorthALook = false },
                            label = { Text(stringResource(R.string.timeline_all)) }
                        )
                        FilterChip(
                            selected = onlyWorthALook, onClick = { onlyWorthALook = true },
                            label = { Text(stringResource(R.string.timeline_worth_a_look)) }
                        )
                    }
                }
                if (days.isEmpty()) item(key = "empty") {
                    TimelineNote(
                        when {
                            state.entries == null -> R.string.records_unreadable
                            state.entries.isNotEmpty() -> R.string.timeline_nothing_to_check
                            state.runningSince != null -> R.string.timeline_empty_running
                            else -> R.string.timeline_empty
                        },
                        Modifier.padding(vertical = 16.dp)
                    )
                }
                for ((day, entries) in days) {
                    item(key = "day:$day") {
                        Text(
                            day.format(dayFormatter),
                            modifier = Modifier.padding(top = 16.dp, bottom = 4.dp).semantics { heading() },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    val communication = state.communication[day]
                    if (communication != null && !onlyWorthALook) item(key = "network:$day") {
                        CommunicationRow(communication, onNetwork)
                    }
                    items(entries, key = { it.observation.id }) { TimelineRow(it, state.runningSince != null, onApp, onAccept) }
                }
                if (!state.entries.isNullOrEmpty()) item(key = "clear") {
                    LinkButton(onClick = { confirmClear = true }) {
                        Text(stringResource(R.string.timeline_clear))
                    }
                }
                item(key = "limits") { TimelineNote(R.string.timeline_limits, Modifier.padding(top = 12.dp)) }
            }
        }
    }
}

@Composable
private fun MonitorSwitch(state: TimelineState, onEnabled: (Boolean) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            Modifier.fillMaxWidth()
                .toggleable(value = state.enabled, role = Role.Switch, onValueChange = onEnabled)
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.monitor_switch), style = MaterialTheme.typography.titleMedium)
                val since = state.runningSince
                Text(
                    when {
                        since != null -> stringResource(
                            R.string.monitor_running,
                            Instant.ofEpochMilli(since).atZone(ZoneId.systemDefault()).format(scanDateFormatter)
                        )
                        state.enabled -> stringResource(R.string.monitor_starting)
                        else -> stringResource(R.string.monitor_off)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = state.enabled, onCheckedChange = null)
        }
        TimelineNote(R.string.monitor_explanation)
        if (state.enabled && !state.notificationVisible) {
            TimelineNote(R.string.monitor_notification_hidden)
            NotificationSettingsLink()
        }
        if (!state.usageAccess) {
            TimelineNote(R.string.monitor_usage_access)
            UsageAccessRequest()
        }
    }
}

@Composable
private fun TimelineRow(
    entry: TimelineEntry,
    monitoring: Boolean,
    onApp: (String) -> Unit,
    onAccept: (TimelineEntry) -> Unit
) {
    val observation = entry.observation
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            Modifier.readTogether(),
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically
        ) {
            AccessIcon(
                if (observation.sensor == ObservedSensor.MICROPHONE) PermissionCategory.MICROPHONE else PermissionCategory.CAMERA,
                null, Modifier.size(22.dp)
            )
            Column {
                Text(stringResource(observation.sensor.title), style = MaterialTheme.typography.bodyLarge)
                Text(
                    observationTime(observation, monitoring),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Column(Modifier.padding(start = 34.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (entry.appLabel != null) {
                Text(
                    stringResource(R.string.timeline_on_screen, entry.appLabel),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            if (entry.accepted) TimelineNote(R.string.note_accepted) else NoteWithReason(entry)
            val name = observation.packageName
            if (name != null) FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LinkButton(onClick = { onApp(name) }) {
                    Text(stringResource(R.string.timeline_open_app))
                }
                if (entry.accepted || observation.note == ObservationNote.WORTH_A_LOOK) {
                    LinkButton(onClick = { onAccept(entry) }) {
                        Text(stringResource(if (entry.accepted) R.string.timeline_unaccept else R.string.timeline_accept))
                    }
                }
            }
        }
    }
    HorizontalDivider()
}

/** The expectation depends on the type of the app, so the type is always named with it. */
@Composable
private fun NoteWithReason(entry: TimelineEntry) {
    val note = entry.observation.note
    val type = entry.type.title
    val reason = sensorContext(entry.type, entry.observation.sensor)?.reason
    // The type may have changed since, for example with another default app. Its reason would then contradict the note.
    val explained = note == observationNote(entry.observation.sensor, ScreenAppFacts(hasPermission = true, entry.type))
    Text(
        if (explained && type != null && reason != null) stringResource(R.string.context_type, stringResource(type)) + " " + stringResource(reason)
        else stringResource(note.text),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun CommunicationRow(summary: String, onNetwork: () -> Unit) {
    val title = NetworkFeature.title ?: return
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onNetwork).padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AccessIcon(PermissionCategory.NETWORK, null, Modifier.size(22.dp))
        Column {
            Text(stringResource(title), style = MaterialTheme.typography.bodyLarge)
            Text(
                summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
    HorizontalDivider()
}

@Composable
private fun observationTime(observation: Observation, monitoring: Boolean): String {
    val zone = ZoneId.systemDefault()
    val start = Instant.ofEpochMilli(observation.startedAt).atZone(zone).format(timeFormatter)
    val end = observation.endedAt
    return when {
        end != null -> {
            val seconds = ((end - observation.startedAt) / 1000).coerceAtLeast(1)
            if (seconds < 60) stringResource(R.string.timeline_seconds, start, seconds.toInt())
            else stringResource(R.string.timeline_minutes, start, (seconds / 60).toInt())
        }
        monitoring && observation.open -> stringResource(R.string.timeline_ongoing, start)
        else -> stringResource(R.string.timeline_end_unknown, start)
    }
}

/** One observation in the detail of the app that was on screen. */
@Composable
internal fun ObservedRecord(observation: Observation, monitoring: Boolean) {
    val day = Instant.ofEpochMilli(observation.startedAt).atZone(ZoneId.systemDefault()).format(dayFormatter)
    Column(Modifier.readTogether()) {
        Text(stringResource(observation.sensor.title), style = MaterialTheme.typography.bodyMedium)
        Text(
            day + " " + observationTime(observation, monitoring),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TimelineNote(label: Int, modifier: Modifier = Modifier) {
    Text(
        stringResource(label), modifier,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** Observations made while one app was on screen, newest first. Null until they are read. */
@Composable
internal fun rememberAppObservations(packageName: String?): AppObservations? {
    val context = LocalContext.current
    val store = remember { ObservationStore.get(context) }
    val revision by store.revision.collectAsState()
    val observations by produceState<AppObservations?>(null, packageName, revision) {
        value = packageName?.let {
            withContext(Dispatchers.IO) {
                val recent = store.recent(System.currentTimeMillis(), it)
                AppObservations(
                    store.runningSince != null, recent,
                    recent.orEmpty().groupingBy { observation -> observation.sensor.category }.eachCount()
                )
            }
        }
    }
    return observations
}

/** Null records mean that they could not be read. */
internal data class AppObservations(
    val monitoring: Boolean, val records: List<Observation>?, val byAccess: Map<PermissionCategory, Int> = emptyMap()
) {
    val count = records?.size
    val recent = records.orEmpty()
}

private val czech = Locale.forLanguageTag("cs")
private val dayFormatter = DateTimeFormatter.ofPattern("EEEE d. M.", czech)
private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", czech)
