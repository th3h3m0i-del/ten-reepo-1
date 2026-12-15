# DrawUI Next — Progress

> **Document ID:** DRAWUI-PROGRESS
> **Updated:** 2026-12-13 08:15:28 +0700
> **Previous Updated field:** 2026-12-13 07:25:00 +0700
> **Session:** `app-foundation-plan-20261213T011522Z`
> **Previous Session:** `gate-b-progress-20261213T002458Z`
> **Repo:** `th3h3m0i-del/ten-reepo-1`
> **Branch:** `main`
> **Verified Cloud HEAD:** `54a94210f87224153a61450d06542b55fdd22d9f`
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

## 12. Giai đoạn 1 — App Foundation (APPROVED)

- Quyết định: người dùng đã duyệt kế hoạch App Foundation ngày 2026-12-13 08:15:28 +0700.
- Anchor kiến trúc áp dụng: revision 0.2.3; không mở khóa hoặc thay đổi kiến trúc/dependency.
- Cloud baseline dùng để lập kế hoạch: `54a94210f87224153a61450d06542b55fdd22d9f` trên `main`.
- Figma nguồn UI đã duyệt: `https://www.figma.com/design/c0i10G7ckZ0Xa7FPaHzp62`.
- Figma read-only inventory: 3 trang (Foundations, Components, Screens & Prototype), 14 màn hình chính, 2 Live mini overlays, 38 prototype interactions; 17 semantic color variables, 17 primitive color variables, 19 metric/motion variables và 9 text styles.
- Kế hoạch này là phạm vi thực hiện theo cổng; không có thay đổi source ứng dụng trong session cập nhật sổ.

### 12.1. Chặng 0 — Preflight Local ⇄ Cloud và toolchain (đã chạy trong session này)

- Session: `app-foundation-plan-20261213T011522Z`.
- Repo realpath: `/data/data/com.termux/files/home/ten-reepo-1`; branch `main`; baseline HEAD Local/Cloud: `54a94210f87224153a61450d06542b55fdd22d9f`.
- Pre-sync `giit sync ten-reepo-1:main --pull --track-new`: PASS; HEAD sau đồng bộ giữ nguyên baseline.
- Git inventory: 87 file trong DrawUI; 44 Kotlin; 34 module build scripts; 34 include entries; 33 ModuleMarker; 10 compile probes; 0 file test.
- MainActivity hiện là dependency-verification placeholder; không có Home Screen hoặc Navigation Host thực tế trong source baseline.
- `./BuildDrawUI.sh --check`: PASS; log kiểm tra: `~/None/tmp/drawui/app-foundation/app-foundation-plan-20261213T011522Z/build-check.log`.
- Android release/API/ABI: `17` / `37` / `arm64-v8a`.
- Audit chỉ đọc ngoài phần cập nhật Progress; không build APK, không cài APK, không tải/cài SDK, không sửa Anchor hoặc source.

### 12.2. Chặng 1 — App composition, Home và Navigation

**Mục tiêu:** đưa ứng dụng từ màn kiểm tra dependency thành khung ứng dụng điều hướng thực tế, khớp Figma đã duyệt.

**Phạm vi dự kiến:**
- `DrawUI/app/src/main/java/com/bosz/drawui/next/MainActivity.kt`: thay màn placeholder bằng AppGraph/Compose entry.
- `DrawUI/app/src/main/java/com/bosz/drawui/next/AppGraph.kt`: tạo composition root, nối Theme và Navigation Host.
- `DrawUI/core/navigation/`: tạo Route/NavKey và Navigation3 Host, quản lý Back Stack.
- `DrawUI/core/designsystem/`: tạo DrawUI Theme, semantic colors, typography Inter và component dùng chung (Button, Workspace Card, Status Pill) theo Figma.
- `DrawUI/feature/home/`: tạo HomeScreen, HomeUiState và HomeViewModel dùng StateFlow.
- Các destination ngoài Home ở chặng này chỉ cần route/placeholder đủ để xác minh điều hướng; chưa triển khai nghiệp vụ Build, Flow, Template hoặc quyền Android thật.

**Tiêu chí PASS:** Home hiển thị đúng cấu trúc, màu, typography và component theo Figma; ba Workspace Card và lối tắt quyền điều hướng đúng route; Back Stack/GO_BACK hoạt động; không có logic nghiệp vụ ngoài phạm vi.

### 12.3. Chặng 2 — Storage Foundation

**Mục tiêu:** tạo nền lưu trữ local-first có thể lưu, đóng ứng dụng, mở lại và khôi phục dữ liệu đúng.

**Phạm vi dự kiến:**
- `core:model`: các kiểu dữ liệu nền tối thiểu theo Anchor.
- `core:domain`: Repository contracts và Use Cases; UI không gọi DAO trực tiếp.
- `core:database`: Room 3.0.3 Database, Entity, DAO, migration và schema; dùng AndroidSQLiteDriver/SQLite Framework.
- `core:datastore`: DataStore Preferences và luồng đọc/ghi cấu hình.
- `core:filesystem`: File Store, checksum và atomic write.
- `core:data`: repository implementation nối Domain với Database/DataStore/File Store.

**Ranh giới:** chỉ dùng Room 3.0.3; không fallback Room 2; không tự đổi dependency/SDK. Trước khi viết implementation phải xác minh API Room3/compiler/driver bằng probe phù hợp; lỗi tương thích thì dừng tại module lỗi.

**Tiêu chí PASS:** tạo/lưu/đọc dữ liệu thật; kiểm tra transaction/migration phù hợp schema; DataStore lưu/đọc cấu hình; File Store ghi nguyên tử và checksum đúng; dữ liệu tồn tại sau khi đóng và mở lại app.

### 12.4. Chặng 3 — Test, Build và nghiệm thu Foundation

**Phạm vi:**
- Bổ sung test source và test dependencies chỉ khi khảo sát module cho thấy còn thiếu; unit test cho model/repository/navigation state.
- Integration test cho tạo/lưu/đọc dữ liệu; kiểm tra persistence sau vòng đời ứng dụng.
- So sánh Home với Figma; kiểm tra typography, spacing, vùng chạm, cắt chữ và component.
- Build bằng entry point duy nhất `./BuildDrawUI.sh --debug`; không gọi Gradle trực tiếp.
- Hậu kiểm APK: số lượng, package, min/target/compile SDK, ZIP alignment 16 KB, chữ ký, ABI, ELF và SHA256.
- Runtime smoke test trên đúng ADB endpoint đã đo; cài APK chỉ sau duyệt riêng cho bước cài đặt.

**Tiêu chí PASS Giai đoạn 1:** Home và Navigation PASS; Room3/DataStore/File Store PASS; dữ liệu sống qua đóng/mở app; unit/integration tests PASS; BuildDrawUI và APK verification PASS; runtime smoke test PASS trong phạm vi đo.

### 12.5. Phạm vi loại trừ và luật chuyển chặng

- Không triển khai Build Offline nghiệp vụ, Analysis, Node Editor hoặc Node Transition trong Giai đoạn 1.
- Không triển khai Live/ADB/Termux Bridge, Template Runner, PNG/JSON Export.
- Không sửa thiết kế Figma; không đổi Anchor revision, 34-module topology, package, SDK hoặc dependency đã khóa.
- Không cài APK, không provision SDK và không tự cài thêm công cụ nếu chưa duyệt.
- Mỗi chặng phải có bằng chứng PASS mới chuyển sang chặng tiếp theo; FAIL/UNKNOWN thì dừng đúng chặng, giữ nguyên hiện trạng và báo cáo.
- Chặng 0 đã PASS trong session này; Chặng 1–3 mới là kế hoạch đã duyệt, chưa được thực thi.

**Kết thúc kế hoạch Giai đoạn 1 — App Foundation.**

---

## 13. CURRENT PROGRESS — P2.1 PASS

### 13.1. Git và Cloud baseline

- Repository: `th3h3m0i-del/ten-reepo-1`.
- Branch: `main`.
- Local HEAD và Cloud HEAD tại mốc cập nhật: `7fdf78eb377b227a59748360fe92f2e1fbfdc27b`.
- Local và Cloud cùng một commit tại thời điểm xác minh.
- Working tree sạch trước khi cập nhật sổ.
- Anchor giữ nguyên revision `0.2.3`.
- Mục này là mốc trạng thái mới nhất; các mục lịch sử phía trên vẫn được giữ nguyên.

### 13.2. App Foundation — trạng thái mã nguồn

Các thành phần nền tảng đã có trong source:

- `MainActivity.kt`: điểm vào ứng dụng Compose.
- `AppGraph.kt`: cấu trúc điều hướng và back stack Navigation3.
- `DrawUiDestination.kt`: khai báo các destination.
- `DrawUiTheme.kt`: cấu hình giao diện Material.
- `DrawUiComponents.kt`: thành phần giao diện dùng chung.
- `HomeScreen.kt`: màn hình Home và các điểm điều hướng.
- `HomeUiState.kt`: trạng thái giao diện Home.
- `HomeViewModel.kt`: ViewModel và StateFlow.

Kết luận phạm vi:

- App Composition: IMPLEMENTED.
- Home UI: IMPLEMENTED.
- Navigation3 và cấu trúc Back Stack: IMPLEMENTED trong source.
- Các màn hình chức năng hiện vẫn là placeholder.
- Logic nghiệp vụ Target App Picker: NOT IMPLEMENTED.
- Storage Foundation: NOT IMPLEMENTED.
- Unit/Integration Tests: NOT VERIFIED.
- Build và nghiệm thu toàn bộ tính năng: NOT COMPLETED.
- App Foundation: IN_PROGRESS.

### 13.3. Runtime verification — P2.1

**P2.1: PASS**

Bằng chứng đã ghi nhận:

- Nút `SELECT TARGET APP` có vùng bấm và phần tử cha có thể tương tác.
- Thao tác CTA mở được màn hình Target App Picker.
- Màn hình Picker được xác nhận đã hiển thị trên thiết bị thử nghiệm.

Phạm vi PASS chỉ bao gồm luồng mở Picker từ Home. Không suy rộng kết quả này thành việc hoàn thiện logic chọn ứng dụng hoặc toàn bộ App Foundation.

### 13.4. Môi trường thiết bị tại lần khảo sát gần nhất

- Thiết bị: Xiaomi `2506BPN68G`.
- Android: 17 / API 37.
- Termux: `0.118.3`.
- Git: `2.56.1`.
- Java: `21.0.13.1`.
- Gradle: `9.9.3`.
- ADB: `37.0.0p1`.
- ADB ghi nhận một thiết bị kết nối ở trạng thái `device`.
- Python và Tesseract có executable; việc tồn tại executable không tự chứng minh toàn bộ chức năng xử lý ảnh/OCR đã hoạt động.

Đây là số liệu tại lần khảo sát đã ghi nhận, không thay thế phép đo môi trường ở phiên tiếp theo.

### 13.5. Trạng thái các chặng

| Hạng mục | Trạng thái |
|---|---|
| App Composition / Home / Navigation3 | IMPLEMENTED |
| P2.1 — mở Target App Picker từ Home | PASS |
| Logic nghiệp vụ Target App Picker | NOT IMPLEMENTED |
| Storage Foundation | NOT STARTED |
| Unit/Integration Tests | NOT VERIFIED |
| Nghiệm thu toàn bộ App Foundation | IN_PROGRESS |

### 13.6. Quy tắc chuyển chặng

- Giữ nguyên kiến trúc đã duyệt trong Anchor.
- Không coi source đã có là bằng chứng runtime đã nghiệm thu.
- Không coi một phép thử PASS là PASS cho toàn bộ tính năng.
- Chỉ chuyển chặng khi các tiêu chí nghiệm thu của chặng hiện tại có bằng chứng PASS.
- Không tự sửa source, thay dependency, build, cài APK hoặc thay đổi phạm vi khi chưa có phê duyệt.

### 13.7. Phạm vi cập nhật của phiên này

- Chỉ cập nhật `Progress.md`.
- Không chỉnh sửa `Anchor.md`.
- Không chỉnh sửa source Kotlin, Gradle, cấu hình build hoặc APK.
- Không xóa lịch sử tiến độ trước đó.
- Không tự thay đổi kiến trúc hoặc phạm vi đã duyệt.


---

## 14. Cập nhật 2026-12-14 08:47:24 +0700 — Dọn `~/DrawUI` cũ & Đồng bộ `Anchor.md` (PASS)

- **Session:** `task1_cleanup_anchor_20261214_084723_10643`
- **Chế độ vận hành session:** Thuần local (không truy cập Cloud/remote); dùng Git local tại `~/ten-reepo-1` để verify diff, cập nhật `Progress.md` và auto-commit local sau mỗi task đạt `PASS`.

### 14.1. Việc hoàn thành & bằng chứng
- Đã xóa hẳn thư mục `~/DrawUI` cũ (`/data/data/com.termux/files/home/DrawUI`, trước xóa: `1.1G`, Git local sạch `main @ 4426600`); hậu kiểm xác nhận không còn tồn tại trong `~/`.
- Đã đồng bộ `Anchor.md` (7 điểm patch nguyên tử, giữ nguyên kiến trúc khóa `0.2.3`):
  - Gỡ các quy tắc cấm đọc/sửa/xóa/di chuyển `DrawUI` cũ (Mục 1.4, Mục 14.5, Mục 18.4).
  - Sửa toàn bộ đường dẫn build helper cũ (`~/None/active/DrawUI/artifacts/build.sh`) sang `~/ten-reepo-1/BuildDrawUI.sh` (bảng Mục 14, Mục 14.5, D-41, Mục 18.5, Mục 19).
- Hậu kiểm độc lập:
  - `0` tham chiếu còn sót tới `None/active/DrawUI/artifacts/build.sh` trong `Anchor.md`.
  - `0` quy tắc cấm đụng `DrawUI` cũ còn sót trong `Anchor.md`.
  - `6` vị trí khớp `~/ten-reepo-1/BuildDrawUI.sh` trong `Anchor.md`.
  - `control_count=0`, `git diff --check` PASS, không chạm source `DrawUI/` hay `~/None/tmp/drawui`.

### 14.2. Việc tiếp theo
- **Task 2 (Pha A đợt 2 — Khảo sát sâu local, read-only):** đọc 8 file Kotlin Chặng 1, bù `:feature:build`, đọc 6 module Storage (`model`, `domain`, `database`, `datastore`, `filesystem`, `data`) và chạy `./BuildDrawUI.sh --check` để chốt Cổng A trước khi thi công tiếp App Foundation.

---

## 15. Cập nhật 2026-12-14 10:56:09 +0700 — Task 3B: Storage Foundation Core (PASS)

- **Session:** `task3b_fix2_core_data_20261214_105525_29836` (hoàn tất sau 2 lượt vá tập trung: named argument `produceFile = fileProvider` tại `DrawUiPreferencesStore.kt:85`; `api("androidx.room3:room3-runtime:3.0.3")` tại `core/database/build.gradle.kts` và biến local tránh cross-module smart-cast trong `StorageMappers.kt`).
- **Phạm vi hoàn thành (Chặng 2A — 7 module Storage Core):**
  - `core:common`: `AppResult`, `AppError`, `IdGenerator`, `AppClock`, `DispatcherProvider` (thêm `kotlinx-coroutines-core:1.11.0`).
  - `core:model`: bộ domain models cốt lõi theo Anchor §3 (`Workspace`, `BuildDocument`, `BuildRevision`, `ScreenSnapshot`, `ScreenGeometry`, `UiNode`, `NodeBounds`, `NodeTransition`, `FlowDocument`, `FlowScreen`, `FlowEdge`, `TemplateDocument`, `TemplateStep`, `ExecutionSession`, `ActionRecord`, `AssetMetadata`, `AppSettings`, `WorkspaceCounts`, `WorkspaceOverview`, `StorageIntegrityReport`).
  - `core:domain`: 7 Repository ports (`Workspace`, `Asset`, `Build`, `Flow`, `Template`, `Session`, `Settings`) + 5 Use Cases (`EnsureActiveWorkspaceUseCase`, `RecoverInterruptedSessionsUseCase`, `ObserveWorkspaceOverviewUseCase`, `CreateBuildSnapshotUseCase`, `AuditWorkspaceStorageUseCase`).
  - `core:database`: **Room `3.0.3`** (`androidx.room3`, `0` tham chiếu Room 2) với `DrawUiDatabase` (`version=1`, `exportSchema=true`), **14 bảng** + 7 DAO + `AndroidSQLiteDriver` qua `sqlite-framework:2.7.1`; KSP `2.3.15` đã sinh `DrawUiDatabase_Impl.kt` cùng 7 `*_Impl.kt` DAO và xuất schema JSON tại `DrawUI/core/database/schemas/com.bosz.drawui.core.database.DrawUiDatabase/1.json`.
  - `core:datastore`: `DrawUiPreferencesStore` trên DataStore Preferences `1.3.0`.
  - `core:filesystem`: `LocalAssetFileStore` chuẩn cây §11.2 (`files/workspaces/<id>/...`, `files/cache/`), ghi nguyên tử 2 giai đoạn + `fsync` + SHA-256 + kiểm toàn vẹn/phát hiện file mồ côi không tự xóa (§11.3–11.4).
  - `core:data`: mappers Entity ↔ Model, 7 Repository implementations (ghi 2 giai đoạn FileStore → Room3 transaction) và `DrawUiStorageContainer`.
- **Bằng chứng kiểm chứng (Gate B):**
  - Entry point: `./BuildDrawUI.sh --debug` → `BUILD_RESULT=PASS mode=debug` (log: `/data/data/com.termux/files/home/None/tmp/drawui/BuildDrawUI/20261214T035525-29904/build.log`).
  - Hậu kiểm APK (`com.bosz.drawui.next`, `minSdk=37`, `targetSdk=37`, `zipalign -P 16`, `apksigner`, `ELF 16KB`): PASS.
  - APK SHA256: `2a92b6be47b778385816402ed5f6d32dbae3392d49f2b6afc347c72dc4878fc4`.
  - Không thay đổi phiên bản dependency/SDK, không tạo `local.properties`, không cài APK lên thiết bị trong phiên này.

### 15.1. Trạng thái sau Task 3B & Việc tiếp theo
- Storage Core (7 module + Room 3.0.3 schema 14 bảng + build Debug 34 module): **IMPLEMENTED & BUILD PASS** (chưa nối vào `app`/`Home` và chưa chạy runtime persistence test).
- **Task 3C (tiếp theo):** Tạo `DrawUiApplication` giữ `DrawUiStorageContainer`, chạy khởi tạo Workspace mặc định + `RecoverInterruptedSessionsUseCase`, nối `HomeViewModel` hiển thị dữ liệu thật từ Storage, vá `safeDrawingPadding()` trên Android 17 và bổ sung JVM Unit Tests (`junit:4.13.2` + `runBlocking`).
- **Task 4 (sau 3C, duyệt riêng trước khi cài):** `./BuildDrawUI.sh --install-test` trên `192.168.1.90:5555` xác minh runtime persistence sau `force-stop` và `0` crash.

---

## 16. Cập nhật 2026-12-14 11:03:13 +0700 — Task 3C: App & Home Storage Wiring + Android 17 Edge-to-Edge (PASS)

- **Session:** `task3c_app_home_wiring_20261214_110231_32710`
- **Phạm vi hoàn thành (Chặng 2B — nối Storage vào `app` và `feature:home`):**
  - `DrawUiApplication.kt` + `AndroidManifest.xml` (`android:name=".DrawUiApplication"`): giữ `DrawUiStorageContainer` ở cấp Application (không giữ state nghiệp vụ trong Activity theo Anchor §2.2); khi mở app tự chạy `RecoverInterruptedSessionsUseCase` (`RUNNING → INTERRUPTED` theo §11.4) và `EnsureActiveWorkspaceUseCase` trên `Dispatchers.IO`.
  - `MainActivity.kt` & `AppGraph.kt`: truyền `storageContainer` vào `DrawUiApp`, khởi tạo `HomeViewModel.factory(storageContainer.observeWorkspaceOverviewUseCase)` qua `remember`, giữ nguyên 6 route Navigation3 + `GO_BACK`, bổ sung `safeDrawingPadding()` cho `PlaceholderDestination`.
  - `feature:home` (`build.gradle.kts`, `HomeUiState.kt`, `HomeViewModel.kt`, `HomeScreen.kt`): chỉ phụ thuộc `core:common` + `core:domain` + `core:model` (không đụng DAO/Database/FileStore trực tiếp); quan sát `ObserveWorkspaceOverviewUseCase()` qua `StateFlow`, hiển thị trạng thái `STORAGE READY`, tên Workspace đang mở, số lượng Build/Flow/Template thật từ Room 3 (`SCREEN · N`, `GRAPH · N`, `REUSE · N`), giữ nguyên nút `SELECT TARGET APP` (P2.1) và thêm `safeDrawingPadding()` tránh status bar Android 17 đè chữ.
- **Bằng chứng kiểm chứng (Gate B):**
  - Ranh giới phụ thuộc `feature:home` (§4.3): PASS (`0` import `database`/`datastore`/`filesystem`/`data`).
  - Entry point: `./BuildDrawUI.sh --debug` → `BUILD_RESULT=PASS mode=debug` (log: `/data/data/com.termux/files/home/None/tmp/drawui/BuildDrawUI/20261214T040232-32750/build.log`).
  - Hậu kiểm APK (`com.bosz.drawui.next`, `minSdk=37`, `targetSdk=37`, `zipalign -P 16`, `apksigner` V2): PASS.
  - APK SHA256: `c83bc57fea03287ea3dc1b34c75c1de0a587bb237841026e3f8143fcbad4f9df`.
  - Không thay đổi phiên bản dependency/SDK, không tạo `local.properties`, không cài APK lên thiết bị trong phiên này.

### 16.1. Trạng thái sau Task 3C & Việc tiếp theo
- Storage Foundation (`Chặng 2` — Core + App/Home wiring): **IMPLEMENTED & BUILD PASS** (runtime persistence trên thiết bị thật vẫn `UNVERIFIED` cho tới Task 4).
- **Task 3D (tiếp theo):** Viết & chạy JVM Unit Tests offline cho `core:navigation`, `core:model`, `core:filesystem` và `core:domain`.
- **Task 4 (sau 3D, duyệt riêng trước khi cài):** `./BuildDrawUI.sh --install-test` trên `192.168.1.90:5555` xác minh runtime persistence sau `force-stop` và `0` crash.

---

## 17. Cập nhật 2026-12-14 14:22:55 +0700 — Task 3D: Offline JVM Unit Tests (PASS)

- **Session:** `task3d_fix3_tests_20261214_142156_15256` (hoàn tất sau khi đồng bộ `compose-bom:2026.12.00`, `testImplementation("androidx.activity:activity-compose:1.13.0")` và `testImplementation("androidx.core:core:1.19.1")` khớp cache local cho `core:navigation`, đồng thời khôi phục dòng khai báo generic `countsByWorkspace` trong `StorageUseCasesTest.kt`).
- **Phạm vi hoàn thành (Chặng 3A — JVM Unit Tests thuần offline):**
  - Thêm `testImplementation("junit:junit:4.13.2")` (dùng cache local có sẵn kèm `hamcrest-core:1.3`, chạy `--offline`, không tải mạng) vào 4 module lõi: `core:navigation`, `core:model`, `core:filesystem`, `core:domain`.
  - Tạo 4 bộ unit test:
    - `DrawUiDestinationTest.kt` (unique/non-blank `storageKey`, round-trip `fromStorageKey`, fallback về `Home`).
    - `StorageModelsTest.kt` (`ScreenGeometry.isValid`, `NodeBounds`, `StorageIntegrityReport.isHealthy`, `AssetCategory` dirs & schema version).
    - `LocalAssetFileStoreTest.kt` (đủ 7 thư mục con §11.2 + `cache`, `writeAtomic` + `readVerified` + SHA-256, bảo vệ `immutable`, bắt sửa trộm/mất file, chặn path traversal, phát hiện file mồ côi không tự xóa).
    - `StorageUseCasesTest.kt` (`EnsureActiveWorkspaceUseCase`, `RecoverInterruptedSessionsUseCase`, `ObserveWorkspaceOverviewUseCase`, `CreateBuildSnapshotUseCase`, `AuditWorkspaceStorageUseCase`).
- **Bằng chứng kiểm chứng (JUnit XML + Gate B):**
  - Lệnh test: `ab-build.sh --project DrawUI -- :core:navigation:testDebugUnitTest :core:model:testDebugUnitTest :core:filesystem:testDebugUnitTest :core:domain:testDebugUnitTest --offline --no-daemon --console=plain` → `GRADLE_BUILD=PASS`.
  - `MODULE=core/navigation tests=3 failures=0 errors=0 skipped=0 suites=TEST-com.bosz.drawui.core.navigation.DrawUiDestinationTest.xml(t=3,f=0,e=0,s=0)`
  - `MODULE=core/model tests=4 failures=0 errors=0 skipped=0 suites=TEST-com.bosz.drawui.core.model.StorageModelsTest.xml(t=4,f=0,e=0,s=0)`
  - `MODULE=core/filesystem tests=6 failures=0 errors=0 skipped=0 suites=TEST-com.bosz.drawui.core.filesystem.LocalAssetFileStoreTest.xml(t=6,f=0,e=0,s=0)`
  - `MODULE=core/domain tests=5 failures=0 errors=0 skipped=0 suites=TEST-com.bosz.drawui.core.domain.StorageUseCasesTest.xml(t=5,f=0,e=0,s=0)`
  - `TOTAL_TESTS=18 FAILURES=0 ERRORS=0 SKIPPED=0`
  - Gate B entry point: `./BuildDrawUI.sh --debug` → `BUILD_RESULT=PASS mode=debug` (log: `/data/data/com.termux/files/home/None/tmp/drawui/BuildDrawUI/20261214T072228-15858/build.log`).
  - APK SHA256: `c83bc57fea03287ea3dc1b34c75c1de0a587bb237841026e3f8143fcbad4f9df`.
  - Không thay đổi phiên bản dependency/SDK chính, không tạo `local.properties`, không cài APK lên thiết bị trong phiên này.

### 17.1. Trạng thái sau Task 3D & Việc tiếp theo
- Unit Tests (4 module lõi — navigation, model, filesystem, domain): **PASS (offline)**.
- **Task 4 (Chặng 3B — duyệt riêng trước khi cài):** Chạy `./BuildDrawUI.sh --install-test` lên `192.168.1.90:5555`, xác minh mở app `PID` sống + `0` crash + log `DrawUiBootstrap` + UI Home không bị thanh trạng thái Android 17 đè + persistence Room 3 / DataStore / Workspace qua `force-stop` để chốt `PASS` toàn bộ Giai đoạn 1 — App Foundation.

---

## 18. Cập nhật 2026-12-14 14:44:29 +0700 — Task 4: Runtime Acceptance & Persistence trên thiết bị thật — Giai đoạn 1 App Foundation (PASS)

- **Session:** `task4_fix_runtime_acceptance_20261214_144342_22906`
- **Thiết bị & Endpoint kiểm chứng:** `2506BPN68G`, Android `17` / API `37`, ABI `arm64-v8a`, ADB endpoint `192.168.1.90:5555` (duy nhất 1 device `:5555`).
- **Bằng chứng Cổng D — Cài đặt & Khởi chạy (`./BuildDrawUI.sh --install-test`):**
  - `RUNTIME_RESULT=PASS`, `BUILD_RESULT=PASS mode=install-test` (log: `/data/data/com.termux/files/home/None/tmp/drawui/BuildDrawUI/20261214T074343-23009/build.log`).
  - Package: `com.bosz.drawui.next`, `minSdk=37`, `targetSdk=37`, `arm64-v8a`, APK SHA256: `c83bc57fea03287ea3dc1b34c75c1de0a587bb237841026e3f8143fcbad4f9df`.
  - Run 1 PID: `13552`; `0` crash trong crash buffer.
- **Bằng chứng Cổng E nền — Storage Foundation thật trên Android 17 (Room `3.0.3` + DataStore `1.3.0` + FileStore):**
  - Log `DrawUiBootstrap` Run 1: `Recovered interrupted sessions` và `Active workspace ready: id=ws_7dc7055c-7c27-4b7a-9304-65c80748c33d`.
  - Kiểm tra app-private storage qua `run-as com.bosz.drawui.next`:
    - `databases/drawui_next.db` tồn tại và khác rỗng (`Room 3.0.3` + `AndroidSQLiteDriver`).
    - `files/datastore/drawui_settings.preferences_pb` tồn tại và khác rỗng (`DataStore 1.3.0`).
    - `files/workspaces/ws_7dc7055c-7c27-4b7a-9304-65c80748c33d/` có đủ 7 thư mục con theo Anchor §11.2 (`builds`, `flows`, `templates`, `snapshots`, `overlays`, `exports`, `manifests`) và `files/cache/`.
- **Bằng chứng UI Home, Edge-to-Edge & Điều hướng (P2.1 + `GO_BACK`):**
  - Home hiển thị `DRAWUI` tại `[72,412][386,507]` (dưới thanh trạng thái, `safeDrawingPadding()` có hiệu lực), pill `STORAGE READY`, nhãn `WORKSPACE: Default Workspace`, CTA `SELECT TARGET APP`.
  - Tap `SELECT TARGET APP` mở đúng `Target App Picker` (P2.1 PASS); tap `← BACK` quay đúng về Home (`GO_BACK` PASS).
- **Bằng chứng Persistence qua đóng/mở lạnh (`am force-stop`):**
  - `am force-stop com.bosz.drawui.next` → xác nhận hết PID → mở lại `MainActivity` (`Status: ok`, Run 2 PID: `14491` != `13552`, `0` crash).
  - Run 2 mở lại đúng `workspaceId=ws_7dc7055c-7c27-4b7a-9304-65c80748c33d` (khớp 100% Run 1), số thư mục trong `files/workspaces/` giữ nguyên `1` (không tạo trùng lặp).

### 18.1. Chốt nghiệm thu Giai đoạn 1 — App Foundation
| Hạng mục Giai đoạn 1 | Trạng thái |
|---|---|
| App Composition / Home / Navigation3 + `GO_BACK` + Edge-to-Edge | **PASS** |
| Storage Foundation Core (Room `3.0.3` 14 bảng + DataStore `1.3.0` + FileStore 2-phase) | **PASS** |
| JVM Unit Tests offline (`core:navigation`, `core:model`, `core:filesystem`, `core:domain`) | **PASS (18/18, 0 fail)** |
| Gate B Build Debug & APK Verification (`./BuildDrawUI.sh --debug`) | **PASS** |
| Gate D/E Runtime Smoke & Cold-Restart Persistence trên thiết bị thật Android 17 | **PASS** |
| **Tổng kết Giai đoạn 1 — App Foundation** | **PASS** |

- **Phạm vi chưa triển khai (thuộc các giai đoạn sau theo Anchor §16 & Progress §12.5):** Logic nghiệp vụ Target App Picker, Build Offline / Node Editor, Analysis (Accessibility/Vision/OCR/GenAI), Flow Graph, Template Runner, Live Session / Overlay / Termux-ADB Bridge, PNG/JSON Export.

---

## 19. Cập nhật 2026-12-14 17:07:56 +0700 — Task 5B (Giai đoạn 2 — Lát 2A): Target App Picker thật, Build Vault & Import Snapshot Offline (PASS)

- **Session:** `task5b_stage2a_picker_vault_20261214_170637_19964`
- **Phạm vi hoàn thành (Giai đoạn 2 — Lát 2A):**
  - `core:navigation`: bổ sung route `DrawUiDestination.BuildEditor(val buildId: String)` (`storageKey = "build-editor:<id>"`, bảo tồn qua `rememberSaveable`, fallback an toàn về `Home` khi ID rỗng) và mở rộng `DrawUiDestinationTest`.
  - `core:model`: thêm `InstalledAppInfo` và `BuildDetail` (`OfflineWorkflowModels.kt`), không thay đổi schema Room `3.0.3` v1.
  - `core:domain` + `core:data`: mở rộng `AssetRepository.getSnapshot(snapshotId)` trên `AssetDao` sẵn có; bổ sung 3 Use Cases (`SetSelectedTargetPackageUseCase` đồng bộ DataStore + Workspace đang mở, `ObserveActiveWorkspaceBuildsUseCase`, `GetBuildDetailUseCase`), nối vào `DrawUiStorageContainer` và thêm `OfflineWorkflowUseCasesTest`.
  - `feature:vault`: gỡ `:core:data` khỏi `build.gradle.kts` đúng ranh giới Anchor §4.3; triển khai:
    - `InstalledAppCatalog` + `TargetAppPickerViewModel` + `TargetAppPickerScreen` (liệt kê app launcher qua `PackageManager.ResolveInfoFlags`, bộ lọc tìm kiếm, nhập/lưu package thủ công, xóa lựa chọn, giữ tiêu đề `Target App Picker` và `← BACK` tương thích P2.1).
    - `SnapshotImageDecoder` (đọc ảnh bounded ≤25 MB qua `OpenDocument`, đo kích thước `inJustDecodeBounds=true` an toàn RAM) + `BuildVaultViewModel` + `BuildVaultScreen` (danh sách `BuildDocument` thật từ Room 3, nút `IMPORT SCREENSHOT` lưu nguyên tử 2 giai đoạn FileStore SHA-256 + Room 3).
  - `app`: bổ sung `<queries>` (`ACTION_MAIN` + `CATEGORY_LAUNCHER`) vào `AndroidManifest.xml` (không dùng `QUERY_ALL_PACKAGES`), nối `TargetAppPickerScreen`, `BuildVaultScreen` và màn handoff `BuildEditorHandoffDestination` vào `AppGraph.kt`.
- **Bằng chứng kiểm chứng (Offline Unit Tests + Gate B):**
  - Ranh giới phụ thuộc `feature:vault` (§4.3): PASS (`0` tham chiếu `core:data`/`database`/`datastore`/`filesystem`); Room 3 schema `1.json` giữ nguyên.
  - Offline JVM Unit Tests (`ab-build.sh --offline`): `GRADLE_BUILD=PASS`.
  - `MODULE=core/navigation tests=5 failures=0 errors=0 skipped=0 suites=TEST-com.bosz.drawui.core.navigation.DrawUiDestinationTest.xml(t=5,f=0,e=0,s=0)`
  - `MODULE=core/model tests=4 failures=0 errors=0 skipped=0 suites=TEST-com.bosz.drawui.core.model.StorageModelsTest.xml(t=4,f=0,e=0,s=0)`
  - `MODULE=core/filesystem tests=6 failures=0 errors=0 skipped=0 suites=TEST-com.bosz.drawui.core.filesystem.LocalAssetFileStoreTest.xml(t=6,f=0,e=0,s=0)`
  - `MODULE=core/domain tests=8 failures=0 errors=0 skipped=0 suites=TEST-com.bosz.drawui.core.domain.OfflineWorkflowUseCasesTest.xml(t=3,f=0,e=0,s=0);TEST-com.bosz.drawui.core.domain.StorageUseCasesTest.xml(t=5,f=0,e=0,s=0)`
  - `TOTAL_TESTS=23 FAILURES=0 ERRORS=0 SKIPPED=0`
  - Gate B entry point: `./BuildDrawUI.sh --debug` → `BUILD_RESULT=PASS mode=debug` (log: `/data/data/com.termux/files/home/None/tmp/drawui/BuildDrawUI/20261214T100712-20550/build.log`).
  - APK SHA256: `e812c553858c6c4829b23a5edcb9aa1bd24fe8cdff4367b5c6eefdfe4f13119d`.
  - Thuần local (không tải mạng, không tạo `local.properties`, không cài APK trong phiên này).

### 19.1. Trạng thái Giai đoạn 2 & Việc tiếp theo
- Lát 2A (Target App Picker + Build Vault + Import Snapshot Offline + route `BuildEditor`): **IMPLEMENTED, UNIT TEST & BUILD PASS** (runtime trên thiết bị thật chưa đo ở phiên này).
- **Lát 2B — Task 5C (tiếp theo):** Triển khai `feature:build` (`BuildEditorScreen` + Canvas hiển thị ảnh snapshot xác minh SHA-256 + vẽ/chọn/sửa/xóa `UiNode` thủ công + gắn `NodeTransition` + lưu `BuildRevision` mới bất biến theo `D-09` + Unit Tests `--offline`).

---

## 20. Cập nhật 2026-12-14 23:24:28 +0700 — Task 5C (Giai đoạn 2 — Lát 2B): Build Editor Offline, Manual Node/Transition & Immutable Revision `D-09` (PASS)

- **Session:** `task5c_close_stage2b_20261214_232425_8542` (chốt nghiệm thu từ kết quả build/test của `task5c_fix_stage2b_20261214_230011_30987` kèm kiểm chứng độc lập 16 KB ELF trực tiếp trên APK).
- **Phạm vi hoàn thành (Giai đoạn 2 — Lát 2B):**
  - `core:database`: bổ sung 2 truy vấn thuần đọc `getRevisionById` và `listRevisions` trên `BuildDao` — **không thay đổi schema Room `3.0.3` v1 (`1.json`)**.
  - `core:model`: mở rộng `BuildDetail` (`activeRevision`, `revisions`) + `SavedBuildRevisionResult`; bổ sung `BuildGeometryUtils` (tính `CanvasViewportRect` giữ tỉ lệ, ánh xạ tọa độ `ScreenGeometry` ↔ Canvas, clamp `NodeBounds`, `hitTestUiNode` ưu tiên node nhỏ nhất lồng nhau) kèm `BuildGeometryUtilsTest`.
  - `core:domain` + `core:data`: bổ sung `LoadSnapshotImageUseCase` (đọc bytes ảnh đã kiểm SHA-256), `SaveBuildRevisionUseCase` (validate `NodeBounds`/`NodeTransition`, sinh mới toàn bộ `revisionId`/`nodeId`/`transitionId` và remap `sourceNodeId` để đảm bảo tính bất biến Revision `D-09` dưới khóa chính toàn cục của Room 3), mở rộng `GetBuildDetailUseCase` nạp theo `revisionId` bất kỳ, thêm khóa chống ghi đè Revision tại `RoomBuildRepository` và mở rộng `OfflineWorkflowUseCasesTest`.
  - `feature:build`: giữ đúng ranh giới Anchor §4.3 (không tham chiếu `:core:data`/DB/DataStore/FileStore); triển khai:
    - `SnapshotBitmapDecoder` (decode giới hạn cạnh hiển thị ≤1440px bảo vệ RAM §13.1 trong khi giữ nguyên hệ tọa độ `ScreenGeometry`).
    - `BuildEditorViewModel` + `BuildEditorScreen`: Canvas ảnh thật + overlay khung `UiNode`, chuyển đổi `SELECT MODE` / `DRAW MODE`, nút `+ ADD NODE`, trình biên tập `UiNode` (`label`, `role`, `L/T/R/B`, xóa node) & `NodeTransition` (`CLICK`/`LONG_CLICK`/`INPUT_TEXT`/`SWIPE` + `targetHint`), thanh lịch sử Revision (`#1`, `#2`, ...) và nút `SAVE REVISION`.
  - `app` & `feature:vault`: nối `BuildEditorScreen` thay thế màn handoff trong `AppGraph.kt`; dọn sạch warning `InstalledAppCatalog.kt:26`.
- **Bằng chứng kiểm chứng (Offline Unit Tests + Gate B + 16 KB ELF độc lập):**
  - Ranh giới phụ thuộc `feature:build` & `feature:vault` (§4.3): PASS; Room 3 schema `1.json` giữ nguyên.
  - Offline JVM Unit Tests (`ab-build.sh --offline`): `GRADLE_BUILD=PASS`.
  - `MODULE=core/navigation tests=5 failures=0 errors=0 skipped=0 suites=TEST-com.bosz.drawui.core.navigation.DrawUiDestinationTest.xml(t=5,f=0,e=0,s=0)`
  - `MODULE=core/model tests=7 failures=0 errors=0 skipped=0 suites=TEST-com.bosz.drawui.core.model.BuildGeometryUtilsTest.xml(t=3,f=0,e=0,s=0);TEST-com.bosz.drawui.core.model.StorageModelsTest.xml(t=4,f=0,e=0,s=0)`
  - `MODULE=core/filesystem tests=6 failures=0 errors=0 skipped=0 suites=TEST-com.bosz.drawui.core.filesystem.LocalAssetFileStoreTest.xml(t=6,f=0,e=0,s=0)`
  - `MODULE=core/domain tests=11 failures=0 errors=0 skipped=0 suites=TEST-com.bosz.drawui.core.domain.OfflineWorkflowUseCasesTest.xml(t=6,f=0,e=0,s=0);TEST-com.bosz.drawui.core.domain.StorageUseCasesTest.xml(t=5,f=0,e=0,s=0)`
  - `TOTAL_TESTS=29 FAILURES=0 ERRORS=0 SKIPPED=0`
  - Gate B entry point: `./BuildDrawUI.sh --debug` → `BUILD_RESULT=PASS mode=debug`, `ARTIFACT_VERIFY=PASS`, `0` warning (log: `/data/data/com.termux/files/home/None/tmp/drawui/BuildDrawUI/20261214T160044-32336/build.log`).
  - APK SHA256: `bcad33c4b9927c81839daba33e517b14a1539ee97354627c89beb7d82ed3f077` (`94,432,673` bytes, `minSdk=37`, `targetSdk=37`, `arm64-v8a`).
  - Kiểm chứng 16 KB ELF độc lập trực tiếp từ APK (`ab-verify-elf.sh` + `llvm-readelf -h -lW`): `ELF_VERIFY=PASS (count=5)` (`libandroidx.graphics.path.so`, `libc++_shared.so`, `libdatastore_shared_counter.so`, `libmlkit_google_ocr_pipeline.so`, `libopencv_java5.so` đều `AArch64` & `align=0x4000`).
  - Thuần local (không tải mạng, không tạo `local.properties`, không cài APK trong phiên này).

### 20.1. Trạng thái Giai đoạn 2 & Việc tiếp theo
- Lát 2A (Target App Picker + Build Vault + Import Snapshot Offline): **PASS (Unit Test + Build)**.
- Lát 2B (Build Editor Canvas + Manual Node/Transition + Immutable Revision `D-09`): **PASS (Unit Test + Build + 16 KB ELF)**.
- **Lát 2C — Task 5D (tiếp theo):** Triển khai Analysis Offline (`core:analysis-api`, `core:analysis-vision` dùng OpenCV `5.1.0`, `core:analysis-ocr` dùng ML Kit bundled `16.0.1`, `core:analysis` Hybrid merge giữ provenance theo Anchor §6) và nối nút `ANALYZE` trên `BuildEditorScreen`.
- **Lát 2D — Task 5E (nghiệm thu thiết bị thật `:5555`):** Cài đặt & kiểm chứng thực tế trên Android 17 + persistence qua `am force-stop` để chốt **`Giai đoạn 2 — Build Offline: PASS`**.

---

## 21. Cập nhật 2026-12-15 07:54:58 +0700 — Task 5D (Giai đoạn 2 — Lát 2C): Analysis Offline — OpenCV `5.1.0` Vision, ML Kit `16.0.1` OCR & Hybrid Merge (PASS)

- **Session:** `task5d_fix_stage2c_20261215_075338_5122` (vá cross-module smart cast `val repDiag` tại `HybridAnalysisEngine.kt` và nghiệm thu trọn 14 file Lát 2C).
- **Phạm vi hoàn thành (Giai đoạn 2 — Lát 2C):**
  - `core:analysis-api`: định nghĩa hợp đồng `ScreenAnalysisProvider`, `ScreenAnalysisEngine`, `AnalysisMethod` (`ACCESSIBILITY`/`VISION`/`OCR`/`HYBRID`), `AnalysisStatus` (`SUCCESS`/`PARTIAL`/`UNAVAILABLE`/`FAILED`), `AnalysisProvenance`, `AnalysisCandidateNode`, `ProviderExecutionReport`, `ScreenAnalysisOutcome` (Anchor §6.2).
  - `core:analysis`: triển khai `HybridAnalysisEngine` thuần Kotlin không phụ thuộc OpenCV/ML Kit — chuẩn hóa tọa độ trong `ScreenGeometry`, khử trùng cùng provider, hợp nhất `VISION` + `OCR` → `HYBRID` giữ đầy đủ danh sách provenance, **cấm tự fallback** khi người dùng yêu cầu riêng `VISION` hoặc `OCR` (Anchor §6.6), sinh `analysisSummaryJson` có escape chuẩn, kèm `HybridAnalysisEngineTest` (`7` unit tests `--offline`).
  - `core:analysis-vision`: triển khai `OpenCvVisionAnalysisProvider` sau adapter riêng trên OpenCV `5.1.0` (`OpenCVLoader.initLocal()`, `Canny` + `morphologyEx` + `findContours`, tự tính khung/diện tích từ `MatOfPoint.toArray()`, giải phóng toàn bộ `Mat`/`MatOfPoint`/`Bitmap` trong `finally` theo §13.1).
  - `core:analysis-ocr`: triển khai `MlKitOcrAnalysisProvider` dùng ML Kit Text Recognition bundled `16.0.1` nối `Task<Text>` bằng `suspendCancellableCoroutine` (0 dependency mới ngoài cache), quy đổi chính xác tọa độ OCR về `ScreenGeometry`.
  - `feature:build` & `app`: bổ sung thanh `OFFLINE ANALYSIS` (`VISION`/`OCR`/`HYBRID` + nút `ANALYZE` + báo cáo provenance từng provider) trên `BuildEditorScreen`; giữ nguyên mọi node `MANUAL` khi chạy phân tích, truyền `analysisSummaryJson` vào `SaveBuildRevisionUseCase` (`D-09`), lắp ghép engine trong `DrawUiApplication` và truyền qua `AppGraph.kt`.
- **Bằng chứng kiểm chứng (5-Module Offline Unit Tests + Gate B + 16 KB ELF độc lập):**
  - Ranh giới phụ thuộc (§4.3 & §6): PASS (`feature:build` không tham chiếu `:core:data`/DB/OpenCV/ML Kit; `core:analysis` tách sạch khỏi OpenCV/ML Kit; Room 3 schema `1.json` giữ nguyên).
  - Offline JVM Unit Tests (`ab-build.sh --offline`): `GRADLE_BUILD=PASS`.
  - `MODULE=core/navigation tests=5 failures=0 errors=0 skipped=0 suites=TEST-com.bosz.drawui.core.navigation.DrawUiDestinationTest.xml(t=5,f=0,e=0,s=0)`
  - `MODULE=core/model tests=7 failures=0 errors=0 skipped=0 suites=TEST-com.bosz.drawui.core.model.BuildGeometryUtilsTest.xml(t=3,f=0,e=0,s=0);TEST-com.bosz.drawui.core.model.StorageModelsTest.xml(t=4,f=0,e=0,s=0)`
  - `MODULE=core/filesystem tests=6 failures=0 errors=0 skipped=0 suites=TEST-com.bosz.drawui.core.filesystem.LocalAssetFileStoreTest.xml(t=6,f=0,e=0,s=0)`
  - `MODULE=core/domain tests=11 failures=0 errors=0 skipped=0 suites=TEST-com.bosz.drawui.core.domain.OfflineWorkflowUseCasesTest.xml(t=6,f=0,e=0,s=0);TEST-com.bosz.drawui.core.domain.StorageUseCasesTest.xml(t=5,f=0,e=0,s=0)`
  - `MODULE=core/analysis tests=7 failures=0 errors=0 skipped=0 suites=TEST-com.bosz.drawui.core.analysis.HybridAnalysisEngineTest.xml(t=7,f=0,e=0,s=0)`
  - `TOTAL_TESTS=36 FAILURES=0 ERRORS=0 SKIPPED=0`
  - Gate B entry point: `./BuildDrawUI.sh --debug` → `BUILD_RESULT=PASS mode=debug`, `ARTIFACT_VERIFY=PASS` (log: `/data/data/com.termux/files/home/None/tmp/drawui/BuildDrawUI/20261215T005410-5999/build.log`).
  - APK SHA256: `e0d0636694f422f55a16108c9a779a82080cccd52b1fee953018598cce5eb80d`.
  - Kiểm chứng kép 16 KB ELF độc lập trực tiếp từ APK (`ab-verify-elf.sh` + `llvm-readelf -h -lW`): `ELF_VERIFY=PASS (count=5)` (`libopencv_java5.so`, `libmlkit_google_ocr_pipeline.so` và 3 `.so` nền đều `AArch64` & `align=0x4000`).
  - Thuần local (không tải mạng, không tạo `local.properties`, không cài APK trong phiên này).

### 21.1. Trạng thái Giai đoạn 2 & Việc tiếp theo
- Lát 2A (Target App Picker + Build Vault + Import Snapshot Offline): **PASS (Unit Test + Build)**.
- Lát 2B (Build Editor Canvas + Manual Node/Transition + Immutable Revision `D-09`): **PASS (Unit Test + Build + 16 KB ELF)**.
- Lát 2C (Analysis Offline — OpenCV `5.1.0` + ML Kit `16.0.1` + Hybrid Merge): **PASS (Unit Test + Build + 16 KB ELF)**; runtime OpenCV/OCR trên Android 17 đang chờ kiểm chứng thiết bị thật.
- **Lát 2D — Task 5E (tiếp theo — cần duyệt trước khi cài APK):** Chạy `./BuildDrawUI.sh --install-test` trên thiết bị thật `:5555` kiểm chứng end-to-end (Target App Picker, Import ảnh, chạy thật Vision/OCR/Hybrid, biên tập Node/Transition, lưu Revision bất biến `#1/#2`, `am force-stop` persistence) → chốt **`Giai đoạn 2 — Build Offline: PASS`**.

---

## 22. Cập nhật 2026-12-15 09:57:16 +0700 — Task 5E (Giai đoạn 2 — Lát 2D): Nghiệm thu thiết bị thật Android 17 & Chốt **Giai đoạn 2 — Build Offline: PASS**

- **Session:** `task5e_auto_and_verify_20261215_095604_24131` (tiếp nối cài đặt `./BuildDrawUI.sh --install-test` tại `task5e1_install_and_sample_20261215_084511_26031`, APK `SHA256=e0d0636694f422f55a16108c9a779a82080cccd52b1fee953018598cce5eb80d`, kết hợp tự động hóa UI `ui-auto v2` tạo node `MANUAL` + `NodeTransition` → lưu `REV #3` bất biến).
- **Thiết bị nghiệm thu:** `192.168.1.95:5555` (`model=2506BPN68G`, Android `17` / `SDK=37`, `ABI=arm64-v8a`).
- **Bằng chứng kiểm chứng thực tế end-to-end (Dynamic First — 8/8 tiêu chí PASS):**
  - Cổng cài đặt chính thức: `./BuildDrawUI.sh --install-test` → `RUNTIME_RESULT=PASS`, `BUILD_RESULT=PASS mode=install-test`.
  - Kiểm chứng tắt lạnh (`am force-stop com.bosz.drawui.next` → `am start -W`): `PRE_PID=16465` → `FORCE_STOP (PID=NONE)` → `POST_PID=18320` (`Status: ok`); `LOGCAT_CRASH_CHECK=CLEAN`, `LOGCAT_NATIVE_FATAL_CHECK=CLEAN`.
  - Đối chiếu bền vững Room 3 DB trước/sau `am force-stop` (`preCounts == postCounts`): `workspaces=1`, `builds=1`, `build_revisions=3`, `screen_snapshots=1`, `asset_metadata=1`, `ui_nodes=37`, `node_transitions=1`.
  - Target App Picker đã lưu bền vững: `dev.bosz.localfm`.
  - Snapshot & Asset toàn vẹn SHA-256 trực tiếp trên bộ nhớ riêng của app (`run-as`):
    - `asset_c87ba591-e0cc-4aa7-8c0d-cd0906f7d80f` (`workspaces/ws_7dc7055c-7c27-4b7a-9304-65c80748c33d/snapshots/snap_1797299304343_drawui_stage2_sample.png`): `bytes=59559`, `SHA256=f0a834dc92fee259420a55034e9d872c08c42b94a0f47b359b3a01c6b3ab3501`, `hashMatch=True`
  - Revision bất biến (`D-09`): `revisionCount=3` (`{'build_3d8b1022-8de2-4039-98e4-f53b3f3cf4cb': [1, 2, 3]}`).
  - Thực thi thật bộ phân tích offline trên Android 17 (từ `analysisSummaryJson` đã lưu):
    - Vision (`opencv-vision 5.1.0`): `status=SUCCESS`, `candidateCount=8`, `durationMillis=46ms`.
    - OCR (`mlkit-text-bundled 16.0.1`): `status=SUCCESS`, `candidateCount=11`, `durationMillis=193ms`.
  - UiNode & Transition đã lưu bền vững: tổng nguồn `HYBRID=2`, `MANUAL=1`, `OCR=20`, `VISION=14`; `validTransitionCount=1`.
  - Đã dọn sạch ảnh mẫu tạm `/sdcard/Pictures/drawui_stage2_sample.png` (`ABSENT`) và chạy `ui-auto gc` sạch rác 2 đầu.

### 22.1. Chốt trạng thái Giai đoạn 2 & Bước tiếp theo
- **Giai đoạn 2 — Build Offline (`Lát 2A + 2B + 2C + 2D`): PASS** (36/36 offline JVM unit tests + Gate B `--debug` + kiểm chứng kép 16 KB ELF + nghiệm thu thiết bị thật Android 17 & persistence qua `am force-stop`).
- **Trạng thái Git:** `Progress.md` vừa được cập nhật tại local (chưa `git commit` — chờ duyệt chốt commit rồi chuyển sang khảo sát **Giai đoạn 3**).
---

## 23. Cập nhật 2026-12-15 17:59:17 +0700 — Task 6A–6H (Giai đoạn 3 — Lát 3A + 3B + 3C): Pure PNG Export (Full/Crop 4-Panel + Manifest JSON) & Nghiệm thu Android 17 — Chốt **Giai đoạn 3 — PNG Export: PASS**

- **Session chốt:** `task6h_close_stage3_png_export_20261215_175917_22426` (kế thừa chuỗi kiểm chứng `task6c_fix_stage3b_zorder_20261215_151912_9495`, `task6f_fix_stage3c_mapper_move_20261215_160452_24847`, `task6g_fix_stage3c_android17_e2e_20261215_174827_16075`, `task6g_verify_pull_audit_20261215_175436_20665`).
- **Chuỗi commit Giai đoạn 3 trên `main` (thuần local, chưa push):**
  - **Lát 3A (`d21113a`):** Hợp đồng xuất Action (`ExportActionContracts`), `ActionExportValidator` (cấm thay ảnh `After` thiếu theo Anchor §10.1), `ExportBatchSplitter` (`Full <= 3`, `Crop <= 5`), `CropTransformEngine` (`D-19`), `ExportFileNaming` & `ExportManifestJsonCodec` (`core:export-json` + `core:export-image`).
  - **Lát 3B (`65f1026`):** `RgbaImage`, `PurePngCodec` (PNG thuần Kotlin), `BitmapFont5x7`, `FourPanelPngRenderer` (3 lớp Z-order tách `TapPoint` lên đỉnh), `PngExportEngine`, kèm `PurePngCodecTest` và `PngExportGoldenTest` phủ trọn **9/9 mốc bắt buộc Anchor §15.3** (`0, 1, 3, 4, 5, 6, 8, 10, 11`).
  - **Lát 3C (`5ace5fa`):** `AndroidBitmapRgbaDecoder` (giải mã `ARGB_8888` tỉ lệ `1:1` giữ chuẩn tọa độ Overlay `D-19`), `BuildActionRecordMapper` + `BuildActionRecordMapperTest` trong `core:export-image`, `BuildExportContracts` + thẻ `PNG EXPORT (FULL / CROP)` trong `feature:build`, và `AppBuildPngExporter` trong `app` ghi `ActionRecord` (`D-15`), đăng ký `AssetMetadata` (`EXPORTS`/`MANIFESTS`) và chạy `auditIntegrity` (`0` orphan).
- **Bằng chứng kiểm chứng Offline Unit/Golden Tests & Build Gate B:**
  - Offline JVM Unit + PNG Golden Tests (`:core:export-json:testDebugUnitTest :core:export-image:testDebugUnitTest --rerun-tasks --offline`): **`6` suite, `20/20 PASS`, `0` fail, `0` error, `0` skip** (`ExportManifestJsonCodecTest` 4/4, `BuildActionRecordMapperTest` 4/4, `CropTransformEngineTest` 4/4, `ExportBatchSplitterAndValidatorTest` 3/3, `PngExportGoldenTest` 3/3, `PurePngCodecTest` 2/2).
  - Cổng chính thức `./BuildDrawUI.sh --debug`: `DOCTOR_STATUS=PASS`, `GRADLE_BUILD=PASS`, `ZIPALIGN/SIGNATURE/METADATA/ARTIFACT_VERIFY=PASS`, `BUILD_RESULT=PASS mode=debug`, `APK=95,208,957 B`, **`0` cảnh báo Kotlin** trong các module chạm (`log: /data/data/com.termux/files/home/None/tmp/drawui/BuildDrawUI/20261215T090531-26075/build.log`).
- **Bằng chứng nghiệm thu thực địa Android 17 (`192.168.1.95:5555`, `model=2506BPN68G`, Android `17` / `SDK=37`, `1280x2772`):**
  - Cổng cài đặt chính thức: `./BuildDrawUI.sh --install-test` → `BUILD_RESULT=PASS mode=install-test` (`log: /data/data/com.termux/files/home/None/tmp/drawui/BuildDrawUI/20261215T104829-16229/build.log`).
  - **Ca A (Anchor §10.1 — thiếu `After`):** Chọn `NONE (NO AFTER)` trên `drawui stage2 sample` Rev `#3` (`1` transition `CLICK`) → `3.12s`, bị từ chối rõ `STATUS: FAILED`, `MISSING_AFTER_SNAPSHOT`, `0` PNG, ghi manifest `..._b41009_manifest.json` (`SHA256=a8ba1938b0602705…`), `AUDIT: HEALTHY (orphans=0)`.
  - **Ca B (Xuất `FULL + CROP + Manifest`):** Chọn snapshot thật `drawui stage2 sample #3 · SAME` (`1080x2400`) → `3.51s`, `STATUS: SUCCEEDED`, `ACTIONS: 1`, `FULL: 1`, `CROP: 1`, `REJECTED: 0`, manifest `..._30f201_manifest.json` (`SHA256=6c6e9350ede0ae23…`), `AUDIT: HEALTHY (checked=5, orphans=0)`.
  - **Ca C (Bền vững sau `am force-stop`):** Khởi động lạnh `LaunchState: COLD`, `TotalTime: 502ms`, `PID=11289 (ALIVE)`, `LOGCAT_CRASH=NONE`.
  - **Kiểm định độc lập bằng Python trên artifact kéo từ sandbox (`run-as`):**
    - `4/4` PNG hợp lệ chữ ký, `IHDR` khớp `manifest.json` (`FULL 1074x452`, `CROP 1074x332`), `CRC32` mọi chunk đạt, giải nén `zlib` IDAT đạt, khớp `100%` `sizeBytes` & `SHA-256` (`..._30f201_FULL_001.png` `37,409 B` `5d1b08b5…`, `..._30f201_CROP_001.png` `26,603 B` `42fcfda3…`, cùng cặp `f1ba62`).
    - Room 3 DB `action_records`: khớp `act_tr_a477c630-113f-4f71-a548-c7baab45eb39` (`D-15`).
    - Room 3 DB `asset_metadata`: `tracked=9, disk=9` (`SNAPSHOTS=1, MANIFESTS=4, EXPORTS=4`), **`orphans=0`**, khớp `100%` checksum.

### 23.1. Chốt trạng thái Giai đoạn 3 & Bước tiếp theo
- **Giai đoạn 3 — PNG Export (`Lát 3A + 3B + 3C`): PASS** (20/20 offline unit/golden tests + 9/9 mốc §15.3 + Gate B `--debug` + `--install-test` & nghiệm thu thực địa Android 17).
- **Bước tiếp theo:** Khảo sát mở màn **Giai đoạn 4** theo `Anchor.md`.
