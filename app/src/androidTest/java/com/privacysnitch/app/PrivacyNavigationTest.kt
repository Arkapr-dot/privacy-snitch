package com.privacysnitch.app

import android.graphics.Bitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import org.junit.Assume.assumeTrue
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PrivacyNavigationTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun repeatedIconRequestsRenderOnceUntilPackageRevisionChanges() {
        val cache = AppIconCache()
        val key = AppIconKey("test.app", 10, 420, 0)
        var renders = 0
        fun render(): Bitmap {
            renders++
            return Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        }

        repeat(3) { cache.getOrRender(key, ::render) }
        assertEquals(1, renders)
        cache.getOrRender(key.copy(revision = 11), ::render)
        assertEquals(2, renders)
    }

    @Test
    fun chromeHistoryFilterSurvivesDetailAndActivityRecreation() {
        val activity = compose.activity
        assumeTrue(activity.packageManager.findAnalyzableApps(activity.packageName).any {
            it.packageName == "com.android.chrome"
        })
        val homeHistory = activity.getString(R.string.home_category_history)
        val history = activity.getString(R.string.publisher_browsing)
        val back = activity.getString(R.string.publisher_back)
        val claims = activity.getString(R.string.publisher_claims)
        val reason = activity.getString(R.string.finding_chrome_sync_short)
        val explanation = activity.getString(R.string.finding_chrome_history)
        val coverage = activity.getString(R.string.publisher_coverage_one, 1)

        val apps = activity.getString(R.string.home_apps)
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.onAllNodesWithText(apps).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText(homeHistory))
        compose.onNodeWithText(homeHistory).performClick()
        compose.onNodeWithText(coverage).assertIsDisplayed()
        compose.onNodeWithText(reason, substring = true).assertIsDisplayed()
        compose.onNodeWithText("Chrome").performClick()
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.onAllNodesWithText(claims).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(activity.getString(R.string.permission_group_other))
            .assert(SemanticsMatcher("Czech access action and granted state") { node ->
                node.config.getOrNull(SemanticsActions.OnClick)?.label ==
                    activity.getString(R.string.phone_access_action) &&
                    node.config.getOrNull(SemanticsProperties.StateDescription) ==
                    activity.getString(R.string.permission_granted)
            })
        compose.onNodeWithText(claims).performClick()
        compose.onNodeWithText(explanation).performScrollTo().assertIsDisplayed()

        compose.activityRule.scenario.recreate()
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.onAllNodesWithText(explanation).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription(back).performClick()
        compose.onNodeWithText(history).assertIsDisplayed()
        compose.onNodeWithText(coverage).assertIsDisplayed()
        compose.onNodeWithText(reason, substring = true).assertIsDisplayed()
    }
}
