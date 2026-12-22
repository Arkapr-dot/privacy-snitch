package com.privacysnitch.app

import android.app.usage.NetworkStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DataOverviewTest {
    private fun sample(uid: Int, sent: Long, received: Long = 0, foreground: Boolean = true) =
        DataUsageSample(uid, sent, received, foreground)

    private fun kind(uid: Int, hasApps: Boolean = false, preinstalled: Boolean = false) =
        uidKind(uid, hasApps, preinstalled)

    @Test
    fun sourcesAreOrderedBySentDataAndMergedAcrossNetworks() {
        val samples = listOf(
            sample(10_001, sent = 5, received = 900),
            sample(1000, sent = 8),
            sample(10_001, sent = 6, foreground = false),
            sample(10_002, sent = 0, received = 3),
            sample(10_003, sent = 0)
        )
        val ranked = rankDataSources(samples) { UidOwner(kind(it, hasApps = true)) }
        assertEquals(listOf(10_001, 1000, 10_002), ranked.map { it.uid })
        assertEquals(DataUsage(sent = 11, received = 900, sentInBackground = 6), ranked.first().usage)
    }

    @Test
    fun kindComesOnlyFromWhatAndroidReports() {
        assertEquals(DataSourceKind.SYSTEM, kind(0))
        assertEquals(DataSourceKind.SYSTEM, kind(1000, hasApps = true, preinstalled = true))
        assertEquals(DataSourceKind.SYSTEM, kind(10_050, hasApps = true, preinstalled = true))
        assertEquals(DataSourceKind.INSTALLED, kind(10_051, hasApps = true))
        assertEquals(DataSourceKind.UNKNOWN, kind(10_052))
        assertEquals(DataSourceKind.REMOVED, kind(NetworkStats.Bucket.UID_REMOVED))
        assertEquals(DataSourceKind.TETHERING, kind(NetworkStats.Bucket.UID_TETHERING))
    }

    @Test
    fun systemPartIsRecognizedInOtherUserProfiles() {
        fun source(uid: Int) = rankDataSources(listOf(sample(uid, 1))) { UidOwner(kind(it)) }.single()
        assertTrue(source(1_001_000).systemPart)
        assertFalse(source(1_010_050).systemPart)
        assertFalse(source(NetworkStats.Bucket.UID_REMOVED).systemPart)
    }

    @Test
    fun totalsStaySeparateForEachKind() {
        val sources = rankDataSources(listOf(sample(0, 2), sample(1000, 3), sample(10_052, 7))) { UidOwner(kind(it)) }
        val overview = DataOverview(sources, includesMobile = true)
        assertEquals(5, overview.sentBy(DataSourceKind.SYSTEM))
        assertEquals(7, overview.sentBy(DataSourceKind.UNKNOWN))
        assertEquals(0, overview.sentBy(DataSourceKind.INSTALLED))
    }

    @Test
    fun adSandboxTrafficBelongsToItsApp() {
        assertEquals(listOf(10123, 1010123, 1051), listOf(20123, 1020123, 1051).map(::appUid))
    }
}
