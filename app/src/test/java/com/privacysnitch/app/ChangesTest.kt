package com.privacysnitch.app

import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26, 36])
class ChangesTest {
    private val camera = SensitiveAccess(PermissionCategory.CAMERA, R.string.review_camera, false)
    private val noCamera = camera.copy(grantedLabel = null)
    private val unknownCamera = noCamera.copy(hasUnknownState = true)
    private val location = SensitiveAccess(PermissionCategory.LOCATION, R.string.review_precise_location, false)
    private val store get() = ChangeStore.get(RuntimeEnvironment.getApplication())

    @Before
    fun forgetStore() {
        ChangeStore::class.java.getDeclaredField("instance").apply { isAccessible = true }.set(null, null)
    }

    private fun review(name: String, vararg access: SensitiveAccess) = AppReview(AnalyzableApp(name, name), access.toList())
    private fun kinds(changes: List<AppChange>) = changes.map { it.packageName to it.kind }

    @Test
    fun firstCheckIsOnlyRemembered() {
        assertTrue(store.update(listOf(review("a", camera)), 1).isEmpty())
        assertTrue(store.update(listOf(review("a", camera)), 2).isEmpty())
    }

    @Test
    fun installedGrantedRemovedAndGoneAreFoundOnce() {
        val now = System.currentTimeMillis()
        store.update(listOf(review("a", noCamera), review("b", camera), review("c")), now)
        val next = listOf(review("a", camera), review("b", noCamera), review("d", camera))
        val changes = store.update(next, now + 1)
        assertEquals(
            listOf("a" to ChangeKind.GRANTED, "b" to ChangeKind.REMOVED, "d" to ChangeKind.INSTALLED, "c" to ChangeKind.GONE),
            kinds(changes)
        )
        assertEquals(listOf("a", "d"), changes.filter { it.gainedAccess }.map { it.packageName })
        assertTrue(store.update(next, now + 2).isEmpty())
        assertEquals(changes, store.recent(now + 2))
    }

    @Test
    fun accessThatCouldNotBeReadIsNeverReportedAsAChange() {
        store.update(listOf(review("a", camera), review("b", unknownCamera), review("c", camera)), 1)
        // The camera of "a" and all of "c" became unreadable, the one of "b" readable.
        assertTrue(store.update(listOf(review("a", unknownCamera), review("b", camera), AppReview(AnalyzableApp("c", "c"), null)), 2).isEmpty())
        assertEquals(listOf("a" to ChangeKind.REMOVED), kinds(store.update(listOf(review("a", noCamera), review("b", camera), review("c", camera)), 3)))
    }

    @Test
    fun locationInBackgroundIsItsOwnChange() {
        store.update(listOf(review("a", location)), 1)
        val change = store.update(listOf(review("a", location.copy(grantedLabel = R.string.review_precise_location_background))), 2).single()
        assertEquals(ChangeKind.GRANTED, change.kind)
        assertEquals(listOf(R.string.change_background_location), change.marks.map(::markTitle))
    }

    @Test
    fun updateOfTheReaderDoesNotLookLikeAChangeOfAccess() {
        val before = mapOf("a" to KnownApp("a", "a", emptySet()))
        val now = listOf(KnownApp("a", "a", setOf("CAMERA")), KnownApp("b", "b", emptySet()))
        assertEquals(listOf("b" to ChangeKind.INSTALLED), kinds(findChanges(before, now, 1, compareAccess = false)))
    }

    @Test
    fun emptyScanDoesNotRemoveEverything() {
        store.update(listOf(review("a")), 1)
        assertTrue(store.update(emptyList(), 2).isEmpty())
        assertTrue(store.update(listOf(review("a")), 3).isEmpty())
    }

    @Test
    fun oldChangesAreDeletedAndClearingKeepsTheLastCheck() {
        val now = System.currentTimeMillis()
        val old = now - CHANGE_RETENTION.toMillis() - 1000
        store.update(listOf(review("a")), old - 1)
        store.update(listOf(review("a"), review("b")), old)
        store.update(listOf(review("a"), review("b"), review("c")), now)
        assertEquals(listOf("c"), store.recent(now)?.map { it.packageName })
        assertTrue(store.clear())
        assertEquals(emptyList<AppChange>(), store.recent(now))
        assertTrue(store.update(listOf(review("a"), review("b"), review("c")), now + 1).isEmpty())
    }

    @Test
    fun missingUsageRecordCountsOnlyWhenRecordsAndAppAreOldEnough() {
        val now = Duration.ofDays(1000).toMillis()
        fun ago(days: Long) = now - Duration.ofDays(days).toMillis()
        assertTrue(isUnused(null, installedAt = ago(90), recordsSince = ago(60), now))
        assertFalse(isUnused(null, installedAt = ago(90), recordsSince = ago(10), now))
        assertFalse(isUnused(null, installedAt = ago(5), recordsSince = ago(60), now))
        assertTrue(isUnused(ago(31), installedAt = ago(90), recordsSince = ago(60), now))
        assertFalse(isUnused(ago(29), installedAt = ago(90), recordsSince = ago(60), now))
    }
}
