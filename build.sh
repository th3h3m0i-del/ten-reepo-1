#!/data/data/com.termux/files/usr/bin/bash
set -u

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd -P)" || exit 2
PROJECT_ROOT="$SCRIPT_DIR"
REF_TOOLCHAIN="$HOME/None/active/multi-action/artifacts/toolchain"
GRADLE="$REF_TOOLCHAIN/gradle-8.11.1/bin/gradle"
SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$REF_TOOLCHAIN/android-sdk}}"
BUILD_TOOLS="$SDK/build-tools/35.0.0"
PREFIX="${PREFIX:-/data/data/com.termux/files/usr}"
JAVA_HOME="${JAVA_HOME:-$PREFIX/lib/jvm/java-21-openjdk}"

error() { printf 'ERROR: %s\n' "$1" >&2; exit 2; }
check_file() { [ -f "$1" ] && [ -r "$1" ] || error "Thiếu file: $1"; }
check_exec() { [ -x "$1" ] || error "Không chạy được: $1"; }

[ -x "$JAVA_HOME/bin/java" ] || error "Thiếu Java"
export JAVA_HOME
export PATH="$JAVA_HOME/bin:$PREFIX/bin:$PATH"

check_exec "$GRADLE"
check_file "$SDK/platforms/android-36/android.jar"
check_file "$BUILD_TOOLS/source.properties"
check_exec "$BUILD_TOOLS/aapt"
check_exec "$BUILD_TOOLS/zipalign"
check_exec "$BUILD_TOOLS/apksigner"

export ANDROID_HOME="$SDK"
export ANDROID_SDK_ROOT="$SDK"

if [ "${1:-}" = "--check" ]; then
  echo "TOOLCHAIN_CHECK=PASS"
  exit 0
fi

"$GRADLE" -p "$PROJECT_ROOT" "-Pandroid.aapt2FromMavenOverride=$BUILD_TOOLS/aapt2" "${@:-:app:assembleDebug}"
RC=$?
[ $RC -ne 0 ] && { echo "GRADLE_BUILD=FAIL"; exit $RC; }
echo "GRADLE_BUILD=PASS"

APK="$PROJECT_ROOT/app/build/outputs/apk/debug/app-debug.apk"
[ -f "$APK" ] || error "APK không tồn tại"
"$BUILD_TOOLS/zipalign" -c -P 16 -v 4 "$APK" >/dev/null || error "ZIPALIGN=FAIL"
"$BUILD_TOOLS/apksigner" verify "$APK" >/dev/null || error "APKSIGNER=FAIL"
"$BUILD_TOOLS/aapt" dump badging "$APK" | grep -Fq "package: name='com.bosz.drawui'" || error "PACKAGE=FAIL"
"$BUILD_TOOLS/aapt" dump badging "$APK" | grep -Fq "sdkVersion:'29'" || error "MINSDK=FAIL"
"$BUILD_TOOLS/aapt" dump badging "$APK" | grep -Fq "targetSdkVersion:'36'" || error "TARGETSDK=FAIL"
echo "APK_VERIFY=PASS"
sha256sum "$APK"


# --- Install + Verify (device dong, cong 5555) ---
DEV=$(adb devices | awk 'NR>1 && $2=="device" {print $1}' | grep ':5555' | head -n1)
if [ -n "$DEV" ]; then
  echo "Installing to $DEV..."
  adb -s "$DEV" install -r app/build/outputs/apk/debug/app-debug.apk
  echo "INSTALL=PASS"
else
  echo "NO DEVICE ON PORT 5555"
fi
