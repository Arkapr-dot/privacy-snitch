package com.privacysnitch.app

import android.Manifest.permission
import androidx.annotation.StringRes
import java.time.LocalDate

internal enum class PublisherCategory(@get:StringRes val title: Int, @get:StringRes val reason: Int) {
    AD_TARGETING(R.string.publisher_targeting, R.string.publisher_reason_targeting),
    AD_SHARING(R.string.publisher_sharing, R.string.publisher_reason_sharing),
    BROWSING(R.string.publisher_browsing, R.string.publisher_reason_browsing),
    ACTIVITY(R.string.publisher_activity, R.string.publisher_reason_activity)
}

internal enum class EvidenceOutcome { REPORTED, EXPLICITLY_ABSENT }

internal data class PublisherSource(
    @get:StringRes val title: Int,
    val url: String,
    val passage: String,
    val verifiedOn: LocalDate,
    val documentDate: LocalDate? = null
)

internal data class PublisherFinding(
    val category: PublisherCategory,
    @get:StringRes val explanation: Int,
    val source: PublisherSource,
    val outcome: EvidenceOutcome = EvidenceOutcome.REPORTED,
    @get:StringRes val shortReason: Int = explanation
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

internal val publisherCatalog = mapOf(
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
    )
)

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
    val topApps = verifiedApps.sortedByDescending { it.categories.size }.take(3)

    private val coverageByCategory = PublisherCategory.entries.associateWith { category ->
        CategoryCoverage(
            matches = verifiedApps.filter { category in it.categories },
            evaluatedCount = apps.count { app -> app.findings.any { it.category == category } }
        )
    }

    fun coverage(category: PublisherCategory): CategoryCoverage = coverageByCategory.getValue(category)
}
