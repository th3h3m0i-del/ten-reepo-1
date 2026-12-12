#!/data/data/com.termux/files/usr/bin/bash
set -Eeuo pipefail

PROJ_DIR="${DRAWUI_PROJ_DIR:-/data/data/com.termux/files/home/DrawUI}"
AB_BUILD="${DRAWUI_AB_BUILD:-/data/data/com.termux/files/home/android-build/bin/ab-build.sh}"
VERIFY_ELF="${DRAWUI_VERIFY_ELF:-/data/data/com.termux/files/home/android-build/bin/ab-verify-elf.sh}"
AB_SDK_ROOT="${DRAWUI_SDK_ROOT:-/data/data/com.termux/files/home/android-sdk}"
PROFILE="${DRAWUI_AB_PROFILE:-max-latest}"
PKG="com.bosz.drawui"
MAIN_ACT=".ui.MainActivity"

usage() {
  cat <<'USAGE'
DrawUI Build Wrapper (trỏ hệ build ~/android-build/bin/ab-build.sh)

Cách dùng:
  build.sh --check
  build.sh [debug|release|bundle|all] [--install] [-- <extra-gradle-args...>]

Chế độ:
  debug    (mặc định) :app:assembleDebug + hậu kiểm APK (zipalign -P 16, package/minSdk/targetSdk, ELF .so)
  release  :app:assembleRelease (đọc keystore PKCS12 qua AB_KEYSTORE_*) + hậu kiểm đầy đủ
  bundle   :app:bundleRelease + hậu kiểm AAB (unzip + cấu trúc + jarsigner)
  all      :app:assembleRelease + :app:bundleRelease + hậu kiểm APK & AAB

Tùy chọn:
  --check     Kiểm tra sức khỏe toolchain android-build & trạng thái sạch local.properties
  --install   Cài APK qua ADB động (CHỈ lấy IP động khớp cứng cổng :5555), mở app và kiểm 0 crash
USAGE
}

die() { printf 'FAIL: %s\n' "$*" >&2; exit 1; }

MODE="debug"
CHECK_ONLY=0
DO_INSTALL=0
EXTRA_ARGS=()

while [ "$#" -gt 0 ]; do
  case "$1" in
    --help|-h) usage; exit 0 ;;
    --check) CHECK_ONLY=1; shift ;;
    --install) DO_INSTALL=1; shift ;;
    debug|release|bundle|all) MODE="$1"; shift ;;
    --)
      shift
      while [ "$#" -gt 0 ]; do EXTRA_ARGS+=("$1"); shift; done
      ;;
    *)
      EXTRA_ARGS+=("$1"); shift ;;
  esac
done

[ -d "$PROJ_DIR" ] || die "Không thấy thư mục dự án: $PROJ_DIR"
[ -x "$AB_BUILD" ] || die "Không thấy ab-build.sh: $AB_BUILD"
[ ! -f "$PROJ_DIR/local.properties" ] || die "Phát hiện $PROJ_DIR/local.properties (có thể đè SDK của android-build); hãy bỏ tệp này trước khi build."

resolve_bt_dir() {
  local bt_dir
  if [ -d "$AB_SDK_ROOT/build-tools" ]; then
    bt_dir="$(find "$AB_SDK_ROOT/build-tools" -mindepth 1 -maxdepth 1 -type d | sort -V | tail -n1)"
    if [ -n "${bt_dir:-}" ] && [ -x "${bt_dir}/zipalign" ] && [ -x "${bt_dir}/aapt" ]; then
      printf '%s\n' "$bt_dir"
      return 0
    fi
  fi
  die "Không tìm thấy build-tools ARM64 trong $AB_SDK_ROOT/build-tools"
}

resolve_adb_5555() {
  local dev
  dev="$(timeout 10 adb devices 2>/dev/null | awk 'NR>1 && $2=="device" && $1 ~ /:5555$/ {print $1; exit}' || true)"
  if [ -z "$dev" ] && [ -f "$HOME/.bashrc" ]; then
    (
      set +Eeuo pipefail
      source "$HOME/.bashrc" </dev/null >/dev/null 2>&1 || true
      if declare -F adbb >/dev/null 2>&1; then
        adbb >/dev/null 2>&1 || true
      fi
    ) || true
    dev="$(timeout 10 adb devices 2>/dev/null | awk 'NR>1 && $2=="device" && $1 ~ /:5555$/ {print $1; exit}' || true)"
  fi
  [ -n "$dev" ] || die "Không thấy thiết bị ADB nào đang kết nối ở cổng :5555 (luật cứng: chỉ lấy IP động cổng :5555). Chạy 'adbb -k' rồi thử lại."
  printf '%s\n' "$dev"
}

BT_DIR="$(resolve_bt_dir)"

if [ "$CHECK_ONLY" -eq 1 ]; then
  "$AB_BUILD" --check --profile "$PROFILE"
  printf 'DRAWUI_PROJ=%s\n' "$(realpath "$PROJ_DIR")"
  printf 'DRAWUI_BUILD_TOOLS=%s\n' "$BT_DIR"
  printf 'DRAWUI_CHECK=PASS\n'
  exit 0
fi

case "$MODE" in
  debug)   TASKS=(":app:assembleDebug") ;;
  release) TASKS=(":app:assembleRelease") ;;
  bundle)  TASKS=(":app:bundleRelease") ;;
  all)     TASKS=(":app:assembleRelease" ":app:bundleRelease") ;;
esac

"$AB_BUILD" --project "$PROJ_DIR" --profile "$PROFILE" --verify -- "${TASKS[@]}" --no-daemon --console=plain ${EXTRA_ARGS[@]+"${EXTRA_ARGS[@]}"}

APK_TO_CHECK=()
case "$MODE" in
  debug)
    APK_TO_CHECK=("$PROJ_DIR/app/build/outputs/apk/debug/app-debug.apk")
    ;;
  release|all)
    if [ -f "$PROJ_DIR/app/build/outputs/apk/release/app-release.apk" ]; then
      APK_TO_CHECK=("$PROJ_DIR/app/build/outputs/apk/release/app-release.apk")
    elif [ -f "$PROJ_DIR/app/build/outputs/apk/release/app-release-unsigned.apk" ]; then
      APK_TO_CHECK=("$PROJ_DIR/app/build/outputs/apk/release/app-release-unsigned.apk")
    fi
    ;;
esac

for apk in "${APK_TO_CHECK[@]}"; do
  [ -s "$apk" ] || die "Không thấy APK đầu ra: $apk"
  "${BT_DIR}/zipalign" -c -P 16 -v 4 "$apk" >/dev/null 2>&1 || die "ZIPALIGN_16KB=FAIL: $apk"
  BADGING="$("${BT_DIR}/aapt" dump badging "$apk" 2>&1)"
  printf '%s\n' "$BADGING" | grep -Fq "package: name='${PKG}'" || die "PACKAGE_CHECK=FAIL (không phải $PKG)"
  printf '%s\n' "$BADGING" | grep -Fq "sdkVersion:'29'" || die "MINSDK_CHECK=FAIL (không phải 29)"
  printf '%s\n' "$BADGING" | grep -Fq "targetSdkVersion:'37'" || die "TARGETSDK_CHECK=FAIL (không phải 37)"
  printf 'DRAWUI_16KB_META_CHECK=PASS (zipalign -P 16, pkg=%s, minSdk=29, targetSdk=37) APK=%s\n' "$PKG" "$apk"
done

if [ "$DO_INSTALL" -eq 1 ]; then
  [ "${#APK_TO_CHECK[@]}" -ge 1 ] || die "Chế độ $MODE không có APK để cài (--install chỉ áp dụng cho debug/release/all)"
  TARGET_APK="${APK_TO_CHECK[0]}"
  DEV="$(resolve_adb_5555)"
  BADGING="$("${BT_DIR}/aapt" dump badging "$TARGET_APK" 2>&1)"
  APK_VER="$(printf '%s\n' "$BADGING" | sed -n "s/^package: name='[^']*' versionCode='[0-9]*' versionName='\([^']*\)'.*/\1/p")"
  printf 'DRAWUI_INSTALL_DEVICE=%s APK=%s\n' "$DEV" "$TARGET_APK"
  timeout 45 adb -s "$DEV" install -r "$TARGET_APK" | tr -d '\r' | grep -q '^Success$' || die "adb install thất bại"
  timeout 15 adb -s "$DEV" shell am force-stop "$PKG" >/dev/null 2>&1 || true
  sleep 1
  START_OUT="$(timeout 20 adb -s "$DEV" shell am start -W -n "${PKG}/${MAIN_ACT}" 2>&1 | tr -d '\r')"
  printf '%s\n' "$START_OUT" | grep -q 'Status: ok' || { printf '%s\n' "$START_OUT" >&2; die "am start thất bại"; }
  COLD_MS="$(printf '%s\n' "$START_OUT" | awk '/TotalTime:/ {print $2; exit}')"
  sleep 2
  PID="$(timeout 15 adb -s "$DEV" shell pidof "$PKG" 2>/dev/null | tr -d '\r' || true)"
  INST_VER="$(timeout 15 adb -s "$DEV" shell dumpsys package "$PKG" 2>/dev/null | tr -d '\r' | grep -m1 'versionName=' || true)"
  CRASH="$(timeout 15 adb -s "$DEV" shell logcat -d -b crash -t 100 2>/dev/null | grep -i "$PKG" || true)"
  [ -n "$PID" ] || die "App không giữ được PID sống sau khi mở"
  [ -z "$APK_VER" ] || printf '%s\n' "$INST_VER" | grep -q "versionName=$APK_VER" || die "Lệch versionName sau khi cài ($INST_VER vs $APK_VER)"
  if [ -n "$CRASH" ]; then
    printf '%s\n' "$CRASH" >&2
    die "Phát hiện crash trong logcat"
  fi
  printf 'DRAWUI_RUNTIME_CHECK=PASS device=%s pid=%s cold_ms=%s %s\n' "$DEV" "$PID" "${COLD_MS:-N/A}" "$INST_VER"
fi

printf 'DRAWUI_BUILD=PASS mode=%s\n' "$MODE"
