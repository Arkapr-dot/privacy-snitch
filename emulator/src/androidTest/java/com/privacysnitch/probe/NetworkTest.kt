package com.privacysnitch.probe

import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.VpnService
import android.os.Build
import android.os.SystemClock
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import java.io.IOException
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL
import kotlin.concurrent.thread
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/** The DNS monitor must never cost the phone its connection, and must name the right app. */
class NetworkTest {
    private val snitch = Snitch()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val supported = Build.VERSION.SDK_INT >= 29

    @get:Rule
    val evidence = object : TestWatcher() {
        override fun failed(e: Throwable, description: Description) = snitch.screenshot("failed-${description.methodName}")
    }

    @Before
    fun prepare() {
        snitch.allowNotifications()
        assumeTrue("The emulator itself has no internet", online())
    }

    @After
    fun restore() {
        snitch.shell("settings put global private_dns_mode opportunistic")
        snitch.shell("svc wifi enable")
        snitch.shell("am force-stop ${Snitch.PACKAGE}")
    }

    @Test
    fun switchIsDisabledBeforeAndroid10() {
        assumeTrue(!supported)
        snitch.openNetwork()
        val switch = snitch.waitFor(By.checkable(true).hasDescendant(By.text(snitch.text("domains_switch"))))
        assertFalse(switch.isEnabled)
        snitch.waitFor(By.text(snitch.text("domains_unsupported")))
        snitch.assertAlive()
    }

    @Test
    fun questionIsListedUnderTheAppThatAsked() {
        assumeTrue(supported)
        snitch.domainMonitoring(on = true)
        assertTrue("No internet with the monitor on", online())
        assertTrue("The VPN is not active", vpnActive())
        val domain = "p${SystemClock.elapsedRealtime()}.example.com"
        ask(domain)
        SystemClock.sleep(8000) // Records are written every few seconds.

        snitch.openNetwork()
        snitch.screenshot("network")
        val owners = snitch.visibleTexts()
        // Android 10 does not say who asked. The app must then admit it instead of guessing.
        val owner = snitch.find(By.text(if (Build.VERSION.SDK_INT == 29) snitch.text("owner_unknown") else LABEL))
        if (owner == null) {
            val unknown = snitch.run { scrollToTop(); find(By.text(text("owner_unknown"))) }
            unknown?.click()
            snitch.screenshot("network-unknown")
        }
        assertTrue("The probe is not listed. On screen: $owners", owner != null)
        checkNotNull(owner).click()
        snitch.scrollTo(By.text(domain))
        snitch.screenshot("network-probe")
    }

    @Test
    fun turningOffRestoresTheNetwork() {
        assumeTrue(supported)
        snitch.domainMonitoring(on = true)
        assertTrue("No internet with the monitor on", online())
        snitch.domainMonitoring(on = false)
        waitForVpn(active = false)
        assertTrue("No internet after turning the monitor off", online())
    }

    @Test
    fun turningOffUnderLoadDoesNotCrash() {
        assumeTrue(supported)
        repeat(4) {
            snitch.domainMonitoring(on = true)
            val before = snitch.shell("pidof ${Snitch.PACKAGE}").trim()
            val until = SystemClock.elapsedRealtime() + 6000
            val load = List(8) { worker ->
                thread {
                    var count = 0
                    while (SystemClock.elapsedRealtime() < until) ask("w$worker-${count++}-$until.example.com")
                }
            }
            SystemClock.sleep(1000)
            val switch = snitch.waitFor(By.checkable(true).hasDescendant(By.text(snitch.text("domains_switch"))))
            switch.click()
            load.forEach { it.join() }
            snitch.assertAlive()
            assertEquals("Privacy Snitch crashed", before, snitch.shell("pidof ${Snitch.PACKAGE}").trim())
        }
        assertTrue("No internet afterwards", online())
    }

    @Test
    fun anotherVpnDisconnectsTheMonitorCleanly() {
        assumeTrue(supported)
        snitch.domainMonitoring(on = true)
        snitch.shell("appops set ${context.packageName} ACTIVATE_VPN allow")
        assertEquals("Android still asks for consent", null, VpnService.prepare(context))
        waitForVpn(active = false)
        assertTrue("No internet after Android disconnected the monitor", online())
        snitch.openNetwork()
        snitch.waitFor(By.text(snitch.text("monitor_off")))
        snitch.assertAlive()
    }

    @Test
    fun killedAppRestoresTheNetwork() {
        assumeTrue(supported)
        snitch.domainMonitoring(on = true)
        snitch.shell("am force-stop ${Snitch.PACKAGE}")
        waitForVpn(active = false)
        assertTrue("No internet after the app was stopped", online())
    }

    @Test
    fun networkChangeKeepsInternetWorking() {
        assumeTrue(supported)
        snitch.shell("svc wifi disable")
        SystemClock.sleep(5000)
        assumeTrue("The emulator has no second network", online())
        snitch.shell("svc wifi enable")
        SystemClock.sleep(5000)

        snitch.domainMonitoring(on = true)
        snitch.shell("svc wifi disable")
        SystemClock.sleep(5000)
        assertTrue("No internet after switching to mobile data", online())
        snitch.shell("svc wifi enable")
        SystemClock.sleep(8000)
        assertTrue("No internet after switching back to Wi-Fi", online())
        assertTrue("The VPN did not survive the change", vpnActive())
    }

    /** With a chosen Private DNS provider the monitor would cut the connection, so it must stay off. */
    @Test
    fun monitorCannotStartWithPrivateDnsProvider() {
        assumeTrue(supported)
        usePrivateDnsProvider()
        assumeTrue("Private DNS does not work here even without the monitor", online())
        snitch.openNetwork()
        snitch.waitFor(By.text(snitch.text("domains_private_dns")))
        assertFalse(snitch.waitFor(By.checkable(true).hasDescendant(By.text(snitch.text("domains_switch")))).isEnabled)
        snitch.screenshot("network-strict")
        assertTrue(online())
    }

    @Test
    fun monitorStopsWhenPrivateDnsProviderAppears() {
        assumeTrue(supported)
        // The change alone can interrupt the connection, so measure it first without the monitor.
        usePrivateDnsProvider()
        waitForPrivateDnsProvider(set = true)
        val baseline = SystemClock.elapsedRealtime()
        assumeTrue("Private DNS does not work here even without the monitor", online(90_000))
        snitch.note("Without the monitor internet worked ${SystemClock.elapsedRealtime() - baseline} ms after the provider was set")
        snitch.shell("settings put global private_dns_mode opportunistic")
        waitForPrivateDnsProvider(set = false)

        snitch.domainMonitoring(on = true)
        assertTrue("No internet with the monitor on", online())
        usePrivateDnsProvider()
        val changed = SystemClock.elapsedRealtime()
        waitForVpn(active = false)
        snitch.note("The monitor stopped ${SystemClock.elapsedRealtime() - changed} ms after the provider was set")
        assertTrue("No internet after the provider was set", online(90_000))
        snitch.note("Internet worked again ${SystemClock.elapsedRealtime() - changed} ms after the provider was set")
        snitch.assertAlive()
    }

    private fun usePrivateDnsProvider() {
        snitch.shell("settings put global private_dns_specifier dns.google")
        snitch.shell("settings put global private_dns_mode hostname")
    }

    /**
     * Android tells apps about a changed setting only after a while. When it changes twice in a row, a
     * late answer to the first change can bring the old value back, so it has to hold for a moment.
     */
    private fun waitForPrivateDnsProvider(set: Boolean) {
        val manager = context.getSystemService(ConnectivityManager::class.java)
        val started = SystemClock.elapsedRealtime()
        var since = started
        while (SystemClock.elapsedRealtime() - since < 3000) {
            val now = SystemClock.elapsedRealtime()
            assertTrue("Android did not apply the Private DNS change", now - started < 60_000)
            if ((manager.getLinkProperties(manager.activeNetwork)?.privateDnsServerName != null) != set) since = now
            SystemClock.sleep(100)
        }
        snitch.note("Android applied the Private DNS change after ${since - started} ms")
    }

    /** Asks for a new name every time, because known answers are cached. */
    private fun ask(domain: String) {
        try {
            InetAddress.getAllByName(domain)
        } catch (_: IOException) {
            // The name does not exist. The question still went out.
        }
    }

    private fun online(timeout: Long = 25_000): Boolean {
        val end = SystemClock.elapsedRealtime() + timeout
        while (SystemClock.elapsedRealtime() < end) {
            try {
                val host = HOSTS[(SystemClock.elapsedRealtime() % HOSTS.size).toInt()]
                val connection = URL("http://$host/generate_204").openConnection() as HttpURLConnection
                connection.connectTimeout = 5000
                connection.readTimeout = 5000
                connection.useCaches = false
                if (connection.responseCode == 204) return true
            } catch (_: IOException) {
                SystemClock.sleep(1000)
            }
        }
        return false
    }

    private fun vpnActive(): Boolean {
        val manager = context.getSystemService(ConnectivityManager::class.java)
        val active = manager.activeNetwork ?: return false
        return manager.getNetworkCapabilities(active)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
    }

    private fun waitForVpn(active: Boolean) {
        repeat(20) {
            if (vpnActive() == active) return
            SystemClock.sleep(500)
        }
        throw AssertionError("The VPN is ${if (active) "not active" else "still active"}")
    }

    private companion object {
        val HOSTS = listOf("connectivitycheck.gstatic.com", "www.google.com", "clients3.google.com")
    }
}
