package com.privacysnitch.probe

import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import java.io.File
import java.util.regex.Pattern
import org.junit.Assert.assertTrue
import org.junit.Assert.fail

/**
 * Drives the installed Privacy Snitch from outside, the way a person does. Texts come from the
 * installed app's own resources, so rewording them does not break the tests.
 */
class Snitch {
    val instrumentation: Instrumentation = InstrumentationRegistry.getInstrumentation()
    val device: UiDevice = UiDevice.getInstance(instrumentation)
    private val context: Context = instrumentation.targetContext
    private val resources = context.packageManager.getResourcesForApplication(PACKAGE)

    fun text(name: String, vararg arguments: Any): String {
        val id = resources.getIdentifier(name, "string", PACKAGE)
        check(id != 0) { "Privacy Snitch has no text named $name" }
        return if (arguments.isEmpty()) resources.getString(id) else resources.getString(id, *arguments)
    }

    /** Matches a text with placeholders, whatever values are filled in. */
    fun pattern(name: String): Pattern = Pattern.compile(
        text(name).split(PLACEHOLDER).joinToString("(.+)") { Pattern.quote(it.replace("%%", "%")) }, Pattern.DOTALL
    )

    fun shell(command: String): String = device.executeShellCommand(command)

    fun usageAccess(allowed: Boolean) {
        shell("appops set $PACKAGE GET_USAGE_STATS ${if (allowed) "allow" else "deny"}")
    }

    fun allowNotifications() {
        if (Build.VERSION.SDK_INT >= 33) shell("pm grant $PACKAGE android.permission.POST_NOTIFICATIONS")
    }

    /** Opens the main screen in a new task and waits for the scan. */
    fun open() {
        device.wakeUp()
        shell("wm dismiss-keyguard")
        context.startActivity(
            checkNotNull(context.packageManager.getLaunchIntentForPackage(PACKAGE))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
        waitFor(By.text(text("home_title")))
        waitFor(By.text(pattern("scan_time")), 60_000)
    }

    fun openTimeline() {
        open()
        scrollTo(By.text(text("timeline_title"))).click()
        waitFor(By.text(text("monitor_switch")))
    }

    /** Opens the detail of an app through the full list, as a person without a shortcut would. */
    fun openDetail(label: String) {
        open()
        scrollTo(By.text(text("home_show_all"))).click()
        waitFor(By.text(text("scan_filter_all"))).click()
        waitFor(By.clazz("android.widget.EditText")).text = label
        waitFor(By.text(label).clazz("android.widget.TextView")).click()
        val started = SystemClock.elapsedRealtime()
        waitFor(By.text(text("layer_allowed")))
        note("Detail of $label opened after ${SystemClock.elapsedRealtime() - started} ms")
    }

    /** Scrolls back to the start of the current page. */
    fun scrollToTop() {
        val list = device.findObject(By.pkg(PACKAGE).scrollable(true)) ?: return
        list.setGestureMargin(device.displayHeight / 10)
        repeat(20) { if (!list.scroll(Direction.UP, 0.8f)) return }
    }

    fun monitoring(on: Boolean) {
        openTimeline()
        val switch = waitFor(By.checkable(true).hasDescendant(By.text(text("monitor_switch"))))
        if (switch.isChecked != on) {
            switch.click()
            if (on) waitFor(By.text(text("consent_agree"))).click()
        }
        waitFor(By.text(if (on) pattern("monitor_running") else Pattern.compile(Pattern.quote(text("monitor_off")))))
    }

    fun openNetwork() {
        open()
        scrollTo(By.text(text("network_title"))).click()
        waitFor(By.text(text("domains_switch")))
    }

    /** Turns the DNS monitor on through both consents, Privacy Snitch's own and Android's. */
    fun domainMonitoring(on: Boolean) {
        openNetwork()
        val switch = waitFor(By.checkable(true).hasDescendant(By.text(text("domains_switch"))))
        if (switch.isChecked != on) {
            switch.click()
            if (on) {
                waitFor(By.text(text("consent_agree"))).click()
                device.wait(Until.findObject(By.pkg("com.android.vpndialogs").res("android", "button1")), 5000)?.click()
            }
        }
        waitFor(By.text(if (on) pattern("monitor_running") else Pattern.compile(Pattern.quote(text("monitor_off")))))
    }

    fun clearTimeline() {
        val clear = find(By.text(text("timeline_clear"))) ?: return
        clear.click()
        waitFor(By.text(text("timeline_clear_confirm"))).click()
        assertTrue(device.wait(Until.gone(By.text(text("timeline_clear"))), TIMEOUT))
    }

    fun waitFor(selector: BySelector, timeout: Long = TIMEOUT): UiObject2 =
        device.wait(Until.findObject(selector), timeout) ?: run {
            screenshot("missing")
            throw AssertionError("Not on screen: $selector\nVisible: ${visibleTexts()}")
        }

    /** Scrolls down from the current position. Null when the end is reached without a match. */
    fun find(selector: BySelector): UiObject2? {
        repeat(40) {
            device.waitForIdle()
            device.findObject(selector)?.let { return it }
            val list = device.findObject(By.pkg(PACKAGE).scrollable(true)) ?: return null
            list.setGestureMargin(device.displayHeight / 10)
            val before = visibleTexts()
            // The returned value is unreliable on slow emulators, so compare what is visible.
            if (!list.scroll(Direction.DOWN, 0.6f)) {
                SystemClock.sleep(500)
                if (visibleTexts() == before) return device.findObject(selector)
            }
        }
        return null
    }

    fun scrollTo(selector: BySelector): UiObject2 = find(selector) ?: device.wait(Until.findObject(selector), 5000) ?: run {
        screenshot("missing")
        throw AssertionError("Not in the list: $selector\nVisible: ${visibleTexts()}")
    }

    fun visibleTexts(): List<String> =
        device.findObjects(By.text(Pattern.compile(".+", Pattern.DOTALL))).mapNotNull {
            try { it.text } catch (_: Exception) { null }
        }

    fun assertAlive() {
        val crash = device.findObject(By.res("android", "aerr_close")) ?: device.findObject(By.res("android", "aerr_wait"))
        if (crash != null) {
            screenshot("crash")
            fail("Android reported a crash or a frozen app: ${visibleTexts()}")
        }
        assertTrue("Privacy Snitch is not running", shell("pidof $PACKAGE").isNotBlank())
    }

    /** Notes end up in the workflow log, next to the test results. */
    fun note(text: String) = text.lines().forEach { Log.i("ProbeNote", it) }

    fun screenshot(name: String, scale: Float = 0.5f) {
        note("$name: ${visibleTexts()}")
        val folder = File(context.getExternalFilesDir(null), "screenshots").apply { mkdirs() }
        device.takeScreenshot(File(folder, "%s-%d.png".format(name, SystemClock.uptimeMillis() / 1000)), scale, 90)
    }

    companion object {
        const val PACKAGE = "com.privacysnitch.app"
        const val TIMEOUT = 15_000L
        private val PLACEHOLDER = Regex("%\\d\\$[sd]")
    }
}
