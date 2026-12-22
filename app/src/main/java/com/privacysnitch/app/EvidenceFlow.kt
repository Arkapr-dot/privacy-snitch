package com.privacysnitch.app

import android.os.Build
import android.provider.Settings
import android.text.format.Formatter
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Four separate kinds of evidence. One layer never proves another. */
internal enum class EvidenceLayer(@get:StringRes val title: Int) {
    DECLARED(R.string.layer_declared),
    ALLOWED(R.string.layer_allowed),
    OBSERVED(R.string.layer_observed),
    SENT(R.string.layer_sent)
}

internal sealed interface SentEvidence {
    data object NotChecked : SentEvidence
    data object Unavailable : SentEvidence
    data object Loading : SentEvidence
    /** Android was asked and recorded no traffic in the measured networks and period. */
    data class NothingRecorded(val wifiOnly: Boolean) : SentEvidence
    data class Volume(val sentBytes: Long, val wifiOnly: Boolean, val sharedUid: Boolean) : SentEvidence
}

internal fun DataUsageState.evidence(): SentEvidence = when (this) {
    DataUsageState.Loading -> SentEvidence.Loading
    DataUsageState.AccessNeeded -> SentEvidence.NotChecked
    DataUsageState.Failed -> SentEvidence.Unavailable
    is DataUsageState.Ready ->
        if (usage.sent == 0L && usage.received == 0L) SentEvidence.NothingRecorded(wifiOnly = !includesMobile)
        else SentEvidence.Volume(usage.sent, wifiOnly = !includesMobile, sharedUid)
}

@Composable
internal fun layerSummary(layer: EvidenceLayer, report: AppPermissionReport, statements: Int, usage: DataUsageState, observed: AppObservations?): String =
    when (layer) {
        EvidenceLayer.DECLARED ->
            if (statements == 0) stringResource(R.string.publisher_unverified)
            else stringResource(R.string.layer_declared_count, statements)
        EvidenceLayer.ALLOWED -> {
            val granted = report.permissions.count { it.granted == true }
            val unknown = report.permissions.count { it.granted == null }
            if (unknown == 0) stringResource(R.string.phone_system_grants, granted)
            else stringResource(R.string.layer_allowed_incomplete, granted, unknown)
        }
        EvidenceLayer.OBSERVED -> when {
            observed == null -> stringResource(R.string.permission_loading)
            observed.count == null -> stringResource(R.string.records_unreadable)
            observed.count > 0 -> stringResource(R.string.layer_observed_count, observed.count)
            observed.monitoring -> stringResource(R.string.layer_observed_none)
            else -> stringResource(R.string.layer_observed_off)
        }
        EvidenceLayer.SENT -> when (val sent = usage.evidence()) {
            SentEvidence.Loading -> stringResource(R.string.permission_loading)
            SentEvidence.NotChecked -> stringResource(R.string.layer_sent_not_checked)
            SentEvidence.Unavailable -> stringResource(R.string.data_usage_failed)
            is SentEvidence.NothingRecorded ->
                stringResource(if (sent.wifiOnly) R.string.layer_sent_nothing_wifi else R.string.layer_sent_nothing)
            is SentEvidence.Volume -> stringResource(
                when {
                    sent.wifiOnly && sent.sharedUid -> R.string.layer_sent_volume_wifi_shared
                    sent.wifiOnly -> R.string.layer_sent_volume_wifi
                    sent.sharedUid -> R.string.layer_sent_volume_shared
                    else -> R.string.layer_sent_volume
                },
                Formatter.formatShortFileSize(LocalContext.current, sent.sentBytes)
            )
        }
    }

@Composable
internal fun EvidenceLayerHeader(layer: EvidenceLayer, summary: String, expanded: Boolean, onClick: () -> Unit) {
    Column(Modifier.padding(horizontal = 20.dp)) {
        ExpandableRow(expanded, onClick) {
            Column(Modifier.weight(1f).padding(vertical = 4.dp)) {
                Text(
                    stringResource(layer.title),
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        HorizontalDivider()
    }
}

@Composable
internal fun AccessEvidenceRow(evidence: AccessEvidence) {
    Column(
        Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(stringResource(R.string.layer_declared_access), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(evidence.explanation))
        PublisherSourceDetails(evidence.source)
        HorizontalDivider()
    }
}

@Composable
internal fun ObservedAccess(observed: AppObservations?, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (observed != null) for (observation in observed.recent.take(RECORDS_SHOWN)) {
            ObservedRecord(observation, observed.monitoring)
        }
        LayerNote(R.string.timeline_limits)
        AndroidOwnRecord()
    }
}

/** Android keeps its own record of access, which only its settings can show. */
@Composable
internal fun AndroidOwnRecord() {
    LayerNote(R.string.observed_text)
    if (Build.VERSION.SDK_INT >= 31) SettingsLink(R.string.observed_open, Settings.ACTION_PRIVACY_SETTINGS)
}

@Composable
private fun LayerNote(@StringRes text: Int) {
    Text(
        stringResource(text),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

private const val RECORDS_SHOWN = 5
