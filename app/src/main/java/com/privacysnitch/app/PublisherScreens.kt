package com.privacysnitch.app

import android.icu.text.ListFormatter
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun PrivacyHome(
    overview: PrivacyOverview?,
    scanStatus: ScanStatus,
    onScan: () -> Unit,
    modifier: Modifier,
    onFilter: (PublisherCategory) -> Unit,
    onAll: () -> Unit,
    onPermissions: () -> Unit,
    onApp: (String) -> Unit
) {
    var showHow by rememberSaveable { mutableStateOf(false) }
    MaterialTheme(colorScheme = DetailColors) {
        if (showHow) ScanExplanation { showHow = false }
        Surface(modifier.fillMaxSize()) {
            LazyColumn(
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.padding(bottom = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(44.dp).background(
                                colorResource(R.color.privacy_logo_background), RoundedCornerShape(12.dp)
                            ),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painterResource(R.drawable.privacy_shush), contentDescription = null,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Text(
                            stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.semantics { heading() }
                        )
                    }
                }
                item {
                    ScanSummary(scanStatus, onScan)
                }
                items(PublisherCategory.entries.chunked(2)) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        for (category in pair) {
                            Card(
                                onClick = { onFilter(category) },
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                                )
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        stringResource(category.title),
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        coverageLabel(overview?.coverage(category)),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    Column(
                        modifier = Modifier.padding(top = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            stringResource(R.string.publisher_top),
                            modifier = Modifier.semantics { heading() },
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            stringResource(R.string.publisher_top_scope),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (overview != null && overview.topApps.isEmpty()) {
                    item { Text(stringResource(R.string.publisher_home_empty)) }
                }
                items(overview?.topApps.orEmpty(), key = { it.app.packageName }) { entry ->
                    PublisherAppRow(entry, onClick = { onApp(entry.app.packageName) })
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(onClick = onAll, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.scan_results))
                        }
                        OutlinedButton(onClick = onPermissions, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.publisher_phone_permissions))
                        }
                    }
                }
                item {
                    TextButton(onClick = { showHow = true }) {
                        Text(stringResource(R.string.scan_how))
                    }
                }
            }
        }
    }
}

@Composable
internal fun PublisherAppList(
    overview: PrivacyOverview?,
    category: PublisherCategory,
    loadFailed: Boolean,
    modifier: Modifier,
    onBack: () -> Unit,
    onApp: (String) -> Unit
) {
    MaterialTheme(colorScheme = DetailColors) {
        Surface(modifier.fillMaxSize()) {
            Column {
                PublisherBackButton(onBack)
                LazyColumn(contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 20.dp)) {
                    item {
                        Text(
                            stringResource(category.title),
                            style = MaterialTheme.typography.headlineSmall,
                            modifier = Modifier.padding(bottom = 8.dp).semantics { heading() }
                        )
                    }
                    val coverage = overview?.coverage(category)
                    val apps = coverage?.matches
                    if (coverage != null) {
                        item {
                            Text(
                                coverageLabel(coverage),
                                Modifier.padding(bottom = 12.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    when {
                        loadFailed -> item { Text(stringResource(R.string.app_list_error)) }
                        apps == null -> item { Text(stringResource(R.string.permission_loading)) }
                        apps.isEmpty() -> item {
                            Text(
                                stringResource(
                                    when {
                                        coverage?.evaluatedCount == 0 -> R.string.publisher_no_matches
                                        else -> R.string.publisher_no_findings
                                    }
                                )
                            )
                        }
                        else -> items(apps, key = { it.app.packageName }) { entry ->
                            PublisherAppRow(entry, category, onClick = { onApp(entry.app.packageName) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PublisherBackButton(onBack: () -> Unit) {
    val label = stringResource(R.string.publisher_back)
    IconButton(
        onClick = onBack,
        modifier = Modifier.padding(start = 8.dp).semantics { contentDescription = label }
    ) { BackArrow() }
}

private val publisherLocale = Locale.forLanguageTag("cs")
private val publisherListFormatter = ListFormatter.getInstance(publisherLocale)
private val verifiedDateFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
    .withLocale(publisherLocale)

@Composable
private fun PublisherAppRow(
    entry: PublisherApp,
    category: PublisherCategory? = null,
    onClick: () -> Unit
) {
    AppListRow(entry.app, onClick) {
        val categories = if (category == null) entry.categories else listOf(category)
        Text(
            publisherListFormatter.format(categories.map { stringResource(it.reason) }),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
internal fun AppListRow(app: AnalyzableApp, onClick: () -> Unit, content: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val packageManager = LocalContext.current.packageManager
        val packageName = app.packageName
        val icon by produceState<Bitmap?>(null, packageName, packageManager) {
            value = withContext(Dispatchers.IO) {
                try {
                    packageManager.getApplicationIcon(packageName).toBitmap(width = 120, height = 120)
                } catch (_: PackageManager.NameNotFoundException) {
                    null
                }
            }
        }
        val image = remember(icon) { icon?.asImageBitmap() }
        if (image != null) {
            Image(image, contentDescription = null, modifier = Modifier.size(40.dp))
        } else {
            Box(Modifier.size(40.dp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(app.label, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
    HorizontalDivider()
}

@Composable
private fun coverageLabel(coverage: CategoryCoverage?): String = when {
    coverage == null -> "—"
    coverage.evaluatedCount == 0 -> stringResource(R.string.publisher_unverified)
    coverage.evaluatedCount == 1 -> stringResource(
        R.string.publisher_coverage_one, coverage.matches.size
    )
    else -> stringResource(
        R.string.publisher_coverage_many, coverage.matches.size, coverage.evaluatedCount
    )
}

@Composable
internal fun PublisherFindingRow(finding: PublisherFinding) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(stringResource(finding.category.title), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(finding.explanation))
        PublisherSourceDetails(finding.source)
        HorizontalDivider()
    }
}

@Composable
internal fun PublisherSourceDetails(source: PublisherSource) {
    val uriHandler = LocalUriHandler.current
    var cannotOpen by remember(source.url) { mutableStateOf(false) }
    val style = MaterialTheme.typography.bodySmall
    val textColor = MaterialTheme.colorScheme.onSurfaceVariant
    Text(stringResource(R.string.publisher_passage, source.passage), style = style, color = textColor)
    val documentDate = source.documentDate
    if (documentDate != null) {
        Text(
            stringResource(R.string.publisher_document_date, documentDate.format(verifiedDateFormatter)),
            style = style, color = textColor
        )
    }
    Text(
        stringResource(R.string.publisher_verified_on, source.verifiedOn.format(verifiedDateFormatter)),
        style = style, color = textColor
    )
    TextButton(
        onClick = {
            cannotOpen = try {
                uriHandler.openUri(source.url)
                false
            } catch (_: IllegalArgumentException) {
                true
            }
        },
        contentPadding = PaddingValues(0.dp)
    ) {
        Text(stringResource(R.string.publisher_open_source, stringResource(source.title)))
    }
    if (cannotOpen) Text(stringResource(R.string.publisher_source_error))
}

private val scanDateFormatter = DateTimeFormatter.ofPattern("d. M. yyyy HH:mm", publisherLocale)

@Composable
private fun ScanSummary(status: ScanStatus, onScan: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Button(
            onClick = onScan, enabled = !status.running,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.scan_button))
        }
        if (status.running) {
            val total = status.total
            if (total != null && total > 0) {
                LinearProgressIndicator(
                    progress = { status.done.toFloat() / total },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(stringResource(R.string.scan_progress, status.done, total))
            } else {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(stringResource(R.string.scan_loading))
            }
        }
        if (status.failed) {
            Text(stringResource(R.string.scan_failed), color = MaterialTheme.colorScheme.error)
        }
        val snapshot = status.snapshot
        if (snapshot != null) {
            val style = MaterialTheme.typography.bodySmall
            val time = snapshot.completedAt.atZone(ZoneId.systemDefault()).format(scanDateFormatter)
            Text(stringResource(R.string.scan_time, time), style = style)
            Text(
                stringResource(R.string.scan_summary, snapshot.reviews.size, snapshot.withPublisherSources),
                style = style
            )
        }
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
