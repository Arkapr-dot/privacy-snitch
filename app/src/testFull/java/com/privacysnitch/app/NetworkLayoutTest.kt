package com.privacysnitch.app

import androidx.activity.ComponentActivity
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.privacysnitch.app.ui.theme.PrivacySnitchTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "cs-w320dp-h533dp-xhdpi", fontScale = 2f)
class NetworkLayoutTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun serverLookupsFitASmallPhoneWithLargestText() {
        val domains = List(12) { DomainLookups("test.game", "graph$it.facebook.com", 3) }
        val state = NetworkState(System.currentTimeMillis(), true, true, listOf(DomainOwner("test.game", "Hra", "test.game", domains)))
        compose.setContent { PrivacySnitchTheme { NetworkContent(state, Modifier, {}, {}, {}, {}) } }
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Hra"))
        compose.onNodeWithText("Hra").performClick()
        ScreenInspector(compose).apply { inspect("network"); assertNoProblems() }
    }
}
