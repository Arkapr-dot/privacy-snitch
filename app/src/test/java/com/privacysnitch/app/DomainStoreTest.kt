package com.privacysnitch.app

import java.time.Duration
import org.junit.Assert.assertEquals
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
class DomainStoreTest {
    private val now = System.currentTimeMillis()

    /** The stores live as long as the process, but every test gets its own files. */
    @Before
    fun forgetStores() {
        for (store in listOf(DomainStore::class.java, ObservationStore::class.java)) {
            store.getDeclaredField("instance").apply { isAccessible = true }.set(null, null)
        }
    }

    private fun daysAgo(days: Long) = now - Duration.ofDays(days).toMillis()

    @Test
    fun questionsAddUpOverDaysAndExpire() {
        val store = DomainStore.get(RuntimeEnvironment.getApplication())
        store.record("a", "x.com", daysAgo(8))
        store.record("a", "x.com", daysAgo(1))
        store.record("a", "x.com", now)
        store.record(null, "y.com", now)
        store.flush(now)
        assertEquals(listOf(DomainLookups("a", "x.com", 2), DomainLookups(null, "y.com", 1)), store.recent(now))

        // Questions still waiting in memory must not come back after deleting.
        store.record("a", "z.com", now)
        store.clear()
        store.flush(now)
        assertEquals(emptyList<DomainLookups>(), store.recent(now))
    }

    @Test
    fun unreadableRecordsAreNotReportedAsNone() {
        val context = RuntimeEnvironment.getApplication()
        for (name in listOf("domains.db", "observations.db")) {
            context.deleteDatabase(name)
            assertTrue(context.getDatabasePath(name).mkdirs()) // A folder cannot be opened as a database.
        }
        val domains = DomainStore.get(context)
        domains.record("a", "x.com", now)
        domains.flush(now)
        assertNull(domains.recent(now))
        assertFalse(domains.clear())

        val observations = ObservationStore.get(context)
        assertNull(observations.begin(ObservedSensor.CAMERA, now, "a", ObservationNote.EXPECTED))
        assertNull(observations.recent(now))
        assertNull(observations.accepted())
        assertFalse(observations.accept("a", ObservedSensor.CAMERA, true))
        assertFalse(observations.clear())
    }
}
