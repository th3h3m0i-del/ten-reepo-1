# DrawUI (cũ) — Progress

## Việc xong & bằng chứng
- Nâng cấp lên `android-build v1.4.2` (`max-latest`): Gradle `9.9.3`, AGP `9.5.3` Built-in Kotlin `2.5.0`, Compose BOM `2026.12.00` (`Material3 1.5.0`), `core-ktx 1.19.1`, `activity-compose 1.13.0`, `lifecycle 2.11.1`, **OpenCV `5.1.0`**, `org.json 20260814`, `compileSdk 37.2`, `targetSdk 37`, `minSdk 29`, `arm64-v8a`.
- Viết mới script build ngoài source tại `~/None/active/DrawUI/artifacts/build.sh` (SHA256 `55ede010b113f3d99b1d0453ac4254f0c56123737315d83e8c693bce86edebd4`; hậu kiểm `zipalign -P 16` + ADB IP động cứng cổng `:5555`).
- Kiểm chứng Debug + cài chạy thật Android 17 PASS: `app-debug.apk` (`68222562` bytes, `192.168.1.68:5555`, `pid=14977`, cold start `1934ms`, 0 crash).
- Kiểm chứng Release R8 APK + AAB (`tmp-smoke-pkcs12`) PASS: `app-release.apk` (`36835245` bytes, `-46.0%`, SHA256 `f1b9ea6ff76c356c2ebad6bc5ebb28fdf3d5e7c06f3cf6962705ab592e862f09`, v2+v3, ELF=`PASS`); `app-release.aab` (`16158424` bytes, SHA256 `38372e1b02f9abfcebfddbcc4bb03ee17d07427979a4e2c43fe10b0f93b0600c`, `jar verified.`).
- `artifacts/build.sh`: `55ede010b113f3d99b1d0453ac4254f0c56123737315d83e8c693bce86edebd4`
- `app-debug.apk`: `690f3cadbcdcf6b0c18c9988a06aece691235e334821310e4aab42e9b7255faa`
- `app-release.apk`: `f1b9ea6ff76c356c2ebad6bc5ebb28fdf3d5e7c06f3cf6962705ab592e862f09`
- `app-release.aab`: `38372e1b02f9abfcebfddbcc4bb03ee17d07427979a4e2c43fe10b0f93b0600c`
## Cách build & Hướng dẫn vận hành (`android-build v1.4.2` / `max-latest` — cập nhật 2026-12-10 17:04 +0700)

### 1. Kiến trúc & Stack đã kiểm chứng thực chiến

- **Hệ build:** Trỏ hoàn toàn sang `~/android-build/bin/ab-build.sh` (mốc `v1.4.2`, hồ sơ `profiles/max-latest.env`) và SDK Hybrid ARM64 tại `~/android-sdk`.
- **Stack max mới nhất:** **Gradle `9.9.3`** | **OpenJDK `21`** | **AGP `9.5.3`** (Built-in Kotlin **`2.5.0`**) | **Compose BOM `2026.12.00`** (`Material3 1.5.0`) | `core-ktx 1.19.1` | `activity-compose 1.13.0` | `lifecycle 2.11.1` | **OpenCV `5.1.0`** | `org.json 20260814` | `compileSdk 37.2` | `targetSdk 37` | `minSdk 29` | `buildTools 37.0.0` | ABI `arm64-v8a`.
  - Script build đặt **ngoài source** tại `~/None/active/DrawUI/artifacts/build.sh` (SHA256 `55ede010b113f3d99b1d0453ac4254f0c56123737315d83e8c693bce86edebd4`).

### 2. Luật cứng khi build & ADB (`MUST / MUST NOT`)

1. **KHÔNG tạo `local.properties`** trong `~/DrawUI/` (tránh đè `ANDROID_SDK_ROOT` của `ab-build.sh`).
2. **KHÔNG apply `org.jetbrains.kotlin.android`** hoặc ghim cứng `ndkVersion` cũ (AGP 9.5.3 dùng Built-in Kotlin + NDK Hybrid `28.2.13676358`).
3. **Luật ADB động cứng cổng `:5555`:** Luôn check `adb devices` để lấy IP động **chỉ khớp cứng cổng `:5555`** (không hardcode IP, không fallback cổng khác: `adb devices | awk 'NR>1 && $2=="device" && $1 ~ /:5555$/ {print $1; exit}'`).
4. **Luật ký Release & Hậu kiểm:** Ký PKCS12 đọc động qua `AB_KEYSTORE_PATH`, `AB_KEYSTORE_PASS`, `AB_KEY_ALIAS`, `AB_KEY_PASS` (`v1=false`, `v2=true`, `v3=true`, R8 full minify + `shrinkResources`). Mọi APK bắt buộc PASS `zipalign -c -P 16 -v 4` (16 KB OpenCV), `apksigner`, `aapt` (`com.bosz.drawui`, `minSdk=29`, `targetSdk=37`); AAB bắt buộc PASS `jar verified.`.

### 3. Chuẩn bị Keystore PKCS12 cho Release thật (làm 1 lần, đặt ngoài repo)

```bash
mkdir -p ~/.android && chmod 700 ~/.android
/data/data/com.termux/files/usr/lib/jvm/java-21-openjdk/bin/keytool -genkeypair \
  -keystore ~/.android/drawui-release.p12 -storetype PKCS12 \
  -alias drawui-release -keyalg RSA -keysize 2048 -validity 10000 \
  -dname "CN=DrawUI, OU=Release, O=Bosz, C=VN"
chmod 600 ~/.android/drawui-release.p12
```

### 4. Bảng lệnh build Debug & Release hằng ngày

| Mục đích | Lệnh chạy trong Termux | Đầu ra & Tiêu chí PASS |
| :--- | :--- | :--- |
| Kiểm tra toolchain & môi trường sạch | `~/None/active/DrawUI/artifacts/build.sh --check` | `AB_BUILD_CHECK=PASS` & `DRAWUI_CHECK=PASS` |
| Build **Debug APK** | `~/None/active/DrawUI/artifacts/build.sh debug` | `app/build/outputs/apk/debug/app-debug.apk`, `zipalign -P 16`, `targetSdk=37` |
| Build **Debug APK** + cài chạy thật Android 17 | `~/None/active/DrawUI/artifacts/build.sh debug --install` | Bắt ADB IP động cứng cổng `:5555`, `install -r`, mở `.ui.MainActivity`, kiểm `pidof` + `0 crash` |
| Build **Release APK** (R8 + ký v2/v3) | `AB_KEYSTORE_PATH=~/.android/drawui-release.p12 AB_KEYSTORE_PASS='MK' AB_KEY_ALIAS='drawui-release' AB_KEY_PASS='MK' ~/None/active/DrawUI/artifacts/build.sh release` | `app/build/outputs/apk/release/app-release.apk` (v2+v3, `v1=false`, 16 KB aligned) |
| Build **Release AAB** (R8 + ký JAR) | `AB_KEYSTORE_PATH=~/.android/drawui-release.p12 AB_KEYSTORE_PASS='MK' AB_KEY_ALIAS='drawui-release' AB_KEY_PASS='MK' ~/None/active/DrawUI/artifacts/build.sh bundle` | `app/build/outputs/bundle/release/app-release.aab` (`ZIP/AAB_STRUCTURE=PASS`, `jar verified.`) |
| Build trọn bộ **Release APK + AAB** | `AB_KEYSTORE_PATH=~/.android/drawui-release.p12 AB_KEYSTORE_PASS='MK' AB_KEY_ALIAS='drawui-release' AB_KEY_PASS='MK' ~/None/active/DrawUI/artifacts/build.sh all` | `ARTIFACT_VERIFY=PASS (count=2)` & `DRAWUI_BUILD=PASS mode=all` |

- *Lưu ý cài đè:* Bản Debug và bản Release khác khóa ký — không `install -r` chéo khóa lên nhau khi chưa sao lưu dữ liệu app.

### 5. Bằng chứng build đã kiểm chứng PASS (2026-12-10 17:04 +0700)

| Thành phẩm | Kích thước | SHA256 | Kết quả hậu kiểm |
| :--- | :--- | :--- | :--- |
| **Debug APK** (`app-debug.apk`) | `68222562` bytes | `690f3cadbcdcf6b0c18c9988a06aece691235e334821310e4aab42e9b7255faa` | **PASS** — `arm64-v8a`, `zipalign -P 16`, `targetSdk=37`; chạy thật Android 17 (`192.168.1.68:5555`, `pid=14977`, cold start `1934ms`, `0 crash`). |
| **Release APK** (`app-release.apk`, R8) | `36835245` bytes | `f1b9ea6ff76c356c2ebad6bc5ebb28fdf3d5e7c06f3cf6962705ab592e862f09` | **PASS** — R8 minify+shrink, PKCS12 (`tmp-smoke-pkcs12`) `v1=false/v2=true/v3=true`, `zipalign -P 16`, ELF telemetry=`PASS`. |
| **Release AAB** (`app-release.aab`, R8) | `16158424` bytes | `38372e1b02f9abfcebfddbcc4bb03ee17d07427979a4e2c43fe10b0f93b0600c` | **PASS** — `BundleConfig.pb + manifest + resources.pb + dex`, `jar verified.` trên `ab-build.sh v1.4.2`. |

## Đang làm / tiếp theo
- (trống — bắt đầu mới theo sổ neo mới)

## Trạng thái nguồn
- Sạch

## Nghi vấn / chưa xác minh
- Không có.

## Việc dừng / loại & lý do
- Không có.



