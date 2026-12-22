package com.privacysnitch.app

import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.annotation.StringRes
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.zip.ZipFile
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * An advertising or analytics library recognised by the names of its classes. [forwarding] is the operator's
 * own documentation, or a partner's, that its servers can pass events on to advertising companies.
 */
internal enum class KnownSdk(
    val label: String,
    val operator: String,
    val kind: ServiceKind,
    val forwarding: String?,
    vararg val prefixes: String
) {
    META_EVENTS(
        "Facebook SDK", "Meta", ServiceKind.ANALYTICS, null,
        "com/facebook/appevents/", "com/facebook/internal/FacebookInitProvider"
    ),
    META_ADS("Meta Audience Network", "Meta", ServiceKind.ADS, null, "com/facebook/ads/"),
    GOOGLE_ADS("Google Mobile Ads", "Google", ServiceKind.ADS, null, "com/google/android/gms/ads/MobileAds"),
    GOOGLE_ANALYTICS(
        "Google Analytics", "Google", ServiceKind.ANALYTICS, null,
        "com/google/firebase/analytics/FirebaseAnalytics", "com/google/android/gms/measurement/AppMeasurementService"
    ),
    TIKTOK("TikTok Business SDK", "TikTok", ServiceKind.ANALYTICS, null, "com/tiktok/TikTokBusinessSdk"),
    SNAP_ADS("Snap Ad Kit", "Snap", ServiceKind.ADS, null, "com/snap/adkit/"),
    APPLOVIN("AppLovin", "AppLovin", ServiceKind.ADS, null, "com/applovin/"),
    UNITY_ADS("Unity Ads", "Unity Ads", ServiceKind.ADS, null, "com/unity3d/ads/"),
    IRONSOURCE("ironSource", "ironSource", ServiceKind.ADS, null, "com/ironsource/mediationsdk/", "com/ironsource/sdk/"),
    VUNGLE("Vungle", "Vungle", ServiceKind.ADS, null, "com/vungle/ads/", "com/vungle/warren/"),
    CHARTBOOST("Chartboost", "Chartboost", ServiceKind.ADS, null, "com/chartboost/sdk/"),
    INMOBI("InMobi", "InMobi", ServiceKind.ADS, null, "com/inmobi/ads/", "com/inmobi/media/"),
    ADJUST(
        "Adjust", "Adjust", ServiceKind.ANALYTICS,
        "https://help.adjust.com/en/article/set-up-facebook", "com/adjust/sdk/"
    ),
    APPSFLYER(
        "AppsFlyer", "AppsFlyer", ServiceKind.ANALYTICS,
        "https://support.appsflyer.com/hc/en-us/articles/207273946", "com/appsflyer/"
    ),
    BRANCH(
        "Branch", "Branch", ServiceKind.ANALYTICS,
        "https://help.branch.io/docs/basic-postback-configuration", "io/branch/referral/"
    ),
    KOCHAVA(
        "Kochava", "Kochava", ServiceKind.ANALYTICS,
        "https://docs.digitalturbine.com/measurement/mmp-guides/kochava", "com/kochava/"
    ),
    REVENUECAT(
        "RevenueCat", "RevenueCat", ServiceKind.ANALYTICS,
        "https://www.revenuecat.com/docs/integrations/attribution/reference/meta-ads", "com/revenuecat/purchases/"
    ),
    SEGMENT(
        "Segment", "Twilio Segment", ServiceKind.ANALYTICS,
        "https://www.twilio.com/docs/segment/connections/destinations/catalog/actions-facebook-conversions-api",
        "com/segment/analytics/"
    ),
    MPARTICLE(
        "mParticle", "mParticle", ServiceKind.ANALYTICS,
        "https://docs.mparticle.com/integrations/facebook/event/", "com/mparticle/"
    ),
    AMPLITUDE("Amplitude", "Amplitude", ServiceKind.ANALYTICS, null, "com/amplitude/android/", "com/amplitude/api/"),
    MIXPANEL("Mixpanel", "Mixpanel", ServiceKind.ANALYTICS, null, "com/mixpanel/android/"),
    BRAZE("Braze", "Braze", ServiceKind.ANALYTICS, null, "com/braze/"),
    CLEVERTAP("CleverTap", "CleverTap", ServiceKind.ANALYTICS, null, "com/clevertap/android/"),
    ONESIGNAL("OneSignal", "OneSignal", ServiceKind.ANALYTICS, null, "com/onesignal/"),
    APPMETRICA("AppMetrica", "Yandex", ServiceKind.ANALYTICS, null, "io/appmetrica/analytics/", "com/yandex/metrica/")
}

/** A collection default written in the app's manifest. The app can change most of them while it runs. */
internal data class SdkSetting(val sdk: KnownSdk, @get:StringRes val title: Int, val enabled: Boolean)

internal data class EmbeddedSdks(
    val sdks: List<KnownSdk>,
    val settings: List<SdkSetting>,
    /** False when some of the app's code could not be read, so the list can miss a library. */
    val complete: Boolean
)

private class SettingKey(val sdk: KnownSdk, val key: String, @get:StringRes val title: Int, val inverted: Boolean = false)

private val settingKeys = listOf(
    SettingKey(KnownSdk.META_EVENTS, "com.facebook.sdk.AutoLogAppEventsEnabled", R.string.sdk_setting_auto_events),
    SettingKey(KnownSdk.META_EVENTS, "com.facebook.sdk.AdvertiserIDCollectionEnabled", R.string.sdk_setting_ad_id),
    SettingKey(KnownSdk.GOOGLE_ANALYTICS, "firebase_analytics_collection_deactivated", R.string.sdk_setting_collection, true),
    SettingKey(KnownSdk.GOOGLE_ANALYTICS, "firebase_analytics_collection_enabled", R.string.sdk_setting_collection),
    SettingKey(KnownSdk.GOOGLE_ANALYTICS, "google_analytics_adid_collection_enabled", R.string.sdk_setting_ad_id),
    SettingKey(
        KnownSdk.GOOGLE_ANALYTICS, "google_analytics_default_allow_ad_personalization_signals",
        R.string.sdk_setting_ad_personalization
    )
)

/** Class names in the manifest stay readable even when the code is obfuscated. */
internal fun sdksInComponents(components: Collection<String>): Set<KnownSdk> {
    val names = components.map { it.replace('.', '/') }
    return KnownSdk.entries.filter { sdk -> names.any { name -> sdk.prefixes.any(name::startsWith) } }.toSet()
}

private val sdkByDescriptor = KnownSdk.entries.flatMap { sdk -> sdk.prefixes.map { "L$it" to sdk } }.toMap()

internal fun sdksInDex(dex: ByteArray): Set<KnownSdk> =
    definedTypePrefixes(dex, sdkByDescriptor.keys).mapNotNull(sdkByDescriptor::get).toSet()

/** Only settings the manifest states. A missing one is not read as on or off. */
internal fun sdkSettings(found: Collection<KnownSdk>, value: (String) -> Boolean?): List<SdkSetting> =
    settingKeys.filter { it.sdk in found }
        .mapNotNull { key -> value(key.key)?.let { SdkSetting(key.sdk, key.title, it != key.inverted) } }
        .filterNot { it.title == R.string.sdk_setting_collection && it.enabled }
        .distinct()

/** Reads the installed package files. Nothing leaves the phone. */
internal suspend fun PackageManager.readEmbeddedSdks(packageName: String): EmbeddedSdks {
    val info = getApplicationInfo(packageName, PackageManager.GET_META_DATA)
    val components = componentNames(packageName)
    val found = sdksInComponents(components.orEmpty()).toMutableSet()
    var complete = components != null
    var codeSeen = false
    for (path in listOfNotNull(info.sourceDir) + info.splitSourceDirs.orEmpty()) {
        try {
            ZipFile(File(path)).use { apk ->
                for (entry in apk.entries().asSequence().filter { it.name.isDexEntry() }) {
                    currentCoroutineContext().ensureActive()
                    codeSeen = true
                    if (entry.size !in 0..MAX_DEX_BYTES) {
                        complete = false
                        continue
                    }
                    found += sdksInDex(apk.getInputStream(entry).use { it.readExactly(entry.size.toInt()) })
                }
            }
        } catch (_: IOException) {
            complete = false
        } catch (_: SecurityException) {
            complete = false
        } catch (_: OutOfMemoryError) {
            complete = false
        }
    }
    // Preinstalled apps can keep their code outside the package file.
    if (!codeSeen && info.flags and ApplicationInfo.FLAG_HAS_CODE != 0) complete = false
    return EmbeddedSdks(found.sorted(), sdkSettings(found) { info.metaData.flag(it) }, complete)
}

private const val MAX_DEX_BYTES = 64L * 1024 * 1024

/** The package only claims its sizes. Reading no more than that keeps a crafted one from filling the memory. */
internal fun InputStream.readExactly(size: Int): ByteArray {
    val bytes = ByteArray(size)
    var filled = 0
    while (filled < size) {
        val count = read(bytes, filled, size - filled)
        if (count < 0) throw IOException("Shorter than stated")
        filled += count
    }
    if (read() >= 0) throw IOException("Longer than stated")
    return bytes
}

private val dexEntry = Regex("""classes\d*\.dex""")
private fun String.isDexEntry() = dexEntry.matches(this)

@Suppress("DEPRECATION") // The value can be a boolean or text, and the typed getters accept only one of them.
private fun Bundle?.flag(key: String): Boolean? = this?.get(key)?.toString()?.lowercase()?.toBooleanStrictOrNull()

/** Null when a part could not be read. One request for everything can exceed Android's transfer limit. */
@Suppress("DEPRECATION") // The int flag overload also supports Android 8–12.
private fun PackageManager.componentNames(packageName: String): List<String>? {
    fun read(flag: Int, components: (PackageInfo) -> Array<out android.content.pm.ComponentInfo>?): List<String> =
        components(getPackageInfo(packageName, flag or PackageManager.MATCH_DISABLED_COMPONENTS)).orEmpty().map { it.name }
    return try {
        read(PackageManager.GET_ACTIVITIES) { it.activities } +
            read(PackageManager.GET_SERVICES) { it.services } +
            read(PackageManager.GET_RECEIVERS) { it.receivers } +
            read(PackageManager.GET_PROVIDERS) { it.providers }
    } catch (missing: PackageManager.NameNotFoundException) {
        throw missing
    } catch (_: RuntimeException) {
        null // Android reports a too large answer this way.
    }
}
