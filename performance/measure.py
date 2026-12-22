"""Compares builds of Privacy Snitch on the connected emulator.

Usage: measure.py <folder with sample apps> <name=apk> [<name=apk> ...]
The builds take turns, so that a slow moment of the emulator does not hit only one of them.
"""
import json
import os
import pathlib
import re
import statistics
import subprocess
import sys
import time
import xml.etree.ElementTree as ElementTree

APP = "com.privacysnitch.app"
ROUNDS = 3
STARTS = 6
IDLE_SECONDS = 60

results = {}


def adb(*command, check=True):
    return subprocess.run(["adb", *command], check=check, capture_output=True, text=True, timeout=300).stdout


def shell(command, check=False):
    return adb("shell", command, check=check)


def add(build, metric, value):
    results.setdefault(metric, {}).setdefault(build, []).append(value)


def mark_log():
    """Clearing the log does not always work on Android 9, so only lines after a unique mark count."""
    mark = f"mark-{time.time_ns()}"
    shell(f"log -t PerfMark {mark}")
    return mark


def wait_log(mark, pattern, timeout=90):
    end = time.time() + timeout
    while time.time() < end:
        found = re.search(pattern, adb("logcat", "-d").rpartition(mark)[2])
        if found:
            return found
        time.sleep(0.5)
    raise SystemExit(f"Not in the log: {pattern}")


def milliseconds(text):
    parts = re.fullmatch(r"(?:(\d+)s)?(\d+)ms", text)
    return int(parts[1] or 0) * 1000 + int(parts[2])


def cold_start(build, state):
    shell(f"am force-stop {APP}")
    time.sleep(2)
    mark = mark_log()
    output = shell(f"am start -W -n {APP}/.MainActivity")
    add(build, f"start, first frame ({state})", int(re.search(r"TotalTime: (\d+)", output)[1]))
    drawn = wait_log(mark, r"Fully drawn " + re.escape(APP) + r"\S*: \+(\S+ms)")
    add(build, f"start, results shown ({state})", milliseconds(drawn[1]))
    scan = wait_log(mark, r"PerfScan\s*:\s*(\d+) (.*)")
    add(build, f"first scan ({state})", int(scan[1]))
    for part in scan[2].split():
        name, spent = part.split("=")
        add(build, f"... of that {name} ({state})", int(spent))


def screen():
    for _ in range(10):
        shell("rm -f /sdcard/screen.xml; uiautomator dump /sdcard/screen.xml")
        text = shell("cat /sdcard/screen.xml")
        if text.strip().startswith("<?xml"):
            return ElementTree.fromstring(text)
        time.sleep(1)
    raise SystemExit("The screen could not be read")


def size():
    found = re.findall(r"(\d+)x(\d+)", shell("wm size"))[-1]
    return int(found[0]), int(found[1])


def swipe(duration=250):
    width, height = size()
    shell(f"input swipe {width // 2} {int(height * 0.75)} {width // 2} {int(height * 0.3)} {duration}")


def tap(text):
    for _ in range(12):
        for node in screen().iter("node"):
            if node.get("text") == text:
                left, top, right, bottom = map(int, re.findall(r"\d+", node.get("bounds")))
                shell(f"input tap {(left + right) // 2} {(top + bottom) // 2}")
                time.sleep(2)
                return
        swipe()
        time.sleep(1)
    raise SystemExit(f"Not on screen: {text}")


def memory(build, metric):
    output = shell(f"dumpsys meminfo {APP}")
    add(build, metric, int(re.search(r"TOTAL(?: PSS)?:?\s+(\d+)", output)[1]) / 1024)
    for part in ("Java Heap", "Native Heap", "Code", "Graphics", "Private Other", "System"):
        found = re.search(part + r":\s+(\d+)", output)
        if found:
            add(build, f"... of that {part}: {metric}", int(found[1]) / 1024)


def largest_files(build):
    """Which mapped files the process holds alone. Explains jumps in the memory of the code."""
    sizes, file = {}, ""
    for line in shell(f"cat /proc/$(pidof {APP})/smaps").splitlines():
        header = re.match(r"[0-9a-f]+-[0-9a-f]+ \S+ \S+ \S+ \S+\s*(.*)", line)
        if header:
            file = header[1]
        elif line.startswith(("Private_Clean:", "Private_Dirty:")):
            sizes[file, line[8:13]] = sizes.get((file, line[8:13]), 0) + int(line.split()[1])
    top = sorted(sizes.items(), key=lambda item: -item[1])[:6]
    print(f"Largest mappings of {build}: " + ", ".join(f"{file} {kind} {size // 1024} MB" for (file, kind), size in top))


def scrolling(build, open_list, all_apps):
    tap(open_list)
    tap(all_apps)
    shell(f"dumpsys gfxinfo {APP} reset")
    for _ in range(12):
        swipe(duration=120)
        time.sleep(0.4)
    time.sleep(1)
    output = shell(f"dumpsys gfxinfo {APP}")
    for name, pattern in {
        "scrolling, janky frames (%)": r"Janky frames: \d+ \((\S+)%\)",
        "scrolling, median frame (ms)": r"50th percentile: (\d+)ms",
        "scrolling, 95th percentile (ms)": r"95th percentile: (\d+)ms",
    }.items():
        add(build, name, float(re.search(pattern, output)[1]))
    memory(build, "memory after scrolling (MB)")


def process():
    """Process ID, processor time in milliseconds and the voluntary switches of each thread."""
    pid = shell(f"pidof {APP}").strip()
    if not pid:
        raise SystemExit("Privacy Snitch is not running")
    fields = shell(f"cat /proc/{pid}/stat").rsplit(")", 1)[1].split()
    switches = dict(re.findall(
        r"^Pid:\s+(\d+).*?^voluntary_ctxt_switches:\s+(\d+)", shell(f"cat /proc/{pid}/task/*/status"),
        re.MULTILINE | re.DOTALL
    ))
    return pid, (int(fields[11]) + int(fields[12])) * 10, switches


def write_settings(file, switch):
    """Turns on one of the app's own switches. Root is needed for it."""
    folder = f"/data/data/{APP}/shared_prefs"
    owner = shell(f"stat -c %U /data/data/{APP}").strip()
    settings = f'<?xml version="1.0" encoding="utf-8"?><map><boolean name="{switch}" value="true" /></map>'
    shell(f"mkdir -p {folder}; echo '{settings}' > {folder}/{file}.xml; chown -R {owner}:{owner} {folder}; restorecon -R {folder}")


def background(build):
    """The camera and microphone monitor with nothing to report."""
    shell(f"am force-stop {APP}")
    write_settings("observation", "enabled")
    shell(f"am start -W -n {APP}/.MainActivity")
    time.sleep(10)
    if "ObservationService" not in shell(f"dumpsys activity services {APP}"):
        raise SystemExit("Monitoring did not start")
    shell("input keyevent KEYCODE_HOME")
    time.sleep(30)
    pid, busy, switches = process()
    time.sleep(IDLE_SECONDS)
    after = process()
    if after[0] != pid:
        raise SystemExit("Privacy Snitch was restarted")
    minutes = IDLE_SECONDS / 60
    add(build, "monitoring, processor time (ms per minute)", (after[1] - busy) / minutes)
    add(build, "monitoring, thread wake-ups (per minute)", sum(int(count) - int(switches.get(thread, 0)) for thread, count in after[2].items()) / minutes)
    memory(build, "monitoring, memory (MB)")
    shell(f"am force-stop {APP}")


def label(name):
    """The app's own text, so rewording it does not break the measurement."""
    values = pathlib.Path(__file__).parent.parent / "app/src/main/res/values"
    for file in values.glob("*.xml"):
        for text in ElementTree.parse(file).iter("string"):
            if text.get("name") == name:
                return text.text
    raise SystemExit(f"No text named {name}")


def main():
    samples, builds = sys.argv[1], dict(item.split("=", 1) for item in sys.argv[2:])
    open_list, all_apps = label("home_show_all"), label("scan_filter_all")
    api = shell("getprop ro.build.version.sdk").strip()
    adb("root")
    time.sleep(5)
    adb("wait-for-device")
    adb("logcat", "-G", "8M")
    for index, apk in enumerate(sorted(pathlib.Path(samples).glob("*.apk"))):
        adb("install", "-r", *(["-g"] if index % 2 else []), str(apk))
    for name, apk in builds.items():
        add(name, "APK size (MB)", os.path.getsize(apk) / 1e6)
    for turn in range(ROUNDS):
        for name, apk in builds.items():
            adb("uninstall", APP, check=False)
            adb("install", apk)
            shell(f"pm grant {APP} android.permission.POST_NOTIFICATIONS")
            write_settings("home", "introduced")
            for _ in range(STARTS):
                cold_start(name, "just installed")
            shell(f"cmd package compile -m speed-profile -f {APP}")
            for _ in range(STARTS):
                cold_start(name, "compiled by profile")
            time.sleep(5)
            memory(name, "memory on the home screen (MB)")
            largest_files(name)
            scrolling(name, open_list, all_apps)
            background(name)
            print(f"Round {turn + 1}: {name} done")
    print(f"## API {api}, medians\n")
    print("| | " + " | ".join(builds) + " |\n|" + "---|" * (len(builds) + 1))
    for metric, values in results.items():
        print(f"| {metric} | " + " | ".join(
            f"{statistics.median(values[name]):.1f}" if name in values else "" for name in builds
        ) + " |")
    print("\nAll values: " + json.dumps(results))


main()
