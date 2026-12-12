#!/data/data/com.termux/files/usr/bin/bash
set -Eeuo pipefail

export PAGER=cat
export GIT_PAGER=cat
export GH_PAGER=cat

# ============================================================
# DRAWUI BUILD ENTRYPOINT
# Anchor: DrawUI Architecture 0.2.3
# Android Build Guide: 1.4.2
# Toolchain source: ~/android-build
# ============================================================

readonly APP_ID="com.bosz.drawui.next"

readonly MIN_SDK="37"
readonly TARGET_SDK="37"
readonly COMPILE_SDK="37"
readonly COMPILE_MINOR_API="2"

readonly AGP_VERSION="9.5.3"
readonly GRADLE_VERSION="9.9.3"
readonly KOTLIN_VERSION="2.5.0"
readonly KSP_VERSION="2.3.15"

readonly BUILD_TOOLS_VERSION="37.0.0"
readonly NDK_VERSION="28.2.13676358"
readonly PROFILE_NAME="max-latest"

readonly COMPOSE_BOM="2026.12.00"
readonly NAVIGATION3_VERSION="1.2.2"
readonly LIFECYCLE_VERSION="2.11.1"
readonly ROOM3_VERSION="3.0.3"
readonly DATASTORE_VERSION="1.3.0"
readonly WORKMANAGER_VERSION="2.12.0"
readonly OPENCV_VERSION="5.1.0"
readonly MLKIT_OCR_VERSION="16.0.1"
readonly MLKIT_GENAI_VERSION="1.0.0"
readonly COROUTINES_VERSION="1.11.0"

readonly TERMUX_PREFIX="${PREFIX:-/data/data/com.termux/files/usr}"
readonly ANDROID_BUILD_ROOT="${ANDROID_BUILD_ROOT:-$HOME/android-build}"
readonly SDK_ROOT="${ANDROID_SDK_ROOT:-$HOME/android-sdk}"
readonly JAVA_ROOT="${JAVA_HOME:-$TERMUX_PREFIX/lib/jvm/java-21-openjdk}"

readonly AB_BIN="$ANDROID_BUILD_ROOT/bin"
readonly AB_DOCTOR="$AB_BIN/ab-doctor.sh"
readonly AB_SDK_SYNC="$AB_BIN/ab-sdk-sync.sh"
readonly AB_PATCH="$AB_BIN/ab-patch-sdk.sh"
readonly AB_BUILD="$AB_BIN/ab-build.sh"
readonly AB_VERIFY_ELF="$AB_BIN/ab-verify-elf.sh"

readonly REPO_ROOT="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd -P)"
readonly PROJECT_DIR="${DRAWUI_PROJECT_DIR:-$REPO_ROOT/DrawUI}"

readonly RUN_ID="$(date -u +%Y%m%dT%H%M%S)"
readonly RUN_DIR="$HOME/None/tmp/drawui/BuildDrawUI/$RUN_ID"
readonly LOG_FILE="$RUN_DIR/build.log"

MODE="build"
STATION="SETUP"

mkdir -p "$RUN_DIR"
chmod 700 "$RUN_DIR"
exec > >(tee -a "$LOG_FILE") 2>&1

on_error() {
    local rc=$?
    printf '\n[FAIL] Station=%s ExitCode=%s\n' "$STATION" "$rc"
    printf 'Log: %s\n' "$LOG_FILE"
    exit "$rc"
}
trap on_error ERR

fail() {
    printf '\n[FAIL] Station=%s: %s\n' "$STATION" "$*" >&2
    printf 'Log: %s\n' "$LOG_FILE" >&2
    exit 1
}

case "${1:-}" in
    "") ;;
    "--check") MODE="check" ;;
    "--help")
        printf '%s\n' \
          "Usage: ./BuildDrawUI.sh [--check]" \
          "--check: kiểm tra môi trường, không build." \
          "Build mặc định: :app:assembleDebug."
        exit 0
        ;;
    *) fail "Tham số không hỗ trợ: $1" ;;
esac

printf '%s\n' '=== DRAWUI BUILD CONFIGURATION ==='
printf 'Project: %s\n' "$PROJECT_DIR"
printf 'Android Build: %s\n' "$ANDROID_BUILD_ROOT"
printf 'Android SDK: %s\n' "$SDK_ROOT"
printf 'Java: %s\n' "$JAVA_ROOT"
printf 'Profile: %s\n' "$PROFILE_NAME"
printf 'Application ID: %s\n' "$APP_ID"
printf 'SDK: compile=%s.%s min=%s target=%s\n' \
    "$COMPILE_SDK" "$COMPILE_MINOR_API" "$MIN_SDK" "$TARGET_SDK"
printf 'AGP=%s Gradle=%s Kotlin=%s KSP=%s\n' \
    "$AGP_VERSION" "$GRADLE_VERSION" "$KOTLIN_VERSION" "$KSP_VERSION"
printf 'Build Tools=%s NDK=%s\n' "$BUILD_TOOLS_VERSION" "$NDK_VERSION"
printf 'Room3=%s Compose BOM=%s Navigation3=%s\n' \
    "$ROOM3_VERSION" "$COMPOSE_BOM" "$NAVIGATION3_VERSION"

STATION="SETUP"

[[ -d "$PROJECT_DIR" ]] \
    || fail "Chưa có thư mục DrawUI. Mặc định cần $REPO_ROOT/DrawUI. Có thể đặt DRAWUI_PROJECT_DIR để trỏ sang source khác."

[[ -f "$PROJECT_DIR/settings.gradle.kts" || -f "$PROJECT_DIR/settings.gradle" ]] \
    || fail "Không tìm thấy Gradle settings trong project."

[[ -f "$PROJECT_DIR/app/build.gradle.kts" || -f "$PROJECT_DIR/app/build.gradle" ]] \
    || fail "Không tìm thấy module app."

[[ -d "$ANDROID_BUILD_ROOT" ]] \
    || fail "Không tìm thấy android-build tại $ANDROID_BUILD_ROOT."

[[ -d "$SDK_ROOT" ]] \
    || fail "Không tìm thấy Android SDK tại $SDK_ROOT."

[[ -x "$JAVA_ROOT/bin/java" ]] \
    || fail "Không tìm thấy JDK 21 tại $JAVA_ROOT."

[[ -f "$ANDROID_BUILD_ROOT/profiles/$PROFILE_NAME.env" ]] \
    || fail "Không tìm thấy profile $PROFILE_NAME.env."

for tool in "$AB_DOCTOR" "$AB_SDK_SYNC" "$AB_PATCH" "$AB_BUILD" "$AB_VERIFY_ELF"; do
    [[ -x "$tool" ]] || fail "Thiếu công cụ Android Build: $tool"
done

export JAVA_HOME="$JAVA_ROOT"
export ANDROID_HOME="$SDK_ROOT"
export ANDROID_SDK_ROOT="$SDK_ROOT"
export ANDROID_NDK_HOME="$SDK_ROOT/ndk/$NDK_VERSION"
export AB_ANDROID_API="$MIN_SDK"
export PATH="$JAVA_HOME/bin:$AB_BIN:$PATH"

STATION="SETUP-SDK"

MISSING_PACKAGES=()

[[ -d "$SDK_ROOT/platforms/android-37.2" ]] \
    || MISSING_PACKAGES+=("platforms;android-37.2")

[[ -d "$SDK_ROOT/build-tools/$BUILD_TOOLS_VERSION" ]] \
    || MISSING_PACKAGES+=("build-tools;$BUILD_TOOLS_VERSION")

[[ -d "$SDK_ROOT/ndk/$NDK_VERSION" ]] \
    || MISSING_PACKAGES+=("ndk;$NDK_VERSION")

if ((${#MISSING_PACKAGES[@]} > 0)); then
    printf '%s\n' 'Thiếu SDK package; tải đúng phiên bản còn thiếu:'
    printf '  %s\n' "${MISSING_PACKAGES[@]}"
    "$AB_SDK_SYNC" --install "${MISSING_PACKAGES[@]}"
fi

[[ -d "$SDK_ROOT/platforms/android-37.2" ]] \
    || fail "SDK API 37.2 vẫn chưa có sau khi đồng bộ."
[[ -d "$SDK_ROOT/build-tools/$BUILD_TOOLS_VERSION" ]] \
    || fail "Build Tools $BUILD_TOOLS_VERSION chưa có."
[[ -d "$SDK_ROOT/ndk/$NDK_VERSION" ]] \
    || fail "NDK $NDK_VERSION chưa có."

STATION="SETUP-HYBRID-SDK"
"$AB_PATCH" --sdk "$SDK_ROOT" --build-tools "$BUILD_TOOLS_VERSION"

STATION="GUARD-TOOLCHAIN"
"$AB_DOCTOR" "$PROFILE_NAME"

STATION="VERIFY-BUILD-ENGINE"
"$AB_BUILD" --check

if [[ "$MODE" == "check" ]]; then
    printf '\nCHECK_ONLY=PASS\n'
    printf 'LOG=%s\n' "$LOG_FILE"
    exit 0
fi

STATION="EXECUTE-GRADLE-BUILD"

"$AB_BUILD" \
    --project "$PROJECT_DIR" \
    --profile "$PROFILE_NAME" \
    --verify \
    -- \
    :app:assembleDebug \
    --no-daemon \
    --console=plain

STATION="VERIFY-APK"

APK_DIR="$PROJECT_DIR/app/build/outputs/apk/debug"
[[ -d "$APK_DIR" ]] || fail "Không thấy thư mục APK debug."

mapfile -t APK_LIST < <(find "$APK_DIR" -maxdepth 2 -type f -name '*.apk' | sort)
((${#APK_LIST[@]} > 0)) || fail "Không tìm thấy APK sau build."

APK="${APK_LIST[0]}"

AAPT="$SDK_ROOT/build-tools/$BUILD_TOOLS_VERSION/aapt"
ZIPALIGN="$SDK_ROOT/build-tools/$BUILD_TOOLS_VERSION/zipalign"
APKSIGNER="$SDK_ROOT/build-tools/$BUILD_TOOLS_VERSION/apksigner"

[[ -x "$AAPT" ]] || fail "Thiếu aapt."
[[ -x "$ZIPALIGN" ]] || fail "Thiếu zipalign."
[[ -x "$APKSIGNER" ]] || fail "Thiếu apksigner."

BADGING="$("$AAPT" dump badging "$APK")"

grep -Fq "package: name='$APP_ID'" <<< "$BADGING" \
    || fail "Application ID trong APK không khớp Anchor."

grep -Eq "sdkVersion:'$MIN_SDK'" <<< "$BADGING" \
    || fail "minSdk trong APK không khớp Anchor."

grep -Eq "targetSdkVersion:'$TARGET_SDK'" <<< "$BADGING" \
    || fail "targetSdk trong APK không khớp Anchor."

"$APKSIGNER" verify --verbose --print-certs "$APK"
"$ZIPALIGN" -c -P 16 4 "$APK"

STATION="VERIFY-NATIVE-ELF"

if ! command -v unzip >/dev/null 2>&1; then
    if unzip -Z1 "$APK" 2>/dev/null | grep -Eq '^lib/arm64-v8a/.*\.so$'; then
        fail "APK có native library nhưng thiếu unzip để hậu kiểm."
    fi
else
    if unzip -Z1 "$APK" | grep -Eq '^lib/arm64-v8a/.*\.so$'; then
        NATIVE_DIR="$RUN_DIR/native"
        mkdir -p "$NATIVE_DIR"
        unzip -oq "$APK" 'lib/arm64-v8a/*.so' -d "$NATIVE_DIR"
        "$AB_VERIFY_ELF" "$NATIVE_DIR/lib/arm64-v8a"
    else
        printf '%s\n' 'NATIVE_LIBS=NONE'
    fi
fi

STATION="REPORT"

printf '\nBUILD_RESULT=PASS\n'
printf 'APK=%s\n' "$APK"
printf 'PACKAGE=%s\n' "$APP_ID"
printf 'MIN_SDK=%s TARGET_SDK=%s\n' "$MIN_SDK" "$TARGET_SDK"
printf 'SHA256='
sha256sum "$APK"
printf 'LOG=%s\n' "$LOG_FILE"
printf '%s\n' 'INSTALL=NOT_RUN'
