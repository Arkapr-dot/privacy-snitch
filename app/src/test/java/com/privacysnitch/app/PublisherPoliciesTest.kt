package com.privacysnitch.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PublisherPoliciesTest {
    private val adLookup = listOf(DomainLookups("app", "doubleclick.net", 1))

    @Test
    fun everyAppIsListedOnceAndSaysSomething() {
        val packages = publisherPolicies.map { it.packageName }
        assertEquals(packages.distinct(), packages)
        for (policy in publisherPolicies) {
            assertTrue(policy.packageName, policy.findings.isNotEmpty() || policy.data.isNotEmpty())
            val categories = policy.findings.map { it.category }
            assertEquals(policy.packageName, categories.distinct(), categories)
            assertTrue(policy.packageName, hasPublisherSources(policy.packageName))
        }
    }

    @Test
    fun passagesStayShortQuotationsWithANamedPublisher() {
        val sources = publisherPolicies.flatMap { policy ->
            policy.findings.map { it.source } + policy.data.map { it.source }
        }
        for (source in sources) {
            assertTrue(source.passage, source.passage.trim().split(Regex("\\s+")).size in 1..15)
            assertTrue(source.url, !source.publisher.isNullOrBlank())
        }
    }

    @Test
    fun earlierFindingsAreNotReplacedByPolicies() {
        val youtube = publisherCatalog.getValue("com.google.android.youtube")
        assertEquals(
            listOf(PublisherCategory.AD_TARGETING, PublisherCategory.ACTIVITY), youtube.map { it.category }
        )
        assertTrue(youtube.all { it.source.publisher == null })
        assertTrue(publisherDataCatalog.getValue("com.google.android.youtube").isNotEmpty())
    }

    @Test
    fun onlyReviewedDenialsAreRecordedAsAbsent() {
        val absent = publisherPolicies.flatMap { policy ->
            policy.findings.filter { it.outcome == EvidenceOutcome.EXPLICITLY_ABSENT }
                .map { policy.packageName to it.category }
        }.toSet()
        assertEquals(
            setOf(
                "ch.protonmail.android" to PublisherCategory.AD_TARGETING,
                "cz.chmu.pocasi" to PublisherCategory.AD_TARGETING,
                "cz.chmu.pocasi" to PublisherCategory.AD_SHARING,
                "com.duckduckgo.mobile.android" to PublisherCategory.BROWSING
            ),
            absent
        )
    }

    @Test
    fun adLookupsDifferOnlyFromAStatementThatRulesAdsOut() {
        fun compare(packageName: String) =
            compareAds(adLookup, publisherCatalog[packageName].orEmpty(), opensAnyWeb = false)
        assertEquals(AdComparison.DIFFERS, compare("cz.chmu.pocasi"))
        assertEquals(AdComparison.MATCHES_STATEMENT, compare("com.duolingo"))
        // The bank's document mentions only its own offers, so it says nothing about third-party ads.
        assertEquals(AdComparison.NO_STATEMENT, compare("cz.fio.sb2"))
    }

    @Test
    fun namedRecipientsAreKeptOnlyWhereThePublisherNamesThem() {
        val sharing = publisherCatalog.getValue("cz.tmobile.oneapp")
            .single { it.category == PublisherCategory.AD_SHARING }
        assertEquals("Facebook", sharing.namedRecipients)
        assertEquals(DeclaredCondition.CONSENT, sharing.condition)
        assertNull(publisherCatalog.getValue("com.ubercab").first().namedRecipients)
    }
}
