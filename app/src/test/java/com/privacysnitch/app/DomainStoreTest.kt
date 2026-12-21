package com.privacysnitch.app

import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DomainStoreTest {
    private val now = System.currentTimeMillis()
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
        assertTrue(store.recent(now).isEmpty())
    }
}
