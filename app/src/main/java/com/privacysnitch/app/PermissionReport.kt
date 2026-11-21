package com.privacysnitch.app

import android.Manifest.permission
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

internal val DetailColors = lightColorScheme(
    primary = Color(0xFF31645F),
    secondary = Color(0xFF31645F),
    secondaryContainer = Color(0xFFD8EBE5),
    onSecondaryContainer = Color(0xFF204F48),
    surface = Color(0xFFFAFAF7),
    onSurface = Color(0xFF202A29),
    onSurfaceVariant = Color(0xFF4F5D5B),
    surfaceContainer = Color(0xFFEEF2EF),
    outlineVariant = Color(0xFFD9E1DE)
)

@Composable
internal fun PermissionReport(
    result: Result<AppPermissionReport>?,
    onBack: () -> Unit,
    modifier: Modifier,
    publisherFindings: List<PublisherFinding>,
    accessEvidence: List<AccessEvidence>
) {
    val report = result?.getOrNull()
    var activeCategory by rememberSaveable { mutableStateOf<PermissionCategory?>(null) }
    var showGrantedSheet by rememberSaveable { mutableStateOf(true) }
    var showOther by rememberSaveable { mutableStateOf(false) }
    var showPublisher by rememberSaveable { mutableStateOf(false) }
    val groups = remember(report) {
        report?.permissions.orEmpty().groupBy {
            it.explanation?.category?.takeIf { category -> category in featuredAccessCategories }
                ?: PermissionCategory.OTHER
        }
    }
    val grantedGroups = remember(groups) { groups.visiblePermissions { it.granted == true } }
    val otherGroups = remember(groups) { groups.visiblePermissions { it.granted != true } }

    MaterialTheme(colorScheme = DetailColors) {
        val category = activeCategory
        if (category != null) {
            val visible = if (showGrantedSheet) grantedGroups else otherGroups
            val entries = visible[category].orEmpty()
            if (entries.isNotEmpty()) {
                val scope = if (showGrantedSheet) preciseAccessLabel(category, groups.getValue(category)) else null
                AccessSheet(
                    category, entries, scope, accessEvidence,
                    onDismiss = { activeCategory = null }
                )
            }
        }

        Surface(modifier.fillMaxSize()) {
            Column {
                PublisherBackButton(onBack)
                LazyColumn(contentPadding = PaddingValues(bottom = 20.dp)) {
                    when {
                        result == null -> item {
                            Text(stringResource(R.string.permission_loading), Modifier.padding(20.dp))
                        }
                        report == null -> item {
                            Text(stringResource(R.string.phone_access_unknown), Modifier.padding(20.dp))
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
                                if (grantedGroups.isEmpty()) {
                                    item {
                                        val unknown = otherGroups.values.any { rows -> rows.any { it.granted == null } }
                                        val message = if (unknown) R.string.phone_access_unknown
                                            else R.string.phone_access_none
                                        Text(stringResource(message), Modifier.padding(20.dp))
                                    }
                                }
                                if (grantedGroups.isNotEmpty()) {
                                    item(key = "allowed_grid") {
                                        AccessGrid(grantedGroups.keys) {
                                            showGrantedSheet = true
                                            activeCategory = it
                                        }
                                    }
                                }
                                if (otherGroups.isNotEmpty()) {
                                    item(key = "show_other_permissions") {
                                        TextButton(
                                            onClick = { showOther = !showOther },
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                        ) {
                                            val action = if (showOther) R.string.phone_access_hide_all
                                                else R.string.phone_access_show_all
                                            Text(stringResource(action))
                                        }
                                    }
                                    if (showOther) {
                                        item(key = "other_grid") {
                                            AccessGrid(otherGroups.keys) {
                                                showGrantedSheet = false
                                                activeCategory = it
                                            }
                                        }
                                    }
                                }
                                item(key = "app_settings") { OpenAppSettings(report.app.packageName) }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun Map<PermissionCategory, List<ReportedPermission>>.visiblePermissions(
    predicate: (ReportedPermission) -> Boolean
): Map<PermissionCategory, List<ReportedPermission>> =
    mapValues { (_, permissions) -> permissions.filter(predicate) }.filterValues { it.isNotEmpty() }

@Composable
private fun AccessGrid(categories: Set<PermissionCategory>, onSelect: (PermissionCategory) -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        for (category in PermissionCategory.entries) {
            if (category !in categories) continue
            OutlinedCard(onClick = { onSelect(category) }, modifier = Modifier.width(104.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 74.dp).padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
                ) {
                    AccessIcon(category, description = null, modifier = Modifier.size(24.dp))
                    Text(
                        stringResource(category.title),
                        style = MaterialTheme.typography.labelMedium,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccessSheet(
    category: PermissionCategory,
    permissions: List<ReportedPermission>,
    scopeLabel: Int?,
    evidence: List<AccessEvidence>,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 20.dp)
        ) {
            item {
                Text(
                    stringResource(category.title),
                    modifier = Modifier.padding(horizontal = 20.dp).semantics { heading() },
                    style = MaterialTheme.typography.headlineSmall
                )
                AccessSectionLabel(R.string.phone_access_local)
                if (scopeLabel != null) {
                    Text(
                        stringResource(scopeLabel),
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            items(permissions, key = { it.name }) { permission -> PermissionRow(permission) }
            item {
                AccessSectionLabel(R.string.phone_access_publisher)
                val matchingEvidence = evidence.filter { source ->
                    permissions.any { it.name in source.permissions }
                }
                Column(
                    Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (matchingEvidence.isEmpty()) Text(stringResource(R.string.phone_access_no_evidence))
                    for (entry in matchingEvidence) {
                        Text(stringResource(entry.explanation))
                        PublisherSourceDetails(entry.source)
                    }
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.scan_close)) }
                }
            }
        }
    }
}

private fun preciseAccessLabel(category: PermissionCategory, permissions: List<ReportedPermission>): Int? {
    val allowed = permissions.filter { it.granted == true }.map { it.name }.toSet()
    val uncertain = permissions.filter { it.granted == null }.map { it.name }.toSet()
    return when {
        category == PermissionCategory.LOCATION && permission.ACCESS_COARSE_LOCATION in allowed &&
            permission.ACCESS_FINE_LOCATION !in allowed && permission.ACCESS_FINE_LOCATION !in uncertain ->
            R.string.phone_access_approximate
        category == PermissionCategory.MEDIA && permission.READ_MEDIA_VISUAL_USER_SELECTED in allowed &&
            setOf(permission.READ_MEDIA_IMAGES, permission.READ_MEDIA_VIDEO, permission.READ_EXTERNAL_STORAGE)
                .none { it in allowed || it in uncertain } ->
            R.string.phone_access_selected
        else -> null
    }
}

@Composable
private fun AccessSectionLabel(title: Int) {
    Text(
        stringResource(title),
        modifier = Modifier.padding(start = 24.dp, end = 20.dp, top = 10.dp).semantics { heading() },
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary
    )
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

@Composable
internal fun BackArrow() {
    val color = MaterialTheme.colorScheme.primary
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(Modifier.size(24.dp)) {
        rotate(if (rtl) 180f else 0f) {
            val unit = size.width / 24f
            val arrow = Path().apply {
                moveTo(12 * unit, 5 * unit)
                lineTo(5 * unit, 12 * unit)
                lineTo(12 * unit, 19 * unit)
            }
            drawPath(arrow, color, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawLine(color, Offset(5 * unit, 12 * unit), Offset(19 * unit, 12 * unit), 2.dp.toPx(), StrokeCap.Round)
        }
    }
}

@Composable
private fun PermissionRow(permission: ReportedPermission) {
    val origin = if (permission.implicit) R.string.permission_implicit else R.string.permission_requested
    val status = when (permission.granted) {
        true -> R.string.permission_granted
        false -> R.string.permission_denied
        null -> R.string.permission_status_unavailable
    }
    val title = permission.explanation?.let { stringResource(it.title) }
        ?: permission.systemLabel
        ?: stringResource(R.string.permission_unknown_title)
    val description = permission.explanation?.let { stringResource(it.description) }
        ?: permission.systemDescription
        ?: stringResource(R.string.permission_description_unavailable)
    var showDetails by rememberSaveable { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.permission_status_line, stringResource(origin), stringResource(status)))
            Text(description, style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = { showDetails = !showDetails }) {
                val action = if (showDetails) R.string.permission_hide_details else R.string.permission_show_details
                Text(stringResource(action))
            }
            if (showDetails) {
                Text(permission.name, style = MaterialTheme.typography.bodySmall)
                val source = when {
                    permission.explanation != null -> R.string.permission_catalog_source
                    permission.systemDescription != null -> R.string.permission_system_description_source
                    else -> null
                }
                if (source != null) {
                    Text(stringResource(source), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
