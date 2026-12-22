package com.privacysnitch.app

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Google Play accepts VpnService only from a narrow group of apps, so this build has no server
 * lookups and no internet permission. The full build has the working version.
 */
@Suppress("unused", "UNUSED_PARAMETER") // Mirrors the full version.
internal object NetworkFeature {
    val title: Int? = null
    val policySection: Int? = null

    fun deleteExpired(context: Context, now: Long) = Unit

    @Composable
    fun Screen(modifier: Modifier, onBack: () -> Unit, onApp: (String) -> Unit) = Unit

    @Composable
    fun AppSection(packageName: String, uid: Int?, findings: List<PublisherFinding>) = Unit
}
