#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
sdk="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
if [[ -z "$sdk" ]]; then echo 'Set ANDROID_SDK_ROOT to your Android SDK directory.' >&2; exit 1; fi
build="$sdk/build-tools/${BUILD_TOOLS_VERSION:-36.0.0}"
platform="$sdk/platforms/android-${ANDROID_API:-31}/android.jar"
if [[ ! -f "$platform" || ! -x "$build/aapt2" ]]; then echo 'Install Android SDK Platform 31 and Build-Tools 36.0.0, or set ANDROID_API / BUILD_TOOLS_VERSION.' >&2; exit 1; fi
jdk="${JAVA_HOME:+$JAVA_HOME/bin/}"
for tool in java javac keytool; do command -v "${jdk}${tool}" >/dev/null || { echo 'A JDK is required.' >&2; exit 1; }; done
rm -rf out
mkdir -p out/classes out/dex
"$build/aapt2" compile --dir res -o out/resources.zip
"$build/aapt2" link -I "$platform" --manifest AndroidManifest.xml -o out/unsigned.apk out/resources.zip
"${jdk}javac" --release 8 -Xlint:-options -classpath "$platform" -d out/classes src/dev/misang/duocapture/*.java
"${jdk}java" -cp "$build/lib/d8.jar" com.android.tools.r8.D8 --lib "$platform" --min-api 30 --output out/dex out/classes/dev/misang/duocapture/*.class
(cd out/dex && zip -q -j ../unsigned.apk classes.dex)
"$build/zipalign" -f 4 out/unsigned.apk out/aligned.apk
if [[ -n "${KEYSTORE_PATH:-}" ]]; then
 : "${KEYSTORE_PASSWORD:?Set KEYSTORE_PASSWORD for release signing}"
 signing="$KEYSTORE_PATH"
 alias_name="${KEY_ALIAS:-duo}"
 pass_option='env:KEYSTORE_PASSWORD'
 key_pass_option="env:${KEY_PASSWORD:+KEY_PASSWORD}"
 [[ -n "${KEY_PASSWORD:-}" ]] || key_pass_option='env:KEYSTORE_PASSWORD'
else
 mkdir -p .local
 signing='.local/debug.jks'
 alias_name='androiddebugkey'
 pass_option='pass:android'
 key_pass_option='pass:android'
 if [[ ! -f "$signing" ]]; then "${jdk}keytool" -genkeypair -keystore "$signing" -storepass android -keypass android -alias "$alias_name" -keyalg RSA -keysize 2048 -validity 3650 -dname CN=AndroidDebug; fi
fi
"${jdk}java" -jar "$build/lib/apksigner.jar" sign --ks "$signing" --ks-key-alias "$alias_name" --ks-pass "$pass_option" --key-pass "$key_pass_option" --out out/DuoCapture-1.0.apk out/aligned.apk
"${jdk}java" -jar "$build/lib/apksigner.jar" verify out/DuoCapture-1.0.apk
printf 'Built: %s\n' "$PWD/out/DuoCapture-1.0.apk"
