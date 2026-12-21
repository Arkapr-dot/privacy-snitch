package com.privacysnitch.app

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
internal fun PermissionReport(
    result: Result<AppPermissionReport>?,
    onBack: () -> Unit,
    modifier: Modifier,
    publisherFindings: List<PublisherFinding>,
    accessEvidence: List<AccessEvidence>
) {
    val report = result?.getOrNull()
    var showOther by rememberSaveable { mutableStateOf(false) }
    var showPublisher by rememberSaveable { mutableStateOf(false) }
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
                        item(key = "detail_sections") {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = !showPublisher,
                                    onClick = { showPublisher = false },
                                    label = { Text(stringResource(R.string.phone_access_title)) },
                                    modifier = Modifier.weight(1f)
                                )
                                FilterChip(
                                    selected = showPublisher,
                                    onClick = { showPublisher = true },
                                    label = { Text(stringResource(R.string.publisher_claims)) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        if (showPublisher) {
                            if (publisherFindings.isEmpty()) {
                                item {
                                    Text(stringResource(R.string.scan_no_publisher), Modifier.padding(20.dp))
                                }
                            } else {
                                items(publisherFindings) { finding -> PublisherFindingRow(finding) }
                            }
                        } else {
                            if (groups.isEmpty()) {
                                item {
                                    Text(stringResource(R.string.phone_access_none), Modifier.padding(20.dp))
                                }
                            }
                            for ((method, categories) in groups) {
                                item(key = "method:${method.name}") {
                                    Text(
                                        stringResource(method.title),
                                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp)
                                            .semantics { heading() },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                items(categories, key = { "permissions:${method.name}:${it.key.name}" }) { (category, entries) ->
                                    PermissionGroup(category, entries, report.review, accessEvidence)
                                }
                            }
                            if (report.permissions.any { it.granted == false }) {
                                item(key = "show_other_permissions") {
                                    TextButton(
                                        onClick = { showOther = !showOther },
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    ) {
                                        val action = if (showOther) R.string.phone_access_hide_all
                                            else R.string.phone_access_show_all
                                        Text(stringResource(action))
                                    }
                                }
                            }
                            report.uid?.let { uid -> item(key = "data_usage") { DataUsageSection(uid) } }
                            item(key = "app_settings") { OpenAppSettings(report.app.packageName) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OpenAppSettings(packageName: String) {
    val context = LocalContext.current
    var failed by remember(packageName) { mutableStateOf(false) }
    Column(Modifier.padding(horizontal = 12.dp)) {
        TextButton(onClick = {
            failed = try {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
                )
                false
            } catch (_: ActivityNotFoundException) {
                true
            } catch (_: SecurityException) {
                true
            }
        }) {
            Text(stringResource(R.string.phone_access_settings))
        }
        if (failed) Text(stringResource(R.string.phone_access_settings_error))
    }
}

@Composable
private fun AppHeader(report: AppPermissionReport) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val icon = remember(report.icon) { report.icon.asImageBitmap() }
        Image(bitmap = icon, contentDescription = null, modifier = Modifier.size(56.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(report.app.label, style = MaterialTheme.typography.headlineSmall)
            Text(
                report.app.packageName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
