package com.privacysnitch.app

import androidx.annotation.StringRes

internal enum class ServiceKind(@get:StringRes val title: Int) {
    ADS(R.string.service_ads),
    ANALYTICS(R.string.service_analytics),
    DIAGNOSTICS(R.string.service_diagnostics)
}

internal data class KnownService(val operator: String, val kind: ServiceKind)

/**
 * A short list of domains that serve mainly one purpose. It names the service a domain belongs to,
 * not what was sent. Domains with mixed use, such as facebook.com or googleapis.com, stay out.
 */
private val knownServices = mapOf(
    "doubleclick.net" to KnownService("Google", ServiceKind.ADS),
    "googlesyndication.com" to KnownService("Google", ServiceKind.ADS),
    "googleadservices.com" to KnownService("Google", ServiceKind.ADS),
    "app-measurement.com" to KnownService("Google Analytics", ServiceKind.ANALYTICS),
    "google-analytics.com" to KnownService("Google Analytics", ServiceKind.ANALYTICS),
    "crashlytics.com" to KnownService("Firebase Crashlytics", ServiceKind.DIAGNOSTICS),
    "applovin.com" to KnownService("AppLovin", ServiceKind.ADS),
    "unityads.unity3d.com" to KnownService("Unity Ads", ServiceKind.ADS),
    "vungle.com" to KnownService("Vungle", ServiceKind.ADS),
    "inmobi.com" to KnownService("InMobi", ServiceKind.ADS),
    "criteo.com" to KnownService("Criteo", ServiceKind.ADS),
    "taboola.com" to KnownService("Taboola", ServiceKind.ADS),
    "outbrain.com" to KnownService("Outbrain", ServiceKind.ADS),
    "adjust.com" to KnownService("Adjust", ServiceKind.ANALYTICS),
    "appsflyer.com" to KnownService("AppsFlyer", ServiceKind.ANALYTICS),
    "appsflyersdk.com" to KnownService("AppsFlyer", ServiceKind.ANALYTICS),
    "mixpanel.com" to KnownService("Mixpanel", ServiceKind.ANALYTICS),
    "amplitude.com" to KnownService("Amplitude", ServiceKind.ANALYTICS),
    "sentry.io" to KnownService("Sentry", ServiceKind.DIAGNOSTICS),
    "bugsnag.com" to KnownService("Bugsnag", ServiceKind.DIAGNOSTICS)
)

internal fun knownService(domain: String): KnownService? =
    generateSequence(domain) { it.substringAfter('.', "").ifEmpty { null } }.firstNotNullOfOrNull { knownServices[it] }

/** How questions for advertising domains relate to what the publisher says about advertising. */
internal enum class AdComparison(@get:StringRes val text: Int) {
    MATCHES_STATEMENT(R.string.compare_matches),
    NO_STATEMENT(R.string.compare_no_statement),
    DIFFERS(R.string.compare_differs),
    OPENS_ANY_WEB(R.string.compare_browser)
}

/** Null when no advertising domain was seen, because then there is nothing to compare. */
internal fun compareAds(
    lookups: List<DomainLookups>, findings: List<PublisherFinding>, opensAnyWeb: Boolean
): AdComparison? {
    if (lookups.none { knownService(it.domain)?.kind == ServiceKind.ADS }) return null
    // The sites a browser opens look up ad servers too, so its publisher cannot be judged by them.
    if (opensAnyWeb) return AdComparison.OPENS_ANY_WEB
    val statements = findings.filter {
        it.category == PublisherCategory.AD_TARGETING || it.category == PublisherCategory.AD_SHARING
    }
    return when {
        statements.any { it.outcome == EvidenceOutcome.REPORTED } -> AdComparison.MATCHES_STATEMENT
        statements.isEmpty() -> AdComparison.NO_STATEMENT
        else -> AdComparison.DIFFERS
    }
}
