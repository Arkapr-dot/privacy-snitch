package com.privacysnitch.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

@Composable
internal fun PublisherAppList(
    overview: PrivacyOverview?,
    category: PublisherCategory,
    scanStatus: ScanStatus,
    modifier: Modifier,
    onBack: () -> Unit,
    onApp: (String) -> Unit
) {
    Surface(modifier.fillMaxSize(), color = Color.White) {
        Column {
            ScreenHeader(stringResource(category.title), onBack)
            LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp)) {
                if (scanStatus.failed && scanStatus.snapshot != null) {
                    item { StaleScanNotice(scanStatus.snapshot.completedAt) }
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
                    scanStatus.failed && overview == null -> item { Text(stringResource(R.string.app_list_error)) }
                    apps == null -> item { Text(stringResource(R.string.permission_loading)) }
                    apps.isEmpty() -> item {
                        Text(
                            stringResource(
                                when {
                                    coverage.evaluatedCount == 0 -> R.string.publisher_no_matches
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
