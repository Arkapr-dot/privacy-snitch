package com.privacysnitch.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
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

private const val CONNECTIONS_SHOWN = 3

/** What the catalog holds about one kind of access. */
internal sealed interface DeclaredUse {
    data object NoSource : DeclaredUse
    /** The catalog has only selected passages, so the full document may still mention it. */
    data object NotInPassages : DeclaredUse
    data class Purposes(val purposes: Set<DeclaredPurpose>) : DeclaredUse
    /** The publisher explains the permission itself; the text is in the Declared layer. */
    data object Explained : DeclaredUse
}

/** One granted access next to the type of the app, the publisher's statement and observations. */
internal data class AccessConnection(
    val access: SensitiveAccess,
    val context: AccessContext?,
    val declared: DeclaredUse?,
    val observed: Int
)

private val declaredCounterparts = mapOf(
    PermissionCategory.LOCATION to
        setOf(DeclaredData.LOCATION, DeclaredData.PRECISE_LOCATION, DeclaredData.APPROXIMATE_LOCATION),
    PermissionCategory.CONTACTS to setOf(DeclaredData.ADDRESS_BOOK),
    PermissionCategory.MICROPHONE to setOf(DeclaredData.AUDIO),
    PermissionCategory.CAMERA to setOf(DeclaredData.PHOTOS_VIDEOS),
    PermissionCategory.MEDIA to setOf(DeclaredData.PHOTOS_VIDEOS),
    PermissionCategory.HEALTH to setOf(DeclaredData.HEALTH_FITNESS),
    PermissionCategory.BODY to setOf(DeclaredData.HEALTH_FITNESS)
)

/** Granted access only. What the type of the app does not explain comes first. */
internal fun accessConnections(
    review: AppReview,
    declarations: List<DataDeclaration>,
    evidence: List<AccessEvidence>,
    hasSources: Boolean,
    observed: Map<PermissionCategory, Int>
): List<AccessConnection> = review.access.orEmpty().filter { it.grantedLabel != null }.map { access ->
    AccessConnection(
        access, accessContext(review.type, access.category),
        declaredUse(access.category, declarations, evidence, hasSources), observed[access.category] ?: 0
    )
}.sortedBy { if (it.context?.expectation == Expectation.UNCLEAR) 0 else 1 }

private fun declaredUse(
    category: PermissionCategory, declarations: List<DataDeclaration>, evidence: List<AccessEvidence>, hasSources: Boolean
): DeclaredUse? {
    if (!hasSources) return DeclaredUse.NoSource
    val matching = declarations.filter { it.data in declaredCounterparts[category].orEmpty() }
    return when {
        matching.isNotEmpty() -> DeclaredUse.Purposes(matching.flatMap { it.purposes }.toSet())
        evidence.any { entry -> entry.permissions.any { explainPermission(it)?.category == category } } -> DeclaredUse.Explained
        // Without a matching kind of data in the catalog, silence would say nothing.
        category in declaredCounterparts -> DeclaredUse.NotInPassages
        else -> null
    }
}

/** Data the publisher mentions although Android currently denies every access it would come from. */
internal fun declaredButDenied(review: AppReview, declarations: List<DataDeclaration>): List<PermissionCategory> {
    val (denied, others) = review.access.orEmpty().partition { it.grantedLabel == null && !it.hasUnknownState }
    // Photos can come from the storage even when the camera is denied.
    val reachable = others.flatMap { declaredCounterparts[it.category].orEmpty() }.toSet()
    val declared = declarations.map { it.data }.toSet() - reachable
    return denied.map { it.category }.filter { category -> declaredCounterparts[category].orEmpty().any { it in declared } }
}

@Composable
internal fun AccessConnections(type: AppType, connections: List<AccessConnection>, denied: List<PermissionCategory>) {
    var all by rememberSaveable { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            stringResource(R.string.connections_title),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Note(
            if (type.title == null) stringResource(R.string.context_type_unknown)
            else stringResource(R.string.context_type_from_android, stringResource(type.title))
        )
        for (connection in if (all) connections else connections.take(CONNECTIONS_SHOWN)) ConnectionRow(connection)
        if (connections.size > CONNECTIONS_SHOWN) {
            TextButton(onClick = { all = !all }, contentPadding = PaddingValues(0.dp)) {
                Text(
                    if (all) stringResource(R.string.show_less)
                    else stringResource(R.string.connections_more, connections.size)
                )
            }
        }
        if (denied.isNotEmpty()) {
            Note(stringResource(R.string.connections_denied, denied.map { stringResource(it.title) }.joinToString()))
        }
        HorizontalDivider()
    }
}

@Composable
private fun ConnectionRow(connection: AccessConnection) {
    val access = connection.access
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        AccessIcon(access.category, null, Modifier.size(22.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(access.category.title), style = MaterialTheme.typography.titleSmall)
            connection.context?.let {
                Text(
                    stringResource(it.reason),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (it.expectation == Expectation.UNCLEAR) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            connection.declared?.let { Note(declaredText(it)) }
            if (connection.observed > 0) Note(stringResource(R.string.connections_observed, connection.observed))
        }
    }
}

@Composable
private fun declaredText(declared: DeclaredUse): String = when (declared) {
    DeclaredUse.NoSource -> stringResource(R.string.connections_no_source)
    DeclaredUse.NotInPassages -> stringResource(R.string.connections_not_in_passages)
    DeclaredUse.Explained -> stringResource(R.string.connections_explained)
    is DeclaredUse.Purposes ->
        if (declared.purposes.isEmpty()) stringResource(R.string.connections_no_purpose)
        else stringResource(
            R.string.connections_purposes, declared.purposes.sorted().map { stringResource(it.title) }.joinToString()
        )
}

@Composable
private fun Note(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
