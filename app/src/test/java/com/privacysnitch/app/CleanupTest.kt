package com.privacysnitch.app

import android.app.AppOpsManager
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Parcel
import android.os.Process
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26, 36], qualifiers = "w400dp-h800dp")
class CleanupTest {
    @get:Rule
    val compose = createComposeRule()

    private val context get() = RuntimeEnvironment.getApplication()
    private val text: (Int) -> String = { context.getString(it) }

    private val camera = SensitiveAccess(PermissionCategory.CAMERA, R.string.review_camera, false)
    private val sms = SensitiveAccess(PermissionCategory.SMS, R.string.review_sms, false)
    private val calendar = SensitiveAccess(PermissionCategory.CALENDAR, R.string.review_calendar, false)
    private val location = SensitiveAccess(PermissionCategory.LOCATION, R.string.review_precise_location, false)
    private val everywhere = location.copy(grantedLabel = R.string.review_precise_location_background)

    private fun review(name: String, vararg access: SensitiveAccess, type: AppType = AppType.GAME) =
        AppReview(AnalyzableApp(name, "App $name"), access.toList(), type)

    private fun report(review: AppReview) = Result.success(AppPermissionReport(review.app, null, emptyList(), review))
    private fun steps(vararg reviews: AppReview, unused: UnusedState? = null, kept: Map<String, Set<String>> = emptyMap()) =
        cleanupSteps(reviews.toList(), unused, kept, text)
    private fun offered(steps: List<CleanupStep>) = steps.map { step -> step.app.packageName to step.items.map { it.category } }

    @Test
    fun offersUnexplainedAccessAndEverythingOfUnusedApps() {
        val unused = review("unused", camera)
        val steps = steps(
            review("game", camera, sms), review("fine", camera), review("unknown", sms, type = AppType.UNKNOWN), unused,
            AppReview(AnalyzableApp("unread", "Unread"), null),
            unused = UnusedState.Ready(listOf(UnusedApp(unused, null)), 5)
        )
        assertEquals(
            listOf("unused" to listOf(PermissionCategory.CAMERA), "game" to listOf(PermissionCategory.SMS)), offered(steps)
        )
        assertEquals(listOf(true, false), steps.map { it.unused })
    }

    @Test
    fun keptAccessComesBackOnlyWithSomethingMore() {
        val kept = mapOf("a" to setOf("SMS"))
        assertTrue(steps(review("a", sms), kept = kept).isEmpty())
        assertEquals(listOf("a" to listOf(PermissionCategory.CALENDAR)), offered(steps(review("a", sms, calendar), kept = kept)))
        // Location was kept while the app was in use. In the background it is a new question.
        val keptLocation = mapOf("a" to location.grantedMarks())
        assertTrue(steps(review("a", location, type = AppType.PRODUCTIVITY), kept = keptLocation).isEmpty())
        val unused = review("a", everywhere)
        assertEquals(1, steps(unused, unused = UnusedState.Ready(listOf(UnusedApp(unused, 1)), 1), kept = keptLocation).size)
    }

    @Test
    fun returnShowsOnlyWhatAndroidConfirms() {
        val step = steps(review("a", sms, calendar)).single()
        fun after(vararg access: SensitiveAccess) = step.readAgain(report(review("a", *access)), text)
        assertFalse(after(sms, calendar).changed)
        assertEquals(listOf(PermissionCategory.SMS), after(sms.copy(grantedLabel = null), calendar).removed.map { it.category })
        assertEquals("an access the app no longer has at all", listOf(PermissionCategory.SMS), after(calendar).removed.map { it.category })
        assertFalse("unknown is not removed", after(sms.copy(grantedLabel = null, hasUnknownState = true), calendar).changed)
        assertFalse(step.readAgain(Result.failure(IllegalStateException()), text).changed)
        assertTrue(step.readAgain(Result.failure(PackageManager.NameNotFoundException()), text).gone)
        // Turned off and on again leaves nothing changed.
        assertFalse(after(calendar).readAgain(report(review("a", sms, calendar)), text).changed)
    }

    @Test
    fun narrowerScopeIsNotCalledRemovedAndKeepsOnlyWhatIsLeft() {
        val unused = review("a", everywhere, camera)
        val step = steps(unused, unused = UnusedState.Ready(listOf(UnusedApp(unused, 1)), 1)).single()
        val after = step.readAgain(report(review("a", location, camera.copy(grantedLabel = null))), text)
        assertEquals(listOf(PermissionCategory.LOCATION), after.rescoped.map { it.category })
        assertEquals(listOf(PermissionCategory.CAMERA), after.removed.map { it.category })
        assertEquals(setOf("LOCATION"), after.keptMarks)
    }

    @Test
    fun keptAccessIsStoredAndForgottenWithTheApp() {
        val store = CleanupStore(context)
        store.keep("a", setOf("SMS"))
        store.keep("a", setOf("CAMERA"))
        store.keep("b", setOf("SMS"))
        assertEquals(mapOf("a" to setOf("SMS", "CAMERA"), "b" to setOf("SMS")), CleanupStore(context).kept())
        store.forgetMissing(emptySet())
        assertEquals(2, store.kept().size)
        store.forgetMissing(setOf("a"))
        assertEquals(setOf("a"), store.kept().keys)
        store.offerAgain("a")
        assertTrue(store.kept().isEmpty())
    }

    @Test
    fun sessionSurvivesTheEndOfTheProcess() {
        val unused = review("b", everywhere)
        val session = CleanupSession(steps(review("a", sms, calendar), unused, unused = UnusedState.Ready(listOf(UnusedApp(unused, null)), 7)), 1)
            .update("a") { it.readAgain(report(review("a", calendar)), text).copy(visitedSettings = true, kept = true) }
        val saved = with(cleanupSessionSaver) { SaverScope { true }.save(session) }
        val parcel = Parcel.obtain()
        parcel.writeBundle(Bundle().apply { putSerializable("session", saved) })
        parcel.setDataPosition(0)
        @Suppress("DEPRECATION", "UNCHECKED_CAST")
        val restored = checkNotNull(parcel.readBundle(javaClass.classLoader)).get("session") as ArrayList<Any?>
        assertEquals(session, cleanupSessionSaver.restore(restored))
        assertNull(cleanupSessionSaver.restore(arrayListOf(0, "a", "A", 1L, "NO_SUCH_TYPE", null, null, false, false, false, arrayListOf<String>())))
    }

    @Test
    fun listenerIsOffWhenItsSettingIsGone() {
        fun listeners(value: String?): Set<String>? {
            Settings.Secure.putString(context.contentResolver, "enabled_notification_listeners", value)
            return context.readEnabledServices().notifications
        }
        assertEquals(setOf("a", "b"), listeners("a/a.Service:b/.Service"))
        assertEquals(emptySet<String>(), listeners(null))
        assertEquals(setOf("a"), listeners("a/a.Service"))
        assertEquals(emptySet<String>(), listeners(""))
    }

    private fun show(id: Int, vararg values: Any) = context.getString(id, *values).also {
        compose.waitForIdle()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(it, substring = true))
    }

    private fun tap(id: Int) = compose.onNodeWithText(show(id)).performClick()

    @Test
    fun walkthroughOpensSettingsShowsTheChangeAndRemembersWhatIsKept() {
        shadowOf(context.getSystemService(AppOpsManager::class.java))
            .setMode(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName, AppOpsManager.MODE_IGNORED)
        val reviews = listOf(review("a", sms, calendar), review("b", sms))
        var now by mutableStateOf(reviews)
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            Cleanup(reviews = now, read = { name -> report(now.first { it.app.packageName == name }) }, Modifier, {}, {})
        }
        // The records of use are read outside the main thread.
        compose.waitUntil(10_000) { compose.onAllNodesWithText(context.getString(R.string.cleanup_start)).fetchSemanticsNodes().isNotEmpty() }
        // Without usage access unused apps are not included and the guide says so.
        compose.onNodeWithText(show(R.string.cleanup_usage_needed)).assertIsDisplayed()
        tap(R.string.cleanup_start)
        compose.onNodeWithText(context.getString(R.string.cleanup_position, 1, 2)).assertIsDisplayed()

        tap(R.string.phone_access_settings)
        val opened = shadowOf(context).nextStartedActivity
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, opened.action)
        assertEquals("package:a", opened.dataString)

        now = listOf(review("a", sms.copy(grantedLabel = null), calendar), reviews[1])
        restoration.emulateSavedInstanceStateRestore()
        compose.mainClock.advanceTimeBy(4_000)
        val removed = context.getString(R.string.cleanup_removed, context.getString(PermissionCategory.SMS.title))
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(removed))
        compose.onNodeWithText(removed).assertIsDisplayed()

        tap(R.string.cleanup_keep)
        compose.onNodeWithText(context.getString(R.string.cleanup_position, 2, 2)).assertIsDisplayed()
        tap(R.string.cleanup_skip)
        compose.onNodeWithText(context.getString(R.string.cleanup_summary_changed, 1)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.cleanup_summary_open, 1)).assertIsDisplayed()
        assertEquals("only what was still granted is kept", mapOf("a" to setOf("CALENDAR")), CleanupStore(context).kept())

        tap(R.string.cleanup_done)
        compose.onNodeWithText(context.getString(R.string.cleanup_count, 1)).assertIsDisplayed()
        tap(R.string.cleanup_offer_again)
        compose.waitForIdle()
        assertTrue(CleanupStore(context).kept().isEmpty())
        compose.onNodeWithText(context.getString(R.string.cleanup_count, 2)).assertIsDisplayed()
    }
}
