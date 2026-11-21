package com.privacysnitch.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

@Composable
fun PrivacySnitchTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = PrivacyColors, typography = Typography, content = content)
}
