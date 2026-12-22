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


insert(
    "ScanViewModel.kt", "ScanSnapshot(reviews, Instant.now())",
    '.also { android.util.Log.i("PerfScan", "${SystemClock.elapsedRealtime() - startedAt}") }'
)
insert(
    "PermissionBrowser.kt", "val status = scan.status\n",
    "    androidx.activity.compose.ReportDrawnWhen { status.snapshot != null }\n"
)
