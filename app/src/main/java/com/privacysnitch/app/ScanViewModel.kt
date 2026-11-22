package com.privacysnitch.app

import android.app.Application
import android.content.pm.PackageManager
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.text.Collator
import java.time.Instant
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class ScanSnapshot(
    val reviews: List<AppReview>,
    val completedAt: Instant,
) {
    val publisherOverview = PrivacyOverview(reviews.map { it.app })
    val withPublisherSources = reviews.count { (app, _, _) ->
        publisherCatalog[app.packageName].orEmpty().isNotEmpty() ||
            publisherAccessCatalog[app.packageName].orEmpty().isNotEmpty()
    }
    val unknownPermissions = reviews.count { it.hasUnknownPermissions }
    fun withPackage(packageName: String, replacement: AppReview?): ScanSnapshot {
        val existing = reviews.find { it.app.packageName == packageName } ?: return this
        if (existing == replacement) return this
        return copy(reviews = reviews.mapNotNull { if (it == existing) replacement else it })
    }

}

internal data class ScanStatus(
    val snapshot: ScanSnapshot? = null,
    val running: Boolean = false,
    val done: Int = 0,
    val total: Int? = null,
    val failed: Boolean = false
)

private const val MIN_SCAN_VISIBLE_MS = 700L

internal class ScanViewModel(application: Application) : AndroidViewModel(application) {
    var status by mutableStateOf(ScanStatus())
        private set

    private val packageReads = Mutex()

    fun refreshReport(packageName: String) = viewModelScope.async {
        packageReads.withLock {
            val manager = getApplication<Application>().packageManager
            val result = try {
                Result.success(withContext(Dispatchers.IO) { manager.readAppPermissionReport(packageName) })
            } catch (missing: PackageManager.NameNotFoundException) {
                Result.failure(missing)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                Result.failure(failure)
            }
            val snapshot = status.snapshot
            if (snapshot != null) {
                val report = result.getOrNull()
                val previous = snapshot.reviews.find { it.app.packageName == packageName }
                val replacement = when {
                    report != null -> report.review
                    result.exceptionOrNull() is PackageManager.NameNotFoundException -> null
                    previous != null -> AppReview(previous.app, null)
                    else -> null
                }
                status = status.copy(snapshot = snapshot.withPackage(packageName, replacement))
            }
            result
        }
    }

    fun scan(locale: Locale) {
        if (status.running) return
        val startedAt = SystemClock.elapsedRealtime()
        status = status.copy(running = true, done = 0, total = null)
        val app = getApplication<Application>()
        viewModelScope.launch {
            packageReads.withLock {
                try {
                    val snapshot = withContext(Dispatchers.IO) {
                        var lastProgress = 0L
                        val reviews = app.packageManager.findAppReviews(app.packageName) { done, total ->
                            val now = SystemClock.elapsedRealtime()
                            if (done == 0 || done == total || now - lastProgress >= 100L) {
                                lastProgress = now
                                withContext(Dispatchers.Main) { status = status.copy(done = done, total = total) }
                            }
                        }.sortedWith(
                            compareBy<AppReview, String>(Collator.getInstance(locale)) { it.app.label }
                                .thenBy { it.app.packageName }
                        )
                        ScanSnapshot(reviews, Instant.now())
                    }
                    val remaining = MIN_SCAN_VISIBLE_MS - (SystemClock.elapsedRealtime() - startedAt)
                    if (remaining > 0) delay(remaining)
                    status = ScanStatus(snapshot = snapshot)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    status = ScanStatus(snapshot = status.snapshot, failed = true)
                }
            }
        }
    }
}
