package com.privacysnitch.app

import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.runtime.saveable.Saver
import androidx.core.content.edit

/** The Android screen where an access can be turned off. */
internal enum class CleanupTarget(@get:StringRes val open: Int, @get:StringRes val hint: Int, val action: String, val opensApp: Boolean) {
    APP(R.string.phone_access_settings, R.string.cleanup_hint_app, Settings.ACTION_APPLICATION_DETAILS_SETTINGS, true),
    ACCESSIBILITY(R.string.service_accessibility_open, R.string.cleanup_hint_list, Settings.ACTION_ACCESSIBILITY_SETTINGS, false),
    NOTIFICATIONS(R.string.service_notifications_open, R.string.cleanup_hint_list, Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS, false),
    USAGE(R.string.data_usage_open_access, R.string.cleanup_hint_list, Settings.ACTION_USAGE_ACCESS_SETTINGS, false)
}

internal enum class CleanupState { GRANTED, SCOPE_CHANGED, REMOVED, UNKNOWN }

/**
 * One access of an app. [before] and [now] are texts, because the numbers of resources can differ after
 * an update, which this state may outlive. [marks] are those of the last state that could be read.
 */
internal data class CleanupItem(
    val category: PermissionCategory, val before: String, val marks: Set<String>,
    val state: CleanupState = CleanupState.GRANTED, val now: String = before
) {
    val target = when (category) {
        PermissionCategory.ACCESSIBILITY -> CleanupTarget.ACCESSIBILITY
        PermissionCategory.NOTIFICATION_ACCESS -> CleanupTarget.NOTIFICATIONS
        PermissionCategory.USAGE -> CleanupTarget.USAGE
        else -> CleanupTarget.APP
    }
}

/** [recordsSince] is set only for apps that nobody opened for a long time. */
internal data class CleanupStep(
    val app: AnalyzableApp, val type: AppType, val items: List<CleanupItem>,
    val lastOpened: Long? = null, val recordsSince: Long? = null,
    val visitedSettings: Boolean = false, val kept: Boolean = false, val gone: Boolean = false
) {
    val unused = recordsSince != null
    val removed = items.filter { it.state == CleanupState.REMOVED }
    val rescoped = items.filter { it.state == CleanupState.SCOPE_CHANGED }
    val changed = gone || removed.isNotEmpty() || rescoped.isNotEmpty()
    val canKeep = !gone && !kept && items.any { it.state != CleanupState.REMOVED }
    val keptMarks = items.filter { it.state != CleanupState.REMOVED }.flatMapTo(mutableSetOf()) { it.marks }
}

/** One pass through the apps. It ends with a summary, when [index] is past the last step. */
internal data class CleanupSession(val steps: List<CleanupStep>, val index: Int = 0) {
    val current get() = steps.getOrNull(index)

    fun update(packageName: String, change: (CleanupStep) -> CleanupStep) =
        copy(steps = steps.map { if (it.app.packageName == packageName) change(it) else it })
}

/**
 * Apps worth a decision: access that the type of the app does not explain, and every sensitive access of
 * an unused app. What the user decided to keep is left out until the app gains something more.
 */
internal fun cleanupSteps(
    reviews: List<AppReview>, unused: UnusedState?, kept: Map<String, Set<String>>, text: (Int) -> String
): List<CleanupStep> {
    val ready = unused as? UnusedState.Ready
    val unusedApps = ready?.apps.orEmpty().associateBy { it.review.app.packageName }
    return reviews.mapNotNull { review ->
        val name = review.app.packageName
        val idle = unusedApps[name]
        val offered = if (idle != null) review.access.orEmpty().filter { it.grantedLabel != null } else review.unclearAccess
        val items = offered.filterNot { kept[name].orEmpty().containsAll(it.grantedMarks()) }
            .map { CleanupItem(it.category, text(requireNotNull(it.grantedLabel)), it.grantedMarks()) }
        if (items.isEmpty()) null
        else CleanupStep(review.app, review.type, items, idle?.lastOpened, if (idle != null) ready?.recordsSince else null)
    }.sortedWith(compareByDescending<CleanupStep> { it.unused }.thenByDescending { it.items.size })
}

/** Compares the step with what Android says now. An access that cannot be read is never called removed. */
internal fun CleanupStep.readAgain(result: Result<AppPermissionReport>, text: (Int) -> String): CleanupStep {
    val report = result.getOrNull()
    if (report == null && result.exceptionOrNull() is PackageManager.NameNotFoundException) return copy(gone = true)
    val access = report?.review?.access
    return copy(gone = false, items = items.map { item ->
        val entry = access?.find { it.category == item.category }
        val label = entry?.grantedLabel?.let(text)
        when {
            label != null -> item.copy(
                state = if (label == item.before) CleanupState.GRANTED else CleanupState.SCOPE_CHANGED,
                now = label, marks = entry.grantedMarks()
            )
            access == null || entry?.hasUnknownState == true -> item.copy(state = CleanupState.UNKNOWN)
            else -> item.copy(state = CleanupState.REMOVED)
        }
    })
}

/** What the user decided to keep, per app, in the marks that changes are stored with. It never leaves the phone. */
internal class CleanupStore(context: Context) {
    private val settings = context.getSharedPreferences("cleanup", Context.MODE_PRIVATE)

    fun kept(): Map<String, Set<String>> = settings.all.mapNotNull { (name, marks) ->
        (marks as? Set<*>)?.let { name to it.filterIsInstance<String>().toSet() }
    }.toMap()

    fun keep(packageName: String, marks: Set<String>) =
        settings.edit { putStringSet(packageName, kept()[packageName].orEmpty() + marks) }

    fun offerAgain(packageName: String) = settings.edit { remove(packageName) }

    /** Forgets apps that are gone. An empty list means a scan without results, not a phone without apps. */
    fun forgetMissing(present: Set<String>) {
        val missing = settings.all.keys - present
        if (present.isNotEmpty() && missing.isNotEmpty()) settings.edit { missing.forEach { remove(it) } }
    }
}

/**
 * Android may end the app while the user is in Settings, and the comparison is needed right after that.
 * Plain texts and numbers can always be restored, even by a newer version.
 */
internal val cleanupSessionSaver = Saver<CleanupSession?, ArrayList<Any?>>(
    save = { session ->
        session?.let {
            arrayListOf<Any?>(it.index).apply {
                for (step in it.steps) {
                    addAll(
                        listOf(
                            step.app.packageName, step.app.label, step.app.iconRevision, step.type.name,
                            step.lastOpened, step.recordsSince, step.visitedSettings, step.kept, step.gone
                        )
                    )
                    add(step.items.flatMapTo(ArrayList()) { item ->
                        listOf(item.category.name, item.before, item.marks.joinToString(","), item.state.name, item.now)
                    })
                }
            }
        }
    },
    restore = { saved ->
        // Another version may store it differently. Starting over is then better than guessing.
        try {
            CleanupSession(saved.drop(1).chunked(10).map { restoreStep(it) }, saved[0] as Int)
        } catch (_: RuntimeException) {
            null
        }
    }
)

private fun restoreStep(saved: List<Any?>) = CleanupStep(
    AnalyzableApp(saved[0] as String, saved[1] as String, saved[2] as Long), AppType.valueOf(saved[3] as String),
    items = (saved[9] as List<*>).filterIsInstance<String>().chunked(5).map { (category, before, marks, state, now) ->
        CleanupItem(
            PermissionCategory.valueOf(category), before, marks.split(",").filter(String::isNotEmpty).toSet(),
            CleanupState.valueOf(state), now
        )
    },
    lastOpened = saved[4] as Long?, recordsSince = saved[5] as Long?,
    visitedSettings = saved[6] as Boolean, kept = saved[7] as Boolean, gone = saved[8] as Boolean
)
