# DrawUI Next — Progress

> **Document ID:** DRAWUI-PROGRESS
> **Updated:** 2026-12-13 07:25:00 +0700
> **Previous Updated field:** 2026-12-13 07:05:37 +0700
> **Session:** `gate-b-progress-20261213T002458Z`
> **Previous Session:** `drawui-progress-20261212T231135Z`
> **Repo:** `th3h3m0i-del/ten-reepo-1`
> **Branch:** `main`
> **Verified Cloud HEAD:** `f57a0b8e157da94ee7b8adbb3b8a61cacaeb3748`
> **Anchor:** `0.2.3`

## 0. Quy tắc sổ

- `Anchor.md` là nguồn chuẩn về kiến trúc; Progress chỉ ghi tiến độ và bằng chứng.
- Chỉ ghi PASS khi có kết quả đo hoặc kiểm thử cụ thể.
- Build PASS không đồng nghĩa tính năng đã triển khai.
- Không tự đổi phiên bản, thư viện hoặc kiến trúc đã duyệt.
- Không tự rollback, reset, clean, stash hoặc sửa ngoài phạm vi.
- Mọi session mới phải đo lại Git, Cloud, môi trường và source.

## 1. Cấu hình chuẩn đã duyệt

- Source: `~/ten-reepo-1/DrawUI/`
- Package: `com.bosz.drawui.next`
- Android: `minSdk=37`, `targetSdk=37`, compile API 37/minor API 2.
- Topology: 34 module Gradle (1 app + 25 core + 8 feature).
- AGP 9.5.3; Built-in Kotlin 2.5.0; Gradle Wrapper 9.9.3; KSP 2.3.15.
- Compose BOM 2026.12.00; Navigation3 1.2.2; Lifecycle 2.11.1.
- Room 3.0.3 (`androidx.room3`), AndroidSQLiteDriver/SQLite Framework.
- DataStore 1.3.0; WorkManager 2.12.0.
- OpenCV 5.1.0; ML Kit OCR bundled 16.0.1; GenAI Prompt API 1.0.0.
- Coroutines/Flow 1.11.0.
- Thiết bị mục tiêu: Xiaomi 15T Pro, Android 17/API 37, ARM64.
- Build helper: `~/ten-reepo-1/BuildDrawUI.sh`.

## 2. Git và Cloud baseline

- Cloud API tree: `f57a0b8e157da94ee7b8adbb3b8a61cacaeb3748`.
- Local/Cloud baseline tại thời điểm build: `main`, working tree sạch.
- Thay đổi source đã được đưa vào commit baseline: `DrawUI/app/build.gradle.kts`.
- SHA256 `DrawUI/app/build.gradle.kts`:
  `7fa18c3034b7938a903f5f27d4a2bb151922eec8ac831058ae84589d62c0a798`.

## 3. API source audit

Đã đọc source qua GitHub API tại commit `697df95d21af55b07a27c246708fb61e327eed55`.

- Git tree: 401 entries, 91 blobs, `truncated=false`.
- DrawUI: 87 blobs.
- Module Gradle build scripts: 34/34.
- Kotlin source: 44/44.
- Đã đọc root Gradle, settings, gradle.properties, Manifest và Wrapper properties.
- 33 Kotlin ModuleMarker.
- 10 Kotlin compile probes.
- 1 MainActivity.
- Không có source test hoặc Android resource trong cây DrawUI tại commit audit.

### Kết luận source

- Cấu trúc 34 module đã tồn tại.
- MainActivity hiện chỉ hiển thị `DrawUI foundation — dependency verification`.
- Các module nghiệp vụ hiện chủ yếu là ModuleMarker/compile probe.
- Chưa có UI điều hướng hoàn chỉnh, nghiệp vụ Build/Flow/Template, repository thực tế, hoặc tích hợp Live.
- Source audit PASS về phạm vi kiểm tra và cấu trúc; không đồng nghĩa sản phẩm đã hoàn thiện.

## 4. Build Debug — PASS

- Build session: `drawui-arm64-build-20261212T205235`.
- Lệnh: `./BuildDrawUI.sh --debug`.
- SETUP/GUARD/EXECUTE/VERIFY/REPORT: PASS.
- APK:
  `DrawUI/app/build/outputs/apk/debug/app-debug.apk`
- Kích thước: `93338905` bytes.
- SHA256:
  `9d7bfd8a64e2a79b824d8129bacdaede878232faac49619bcf2c318ed9ce9b53`
- Package: `com.bosz.drawui.next`.
- minSdk 37; targetSdk 37; versionName 0.1.0.
- ABI: chỉ `arm64-v8a`.
- ZIP alignment 16 KB: PASS.
- APK Signature v2: PASS.
- ELF native libraries: 5/5 PASS, PT_LOAD alignment 16 KB.
- Signer certificate SHA256:
  `82b6b03ebed2c81defd7120e282d3300a1c33f1b44d7ec3475e22a5096156c99`.
- Room 3/KSP compile probe: PASS ở mức biên dịch.
- Room 3 database runtime, migration và persistence: chưa kiểm chứng.

## 5. Cài đặt và runtime smoke test — PASS

- Runtime session: `drawui-ab-runtime-20261212T160321Z`.
- ADB device được ghi nhận: `192.168.1.6:5555`.
- Package đã cài và được xác nhận bằng `pm path`.
- Explicit launch MainActivity: `Status: ok`.
- PID quan sát: `8737`.
- PID ổn định trong 12/12 lần lấy mẫu.
- Activity được xác nhận ở trạng thái resumed/foreground.
- Main window phát `reportDrawFinished`.
- Logcat extraction:
  - Bytes: `123742773`.
  - SHA256: `12c910a81ab33d75c41bffd160c4da08714bea89c0fdc53bf091d1fc90b0c4c1`.
  - `TARGET_PID_LINES=212`.
  - `PACKAGE_REFERENCE_LINES=722`.
  - `TARGET_CRASH_MARKERS=0`.
  - `TARGET_RUNTIME=NO_MATCHING_CRASH_MARKER`.

**Kết luận:** Runtime smoke test PASS trong phiên đã kiểm tra. Không phát hiện crash marker khớp bộ lọc; PID và cửa sổ ứng dụng có bằng chứng hoạt động. Đây không phải bảo đảm không crash trong mọi tình huống.

Ghi chú: khoảng cách giữa Splash Screen và first window draw khoảng 38.9 giây. Chưa phân tích thêm và không kết luận nguyên nhân.

## 6. Trạng thái tổng thể

| Hạng mục | Trạng thái |
|---|---|
| Cloud source tree audit | `PASS` |
| 34 module Gradle | `PASS` về cấu trúc |
| Debug APK build | `PASS` |
| APK alignment/signature/ELF | `PASS` |
| Cài đặt và mở ứng dụng | `PASS` |
| Runtime smoke test | `PASS` trong phạm vi phiên |
| Room 3 compile probe | `PASS` |
| Room 3 runtime persistence | `UNVERIFIED` |
| UI/navigation thực tế | `NOT_IMPLEMENTED` |
| Build/Flow/Template nghiệp vụ | `NOT_IMPLEMENTED` |
| Live/ADB integration trong app | `NOT_IMPLEMENTED` |
| PNG/JSON Export | `NOT_IMPLEMENTED` |
| Hoàn thành App Foundation | `IN_PROGRESS` |

## 7. Kế hoạch build tiếp theo — theo Anchor 0.2.3

**Mục tiêu:** Hoàn thành Giai đoạn 1 — App Foundation trước khi chuyển sang Build Offline.

### Bước 1 — App composition và điều hướng

- Dựng AppGraph/composition root.
- MainActivity ghép giao diện ứng dụng thực tế.
- Navigation3 route và back stack.
- Home screen bằng Compose/Material3.
- ViewModel + StateFlow quản lý UI state.
- Không tạo nghiệp vụ Build/Flow/Template trong bước này.

### Bước 2 — Storage foundation

- Room 3 database builder với AndroidSQLiteDriver.
- Entity/DAO/repository cho dữ liệu nền tối thiểu.
- DataStore cho cấu hình ứng dụng.
- File Store cho tài sản riêng tư.
- Ghi file nguyên tử và checksum.
- Kiểm tra lưu/đọc dữ liệu thật; không fallback Room 2.

### Bước 3 — Kiểm thử và nghiệm thu Foundation

- Unit test cho model/repository/navigation state.
- Integration test tạo, lưu, đọc lại dữ liệu.
- Đóng/mở lại ứng dụng và xác nhận dữ liệu còn nguyên.
- Build Debug APK.
- Hậu kiểm package, SDK, chữ ký, ABI, ELF 16 KB và SHA256.
- Cài/chạy thử trên đúng ADB device; kiểm PID và crash.

### Điều kiện PASS Giai đoạn 1

- Mở được Home screen.
- Điều hướng hoạt động.
- Room 3 lưu/đọc được dữ liệu.
- DataStore hoạt động.
- File Store ghi/đọc đúng.
- Dữ liệu tồn tại sau khi đóng và mở lại app.
- Build, APK verification và runtime smoke test đều PASS.

### Sau khi Foundation PASS

Chuyển sang Giai đoạn 2 — Build Offline:
1. Import ảnh.
2. Analysis API và luồng phân tích.
3. Node model/editor.
4. Node Transition.
5. Save/Load Build Revision.

Chưa triển khai Live Session, Template Runner, Termux Bridge hoặc PNG Export trong build kế tiếp.

## 8. Phạm vi session cập nhật này

- Chỉ cập nhật `Progress.md`.
- Không sửa `Anchor.md`.
- Không sửa Kotlin source, Gradle build scripts hoặc APK.
- Không build lại, không cài lại ứng dụng.
- Không đổi dependency hoặc SDK.
- Git history giữ bản Progress cũ; không tạo backup trùng lặp.
- Kế hoạch tiếp theo chỉ là đề xuất, chưa phải duyệt thực thi.

## 9. Điều chỉnh quy trình build — BuildDrawUI.sh

### 9.1. Sửa sai phương pháp Gate B

- Lệnh Gate B từng được đề xuất bằng cách gọi Gradle trực tiếp (`./gradlew :app:assembleDebug`).
- Phương pháp đó không được dùng làm entry point vì repository đã có script điều phối build chuẩn.
- Quy tắc từ session `build-entrypoint-20261213T000535Z-7369`: Gate B phải gọi `./BuildDrawUI.sh --debug`.
- Không coi lệnh Gradle tự dựng trước đó là kết quả kiểm thử; Gate B chưa chạy trong session ghi nhận quy tắc này.

### 9.2. Entry point và trách nhiệm

- Entry point: `~/ten-reepo-1/BuildDrawUI.sh`.
- Chế độ Gate B: `--debug`.
- Script kiểm tra môi trường/profile, chạy `ab-doctor.sh`, gọi `ab-build.sh --project ... --verify -- :app:assembleDebug ...`, sau đó hậu kiểm APK.
- Hậu kiểm của script gồm đúng một APK, package ID, min/target SDK, ZIP alignment 16 KB, chữ ký và native ELF nếu APK có thư viện native.
- Log do script tạo trong `~/None/tmp/drawui/BuildDrawUI/`; lấy đường dẫn thực tế từ output.
- SHA256 `BuildDrawUI.sh` tại lúc ghi nhận: `37d66a981a3af9ba0305b9e96ba92d4c52544d79c7e3bcc6f1dd98f7bba85e42`.
- `bash -n BuildDrawUI.sh`: PASS tại session cập nhật quy tắc; chưa chạy `--debug`, chưa tạo APK mới, chưa cài APK.

### 9.3. Ranh giới thao tác

- Gate B tiếp theo chỉ chạy `./BuildDrawUI.sh --debug` sau khi preflight Git/Cloud và điều kiện môi trường PASS.
- Không dùng `--prepare`, `--install-test`, `--release` hoặc `--bundle` nếu chưa có duyệt riêng.
- Nếu script báo FAIL/UNKNOWN, dừng tại trạm được ghi trong output; không tự chạy Gradle thay thế, không đổi dependency/SDK và không tự retry.
- Kết quả Gate B chỉ được đánh giá theo log và hậu kiểm do script thực tế phát ra. Không suy diễn build PASS từ việc kiểm tra cú pháp script.

## 10. Sự cố bộ phân trang khi hiển thị Git diff

- Session ghi nhận: `pager-incident-20261213T001132Z-12215`.
- Runtime cập nhật hai sổ trước đó bị ngắt khi hiển thị diff: exit `137`, signal `SIGKILL`, `interrupted_by=SIGINT`.
- Output có dấu hiệu bộ phân trang (`less`) chen vào luồng hiển thị, kèm ký tự điều khiển.
- Khảo sát read-only sau sự cố: hai file còn tồn tại; `control_count=0` ở cả hai; `git diff --check` exit 0; working tree chỉ có `Anchor.md` và `Progress.md` thay đổi.
- Không có bằng chứng file chứa ký tự điều khiển hoặc dữ liệu bị hỏng. Hai file vẫn đang ở trạng thái Local modified, chưa được xác nhận post-sync tại thời điểm khảo sát.
- Biện pháp: ép các biến pager về `cat`, dùng `git --no-pager`, chỉ in thống kê diff thay vì diff đầy đủ.
- Không tự chạy lại thao tác bị ngắt nếu chưa đo lại HEAD, working tree, SHA256 và Cloud.
- Sự cố pager không liên quan đến build; Gate B chưa được chạy trong session này.

**Kết thúc Progress — DrawUI Next / Anchor 0.2.3.**

## 11. Gate B — verifier diagnosis

- Session Gate B: `gate-b-20261213T001613Z-14475`.
- Build runner session: `20261213T001615-14589`.
- Entry point: `./BuildDrawUI.sh --debug`.
- SETUP: PASS.
- GUARD + GIT: PASS; branch `main`, Local/Cloud HEAD `f57a0b8e157da94ee7b8adbb3b8a61cacaeb3748`, working tree sạch trước build.
- Gradle: `BUILD SUCCESSFUL`; 631 actionable tasks, 631 up-to-date.
- Script result: `BUILD_RESULT=PASS mode=debug`.
- APK verification trong BuildDrawUI: PASS; đúng 1 APK.
- ZIP alignment: PASS.
- Signature: PASS, APK Signature Scheme v2.
- Metadata: PASS; package `com.bosz.drawui.next`, versionCode 1, versionName 0.1.0, min/target/compile SDK 37, ABI arm64-v8a.
- Native libraries: NONE.
- APK: `DrawUI/app/build/outputs/apk/debug/app-debug.apk`.
- APK size: 93338905 bytes.
- APK SHA256: `9d7bfd8a64e2a79b824d8129bacdaede878232faac49619bcf2c318ed9ce9b53`.
- Build log: `~/None/tmp/drawui/BuildDrawUI/20261213T001615-14589/build.log`.

### 11.1. Lỗi hậu kiểm bên ngoài

- Gate B wrapper dừng ở Station 4 với thông báo đường dẫn APK không khớp.
- Nguyên nhân: so sánh chuỗi đường dẫn tuyệt đối từ log với đường dẫn tương đối từ `find`, không chuẩn hóa cùng dạng trước khi so sánh.
- Read-only audit sau đó xác nhận `realpath` hai đường dẫn giống nhau.
- Điều kiện grep exact `BUILD_RESULT=PASS` cũng không khớp log thực tế `BUILD_RESULT=PASS mode=debug`; lần kiểm tra tiếp theo phải kiểm tra đúng toàn dòng hoặc regex neo.
- Không có bằng chứng APK sai đường dẫn hoặc sai nội dung.

### 11.2. Giới hạn kết luận

- APK có MTIME `2026-12-12 20:53:08 +0700`, sớm hơn phiên Gate B.
- Gradle báo toàn bộ 631 tác vụ up-to-date.
- Vì vậy, phiên này xác nhận build invocation thành công và APK hiện có qua hậu kiểm; không khẳng định APK đã được biên dịch mới trong phiên này.
- APK hash và metadata khớp log BuildDrawUI.

### 11.3. Read-only audit sau Gate B

- Repo realpath đúng; branch `main`.
- Local HEAD và Cloud `refs/heads/main` cùng là `f57a0b8e157da94ee7b8adbb3b8a61cacaeb3748`.
- Working tree sạch; `git diff --check` PASS; không có changed path.
- APK realpath, kích thước và SHA256 khớp log.
- Bốn root numeric path được kiểm tra đều MISSING; không có bằng chứng dữ liệu bị mất.
- SDK platform/build-tools/NDK không có bằng chứng bị thay đổi trong lần audit.
- Audit chỉ đọc; không build, không sync, không sửa source.

### 11.4. Kết luận session

- BuildDrawUI invocation và artifact verification: PASS theo log.
- Gate B wrapper: FAIL tại phép so sánh đường dẫn; lỗi thuộc logic hậu kiểm bên ngoài.
- Source/Git/Cloud sau audit: sạch và khớp.
- Không cài APK, không provision SDK, không sửa source hoặc Anchor.
- Lần chạy Gate B tiếp theo phải sửa phép chuẩn hóa realpath và điều kiện kiểm tra BUILD_RESULT trước khi đánh giá toàn bộ Gate B.

**Kết thúc ghi nhận Gate B verifier diagnosis.**
