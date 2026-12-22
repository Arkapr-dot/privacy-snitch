package com.privacysnitch.probe

import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import java.io.File
import java.util.regex.Pattern
import kotlin.math.abs
import org.junit.Assert.assertTrue
import org.junit.Assert.fail

/**
 * Drives the installed Privacy Snitch from outside, the way a person does. Texts come from the
 * installed app's own resources, so rewording them does not break the tests.
 */
class Snitch(
    /** Stay inside the app and go back to its main screen instead of starting it again every time. */
    private val oneVisit: Boolean = false
) {
    private var visited = false
    val instrumentation: Instrumentation = InstrumentationRegistry.getInstrumentation()
    val device: UiDevice = UiDevice.getInstance(instrumentation)
    private val context: Context = instrumentation.targetContext
    private val resources = texts()

    /**
     * The optimised build loses the names of its texts. emulator/run.sh then provides the debug build
     * from the same sources, which has the same texts with their names.
     */
    private fun texts(): Resources {
        val manager = context.packageManager
        val file = File(NAMED_TEXTS)
        val archive = if (file.canRead()) manager.getPackageArchiveInfo(file.path, 0)?.applicationInfo else null
        if (archive == null) return manager.getResourcesForApplication(PACKAGE)
        archive.sourceDir = file.path
        archive.publicSourceDir = file.path
        return manager.getResourcesForApplication(archive)
    }

    /** Only the build for installing outside Google Play shows server lookups. */
    val showsServerLookups = resources.getIdentifier("network_title", "string", PACKAGE) != 0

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

    /** Opens the main screen in a new task and waits for the scan. Agrees with the first scan on a new installation. */
    fun open() {
        if (start()) {
            act(By.text(text("intro_skip"))) { click() }
            act(By.text(text("intro_agree"))) { click() }
        }
        waitFor(By.text(text("home_title")))
        waitFor(By.text(pattern("scan_time")), 60_000)
    }

    /** Opens the app in a new task. True when it starts with the introduction. */
    fun start(): Boolean {
        if (oneVisit && visited) {
            goBackHome()
            return false
        }
        visited = true
        device.wakeUp()
        shell("wm dismiss-keyguard")
        closeForeignDialog()
        context.startActivity(
            checkNotNull(context.packageManager.getLaunchIntentForPackage(PACKAGE))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
        val first = listOf("home_title", "intro_skip").joinToString("|") { Pattern.quote(text(it)) }
        return act(By.text(Pattern.compile(first))) { this.text } == text("intro_skip")
    }

    private fun goBackHome() {
        repeat(8) {
            // Only the main screen has no way back. Going back from there would leave the app.
            if (device.wait(Until.hasObject(By.desc(text("publisher_back"))), 1000)) {
                device.pressBack()
                device.waitForIdle()
            } else {
                scrollToTop()
                if (device.wait(Until.hasObject(By.text(text("home_title"))), 1000)) return
            }
        }
        throw AssertionError("The main screen did not come back. Visible: ${visibleTexts()}")
    }

    /** Opens every screen from the main one and scrolls to its end. */
    fun visitEveryScreen(prefix: String = "") {
        open()
        screenshot("${prefix}home")
        for (page in listOfNotNull(
            "phone_system_title", "timeline_title", "network_title".takeIf { showsServerLookups }, "sharing_title",
            "data_overview_title", "changes_title", "unused_title", "privacy_policy_open", "home_show_all", "scan_how"
        )) {
            open()
            tap(By.text(text(page)))
            device.waitForIdle()
            SystemClock.sleep(1500)
            screenshot(prefix + page)
            assertAlive()
            // To the end of the page, because lists only build what is visible.
            find(By.text("no such text"))
            assertAlive()
        }
    }

    fun openTimeline() {
        open()
        tap(By.text(text("timeline_title")))
        waitFor(By.text(text("monitor_switch")))
    }

    /** Opens the detail of an app through the full list, as a person without a shortcut would. */
    fun openDetail(label: String) {
        open()
        tap(By.text(text("home_show_all")))
        if (oneVisit) {
            // The app remembers where the list was left, and the search field is at its start.
            waitFor(By.text(text("scan_results")))
            scrollToTop()
        }
        // The list opens with all apps, so nothing has to be switched before searching.
        act(By.clazz("android.widget.EditText")) { text = label }
        val row = By.text(label).clazz("android.widget.TextView")
        waitFor(row)
        // The row still moves while the list is filtered, and a slow emulator can miss the first tap.
        SystemClock.sleep(500)
        tap(row)
        val started = SystemClock.elapsedRealtime()
        if (device.wait(Until.findObject(By.text(text("layer_allowed"))), TIMEOUT) == null) {
            note("Tapping $label once was not enough")
            tap(row)
        }
        waitFor(By.text(text("layer_allowed")))
        note("Detail of $label opened after ${SystemClock.elapsedRealtime() - started} ms")
    }

    /** Scrolls back to the start of the current page. */
    fun scrollToTop() {
        repeat(20) {
            try {
                val list = device.findObject(By.pkg(PACKAGE).scrollable(true)) ?: return
                list.setGestureMargin(device.displayHeight / 10)
                if (!list.scroll(Direction.UP, 0.8f)) return
            } catch (_: StaleObjectException) {
                // The screen was redrawn in between, so look for the list again.
                device.waitForIdle()
            }
        }
    }

    /** Moves the page a little, so that a row cut off at the bottom is visible whole. */
    fun nudgeUp() {
        val x = device.displayWidth / 2
        device.swipe(x, device.displayHeight * 6 / 10, x, device.displayHeight * 4 / 10, 60)
        device.waitForIdle()
    }

    fun monitoring(on: Boolean) {
        openTimeline()
        val changed = act(By.checkable(true).hasDescendant(By.text(text("monitor_switch")))) {
            (isChecked != on).also { if (it) click() }
        }
        if (changed) {
            if (on) act(By.text(text("consent_agree"))) { click() }
        }
        waitFor(By.text(if (on) pattern("monitor_running") else Pattern.compile(Pattern.quote(text("monitor_off")))))
    }

    fun openNetwork() {
        open()
        tap(By.text(text("network_title")))
        waitFor(By.text(text("domains_switch")))
    }

    /** Turns the DNS monitor on through both consents, Privacy Snitch's own and Android's. */
    fun domainMonitoring(on: Boolean) {
        openNetwork()
        val changed = act(By.checkable(true).hasDescendant(By.text(text("domains_switch")))) {
            (isChecked != on).also { if (it) click() }
        }
        if (changed) {
            if (on) {
                act(By.text(text("consent_agree"))) { click() }
                device.wait(Until.findObject(By.pkg("com.android.vpndialogs").res("android", "button1")), 5000)?.click()
            }
        }
        waitFor(By.text(if (on) pattern("monitor_running") else Pattern.compile(Pattern.quote(text("monitor_off")))))
    }

    fun clearTimeline() {
        val clear = find(By.text(text("timeline_clear"))) ?: return
        clear.click()
        act(By.text(text("timeline_clear_confirm"))) { click() }
        assertTrue(device.wait(Until.gone(By.text(text("timeline_clear"))), TIMEOUT))
    }

    /** Closes Android's message about another app, such as a launcher that froze on a slow emulator. */
    private fun closeForeignDialog(): Boolean {
        val close = device.findObject(By.res("android", "aerr_close")) ?: return false
        if (visibleTexts().any { "Privacy Snitch" in it }) return false
        note("Closed a message: ${visibleTexts()}")
        close.click()
        device.waitForIdle()
        return true
    }

    fun waitFor(selector: BySelector, timeout: Long = TIMEOUT): UiObject2 =
        device.wait(Until.findObject(selector), timeout)
            ?: (if (closeForeignDialog()) device.wait(Until.findObject(selector), timeout) else null) ?: run {
            screenshot("missing")
            throw AssertionError("Not on screen: $selector\nVisible: ${visibleTexts()}")
        }

    /** Scrolls down from the current position. Null when the end is reached without a match. */
    fun find(selector: BySelector): UiObject2? {
        var unmoved = 0
        repeat(40) {
            device.waitForIdle()
            device.findObject(selector)?.let { return it }
            val list = device.findObject(By.pkg(PACKAGE).scrollable(true)) ?: return null
            list.setGestureMargin(device.displayHeight / 10)
            val before = visibleTexts()
            // The returned value is unreliable on slow emulators, so compare what is visible.
            if (!list.scroll(Direction.DOWN, 0.6f)) {
                SystemClock.sleep(500)
                // A busy system can cancel one gesture, so only a second one without effect means the end.
                if (visibleTexts() != before) unmoved = 0
                else if (++unmoved == 2) return device.findObject(selector)
            } else unmoved = 0
        }
        return null
    }

    fun scrollTo(selector: BySelector): UiObject2 = find(selector) ?: device.wait(Until.findObject(selector), 5000) ?: run {
        screenshot("missing")
        throw AssertionError("Not in the list: $selector\nVisible: ${visibleTexts()}")
    }

    /** Scrolls to the match and taps it, again if the screen was redrawn in between. */
    fun tap(selector: BySelector) {
        redrawSafe { scrollTo(selector).click() }
    }

    /** Waits for the match and uses it. Never keep the match itself, because any redraw makes it unusable. */
    fun <T> act(selector: BySelector, action: UiObject2.() -> T): T = redrawSafe { waitFor(selector).action() }

    private fun <T> redrawSafe(work: () -> T): T {
        repeat(3) {
            try {
                return work()
            } catch (_: StaleObjectException) {
                device.waitForIdle()
            }
        }
        return work()
    }

    fun visibleTexts(): List<String> =
        device.findObjects(By.text(Pattern.compile(".+", Pattern.DOTALL))).mapNotNull {
            try { it.text } catch (_: Exception) { null }
        }

    /** Pulls the shade down and expands the notification of the running monitor. Returns its stop action. */
    fun openMonitorNotification(): UiObject2? {
        device.openNotification()
        val title = waitFor(By.text(text("monitor_notification_title")))
        SystemClock.sleep(1000)
        // A silent notification is collapsed, without its action, until it is expanded.
        val stop = By.text(Pattern.compile(Pattern.quote(text("monitor_stop")), Pattern.CASE_INSENSITIVE))
        device.findObject(stop)?.let { return it }
        // Each notification has its own button, and the one of an alert may come first.
        val center = title.visibleCenter
        device.findObjects(By.res("android", "expand_button"))
            .minByOrNull { abs(it.visibleCenter.y - center.y) }?.click()
        device.wait(Until.findObject(stop), 2000)?.let { return it }
        device.swipe(center.x, center.y, center.x, center.y + device.displayHeight / 4, 40)
        return device.wait(Until.findObject(stop), 3000)
    }

    fun assertAlive() {
        closeForeignDialog()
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
        private const val NAMED_TEXTS = "/data/local/tmp/privacy-snitch-texts.apk"
        const val TIMEOUT = 15_000L
        private val PLACEHOLDER = Regex("%\\d\\$[sd]")
    }
}
