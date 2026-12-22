package com.privacysnitch.app

import androidx.annotation.StringRes

/** Granted access in the form that is stored between checks. The names must not change. */
private const val BACKGROUND_LOCATION = "LOCATION_IN_BACKGROUND"
private const val EVERYTHING = "*"

/** What one check found out about an app. [unknown] holds access that no check could read so far. */
internal data class KnownApp(
    val packageName: String, val label: String, val granted: Set<String>, val unknown: Set<String> = emptySet()
) {
    fun couldNotRead(mark: String) = mark in unknown || EVERYTHING in unknown
}

internal enum class ChangeKind(@get:StringRes val title: Int) {
    INSTALLED(R.string.change_installed),
    GRANTED(R.string.change_granted),
    REMOVED(R.string.change_removed),
    GONE(R.string.change_gone)
}

/** A difference between two checks. [at] is the time of the check that noticed it, not of the change. */
internal data class AppChange(
    val at: Long, val packageName: String, val label: String, val kind: ChangeKind, val marks: Set<String> = emptySet()
) {
    val gainedAccess = marks.isNotEmpty() && (kind == ChangeKind.INSTALLED || kind == ChangeKind.GRANTED)
}

/** Null for access that this version no longer distinguishes. */
@StringRes
internal fun markTitle(mark: String): Int? =
    if (mark == BACKGROUND_LOCATION) R.string.change_background_location
    else PermissionCategory.entries.find { it.name == mark }?.title

private val backgroundLabels =
    setOf(R.string.review_precise_location_background, R.string.review_approximate_location_background, R.string.review_background_location)

/** Empty for access that is not granted. */
internal fun SensitiveAccess.grantedMarks(): Set<String> = when (grantedLabel) {
    null -> emptySet()
    in backgroundLabels -> setOf(category.name, BACKGROUND_LOCATION)
    else -> setOf(category.name)
}

/** Access that could not be read this time keeps its last known state. */
internal fun AppReview.toKnown(previous: KnownApp?): KnownApp {
    val access = access
        ?: return previous?.copy(label = app.label) ?: KnownApp(app.packageName, app.label, emptySet(), setOf(EVERYTHING))
    val granted = mutableSetOf<String>()
    val undecided = mutableSetOf<String>()
    for (entry in access) {
        val marks = entry.grantedMarks()
        granted += marks
        if (entry.hasUnknownState) {
            if (marks.isEmpty()) undecided += entry.category.name
            if (entry.category == PermissionCategory.LOCATION && BACKGROUND_LOCATION !in marks) undecided += BACKGROUND_LOCATION
        }
    }
    return KnownApp(
        app.packageName, app.label,
        granted = granted + undecided.filter { previous != null && it in previous.granted },
        unknown = undecided.filterTo(mutableSetOf()) { previous == null || previous.couldNotRead(it) }
    )
}

/**
 * [compareAccess] is false after an update of Android or Privacy Snitch, which can read access
 * differently. A difference would then say nothing about the app.
 */
internal fun findChanges(before: Map<String, KnownApp>, now: List<KnownApp>, at: Long, compareAccess: Boolean): List<AppChange> {
    val present = now.mapTo(mutableSetOf()) { it.packageName }
    return buildList {
        for (app in now) {
            val old = before[app.packageName]
            if (old == null) {
                add(AppChange(at, app.packageName, app.label, ChangeKind.INSTALLED, app.granted))
            } else if (compareAccess) {
                val gained = (app.granted - old.granted).filterNotTo(mutableSetOf()) { old.couldNotRead(it) }
                val lost = old.granted - app.granted
                if (gained.isNotEmpty()) add(AppChange(at, app.packageName, app.label, ChangeKind.GRANTED, gained))
                if (lost.isNotEmpty()) add(AppChange(at, app.packageName, app.label, ChangeKind.REMOVED, lost))
            }
        }
        for (app in before.values) {
            if (app.packageName !in present) add(AppChange(at, app.packageName, app.label, ChangeKind.GONE))
        }
    }
}
