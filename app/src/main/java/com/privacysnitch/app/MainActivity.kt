package com.privacysnitch.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.repeatOnLifecycle
import com.privacysnitch.app.ui.theme.PrivacySnitchTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.BLACK),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.BLACK)
        )
        setContent {
            PrivacySnitchTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    PermissionBrowser(Modifier.padding(innerPadding))
                }
            }
        }
    }

    @Composable
    private fun PermissionBrowser(modifier: Modifier) {
        var page by rememberSaveable { mutableStateOf(PrivacyPage.HOME) }
        var filter by rememberSaveable { mutableStateOf(PublisherCategory.BROWSING) }
        var selectedPackage by rememberSaveable { mutableStateOf<String?>(null) }
        val stateHolder = rememberSaveableStateHolder()
        val locale = LocalConfiguration.current.locales[0]
        val scan = ViewModelProvider(this)[ScanViewModel::class.java]
        val status = scan.status
        val overview = status.snapshot?.publisherOverview
        LaunchedEffect(scan) {
            if (scan.status.snapshot == null && !scan.status.failed) scan.scan(locale)
        }

        val selection = selectedPackage
        val goBack = {
            if (selectedPackage != null) selectedPackage = null else page = PrivacyPage.HOME
        }
        BackHandler(enabled = selection != null || page != PrivacyPage.HOME, onBack = goBack)

        if (selection != null) {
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
                    accessEvidence = publisherAccessCatalog[selection].orEmpty()
                )
            }
        } else {
            val openApp: (String) -> Unit = { selectedPackage = it }
            val pageState = if (page == PrivacyPage.FILTER) filter.name else page.name
            stateHolder.SaveableStateProvider(pageState) {
                when (page) {
                    PrivacyPage.HOME -> PrivacyHome(
                        overview = overview,
                        scanStatus = status,
                        onScan = { scan.scan(locale) },
                        modifier = modifier,
                        onFilter = { filter = it; page = PrivacyPage.FILTER },
                        onAll = { page = PrivacyPage.ALL },
                        onPermissions = { page = PrivacyPage.PHONE },
                        onApp = openApp
                    )
                    PrivacyPage.FILTER -> PublisherAppList(
                        overview = overview,
                        category = filter,
                        scanStatus = status,
                        modifier = modifier,
                        onBack = goBack,
                        onApp = openApp
                    )
                    PrivacyPage.ALL, PrivacyPage.PHONE -> ScanResults(
                        scanStatus = status,
                        phoneOnly = page == PrivacyPage.PHONE,
                        modifier = modifier,
                        onBack = goBack,
                        onApp = openApp
                    )
                }
            }
        }
    }

}

private enum class PrivacyPage { HOME, ALL, FILTER, PHONE }
