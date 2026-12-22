package com.privacysnitch.app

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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
internal fun ScanResults(
    scanStatus: ScanStatus,
    phoneOnly: Boolean,
    modifier: Modifier,
    onBack: () -> Unit,
    onApp: (String) -> Unit,
    accessGroup: HomeAccessGroup? = null
) {
    var showAll by rememberSaveable { mutableStateOf(false) }
    var search by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()
    val snapshot = scanStatus.snapshot
    val findingsByPackage = remember(snapshot) {
        snapshot?.publisherOverview?.apps.orEmpty().associate { it.app.packageName to it.summaryFindings() }
    }
    val rows = remember(snapshot, showAll, search, phoneOnly, accessGroup) {
        snapshot?.reviews.orEmpty().filter { review ->
            if (showAll) {
                review.app.label.contains(search.trim(), ignoreCase = true)
            } else if (accessGroup != null) {
                review.homeAccessGroup() == accessGroup
            } else {
                review.hasSensitiveGrant ||
                    (!phoneOnly && findingsByPackage[review.app.packageName].orEmpty().isNotEmpty())
            }
        }
    }

    Surface(modifier.fillMaxSize()) {
        Column {
            ScreenBackButton(onBack)
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 20.dp)
            ) {
                item {
                    Text(
                        stringResource(if (phoneOnly) R.string.publisher_phone_permissions else R.string.scan_results),
                        modifier = Modifier.semantics { heading() },
                        style = MaterialTheme.typography.headlineSmall
                    )
                }
                item {
                    Row(
                        Modifier.padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = !showAll,
                            onClick = { showAll = false; listState.requestScrollToItem(0) },
                            label = { Text(stringResource(accessGroup?.label ?: R.string.scan_filter_findings)) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = showAll,
                            onClick = { showAll = true; listState.requestScrollToItem(0) },
                            label = { Text(stringResource(R.string.scan_filter_all)) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                if (snapshot != null && scanStatus.failed) {
                    item { StaleScanNotice(snapshot.completedAt) }
                }
                if (snapshot != null && snapshot.unknownPermissions > 0) {
                    item {
                        Text(
                            stringResource(R.string.scan_unknown, snapshot.unknownPermissions),
                            modifier = Modifier.padding(bottom = 8.dp),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                if (showAll) {
                    item {
                        OutlinedTextField(
                            value = search, onValueChange = { search = it },
                            label = { Text(stringResource(R.string.scan_search)) },
                            singleLine = true, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                        )
                    }
                }
                when {
                    scanStatus.failed && snapshot == null -> item {
                        Text(stringResource(R.string.scan_failed))
                    }
                    snapshot == null -> item { Text(stringResource(R.string.scan_loading)) }
                    rows.isEmpty() -> item { Text(stringResource(R.string.scan_no_results)) }
                    else -> items(rows, key = { it.app.packageName }) { review ->
                        AppListRow(review.app, onClick = { onApp(review.app.packageName) }) {
                            if (!phoneOnly) {
                                for (finding in findingsByPackage[review.app.packageName].orEmpty()) {
                                    PublisherReason(finding)
                                }
                            }
                            UnclearAccess(review)
                            val grants = review.access.orEmpty().filter { it.grantedLabel != null }
                            if (grants.isNotEmpty()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    for (access in grants) {
                                        val label = stringResource(requireNotNull(access.grantedLabel))
                                        AccessIcon(
                                            access.category,
                                            stringResource(R.string.scan_granted_icon, label),
                                            Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Names granted access that the type of the app does not explain. Shows nothing when there is none. */
@Composable
internal fun UnclearAccess(review: AppReview) {
    val type = review.type.title
    if (type == null || review.unclearAccess.isEmpty()) return
    Text(
        stringResource(
            R.string.unclear_access, stringResource(type),
            review.unclearAccess.map { stringResource(it.category.title) }.joinToString()
        ),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
