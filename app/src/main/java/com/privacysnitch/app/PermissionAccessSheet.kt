package com.privacysnitch.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp

internal fun ReportedPermission.detailGroup(): PermissionCategory = when (val category = explanation?.category) {
    PermissionCategory.MICROPHONE -> PermissionCategory.CAMERA
    PermissionCategory.BLUETOOTH -> PermissionCategory.NETWORK
    null -> if (isHealthPermission(name)) PermissionCategory.HEALTH else PermissionCategory.OTHER
    else -> category
}

@Composable
internal fun PermissionGroup(
    category: PermissionCategory,
    permissions: List<ReportedPermission>,
    review: AppReview,
    evidence: List<AccessEvidence>
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val title = when (category) {
        PermissionCategory.CAMERA -> R.string.group_camera_microphone
        PermissionCategory.NETWORK -> R.string.group_network_connections
        PermissionCategory.OTHER -> R.string.group_other_unknown
        else -> category.title
    }
    Column(Modifier.padding(horizontal = 20.dp)) {
        ExpandableRow(expanded, { expanded = !expanded }) {
            AccessIcon(category, null, Modifier.size(22.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(title), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.group_permission_count, permissions.size), style = MaterialTheme.typography.bodySmall)
            }
        }
        if (expanded) {
            for (permission in permissions) {
                key(permission.name) { PermissionRow(permission, review, evidence) }
            }
        }
        HorizontalDivider()
    }
}

@Composable
private fun PermissionRow(permission: ReportedPermission, review: AppReview, evidence: List<AccessEvidence>) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val status = when (permission.granted) {
        true -> R.string.permission_granted
        false -> R.string.permission_denied
        null -> R.string.permission_status_unavailable
    }
    val explanation = permission.explanation
    val title = explanation?.let { stringResource(it.title) } ?: permission.systemLabel ?: stringResource(R.string.permission_unknown_title)
    Column(Modifier.padding(start = 14.dp)) {
        ExpandableRow(expanded, { expanded = !expanded }) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(status), style = MaterialTheme.typography.bodySmall)
            }
        }
        if (expanded) {
            Column(Modifier.padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(permission.name, style = MaterialTheme.typography.bodySmall)
                Text(
                    stringResource(
                        when (permission.implicit) {
                            true -> R.string.permission_implicit
                            false -> R.string.permission_requested
                            null -> R.string.permission_requested_or_added
                        }
                    )
                )
                permission.definedBy?.let {
                    Text(stringResource(R.string.permission_defined_by, it), style = MaterialTheme.typography.bodySmall)
                }
                Text(
                    explanation?.let { stringResource(it.description) } ?: permission.systemDescription
                        ?: stringResource(R.string.permission_description_unavailable)
                )
                when {
                    permission.granted == null && permission.specialAccess ->
                        Text(stringResource(R.string.permission_special_access_unknown))
                    permission.granted == null && isHealthPermission(permission.name) ->
                        Text(stringResource(R.string.permission_health_unknown))
                    permission.granted == false && permission.definedBy == null ->
                        Text(stringResource(R.string.permission_undefined))
                }
                val source = when {
                    explanation != null -> R.string.permission_catalog_source
                    permission.systemDescription != null -> R.string.permission_system_description_source
                    else -> null
                }
                source?.let { Text(stringResource(it), style = MaterialTheme.typography.bodySmall) }
                if (permission.granted == true && explanation != null && shapesSensitiveAccess(permission.name)) {
                    val scope = review.access?.firstOrNull { it.category == explanation.category }?.grantedLabel
                    if (scope != null) {
                        if (explanation.category == PermissionCategory.LOCATION) {
                            HorizontalDivider(Modifier.padding(top = 4.dp))
                            Text(
                                stringResource(R.string.permission_location_group_summary),
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        Text(stringResource(scope), color = MaterialTheme.colorScheme.primary)
                    }
                }
                if (explanation?.category == PermissionCategory.BLUETOOTH) {
                    Text(stringResource(R.string.phone_bluetooth_scope))
                }
                Text(stringResource(R.string.phone_access_publisher), style = MaterialTheme.typography.titleSmall)
                val matching = evidence.filter { permission.name in it.permissions }
                if (matching.isEmpty()) Text(stringResource(R.string.phone_access_no_evidence))
                for (entry in matching) {
                    Text(stringResource(entry.explanation))
                    PublisherSourceDetails(entry.source)
                }
            }
        }
    }
}

@Composable
internal fun ExpandableRow(expanded: Boolean, onClick: () -> Unit, content: @Composable RowScope.() -> Unit) {
    val state = stringResource(if (expanded) R.string.group_expanded else R.string.group_collapsed)
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { stateDescription = state }
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        content()
        Text(if (expanded) "▴" else "▾", Modifier.clearAndSetSemantics {}, color = MaterialTheme.colorScheme.primary)
    }
}
