package com.privacysnitch.probe

import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.os.SystemClock
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import java.net.HttpURLConnection
import java.net.URL
import org.junit.Before
import org.junit.Test

/**
 * Takes the screenshots and plays the scene of the video for Google Play. Run by emulator/store.sh on
 * an emulator set to Czech. Everything shown is what the app really found on that emulator.
 */
class StoreMaterial {
    private val snitch = Snitch()
    private val device = snitch.device

    @Before
    fun prepare() {
        snitch.usageAccess(true)
        snitch.allowNotifications()
        for (permission in listOf("CAMERA", "RECORD_AUDIO")) {
            snitch.shell("pm grant com.privacysnitch.probe android.permission.$permission")
        }
        device.setOrientationNatural()
    }

    @Test
    fun screenshots() {
        send(24_000_000)
        snitch.monitoring(on = true)
        snitch.clearTimeline()
        useSensors()

        snitch.openTimeline()
        snitch.scrollTo(By.text(snitch.text("observed_microphone")))
        save("5-casova-osa")

        snitch.open()
        snitch.waitFor(By.text(snitch.text("intro_close"))).click()
        save("1-prehled")

        snitch.openDetail(DOCUMENTED)
        snitch.waitFor(By.text(snitch.text("connections_title")))
        // Permissions start expanded. Closed, all four layers fit on one screen.
        snitch.tap(By.text(snitch.text("layer_allowed")))
        snitch.waitFor(By.text(snitch.text("layer_sent")))
        save("2-detail-aplikace")

        snitch.tap(By.text(snitch.text("layer_declared")))
        snitch.waitFor(By.text(snitch.pattern("publisher_open_source")))
        moveToTop(By.text(snitch.text("layer_declared")))
        save("3-zdroje-vydavatele")

        snitch.open()
        snitch.tap(By.text(snitch.text("data_overview_title")))
        snitch.waitFor(By.text(snitch.text("data_overview_summary")))
        save("4-odeslana-data")
    }

    /** Slow on purpose, so that a person watching the video can read every step. */
    @Test
    fun video() {
        snitch.openTimeline()
        pause()
        snitch.waitFor(By.checkable(true).hasDescendant(By.text(snitch.text("monitor_switch")))).click()
        val agree = snitch.waitFor(By.text(snitch.text("consent_agree")))
        pause(7000)
        agree.click()
        snitch.waitFor(By.text(snitch.pattern("monitor_running")))
        pause()

        device.pressHome()
        snitch.openMonitorNotification()
        pause(4000)
        device.pressHome()

        val probe = startProbe()
        probe.openCamera(CameraCharacteristics.LENS_FACING_FRONT)
        pause(5000)
        probe.runOnUiThread { probe.closeCamera() }
        pause(2000)

        snitch.openTimeline()
        snitch.scrollTo(By.text(snitch.text("timeline_on_screen", LABEL)))
        pause(6000)

        device.pressHome()
        val stop = checkNotNull(snitch.openMonitorNotification()) { "No stop action in the notification" }
        pause()
        stop.click()
        pause(2000)
        device.pressHome()
        snitch.openTimeline()
        snitch.waitFor(By.text(snitch.text("monitor_off")))
        pause()
    }

    private fun useSensors() {
        val probe = startProbe()
        for (facing in listOf(CameraCharacteristics.LENS_FACING_BACK, CameraCharacteristics.LENS_FACING_FRONT)) {
            probe.openCamera(facing)
            SystemClock.sleep(4000)
            probe.runOnUiThread { probe.closeCamera() }
            SystemClock.sleep(2000)
        }
        probe.startRecording()
        SystemClock.sleep(5000)
        probe.stopRecording()
        SystemClock.sleep(2000)
    }

    private fun send(bytes: Int) {
        val connection = URL("http://10.0.2.2:8099/upload").openConnection() as HttpURLConnection
        connection.requestMethod = "POST"
        connection.doOutput = true
        connection.setFixedLengthStreamingMode(bytes)
        connection.outputStream.use { out -> repeat(bytes / 10_000) { out.write(ByteArray(10_000)) } }
        check(connection.responseCode == 200)
        snitch.shell("dumpsys netstats --poll")
        SystemClock.sleep(3000)
    }

    private fun startProbe(): ProbeActivity {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val intent = Intent(instrumentation.targetContext, ProbeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val activity = instrumentation.startActivitySync(intent) as ProbeActivity
        SystemClock.sleep(1500)
        return activity
    }

    /** Drags slowly, so that the page stops where the finger does. */
    private fun moveToTop(selector: BySelector) {
        val center = snitch.waitFor(selector).visibleCenter
        device.swipe(device.displayWidth / 2, center.y, device.displayWidth / 2, device.displayHeight / 8, 150)
    }

    private fun pause(time: Long = 3000) = SystemClock.sleep(time)

    private fun save(name: String) {
        device.waitForIdle()
        // Scroll bars and ripples fade out.
        SystemClock.sleep(1500)
        snitch.screenshot(name, scale = 1f)
    }

    private companion object {
        /** Preinstalled on the emulator and present in the app's catalogue of publisher statements. */
        const val DOCUMENTED = "Chrome"
    }
}
