package com.privacysnitch.app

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
import androidx.compose.ui.Modifier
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
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    // Also keeps content clear of the keyboard and of display cutouts in landscape.
                    contentWindowInsets = WindowInsets.safeDrawing
                ) { innerPadding ->
                    PermissionBrowser(Modifier.padding(innerPadding))
                }
            }
        }
    }
}
