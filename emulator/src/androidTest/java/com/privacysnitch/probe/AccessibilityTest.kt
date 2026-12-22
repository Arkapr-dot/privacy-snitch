package com.privacysnitch.probe

import android.os.Build
import android.os.SystemClock
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/** The largest text of Android, on a screen as narrow as the smallest phones, in dark mode. */
class AccessibilityTest {
    private val snitch = Snitch()

    @get:Rule
    val evidence = object : TestWatcher() {
        override fun failed(e: Throwable, description: Description) = snitch.screenshot("failed-${description.methodName}")
    }

    @Before
    fun prepare() {
        snitch.usageAccess(true)
        snitch.allowNotifications()
        snitch.device.setOrientationNatural()
    }

    @After
    fun restore() {
        snitch.shell("settings put system font_scale 1.0")
        snitch.shell("wm density reset")
        snitch.shell("cmd uimode night no")
        SystemClock.sleep(2000)
    }

    @Test
    fun everyScreenOpensWithLargestTextOnANarrowDarkScreen() {
        snitch.shell("settings put system font_scale 2.0")
        snitch.shell("wm density ${snitch.device.displayWidth * 160 / 320}")
        snitch.shell("cmd uimode night yes")
        SystemClock.sleep(3000)
        snitch.visitEveryScreen("large-")
    }

    /** The emulator is in English. A screen reader chooses its voice by the language of the window. */
    @Test
    fun screenReaderLearnsThatTheTextsAreCzech() {
        assumeTrue(Build.VERSION.SDK_INT >= 34)
        snitch.open()
        val window = snitch.instrumentation.uiAutomation.windows.first { it.root?.packageName == Snitch.PACKAGE }
        assertEquals("cs", window.locales[0].language)
    }
}
