package com.privacysnitch.app

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import java.time.LocalDate

/** The only way the shared code reaches server lookups. The play build has a version that does nothing. */
internal object NetworkFeature {
    val title: Int? = R.string.network_title
    val summary: Int? = R.string.home_network_text
    val policySection: Int? = R.raw.privacy_policy_network

    fun deleteExpired(context: Context, now: Long) {
        DomainStore.get(context).deleteExpired(now)
    }

    /** One line for each day of the timeline. */
    fun dailySummaries(context: Context): Map<LocalDate, String> =
        DomainStore.get(context).days(System.currentTimeMillis()).orEmpty().mapValues { (_, day) ->
            context.getString(R.string.timeline_communication, day.apps, day.domains, day.adDomains)
        }

    /** Changes whenever the records or the state of monitoring change. */
    @Composable
    fun revision(): Int {
        val context = LocalContext.current
        val revision by remember { DomainStore.get(context) }.revision.collectAsState()
        return revision
    }

    fun isRunning(context: Context): Boolean = DomainStore.get(context).runningSince != null

    @Composable
    fun Screen(modifier: Modifier, onBack: () -> Unit, onApp: (String) -> Unit) = NetworkScreen(modifier, onBack, onApp)

    @Composable
    fun AppSection(packageName: String, uid: Int?, findings: List<PublisherFinding>) =
        AppDomains(packageName, uid, findings)
}
