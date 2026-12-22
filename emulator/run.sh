#!/usr/bin/env bash
# Runs every device test on the connected emulator. Usage: emulator/run.sh <folder with the APKs> <results folder>
set -uo pipefail
here=$(dirname "$0")
apks=$1
out=$2
# debug, or preview: the optimised build that is published, only with the debug signature.
build=${BUILD:-debug}
mkdir -p "$out"
# Tells the workflow that the emulator came up, so a failure from now on is a real one.
touch "$out/started"
failed=0

app=com.privacysnitch.app
probe=com.privacysnitch.probe

# Crashes of either app and notes from the tests, taken from the log since the last call.
show_log() {
    adb logcat -d > "$out/logcat-$1.txt"
    adb logcat -c
    echo "::group::Log of $1"
    grep -E ' ProbeNote *: | E AndroidRuntime: |ANR in com.privacysnitch|Fatal signal|Abort message' "$out/logcat-$1.txt" | cut -c1-1500
    echo "::endgroup::"
}

# am instrument exits with 0 even when tests fail, so the result is read from its output.
run() {
    local name=$1; shift
    echo "::group::$name"
    timeout 900 adb shell am instrument -w -r "$@" | tr -d '\r' > "$out/$name.txt"
    grep -E '^INSTRUMENTATION_STATUS: (class|test|stack)=|^INSTRUMENTATION_STATUS_CODE|^OK|^Tests run|^INSTRUMENTATION_(CODE|RESULT|FAILED)|^\s+at com.privacysnitch|^Visible|Error' "$out/$name.txt"
    echo "::endgroup::"
    show_log "$name"
    python3 "$here/report.py" "$name" "$out/$name.txt"
    if ! grep -q '^OK (' "$out/$name.txt"; then
        failed=1
    else
        echo "$name: $(grep '^OK (' "$out/$name.txt")"
    fi
}

# Android 17 can restart its system right after the first boot, so wait until it stays up.
wait_until_stable() {
    local streak=0
    for _ in $(seq 90); do
        if adb shell 'service check package; service check activity; pm path android' 2>&1 | grep -c ': found\|^package:' | grep -q 3; then
            streak=$((streak + 1))
        else
            streak=0
        fi
        [ $streak -ge 10 ] && return
        sleep 2
    done
    echo "::warning::Android did not settle"
}

wait_for_boot() {
    adb wait-for-device
    until [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = 1 ]; do sleep 2; done
    wait_until_stable
    # BOOT_COMPLETED reaches apps a little later than the property is set.
    sleep 20
}

python3 "$here/server.py" &
server=$!
trap 'kill $server' EXIT

# The Android 17 image cannot copy a picture from the emulated graphics card and crashes when it tries
# (assertion hasReadColorBufferDma in mapper.ranchu.so). The gesture bar does it to match its colour,
# so it is replaced by buttons. The system also does it whenever an app is left, which cannot be turned
# off, so only a test that stays inside the app can run there.
sdk=$(adb shell getprop ro.build.version.sdk | tr -d '\r')
if [ "$sdk" -ge 37 ]; then
    # The system may be crashing right now, so repeat.
    for _ in $(seq 60); do
        adb shell cmd overlay enable-exclusive --category com.android.internal.systemui.navbar.threebutton
        adb shell cmd overlay list | grep -q '^\[x\] com.android.internal.systemui.navbar.threebutton' && break
        sleep 2
    done
fi
# The optimised build has no names of texts, so the tests look them up in the debug build.
provide_texts() {
    [ "$build" = debug ] && return
    adb push "$apks/app-$1-debug.apk" /data/local/tmp/privacy-snitch-texts.apk
    adb shell chmod 644 /data/local/tmp/privacy-snitch-texts.apk
}

wait_until_stable
# A frozen launcher on a slow emulator would cover everything. Crashes of the app are read from the log.
adb shell settings put global hide_error_dialogs 1
adb logcat -G 8M
if ! adb install -r -g "$apks/emulator-debug.apk"; then
    echo "::group::Why the installation failed"
    adb wait-for-device
    adb logcat -d -b all | grep -E ' [EF] (AndroidRuntime|DEBUG|libc|Watchdog|init|Zygote|SurfaceFlinger)|Fatal signal|WATCHDOG|exited due to|system_server.*died|lowmemorykiller' | tail -120 | cut -c1-260
    adb shell 'df -h /data; free -m; getprop ro.build.fingerprint'
    echo "::endgroup::"
    wait_until_stable
    adb install -r -g "$apks/emulator-debug.apk"
fi
adb install -r "$apks/emulator-debug-androidTest.apk"
# The build for Google Play is the one most people get, so it goes through everything it can.
provide_texts play
adb install -r "$apks/app-play-$build.apk" || failed=1
[ "$build" = debug ] && adb install -r "$apks/app-play-debug-androidTest.apk"

if [ "$sdk" -ge 37 ]; then
    run one-visit -e class $probe.OneVisitTest $probe.test/androidx.test.runner.AndroidJUnitRunner
    adb reboot
    sleep 10
    wait_for_boot
    run after-restart -e class $probe.RestartTest#monitoringIsStillOn $probe.test/androidx.test.runner.AndroidJUnitRunner
    adb pull "/sdcard/Android/data/$probe/files/screenshots" "$out/" || true
    exit $failed
fi

run device -e class $probe.DeviceTest $probe.test/androidx.test.runner.AndroidJUnitRunner
run access -e class $probe.AccessTest $probe.test/androidx.test.runner.AndroidJUnitRunner
run accessibility -e class $probe.AccessibilityTest $probe.test/androidx.test.runner.AndroidJUnitRunner
[ "$build" = debug ] && run app $app.test/androidx.test.runner.AndroidJUnitRunner

run before-restart -e class $probe.RestartTest#turnMonitoringOn $probe.test/androidx.test.runner.AndroidJUnitRunner
adb reboot
sleep 10
wait_for_boot
run after-restart -e class $probe.RestartTest#monitoringIsStillOn $probe.test/androidx.test.runner.AndroidJUnitRunner
adb install -r "$apks/app-play-$build.apk"
sleep 15
run after-update -e class $probe.RestartTest#monitoringIsStillOn $probe.test/androidx.test.runner.AndroidJUnitRunner

if grep -hE "(SecurityException|Permission Denial|permission).*(INTERNET|ACCESS_NETWORK_STATE)" "$out"/logcat-*.txt | grep "$app"; then
    echo "::error title=Missing permission::The Google Play build needs a network permission it does not have"
    failed=1
fi

# The other build has the same package name. Only it can show server lookups.
[ "$build" = debug ] && adb uninstall $app.test
adb uninstall $app
provide_texts full
adb install "$apks/app-full-$build.apk" || failed=1
run network -e class $probe.NetworkTest $probe.test/androidx.test.runner.AndroidJUnitRunner
run full-screens -e class $probe.DeviceTest#everyScreenOpens $probe.test/androidx.test.runner.AndroidJUnitRunner

if grep -h "ANR in $app" "$out"/logcat-*.txt; then
    echo "::error title=Frozen::Privacy Snitch stopped responding, see logcat"
    failed=1
fi
if grep -h -A 25 'FATAL EXCEPTION' "$out"/logcat-*.txt | grep -A 25 "Process: $app"; then
    echo "::error title=Crash::Privacy Snitch crashed, see logcat"
    failed=1
fi
adb pull "/sdcard/Android/data/$probe/files/screenshots" "$out/" || true
exit $failed
