package com.privacysnitch.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PrivacyOverviewTest {
    private val alpha = AnalyzableApp("test.alpha", "Alpha")
    private val beta = AnalyzableApp("test.beta", "Beta")
    private val unknown = AnalyzableApp("test.unknown", "Unknown")

    private fun finding(category: PublisherCategory) = PublisherFinding(
        category, R.string.finding_rovio_targeting,
        PublisherSource(
            R.string.source_rovio, "https://example.com/privacy", "Test section",
            LocalDate.of(2026, 11, 21)
        )
    )

    @Test
    fun categoryCountUsesTheFilteredAppsAndCountsEachPackageOnce() {
        val ad = finding(PublisherCategory.AD_TARGETING)
        val overview = PrivacyOverview(
            listOf(alpha, alpha, beta, unknown),
            mapOf(alpha.packageName to listOf(ad, ad), beta.packageName to listOf(ad))
        )

        val matches = overview.coverage(PublisherCategory.AD_TARGETING).matches
        assertEquals(2, matches.size)
        assertEquals(listOf(alpha, beta), matches.map { it.app })
        assertEquals(2, overview.coverage(PublisherCategory.AD_TARGETING).evaluatedCount)
        assertEquals(0, overview.coverage(PublisherCategory.AD_SHARING).evaluatedCount)
        assertEquals(listOf(PublisherCategory.AD_TARGETING), matches.first().categories)
        assertTrue(overview.coverage(PublisherCategory.AD_SHARING).matches.isEmpty())
    }

    @Test
    fun unverifiedAppsRemainInAllAppsAndStayOutOfFilters() {
        val overview = PrivacyOverview(
            listOf(alpha, unknown),
            mapOf(beta.packageName to listOf(finding(PublisherCategory.BROWSING)))
        )

        assertEquals(0, overview.coverage(PublisherCategory.BROWSING).evaluatedCount)
        assertEquals(listOf(alpha, unknown), overview.apps.map { it.app })
        assertTrue(overview.apps.last().findings.isEmpty())
        assertTrue(PublisherCategory.entries.all { overview.coverage(it).matches.isEmpty() })
    }

    @Test
    fun explicitNegativeEvidenceChangesCoverageForOnlyItsOwnCategory() {
        val browsing = finding(PublisherCategory.BROWSING)
        val absent = finding(PublisherCategory.AD_TARGETING).copy(outcome = EvidenceOutcome.EXPLICITLY_ABSENT)
        val overview = PrivacyOverview(
            listOf(alpha, beta), mapOf(alpha.packageName to listOf(browsing), beta.packageName to listOf(absent))
        )

        val targeting = overview.coverage(PublisherCategory.AD_TARGETING)
        assertEquals(1, targeting.evaluatedCount)
        assertTrue(targeting.matches.isEmpty())
        val history = overview.coverage(PublisherCategory.BROWSING)
        assertEquals(1, history.evaluatedCount)
        assertEquals(listOf(alpha), history.matches.map { it.app })
        assertEquals(0, overview.coverage(PublisherCategory.ACTIVITY).evaluatedCount)
    }

    @Test
    fun searchIgnoresCaseAndDiacritics() {
        assertTrue("Počasí".matchesSearch(" pocasi"))
        assertTrue("Pocasi".matchesSearch("Počasí"))
        assertFalse("Počasí".matchesSearch("mapy"))
        assertTrue("Mapy".matchesSearch(""))
    }
}
