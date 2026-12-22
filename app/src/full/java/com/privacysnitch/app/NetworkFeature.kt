package com.privacysnitch.app

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** The only way the shared code reaches server lookups. The play build has a version that does nothing. */
internal object NetworkFeature {
    val title: Int? = R.string.network_title
    val policySection: Int? = R.raw.privacy_policy_network

    fun deleteExpired(context: Context, now: Long) {
        DomainStore.get(context).deleteExpired(now)
    }

    @Composable
    fun Screen(modifier: Modifier, onBack: () -> Unit, onApp: (String) -> Unit) = NetworkScreen(modifier, onBack, onApp)

    @Composable
    fun AppSection(packageName: String, uid: Int?, findings: List<PublisherFinding>) =
        AppDomains(packageName, uid, findings)
}
