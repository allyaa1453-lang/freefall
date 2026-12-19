#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
: "${SDK:?Set ANDROID_HOME to the Android SDK directory}"
BT="$SDK/build-tools/35.0.0"
JAR="$SDK/platforms/android-35/android.jar"
B="$PWD/build-cli"
mkdir -p "$B/classes" "$B/dex"
"$BT/aapt2" compile --dir app/src/main/res -o "$B/resources.zip"
sed 's/<manifest /<manifest package="run.freefall.mobile" /' app/src/main/AndroidManifest.xml > "$B/AndroidManifest.xml"
"$BT/aapt2" link -o "$B/base.apk" -I "$JAR" --manifest "$B/AndroidManifest.xml" --min-sdk-version 26 --target-sdk-version 35 "$B/resources.zip"
javac -source 8 -target 8 -bootclasspath "$JAR:$BT/core-lambda-stubs.jar" -d "$B/classes" app/src/main/java/run/freefall/mobile/MainActivity.java
"$BT/d8" --lib "$JAR" --min-api 26 --output "$B/dex" "$B"/classes/run/freefall/mobile/*.class
(cd "$B/dex" && zip -q "$B/base.apk" classes.dex)
"$BT/zipalign" -f 4 "$B/base.apk" "$B/aligned.apk"
if [[ ! -f "$B/debug.keystore" ]]; then
  keytool -genkeypair -keystore "$B/debug.keystore" -storepass android -keypass android -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Freefall,C=US" >/dev/null 2>&1
fi
"$BT/apksigner" sign --ks "$B/debug.keystore" --ks-key-alias androiddebugkey --ks-pass pass:android --key-pass pass:android --out "$B/Freefall-Voice.apk" "$B/aligned.apk"
"$BT/apksigner" verify --verbose "$B/Freefall-Voice.apk"
