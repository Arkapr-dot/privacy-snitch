package com.privacysnitch.probe

import android.app.UiAutomation
import android.os.Build
import android.os.SystemClock
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Configurator
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
        if (Build.VERSION.SDK_INT >= 27) snitch.shell("cmd notification disallow_listener $PROBE/$PROBE.ProbeListener")
        else snitch.shell("settings delete secure enabled_notification_listeners")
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
        snitch.shell("settings put secure enabled_accessibility_services $PROBE/$PROBE.ProbeAccessibility")
        snitch.shell("settings put secure accessibility_enabled 1")
        SystemClock.sleep(3000)
        snitch.openDetail(LABEL)
        snitch.scrollTo(By.text(snitch.text("permission_group_accessibility")))
        snitch.screenshot("accessibility-on")
    }

    @Test
    fun notificationListenerIsShownOnlyWhileOn() {
        snitch.openDetail(LABEL)
        assertNull(snitch.find(By.text(snitch.text("permission_group_notification_access"))))
        if (Build.VERSION.SDK_INT >= 27) snitch.shell("cmd notification allow_listener $PROBE/$PROBE.ProbeListener")
        else snitch.shell("settings put secure enabled_notification_listeners $PROBE/$PROBE.ProbeListener")
        SystemClock.sleep(3000)
        snitch.openDetail(LABEL)
        snitch.scrollTo(By.text(snitch.text("permission_group_notification_access")))
        snitch.screenshot("listener-on")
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
