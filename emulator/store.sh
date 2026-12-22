#!/usr/bin/env bash
# Takes the Google Play screenshots and records the video for the foreground service form.
# Usage: emulator/store.sh <folder with the APKs> <results folder>
set -uo pipefail
here=$(dirname "$0")
apks=$1
out=$2
mkdir -p "$out"
probe=com.privacysnitch.probe
failed=0

wait_for_boot() {
    adb wait-for-device
    until [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = 1 ]; do sleep 2; done
    sleep 20
}

play() {
    timeout 600 adb shell am instrument -w -r -e class "$probe.StoreMaterial#$1" \
        $probe.test/androidx.test.runner.AndroidJUnitRunner | tr -d '\r' | tee "$out/$1.txt" | grep -v '^INSTRUMENTATION_STATUS'
    grep -q '^OK (' "$out/$1.txt" || failed=1
}

python3 "$here/server.py" &
server=$!
trap 'kill $server' EXIT

adb root
adb wait-for-device
adb shell setprop persist.sys.locale cs-CZ
adb shell setprop persist.sys.timezone Europe/Prague
adb reboot
sleep 10
wait_for_boot
adb shell settings put global hide_error_dialogs 1
adb logcat -G 8M

# The build for Google Play, once the app has more than one.
app=$apks/app-play-debug.apk
[ -f "$app" ] || app=$apks/app-debug.apk
echo "Using $app"
adb install -r -g "$apks/emulator-debug.apk"
adb install -r "$apks/emulator-debug-androidTest.apk"
adb install -r "$app"

demo() { adb shell am broadcast -a com.android.systemui.demo -e command "$@" > /dev/null; }
adb shell settings put global sysui_demo_allowed 1
demo enter
demo notifications -e visible false
demo battery -e level 100 -e plugged false
demo network -e wifi show -e level 4 -e fully true
demo clock -e hhmm "$(TZ=Europe/Prague date +%H%M)"
play screenshots
demo exit

# The video starts like a new installation: no consent and no records.
adb shell pm clear com.privacysnitch.app > /dev/null
adb shell settings put system show_touches 1
adb shell screenrecord --bit-rate 8000000 --time-limit 180 /sdcard/video.mp4 &
recording=$!
sleep 2
play video
adb shell pkill -INT screenrecord
wait $recording
sleep 2
adb pull /sdcard/video.mp4 "$out/"
adb pull "/sdcard/Android/data/$probe/files/screenshots" "$out/"
adb logcat -d > "$out/logcat.txt"
grep ' ProbeNote *: ' "$out/logcat.txt" | cut -c1-1500
exit $failed
