# DrawUI — Anchor

## Mục tiêu
Xây hệ thống nhận ảnh màn hình Android hoặc UI tree động, phân tích thành node có tọa độ,
vẽ overlay kiểm chứng, và xuất JSON + PNG để AI điều khiển ADB UI automation.

## Định nghĩa
DrawUI là app Android native, chạy dạng **overlay popup expand/collapse** đè lên app khác.
Nó giúp:
1. Chọn app đích và đưa app đó lên front **giữ nguyên trạng thái màn hình lúc nó bị đưa về background**
   (không force restart). Nếu app chưa từng mở, khởi động bình thường.
   Nếu popup DrawUI đang mở, app đích được tính là "đang mở" luôn.
2. Nhận đầu vào UI theo 2 kiểu: ảnh tĩnh có sẵn trong máy, hoặc UI tree động của app đang mở.
3. Phân tích thành nodes có tọa độ (text, resource_id, class, bounds, center, action).
4. Chỉnh sửa qua panel trong popup (danh sách node, sửa text/label, đổi action,
   kéo thả vị trí, thêm/xóa node, nút chốt JSON, nút vẽ lại overlay).
5. Vẽ overlay động hoặc vẽ ảnh tĩnh theo JSON đã chốt.
6. Xuất JSON + PNG full 2K, ghép ngang 3 khung (before | after | panel meta),
   tỉ lệ 1:1 khớp màn hình máy, lưu vào kho trong app
   (tên người dùng đặt hoặc tự sinh tránh trùng/đè).

## 3 tính năng chính

| # | Tên | Đầu vào | Xử lý | Đầu ra |
|---|---|---|---|---|
| 1 | Chế độ đơn | Ảnh tĩnh hoặc UI tree động + app đích | Phân tích node → panel chỉnh sửa → vẽ overlay/ảnh tĩnh theo JSON chốt | JSON + PNG full 2K (before | after | panel meta, ghép ngang) |
| 2 | Flow | Nhiều ảnh/UI động có nút start/end | Phân tích → panel có metadata transition/exit nối state → chọn app đích thực thi hoặc mô phỏng | Crop từng action (≤5 action/crop, >5 thì crop[n]) ghép before raw | before+action | after raw | panel meta, lưu kho |
| 3 | Graph map | Tự chạy phân tích app | Xây graph các file/hàm theo flow chạy | Log + JSON + PNG để AI đọc, hiểu, chỉnh sửa/thêm mà không phá source |

### Chế độ 2 — Flow (chi tiết)
| Nhánh | Đầu vào | Cách chạy | Đầu ra |
|---|---|---|---|
| Mô phỏng (dry run) | Ảnh tĩnh nhiều màn | Chạy 1 mạch, không đụng UI thật, chỉ mô phỏng theo JSON đã chỉnh | Crop từng action, ghép before raw | before+action | after raw | panel meta |
| Chạy thật (live run) | App đích + UI tree động | Sau khi chốt JSON, chọn node transition → thực thi action thật (tap/input) → sang màn sau → lặp từng màn → lưu kho tạm | Tương tự crop từng action, nhưng lấy từ UI thật |

Chi tiết nhánh "chạy thật":
1. Sau khi chốt JSON phân tích, chọn node transition (node dẫn sang màn kế).
2. DrawUI thực thi action thật trên node đó (tap hoặc input) qua AccessibilityService
   (performAction(ACTION_CLICK) hoặc ACTION_SET_TEXT).
3. Màn hình chuyển sang màn kế → DrawUI dump UI tree mới → lặp lại bước 1-2 đến khi gặp nút end.
4. Mỗi bước được lưu vào kho tạm (chưa phải kho chính).
5. Khi nhấn end, toàn bộ chuỗi bước trong kho tạm được xuất vào kho chính (lưu vĩnh viễn).

### Kho tạm tự clear
Kho tạm (chế độ 2 - Flow, nhánh "chạy thật") tự động xóa trong 2 trường hợp:
- Bị gián đoạn (app bị kill, mất focus, lỗi runtime).
- Người dùng chủ động hủy flow (nhấn nút hủy/thoát giữa chừng).
Nghĩa là: dữ liệu flow chỉ tồn tại tạm thời trong lúc flow đang chạy.
Chỉ khi nhấn end mới chuyển sang kho chính (lưu vĩnh viễn).
Nếu flow chết giữa đường, kho tạm tự dọn, không để rác.

### OpenCV fallback (chế độ 1 + 2)
Với app game hoặc app không cho dump UI tree (ví dụ game dùng engine riêng,
không expose node qua AccessibilityService), DrawUI dùng OpenCV template matching
để phân tích thay thế:

| Trạng thái app | Cách phân tích | Công cụ |
|---|---|---|
| App thường (dump được UI tree) | Đọc node trực tiếp (text, resource_id, bounds, action) | AccessibilityService |
| App game / không dump được | Nhận diện bằng ảnh (template matching, tìm vị trí nút/icon trên màn hình) | OpenCV matchTemplate() |

Cách hoạt động: DrawUI chụp màn hình → so khớp template (ảnh mẫu của nút/icon đã lưu)
→ tìm tọa độ khớp → gán action (tap/input) tại tọa độ đó.
OpenCV matchTemplate() quét ảnh mẫu qua ảnh màn hình để tìm vị trí khớp nhất.

Lưu ý kỹ thuật:
- OpenCV cần load native library trước khi dùng (System.loadLibrary).
- Template matching chỉ tốt khi ảnh mẫu rõ và kích thước cố định.
  Nếu game có animation/scale thay đổi, cần nhiều template hoặc dùng phương pháp khác
  (feature matching). Đây là giới hạn cần ghi rõ, không hứa quá.
- Kho tạm tự clear cần cơ chế phát hiện "gián đoạn" — ví dụ: app bị kill (onDestroy),
  mất focus (onPause kéo dài), hoặc người dùng nhấn hủy. Cần định nghĩa rõ trigger nào
  counted là "gián đoạn".

## Phạm vi
- Android native app: capture, analyze, overlay, action.
- Termux orchestrator: điều phối AI, gọi ADB, quản lý JSON/log.
- ADB bridge: cầu lệnh giữa Termux và thiết bị.

## Ràng buộc
- Toàn bộ 4 ngăn nằm trong $HOME, không dùng /sdcard/ cho code/runtime.
- Mọi sửa code phải backup trước vào ~/None/backup/DrawUI/<session>/.
- Mọi kết luận phải có bằng chứng output, không tuyên bố trước khi chạy.
- Không commit secrets, không log token/key.
- Toàn bộ setup/khởi tạo chạy thẳng 1 mạch, không tương tác.

## Kiến trúc
- Android app: Kotlin + Jetpack Compose + AccessibilityService + OpenCV.
- Termux: Python/Bash + adb.
- Local API: HTTP/WebSocket giữa app và Termux.

## JSON schema (thực tế runtime)
{
  "nodes": [
    {
      "id":"string",
      "text":"string",
      "resource_id":"string",
      "class":"string (android.widget.TextView, ...)",
      "bounds":[x1,y1,x2,y2],
      "center":[cx,cy],
      "confidence":1,
      "action":"click|none"
    }
  ]
}

## Quyết định & lý do
- Chọn Android native app làm "mắt + tay" vì cần quyền UI tree/overlay.
- Chọn Termux làm "não điều phối" vì mạnh về CLI/AI/ADB.
- Không dùng Termux-only vì thiếu overlay + UI tree.
- Không dùng app thuần vì khó tích hợp AI/script.
- Toàn bộ setup/khởi tạo chạy thẳng 1 mạch, không tương tác.
- Thêm OpenCV fallback cho app game/app không dump được UI tree
  (dùng template matching thay vì đọc node trực tiếp).

## Phụ thuộc đã xác minh
- Android 11+ hỗ trợ wireless debugging.
- UI Automator hỗ trợ screenshot + boundsInScreen.
- OpenCV hỗ trợ template matching (matchTemplate).
- OpenCV4Android cần load native library trước khi dùng.

## Tiêu chí
- Nhanh
- Chính xác
- Smart
- Mượt mà
- Sang Xịn: dùng toolchain đã kiểm chứng, cấu hình hiện đại, ít khúc mắc khi build

## Cấu hình build cũ [LỖI THỜI — xem mục Cách build max-latest 2026-12-10 ở cuối file]
- minSdk 29
- targetSdk 36
- compileSdk 36
- buildTools 35.0.0
- Gradle 8.11.1
- JDK 21
- Dùng chung toolchain: ~/None/active/multi-action/artifacts/toolchain

## Quy tắc cập nhật Progress.md
Để AI cập nhật sổ tiến độ luôn đúng cấu trúc, không bị sót nội dung lỗi thời gây nhiễu:

1. **Chỉ ghi việc ĐÃ xong có bằng chứng** (log, hash, output lệnh) vào mục "Việc xong & bằng chứng".
   Không ghi việc "sắp làm" hoặc "dự kiến" vào đây.
2. **Mục "Đang làm / tiếp theo"** chỉ ghi việc đang làm thật sự, không ghi việc đã xong.
   Khi việc xong, chuyển nó lên mục "Việc xong & bằng chứng" kèm bằng chứng.
3. **Khi có cập nhật mới**, tạo section "Cập nhật <YYYY-MM-DD HH:MM>" riêng ở cuối file,
   không sửa/xóa section cũ. Section cũ giữ nguyên làm lịch sử.
4. **Không để nội dung lỗi thời sót lại.** Nếu thông tin cũ sai hoặc đã xử lý,
   đánh dấu rõ `[ĐÃ XỬ LÝ]` hoặc ghi chú "thông tin lỗi thời, xem section mới hơn",
   không để 2 chỗ nói khác nhau mà không giải thích.
5. **Trạng thái nguồn "Sạch"** chỉ được tuyên bố khi có bằng chứng
   (SHA256 khớp, build PASS, test PASS...). Không tự tuyên bố nếu chưa có bằng chứng.
6. **Mỗi lần mutate (sửa Anchor hoặc Progress)** phải backup trước vào
   ~/None/backup/DrawUI/<session>/, rồi ghi atomically (qua tmp rồi mv).
7. **Ghi SHA256 trước/sau** vào mục "Kết quả kiểm chứng gần nhất" sau mỗi lần mutate,
   để lần sau đối chiếu có đúng file không.
8. **Không xóa section cũ** trong Progress.md. Chỉ thêm section mới ở cuối.
   Nếu cần "reset" (bắt đầu mới), ghi rõ lý do trong section mới và giữ section cũ làm lịch sử.

## Cập nhật neo 2026-12-05 (bổ sung thiết kế)
Phần này bổ sung, không sửa các mục phía trên. Nhãn: [nguồn] = đã đối chiếu tài liệu chính thức ngày 2026-12-05; [đề xuất] = thiết kế chưa đo; [đã đo] = có bằng chứng runtime.

### Môi trường thực tế
- Thiết bị 2506BPN68G báo Android 17 (API 37) qua getprop ngày 2026-12-05 [đã đo]. App: minSdk 29, targetSdk 36, compileSdk 36.
- Kết nối adb không dây tới IP:5555; IP động, lấy từ `adb devices`, không hard-code.
- UI: Compose BOM 2025.04.01, activity-compose 1.10.1, material3 (theo app/build.gradle.kts).
- Theme manifest: `@android:style/Theme.Material.NoActionBar`; vẽ tràn mép (enableEdgeToEdge) kèm safeDrawingPadding.

### Ca kiểm thử
| Ca | Package | Activity khởi chạy | Dùng để thử |
|---|---|---|---|
| DrawUI | com.bosz.drawui | .ui.MainActivity | UI tree (tự làm đích; ca nhanh, không thay ca app ngoài) |
| LocalFM | dev.bosz.localfm | .MainActivity | UI tree trên app ngoài |
| Godot Editor | org.godotengine.editor.v4 | org.godotengine.editor.ProjectManager | OpenCV (giả thuyết: UI tree nghèo node, cần đo) |

### Chọn và đưa app đích lên front
- Danh sách app: khai báo `<queries>` hẹp (intent MAIN + LAUNCHER); không dùng QUERY_ALL_PACKAGES (quyết định Bosz 2026-12-05) [nguồn: Android Developers, Package visibility]. Thiếu `<queries>` thì getLaunchIntentForPackage có thể trả null như app không cài.
- Đưa lên: launcher intent + FLAG_ACTIVITY_NEW_TASK. Cấm CLEAR_TOP/CLEAR_TASK để giữ nguyên trạng thái, không force restart [nguồn: Android Developers, Tasks and the back stack; Intent]. App chưa từng mở: khởi động bình thường.
- Popup DrawUI đang mở: app đích tính là "đang mở/front", bỏ qua bước đưa lên (quyết định Bosz 2026-12-05).
- Xác minh sau khi đưa lên: sự kiện TYPE_WINDOW_STATE_CHANGED có packageName trùng app đích; quá 3 s thì báo lỗi kèm lý do (không thấy app / bị chặn mở từ nền / hết giờ) [nguồn: AccessibilityEvent; đề xuất: 3 s].
- Trạng thái app đích: CHƯA_MỞ, NỀN, FRONT; suy từ sự kiện cửa sổ [đề xuất].
- Điều kiện mở từ nền: quyền SYSTEM_ALERT_WINDOW (máy hiện cấp allow, đã đo 2026-12-05). Hành vi trên HyperOS/Android 17 chưa đo [nguồn: Android Developers, Restrictions on starting activities from the background].

### Chế độ phân tích chọn thủ công (chế độ 1 và 2)
- Có nút chọn 3 chế độ: AUTO, UI tree, OpenCV. Mặc định AUTO; lựa chọn được lưu (quyết định Bosz 2026-12-05).
- UI tree: chỉ đọc node qua AccessibilityService; thất bại thì báo lỗi, không tự chuyển sang OpenCV.
- OpenCV: chỉ nhận diện bằng template matching; không đọc UI tree.
- AUTO: đọc UI tree trước; nếu số node có text hoặc clickable < K thì chuyển OpenCV. K khởi điểm 3, chỉnh bằng số đo trên ca Godot [đề xuất].
- Panel meta luôn ghi chế độ đã dùng và lý do (thủ công hay AUTO kèm số node).
- OpenCV: matchTemplate với TM_CCOEFF_NORMED; ngưỡng khởi điểm 0.8; nhiều tỉ lệ khi game đổi scale; confidence ghi vào node. Template lưu `templates/<package>/<tên>.png` trong thư mục riêng của app [nguồn: tài liệu OpenCV; đề xuất: giá trị và đường dẫn].

### Kho tạm, kho chính, xuất
- Kho tạm (Flow, chạy thật): `files/store/tmp/<flowId>/`. Kho chính: `files/store/main/<tên>/` (JSON + PNG) [đề xuất].
- Tên do người dùng đặt hoặc tự sinh `<package>_<yyyyMMdd_HHmmss>`; trùng thì thêm hậu tố `_2`, `_3`, không đè.
- Ghi vào `.partial` rồi đổi tên nguyên tử; chỉ chuyển tmp sang main khi nhấn end.
- Termux đọc kho qua adb (bản debug dùng run-as) [đề xuất, chưa đo].
- Ảnh xuất: PNG không mất dữ liệu, ghép ngang 3 khung `before | after | panel meta`. "2K" = chi tiết sắc nét: giữ độ phân giải gốc của màn hình (hiện 1280x2772 theo wm size), không thu nhỏ; tỉ lệ mỗi khung khớp 1:1 màn hình (quyết định Bosz 2026-12-05).
- Flow: mỗi ảnh tối đa 5 action; nhiều hơn tách `crop[n]`.
- Panel meta: package, thời điểm, chế độ phân tích, số node, hash JSON.

### Trigger gián đoạn của kho tạm [đề xuất, ngưỡng chưa đo]
- Tính là gián đoạn (tự clear kho tạm): (1) process app đích mất; (2) app đích mất focus quá 10 s mà không phải do popup DrawUI; (3) người dùng nhấn hủy; (4) lỗi runtime trong runner; (5) service bị unbind hoặc onDestroy.
- Không tính: focus chuyển sang popup DrawUI.

### Giao diện và popup
- MainActivity: bố cục thích ứng bằng BoxWithConstraints, không thêm thư viện. Chiều cao < 480 dp: NavigationRail bên trái; còn lại: TabRow phía trên. Hai cột khi rộng >= 600 dp (rail) hoặc >= 840 dp (tab trên). Tab đang chọn giữ qua xoay máy (rememberSaveable).
- Đã đo 2026-12-05 18:21: bố cục dọc đạt (ba tab dưới status bar, NodePanel trên nav bar, Flow 5 nút, Graph 2 nút). Bố cục ngang: chưa đo.
- Popup overlay: ba trạng thái COLLAPSED (bong bóng, không bắt chạm), EXPANDED (panel), HIDDEN [đề xuất]. NodePanel hiện nằm trong MainActivity, chưa nằm trong popup (khoảng trống so với định nghĩa).

### Cầu Termux và app, bảo mật
- Giai đoạn 1: broadcast qua adb. Đã có CaptureReceiver (`com.bosz.drawui.CAPTURE`) và ActionReceiver (`com.bosz.drawui.ACTION`). Lệnh dự kiến: capture, list, tap, input, launch, export [đề xuất].
- HTTP/WebSocket: giai đoạn sau, chưa thiết kế.
- Bảo vệ receiver: `CaptureReceiver` và `ActionReceiver` vẫn khai báo `exported="true"` nhưng Manifest đã gắn `android:permission="android.permission.DUMP"`. Theo Progress tại mục `20261205_192838`, build, cài APK và broadcast kiểm thử dương tính đã PASS. Kiểm thử âm tính chứng minh ứng dụng thông thường không thể gửi broadcast vẫn CHƯA xác minh; không kết luận kiểm soát truy cập đã được kiểm thử đầy đủ.
- Không ghi text của ô mật khẩu khi dump/xuất [đề xuất]. Dữ liệu màn hình nhạy cảm chỉ lưu trong thư mục riêng của app.

### Graph map
- Phân tích tĩnh trên Termux từ `~/DrawUI` (không phụ thuộc đường dẫn nguồn trên máy như GraphRunner hiện tại). Đầu ra: log + JSON. PNG chờ duyệt cài thư viện vẽ [đề xuất].

### Phụ thuộc đã xác minh (bổ sung, 2026-12-05)
- Package visibility Android 11+ (Android Developers) [nguồn].
- NEW_TASK đưa task đang chạy lên foreground, giữ trạng thái; CLEAR_* thì không (Android Developers: Tasks and the back stack; Intent) [nguồn].
- Mở activity từ nền: ngoại lệ gồm SYSTEM_ALERT_WINDOW (Android Developers) [nguồn].
- AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED mang packageName (Android Developers) [nguồn].
- Quyền SYSTEM_ALERT_WINDOW = allow; AccessibilityService bật [đã đo].

### Điều chỉnh quy tắc sổ (2026-12-05)
- Quy tắc 7: ghi SHA256 của file nguồn, APK, artifact vào "Kết quả kiểm chứng gần nhất"; không ghi hash của chính Anchor.md và Progress.md (tự tham chiếu). Hash hai sổ lấy từ output sha256sum và backup.
- Quy tắc 8 giữ nguyên: không xóa section cũ trong Progress.md; mục lỗi thời được đánh dấu trong mục "Đối chiếu section cũ" của section mới.

Đây là cuối rồi haha

## Cách build & Hướng dẫn vận hành (`android-build v1.4.2` / `max-latest` — cập nhật 2026-12-10 17:04 +0700)

### 1. Kiến trúc & Stack đã kiểm chứng thực chiến

- **Hệ build:** Trỏ hoàn toàn sang `~/android-build/bin/ab-build.sh` (mốc `v1.4.2`, hồ sơ `profiles/max-latest.env`) và SDK Hybrid ARM64 tại `~/android-sdk` (cắt hoàn toàn phụ thuộc `multi-action`).
- **Stack max mới nhất:** **Gradle `9.9.3`** | **OpenJDK `21`** | **AGP `9.5.3`** (Built-in Kotlin **`2.5.0`**) | **Compose BOM `2026.12.00`** (`Material3 1.5.0`) | `core-ktx 1.19.1` | `activity-compose 1.13.0` | `lifecycle 2.11.1` | **OpenCV `5.1.0`** | `org.json 20260814` | `compileSdk 37.2` | `targetSdk 37` | `minSdk 29` | `buildTools 37.0.0` | ABI `arm64-v8a`.
- **Ranh giới sạch nguồn & Git:**
  - Nguồn chuẩn hiện tại: GitHub `th3h3m0i-del/ten-reepo-1`, nhánh `main`; mã ứng dụng nằm dưới `DrawUi/`. Checkout local nhánh chuẩn: `~/ten-reepo-1`. Hai sổ vận hành nằm tại root repository: `Anchor.md` và `Progress.md`. Nhánh `ai/add-project-ledgers` đã được merge vào `main` và xóa sau khi xác minh; không còn worktree nhánh phụ. `~/DrawUI` là checkout lịch sử, không mặc định coi là nguồn Cloud hiện tại. Script `~/None/active/DrawUI/artifacts/build.sh` nằm ngoài repository; phải kiểm tra đích source thực tế của script trước khi khẳng định nó build checkout Cloud hiện tại.
  - Script build đặt **ngoài source** tại `~/None/active/DrawUI/artifacts/build.sh` (SHA256 `55ede010b113f3d99b1d0453ac4254f0c56123737315d83e8c693bce86edebd4`).
  - Source chỉ giữ mã ứng dụng và script vận hành/điều khiển (`capture_flow.sh`, `termux/orchestrator.sh`).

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
| **Debug APK** (`app-debug.apk`) | `68222562` bytes (`-59.0%` so với bản cũ 166.2 MB) | `690f3cadbcdcf6b0c18c9988a06aece691235e334821310e4aab42e9b7255faa` | **PASS** — `arm64-v8a`, `zipalign -P 16`, `targetSdk=37`; chạy thật Android 17 (`192.168.1.68:5555`, `pid=14977`, cold start `1934ms`, `0 crash`). |
| **Release APK** (`app-release.apk`, R8) | `36835245` bytes (`-46.0%` so với Debug mới) | `f1b9ea6ff76c356c2ebad6bc5ebb28fdf3d5e7c06f3cf6962705ab592e862f09` | **PASS** — R8 minify+shrink, PKCS12 (`tmp-smoke-pkcs12`) `v1=false/v2=true/v3=true`, `zipalign -P 16`, ELF telemetry=`PASS`. |
| **Release AAB** (`app-release.aab`, R8) | `16158424` bytes | `38372e1b02f9abfcebfddbcc4bb03ee17d07427979a4e2c43fe10b0f93b0600c` | **PASS** — `BundleConfig.pb + manifest + resources.pb + dex`, `jar verified.` trên `ab-build.sh v1.4.2`. |

### 6. SHA256 cấu hình lõi & Bản đồ Git (30 file)

```
8c6d61dbb0dfebfe808db985e711f5a3cb9230ca8965057c173a3bb4b7f3e774  .gitignore
52795b920c4b058222dd7a85d4213f6b188b12484fbc9269d39eed5d76d005cd  gradle/libs.versions.toml
f4c49e62fb85b21233201ba666b707b203497a77f37711624944aa58618f7500  settings.gradle.kts
e5531f277ccc9d892e70e9a6ff7c49b951d8e0d0789b0d47e01412d61df6575e  build.gradle.kts
36d2783652632b02eec1e85ae73f508477e1378766c7edbf44c8f7d52a213f50  gradle.properties
a1f4a42a663162acb81e9c4b63d410a5b21cc8efa17300522d5309d988193648  app/build.gradle.kts
43a9d4167d44c2b77dcdccfc67c3a738041c59d2d38cfa837ffb46a203a8ac76  app/proguard-rules.pro
0d104e4220966499f68aa5ab5bd90f68dc027c7b8f18997657870a70aaeb242c  app/src/main/AndroidManifest.xml
f45c4b15c703759828e9c80d23cc9abce0935bae7bf4f3acb26249b2126b0354  app/src/main/java/com/bosz/drawui/ui/MainActivity.kt
7e4574dafd53a98aba72a253fda6ebaf56585f64d67b98bcf6a5bd01ee682331  app/src/main/java/com/bosz/drawui/ui/SingleTabLayout.kt
```

```
.gitignore
app/build.gradle.kts
app/proguard-rules.pro
app/src/main/AndroidManifest.xml
app/src/main/java/com/bosz/drawui/data/opencv/TemplateMatcher.kt
app/src/main/java/com/bosz/drawui/data/storage/TempStorage.kt
app/src/main/java/com/bosz/drawui/domain/common/NodeExtractor.kt
app/src/main/java/com/bosz/drawui/domain/flow/FlowRunner.kt
app/src/main/java/com/bosz/drawui/domain/graph/GraphRunner.kt
app/src/main/java/com/bosz/drawui/domain/single/SingleRunner.kt
app/src/main/java/com/bosz/drawui/service/ActionReceiver.kt
app/src/main/java/com/bosz/drawui/service/CaptureReceiver.kt
app/src/main/java/com/bosz/drawui/service/DrawUiAccessibilityService.kt
app/src/main/java/com/bosz/drawui/service/OverlayService.kt
app/src/main/java/com/bosz/drawui/ui/CaptureManager.kt
app/src/main/java/com/bosz/drawui/ui/ExportManager.kt
app/src/main/java/com/bosz/drawui/ui/FlowTabLayout.kt
app/src/main/java/com/bosz/drawui/ui/GraphTabLayout.kt
app/src/main/java/com/bosz/drawui/ui/MainActivity.kt
app/src/main/java/com/bosz/drawui/ui/OverlayManager.kt
app/src/main/java/com/bosz/drawui/ui/SingleTabLayout.kt
app/src/main/java/com/bosz/drawui/ui/common/NodePanel.kt
app/src/main/res/values/strings.xml
app/src/main/res/xml/accessibility_service_config.xml
build.gradle.kts
capture_flow.sh
gradle.properties
gradle/libs.versions.toml
settings.gradle.kts
termux/orchestrator.sh
```


## Trạng thái Cloud-first — 2026-12-11

- Repository chuẩn: `ten-reepo-1`; nhánh chuẩn và nhánh mặc định: `main`.
- Source ứng dụng nằm dưới `DrawUi/`; hai sổ vận hành nằm tại root: `Anchor.md` và `Progress.md`.
- Checkout local nhánh chuẩn: `/data/data/com.termux/files/home/ten-reepo-1`.
- Nhánh `ai/add-project-ledgers` đã được merge và xóa cả trên GitHub lẫn local; worktree nhánh phụ không còn.
- HEAD trước lần cập nhật sổ này, sau pre-sync: `2b3921160cfcf88c3449d8adc30ed4517171e6e8`.
- GitHub MCP đã trả `403 Resource not accessible by integration` khi thử ghi file. Metadata repository vẫn báo quyền `push=true`; lỗi ghi được ghi nhận ở lớp tích hợp, không dùng đó làm bằng chứng rằng tài khoản GitHub thiếu quyền.
- Receiver đã có `android.permission.DUMP`; build/cài/broadcast dương tính được ghi nhận PASS ngày 2026-12-05. Kiểm thử âm tính vẫn chưa có bằng chứng.
- Bộ build `android-build v1.4.2` và các kết quả Debug/Release PASS là bằng chứng lịch sử ngày 2026-12-10; lượt cập nhật sổ này không chạy lại build.
- Không sửa mã nguồn trong lượt này. Không thay đổi `FlowRunner.kt` hoặc `CaptureReceiver.kt`.
