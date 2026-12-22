"""Adds timing marks to a throwaway copy of the sources. Usage: prepare.py <source tree>"""
import pathlib
import sys

code = pathlib.Path(sys.argv[1], "app/src/main/java/com/privacysnitch/app")


def insert(name, anchor, text):
    file = code / name
    source = file.read_text(encoding="utf-8")
    if source.count(anchor) != 1:
        sys.exit(f"{name}: expected {anchor!r} once")
    file.write_text(source.replace(anchor, anchor + text), encoding="utf-8")


def time_part(file_name, expression, part):
    """Adds up the time spent in one expression. Reads that run side by side count separately."""
    file = code / file_name
    source = file.read_text(encoding="utf-8")
    if source.count(expression) != 1:
        sys.exit(f"{file_name}: expected {expression!r} once")
    file.write_text(source.replace(expression, f'Perf.time("{part}") {{ {expression} }}'), encoding="utf-8")


(code / "Perf.kt").write_text("""package com.privacysnitch.app

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

internal object Perf {
    val parts = ConcurrentHashMap<String, AtomicLong>()

    inline fun <T> time(part: String, work: () -> T): T {
        val start = System.nanoTime()
        try {
            return work()
        } finally {
            parts.computeIfAbsent(part) { AtomicLong() }.addAndGet(System.nanoTime() - start)
        }
    }

    fun report() = parts.toSortedMap().map { (part, spent) -> "$part=${spent.get() / 1_000_000}" }.joinToString(" ")
}
""", encoding="utf-8")

time_part("ScanViewModel.kt", "ScanSnapshot(reviews, Instant.now())", "snapshot")
insert(
    "ScanViewModel.kt", 'Perf.time("snapshot") { ScanSnapshot(reviews, Instant.now()) }',
    '.also { android.util.Log.i("PerfScan", "${SystemClock.elapsedRealtime() - startedAt} ${Perf.report()}") }'
)
time_part("AppPermissions.kt", "queryIntentActivities(launcherIntent, 0)", "list")
if "launcherApplications" in (code / "AppReview.kt").read_text(encoding="utf-8"):
    time_part("AppReview.kt", "application.appLabel(packageManager)", "labels")
else:
    time_part("AppPermissions.kt", "it.appLabel(this)", "labels")
time_part("AppReview.kt", "getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS)", "permissions")
time_part("AppReview.kt", "reader.read(info)", "switches")
time_part("AppReview.kt", "readEnabledServices()", "services")
time_part("AppReview.kt", "info.applicationInfo?.let(types::typeOf)", "types")
insert(
    "PermissionBrowser.kt", "val status = scan.status\n",
    "    androidx.activity.compose.ReportDrawnWhen { status.snapshot != null }\n"
)
