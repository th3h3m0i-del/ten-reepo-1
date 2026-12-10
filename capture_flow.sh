#!/data/data/com.termux/files/usr/bin/bash
# DrawUI Capture Flow (chi vế sau): broadcast -> wait -> screencap -> pull JSON + PNG
# Gia dinh: app da mo san, service da bat, APK da cai.
set -e

PROJECT=DrawUI
SRC=~/DrawUI
SESSION=$(date +%Y%m%d_%H%M%S)
OUT=~/None/active/$PROJECT/artifacts
TMP=~/None/tmp/$PROJECT/$SESSION
mkdir -p "$OUT" "$TMP"

LOG="$TMP/capture_flow_$(date +%Y%m%d_%H%M%S).log"
exec > >(tee -a "$LOG") 2>&1

echo "=== DrawUI Capture Flow (post-only) $(date) ==="

# Lay device dong
DEVICE=$(adb devices | awk 'NR>1 && $2=="device" {print $1}' | grep ':5555' | head -n1)
[ -z "$DEVICE" ] && DEVICE=$(adb devices | awk 'NR>1 && $2=="device" {print $1}' | head -n1)
[ -z "$DEVICE" ] && { echo "NO DEVICE ONLINE"; exit 1; }
echo "DEVICE=$DEVICE"

# 1) Clear logcat
adb -s "$DEVICE" logcat -c

# 2) Broadcast CAPTURE (explicit)
adb -s "$DEVICE" shell am broadcast -a com.bosz.drawui.CAPTURE -n com.bosz.drawui/.service.CaptureReceiver

# 3) Doi capture + overlay ve xong
sleep 3

# 4) Screencap man hinh (co overlay) -> PNG
PNG="$OUT/drawui_overlay_$SESSION.png"
adb -s "$DEVICE" exec-out screencap -p > "$PNG"
echo "PNG -> $PNG"

# 5) Pull JSON moi nhat
LATEST=$(adb -s "$DEVICE" shell "ls -t /sdcard/Download/DrawUI/ | head -n 1")
[ -z "$LATEST" ] && { echo "NO JSON FOUND"; exit 1; }
echo "LATEST=$LATEST"
adb -s "$DEVICE" pull "/sdcard/Download/DrawUI/$LATEST" "$OUT/$LATEST"
echo "JSON -> $OUT/$LATEST"

# 6) Verify logcat
adb -s "$DEVICE" logcat -d | grep -i -E "Capture triggered|Captured .* nodes|Exported JSON" | tail -n 10

echo "=== Capture Flow done: JSON + PNG tai $OUT ==="
