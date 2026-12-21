package com.privacysnitch.app

import androidx.annotation.StringRes
import java.time.LocalDate

/** When or on what basis the publisher says it handles the data. */
internal enum class DeclaredCondition(@get:StringRes val note: Int?) {
    NONE(null),
    CONSENT(R.string.condition_consent),
    PERMISSION(R.string.condition_permission),
    OPTIONAL(R.string.condition_optional)
}

internal enum class DeclaredData(@get:StringRes val title: Int) {
    PRECISE_LOCATION(R.string.data_precise_location),
    APPROXIMATE_LOCATION(R.string.data_approximate_location),
    /** The document mentions location without saying how precise it is. */
    LOCATION(R.string.data_location),
    ADVERTISING_ID(R.string.data_advertising_id),
    DEVICE_ID(R.string.data_device_id),
    INSTALLATION_ID(R.string.data_installation_id),
    ACCOUNT_ID(R.string.data_account_id),
    ADDRESS_BOOK(R.string.data_address_book),
    CONTACT_DETAILS(R.string.data_contact_details),
    SEARCH_HISTORY(R.string.data_search_history),
    PURCHASE_HISTORY(R.string.data_purchase_history),
    IN_APP_ACTIVITY(R.string.data_in_app_activity),
    HEALTH_FITNESS(R.string.data_health_fitness),
    MESSAGES(R.string.data_messages),
    PHOTOS_VIDEOS(R.string.data_photos_videos),
    AUDIO(R.string.data_audio),
    PAYMENT_DATA(R.string.data_payment),
    INSTALLED_APPS(R.string.data_installed_apps),
    BIOMETRIC(R.string.data_biometric)
}

internal enum class DeclaredPurpose(@get:StringRes val title: Int) {
    SERVICE(R.string.purpose_service),
    PERSONALIZATION(R.string.purpose_personalization),
    ADVERTISING(R.string.purpose_advertising),
    MARKETING(R.string.purpose_marketing),
    ANALYTICS(R.string.purpose_analytics),
    SECURITY(R.string.purpose_security)
}

internal enum class DeclaredRecipient(@get:StringRes val title: Int) {
    AD_PARTNERS(R.string.recipient_ad_partners),
    ANALYTICS_PROVIDERS(R.string.recipient_analytics),
    SERVICE_PROVIDERS(R.string.recipient_service),
    GROUP_COMPANIES(R.string.recipient_group),
    BUSINESS_PARTNERS(R.string.recipient_business),
    OTHER_USERS(R.string.recipient_users)
}

/** One kind of data in the publisher's document. An empty set means the passage does not say. */
internal data class DataDeclaration(
    val data: DeclaredData,
    val source: PublisherSource,
    val purposes: Set<DeclaredPurpose>,
    val recipients: Set<DeclaredRecipient>,
    val condition: DeclaredCondition,
    val namedRecipients: String?
)

/** What one publisher's own document says about the apps it covers. */
internal class PublisherPolicy(
    val packageName: String,
    val findings: List<PublisherFinding>,
    val data: List<DataDeclaration>
)

internal class PublisherPolicyBuilder(
    private val publisher: String,
    private val url: String,
    private val documentDate: LocalDate?
) {
    val findings = mutableListOf<PublisherFinding>()
    val data = mutableListOf<DataDeclaration>()

    private fun source(passage: String) =
        PublisherSource(R.string.source_policy, url, passage, policiesVerifiedOn, documentDate, publisher)

    fun reports(
        category: PublisherCategory, passage: String,
        condition: DeclaredCondition = DeclaredCondition.NONE, namedRecipients: String? = null
    ) {
        val text = when (category) {
            PublisherCategory.AD_TARGETING -> R.string.policy_targeting
            PublisherCategory.AD_SHARING -> R.string.policy_sharing
            PublisherCategory.BROWSING -> R.string.policy_browsing
            PublisherCategory.ACTIVITY -> R.string.policy_activity
        }
        findings += PublisherFinding(
            category, text, source(passage), condition = condition, namedRecipients = namedRecipients
        )
    }

    /** Only for a statement that rules the category out for the Android app. */
    fun excludes(category: PublisherCategory, passage: String, @StringRes explanation: Int) {
        findings += PublisherFinding(category, explanation, source(passage), EvidenceOutcome.EXPLICITLY_ABSENT)
    }

    fun declares(
        type: DeclaredData, passage: String,
        purposes: Set<DeclaredPurpose> = emptySet(),
        recipients: Set<DeclaredRecipient> = emptySet(),
        condition: DeclaredCondition = DeclaredCondition.NONE,
        namedRecipients: String? = null
    ) {
        data += DataDeclaration(type, source(passage), purposes, recipients, condition, namedRecipients)
    }
}

/** The day every passage in the policy lists was compared with the published document. */
private val policiesVerifiedOn = LocalDate.of(2026, 12, 21)

/** [documentDate] stays null when the document gives no full date. */
internal fun policy(
    packageName: String, publisher: String, url: String, documentDate: String? = null,
    content: PublisherPolicyBuilder.() -> Unit
): PublisherPolicy {
    val builder = PublisherPolicyBuilder(publisher, url, documentDate?.let(LocalDate::parse)).apply(content)
    return PublisherPolicy(packageName, builder.findings, builder.data)
}

internal val publisherPolicies: List<PublisherPolicy> = czechPolicies() + globalPolicies()

internal val publisherDataCatalog: Map<String, List<DataDeclaration>> =
    publisherPolicies.filter { it.data.isNotEmpty() }.associate { it.packageName to it.data }

internal fun hasPublisherSources(packageName: String): Boolean =
    !publisherCatalog[packageName].isNullOrEmpty() ||
        !publisherAccessCatalog[packageName].isNullOrEmpty() ||
        packageName in publisherDataCatalog
