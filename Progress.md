# DrawUI Next — Progress

> **Document ID:** DRAWUI-PROGRESS  |  **Updated:** 2026-12-12 09:05:03 +0700  |  **Session:** `anchor-0.2.3-20261212T090458`
> **Repo:** `th3h3m0i-del/ten-reepo-1`  |  **Branch:** `main`
> **Baseline HEAD:** `c0c6b9a6b770e5563f49f31b4353846a36acb1fd`  |  **Cloud main at pre-sync:** `c0c6b9a6b770e5563f49f31b4353846a36acb1fd`
> **Anchor:** `0.2.3`

## 0. Quy tắc sổ
- `Anchor.md` là nguồn chuẩn về kiến trúc; sổ này chỉ theo dõi tiến độ, bằng chứng, rủi ro và điểm dừng.
- Đây là Progress mới của DrawUI Next. Nội dung DrawUI cũ bị thay thế, không kế thừa các tuyên bố APK/build/cài đặt cũ. Git history vẫn giữ lịch sử bản trước.
- Không có bằng chứng thì `UNVERIFIED`. Mỗi session phải đo mới Git/Cloud, môi trường và source; không tin trạng thái cũ thay cho phép đo hiện tại.
- Không đọc/sửa/xóa source cũ; không tự cài SDK, rollback, clean, stash, reset hoặc push ngoài quy trình `giit sync`.

## 1. Cấu hình đã duyệt
- Source: `~/ten-reepo-1/DrawUI/`; package `com.bosz.drawui.next`.
- Android: `minSdk=37`, `targetSdk=37`, compile API 37/minor API 2.
- Topology: 34 module Gradle (1 app + 25 core + 8 feature).
- AGP 9.5.3; Built-in Kotlin 2.5.0; Gradle Wrapper 9.9.3; KSP 2.3.15.
- Compose + Material3/BOM 2026.12.00; Navigation3 1.2.2; Lifecycle 2.11.1.
- Room 3.0.3 duy nhất (`androidx.room3`), `AndroidSQLiteDriver`/SQLite Framework; Room 2 bị loại. DataStore 1.3.0.
- ViewModel/StateFlow; Coroutines/Flow 1.11.0 (tương thích Kotlin còn `UNVERIFIED`); WorkManager 2.12.0 cho việc có thể trì hoãn.
- OpenCV 5.1.0 adapter; ML Kit OCR bundled 16.0.1; ML Kit GenAI Prompt API 1.0.0 tùy chọn.
- Thiết bị mục tiêu từng khảo sát: Xiaomi 15T Pro, Android 17/API 37, `arm64-v8a`; phải đo lại.
- Build helper: `~/None/active/DrawUI/artifacts/build.sh`, ngoài source, dùng `ab-build.sh`/Build Guide 1.4.2.

**Cổng Room 3:** Build Guide 1.4.2 chỉ xác nhận Room 2.8.5, không xác nhận Room 3.0.3. Room 3 phải tự qua kiểm tra artifact/plugin/compiler/driver/build. Lỗi thì dừng, không fallback Room 2.

## 2. Trạng thái tại lần cập nhật

| Hạng mục | Trạng thái | Ghi chú |
|---|---|---|
| Anchor 0.2.3 + Progress mới | `PASS` khi session report kết thúc PASS | Chỉ ghi hồ sơ; không đồng nghĩa source đã triển khai. |
| Target `DrawUI/` | `ABSENT` | Chỉ kiểm tra hiện diện, không khẳng định nội dung đúng. |
| Legacy `DrawUi/` | `DIRECTORY` | Không đọc/sửa/di chuyển/xóa. |
| Staging cũ `DrawUI.stage` | `DIRECTORY` | Cần đo lại nội dung/hash trước khi dùng. |
| Build helper | `FILE`; SHA256 `55ede010b113f3d99b1d0453ac4254f0c56123737315d83e8c693bce86edebd4` | Đọc lại trước khi sửa/chạy. |
| 34 module trong source repo | `UNVERIFIED` | 34 là topology được duyệt; chưa phải bằng chứng đã tạo. |
| Room3/KSP/driver | `UNVERIFIED` | Chưa có build DrawUI mới xác nhận. |
| Build/APK/Install/Release/Integration | `NOT_RUN` | Không thực hiện trong session cập nhật hồ sơ. |
| Local ⇄ Cloud | `VERIFY_FRESH_EACH_SESSION` | Report phiên này: `/data/data/com.termux/files/home/None/tmp/drawui/anchor-0.2.3-20261212T090458/report.txt`. |

## 3. Bằng chứng khảo sát trước cần kiểm tra lại
- Repo từng ở `main`, HEAD `c0c6b9a6b770e5563f49f31b4353846a36acb1fd`, sạch và khớp Cloud. Baseline lần này được đo riêng ở đầu sổ.
- Target `DrawUI/` từng chưa có; `DrawUi/` từng được ghi nhận rỗng. Không chạm nội dung legacy.
- Staging từng ở `~/None/tmp/drawui/20261212T075058/DrawUI.stage`, có 34 module build scripts + root build script; chưa có Gradle Wrapper.
- GenAI staging từng có compile blocker: `checkStatusLabel()` không tồn tại và `.use` gọi trên provider không `AutoCloseable`. Phải đọc lại source trước khi sửa.
- Build helper từng sai `PROJ_DIR` (trỏ `$HOME/DrawUI`), package ID và kiểm tra minSdk 29. SHA/path hiện tại phải đo lại trước khi đụng.
- Audit trước báo bất thường `MODIFY` tại `~/ten-reepo-1/20960`; phiên này chỉ tiếp tục khi đường dẫn đó vắng mặt ở guard.

## 4. Lộ trình tiếp theo
1. SETUP + GUARD/GIT: đo môi trường, realpath, branch, HEAD, dirty/ignored, Local ⇄ Cloud; UNKNOWN thì dừng.
2. Đọc lại staging và build helper; phân loại mọi sai lệch trước khi patch.
3. Xử lý blocker GenAI/build helper đúng phạm vi đã duyệt; kiểm tra diff/hash.
4. Dựng 34 module tại `DrawUI/`; không chạm `DrawUi/`.
5. Build gates: `ab-doctor.sh max-latest` → `ab-build.sh --check` → Room3/KSP → `:app:assembleDebug`.
6. Hậu kiểm APK: package/SDK/signature/ABI/ELF 16 KB/SHA256.
7. Thiết bị thật: đúng một ADB device `device` tại IP động `:5555`; kiểm PID/Logcat/crash.
8. Tích hợp riêng: Room3, DataStore, OpenCV, OCR, GenAI, ConnectivityManager/NetworkCallback/LinkProperties, Accessibility, Capture, Overlay, RUN_COMMAND/ADB, Session/Execution/Export.

## 5. Ranh giới session cập nhật này
- Chỉ `Anchor.md` và `Progress.md` được phép thay đổi.
- `Anchor.md`: nâng 0.2.2 → 0.2.3; chốt stack, Room3, SDK, package, 34 module và các cổng xác minh.
- `Progress.md`: thay toàn bộ sổ cũ bằng sổ DrawUI Next.
- Không sửa source/staging/build helper, không build/cài/release, không cài/nâng SDK.
- Không backup riêng hai file tracked vì Git history/diff giữ được bản cũ; không ghi SHA tự tham chiếu vào hai sổ.
- SHA256 hai sổ, commit và kết quả Local/Cloud được lưu trong report `/data/data/com.termux/files/home/None/tmp/drawui/anchor-0.2.3-20261212T090458/report.txt`.

**Kết thúc Progress — DrawUI Next / Anchor 0.2.3.**
