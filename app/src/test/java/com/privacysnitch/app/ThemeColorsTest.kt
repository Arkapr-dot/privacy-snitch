package com.privacysnitch.app

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.privacysnitch.app.ui.theme.DarkColors
import com.privacysnitch.app.ui.theme.LightColors
import org.junit.Assert.assertTrue
import org.junit.Test

/** WCAG 2.2 asks for 4.5:1 for text and 3:1 for shapes that carry meaning. */
class ThemeColorsTest {
    private fun contrast(a: Color, b: Color): Float {
        val (dark, light) = listOf(a.luminance(), b.luminance()).sorted()
        return (light + 0.05f) / (dark + 0.05f)
    }

    private fun check(name: String, scheme: ColorScheme) = with(scheme) {
        for (behind in listOf(background, surfaceContainerHigh)) {
            for (text in listOf(primary, onSurface, onSurfaceVariant, error)) {
                assertTrue("$name: text $text on $behind has ${contrast(text, behind)}", contrast(text, behind) >= 4.5f)
            }
        }
        for ((text, behind) in listOf(onPrimary to primary, onSecondaryContainer to secondaryContainer, onSurface to surfaceContainer)) {
            assertTrue("$name: text $text on $behind has ${contrast(text, behind)}", contrast(text, behind) >= 4.5f)
        }
        for (shape in listOf(primary, tertiary, outline)) {
            assertTrue("$name: chart $shape has ${contrast(shape, background)}", contrast(shape, background) >= 3f)
        }
    }

    @Test
    fun lightColorsAreReadable() = check("light", LightColors)

    @Test
    fun darkColorsAreReadable() = check("dark", DarkColors)
}
