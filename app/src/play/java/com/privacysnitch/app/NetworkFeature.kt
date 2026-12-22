package com.privacysnitch.app

import android.content.Context
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.time.LocalDate

/**
 * Google Play accepts VpnService only from a narrow group of apps, so this build has no server
 * lookups and no internet permission. The full build has the working version.
 */
@Suppress("unused", "UNUSED_PARAMETER") // Mirrors the full version.
internal object NetworkFeature {
    val title: Int? = null
    val summary: Int? = null
    val policySection: Int? = null

    fun deleteExpired(context: Context, now: Long) = Unit

    fun dailySummaries(context: Context): Map<LocalDate, String> = emptyMap()

    @Composable
    fun revision(): Int = 0

    fun isRunning(context: Context): Boolean = false

    @Composable
    fun Screen(modifier: Modifier, onBack: () -> Unit, onApp: (String) -> Unit) = Unit

    @Composable
    fun AppSection(packageName: String, uid: Int?, findings: List<PublisherFinding>) {
        Text(
            stringResource(R.string.sent_limits),
            Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
