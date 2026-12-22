package com.privacysnitch.app

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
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
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var requests by mutableIntStateOf(0)
    private var requestedAction: String? = null

    /**
     * All texts are Czech, whatever the language of the phone. Saying so lets a screen reader pick a Czech
     * voice, and the few system texts and plural forms in between match.
     */
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        applyOverrideConfiguration(Configuration().apply {
            fontScale = 0f // Not set here, so the phone's text size stays.
            setLocale(Locale.forLanguageTag("cs"))
        })
    }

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
        val night = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        val bars = if (night) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.BLACK)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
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
        // Monitoring may have been interrupted while the app could not restart it. When it runs, this shows its
        // notification again: Android drops it while notifications are not allowed and does not bring it back.
        if (ObservationStore.get(this).enabled) ObservationService.start(this)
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
