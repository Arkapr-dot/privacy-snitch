package com.privacysnitch.app

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.privacysnitch.app.ui.theme.PrivacySnitchTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var requests by mutableIntStateOf(0)
    private var requestedAction: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) openRequestedPage(intent)
        lifecycleScope.launch(Dispatchers.IO) {
            // Monitoring deletes old records as it runs. This covers the time after it was turned off.
            val now = System.currentTimeMillis()
            ObservationStore.get(this@MainActivity).deleteExpired(now)
            NetworkFeature.deleteExpired(this@MainActivity, now)
            val changes = ChangeStore.get(this@MainActivity)
            changes.deleteExpired(now)
            if (changes.dailyCheck) DailyCheckJob.schedule(this@MainActivity)
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.BLACK),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.BLACK)
        )
        setContent {
            PrivacySnitchTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    // Also keeps content clear of the keyboard and of display cutouts in landscape.
                    contentWindowInsets = WindowInsets.safeDrawing
                ) { innerPadding ->
                    PermissionBrowser(Modifier.padding(innerPadding), requests, requestedAction)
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
        val action = intent?.action
        if (action == ACTION_TIMELINE || action == ACTION_CHANGES) {
            requestedAction = action
            requests++
        }
    }

    companion object {
        const val ACTION_TIMELINE = "com.privacysnitch.app.TIMELINE"
        const val ACTION_CHANGES = "com.privacysnitch.app.CHANGES"
    }
}
