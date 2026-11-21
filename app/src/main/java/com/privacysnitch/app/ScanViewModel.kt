package com.privacysnitch.app

import android.app.Application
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class ScanSnapshot(
    val reviews: List<AppReview>,
    val publisherOverview: PrivacyOverview,
    val completedAt: Instant
) {
    val withPublisherSources = reviews.count {
        publisherCatalog[it.app.packageName].orEmpty().isNotEmpty() ||
            publisherAccessCatalog[it.app.packageName].orEmpty().isNotEmpty()
    }
    val unknownPermissions = reviews.count { it.hasUnknownPermissions }
}

internal data class ScanStatus(
    val snapshot: ScanSnapshot? = null,
    val running: Boolean = false,
    val done: Int = 0,
    val total: Int? = null,
    val failed: Boolean = false
)

internal class ScanViewModel(application: Application) : AndroidViewModel(application) {
    var status by mutableStateOf(ScanStatus())
        private set

    fun scan(locale: Locale) {
        if (status.running) return
        status = ScanStatus(snapshot = status.snapshot, running = true)
        val app = getApplication<Application>()
        viewModelScope.launch {
            try {
                val snapshot = withContext(Dispatchers.IO) {
                    val reviews = app.packageManager.findAppReviews(app.packageName) { done, total ->
                        withContext(Dispatchers.Main) { status = status.copy(done = done, total = total) }
                    }.sortedWith(
                        compareBy<AppReview, String>(Collator.getInstance(locale)) { it.app.label }
                            .thenBy { it.app.packageName }
                    )
                    ScanSnapshot(reviews, PrivacyOverview(reviews.map { it.app }), Instant.now())
                }
                status = ScanStatus(snapshot = snapshot)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                status = ScanStatus(snapshot = status.snapshot, failed = true)
            }
        }
    }
}
