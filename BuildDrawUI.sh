#!/data/data/com.termux/files/usr/bin/bash
set -Eeuo pipefail

export PAGER=cat
export GIT_PAGER=cat
export GH_PAGER=cat

# DrawUI build/provision entrypoint — Anchor 0.2.3 / Android Build Guide 1.4.2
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
readonly SDK_ROOT="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/android-sdk}}"
readonly JAVA_ROOT="${JAVA_HOME:-$TERMUX_PREFIX/lib/jvm/java-21-openjdk}"
readonly AB_BIN="$ANDROID_BUILD_ROOT/bin"
readonly AB_DOCTOR="$AB_BIN/ab-doctor.sh"
readonly AB_SDK_SYNC="$AB_BIN/ab-sdk-sync.sh"
readonly AB_PATCH="$AB_BIN/ab-patch-sdk.sh"
readonly AB_BUILD="$AB_BIN/ab-build.sh"
readonly AB_VERIFY_ELF="$AB_BIN/ab-verify-elf.sh"
readonly REPO_ROOT="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd -P)"
readonly PROJECT_DIR="${DRAWUI_PROJECT_DIR:-$REPO_ROOT/DrawUI}"
readonly RUN_ID="$(date -u +%Y%m%dT%H%M%S)-$$"
readonly RUN_DIR="$HOME/None/tmp/drawui/BuildDrawUI/$RUN_ID"
readonly LOG_FILE="$RUN_DIR/build.log"

MODE="debug"
case "${1:-}" in
    "") ;;
    "--help"|"-h")
        cat <<'USAGE'
Usage: ./BuildDrawUI.sh [--check|--prepare|--debug|--install-test|--release|--bundle]
  --check       Kiểm tra hiện trạng, không tải/cài/vá SDK.
  --prepare     Tải package SDK còn thiếu, vá Hybrid ARM64, chạy Doctor và Build Engine check.
  --debug       Build Debug APK + hậu kiểm (mặc định).
  --install-test Cài và chạy APK khi có đúng một ADB device :5555.
  --release     Build Release APK; cần AB_KEYSTORE_* hợp lệ.
  --bundle      Build Release AAB; cần AB_KEYSTORE_* hợp lệ.
Không tự cài APK ngoài chế độ --install-test. Không tự commit/push.
USAGE
        exit 0
        ;;
    "--check"|"check") MODE="check" ;;
    "--prepare"|"prepare") MODE="prepare" ;;
    "--debug"|"debug") MODE="debug" ;;
    "--install-test"|"install-test") MODE="install-test" ;;
    "--release"|"release") MODE="release" ;;
    "--bundle"|"bundle") MODE="bundle" ;;
    *) printf 'Tham số không hỗ trợ: %s\n' "$1" >&2; exit 2 ;;
esac
[[ "$#" -le 1 ]] || { printf '%s\n' 'Chỉ nhận một chế độ mỗi lần chạy.' >&2; exit 2; }

command -v tee >/dev/null 2>&1 || { printf '%s\n' 'Thiếu tee; không thể tạo log.' >&2; exit 1; }
mkdir -p "$RUN_DIR"
chmod 700 "$RUN_DIR"
: > "$LOG_FILE"
chmod 600 "$LOG_FILE"
exec > >(tee -a "$LOG_FILE") 2>&1

STATION="SETUP"
on_error() {
    local rc=$?
    printf '\n[FAIL] Station=%s ExitCode=%s\n' "$STATION" "$rc"
    printf 'LOG=%s\n' "$LOG_FILE"
    exit "$rc"
}
trap on_error ERR

fail() {
    printf '\n[FAIL] Station=%s: %s\n' "$STATION" "$*" >&2
    printf 'LOG=%s\n' "$LOG_FILE" >&2
    exit 1
}

printf '%s\n' '=== DRAWUI BUILD CONFIGURATION ==='
printf 'Mode=%s\nProject=%s\nAndroidBuild=%s\nSDK=%s\nJava=%s\nProfile=%s\n' \
    "$MODE" "$PROJECT_DIR" "$ANDROID_BUILD_ROOT" "$SDK_ROOT" "$JAVA_ROOT" "$PROFILE_NAME"
printf 'ApplicationId=%s\nSDK=compile:%s.%s min:%s target:%s\n' \
    "$APP_ID" "$COMPILE_SDK" "$COMPILE_MINOR_API" "$MIN_SDK" "$TARGET_SDK"
printf 'AGP=%s Gradle=%s Kotlin=%s KSP=%s\n' \
    "$AGP_VERSION" "$GRADLE_VERSION" "$KOTLIN_VERSION" "$KSP_VERSION"
printf 'BuildTools=%s NDK=%s Room3=%s ComposeBOM=%s Navigation3=%s\n' \
    "$BUILD_TOOLS_VERSION" "$NDK_VERSION" "$ROOM3_VERSION" "$COMPOSE_BOM" "$NAVIGATION3_VERSION"

STATION="SETUP-TOOLCHAIN"
[[ -d "$ANDROID_BUILD_ROOT" ]] || fail "Không tìm thấy Android Build tại $ANDROID_BUILD_ROOT."
[[ -d "$SDK_ROOT" ]] || fail "Không tìm thấy SDK root tại $SDK_ROOT; không thể dùng ab-sdk-sync để bootstrap từ con số 0."
[[ -x "$JAVA_ROOT/bin/java" ]] || fail "Không tìm thấy JDK tại $JAVA_ROOT/bin/java."
[[ -f "$ANDROID_BUILD_ROOT/profiles/$PROFILE_NAME.env" ]] || fail "Thiếu profile $PROFILE_NAME.env."
for tool in "$AB_DOCTOR" "$AB_SDK_SYNC" "$AB_PATCH" "$AB_BUILD" "$AB_VERIFY_ELF"; do
    [[ -x "$tool" ]] || fail "Thiếu hoặc không có quyền chạy: $tool"
done

export JAVA_HOME="$JAVA_ROOT"
export ANDROID_HOME="$SDK_ROOT"
export ANDROID_SDK_ROOT="$SDK_ROOT"
export ANDROID_NDK_HOME="$SDK_ROOT/ndk/$NDK_VERSION"
export AB_ANDROID_API="$MIN_SDK"
export PATH="$JAVA_HOME/bin:$AB_BIN:$PATH"

missing_sdk_packages() {
    MISSING_PACKAGES=()
    [[ -d "$SDK_ROOT/cmdline-tools/latest" ]] || MISSING_PACKAGES+=("cmdline-tools;latest")
    [[ -d "$SDK_ROOT/platform-tools" ]] || MISSING_PACKAGES+=("platform-tools")
    [[ -d "$SDK_ROOT/platforms/android-37.2" ]] || MISSING_PACKAGES+=("platforms;android-37.2")
    [[ -d "$SDK_ROOT/build-tools/$BUILD_TOOLS_VERSION" ]] || MISSING_PACKAGES+=("build-tools;$BUILD_TOOLS_VERSION")
    [[ -d "$SDK_ROOT/ndk/$NDK_VERSION" ]] || MISSING_PACKAGES+=("ndk;$NDK_VERSION")
}

verify_sdk_packages() {
    [[ -d "$SDK_ROOT/cmdline-tools/latest" ]] || fail 'Thiếu cmdline-tools/latest.'
    [[ -d "$SDK_ROOT/platform-tools" ]] || fail 'Thiếu platform-tools.'
    [[ -d "$SDK_ROOT/platforms/android-37.2" ]] || fail 'Thiếu Android Platform API 37.2.'
    [[ -d "$SDK_ROOT/build-tools/$BUILD_TOOLS_VERSION" ]] || fail "Thiếu Build Tools $BUILD_TOOLS_VERSION."
    [[ -d "$SDK_ROOT/ndk/$NDK_VERSION" ]] || fail "Thiếu NDK $NDK_VERSION."
}

run_doctor() {
    local output
    STATION="GUARD-TOOLCHAIN"
    if ! output="$("$AB_DOCTOR" "$PROFILE_NAME" 2>&1)"; then
        printf '%s\n' "$output"
        fail 'ab-doctor.sh thất bại.'
    fi
    printf '%s\n' "$output"
    grep -Fqx 'DOCTOR_STATUS=PASS' <<< "$output" || fail 'Doctor không phát DOCTOR_STATUS=PASS.'
}

run_build_engine_check() {
    STATION="VERIFY-BUILD-ENGINE"
    "$AB_BUILD" --check
}

case "$MODE" in
    check|prepare)
        STATION="VERIFY-SDK-CATALOG"
        missing_sdk_packages
        if [[ "$MODE" == "check" ]]; then
            if ((${#MISSING_PACKAGES[@]} > 0)); then
                printf '%s\n' 'MISSING_SDK_PACKAGES:'
                printf '  %s\n' "${MISSING_PACKAGES[@]}"
                fail 'Chế độ --check không tự tải package; chạy --prepare sau khi đã duyệt.'
            fi
        else
            if ((${#MISSING_PACKAGES[@]} > 0)); then
                printf '%s\n' 'SDK_PACKAGES_TO_INSTALL:'
                printf '  %s\n' "${MISSING_PACKAGES[@]}"
                STATION="EXECUTE-SDK-INSTALL"
                # Android Build Guide: --install tự gọi ab-patch-sdk.sh sau khi tải.
                "$AB_SDK_SYNC" --install "${MISSING_PACKAGES[@]}"
            else
                printf '%s\n' 'SDK_PACKAGES_ALREADY_PRESENT=YES'
                STATION="EXECUTE-HYBRID-SDK-PATCH"
                "$AB_PATCH" --sdk "$SDK_ROOT" --build-tools "$BUILD_TOOLS_VERSION"
            fi
        fi

        STATION="VERIFY-SDK-PACKAGES"
        verify_sdk_packages
        run_doctor
        run_build_engine_check
        printf '\n%s=PASS\n' "${MODE^^}_RESULT"
        printf 'SDK_ROOT=%s\n' "$SDK_ROOT"
        printf 'BUILD_TOOLS=%s\nNDK=%s\n' "$BUILD_TOOLS_VERSION" "$NDK_VERSION"
        printf 'LOG=%s\n' "$LOG_FILE"
        exit 0
        ;;
esac

STATION="GUARD-PROJECT"
[[ -d "$PROJECT_DIR" ]] || fail "Chưa có source mới tại $PROJECT_DIR."
[[ -f "$PROJECT_DIR/settings.gradle.kts" || -f "$PROJECT_DIR/settings.gradle" ]] || fail 'Thiếu Gradle settings.'
[[ -f "$PROJECT_DIR/app/build.gradle.kts" || -f "$PROJECT_DIR/app/build.gradle" ]] || fail 'Thiếu module app.'
[[ ! -f "$PROJECT_DIR/local.properties" ]] || fail 'Đã tồn tại local.properties; không tự xóa hoặc chỉnh sửa.'
verify_sdk_packages
run_doctor

case "$MODE" in
    debug|install-test) TASKS=(":app:assembleDebug") ;;
    release) TASKS=(":app:assembleRelease") ;;
    bundle) TASKS=(":app:bundleRelease") ;;
esac

if [[ "$MODE" == "release" || "$MODE" == "bundle" ]]; then
    [[ -n "${AB_KEYSTORE_PATH:-}" && -f "$AB_KEYSTORE_PATH" ]] || fail 'Thiếu AB_KEYSTORE_PATH hoặc không thấy tệp keystore.'
    [[ -n "${AB_KEYSTORE_PASS:-}" && -n "${AB_KEY_ALIAS:-}" && -n "${AB_KEY_PASS:-}" ]] || fail 'Thiếu biến AB_KEYSTORE_* bắt buộc.'
fi

STATION="EXECUTE-GRADLE-BUILD"
"$AB_BUILD" --project "$PROJECT_DIR" --verify -- "${TASKS[@]}" --no-daemon --console=plain

if [[ "$MODE" == "bundle" ]]; then
    STATION="VERIFY-AAB"
    AAB_DIR="$PROJECT_DIR/app/build/outputs/bundle/release"
    mapfile -t AAB_LIST < <(find "$AAB_DIR" -maxdepth 2 -type f -name '*.aab' -print 2>/dev/null | sort)
    ((${#AAB_LIST[@]} == 1)) || fail "Cần đúng một AAB trong $AAB_DIR; tìm thấy ${#AAB_LIST[@]}."
    printf 'BUNDLE=%s\n' "${AAB_LIST[0]}"
    sha256sum "${AAB_LIST[0]}"
    printf 'BUILD_RESULT=PASS mode=%s\nLOG=%s\n' "$MODE" "$LOG_FILE"
    exit 0
fi

STATION="VERIFY-APK"
case "$MODE" in
    debug|install-test) APK_DIR="$PROJECT_DIR/app/build/outputs/apk/debug" ;;
    release) APK_DIR="$PROJECT_DIR/app/build/outputs/apk/release" ;;
esac
mapfile -t APK_LIST < <(find "$APK_DIR" -maxdepth 2 -type f -name '*.apk' -print 2>/dev/null | sort)
((${#APK_LIST[@]} == 1)) || fail "Cần đúng một APK trong $APK_DIR; tìm thấy ${#APK_LIST[@]}."
APK="${APK_LIST[0]}"
AAPT="$SDK_ROOT/build-tools/$BUILD_TOOLS_VERSION/aapt"
ZIPALIGN="$SDK_ROOT/build-tools/$BUILD_TOOLS_VERSION/zipalign"
APKSIGNER="$SDK_ROOT/build-tools/$BUILD_TOOLS_VERSION/apksigner"
[[ -x "$AAPT" ]] || fail 'Thiếu aapt.'
[[ -x "$ZIPALIGN" ]] || fail 'Thiếu zipalign.'
[[ -x "$APKSIGNER" ]] || fail 'Thiếu apksigner.'
BADGING="$("$AAPT" dump badging "$APK")"
grep -Fq "package: name='$APP_ID'" <<< "$BADGING" || fail 'PACKAGE_ID không khớp Anchor.'
grep -Fq "sdkVersion:'$MIN_SDK'" <<< "$BADGING" || fail 'minSdk không khớp Anchor.'
grep -Fq "targetSdkVersion:'$TARGET_SDK'" <<< "$BADGING" || fail 'targetSdk không khớp Anchor.'
"$ZIPALIGN" -c -P 16 4 "$APK"
"$APKSIGNER" verify --verbose --print-certs "$APK"

STATION="VERIFY-NATIVE-ELF"
command -v unzip >/dev/null 2>&1 || fail 'Thiếu unzip để kiểm tra native library trong APK.'
if unzip -Z1 "$APK" | grep -Eq '^lib/arm64-v8a/.*\.so$'; then
    NATIVE_DIR="$RUN_DIR/native"
    mkdir -p "$NATIVE_DIR"
    unzip -oq "$APK" 'lib/arm64-v8a/*.so' -d "$NATIVE_DIR"
    "$AB_VERIFY_ELF" "$NATIVE_DIR/lib/arm64-v8a"
else
    printf '%s\n' 'NATIVE_LIBS=NONE'
fi

printf 'APK=%s\n' "$APK"
printf 'PACKAGE=%s\nMIN_SDK=%s TARGET_SDK=%s\n' "$APP_ID" "$MIN_SDK" "$TARGET_SDK"
printf 'SHA256='
sha256sum "$APK"

if [[ "$MODE" == "install-test" ]]; then
    STATION="GUARD-ADB-DEVICE"
    mapfile -t DEVICES < <(adb devices | awk 'NR>1 && $2=="device" {print $1}')
    ((${#DEVICES[@]} == 1)) || fail "Cần đúng một ADB device trạng thái device; tìm thấy ${#DEVICES[@]}."
    DEVICE="${DEVICES[0]}"
    [[ "$DEVICE" =~ :5555$ ]] || fail "Thiết bị không ở endpoint :5555: $DEVICE"
    ACTIVITY="$(sed -n "s/^launchable-activity: name='\([^']*\)'.*/\1/p" <<< "$BADGING" | head -n1)"
    [[ -n "$ACTIVITY" ]] || fail 'Không xác định được launchable activity từ APK.'
    if [[ "$ACTIVITY" == .* ]]; then
        COMPONENT="$APP_ID/$ACTIVITY"
    elif [[ "$ACTIVITY" == "$APP_ID".* ]]; then
        COMPONENT="$APP_ID/$ACTIVITY"
    else
        COMPONENT="$APP_ID/$ACTIVITY"
    fi
    STATION="EXECUTE-INSTALL-TEST"
    timeout 60 adb -s "$DEVICE" install -r "$APK"
    START_OUTPUT="$(timeout 30 adb -s "$DEVICE" shell am start -W -n "$COMPONENT" 2>&1 | tr -d '\r')"
    printf '%s\n' "$START_OUTPUT"
    grep -Fq 'Status: ok' <<< "$START_OUTPUT" || fail 'Không mở được Activity.'
    STATION="VERIFY-RUNTIME"
    sleep 2
    PID="$(timeout 15 adb -s "$DEVICE" shell pidof "$APP_ID" 2>/dev/null | tr -d '\r' || true)"
    [[ -n "$PID" ]] || fail 'Ứng dụng không còn PID sau khi mở.'
    CRASH="$(timeout 15 adb -s "$DEVICE" logcat -d -b crash -t 150 2>/dev/null | grep -i "$APP_ID" || true)"
    [[ -z "$CRASH" ]] || { printf '%s\n' "$CRASH"; fail 'Phát hiện crash.'; }
    printf 'RUNTIME_RESULT=PASS DEVICE=%s PID=%s COMPONENT=%s\n' "$DEVICE" "$PID" "$COMPONENT"
fi

printf 'BUILD_RESULT=PASS mode=%s\nLOG=%s\n' "$MODE" "$LOG_FILE"
