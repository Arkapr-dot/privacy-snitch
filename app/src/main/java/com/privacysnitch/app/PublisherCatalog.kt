package com.privacysnitch.app

import android.Manifest.permission
import androidx.annotation.StringRes
import java.time.LocalDate

internal enum class PublisherCategory(@get:StringRes val title: Int, @get:StringRes val reason: Int) {
    AD_TARGETING(R.string.home_category_ads, R.string.publisher_reason_targeting),
    AD_SHARING(R.string.home_category_sharing, R.string.publisher_reason_sharing),
    BROWSING(R.string.home_category_history, R.string.publisher_reason_browsing),
    ACTIVITY(R.string.home_category_activity, R.string.publisher_reason_activity)
}

internal enum class EvidenceOutcome { REPORTED, EXPLICITLY_ABSENT }

internal data class PublisherSource(
    @get:StringRes val title: Int,
    val url: String,
    val passage: String,
    val verifiedOn: LocalDate,
    val documentDate: LocalDate? = null,
    /** Fills in [title] and the statement when they are shared by several publishers. */
    val publisher: String? = null
)

internal data class PublisherFinding(
    val category: PublisherCategory,
    @get:StringRes val explanation: Int,
    val source: PublisherSource,
    val outcome: EvidenceOutcome = EvidenceOutcome.REPORTED,
    @get:StringRes val shortReason: Int = explanation,
    val condition: DeclaredCondition = DeclaredCondition.NONE,
    val namedRecipients: String? = null
)

internal data class AccessEvidence(
    val permissions: Set<String>,
    @get:StringRes val explanation: Int,
    val source: PublisherSource
)

private const val ROVIO_NOTICE = "https://www.rovio.com/privacy/"
private const val ANGRY_BIRDS_PLAY = "https://play.google.com/store/apps/details?id=com.rovio.baba"
private val verificationDate = LocalDate.of(2026, 11, 21)

private fun rovioSource(passage: String) = PublisherSource(
    R.string.source_rovio, ROVIO_NOTICE, passage, verificationDate,
    documentDate = LocalDate.of(2023, 12, 6)
)

private fun chromeSource(article: String, passage: String) = PublisherSource(
    R.string.source_chrome,
    "https://support.google.com/chrome/answer/$article?co=GENIE.Platform%3DAndroid&hl=en",
    passage, verificationDate
)

private val googlePolicyDate = LocalDate.of(2026, 12, 21)

private fun googleSource(passage: String) = PublisherSource(
    R.string.source_google, "https://policies.google.com/privacy?hl=en-US", passage, googlePolicyDate,
    documentDate = LocalDate.of(2026, 12, 10)
)

private fun spotifySource(passage: String) = PublisherSource(
    R.string.source_spotify, "https://www.spotify.com/us/legal/privacy-policy/", passage,
    LocalDate.of(2026, 10, 27), documentDate = LocalDate.of(2026, 7, 1)
)

private fun netflixSource(passage: String) = PublisherSource(
    R.string.source_netflix, "https://help.netflix.com/legal/privacy", passage,
    LocalDate.of(2026, 10, 27), documentDate = LocalDate.of(2026, 4, 10)
)

private fun firefoxSource(passage: String) = PublisherSource(
    R.string.source_firefox, "https://www.mozilla.org/en-US/privacy/firefox/", passage,
    LocalDate.of(2026, 12, 21), documentDate = LocalDate.of(2026, 5, 4)
)

private val googlePersonalizedAds = PublisherFinding(
    PublisherCategory.AD_TARGETING, R.string.finding_google_ads,
    googleSource("Provide personalized services, including content and ads – Depending on your settings, we may also show you personalized ads"),
    shortReason = R.string.finding_google_ads_short
)

private val individualFindings = mapOf(
    // The Android listing for com.rovio.baba links directly to Rovio's notice.
    "com.rovio.baba" to listOf(
        PublisherFinding(
            PublisherCategory.AD_TARGETING, R.string.finding_rovio_targeting,
            rovioSource("§ 3 – personalize the ads you see in our Games"),
            shortReason = R.string.finding_rovio_targeting_short
        ),
        PublisherFinding(
            PublisherCategory.AD_SHARING, R.string.finding_rovio_sharing,
            rovioSource("§ 3, § 3.1 – share it with our advertising partners"),
            shortReason = R.string.finding_rovio_sharing_short
        ),
        PublisherFinding(
            PublisherCategory.ACTIVITY, R.string.finding_rovio_activity,
            rovioSource("§ 4 – information about your progress or purchases in our Games"),
            shortReason = R.string.finding_rovio_activity_short
        ),
        PublisherFinding(
            PublisherCategory.ACTIVITY, R.string.finding_rovio_progress,
            PublisherSource(
                R.string.source_rovio_help,
                "https://roviosupport.helpshift.com/hc/en/10-angry-birds-2/faq/2813-the-return-of-the-offline-mode/",
                "Treasure Pass Progress in Offline Mode – saved and automatically synced",
                verificationDate
            )
        )
    ),
    "com.android.chrome" to listOf(
        PublisherFinding(
            PublisherCategory.BROWSING, R.string.finding_chrome_history,
            chromeSource("165139", "Sync tabs and browsing history – History and tabs"),
            shortReason = R.string.finding_chrome_sync_short
        )
    ),
    // Google's policy covers all services offered by Google LLC and names YouTube and Search as examples.
    "com.google.android.youtube" to listOf(
        googlePersonalizedAds,
        PublisherFinding(
            PublisherCategory.ACTIVITY, R.string.finding_youtube_activity,
            googleSource("Your activity – Videos you watch"),
            shortReason = R.string.finding_youtube_activity_short
        )
    ),
    "com.google.android.googlequicksearchbox" to listOf(
        googlePersonalizedAds,
        PublisherFinding(
            PublisherCategory.ACTIVITY, R.string.finding_google_search,
            googleSource("Your activity – Terms you search for"),
            shortReason = R.string.finding_google_search_short
        )
    ),
    "com.spotify.music" to listOf(
        PublisherFinding(
            PublisherCategory.AD_TARGETING, R.string.finding_spotify_targeting,
            spotifySource("Tailored advertising controls – use information about you to personalize ads to be more relevant"),
            shortReason = R.string.finding_spotify_targeting_short
        ),
        PublisherFinding(
            PublisherCategory.AD_SHARING, R.string.finding_spotify_sharing,
            spotifySource("§ 5, Advertising partners – so Spotify and our advertising partners can deliver more relevant advertising to you"),
            shortReason = R.string.finding_spotify_sharing_short
        ),
        PublisherFinding(
            PublisherCategory.ACTIVITY, R.string.finding_spotify_activity,
            spotifySource("§ 3, Usage Data – search queries, streaming history"),
            shortReason = R.string.finding_spotify_activity_short
        )
    ),
    "com.netflix.mediaclient" to listOf(
        PublisherFinding(
            PublisherCategory.AD_TARGETING, R.string.finding_netflix_targeting,
            netflixSource("Advertising Choices – If you are eligible for Behavioral Advertisements"),
            shortReason = R.string.finding_netflix_targeting_short
        ),
        PublisherFinding(
            PublisherCategory.AD_SHARING, R.string.finding_netflix_sharing,
            netflixSource("Who We Disclose Personal Information To – We may disclose certain personal information to Advertising Companies"),
            shortReason = R.string.finding_netflix_sharing_short
        ),
        PublisherFinding(
            PublisherCategory.ACTIVITY, R.string.finding_netflix_activity,
            netflixSource("Categories of Personal Information – Netflix viewing and gaming history; search queries on the Netflix service"),
            shortReason = R.string.finding_netflix_activity_short
        )
    ),
    "org.mozilla.firefox" to listOf(
        PublisherFinding(
            PublisherCategory.AD_SHARING, R.string.finding_firefox_sharing,
            firefoxSource("Firefox New Tab – shared with our advertising partners on an aggregated and/or de-identified basis"),
            shortReason = R.string.finding_firefox_sharing_short
        ),
        PublisherFinding(
            PublisherCategory.ACTIVITY, R.string.finding_firefox_activity,
            firefoxSource("Data definitions – how many tabs you have open or what you’ve clicked on"),
            shortReason = R.string.finding_firefox_activity_short
        )
    ),
    "org.telegram.messenger" to listOf(
        PublisherFinding(
            PublisherCategory.AD_TARGETING, R.string.finding_telegram_targeting,
            PublisherSource(
                R.string.source_telegram, "https://telegram.org/privacy",
                "§ 5.6.1 – approximated based on the country and area code of a user's phone number or their IP address",
                LocalDate.of(2026, 10, 27), documentDate = LocalDate.of(2026, 8, 21)
            ),
            shortReason = R.string.finding_telegram_targeting_short
        )
    ),
    "com.whatsapp" to listOf(
        PublisherFinding(
            PublisherCategory.ACTIVITY, R.string.finding_whatsapp_activity,
            PublisherSource(
                R.string.source_whatsapp, "https://www.whatsapp.com/legal/privacy-policy-eea",
                "Usage Information – We collect information about your usage of our Services.",
                LocalDate.of(2026, 12, 21), documentDate = LocalDate.of(2026, 12, 2)
            ),
            shortReason = R.string.finding_whatsapp_activity_short
        )
    )
)

internal val publisherCatalog: Map<String, List<PublisherFinding>> =
    individualFindings + publisherPolicies.filter { it.findings.isNotEmpty() }.associate { it.packageName to it.findings }

internal val publisherAccessCatalog = mapOf(
    "com.rovio.baba" to listOf(
        AccessEvidence(
            setOf(permission.ACCESS_FINE_LOCATION, permission.ACCESS_COARSE_LOCATION, PermissionNames.ACCESS_BACKGROUND_LOCATION),
            R.string.finding_rovio_location,
            PublisherSource(
                R.string.source_rovio_play, ANGRY_BIRDS_PLAY,
                "Data safety – This app may collect these data types: Location",
                verificationDate
            )
        ),
        AccessEvidence(
            setOf(permission.READ_EXTERNAL_STORAGE, permission.WRITE_EXTERNAL_STORAGE),
            R.string.finding_rovio_storage,
            PublisherSource(
                R.string.source_rovio_help,
                "https://roviosupport.helpshift.com/hc/en/10-angry-birds-2/faq/2002-request-delete-my-data/?p=all",
                "Why does the game request access to my data storage when installing it?",
                verificationDate
            )
        )
    ),
    "com.android.chrome" to listOf(
        AccessEvidence(
            setOf(permission.ACCESS_FINE_LOCATION, permission.ACCESS_COARSE_LOCATION, PermissionNames.ACCESS_BACKGROUND_LOCATION),
            R.string.finding_chrome_location,
            chromeSource("142065", "How Chrome uses your location – Google Location Services")
        ),
        AccessEvidence(
            setOf(permission.CAMERA, permission.RECORD_AUDIO),
            R.string.finding_chrome_camera_mic,
            chromeSource("114662", "Learn about permissions that can be changed – Camera and microphone")
        )
    ),
    "com.google.android.apps.maps" to listOf(
        AccessEvidence(
            setOf(permission.ACCESS_FINE_LOCATION, permission.ACCESS_COARSE_LOCATION, PermissionNames.ACCESS_BACKGROUND_LOCATION),
            R.string.finding_maps_location,
            googleSource("Your location information – We collect location information when you use our services")
        )
    )
)

internal data class PublisherApp(val app: AnalyzableApp, val findings: List<PublisherFinding>) {
    fun summaryFindings(category: PublisherCategory? = null): List<PublisherFinding> =
        findings.filter { it.outcome == EvidenceOutcome.REPORTED && (category == null || it.category == category) }
            .distinctBy { it.category }

    val categories = summaryFindings().map { it.category }
}

internal data class CategoryCoverage(val matches: List<PublisherApp>, val evaluatedCount: Int)

internal class PrivacyOverview(
    appsByName: List<AnalyzableApp>,
    catalog: Map<String, List<PublisherFinding>> = publisherCatalog
) {
    val apps = appsByName.distinctBy { it.packageName }.map { app ->
        PublisherApp(app, catalog[app.packageName].orEmpty())
    }
    private val verifiedApps = apps.filter { it.categories.isNotEmpty() }

    private val coverageByCategory = PublisherCategory.entries.associateWith { category ->
        CategoryCoverage(
            matches = verifiedApps.filter { category in it.categories },
            evaluatedCount = apps.count { app -> app.findings.any { it.category == category } }
        )
    }

    fun coverage(category: PublisherCategory): CategoryCoverage = coverageByCategory.getValue(category)
}
