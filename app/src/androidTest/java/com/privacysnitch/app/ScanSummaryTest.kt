package com.privacysnitch.app

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.privacysnitch.app.ui.theme.PrivacySnitchTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ScanSummaryTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun runningScanKeepsContentInPlaceAndIgnoresRepeatedTaps() {
        val status = mutableStateOf(ScanStatus())
        var starts = 0
        compose.setContent {
            PrivacySnitchTheme {
                Column {
                    ScanSummary(status.value) {
                        starts++
                        status.value = status.value.copy(running = true)
                    }
                    Text("Obsah pod tlačítkem")
                }
            }
        }
        val content = compose.onNodeWithText("Obsah pod tlačítkem")
        val initialTop = content.fetchSemanticsNode().boundsInRoot.top
        compose.onNodeWithText("Zkontrolovat aplikace").performClick()
        val running = compose.onNodeWithText("Kontrola probíhá…")
        running.assertIsNotEnabled()
        running.performTouchInput { repeat(30) { click() } }
        assertEquals(initialTop, content.fetchSemanticsNode().boundsInRoot.top, 0f)

        compose.runOnIdle { status.value = status.value.copy(done = 4, total = 8) }
        assertEquals(initialTop, content.fetchSemanticsNode().boundsInRoot.top, 0f)
        compose.runOnIdle {
            assertEquals(1, starts)
            status.value = ScanStatus()
        }
        compose.onNodeWithText("Zkontrolovat aplikace").performClick()
        compose.runOnIdle { assertEquals(2, starts) }
    }
}
