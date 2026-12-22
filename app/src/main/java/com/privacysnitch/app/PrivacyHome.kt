package com.privacysnitch.app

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
internal fun PrivacyHome(
    overview: PrivacyOverview?,
    scanStatus: ScanStatus,
    onScan: () -> Unit,
    modifier: Modifier,
    onFilter: (PublisherCategory) -> Unit,
    onAll: () -> Unit,
    onAccessGroup: (HomeAccessGroup) -> Unit,
    onPermissions: () -> Unit,
    onPhoneSystem: () -> Unit,
    onDataOverview: () -> Unit,
    onTimeline: () -> Unit,
    onNetwork: () -> Unit,
    onSharing: () -> Unit,
    onPolicy: () -> Unit,
    onApp: (String) -> Unit
) {
    var showHow by rememberSaveable { mutableStateOf(false) }
    if (showHow) ScanExplanation { showHow = false }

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
            item(key = "home_scan") { ScanSummary(scanStatus, onScan) }
            item(key = "home_chart") {
                HomeHeading(R.string.home_chart_title)
                PermissionOverviewChart(snapshot?.reviews, onAccessGroup)
            }
            item(key = "home_actions") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onPermissions) {
                        Text(stringResource(R.string.publisher_phone_permissions))
                    }
                    TextButton(onClick = onPhoneSystem) {
                        Text(stringResource(R.string.phone_system_title))
                    }
                    TextButton(onClick = onDataOverview) {
                        Text(stringResource(R.string.data_overview_title))
                    }
                    TextButton(onClick = onTimeline) {
                        Text(stringResource(R.string.timeline_title))
                    }
                    NetworkFeature.title?.let { title ->
                        TextButton(onClick = onNetwork) { Text(stringResource(title)) }
                    }
                    TextButton(onClick = onSharing) {
                        Text(stringResource(R.string.sharing_title))
                    }
                }
            }
            if (snapshot != null && snapshot.reviews.isNotEmpty()) {
                item(key = "home_apps") { HomeHeading(R.string.home_apps) }
                // The snapshot already provides alphabetical order.
                items(snapshot.reviews.take(3), key = { it.app.packageName }) { review ->
                    AppListRow(review.app, onClick = { onApp(review.app.packageName) }) {
                        Text(
                            stringResource(review.homeAccessGroup().label),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            item(key = "home_all_apps") {
                TextButton(onClick = onAll) { Text(stringResource(R.string.home_show_all)) }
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
        pluralStringResource(R.plurals.home_category_matches, count, count)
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
