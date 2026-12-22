#!/usr/bin/env bash
# Builds small apps without code, so that a scan has something to read. Usage: apps.sh <folder> <count>
set -euo pipefail
here=$(cd "$(dirname "$0")" && pwd)
out=$1
tools=$(ls -d "$ANDROID_HOME"/build-tools/* | sort -V | tail -1)
platform=$(ls -d "$ANDROID_HOME"/platforms/android-* | sort -V | tail -1)/android.jar
mkdir -p "$out"
export here out tools platform

make_app() {
    local n=$1 work permissions p list
    work=$(mktemp -d)
    list=(CAMERA RECORD_AUDIO ACCESS_FINE_LOCATION ACCESS_COARSE_LOCATION READ_CONTACTS READ_CALENDAR READ_SMS CALL_PHONE
        READ_PHONE_STATE BLUETOOTH_CONNECT READ_MEDIA_IMAGES READ_MEDIA_VIDEO POST_NOTIFICATIONS SYSTEM_ALERT_WINDOW
        PACKAGE_USAGE_STATS MANAGE_EXTERNAL_STORAGE SCHEDULE_EXACT_ALARM WRITE_SETTINGS)
    permissions=
    for p in INTERNET ACCESS_NETWORK_STATE WAKE_LOCK VIBRATE FOREGROUND_SERVICE RECEIVE_BOOT_COMPLETED; do
        permissions+="<uses-permission android:name=\"android.permission.$p\"/>"
    done
    for ((p = 0; p < ${#list[@]}; p++)); do
        if (((n + p) % 3 != 0)); then permissions+="<uses-permission android:name=\"android.permission.${list[p]}\"/>"; fi
    done
    mkdir -p "$work/res/values" "$work/res/mipmap-xxhdpi"
    cp "$here"/../app/src/main/res/mipmap-xxhdpi/ic_launcher.webp "$work/res/mipmap-xxhdpi/"
    echo "<resources><string name=\"label\">Zkušební aplikace $n</string></resources>" > "$work/res/values/strings.xml"
    cat > "$work/AndroidManifest.xml" <<XML
<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="com.privacysnitch.sample.app$n"
    android:versionCode="1" android:versionName="1">
    <uses-sdk android:minSdkVersion="26" android:targetSdkVersion="36"/>
    $permissions
    <application android:hasCode="false" android:label="@string/label" android:icon="@mipmap/ic_launcher">
        <activity android:name="android.app.Activity" android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN"/>
                <category android:name="android.intent.category.LAUNCHER"/>
            </intent-filter>
        </activity>
    </application>
</manifest>
XML
    "$tools/aapt2" compile --dir "$work/res" -o "$work/res.zip"
    "$tools/aapt2" link -o "$work/app.apk" -I "$platform" --manifest "$work/AndroidManifest.xml" "$work/res.zip"
    "$tools/zipalign" -f 4 "$work/app.apk" "$work/aligned.apk"
    "$tools/apksigner" sign --ks "$HOME/.android/debug.keystore" --ks-pass pass:android \
        --v4-signing-enabled false --out "$out/sample-$n.apk" "$work/aligned.apk"
}
export -f make_app
seq "$2" | xargs -P 4 -I{} bash -euc 'make_app {}'
