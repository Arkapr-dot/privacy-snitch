package com.privacysnitch.probe

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.os.Build
import android.os.SystemClock
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import java.net.HttpURLConnection
import java.net.URL
import java.util.regex.Pattern
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeFalse
import org.junit.Assume.assumeNotNull
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description

internal const val LABEL = "Sonda"

class DeviceTest {
    private val snitch = Snitch()

    @get:Rule
    val evidence = object : TestWatcher() {
        override fun failed(e: Throwable, description: Description) = snitch.screenshot("failed-${description.methodName}")

        override fun finished(description: Description) {
            if ("UseIsRecorded" !in description.methodName) return
            // What the monitor had to work with when it decided which app was on screen.
            snitch.shell("dumpsys usagestats").lines()
                .filter { "MOVE_TO_" in it || "ACTIVITY_" in it }.takeLast(80).forEach { snitch.note(it.trim()) }
        }
    }

    @Before
    fun prepare() {
        snitch.usageAccess(true)
        snitch.allowNotifications()
        snitch.device.setOrientationNatural()
    }

    @Test
    fun everyScreenOpens() = snitch.visitEveryScreen()

    @Test
    fun playBuildHasNoServerLookups() {
        assumeFalse(snitch.showsServerLookups)
        val installed = InstrumentationRegistry.getInstrumentation().targetContext.packageManager
            .getPackageInfo(Snitch.PACKAGE, PackageManager.GET_PERMISSIONS or PackageManager.GET_SERVICES)
        assertFalse("It asks for the internet", Manifest.permission.INTERNET in installed.requestedPermissions.orEmpty())
        assertFalse(
            "It contains a VPN",
            installed.services.orEmpty().any { it.permission == Manifest.permission.BIND_VPN_SERVICE }
        )
        val mention = By.text(Pattern.compile(".*(VPN|DNS|[Dd]otaz\\w* na server).*", Pattern.DOTALL))
        for (page in listOf(null, "timeline_title", "privacy_policy_open")) {
            snitch.open()
            if (page != null) snitch.tap(By.text(snitch.text(page)))
            snitch.device.waitForIdle()
            assertNull("Mentioned on ${page ?: "home"}", snitch.find(mention)?.text)
        }
    }

    /** The other tests allow notifications in advance. A person is asked only after monitoring has started. */
    @Test
    fun monitoringShowsItsNotificationOnceAllowed() {
        assumeTrue(Build.VERSION.SDK_INT >= 33)
        val permission = "${Snitch.PACKAGE} ${Manifest.permission.POST_NOTIFICATIONS}"
        val allow = By.res(Pattern.compile(".*:id/permission_allow_button"))
        snitch.monitoring(on = false)
        snitch.device.pressHome()
        snitch.shell("pm revoke $permission")
        snitch.shell("pm clear-permission-flags $permission user-set user-fixed")
        SystemClock.sleep(3000)

        snitch.openTimeline()
        snitch.act(By.checkable(true).hasDescendant(By.text(snitch.text("monitor_switch")))) { click() }
        snitch.act(By.text(snitch.text("consent_agree"))) { click() }
        snitch.waitFor(allow)
        SystemClock.sleep(3000) // Monitoring starts behind the question.
        snitch.act(allow) { click() }
        snitch.waitFor(By.text(snitch.pattern("monitor_running")))
        SystemClock.sleep(2000)
        assertNull("The notification counts as hidden", snitch.device.findObject(By.text(snitch.text("monitor_notification_hidden"))))

        snitch.device.openNotification()
        snitch.waitFor(By.text(snitch.text("monitor_notification_title")))
        snitch.screenshot("monitoring-notification")
        snitch.device.pressBack()
        snitch.monitoring(on = false)
    }

    @Test
    fun introductionIsShownOnce() {
        // Android closes the old screen in the background and would close a new one with it.
        snitch.device.pressHome()
        snitch.shell("pm clear ${Snitch.PACKAGE}")
        SystemClock.sleep(3000)
        prepare()
        snitch.open()
        snitch.waitFor(By.text(snitch.text("intro_text")))
        snitch.screenshot("introduction")
        snitch.act(By.text(snitch.text("intro_close"))) { click() }
        assertTrue(snitch.device.wait(Until.gone(By.text(snitch.text("intro_text"))), Snitch.TIMEOUT))

        snitch.device.pressHome()
        snitch.shell("am force-stop ${Snitch.PACKAGE}")
        snitch.open()
        assertNull("The introduction came back", snitch.device.findObject(By.text(snitch.text("intro_text"))))
    }

    @Test
    fun detailStartsWithConnections() {
        snitch.openDetail(LABEL)
        snitch.waitFor(By.text(snitch.text("connections_title")))
        val declared = snitch.scrollTo(By.text(snitch.text("layer_declared")))
        snitch.screenshot("detail")
        // Either both are visible in this order, or the first one has already scrolled away.
        snitch.device.findObject(By.text(snitch.text("connections_title")))?.let {
            assertTrue("Connections are below the layers", it.visibleBounds.top < declared.visibleBounds.top)
        }
    }

    @Test
    fun screensSurviveRotation() {
        snitch.openDetail(LABEL)
        snitch.device.setOrientationLeft()
        snitch.waitFor(By.text(LABEL))
        snitch.screenshot("detail-landscape")
        snitch.assertAlive()
        snitch.device.setOrientationNatural()
        snitch.waitFor(By.text(LABEL))
        snitch.assertAlive()
    }

    @Test
    fun librariesAreReadFromInstalledApps() {
        // The probe is tiny, the others are large and preinstalled.
        for (label in listOf(LABEL, "Chrome", "Settings", "Photos")) {
            if (!isInstalled(label)) continue
            snitch.openDetail(label)
            snitch.tap(By.text(snitch.text("sdk_title")))
            val started = SystemClock.elapsedRealtime()
            val done = Pattern.compile(
                listOf("sdk_none", "sdk_count", "sdk_failed").joinToString("|") { snitch.pattern(it).pattern() }
            )
            // The result can appear below the edge of the screen.
            var found: String? = null
            while (found == null && SystemClock.elapsedRealtime() - started < 60_000) {
                found = (snitch.device.wait(Until.findObject(By.text(done)), 2000) ?: snitch.find(By.text(done)))?.text
            }
            val result = checkNotNull(found) { "No result for $label. Visible: ${snitch.visibleTexts()}" }
            snitch.note("Libraries in $label after ${SystemClock.elapsedRealtime() - started} ms: $result")
            snitch.screenshot("libraries-$label")
            snitch.assertAlive()
            assertFalse("$label could not be read", result == snitch.text("sdk_failed"))
        }
    }

    @Test
    fun sharingLinksOpen() {
        for (button in listOf("sharing_ad_id_open", "request_access_button", "request_objection_button")) {
            snitch.open()
            snitch.tap(By.text(snitch.text("sharing_title")))
            snitch.tap(By.text(snitch.text(button)))
            assertTrue(
                "$button opened nothing. Visible: ${snitch.visibleTexts()}",
                snitch.device.wait({ it.currentPackageName != Snitch.PACKAGE }, Snitch.TIMEOUT)
            )
            snitch.note("$button opened ${snitch.device.currentPackageName}")
            snitch.screenshot(button)
            snitch.device.pressBack()
        }
    }

    private fun isInstalled(label: String): Boolean {
        val manager = InstrumentationRegistry.getInstrumentation().targetContext.packageManager
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return manager.queryIntentActivities(launcher, 0).any { it.loadLabel(manager).toString() == label }
    }

    @Test
    fun dataUsageAsksForAccessFirst() {
        snitch.usageAccess(false)
        snitch.openDetail(LABEL)
        snitch.tap(By.text(snitch.text("layer_sent")))
        snitch.tap(By.text(snitch.text("data_usage_open_access")))
        assertTrue(snitch.device.wait({ it.currentPackageName != Snitch.PACKAGE }, Snitch.TIMEOUT))
        snitch.screenshot("usage-access-settings")
    }

    @Test
    fun dataUsageCountsWhatAnAppSent() {
        val sent = 6_000_000
        val connection = URL("http://10.0.2.2:8099/upload").openConnection() as HttpURLConnection
        connection.requestMethod = "POST"
        connection.doOutput = true
        connection.setFixedLengthStreamingMode(sent)
        connection.outputStream.use { out -> repeat(sent / 10_000) { out.write(ByteArray(10_000)) } }
        assertEquals(200, connection.responseCode)
        snitch.shell("dumpsys netstats --poll")
        SystemClock.sleep(3000)

        snitch.openDetail(LABEL)
        snitch.tap(By.text(snitch.text("layer_sent")))
        val shown = snitch.scrollTo(By.text(snitch.pattern("data_usage_sent"))).text
        snitch.screenshot("data-usage")
        val value = checkNotNull(Regex("""(\d+)[.,]?(\d*)\D*MB""").find(shown)) { "Expected megabytes, but got: $shown" }
        // At least what was sent now, and not wildly more after several runs on the same emulator.
        assertTrue("Sent 6 MB, but the app says: $shown", value.groupValues[1].toInt() in 6..60)

        snitch.open()
        snitch.tap(By.text(snitch.text("data_overview_title")))
        snitch.waitFor(By.text(snitch.text("data_overview_summary")))
        snitch.screenshot("data-overview")
        snitch.scrollTo(By.text(LABEL))
    }

    @Test
    fun frontCameraUseIsRecordedInAGameWithAnAlert() {
        val alerts = useCamera(CameraCharacteristics.LENS_FACING_FRONT)
        val alert = snitch.text("alert_text", snitch.text("observed_front_camera"), LABEL)
        assertTrue("No alert about the front camera", alert in alerts)
        val explained = "$alert ${snitch.text("context_front_camera")}"
        if (explained !in alerts) {
            // Some versions leave the long text out of the dump, so look at what a person sees.
            snitch.device.openNotification()
            snitch.waitFor(By.textStartsWith(explained))
            snitch.device.pressHome()
        }

        snitch.openTimeline()
        snitch.screenshot("timeline-front-camera")
        snitch.scrollTo(By.text(snitch.text("observed_front_camera")))
        snitch.scrollTo(By.text(snitch.text("timeline_on_screen", LABEL)))
        snitch.scrollTo(By.text(reason("context_front_camera")))
        assertNotNull("The end was not recorded", snitch.device.findObject(By.text(snitch.pattern("timeline_seconds"))))

        snitch.openDetail(LABEL)
        snitch.tap(By.text(snitch.text("layer_observed")))
        snitch.scrollTo(By.text(Pattern.compile(".*" + Pattern.quote(snitch.text("observed_front_camera")) + ".*", Pattern.DOTALL)))
        snitch.screenshot("detail-observed")
    }

    @Test
    fun backCameraUseIsRecordedInAGameWithoutAnAlert() {
        val alerts = useCamera(CameraCharacteristics.LENS_FACING_BACK)
        assertFalse(
            "An alert about the back camera",
            snitch.text("alert_text", snitch.text("observed_back_camera"), LABEL) in alerts
        )
        snitch.openTimeline()
        snitch.screenshot("timeline-back-camera")
        snitch.scrollTo(By.text(snitch.text("observed_back_camera")))
        snitch.scrollTo(By.text(reason("context_game_camera")))
    }

    /** Uses the camera with monitoring on and returns the notifications shown meanwhile. */
    private fun useCamera(facing: Int): String {
        snitch.monitoring(on = true)
        snitch.clearTimeline()
        val probe = startProbe()
        val opened = probe.openCamera(facing)
        assumeNotNull(opened)
        assertTrue("The probe could not open the camera", opened == true)
        SystemClock.sleep(4000)
        val notifications = snitch.shell("dumpsys notification --noredact")
        probe.runOnUiThread { probe.closeCamera() }
        SystemClock.sleep(1500)
        return notifications
    }

    private fun reason(name: String) = snitch.text("context_type", snitch.text("type_game")) + " " + snitch.text(name)

    @Test
    fun microphoneUseIsRecorded() {
        snitch.monitoring(on = true)
        snitch.clearTimeline()
        val probe = startProbe()
        assertTrue("The probe could not record", probe.startRecording())
        SystemClock.sleep(3000)
        probe.stopRecording()
        SystemClock.sleep(1500)

        snitch.openTimeline()
        snitch.screenshot("timeline-microphone")
        snitch.scrollTo(By.text(snitch.text("observed_microphone")))
        snitch.scrollTo(By.text(snitch.text("timeline_on_screen", LABEL)))
        assertNotNull("The end was not recorded", snitch.device.findObject(By.text(snitch.pattern("timeline_seconds"))))
    }

    @Test
    fun monitoringStopsFromTheNotification() {
        snitch.monitoring(on = true)
        assertTrue(monitorRuns())
        snitch.device.pressHome()
        val button = snitch.openMonitorNotification()
        snitch.screenshot("notification")
        snitch.note("Stop action in the notification: ${if (button != null) "visible" else "not found"}")
        if (button != null) {
            button.click()
            SystemClock.sleep(2000)
            assertFalse("The monitor still runs", monitorRuns())
        }
        snitch.device.pressHome()
        snitch.monitoring(on = false)
        assertFalse(monitorRuns())
    }

    private fun monitorRuns() = "ObservationService" in snitch.shell("dumpsys activity services ${Snitch.PACKAGE}")

    private fun startProbe(): ProbeActivity {
        for (permission in listOf("CAMERA", "RECORD_AUDIO")) {
            snitch.shell("pm grant com.privacysnitch.probe android.permission.$permission")
        }
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val intent = Intent(instrumentation.targetContext, ProbeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val activity = instrumentation.startActivitySync(intent) as ProbeActivity
        // The monitor reads usage events, which Android writes with a short delay.
        SystemClock.sleep(1000)
        return activity
    }
}

/** Run by emulator/run.sh around a restart and an update of the app. */
class RestartTest {
    private val snitch = Snitch()

    @Test
    fun turnMonitoringOn() {
        snitch.usageAccess(true)
        snitch.allowNotifications()
        snitch.monitoring(on = true)
    }

    @Test
    fun monitoringIsStillOn() {
        assertTrue(
            "Monitoring did not resume by itself on Android ${Build.VERSION.RELEASE}",
            "ObservationService" in snitch.shell("dumpsys activity services ${Snitch.PACKAGE}")
        )
        snitch.openTimeline()
        snitch.waitFor(By.text(snitch.pattern("monitor_running")))
        snitch.screenshot("after-restart")
    }
}

/** For Android 17, whose emulator crashes as soon as any app is left or started again. */
class OneVisitTest {
    private val snitch = Snitch(oneVisit = true)

    @get:Rule
    val evidence = object : TestWatcher() {
        override fun failed(e: Throwable, description: Description) = snitch.screenshot("failed-${description.methodName}")
    }

    @Test
    fun wholeAppWorksInOneVisit() {
        snitch.usageAccess(true)
        snitch.allowNotifications()
        snitch.open()
        snitch.act(By.text(snitch.text("intro_close"))) { click() }
        snitch.screenshot("home")
        for (page in listOf(
            "phone_system_title", "timeline_title", "sharing_title", "data_overview_title", "privacy_policy_open", "home_show_all"
        )) {
            snitch.open()
            snitch.tap(By.text(snitch.text(page)))
            snitch.device.waitForIdle()
            SystemClock.sleep(1500)
            snitch.screenshot(page)
            snitch.find(By.text("no such text"))
            snitch.assertAlive()
        }
        snitch.openDetail(LABEL)
        snitch.waitFor(By.text(snitch.text("connections_title")))
        snitch.screenshot("detail")

        snitch.monitoring(on = true)
        val stop = checkNotNull(snitch.openMonitorNotification()) { "No stop action in the notification" }
        snitch.screenshot("notification")
        stop.click()
        snitch.device.pressBack()
        snitch.monitoring(on = false)
        assertFalse(
            "The monitor still runs",
            "ObservationService" in snitch.shell("dumpsys activity services ${Snitch.PACKAGE}")
        )
        // Stays on for the restart that follows.
        snitch.monitoring(on = true)
        snitch.assertAlive()
    }
}
