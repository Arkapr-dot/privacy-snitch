package com.privacysnitch.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ObservationStoreTest {
    /** The store lives as long as the process, but every test gets its own files. */
    @Before
    fun forgetStore() {
        ObservationStore::class.java.getDeclaredField("instance").apply { isAccessible = true }.set(null, null)
    }

    @Test
    fun unreadableRecordsAreNotReportedAsNone() {
        val now = System.currentTimeMillis()
        val context = RuntimeEnvironment.getApplication()
        context.deleteDatabase("observations.db")
        assertTrue(context.getDatabasePath("observations.db").mkdirs()) // A folder cannot be opened as a database.
        val observations = ObservationStore.get(context)
        assertNull(observations.begin(ObservedSensor.CAMERA, now, "a", ObservationNote.EXPECTED))
        assertNull(observations.recent(now))
        assertNull(observations.accepted())
        assertFalse(observations.accept("a", ObservedSensor.CAMERA, true))
        assertFalse(observations.clear())
    }
}
