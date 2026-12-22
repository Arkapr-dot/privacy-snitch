package com.privacysnitch.app

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.core.content.edit

@Composable
internal fun PrivacyHome(
    overview: PrivacyOverview?,
    scanStatus: ScanStatus,
    onScan: () -> Unit,
    modifier: Modifier,
    onFilter: (PublisherCategory) -> Unit,
    onAll: () -> Unit,
    onAccessGroup: (HomeAccessGroup) -> Unit,
    onPhoneSystem: () -> Unit,
    onDataOverview: () -> Unit,
    onTimeline: () -> Unit,
    onNetwork: () -> Unit,
    onChanges: () -> Unit,
    onUnused: () -> Unit,
    onSharing: () -> Unit,
    onPolicy: () -> Unit,
    onApp: (String) -> Unit
) {
    var showHow by rememberSaveable { mutableStateOf(false) }
    if (showHow) ScanExplanation { showHow = false }

    val monitoring = rememberMonitoring()
    val changes = rememberChanges()
    val changeStore = ChangeStore.get(LocalContext.current)
    val newChanges = changes?.changes.orEmpty().count { it.at > changeStore.seenAt }
    val snapshot = scanStatus.snapshot
    Surface(modifier.fillMaxSize(), color = Color.White) {
        LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp)) {
            item(key = "home_title") {
                Text(
                    stringResource(R.string.home_title),
                    modifier = Modifier.padding(bottom = 16.dp).semantics { heading() },
                    style = MaterialTheme.typography.headlineSmall
                )
            }
            item(key = "home_intro") { Introduction() }
            item(key = "home_scan") { ScanSummary(scanStatus, onScan) }
            item(key = "home_chart") {
                HomeHeading(R.string.home_chart_title)
                PermissionOverviewChart(snapshot?.reviews, onAccessGroup)
            }
            if (snapshot != null) {
                val unclear = snapshot.reviews.filter { it.unclearAccess.isNotEmpty() }
                    .sortedByDescending { it.unclearAccess.size }
                item(key = "home_apps") {
                    HomeHeading(R.string.home_apps)
                    Text(
                        stringResource(if (unclear.isEmpty()) R.string.home_unclear_none else R.string.home_unclear_text),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(unclear.take(3), key = { it.app.packageName }) { review ->
                    AppListRow(review.app, onClick = { onApp(review.app.packageName) }) { UnclearAccess(review) }
                }
            }
            item(key = "home_all_apps") {
                TextButton(onClick = onAll, contentPadding = PaddingValues(0.dp)) { Text(stringResource(R.string.home_show_all)) }
            }
            item(key = "home_watching") {
                HomeHeading(R.string.home_watching)
                HomeLink(
                    R.string.changes_title, R.string.home_changes_text, null, onChanges,
                    news = if (newChanges > 0) stringResource(R.string.home_changes_new, newChanges) else null
                )
                HomeLink(R.string.timeline_title, R.string.home_timeline_text, monitoring.sensors, onTimeline)
                val networkTitle = NetworkFeature.title
                val networkSummary = NetworkFeature.summary
                if (networkTitle != null && networkSummary != null) {
                    HomeLink(networkTitle, networkSummary, monitoring.network, onNetwork)
                }
                HomeLink(R.string.data_overview_title, R.string.home_data_text, null, onDataOverview)
            }
            item(key = "home_more") {
                HomeHeading(R.string.home_more)
                HomeLink(R.string.unused_title, R.string.home_unused_text, null, onUnused)
                HomeLink(R.string.phone_system_title, R.string.home_system_text, null, onPhoneSystem)
                HomeLink(R.string.sharing_title, R.string.home_sharing_text, null, onSharing)
            }
            item(key = "home_publisher") {
                HomeHeading(R.string.home_publisher)
                if (snapshot != null) {
                    Text(
                        stringResource(R.string.home_sources, snapshot.withPublisherSources),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(PublisherCategory.entries, key = { it.name }) { category ->
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .clickable(role = Role.Button, onClick = { onFilter(category) })
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            stringResource(category.title),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            homeCoverageLabel(overview?.coverage(category)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            item(key = "home_explanation") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { showHow = true }) {
                        Text(stringResource(R.string.scan_how))
                    }
                    TextButton(onClick = onPolicy) {
                        Text(stringResource(R.string.privacy_policy_open))
                    }
                }
            }
        }
    }
}

/** Says once, on the first start, what the app is for. */
@Composable
private fun Introduction() {
    val context = LocalContext.current
    val settings = remember { context.getSharedPreferences("home", Context.MODE_PRIVATE) }
    var shown by remember { mutableStateOf(!settings.getBoolean("introduced", false)) }
    if (!shown) return
    Column(Modifier.padding(bottom = 12.dp)) {
        Text(stringResource(R.string.intro_text), style = MaterialTheme.typography.bodyMedium)
        TextButton(
            onClick = { settings.edit { putBoolean("introduced", true) }; shown = false },
            contentPadding = PaddingValues(0.dp)
        ) { Text(stringResource(R.string.intro_close)) }
    }
}

private data class Monitoring(val sensors: Boolean, val network: Boolean)

@Composable
private fun rememberMonitoring(): Monitoring {
    val context = LocalContext.current
    val observations = remember { ObservationStore.get(context) }
    // Reading the revisions repeats this when either monitoring starts or stops.
    val changes = listOf(observations.revision.collectAsState().value, NetworkFeature.revision())
    return remember(changes) { Monitoring(observations.runningSince != null, NetworkFeature.isRunning(context)) }
}

/** A feature with one line about what it answers. [on] is null for features without a switch. */
@Composable
private fun HomeLink(title: Int, text: Int, on: Boolean?, onClick: () -> Unit, news: String? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                stringResource(title),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                stringResource(text),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (news != null) Text(news, style = MaterialTheme.typography.labelLarge)
        }
        if (on != null) Text(
            stringResource(if (on) R.string.home_on else R.string.monitor_off),
            style = MaterialTheme.typography.labelMedium,
            color = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun HomeHeading(title: Int) {
    Text(
        stringResource(title),
        modifier = Modifier.padding(top = 20.dp, bottom = 8.dp).semantics { heading() },
        style = MaterialTheme.typography.titleMedium
    )
}

@Composable
private fun homeCoverageLabel(coverage: CategoryCoverage?): String {
    val count = coverage?.matches?.size ?: 0
    return if (count > 0 && count == coverage?.evaluatedCount) {
        stringResource(R.string.home_category_matches, count)
    } else {
        coverageLabel(coverage)
    }
}

@Composable
private fun ScanExplanation(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.scan_how)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(stringResource(R.string.scan_how_text))
                Text(stringResource(R.string.scan_how_catalog))
                Text(stringResource(R.string.scan_how_limits))
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.scan_close)) }
        }
    )
}
