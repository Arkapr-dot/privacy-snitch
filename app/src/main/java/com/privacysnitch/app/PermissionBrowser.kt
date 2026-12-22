package com.privacysnitch.app

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.repeatOnLifecycle

@Composable
internal fun ComponentActivity.PermissionBrowser(modifier: Modifier, requests: Int, requestedAction: String?) {
    var page by rememberSaveable { mutableStateOf(PrivacyPage.HOME) }
    var filter by rememberSaveable { mutableStateOf(PublisherCategory.BROWSING) }
    var accessGroup by rememberSaveable { mutableStateOf(HomeAccessGroup.GRANTED) }
    var selectedPackage by rememberSaveable { mutableStateOf<String?>(null) }
    val settings = remember { getSharedPreferences("home", Context.MODE_PRIVATE) }
    var agreed by remember { mutableStateOf(settings.getBoolean("agreed", false)) }
    var introduction by rememberSaveable { mutableStateOf(false) }
    val stateHolder = rememberSaveableStateHolder()
    val locale = LocalConfiguration.current.locales[0]
    val scan = ViewModelProvider(this)[ScanViewModel::class.java]
    val status = scan.status
    val overview = status.snapshot?.publisherOverview
    LaunchedEffect(scan, agreed) {
        if (agreed && scan.status.snapshot == null && !scan.status.failed) scan.scan(locale)
    }

    var handledRequests by rememberSaveable { mutableStateOf(0) }
    LaunchedEffect(requests) {
        if (requests > handledRequests) {
            selectedPackage = null
            introduction = false
            page = if (requestedAction == MainActivity.ACTION_CHANGES) PrivacyPage.CHANGES else PrivacyPage.TIMELINE
        }
        handledRequests = requests
    }

    val selection = selectedPackage
    val goBack = {
        if (selectedPackage != null) selectedPackage = null else page = PrivacyPage.HOME
    }
    BackHandler(enabled = selection != null || page != PrivacyPage.HOME, onBack = goBack)

    // Every page reads something about the installed apps, so none opens before the user agrees.
    if (!agreed || introduction) {
        Introduction(agreed, modifier) {
            settings.edit { putBoolean("agreed", true) }
            agreed = true
            introduction = false
        }
    } else if (selection != null) {
        key(selection) {
            val report by produceState<Result<AppPermissionReport>?>(null) {
                lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                    value = scan.refreshReport(selection).await()
                }
            }
            PermissionReport(
                report,
                onBack = goBack,
                modifier = modifier,
                publisherFindings = publisherCatalog[selection].orEmpty(),
                accessEvidence = publisherAccessCatalog[selection].orEmpty(),
                dataDeclarations = publisherDataCatalog[selection].orEmpty()
            )
        }
    } else {
        val openApp: (String) -> Unit = { selectedPackage = it }
        val pageState = when (page) {
            PrivacyPage.FILTER -> filter.name
            PrivacyPage.CHART -> "${page.name}:${accessGroup.name}"
            else -> page.name
        }
        stateHolder.SaveableStateProvider(pageState) {
            when (page) {
                PrivacyPage.HOME -> PrivacyHome(
                    overview = overview,
                    scanStatus = status,
                    onScan = { scan.scan(locale) },
                    modifier = modifier,
                    onFilter = { filter = it; page = PrivacyPage.FILTER },
                    onAll = {
                        // The button promises all apps, so an earlier filter or search must not stay.
                        stateHolder.removeState(PrivacyPage.ALL.name)
                        page = PrivacyPage.ALL
                    },
                    onAccessGroup = {
                        stateHolder.removeState("${PrivacyPage.CHART.name}:${it.name}")
                        accessGroup = it
                        page = PrivacyPage.CHART
                    },
                    onPhoneSystem = { page = PrivacyPage.SYSTEM },
                    onDataOverview = { page = PrivacyPage.DATA },
                    onTimeline = { page = PrivacyPage.TIMELINE },
                    onNetwork = { page = PrivacyPage.NETWORK },
                    onChanges = { page = PrivacyPage.CHANGES },
                    onUnused = { page = PrivacyPage.UNUSED },
                    onSharing = { page = PrivacyPage.SHARING },
                    onIntroduction = { introduction = true },
                    onPolicy = { page = PrivacyPage.POLICY },
                    onApp = openApp
                )
                PrivacyPage.POLICY -> PrivacyPolicy(modifier, onBack = goBack)
                PrivacyPage.SYSTEM -> PhoneSystem(modifier, onBack = goBack, onApp = openApp)
                PrivacyPage.DATA -> DataOverviewScreen(modifier, onBack = goBack, onApp = openApp)
                PrivacyPage.TIMELINE -> Timeline(
                    modifier, onBack = goBack, onApp = openApp, onNetwork = { page = PrivacyPage.NETWORK }
                )
                PrivacyPage.CHANGES -> ChangesScreen(modifier, onBack = goBack, onApp = openApp)
                PrivacyPage.UNUSED -> UnusedApps(status, modifier, onBack = goBack, onApp = openApp)
                PrivacyPage.SHARING -> ServerSharing(modifier, onBack = goBack)
                PrivacyPage.NETWORK -> NetworkFeature.Screen(modifier, onBack = goBack, onApp = openApp)
                PrivacyPage.FILTER -> PublisherAppList(
                    overview = overview,
                    category = filter,
                    scanStatus = status,
                    modifier = modifier,
                    onBack = goBack,
                    onApp = openApp
                )
                PrivacyPage.ALL, PrivacyPage.CHART -> ScanResults(
                    scanStatus = status,
                    accessGroup = if (page == PrivacyPage.CHART) accessGroup else HomeAccessGroup.GRANTED,
                    startWithAll = page == PrivacyPage.ALL,
                    modifier = modifier,
                    onBack = goBack,
                    onApp = openApp
                )
            }
        }
    }
}

private enum class PrivacyPage { HOME, ALL, FILTER, SYSTEM, DATA, CHART, TIMELINE, NETWORK, SHARING, POLICY, CHANGES, UNUSED }
