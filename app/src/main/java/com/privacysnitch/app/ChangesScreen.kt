package com.privacysnitch.app

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Null [changes] mean that they could not be read. */
internal data class ChangesState(val dailyCheck: Boolean, val changes: List<AppChange>?, val notificationsOff: Boolean = false)

@Composable
internal fun rememberChanges(): ChangesState? {
    val context = LocalContext.current
    val store = remember { ChangeStore.get(context) }
    val revision by store.revision.collectAsState()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val state by produceState<ChangesState?>(null, revision, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            value = withContext(Dispatchers.IO) {
                ChangesState(store.dailyCheck, store.recent(System.currentTimeMillis()), context.notificationsOff())
            }
        }
    }
    return state
}

@Composable
internal fun ChangesScreen(modifier: Modifier, onBack: () -> Unit, onApp: (String) -> Unit) {
    val context = LocalContext.current
    val store = remember { ChangeStore.get(context) }
    val scope = rememberCoroutineScope()
    val state = rememberChanges()
    val newest = state?.changes?.firstOrNull()?.at
    LaunchedEffect(newest) {
        if (newest != null && newest > store.seenAt) store.markSeen(newest)
    }
    // The check works without the permission; only its notification stays hidden.
    val askForNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    var consent by rememberSaveable { mutableStateOf(false) }
    if (consent) ConsentDialog(
        R.string.daily_check,
        listOfNotNull(
            R.string.daily_check_consent_what, R.string.daily_check_consent_keep,
            R.string.consent_notifications.takeIf { Build.VERSION.SDK_INT >= 33 && context.notificationsOff() }
        ),
        onAgree = {
            consent = false
            store.dailyCheck = true
            DailyCheckJob.schedule(context)
            if (Build.VERSION.SDK_INT >= 33) askForNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        },
        onDismiss = { consent = false }
    )
    ChangesContent(
        state, modifier, onBack, onApp,
        onDailyCheck = { on ->
            if (on) consent = true else {
                store.dailyCheck = false
                DailyCheckJob.cancel(context)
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
internal fun ChangesContent(
    state: ChangesState?,
    modifier: Modifier,
    onBack: () -> Unit,
    onApp: (String) -> Unit,
    onDailyCheck: (Boolean) -> Unit,
    onClear: () -> Unit
) {
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    if (confirmClear) ClearDialog(
        R.string.changes_clear, R.string.changes_clear_text,
        onClear = { confirmClear = false; onClear() }, onDismiss = { confirmClear = false }
    )
    val checks = remember(state) { state?.changes.orEmpty().groupBy { it.at } }
    Page(stringResource(R.string.changes_title), modifier) {
        Column {
            ScreenHeader(stringResource(R.string.changes_title), onBack)
            if (state == null) {
                Text(stringResource(R.string.permission_loading), Modifier.padding(pagePadding(top = 20.dp)))
                return@Column
            }
            LazyColumn(contentPadding = pagePadding()) {
                item(key = "daily") {
                    DailyCheckSwitch(state.dailyCheck, onDailyCheck)
                    if (state.dailyCheck && state.notificationsOff) NotificationsOff(R.string.daily_check_notifications_off)
                }
                if (checks.isEmpty()) item(key = "empty") {
                    ChangeNote(
                        if (state.changes == null) R.string.records_unreadable else R.string.changes_empty,
                        Modifier.padding(vertical = 16.dp)
                    )
                }
                for ((at, changes) in checks) {
                    item(key = "check:$at") {
                        Text(
                            stringResource(
                                R.string.changes_check, Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).format(scanDateFormatter)
                            ),
                            modifier = Modifier.padding(top = 16.dp, bottom = 4.dp).semantics { heading() },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    items(changes, key = { "${it.at}:${it.packageName}:${it.kind}" }) { ChangeRow(it, onApp) }
                }
                if (checks.isNotEmpty()) item(key = "clear") {
                    LinkButton(onClick = { confirmClear = true }) {
                        Text(stringResource(R.string.changes_clear))
                    }
                }
                item(key = "limits") { ChangeNote(R.string.changes_limits, Modifier.padding(top = 12.dp)) }
            }
        }
    }
}

@Composable
private fun DailyCheckSwitch(on: Boolean, onChange: (Boolean) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            Modifier.fillMaxWidth().toggleable(value = on, role = Role.Switch, onValueChange = onChange).padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.daily_check), style = MaterialTheme.typography.titleMedium)
                ChangeNote(if (on) R.string.home_on else R.string.monitor_off)
            }
            Switch(checked = on, onCheckedChange = null)
        }
        ChangeNote(R.string.daily_check_text)
    }
}

@Composable
private fun ChangeRow(change: AppChange, onApp: (String) -> Unit) {
    val app = AnalyzableApp(change.packageName, change.label)
    AppListRow(app, onClick = if (change.kind == ChangeKind.GONE) null else ({ onApp(change.packageName) })) {
        Text(stringResource(change.kind.title), style = MaterialTheme.typography.bodyMedium)
        val access = change.marks.mapNotNull(::markTitle).map { stringResource(it) }.joinToString()
        if (access.isNotEmpty()) {
            Text(
                if (change.kind == ChangeKind.INSTALLED) stringResource(R.string.change_with_access, access) else access,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ChangeNote(label: Int, modifier: Modifier = Modifier) {
    Text(
        stringResource(label), modifier,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
