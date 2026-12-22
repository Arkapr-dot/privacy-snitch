package com.privacysnitch.app

import android.content.pm.ApplicationInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppTypeTest {
    private val app = AnalyzableApp("test", "Test")
    private fun granted(vararg categories: PermissionCategory) = categories.map { SensitiveAccess(it, it.title, false) }

    @Test
    fun roleInThePhoneWinsOverTheCategory() {
        val social = ApplicationInfo.CATEGORY_SOCIAL
        assertEquals(AppType.SOCIAL, appType(social, false, false, false, false))
        assertEquals(AppType.MESSAGES, appType(social, true, false, false, false))
        assertEquals(AppType.BROWSER, appType(ApplicationInfo.CATEGORY_UNDEFINED, false, false, true, false))
        assertEquals(AppType.UNKNOWN, appType(ApplicationInfo.CATEGORY_UNDEFINED, false, false, false, false))
    }

    @Test
    fun onlyAKnownTypeLeadsToAnOpinion() {
        for (category in PermissionCategory.entries) assertNull(accessContext(AppType.UNKNOWN, category))
        assertEquals(Expectation.POSSIBLE, accessContext(AppType.GAME, PermissionCategory.LOCATION)?.expectation)
        assertEquals(Expectation.UNCLEAR, accessContext(AppType.GAME, PermissionCategory.SMS)?.expectation)
        assertEquals(Expectation.EXPECTED, accessContext(AppType.MESSAGES, PermissionCategory.SMS)?.expectation)
        assertNull(accessContext(AppType.GAME, PermissionCategory.NETWORK))
    }

    @Test
    fun connectionsPutUnclearAccessFirstAndKeepMissingSourcesApart() {
        val review = AppReview(app, granted(PermissionCategory.LOCATION, PermissionCategory.SMS), AppType.GAME)
        assertEquals(listOf(PermissionCategory.SMS), review.unclearAccess.map { it.category })

        val none = accessConnections(review, emptyList(), emptyList(), hasSources = false, emptyMap())
        assertEquals(listOf(PermissionCategory.SMS, PermissionCategory.LOCATION), none.map { it.access.category })
        assertTrue(none.all { it.declared == DeclaredUse.NoSource })

        // The catalog has no kind of data for SMS, so its silence is not reported.
        val location = publisherDataCatalog.getValue("cz.alza.eshop").filter { it.data == DeclaredData.LOCATION }
        val known = accessConnections(review, location, emptyList(), true, mapOf(PermissionCategory.LOCATION to 2))
        assertNull(known[0].declared)
        assertEquals(DeclaredUse.Purposes(location.single().purposes), known[1].declared)
        assertEquals(2, known[1].observed)
        assertEquals(
            DeclaredUse.NotInPassages, accessConnections(review, emptyList(), emptyList(), true, emptyMap())[1].declared
        )
    }

    @Test
    fun deniedAccessIsNamedOnlyWhenItsStateIsKnown() {
        val location = publisherDataCatalog.getValue("cz.alza.eshop")
        fun review(unknown: Boolean) = AppReview(app, listOf(SensitiveAccess(PermissionCategory.LOCATION, null, unknown)))
        assertEquals(listOf(PermissionCategory.LOCATION), declaredButDenied(review(false), location))
        assertTrue(declaredButDenied(review(true), location).isEmpty())
    }

    @Test
    fun dataReachableThroughAnotherAccessIsNotCalledDenied() {
        val photos = publisherDataCatalog.values.flatten().first { it.data == DeclaredData.PHOTOS_VIDEOS }
        fun review(mediaLabel: Int?, mediaUnknown: Boolean) = AppReview(
            app, listOf(
                SensitiveAccess(PermissionCategory.CAMERA, null, false),
                SensitiveAccess(PermissionCategory.MEDIA, mediaLabel, mediaUnknown)
            )
        )
        // Photos and videos come from the camera or from the storage.
        assertTrue(declaredButDenied(review(R.string.review_media, false), listOf(photos)).isEmpty())
        assertTrue(declaredButDenied(review(null, true), listOf(photos)).isEmpty())
        assertEquals(
            listOf(PermissionCategory.CAMERA, PermissionCategory.MEDIA),
            declaredButDenied(review(null, false), listOf(photos))
        )
    }
}
