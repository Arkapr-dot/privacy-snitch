package com.privacysnitch.app

import android.graphics.Bitmap
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.platform.app.InstrumentationRegistry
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
        val history = activity.getString(R.string.home_category_history)
        val back = activity.getString(R.string.publisher_back)
        val claims = activity.getString(R.string.layer_declared)
        val reason = activity.getString(R.string.finding_chrome_sync_short)
        val explanation = activity.getString(R.string.finding_chrome_history)
        val coverage = activity.getString(R.string.publisher_coverage_one, 1)

        val skip = compose.onAllNodesWithText(activity.getString(R.string.intro_skip))
        if (skip.fetchSemanticsNodes().isNotEmpty()) {
            skip[0].performClick()
            compose.onNodeWithText(activity.getString(R.string.intro_agree)).performClick()
        }
        val scanned = activity.getString(R.string.scan_time, "")
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.onAllNodesWithText(scanned, substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText(history))
        compose.onNodeWithText(history).performClick()
        compose.onNodeWithText(coverage).assertIsDisplayed()
        compose.onNodeWithText(reason, substring = true).assertIsDisplayed()
        compose.onNodeWithText("Chrome").performClick()
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.onAllNodesWithText(claims).fetchSemanticsNodes().isNotEmpty()
        }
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

class PermissionGroupsTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun permissionGroupExpandsAndExposesGrantAndTechnicalDetails() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val app = AnalyzableApp("test.app", "Testovací aplikace")
        val permission = ReportedPermission(
            name = "android.permission.INTERNET",
            explanation = explainPermission("android.permission.INTERNET"),
            systemLabel = null,
            systemDescription = null,
            granted = true,
            implicit = false,
            grantMethod = PermissionGrantMethod.TECHNICAL,
            definedBy = "android"
        )
        val report = AppPermissionReport(
            app = app,
            icon = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888),
            permissions = listOf(permission),
            review = AppReview(app, emptyList())
        )
        compose.setContent {
            PermissionReport(Result.success(report), {}, Modifier, emptyList(), emptyList(), emptyList())
        }

        val title = context.getString(R.string.permission_title_internet)
        val groupTitle = context.getString(R.string.group_network_connections)
        val group = compose.onNode(hasText(groupTitle) and hasClickAction())
        val collapsed = SemanticsMatcher.expectValue(
            SemanticsProperties.StateDescription, context.getString(R.string.group_collapsed)
        )
        val expanded = SemanticsMatcher.expectValue(
            SemanticsProperties.StateDescription, context.getString(R.string.group_expanded)
        )
        compose.onNodeWithText(context.getString(R.string.grant_technical)).assertIsDisplayed()
        group.assert(collapsed)
            .assert(hasText(context.getString(R.string.group_permission_count, 1)))
        compose.onNodeWithText(title).assertDoesNotExist()

        group.performClick().assert(expanded)
        val row = compose.onNode(hasText(title) and hasClickAction())
        row.assert(collapsed).assert(hasText(context.getString(R.string.permission_granted)))
        compose.onNodeWithText(permission.name).assertDoesNotExist()

        row.performClick().assert(expanded)
            .assert(hasText(context.getString(R.string.permission_granted)))
        compose.onNodeWithText(permission.name).assertIsDisplayed()
        row.performClick().assert(collapsed)
        compose.onNodeWithText(permission.name).assertDoesNotExist()

        group.performClick().assert(collapsed)
        compose.onNodeWithText(title).assertDoesNotExist()
    }
}
