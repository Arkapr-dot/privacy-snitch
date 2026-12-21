package com.privacysnitch.app

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.VpnService
import android.os.Build
import android.os.Process
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val DOMAINS_SHOWN = 8

/** One app or system part and the domains it asked for. */
internal data class DomainOwner(
    val key: String?,
    val label: String,
    val packageName: String?,
    val domains: List<DomainLookups>
)

internal data class NetworkState(
    val runningSince: Long?,
    val supported: Boolean,
    val privateDns: Boolean,
    /** Null when the records could not be read. */
    val owners: List<DomainOwner>?
)

/** Groups questions by owner, the most active first. */
internal fun domainOwners(lookups: List<DomainLookups>, label: (String?) -> String): List<DomainOwner> =
    lookups.groupBy { it.owner }.map { (key, domains) ->
        DomainOwner(key, label(key), key?.takeUnless { it.startsWith("uid:") }, domains)
    }.sortedByDescending { owner -> owner.domains.sumOf { it.count } }

private fun Context.readNetwork(store: DomainStore) = NetworkState(
    runningSince = store.runningSince,
    supported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q,
    privateDns = usesPrivateDnsProvider(),
    owners = store.recent(System.currentTimeMillis())?.let { lookups -> domainOwners(lookups) { ownerLabel(it) } }
)

/** With a chosen provider, monitoring would cut the phone off the internet. */
internal fun Context.usesPrivateDnsProvider(): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
    val manager = getSystemService(ConnectivityManager::class.java)
    return manager.getLinkProperties(manager.activeNetwork)?.privateDnsServerName != null
}

private fun Context.ownerLabel(key: String?): String {
    if (key == null) return getString(R.string.owner_unknown)
    if (!key.startsWith("uid:")) return packageManager.appLabel(key)
    val uid = key.removePrefix("uid:").toInt()
    return when (uid) {
        Process.SYSTEM_UID -> getString(R.string.owner_system)
        else -> {
            val packages = packageManager.getPackagesForUid(uid).orEmpty()
            when {
                packages.isNotEmpty() -> getString(R.string.owner_shared, packageManager.appLabel(packages.min()))
                appId(uid) >= Process.FIRST_APPLICATION_UID -> getString(R.string.owner_hidden)
                else -> getString(R.string.owner_other, uid)
            }
        }
    }
}

@Composable
internal fun NetworkScreen(modifier: Modifier, onBack: () -> Unit, onApp: (String) -> Unit) {
    val context = LocalContext.current
    val store = remember { DomainStore.get(context) }
    val revision by store.revision.collectAsState()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val scope = rememberCoroutineScope()
    val state by produceState<NetworkState?>(null, revision, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            value = withContext(Dispatchers.IO) { context.readNetwork(store) }
        }
    }
    var consent by rememberSaveable { mutableStateOf(false) }
    // Monitoring works without the permission; only its notification stays hidden.
    val askForNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val turnOn = {
        if (Build.VERSION.SDK_INT >= 29) DomainMonitorService.start(context)
        if (Build.VERSION.SDK_INT >= 33) askForNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    val androidConsent = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) turnOn()
    }
    if (consent) ConsentDialog(
        R.string.domains_switch,
        listOf(R.string.domains_consent_what, R.string.domains_consent_vpn, R.string.domains_consent_keep),
        onAgree = {
            consent = false
            val request = VpnService.prepare(context)
            if (request != null) androidConsent.launch(request) else turnOn()
        },
        onDismiss = { consent = false }
    )
    NetworkContent(
        state, modifier, onBack, onApp,
        onEnabled = { enabled ->
            if (enabled) consent = true else if (Build.VERSION.SDK_INT >= 29) DomainMonitorService.stop(context)
        },
        onClear = {
            scope.launch {
                if (!withContext(Dispatchers.IO) { store.clear() }) context.showNotice(R.string.records_not_cleared)
            }
        }
    )
}

@Composable
internal fun NetworkContent(
    state: NetworkState?,
    modifier: Modifier,
    onBack: () -> Unit,
    onApp: (String) -> Unit,
    onEnabled: (Boolean) -> Unit,
    onClear: () -> Unit
) {
    var opened by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    if (confirmClear) ClearDialog(
        R.string.domains_clear, R.string.domains_clear_text,
        onClear = { confirmClear = false; onClear() }, onDismiss = { confirmClear = false }
    )
    Surface(modifier.fillMaxSize(), color = Color.White) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ScreenBackButton(onBack)
                Text(
                    stringResource(R.string.network_title),
                    modifier = Modifier.padding(end = 20.dp).semantics { heading() },
                    style = MaterialTheme.typography.headlineSmall
                )
            }
            if (state == null) {
                Text(stringResource(R.string.permission_loading), Modifier.padding(20.dp))
                return@Column
            }
            LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)) {
                item(key = "switch") { DomainSwitch(state, onEnabled) }
                item(key = "title") {
                    Text(
                        stringResource(R.string.network_owners),
                        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp).semantics { heading() },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (state.owners.isNullOrEmpty()) item(key = "empty") {
                    NetworkNote(if (state.owners == null) R.string.records_unreadable else R.string.network_empty)
                }
                items(state.owners.orEmpty(), key = { it.key ?: "unknown" }) { owner ->
                    val id = owner.key ?: "unknown"
                    OwnerRow(owner, opened == id, { opened = if (opened == id) null else id }, onApp)
                }
                if (!state.owners.isNullOrEmpty()) item(key = "clear") {
                    TextButton(onClick = { confirmClear = true }, contentPadding = PaddingValues(0.dp)) {
                        Text(stringResource(R.string.domains_clear))
                    }
                }
                item(key = "limits") {
                    Column(Modifier.padding(top = 12.dp)) { NetworkNote(R.string.domains_limits) }
                }
            }
        }
    }
}

@Composable
private fun DomainSwitch(state: NetworkState, onEnabled: (Boolean) -> Unit) {
    val on = state.runningSince != null
    val available = on || state.supported && !state.privateDns
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            Modifier.fillMaxWidth()
                .toggleable(value = on, enabled = available, role = Role.Switch, onValueChange = onEnabled)
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.domains_switch), style = MaterialTheme.typography.titleMedium)
                Text(
                    when {
                        !state.supported -> stringResource(R.string.domains_unsupported)
                        state.runningSince != null -> stringResource(
                            R.string.monitor_running,
                            Instant.ofEpochMilli(state.runningSince).atZone(ZoneId.systemDefault()).format(scanDateFormatter)
                        )
                        else -> stringResource(R.string.monitor_off)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = on, onCheckedChange = null, enabled = available)
        }
        NetworkNote(R.string.domains_explanation)
        if (state.privateDns) NetworkNote(R.string.domains_private_dns)
        if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) NetworkNote(R.string.domains_android_10)
    }
}

@Composable
private fun OwnerRow(owner: DomainOwner, expanded: Boolean, onToggle: () -> Unit, onApp: (String) -> Unit) {
    Column {
        ExpandableRow(expanded, onToggle) {
            Column(Modifier.weight(1f).padding(vertical = 4.dp)) {
                Text(owner.label, style = MaterialTheme.typography.bodyLarge)
                Text(
                    stringResource(R.string.domains_count, owner.domains.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (expanded) Column(Modifier.padding(start = 14.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            DomainList(owner.domains)
            if (owner.packageName != null) TextButton(
                onClick = { onApp(owner.packageName) }, contentPadding = PaddingValues(0.dp)
            ) { Text(stringResource(R.string.timeline_open_app)) }
        }
        HorizontalDivider()
    }
}

@Composable
private fun DomainList(domains: List<DomainLookups>) {
    var all by rememberSaveable { mutableStateOf(false) }
    for (lookup in if (all) domains else domains.take(DOMAINS_SHOWN)) {
        val service = knownService(lookup.domain)
        Column(Modifier.padding(vertical = 2.dp)) {
            Text(lookup.domain, style = MaterialTheme.typography.bodyMedium)
            val times = stringResource(R.string.domains_times, lookup.count)
            Text(
                if (service == null) times
                else times + " · " + stringResource(R.string.domains_service, service.operator, stringResource(service.kind.title)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
    if (domains.size > DOMAINS_SHOWN) Text(
        stringResource(if (all) R.string.domains_less else R.string.domains_more, domains.size),
        Modifier.clickable(role = Role.Button) { all = !all }.padding(vertical = 12.dp),
        color = MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.labelLarge
    )
}

/** Domains of one app inside its Sent layer. */
@Composable
internal fun AppDomains(packageName: String, uid: Int?, findings: List<PublisherFinding>) {
    val context = LocalContext.current
    val store = remember { DomainStore.get(context) }
    val revision by store.revision.collectAsState()
    val state by produceState<AppDomainsState?>(null, packageName, uid, findings, revision) {
        value = withContext(Dispatchers.IO) {
            val owner = uid?.let(context.packageManager::ownerKey) ?: packageName
            val lookups = store.recent(System.currentTimeMillis())?.filter { it.owner == owner }
            val shared = owner != packageName
            AppDomainsState(
                lookups, monitoring = store.runningSince != null, shared,
                // Questions of a shared account may come from another app.
                comparison = if (shared || lookups == null) null else compareAds(lookups, findings, context.opensAnyWeb(packageName))
            )
        }
    }
    state?.let { AppDomainsContent(it) }
}

internal data class AppDomainsState(
    /** Null when the records could not be read. */
    val lookups: List<DomainLookups>?,
    val monitoring: Boolean,
    val shared: Boolean,
    val comparison: AdComparison?
)

/** True for browsers and other apps that offer to open a link to any site. */
private fun Context.opensAnyWeb(packageName: String): Boolean {
    val link = Intent(Intent.ACTION_VIEW, "https://example.com".toUri())
        .addCategory(Intent.CATEGORY_BROWSABLE)
        .setPackage(packageName)
    return packageManager.queryIntentActivities(link, PackageManager.MATCH_ALL).isNotEmpty()
}

@Composable
internal fun AppDomainsContent(state: AppDomainsState) {
    Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            stringResource(R.string.domains_title),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        if (state.lookups == null) {
            NetworkNote(R.string.records_unreadable)
        } else if (state.lookups.isEmpty()) {
            NetworkNote(if (state.monitoring) R.string.domains_none_running else R.string.domains_none)
        } else {
            DomainList(state.lookups)
            if (state.shared) NetworkNote(R.string.domains_shared)
            state.comparison?.let {
                Text(stringResource(R.string.compare_title), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(it.text), style = MaterialTheme.typography.bodyMedium)
            }
            NetworkNote(R.string.domains_limits)
        }
    }
}

@Composable
private fun NetworkNote(label: Int) {
    Text(
        stringResource(label),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
