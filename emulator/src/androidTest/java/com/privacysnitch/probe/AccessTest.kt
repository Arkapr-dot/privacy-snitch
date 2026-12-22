package com.privacysnitch.probe

import android.app.UiAutomation
import android.os.Build
import android.os.SystemClock
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Configurator
import androidx.test.uiautomator.Until
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description

private const val PROBE = "com.privacysnitch.probe"

/** Android keeps some access behind its own switches. Checks the detail against their real state. */
class AccessTest {
    init {
        // UI Automator otherwise turns off every other accessibility service while it runs.
        Configurator.getInstance().uiAutomationFlags = UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES
    }

    private val snitch = Snitch()

    @get:Rule
    val evidence = object : TestWatcher() {
        override fun failed(e: Throwable, description: Description) = snitch.screenshot("failed-${description.methodName}")
    }

    @After
    fun restore() {
        snitch.shell("settings delete secure enabled_accessibility_services")
        listener(false)
        snitch.shell("appops set $PROBE SYSTEM_ALERT_WINDOW default")
        snitch.shell("appops set $PROBE GET_USAGE_STATS default")
    }

    @Test
    fun overlayStateFollowsItsSwitch() =
        checkSwitch("SYSTEM_ALERT_WINDOW", "permission_operations_group", "perm_extra_system_alert_window_title")

    @Test
    fun usageAccessStateFollowsItsSwitch() =
        checkSwitch("GET_USAGE_STATS", "permission_group_usage", "perm_personal_package_usage_stats_title")

    @Test
    fun accessibilityServiceIsShownOnlyWhileOn() {
        snitch.openDetail(LABEL)
        assertNull(snitch.find(By.text(snitch.text("permission_group_accessibility"))))
        accessibility(true)
        snitch.openDetail(LABEL)
        snitch.scrollTo(By.text(snitch.text("permission_group_accessibility")))
        snitch.screenshot("accessibility-on")
    }

    @Test
    fun notificationListenerIsShownOnlyWhileOn() {
        snitch.openDetail(LABEL)
        assertNull(snitch.find(By.text(snitch.text("permission_group_notification_access"))))
        listener(true)
        snitch.openDetail(LABEL)
        snitch.scrollTo(By.text(snitch.text("permission_group_notification_access")))
        snitch.screenshot("listener-on")
    }

    /** Compares real scans: access is gained, then lost, then gained while only the daily check looks. */
    @Test
    fun changesOfAccessAreFoundAndAnnounced() {
        snitch.allowNotifications()
        accessibility(false)
        snitch.open()
        SystemClock.sleep(2000)

        accessibility(true)
        openChanges()
        snitch.waitFor(By.text(snitch.text("change_granted")))
        snitch.screenshot("change-granted")
        snitch.act(By.text(snitch.text("daily_check"))) { click() }
        snitch.act(By.text(snitch.text("consent_agree"))) { click() }
        snitch.waitFor(By.text(snitch.text("home_on")))

        accessibility(false)
        openChanges()
        snitch.waitFor(By.text(snitch.text("change_removed")))
        snitch.device.pressHome()

        accessibility(true)
        snitch.note("Daily check: " + snitch.shell("cmd jobscheduler run -f ${Snitch.PACKAGE} 1"))
        snitch.device.openNotification()
        snitch.waitFor(By.text(snitch.text("changes_notification_title")), 60_000)
        snitch.screenshot("changes-notification")
        snitch.act(By.text(snitch.text("changes_notification_title"))) { click() }
        assertTrue(
            "The notification did not open the changes. Visible: ${snitch.visibleTexts()}",
            snitch.device.wait(Until.hasObject(By.pkg(Snitch.PACKAGE).text(snitch.text("daily_check"))), 60_000)
        )
        snitch.act(By.text(snitch.text("daily_check"))) { click() }
        snitch.waitFor(By.text(snitch.text("monitor_off")))
    }

    /** Turns one access off while the guide waits behind Settings, and keeps the other one. */
    @Test
    fun cleanupShowsWhatChangedInSettingsAndRemembersWhatIsKept() {
        snitch.usageAccess(false)
        accessibility(true)
        listener(true)
        openCleanup()
        snitch.act(By.text(snitch.text("cleanup_start"))) { click() }
        findInCleanup()
        snitch.screenshot("cleanup-step")
        snitch.tap(By.text(snitch.text("service_notifications_open")))
        assertTrue(
            "Settings did not open. Visible: ${snitch.visibleTexts()}",
            snitch.device.wait({ it.currentPackageName != Snitch.PACKAGE }, Snitch.TIMEOUT)
        )
        snitch.screenshot("cleanup-settings")
        listener(false)
        snitch.device.pressBack()
        val removed = snitch.text("cleanup_removed", snitch.text("permission_group_notification_access"))
        snitch.waitFor(By.text(removed))
        snitch.screenshot("cleanup-changed")
        snitch.tap(By.text(snitch.text("cleanup_keep")))
        while (snitch.device.wait(Until.hasObject(By.text(snitch.pattern("cleanup_position"))), 2000)) {
            snitch.tap(By.text(snitch.text("cleanup_finish")))
        }
        snitch.scrollTo(By.text(removed))
        snitch.screenshot("cleanup-summary")

        // Another start of the app still knows the decision, until the user takes it back.
        openCleanup()
        snitch.scrollTo(By.text(LABEL))
        snitch.screenshot("cleanup-kept")
        snitch.tap(By.text(snitch.text("cleanup_offer_again")))
        assertTrue(snitch.device.wait(Until.gone(By.text(snitch.text("cleanup_offer_again"))), Snitch.TIMEOUT))
    }

    private fun openCleanup() {
        snitch.open()
        snitch.tap(By.text(snitch.text("cleanup_title")))
        snitch.waitFor(By.text(snitch.text("cleanup_intro")))
    }

    /** Preinstalled apps can come first. */
    private fun findInCleanup() {
        repeat(30) {
            snitch.waitFor(By.text(snitch.pattern("cleanup_position")))
            if (snitch.device.wait(Until.hasObject(By.text(LABEL)), 1000)) return
            snitch.tap(By.text(snitch.text("cleanup_skip")))
        }
        throw AssertionError("$LABEL was not offered. Visible: ${snitch.visibleTexts()}")
    }

    private fun listener(on: Boolean) {
        if (Build.VERSION.SDK_INT >= 27) {
            snitch.shell("cmd notification ${if (on) "allow" else "disallow"}_listener $PROBE/$PROBE.ProbeListener")
        } else if (on) snitch.shell("settings put secure enabled_notification_listeners $PROBE/$PROBE.ProbeListener")
        else snitch.shell("settings delete secure enabled_notification_listeners")
        SystemClock.sleep(3000)
    }

    private fun openChanges() {
        snitch.open()
        // The comparison follows right after the results.
        SystemClock.sleep(2000)
        snitch.tap(By.text(snitch.text("changes_title")))
        snitch.waitFor(By.text(snitch.text("daily_check")))
    }

    private fun accessibility(on: Boolean) {
        if (on) {
            snitch.shell("settings put secure enabled_accessibility_services $PROBE/$PROBE.ProbeAccessibility")
            snitch.shell("settings put secure accessibility_enabled 1")
        } else snitch.shell("settings delete secure enabled_accessibility_services")
        SystemClock.sleep(3000)
    }

    /** Before Android 11 other apps cannot read these switches, so the state must stay unknown. */
    private fun checkSwitch(operation: String, group: String, title: String) {
        val readable = Build.VERSION.SDK_INT >= 30
        for ((mode, state) in listOf("allow" to "permission_granted", "ignore" to "permission_denied")) {
            snitch.shell("appops set $PROBE $operation $mode")
            snitch.openDetail(LABEL)
            snitch.find(By.text(snitch.text("phone_access_show_all")))?.click()
            snitch.scrollToTop()
            // The same name is also among the connections at the top, where it does not open anything.
            snitch.tap(By.clickable(true).hasDescendant(By.text(snitch.text(group))))
            val selector = By.clickable(true).hasDescendant(By.text(snitch.text(title)))
            snitch.scrollTo(selector)
            snitch.nudgeUp()
            val row = snitch.waitFor(selector)
            snitch.screenshot("$operation-$mode")
            assertEquals(
                "$operation set to $mode",
                snitch.text(if (readable) state else "permission_status_unavailable"),
                row.findObjects(By.clazz("android.widget.TextView")).map { it.text }.last { it != snitch.text(title) }
            )
        }
    }
}
