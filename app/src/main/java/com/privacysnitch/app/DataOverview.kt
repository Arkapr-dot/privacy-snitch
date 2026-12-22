package com.privacysnitch.app

import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.os.Build
import android.os.Process
import androidx.annotation.StringRes
import java.time.Duration

internal enum class DataPeriod(@param:StringRes val label: Int, val duration: Duration) {
    DAY(R.string.data_overview_day, Duration.ofDays(1)),
    WEEK(R.string.data_overview_week, Duration.ofDays(7)),
    MONTH(R.string.data_overview_month, Duration.ofDays(30))
}

internal enum class DataSourceKind { SYSTEM, INSTALLED, UNKNOWN, REMOVED, TETHERING }

/** One line of Android's accounting. Several apps can share it, and some lines belong to no app. */
internal data class DataSource(
    val uid: Int,
    val kind: DataSourceKind,
    val apps: List<AnalyzableApp>,
    val usage: DataUsage,
    val sharedUid: Boolean
) {
    val systemPart = kind == DataSourceKind.SYSTEM && isSystemPart(uid)
}

// Android can hide some apps of a shared UID, so sharedUid may be true even with one known app.
internal data class UidOwner(val kind: DataSourceKind, val apps: List<AnalyzableApp> = emptyList(), val sharedUid: Boolean = false)

internal data class DataOverview(val sources: List<DataSource>, val includesMobile: Boolean) {
    fun sentBy(kind: DataSourceKind): Long = sources.filter { it.kind == kind }.sumOf { it.usage.sent }
}

internal sealed interface DataOverviewState {
    data object Loading : DataOverviewState
    data object AccessNeeded : DataOverviewState
    data object Failed : DataOverviewState
    data class Ready(val overview: DataOverview) : DataOverviewState
}

// The app ID repeats in every user profile of the phone. IDs below the first app belong to Android itself.
private const val UIDS_PER_USER = 100_000

internal fun appId(uid: Int): Int = uid % UIDS_PER_USER

private val SANDBOX_APP_IDS = 20_000..29_999

/** Android 13+ runs ad SDKs in a separate process whose UID is the app's UID plus 10,000. */
internal fun appUid(uid: Int): Int = if (appId(uid) in SANDBOX_APP_IDS) uid - 10_000 else uid

private fun isSystemPart(uid: Int): Boolean = uid >= 0 && appId(uid) < Process.FIRST_APPLICATION_UID

internal fun rankDataSources(samples: List<DataUsageSample>, owner: (Int) -> UidOwner): List<DataSource> =
    samples.groupBy { it.uid }
        .mapValues { (uid, own) -> summarizeDataUsage(uid, own) }
        .filterValues { it.sent > 0 || it.received > 0 }
        .map { (uid, usage) -> owner(uid).let { DataSource(uid, it.kind, it.apps, usage, it.sharedUid) } }
        .sortedWith(
            compareByDescending<DataSource> { it.usage.sent }
                .thenByDescending { it.usage.received }
                .thenBy { it.uid }
        )

internal fun uidKind(uid: Int, hasApps: Boolean, anyPreinstalled: Boolean): DataSourceKind = when {
    uid == NetworkStats.Bucket.UID_REMOVED -> DataSourceKind.REMOVED
    uid == NetworkStats.Bucket.UID_TETHERING -> DataSourceKind.TETHERING
    isSystemPart(uid) || anyPreinstalled -> DataSourceKind.SYSTEM
    hasApps -> DataSourceKind.INSTALLED
    // Android hides the names of some apps, so nothing can be said about where this one came from.
    else -> DataSourceKind.UNKNOWN
}

@Suppress("DEPRECATION") // sharedUserId stays the only sign of a shared UID whose other apps are hidden.
private fun PackageManager.uidOwner(uid: Int): UidOwner {
    val applications = if (uid < 0) emptyList() else getPackagesForUid(uid).orEmpty().mapNotNull { name ->
        try {
            getPackageInfo(name, 0)
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    }
    val systemFlags = ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP
    return UidOwner(
        uidKind(
            uid,
            hasApps = applications.isNotEmpty(),
            anyPreinstalled = applications.any { (it.applicationInfo?.flags ?: 0) and systemFlags != 0 }
        ),
        applications.map {
            AnalyzableApp(
                it.packageName,
                it.applicationInfo?.loadLabel(this)?.toString() ?: it.packageName,
                it.lastUpdateTime
            )
        }.sortedWith(compareBy({ it.label.lowercase() }, { it.packageName })),
        sharedUid = applications.size > 1 || applications.any { it.sharedUserId != null }
    )
}

@Suppress("DEPRECATION") // NetworkStatsManager still identifies networks by these constants.
internal fun Context.readDataOverview(period: DataPeriod): DataOverviewState {
    if (!hasUsageAccess()) return DataOverviewState.AccessNeeded
    // Before Android 10, mobile data can only be queried with the SIM's subscriber ID.
    val includesMobile = Build.VERSION.SDK_INT >= 29
    val networks = listOfNotNull(
        ConnectivityManager.TYPE_WIFI,
        ConnectivityManager.TYPE_MOBILE.takeIf { includesMobile }
    )
    val end = System.currentTimeMillis()
    val start = end - period.duration.toMillis()
    return try {
        val manager = getSystemService(NetworkStatsManager::class.java)
        val samples = networks.flatMap { network ->
            // No answer is a failure. Treating it as empty would understate the totals.
            val stats = manager.querySummary(network, null, start, end) ?: return DataOverviewState.Failed
            stats.use { it.samples() }
        }
        DataOverviewState.Ready(DataOverview(rankDataSources(samples, packageManager::uidOwner), includesMobile))
    } catch (_: Exception) {
        // Besides SecurityException, some Android versions throw runtime exceptions from this service.
        DataOverviewState.Failed
    }
}
