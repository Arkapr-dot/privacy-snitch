package com.privacysnitch.app

import android.content.pm.PackageManager
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.ZoneId

@Composable
internal fun PermissionReport(
    result: Result<AppPermissionReport>?,
    onBack: () -> Unit,
    modifier: Modifier,
    publisherFindings: List<PublisherFinding>,
    accessEvidence: List<AccessEvidence>,
    dataDeclarations: List<DataDeclaration>
) {
    val report = result?.getOrNull()
    var showOther by rememberSaveable { mutableStateOf(false) }
    var openLayer by rememberSaveable { mutableStateOf<EvidenceLayer?>(EvidenceLayer.ALLOWED) }
    val measured = rememberDataUsage(report?.uid, report?.sharedUid == true)
    val observed = rememberAppObservations(report?.app?.packageName)
    var showSharing by rememberSaveable { mutableStateOf(false) }
    val sdks = rememberEmbeddedSdks(report?.app, showSharing)
    val usage = if (report != null && report.uid == null) DataUsageState.Failed else measured
    val connections = remember(report, observed) {
        if (report == null) emptyList() else accessConnections(
            report.review, dataDeclarations, accessEvidence,
            hasPublisherSources(report.app.packageName), observed?.byAccess.orEmpty()
        )
    }
    val denied = remember(report) { report?.let { declaredButDenied(it.review, dataDeclarations) }.orEmpty() }
    val groups = remember(report, showOther) {
        report?.permissions.orEmpty()
            .filter { showOther || it.granted != false }
            .groupBy { it.grantMethod }
            .toSortedMap()
            .mapValues { (_, permissions) ->
                permissions.groupBy { it.detailGroup() }.toSortedMap().entries.toList()
            }
    }

    Surface(modifier.fillMaxSize(), color = Color.White) {
        Column {
            ScreenBackButton(onBack)
            LazyColumn(contentPadding = PaddingValues(bottom = 20.dp)) {
                when {
                    result == null -> item {
                        Text(stringResource(R.string.permission_loading), Modifier.padding(20.dp))
                    }
                    report == null -> item {
                        val message = if (result.exceptionOrNull() is PackageManager.NameNotFoundException)
                            R.string.phone_app_unavailable else R.string.phone_access_unknown
                        Text(stringResource(message), Modifier.padding(20.dp))
                    }
                    else -> {
                        item(key = "app_header") { AppHeader(report) }
                        if (connections.isNotEmpty() || denied.isNotEmpty()) item(key = "connections") {
                            AccessConnections(report.review.type, connections, denied)
                        }
                        for (layer in EvidenceLayer.entries) {
                            val expanded = openLayer == layer
                            item(key = "layer:${layer.name}") {
                                EvidenceLayerHeader(
                                    layer, layerSummary(layer, report, publisherFindings.size + accessEvidence.size + dataDeclarations.size, usage, observed),
                                    expanded, onClick = { openLayer = if (expanded) null else layer }
                                )
                            }
                            if (expanded) when (layer) {
                                EvidenceLayer.DECLARED -> {
                                    if (publisherFindings.isEmpty() && accessEvidence.isEmpty() && dataDeclarations.isEmpty()) item {
                                        Text(stringResource(R.string.scan_no_publisher), Modifier.padding(20.dp))
                                    }
                                    items(publisherFindings) { PublisherFindingRow(it) }
                                    items(accessEvidence) { AccessEvidenceRow(it) }
                                    items(dataDeclarations) { DataDeclarationRow(it) }
                                }
                                EvidenceLayer.ALLOWED -> allowedLayer(
                                    report, groups, accessEvidence, showOther, onShowOther = { showOther = !showOther }
                                )
                                EvidenceLayer.OBSERVED -> item {
                                    ObservedAccess(observed, Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
                                }
                                EvidenceLayer.SENT -> item {
                                    DataUsageContent(usage)
                                    NetworkFeature.AppSection(report.app.packageName, report.uid, publisherFindings)
                                }
                            }
                        }
                        item(key = "sharing") {
                            ServerSharingHeader(sdks, showSharing, onClick = { showSharing = !showSharing })
                            if (showSharing) ServerSharingContent(report, sdks)
                        }
                        item(key = "app_settings") {
                            Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                                SettingsLink(
                                    R.string.phone_access_settings, Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    report.app.packageName
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private typealias PermissionGroups = Map<PermissionGrantMethod, List<Map.Entry<PermissionCategory, List<ReportedPermission>>>>

private fun LazyListScope.allowedLayer(
    report: AppPermissionReport,
    groups: PermissionGroups,
    accessEvidence: List<AccessEvidence>,
    showOther: Boolean,
    onShowOther: () -> Unit
) {
    item(key = "allowed_read") {
        val time = report.readAt.atZone(ZoneId.systemDefault()).format(scanDateFormatter)
        Text(
            stringResource(R.string.layer_allowed_read, time),
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    items(report.review.enabledServices(), key = { "service:${it.category.name}" }) { EnabledServiceRow(it) }
    if (groups.isEmpty()) {
        item { Text(stringResource(R.string.phone_access_none), Modifier.padding(20.dp)) }
    }
    for ((method, categories) in groups) {
        item(key = "method:${method.name}") {
            Text(
                stringResource(method.title),
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp)
                    .semantics { heading() },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        items(categories, key = { "permissions:${method.name}:${it.key.name}" }) { (category, entries) ->
            PermissionGroup(category, entries, report.review, accessEvidence)
        }
    }
    if (report.permissions.any { it.granted == false }) {
        item(key = "show_other_permissions") {
            TextButton(onClick = onShowOther, modifier = Modifier.padding(horizontal = 12.dp)) {
                Text(stringResource(if (showOther) R.string.phone_access_hide_all else R.string.phone_access_show_all))
            }
        }
    }
}

@Composable
private fun AppHeader(report: AppPermissionReport) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val icon = remember(report.icon) { report.icon?.asImageBitmap() }
        if (icon != null) Image(bitmap = icon, contentDescription = null, modifier = Modifier.size(56.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                report.app.label,
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                report.app.packageName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
