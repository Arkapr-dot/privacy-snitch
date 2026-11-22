package com.privacysnitch.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AccessSheet(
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
                if (category == PermissionCategory.BLUETOOTH) {
                    Text(
                        stringResource(R.string.phone_bluetooth_scope),
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
                    )
                }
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

@Composable
internal fun AccessSectionLabel(title: Int) {
    Text(
        stringResource(title),
        modifier = Modifier.padding(start = 24.dp, end = 20.dp, top = 10.dp).semantics { heading() },
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary
    )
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
