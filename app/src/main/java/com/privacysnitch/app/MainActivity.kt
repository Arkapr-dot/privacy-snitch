package com.privacysnitch.app

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.privacysnitch.app.ui.theme.PrivacySnitchTheme

class MainActivity : ComponentActivity() {
    private var timelineRequests by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) openRequestedPage(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.BLACK),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.BLACK)
        )
        setContent {
            PrivacySnitchTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    PermissionBrowser(Modifier.padding(innerPadding), timelineRequests)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openRequestedPage(intent)
    }

    override fun onResume() {
        super.onResume()
        // Monitoring may have been interrupted while the app could not restart it.
        val store = ObservationStore.get(this)
        if (store.enabled && store.runningSince == null) ObservationService.start(this)
    }

    private fun openRequestedPage(intent: Intent?) {
        if (intent?.action == ACTION_TIMELINE) timelineRequests++
    }

    companion object {
        const val ACTION_TIMELINE = "com.privacysnitch.app.TIMELINE"
    }
}
