package com.privacysnitch.app

import android.Manifest.permission
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.AppOpsManager
import android.app.Application
import android.app.NotificationManager
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PermissionInfo
import android.content.pm.ResolveInfo
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import android.os.Looper
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.core.content.edit
import androidx.lifecycle.ViewModelProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.privacysnitch.app.ui.theme.DarkColors
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadow.api.Shadow

private fun context(): Application = RuntimeEnvironment.getApplication()

/** Installs a launchable fake app into the simulated phone. */
private fun install(name: String, label: String, target: Int, vararg permissions: Pair<String, Boolean>, shared: String? = null) {
    val application = ApplicationInfo().apply {
        packageName = name
        nonLocalizedLabel = label
        targetSdkVersion = target
        uid = 10_000 + (name.hashCode() and 0xfff)
        flags = ApplicationInfo.FLAG_INSTALLED
    }
    val manager = shadowOf(context().packageManager)
    @Suppress("DEPRECATION")
    manager.installPackage(PackageInfo().apply {
        packageName = name
        applicationInfo = application
        sharedUserId = shared
        requestedPermissions = permissions.map { it.first }.toTypedArray()
        requestedPermissionsFlags = permissions.map {
            if (it.second) PackageInfo.REQUESTED_PERMISSION_GRANTED else 0
        }.toIntArray()
    })
    val activity = ComponentName(name, "$name.Main")
    manager.addOrUpdateActivity(ActivityInfo().apply {
        packageName = name
        this.name = activity.className
        applicationInfo = application
        exported = true
    })
    manager.addIntentFilterForActivity(activity, IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) })
}

private fun defineSpecialAccess(name: String) {
    @Suppress("DEPRECATION")
    shadowOf(context().packageManager).addPermissionInfo(PermissionInfo().apply {
        this.name = name
        packageName = "android"
        protectionLevel = PermissionInfo.PROTECTION_SIGNATURE or PermissionInfo.PROTECTION_FLAG_APPOP
    })
}

private fun enableAccessibility(packageName: String) {
    val service = AccessibilityServiceInfo()
    AccessibilityServiceInfo::class.java.getDeclaredMethod("setComponentName", ComponentName::class.java)
        .takeIf { Build.VERSION.SDK_INT >= 30 }?.invoke(service, ComponentName(packageName, "Service"))
    val resolved = ResolveInfo().apply {
        serviceInfo = ServiceInfo().apply { this.packageName = packageName; name = "Service" }
    }
    AccessibilityServiceInfo::class.java.getDeclaredField("mResolveInfo").apply { isAccessible = true }.set(service, resolved)
    shadowOf(context().getSystemService(AccessibilityManager::class.java)).setEnabledAccessibilityServiceList(listOf(service))
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26, 30, 36])
class ScanOnDeviceTest {
    private fun scan() = runBlocking { context().findAppReviews { _, _ -> } }.associateBy { it.app.packageName }

    @Test
    fun dailyCheckNotifiesOnceAndOnlyAboutNewAccess() {
        ChangeStore::class.java.getDeclaredField("instance").apply { isAccessible = true }.set(null, null)
        val store = ChangeStore.get(context())
        store.dailyCheck = true
        val notifications = shadowOf(context().getSystemService(NotificationManager::class.java))
        fun check(at: Int) {
            val job = Robolectric.buildService(DailyCheckJob::class.java).create().get()
            assertTrue(job.onStartJob(Shadow.newInstanceOf(JobParameters::class.java)))
            val deadline = System.currentTimeMillis() + 10_000
            while (!shadowOf(job).isJobFinished && System.currentTimeMillis() < deadline) {
                Thread.sleep(20)
                shadowOf(Looper.getMainLooper()).idle()
            }
            assertTrue("check $at did not finish", shadowOf(job).isJobFinished)
        }
        install("test.a", "First", 34, permission.CAMERA to false)
        check(1)
        assertEquals("the first check only remembers", 0, notifications.size())
        install("test.b", "Harmless", 34)
        check(2)
        assertEquals("a new app without access is no reason to notify", 0, notifications.size())
        install("test.a", "First", 34, permission.CAMERA to true)
        check(3)
        assertEquals(1, notifications.size())
        context().getSystemService(NotificationManager::class.java).cancelAll()
        check(4)
        assertEquals("the same change is not repeated", 0, notifications.size())

        DailyCheckJob.schedule(context())
        val scheduler = context().getSystemService(JobScheduler::class.java)
        assertNotNull(scheduler.allPendingJobs.singleOrNull())
        DailyCheckJob.cancel(context())
        assertTrue(scheduler.allPendingJobs.isEmpty())
    }

    @Test
    fun switchInSettingsIsReadWhereAndroidAllowsItAndUnknownElsewhere() {
        defineSpecialAccess(permission.PACKAGE_USAGE_STATS)
        install("test.on", "On", 34, permission.PACKAGE_USAGE_STATS to false)
        install("test.off", "Off", 34, permission.PACKAGE_USAGE_STATS to true)
        val ops = shadowOf(context().getSystemService(AppOpsManager::class.java))
        for ((name, mode) in listOf("test.on" to AppOpsManager.MODE_ALLOWED, "test.off" to AppOpsManager.MODE_IGNORED)) {
            val uid = context().packageManager.getApplicationInfo(name, 0).uid
            ops.setMode(AppOpsManager.OPSTR_GET_USAGE_STATS, uid, name, mode)
        }
        val reviews = scan()
        val readable = Build.VERSION.SDK_INT >= 30
        assertEquals(if (readable) HomeAccessGroup.GRANTED else HomeAccessGroup.UNKNOWN, reviews.getValue("test.on").homeAccessGroup())
        assertEquals(if (readable) HomeAccessGroup.KNOWN_NO_GRANT else HomeAccessGroup.UNKNOWN, reviews.getValue("test.off").homeAccessGroup())
    }

    @Test
    fun appWithoutPermissionsButWithAnEnabledServiceIsNotListedAsHarmless() {
        install("test.reader", "Reader", 34)
        install("test.notes", "Notes", 34)
        install("test.plain", "Plain", 34)
        enableAccessibility("test.reader")
        Settings.Secure.putString(context().contentResolver, "enabled_notification_listeners", "test.notes/test.notes.Listener")
        val reviews = scan()
        assertEquals(PermissionCategory.ACCESSIBILITY, reviews.getValue("test.reader").enabledServices().single().category)
        assertEquals(PermissionCategory.NOTIFICATION_ACCESS, reviews.getValue("test.notes").enabledServices().single().category)
        assertEquals(HomeAccessGroup.KNOWN_NO_GRANT, reviews.getValue("test.plain").homeAccessGroup())
    }

    @Test
    fun accessibilityServiceCountsAsOnWhileAndroidIsStillConnectingIt() {
        install("test.reader", "Reader", 34)
        Settings.Secure.putString(
            context().contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, "test.other/.Service:test.reader/test.reader.Service"
        )
        assertEquals(PermissionCategory.ACCESSIBILITY, scan().getValue("test.reader").enabledServices().single().category)
    }

    @Test
    fun undrawableIconKeepsThePermissionReport() {
        install("test.icon", " ", 34, permission.CAMERA to true, shared = "test.shared")
        @Suppress("DEPRECATION")
        shadowOf(context().packageManager).setApplicationIcon("test.icon", BitmapDrawable())
        val report = context().readAppPermissionReport("test.icon")
        assertNull(report.icon)
        assertEquals("test.icon", report.app.label)
        assertTrue(report.review.hasSensitiveGrant)
        assertTrue(report.sharedUid)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26, 30, 36], qualifiers = "w400dp-h800dp")
class ScanScreensTest {
    private val compose = createAndroidComposeRule<MainActivity>()

    // The first scan starts with the activity, so the fake apps have to be there before it.
    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(object : ExternalResource() {
        override fun before() {
            context().getSharedPreferences("home", Context.MODE_PRIVATE).edit { putBoolean("agreed", true) }
            install("test.reader", "Čtečka", 34, permission.CAMERA to true)
            @Suppress("DEPRECATION")
            shadowOf(context().packageManager).setApplicationIcon("test.reader", BitmapDrawable())
            enableAccessibility("test.reader")
            install("cz.tmobile.oneapp", "Můj T-Mobile", 34)
        }
    }).around(compose)

    private fun openFromAllApps(label: String) {
        val all = context().getString(R.string.home_show_all)
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(all))
        compose.onNodeWithText(all).performClick()
        compose.onNodeWithText(context().getString(R.string.scan_filter_all)).performClick()
        compose.waitUntil(20_000) { compose.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(label).performClick()
    }

    @Test
    @Config(qualifiers = "en-rUS-w400dp-h800dp-night", fontScale = 1.5f)
    fun textsAreMarkedAsCzechAndOtherSettingsOfThePhoneStay() {
        val configuration = compose.activity.resources.configuration
        assertEquals("cs", configuration.locales[0].language)
        assertEquals(1.5f, configuration.fontScale)
        assertEquals(Configuration.UI_MODE_NIGHT_YES, configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK)
        assertEquals(context().getColor(R.color.window_background), DarkColors.background.toArgb())
    }

    @Test
    fun screenReaderHearsTheNameOfEveryOpenedScreen() {
        fun named(title: Int) = SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, context().getString(title))
        compose.onNode(named(R.string.home_title)).assertExists()
        val all = context().getString(R.string.home_show_all)
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(all))
        compose.onNodeWithText(all).performClick()
        compose.onNode(named(R.string.scan_results)).assertExists()
        compose.onNode(named(R.string.home_title)).assertDoesNotExist()
    }

    @Test
    fun detailOfAnAppWithAnUndrawableIconShowsItsEnabledService() {
        openFromAllApps("Čtečka")
        compose.waitUntil(20_000) {
            compose.onAllNodesWithText(context().getString(R.string.layer_allowed)).fetchSemanticsNodes().isNotEmpty()
        }
        // The enabled service has its own row, separate from the summary above the layers.
        val enabled = context().getString(R.string.service_enabled)
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(enabled))
        compose.onNodeWithText(enabled).assertIsDisplayed()
    }

    @Test
    fun declaredLayerShowsDataPurposeRecipientAndSource() {
        openFromAllApps("Můj T-Mobile")
        val declared = context().getString(R.string.layer_declared)
        compose.waitUntil(20_000) { compose.onAllNodesWithText(declared).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(declared).performClick()
        val purchases = publisherDataCatalog.getValue("cz.tmobile.oneapp")
            .single { it.data == DeclaredData.PURCHASE_HISTORY }
        for (text in listOf(
            context().getString(R.string.policy_named_recipients, "Facebook"),
            context().getString(DeclaredData.PURCHASE_HISTORY.title),
            context().getString(R.string.data_recipients, context().getString(R.string.recipient_ad_partners)),
            context().getString(R.string.publisher_passage, purchases.source.passage)
        )) {
            compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text))
            compose.onNodeWithText(text).assertIsDisplayed()
        }
    }

    @Test
    fun allAppsOpenOnTheFullListEvenAfterAnotherFilterWasUsed() {
        val all = context().getString(R.string.home_show_all)
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(all))
        compose.onNodeWithText(all).performClick()
        compose.onNodeWithText(context().getString(R.string.home_access_granted)).performClick()
        compose.onNodeWithContentDescription(context().getString(R.string.publisher_back)).performClick()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(all))
        compose.onNodeWithText(all).performClick()
        compose.onNodeWithText(context().getString(R.string.scan_filter_all)).assertIsSelected()
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26, 30, 36], qualifiers = "w400dp-h800dp")
class FirstStartTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun text(id: Int) = context().getString(id)

    private fun scan() = ViewModelProvider(compose.activity)[ScanViewModel::class.java].status

    @Test
    fun appsAreReadOnlyAfterTheUserAgrees() {
        compose.onNodeWithText(text(R.string.intro_next)).performClick()
        compose.onNodeWithText(text(R.string.intro_limits_title)).assertIsDisplayed()
        // Back returns to the previous step instead of closing the app.
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithText(text(R.string.intro_purpose_title)).assertIsDisplayed()
        // Skipping leads to the question and does not answer it.
        compose.onNodeWithText(text(R.string.intro_skip)).performClick()
        compose.onNodeWithText(text(R.string.intro_consent_title)).assertIsDisplayed()
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText(text(R.string.intro_consent_title)).assertIsDisplayed()
        assertEquals("The scan did not wait", ScanStatus(), scan())

        compose.onNodeWithText(text(R.string.intro_agree)).performClick()
        compose.onNodeWithText(text(R.string.home_title)).assertIsDisplayed()
        compose.waitUntil(20_000) { scan().snapshot != null }
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText(text(R.string.home_title)).assertIsDisplayed()
    }

    @Test
    fun otherAppsCannotOpenAPageBeforeTheUserAgrees() {
        compose.runOnUiThread {
            InstrumentationRegistry.getInstrumentation().callActivityOnNewIntent(compose.activity, Intent(MainActivity.ACTION_CHANGES))
        }
        compose.onNodeWithText(text(R.string.intro_purpose_title)).assertIsDisplayed()
    }

    @Test
    fun introductionOpensAgainFromTheMainScreen() {
        compose.onNodeWithText(text(R.string.intro_skip)).performClick()
        compose.onNodeWithText(text(R.string.intro_agree)).performClick()
        // The results add rows to the main screen and would move the link.
        compose.waitUntil(20_000) { scan().snapshot != null }
        val again = text(R.string.intro_again)
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(again))
        compose.onNodeWithText(again).performClick()
        compose.onNodeWithText(text(R.string.intro_purpose_title)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.intro_skip)).performClick()
        compose.onNodeWithText(again).assertIsDisplayed()
    }
}
