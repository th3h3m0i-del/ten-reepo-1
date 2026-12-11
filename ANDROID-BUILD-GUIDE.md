---
doc_id: android-build-guide
doc_version: "1.4.2"
updated_at: "2026-12-10"
verified_git_head: "15a8d7c"
profile_default: "max-latest"
status: "complete-v1-ecosystem-verified"
verified_capabilities:
  - android_kotlin_compose_debug_apk
  - agp_9_builtin_kotlin
  - ksp_2_3_room_codegen
  - material3_expressive_navigation3
  - compile_sdk_37_2_minor_api
  - hybrid_arm64_sdk_and_ndk_override_termux
  - adaptive_sdk_catalog_sync_and_patch
  - apk_post_verification_zipalign_apksigner_certs_badging_sha256
  - release_apk_aab_r8_minify_shrink_keystore_v2_v3
  - aab_post_verification_zip_structure_jarsigner_sha256
  - on_device_install_runtime_smoke_test
  - native_cpp_ndk_arm64_and_rust_jni
  - kotlin_multiplatform
  - flutter_android_arm64_aot_release_apk_aab
pending_capabilities: []
unsupported_capabilities:
  - react_native_android
---

# ANDROID-BUILD — Hướng dẫn Vận hành & Cấu hình (v1.4.2)

> **Phạm vi tài liệu:** Phản ánh chính xác năng lực **đã kiểm chứng thực chiến bằng Debug APK, Release APK (R8), Release AAB, Native C++20/Rust JNI (ELF 16KB), Kotlin Multiplatform đa module chuẩn AGP 9, Flutter `3.50.1` ARM64 AOT (APK/AAB + NDK Hybrid `llvm-strip`) và cài chạy thật trên Android 17 qua `adb`** tại mốc `main @ 15a8d7c` (`2026-12-10`), kèm ranh giới **không hỗ trợ cục bộ trên Termux ARM64** cho React Native Android (`0.88.2+`).
>
> - **AI / Agent:** Đọc **Phần A (AI Contract)** để parse thông số, luật cứng (`MUST / MUST NOT`), ranh giới hệ thống và bảng CLI.
> - **Người dùng:** Đọc **Phần B (Human Playbook)** để nắm luồng trong 30 giây, copy lệnh hằng ngày và xử lý nhanh sự cố.

---

## Phần A — AI Contract (Đặc tả chuẩn máy đọc & Luật cứng)

### A1. Machine-Readable Spec

```yaml
system:
  project_root: "/data/data/com.termux/files/home/android-build"
  git_branch: "main"
  verified_commit: "15a8d7c"
  active_dir: "/data/data/com.termux/files/home/None/active/android-build"
  backup_root: "/data/data/com.termux/files/home/None/backup/android-build"
  sdk_orig_backup: "/data/data/com.termux/files/home/None/backup/android-build/sdk-orig"
  tmp_root: "/data/data/com.termux/files/home/None/tmp/android-build"

host_verified:
  device: "Xiaomi 2506BPN68G"
  android_release: "17"
  android_api: 37
  abi_only: "arm64-v8a"
  abi_32bit_supported: false
  ram_gib: 11
  swap_gib: 11

toolchain_paths:
  sdk_root: "/data/data/com.termux/files/home/android-sdk"
  flutter_sdk: "/data/data/com.termux/files/home/flutter-sdk"
  java_home: "/data/data/com.termux/files/usr/lib/jvm/java-21-openjdk"
  gradle_bin: "/data/data/com.termux/files/usr/bin/gradle"
  profile_file: "/data/data/com.termux/files/home/android-build/profiles/max-latest.env"
  version_catalog_template: "/data/data/com.termux/files/home/android-build/templates/libs.versions.toml.max"
  proguard_template: "/data/data/com.termux/files/home/android-build/templates/proguard-rules.pro.max"
  cargo_config_template: "/data/data/com.termux/files/home/android-build/templates/cargo-config.toml.max"
  cmake_toolchain: "/data/data/com.termux/files/home/android-build/toolchains/android-arm64.cmake"
  scripts:
    doctor: "/data/data/com.termux/files/home/android-build/bin/ab-doctor.sh"
    sdk_sync: "/data/data/com.termux/files/home/android-build/bin/ab-sdk-sync.sh"
    patch_sdk: "/data/data/com.termux/files/home/android-build/bin/ab-patch-sdk.sh"
    build: "/data/data/com.termux/files/home/android-build/bin/ab-build.sh"
    flutter: "/data/data/com.termux/files/home/android-build/bin/ab-flutter.sh"
    ld_android: "/data/data/com.termux/files/home/android-build/bin/ab-ld-android"
    clang_android: "/data/data/com.termux/files/home/android-build/bin/ab-clang"
    clangxx_android: "/data/data/com.termux/files/home/android-build/bin/ab-clang++"
    verify_elf: "/data/data/com.termux/files/home/android-build/bin/ab-verify-elf.sh"

verified_stack:
  gradle: "9.9.3"
  jdk: "21.0.13.1"
  agp: "9.5.3"
  kotlin_mode: "agp-builtin-kotlin"
  kotlin_plugin_version: "2.5.0"
  ksp: "2.3.15"
  compile_sdk: { major: 37, minor_api_level: 2 }
  min_sdk: 24
  target_sdk: 37
  build_tools: "37.0.0"
  ndk_hybrid:
    version: "28.2.13676358 (r28c)"
    patched_host_llvm: ["llvm-objcopy", "llvm-readobj", "llvm-objdump", "llvm-ar", "llvm-nm"]
    enabled_aliases: ["llvm-strip", "llvm-readelf", "llvm-ranlib"]
  flutter_android:
    distribution: "termuxvoid/flutter-termux"
    version: "3.50.1"
    dart: "3.14.0"
    sdk_root: "/data/data/com.termux/files/home/flutter-sdk"
    version_file: "/data/data/com.termux/files/home/flutter-sdk/bin/cache/flutter.version.json"
    pub_cache: "/data/data/com.termux/files/home/flutter-sdk/.pub-cache"
    xdg_config: "/data/data/com.termux/files/home/flutter-sdk/.config"
    gradle_flags_required: ["android.newDsl=false", "android.builtInKotlin=false", "android.aapt2FromMavenOverride=<sdk>/build-tools/37.0.0/aapt2"]
    profile_mode_supported: false
  kmp_standard:
    shared_plugins:
      - "org.jetbrains.kotlin.multiplatform (2.5.0)"
      - "com.android.kotlin.multiplatform.library (9.5.3)"
    shared_dsl_block: "kotlin { android { namespace; compileSdk { version = release(37) { minorApiLevel = 2 } }; minSdk = 24 } }"
    app_module: "separated :app using com.android.application + implementation(project(\":shared\"))"
  native_cpp:
    compiler: "clang/clang++ 21.1.8 (via ab-clang / ab-clang++)"
    build_system: "cmake 4.5.1 + ninja 1.13.2"
    sysroot: "ndk-sysroot r30"
    stl: "libc++_shared.so (16KB aligned, packaged into jniLibs/arm64-v8a/)"
    elf_requirements: { arch: "ELF64 AArch64", pt_load_align_min: "0x4000", runpath: "NONE" }
  native_rust:
    compiler: "rustc/cargo 1.100.1"
    target: "aarch64-linux-android"
    linker: "ab-clang"
    crate_type: "cdylib"
  release_standard:
    keystore_type: "PKCS12"
    key_alg: "RSA 2048"
    env_vars: ["AB_KEYSTORE_PATH", "AB_KEYSTORE_PASS", "AB_KEY_ALIAS", "AB_KEY_PASS"]
    apk_signing_schemes: { v1: false, v2: true, v3: true }
    r8_minify: true
    shrink_resources: true
  androidx_libraries:
    compose_bom: "2026.12.00"
    material3: "1.5.0"
    material3_adaptive: "1.3.0"
    navigation3: "1.2.2"
    core_ktx: "1.19.1"
    activity_compose: "1.13.0"
    lifecycle: "2.11.1"
    room: "2.8.5"

boundaries_verified:
  react_native_android:
    status: "OUT_OF_SCOPE_TERMUX_ARM64"
    probed_version: "react-native@0.88.2"
    blockers:
      - "hermes-compiler@260318099.0.5 ships only ELF64 AMD x86-64 (linux64-bin/hermesc), macOS and Windows binaries; no linux-arm64 binary."
      - "@react-native/gradle-plugin@0.88.2 mandates externalNativeBuild { cmake } (New Architecture C++ autolinking), requiring full ARM64 NDK clang/lld + SDK CMake beyond Hybrid llvm-strip override."
    recommended_alternative: "Build on Linux x86-64 host, GitHub Actions CI, or Expo EAS."

verification_evidence:
  v1_0_debug_apk_sha256: "1ef2ecd50678eb4af138ca7e5a37dc5c45da7f9a269231097e3e0a3968c46616"
  v1_1_release_apk_sha256: "b1f01772af218427f84db0868104de05b0798d071dbc0d17dc514a5cd709c87b"
  v1_1_release_aab_sha256: "99439044e996b7fb4eef3e6c187b4aeace429b43d8f2009dfe8e0dbfdceb9cde"
  v1_1_on_device_runtime: "PASS (Android 17, apkSigningVersion=3, cold 283ms, 0 crashes)"
  v1_2_native_cpp_so_sha256: "cf73d4dd814abaf8ca2299931421c093af04583727837004ed04977ce3ff3d90"
  v1_2_native_rust_so_sha256: "93c30cce639b36f14acd4402187b04ffba91fffa7485e171f6c360f806496c22"
  v1_2_release_apk_sha256: "a1acf2392596c252a2638fff57aa090a2c033177452a9dcd2f2b159e1dccf380"
  v1_2_release_aab_sha256: "5dc87d897d36c9a16d1fb4fb70b861e9a729813c1897fc753ddf6c8ee8e5c040"
  v1_2_on_device_runtime: "PASS (Android 17, cold 319ms, C++20 sum=37 & Rust sum=46 via logcat, 0 crashes)"
  v1_3_kmp_release_apk_sha256: "1a3609fd789330f3d45c533aead8d7233a89414ed271a21b2df9aa1d4d44756b"
  v1_3_kmp_release_aab_sha256: "3560c4158c4acb2031273cef2de4f550324647ba11d7a39f6cc3ef3a6750a624"
  v1_3_kmp_on_device_runtime: "PASS (Android 17, 114/114 tasks, R8 -93.9%, cold 278ms, logcat+UI PASS, 0 crashes)"
  v1_4_flutter_release_apk: { bytes: 14914167, sha256: "a47ef7927834b53a0a48921e36e507d415eb610b8bcbba9e43537aa1a84196ca", strip_delta: "-91.5% (174.7MB -> 14.9MB)" }
  v1_4_flutter_release_aab: { bytes: 15363065, sha256: "7150422a7955a88fed035ff246e1e7da7bcd646c9a32e1246cbbab2147d98eae" }
  v1_4_flutter_elf_verify: "PASS (libapp.so 3.15MB & libflutter.so 11.3MB; align=0x10000; runpath=NONE)"
  v1_4_flutter_on_device_runtime: "PASS (Android 17, cold 442ms, Dart AOT logcat+UI PASS, 0 crashes)"
```

### A2. Ma trận Trạng thái Hỗ trợ (Evidence-Based)

| Hạng mục | Trạng thái | Ghi chú bắt buộc cho AI |
| :--- | :--- | :--- |
| Android Kotlin + Compose + Material 3 + Navigation 3 + Room/KSP (`assembleDebug`) | **VERIFIED** | 37/37 task Gradle, hậu kiểm APK đầy đủ. |
| Release APK + AAB (`assembleRelease`, `bundleRelease`), R8 full minify + `shrinkResources`, keystore PKCS12 ký v2+v3 & hậu kiểm `jarsigner` | **VERIFIED** | 58/58 task Gradle, R8 giảm `-92.9%`, APK v2+v3 PASS, AAB cấu trúc + `jar verified.` PASS. |
| Cài đặt & kiểm thử chạy thực tế APK trên thiết bị Android 17 (`adb` cổng `:5555`) | **VERIFIED** | Cài sạch (`apkSigningVersion=3`), mở lạnh `278ms–442ms`, 0 crash, đã xác minh Compose + JNI + KMP + Flutter. |
| Native C/C++20 (CMake + Ninja + `ndk-sysroot r30`) & Rust `1.100.1` JNI (`cdylib`) | **VERIFIED** | Dùng `bin/ab-clang`, `bin/ab-clang++`, `bin/ab-ld-android`, `toolchains/android-arm64.cmake`; chuẩn ELF 16KB, 0 `RUNPATH`. |
| Kotlin Multiplatform (KMP) đa module chuẩn AGP `9.5.3` | **VERIFIED** | 114/114 tasks PASS (`:shared` dùng `com.android.kotlin.multiplatform.library` + `kotlin { android {} }`, `:app` tách riêng), R8 `-93.9%`. |
| Flutter `3.50.1` Android ARM64 AOT (`ab-flutter.sh`, Release APK + AAB + NDK Hybrid `llvm-strip`) | **VERIFIED** | APK `14.9 MB` (`-91.5%` sau strip), AAB `15.4 MB`, ELF `0x10000` sạch `RUNPATH`, chạy thật Android 17 (`a800ae6`). |
| React Native Android (`0.88.2+`) | **OUT OF SCOPE (ARM64)** | Khảo sát xác nhận `hermes-compiler@260318099.0.5` chỉ có `ELF64 AMD x86-64` và plugin Gradle ép `externalNativeBuild { cmake }`; build trên máy `x86-64` / CI / Expo EAS. |

### A3. Luật cứng (`MUST / MUST NOT`)

1. **AGP 9 Built-in Kotlin (App thuần Android & KMP):**
   - **MUST NOT** apply `org.jetbrains.kotlin.android` cho app thuần AGP 9.5.3; chỉ apply `com.android.application` / `com.android.library`, `org.jetbrains.kotlin.plugin.compose`, `com.google.devtools.ksp` (`>= 2.3.15`).
2. **Kotlin Multiplatform chuẩn AGP 9:**
   - **MUST** tách `:shared` dùng `org.jetbrains.kotlin.multiplatform` + `com.android.kotlin.multiplatform.library` với khối `kotlin { android { ... } }`, **MUST NOT** ghép KMP chung module với `com.android.application`.
3. **Flutter Android trên Termux ARM64:**
   - **MUST** gọi Flutter qua `~/android-build/bin/ab-flutter.sh` (tự ghim `~/flutter-sdk`, `.pub-cache`, `.config`, `JAVA_HOME`, và unset `ANDROID_HOME`/`ANDROID_SDK_ROOT`/`ANDROID_NDK_HOME`).
   - **MUST** giữ `android.newDsl=false`, `android.builtInKotlin=false` và `android.aapt2FromMavenOverride=<sdk>/build-tools/37.0.0/aapt2` trong `android/gradle.properties` của dự án Flutter.
   - **MUST** chạy `~/android-build/bin/ab-patch-sdk.sh` mỗi khi cài/tải thêm phiên bản `ndk/*` mới để vá 5 binary `llvm-*` sang ARM64 — nếu không, `stripReleaseDebugSymbols` sẽ lỗi và `flutter build appbundle --release` sẽ fail.
   - **MUST NOT** chạy `flutter build apk --profile` (bản `flutter-termux` không đóng gói profile snapshotter).
4. **Release, R8, Native JNI, ADB & Ranh giới React Native:**
   - **MUST NOT** hardcode mật khẩu keystore hay IP LAN của điện thoại; đọc keystore qua `AB_KEYSTORE_*` (v2+v3, `v1=false`) và dò động ADB theo cổng `:5555`.
   - **MUST** biên dịch `.so` C++/Rust bằng `ab-clang`/`ab-clang++`/`android-arm64.cmake` và hậu kiểm bằng `ab-verify-elf.sh`.
   - **MUST NOT** cố ép build React Native Android cục bộ trong bộ `~/android-build` trên Termux ARM64; điều hướng sang Linux `x86-64`, CI hoặc Expo EAS.

### A4. Bảng tra CLI chuẩn (`~/android-build/bin/`)

| Lệnh | Tham số chính | Hành vi & Điều kiện PASS |
| :--- | :--- | :--- |
| `ab-doctor.sh` | `[profile]` | Kiểm tra JDK 21, Gradle, 6 binary ARM64, bộ Native C++/Rust, SDK Hybrid, NDK Hybrid `llvm-*` và Flutter ARM64 SDK (`flutter.version.json`). PASS khi `DOCTOR_STATUS=PASS`. |
| `ab-sdk-sync.sh` | `--check` \| `--upgrade-latest` \| `--install <pkg...>` | Đồng bộ SDK mới nhất từ Google và tự gọi `ab-patch-sdk.sh`. PASS khi `SDK_SYNC=PASS`. |
| `ab-patch-sdk.sh` | `[--sdk <dir>]` `[--build-tools <ver>]` | Vá binary host `x86-64` của `build-tools/*`, `platform-tools/adb` và `ndk/*` (`llvm-*`) sang ARM64 native. PASS khi `HYBRID_SDK_PATCH=PASS`. |
| `ab-build.sh` | `--check` \| `--project <dir>` `[--verify]` `[-- <gradle-args...>]` | Build Gradle (app thuần / đa module KMP) + hậu kiểm APK & AAB. PASS khi `GRADLE_BUILD=PASS` & `ARTIFACT_VERIFY=PASS`. |
| `ab-flutter.sh` | `--check` \| `<flutter-args...>` | Chạy Flutter `3.50.1` ARM64 cố định tại `~/flutter-sdk` với môi trường cách ly sạch. PASS `--check` khi `AB_FLUTTER_CHECK=PASS`. |
| `ab-verify-elf.sh` | `<file.so \| dir> [...]` | Kiểm tra ELF64 AArch64, căn lề `>= 0x4000` (16KB), không `RUNPATH`, `DT_NEEDED` hợp lệ. PASS khi `ELF_VERIFY=PASS`. |
| `ab-clang` / `ab-clang++` / `ab-ld-android` | `[c/c++ flags...]` | Wrapper biên dịch/link mục tiêu `aarch64-linux-android${AB_ANDROID_API:-24}`, tự cắt `-rpath` Termux và ép 16KB page size. |

---

## Phần B — Human Playbook (Hướng dẫn Trực quan & Lệnh Hằng Ngày)

### B1. Luồng hoạt động trong 30 giây

```text
  [Native C++20/Rust] ──(ab-clang/CMake/rustc + ab-verify-elf.sh)──► jniLibs/arm64-v8a/*.so
  [KMP :shared] ────────(com.android.kotlin.multiplatform.library)─┐
  [App :app] ───────────(ab-build.sh + AB_KEYSTORE_*)──────────────┼─► [APK / AAB (v2+v3, R8, 16KB)]
  [Flutter ~/ten-app] ──(ab-flutter.sh + NDK Hybrid llvm-strip)────┘           │
                                                              (adb -s <ip>:5555 install -r)
                                                                               ▼
                                                                   [Chạy thật Android 17]
```

### B2. Bảng lệnh dùng hằng ngày (Copy là chạy)

| Mục đích | Lệnh chạy trong Termux |
| :--- | :--- |
| Kiểm tra sức khỏe toàn hệ thống (SDK + NDK + Native + Flutter) | `~/android-build/bin/ab-doctor.sh` |
| Cập nhật SDK ổn định mới nhất + tự vá ARM64 (gồm cả NDK nếu có) | `~/android-build/bin/ab-sdk-sync.sh --upgrade-latest` |
| Vá lại Hybrid ARM64 sau khi tải `build-tools` hoặc `ndk` mới | `~/android-build/bin/ab-patch-sdk.sh` |
| Build Release APK (R8) + AAB (app thuần / KMP) | `AB_KEYSTORE_PATH=~/.android/release.p12 AB_KEYSTORE_PASS='MK' AB_KEY_ALIAS='release' AB_KEY_PASS='MK' ~/android-build/bin/ab-build.sh --project ~/ten-app --verify -- :app:assembleRelease :app:bundleRelease --no-daemon --console=plain` |
| Tạo dự án Flutter mới | `~/android-build/bin/ab-flutter.sh create --platforms android ~/ten-flutter-app` |
| Build Flutter Release APK (`arm64` AOT) | `AB_KEYSTORE_PATH=~/.android/release.p12 AB_KEYSTORE_PASS='MK' AB_KEY_ALIAS='release' AB_KEY_PASS='MK' ~/android-build/bin/ab-flutter.sh build apk --release --target-platform=android-arm64` |
| Build Flutter Release AAB (`arm64` AOT) | `AB_KEYSTORE_PATH=~/.android/release.p12 AB_KEYSTORE_PASS='MK' AB_KEY_ALIAS='release' AB_KEY_PASS='MK' ~/android-build/bin/ab-flutter.sh build appbundle --release --target-platform=android-arm64` |
| Hậu kiểm `.so` (16KB + sạch `RUNPATH`) | `~/android-build/bin/ab-verify-elf.sh app/src/main/jniLibs/arm64-v8a` |
| Cài APK qua ADB động (cổng `:5555`) | `SERIAL="$(adb devices \| awk 'NR>1 && $2=="device" && $1 ~ /:5555$/ {print $1; exit}')" && adb -s "$SERIAL" install -r app-release.apk` |

### B3. Bảng xử lý nhanh sự cố

| Dấu hiệu gặp phải | Nguyên nhân | Cách xử lý |
| :--- | :--- | :--- |
| `Release app bundle failed to strip debug symbols` hoặc APK Flutter phình >150 MB | `ndk/*/toolchains/llvm/prebuilt/linux-x86_64/bin/llvm-strip` vẫn là bản `x86-64`. | Chạy `~/android-build/bin/ab-patch-sdk.sh` rồi build lại. |
| Lỗi xung đột KMP chung với `com.android.application` | AGP 9 cấm ghép KMP vào module app/library cũ. | Tách sang `:shared` dùng `com.android.kotlin.multiplatform.library` + `kotlin { android {} }`. |
| `UnsatisfiedLinkError` hoặc SELinux chặn mở `.so` | Biên dịch trực tiếp bằng `clang` Termux dính `DT_RUNPATH` hoặc thiếu `libc++_shared.so` / R8 đổi tên hàm JNI. | Build lại qua `ab-clang`/`ab-clang++`, chép `libc++_shared.so`, giữ `native <methods>` trong ProGuard và kiểm tra bằng `ab-verify-elf.sh`. |
| `Binary không phải ARM64` trên `aapt2`/`zipalign` | Vừa tải `build-tools` mới chưa vá ARM64. | Chạy `~/android-build/bin/ab-patch-sdk.sh`. |

---

## Phần C — Lịch sử các mốc đã kiểm chứng

- **`v1.0` (`fc28970`):** Khung Adaptive Hybrid ARM64 + Debug APK (AGP `9.5.3` / Gradle `9.9.3` / Kotlin `2.5.0` / KSP `2.3.15` / API `37.2`).
- **`v1.1` (`4948264`):** Release APK & AAB, R8 full minify + `shrinkResources` (`-92.9%`), keystore PKCS12 v2/v3, hậu kiểm `jarsigner`.
- **`v1.2` (`f39a223`):** Chạy thật trên Android 17 (`adb`) + Native C++20 (CMake/Ninja) & Rust `1.100.1` JNI chuẩn ELF 16KB sạch `RUNPATH`.
- **`v1.3` (`52197c1`):** Kotlin Multiplatform đa module chuẩn AGP `9.5.3` (`:shared` + `:app`), R8 `-93.9%`, chạy thật Android 17.
- **`v1.4` (`2b431b4`):** Flutter `3.50.1` ARM64 AOT cố định tại `~/flutter-sdk` + `ab-flutter.sh` + tự động vá Hybrid `ndk/*` (`llvm-*`), APK `14.9 MB` (`-91.5%`), AAB `15.4 MB`, ELF `0x10000`, chạy thật Android 17 (`442ms`).
- **`v1.4.1` (`a800ae6`):** Sửa đọc phiên bản Flutter từ `bin/cache/flutter.version.json` trong `ab-flutter.sh`/`ab-doctor.sh` (0 stderr) & chính thức chốt ranh giới **out-of-scope trên Termux ARM64** cho React Native Android (`0.88.2+`, do `hermesc` chỉ có `x86-64` & `externalNativeBuild` CMake/NDK full).
- **`v1.4.2` (Hiện tại — `15a8d7c`):** Sửa `verify_one_aab()` trong `bin/ab-build.sh` ghi output `zipinfo -1` và `jarsigner -verify -verbose -certs` ra tệp tạm dưới `$RUN_TMP` để triệt tiêu lỗi `SIGPIPE (141)` dưới `set -o pipefail` trên AAB lớn (>64 KB output); đã xác minh thực chiến trên `local-fm` AAB (`27.6 MB`, `jar verified.`).
