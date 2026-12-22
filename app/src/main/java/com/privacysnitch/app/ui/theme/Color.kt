package com.privacysnitch.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// The home chart uses primary, tertiary and outline, so these must differ from each other and the background.
// The background is also in values/colors.xml, for the moment before the first frame.
internal val LightColors = lightColorScheme(
    primary = Color(0xFF31645F),
    secondary = Color(0xFF31645F),
    secondaryContainer = Color(0xFFD8EBE5),
    onSecondaryContainer = Color(0xFF204F48),
    tertiary = Color(0xFF5F9E95),
    background = Color.White,
    onBackground = Color(0xFF202A29),
    surface = Color.White,
    onSurface = Color(0xFF202A29),
    surfaceVariant = Color(0xFFE1E8E5),
    onSurfaceVariant = Color(0xFF4F5D5B),
    surfaceContainer = Color(0xFFEEF2EF),
    surfaceContainerHigh = Color(0xFFF4F7F5),
    surfaceContainerHighest = Color(0xFFE1E8E5),
    outline = Color(0xFF87918F),
    outlineVariant = Color(0xFFD9E1DE)
)

internal val DarkColors = darkColorScheme(
    primary = Color(0xFF93D3CA),
    onPrimary = Color(0xFF063732),
    secondary = Color(0xFF93D3CA),
    onSecondary = Color(0xFF063732),
    secondaryContainer = Color(0xFF254E48),
    onSecondaryContainer = Color(0xFFD0EBE5),
    tertiary = Color(0xFF4C8D84),
    background = Color(0xFF111716),
    onBackground = Color(0xFFE1E8E6),
    surface = Color(0xFF111716),
    onSurface = Color(0xFFE1E8E6),
    surfaceVariant = Color(0xFF35403E),
    onSurfaceVariant = Color(0xFFB4C1BE),
    surfaceContainer = Color(0xFF1C2423),
    surfaceContainerHigh = Color(0xFF242D2C),
    surfaceContainerHighest = Color(0xFF35403E),
    outline = Color(0xFF7C8886),
    outlineVariant = Color(0xFF35403E)
)
