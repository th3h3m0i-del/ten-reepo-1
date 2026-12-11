# DrawUI — Progress

## Việc xong & bằng chứng
- [x] Chốt Định nghĩa + 3 tính năng + 2 cập nhật (kho tạm tự clear, OpenCV fallback) vào Anchor.md (2026-12-05 10:39).
- [x] Backup 2 sổ trước khi mutate: ~/None/backup/DrawUI/20261205_103927/
- [x] Xác nhận SHA256 mới: Anchor 3c29486a7685166fad6dcf01a5e436cd57bce4532af191f067dfc8a2fd059eae, Progress 1ce3fd55052b30ba468e15369095d26ade4e55c2be843cd559299ca1b0c090c1.

## Đang làm / tiếp theo
- (trống — bắt đầu mới theo sổ neo mới)

## Trạng thái nguồn
- Sạch (sổ tiến độ vừa được reset, Anchor.md mới đã ghi).

## Nghi vấn / chưa xác minh
- Không có.

## Việc dừng / loại & lý do
- Không có.

## Kết quả kiểm chứng gần nhất
- Run 2026-12-05 10:41: reset Progress.md, backup tại ~/None/backup/DrawUI/<session>/

## Cập nhật 20261205_105014 (Phase 1 — refactor cấu trúc package)

### Đã xong & bằng chứng
- Tạo cấu trúc package: ui/{single,flow,graph,common}, domain/{single,flow,graph,common}, data/{capture,storage,opencv}, service.
- Di chuyển 6 file .kt cũ vào đúng chỗ + sửa package declaration.
- Sửa AndroidManifest.xml (đổi path class).
- Build: FAIL (log: /data/data/com.termux/files/home/None/tmp/DrawUI/20261205_105014/build.log)

### Đang làm / tiếp theo
- Phase 2: Thêm OpenCV dependency + native lib + logic template matching.
- Phase 3: Implement OverlayService thật + panel Compose.
- Phase 4: Implement kho tạm + auto-clear + 3 chế độ chạy.

### Trạng thái nguồn
- Đã refactor cấu trúc package, build FAIL.

### Nghi vấn / chưa xác minh
- Nếu build FAIL, cần xem log để sửa import chéo package.

### Kết quả kiểm chứng gần nhất
- Run 20261205_105014: Phase 1 refactor cấu trúc package, build FAIL.

## Cập nhật 20261205_110122 (Phase 2 — OpenCV fallback)

### Đã xong & bằng chứng
- Thêm dependency OpenCV 4.10.0 vào build.gradle.kts.
- Tạo TemplateMatcher.kt với 2 hàm: findTemplate (1 vị trí) + findAllTemplates (nhiều vị trí).
- Build: PASS (log: /data/data/com.termux/files/home/None/active/DrawUI/artifacts/build_phase2_20261205_110122.log)

### Đang làm / tiếp theo
- Phase 3: Implement OverlayService thật + panel Compose.
- Phase 4: Implement kho tạm + auto-clear + 3 chế độ chạy.

### Trạng thái nguồn
- Đã thêm OpenCV, build PASS.

### Nghi vấn / chưa xác minh
- Nếu build FAIL, cần xem log để sửa (có thể do version OpenCV không tương thích).

### Kết quả kiểm chứng gần nhất
- Run 20261205_110122: Phase 2 thêm OpenCV, build PASS.

## Cập nhật 20261205_112547 (Phase 3 — OverlayService + panel Compose)

### Đã xong & bằng chứng
- Implement OverlayService thật (WindowManager + TYPE_APPLICATION_OVERLAY, vẽ overlay).
- Tạo NodePanel.kt (panel Compose: danh sách node, sửa action, xóa node, nút chốt JSON, nút vẽ lại overlay).
- Build: PASS (log: /data/data/com.termux/files/home/None/active/DrawUI/artifacts/build_phase3_20261205_112547.log)

### Đang làm / tiếp theo
- Phase 4: Implement kho tạm + auto-clear + 3 chế độ chạy.

### Trạng thái nguồn
- Đã implement OverlayService + panel, build PASS.

### Nghi vấn / chưa xác minh
- Nếu build FAIL, cần xem log để sửa (có thể do thiếu resource R hoặc import).

### Kết quả kiểm chứng gần nhất
- Run 20261205_112547: Phase 3 implement OverlayService + panel, build PASS.

## Cập nhật 20261205_112800 (Phase 4 — kho tạm + 3 runner)

### Đã xong & bằng chứng
- Tạo TempStorage.kt (kho tạm + auto-clear khi gián đoạn/hủy).
- Tạo SingleRunner.kt (chế độ đơn: ảnh tĩnh/UI tree → phân tích → panel → overlay → xuất JSON+PNG).
- Tạo FlowRunner.kt (chế độ flow: dump → quyết định → tap/input → lưu kho tạm → end → xuất kho chính).
- Tạo GraphRunner.kt (chế độ graph map: tự chạy phân tích app → log/JSON/PNG).
- Build: PASS (log: /data/data/com.termux/files/home/None/active/DrawUI/artifacts/build_phase4_20261205_112800.log)

### Đang làm / tiếp theo
- Implement logic thật cho 3 runner (hiện là skeleton TODO).
- Test end-to-end 3 chế độ.

### Trạng thái nguồn
- Đã tạo 4 file mới, build PASS.

### Nghi vấn / chưa xác minh
- Nếu build FAIL, cần xem log để sửa (có thể do import chéo package).

### Kết quả kiểm chứng gần nhất
- Run 20261205_112800: Phase 4 tạo 4 file mới, build PASS.

## Cập nhật 20261205_113109 (Phase 5a — SingleRunner)

### Đã xong & bằng chứng
- Implement SingleRunner thật: analyze (ưu tiên UI tree, TODO OpenCV), drawOverlay (WindowManager), removeOverlay, export (JSON vào cacheDir).
- Build: PASS (log: /data/data/com.termux/files/home/None/active/DrawUI/artifacts/build_phase5a_20261205_113109.log)

### Đang làm / tiếp theo
- Phase 5b: Implement FlowRunner (chạy thật + mô phỏng + kho tạm).
- Phase 5c: Implement GraphRunner (graph map + export).

### Trạng thái nguồn
- Đã implement SingleRunner, build PASS.

### Nghi vấn / chưa xác minh
- Phân tích ảnh tĩnh bằng OpenCV chưa có (cần template image).
- Export PNG full 2K chưa có (chỉ JSON).

### Kết quả kiểm chứng gần nhất
- Run 20261205_113109: Phase 5a implement SingleRunner, build PASS.

## Cập nhật 20261205_113235 (Phase 5b — FlowRunner)

### Đã xong & bằng chứng
- Implement FlowRunner thật: runFlow (tap/input + lưu kho tạm), simulateFlow (dry run), cancelFlow (clear tạm), endFlow (log + clear tạm).
- Build: PASS (log: /data/data/com.termux/files/home/None/active/DrawUI/artifacts/build_phase5b_20261205_113235.log)

### Đang làm / tiếp theo
- Phase 5c: Implement GraphRunner (graph map + export).

### Trạng thái nguồn
- Đã implement FlowRunner, build PASS.

### Nghi vấn / chưa xác minh
- endFlow chưa xuất kho chính (chỉ clear tạm).
- simulateFlow chưa vẽ overlay.

### Kết quả kiểm chứng gần nhất
- Run 20261205_113235: Phase 5b implement FlowRunner, build PASS.

## Cập nhật 20261205_113410 (Phase 5c — GraphRunner)

### Đã xong & bằng chứng
- Implement GraphRunner thật: runGraphMap (quét .kt, extract hàm, xuất JSON), export (kiểm JSON tồn tại).
- Build: PASS (log: /data/data/com.termux/files/home/None/active/DrawUI/artifacts/build_phase5c_20261205_113410.log)

### Đang làm / tiếp theo
- Test end-to-end 3 chế độ.
- Nâng cấp export PNG full 2K (before | after | panel meta).

### Trạng thái nguồn
- Đã implement GraphRunner, build PASS.

### Nghi vấn / chưa xác minh
- runGraphMap phụ thuộc đường dẫn source, có thể không tìm thấy trên device.
- export PNG chưa có.

### Kết quả kiểm chứng gần nhất
- Run 20261205_113410: Phase 5c implement GraphRunner, build PASS.

## Cập nhật 20261205_114536 (Upgrade 16 KB — OpenCV 4.12.0 + NDK r28 + zipalign -P 16)

### Đã xong & bằng chứng
- Upgrade OpenCV 4.10.0 → 4.12.0 (16 KB aligned).
- Thêm ndkVersion r28 vào defaultConfig.
- Sửa zipalign -P 16 trong build.sh.
- Build: PASS (log: /data/data/com.termux/files/home/None/active/DrawUI/artifacts/build_upgrade16k_20261205_114536.log)

### Đang làm / tiếp theo
- Test end-to-end lại 3 chế độ.
- Xác nhận không còn cảnh báo 16 KB.

### Trạng thái nguồn
- Đã upgrade OpenCV + NDK + zipalign, build PASS.

### Nghi vấn / chưa xác minh
- NDK r28 có thể cần tải về lần đầu (Gradle auto-download).
- OpenCV 4.12.0 cần verify runtime trên device.

### Kết quả kiểm chứng gần nhất
- Run 20261205_114536: Upgrade 16 KB, build PASS.

## Cập nhật 20261205_132748 (UI upgrade 3 tab)

### Đã xong & bằng chứng
- Rewrite MainActivity thành 3 tab (Đơn/Flow/Graph).
- Tích hợp NodePanel vào tab Đơn.
- Build: PASS (log: /data/data/com.termux/files/home/None/active/DrawUI/artifacts/build_ui_upgrade_20261205_132748.log)

### Đang làm / tiếp theo
- Test UI 3 tab trên device.
- Hoàn thiện TODO trong các nút.

### Trạng thái nguồn
- Đã rewrite MainActivity 3 tab, build PASS.

### Nghi vấn / chưa xác minh
- Các nút TODO chưa có logic thật.

### Kết quả kiểm chứng gần nhất
- Run 20261205_132748: UI upgrade 3 tab, build PASS.

## Cập nhật 20261205_133915 (Hoàn thiện logic nút TODO)

### Đã xong & bằng chứng
- Tab Đơn: Chốt JSON (kiểm file), Vẽ lại overlay (gọi captureAndDraw).
- Tab Flow: Bắt đầu (simulateFlow), Tap, Input, End Flow, Hủy (cancelFlow).
- Tab Graph: Chạy Graph Map (runGraphMap), Export (export).
- Build: FAIL (log: /data/data/com.termux/files/home/None/active/DrawUI/artifacts/build_ui_logic_20261205_133915.log)

### Đang làm / tiếp theo
- Test UI 3 tab trên device.

### Trạng thái nguồn
- Đã hoàn thiện logic nút TODO, build FAIL.

### Nghi vấn / chưa xác minh
- FlowRunner/GraphRunner cần test runtime.

### Kết quả kiểm chứng gần nhất
- Run 20261205_133915: Hoàn thiện logic nút TODO, build FAIL.

## Cập nhật 20261205_135326 (Sửa lỗi compile FlowRunner)

### Đã xong & bằng chứng
- Sửa FlowRunner(context) → FlowRunner(TempStorage(context)).
- Thêm import TempStorage.
- Build: PASS (log: /data/data/com.termux/files/home/None/active/DrawUI/artifacts/build_ui_logic_fix_20261205_135326.log)

### Đang làm / tiếp theo
- Test UI 3 tab trên device.

### Trạng thái nguồn
- Đã sửa lỗi compile, build PASS.

### Nghi vấn / chưa xác minh
- Chưa test runtime.

### Kết quả kiểm chứng gần nhất
- Run 20261205_135326: Sửa lỗi compile FlowRunner, build PASS.

## Cập nhật 20261205_190837 (đối chiếu source hiện tại với neo)

### Việc xong & bằng chứng
- Đã build PASS và cài thành công các lần: build_ui_toolchain 14:21, build_darkmode 14:46, build_add7buttons 15:06, build_fix7buttons 15:11 (log trong artifacts/; mỗi lần có BUILD_STATUS=PASS và INSTALL_STATUS=PASS).
- 18:07 backup MainActivity.kt, AndroidManifest.xml và hai sổ vào ~/None/backup/DrawUI/20261205_180721/ (cmp khớp gốc).
- 18:12 áp dụng bố cục thích ứng: theme Theme.Material.Light -> Theme.Material.NoActionBar, MainActivity.kt viết lại (enableEdgeToEdge, safeDrawingPadding, NavigationRail/TabRow, FlowRow, rememberSaveable). Đã xóa 7 nút Log.d trùng ở tab Đơn (trùng nút thật ở tab Flow/Graph).
- 18:13 build_ui_adaptive_20261205_181345.log: GRADLE_BUILD=PASS, APK_VERIFY=PASS, INSTALL=PASS, 0 cảnh báo kotlin. Máy báo lastUpdateTime 18:14:12.
- 18:21 dump UI cả ba tab (artifacts/window_dump_adaptive_*_20261205_182122.xml và screen_adaptive_*): ba tab nằm dưới status bar (y 197-262, trước đó 45-110), "Chế độ Đơn" y 360-455 không còn bị che, nút của NodePanel y 2506-2571 trên nav bar; Flow có Bắt đầu/Tap/Input/End Flow/Hủy + ô input; Graph có Chạy Graph Map/Export. Crash buffer không có dòng của app.
- 18:37 khảo sát máy: SYSTEM_ALERT_WINDOW allow; DrawUiAccessibilityService đang bật; Android 17 (API 37); tìm thấy dev.bosz.localfm và org.godotengine.editor.v4 (cả hai mở được bằng launcher intent).

### Đang làm / tiếp theo
- Đo bố cục ngang (rail + hai cột) và việc giữ tab khi xoay máy; phải chạy kiểu hẹn giờ vì Termux đang ở trước màn hình.
- Thêm nút chọn chế độ phân tích AUTO / UI tree / OpenCV theo neo.
- Cài cơ chế chọn và đưa app đích lên front: <queries> hẹp + launcher intent NEW_TASK + xác minh bằng sự kiện cửa sổ.
- Siết android:permission cho CaptureReceiver và ActionReceiver (đang exported="true" không có permission).
- Chạy ca thử: DrawUI, dev.bosz.localfm (UI tree), org.godotengine.editor.v4 (OpenCV); đo K và ngưỡng 0.8.
- Đo ngưỡng 10 s cho trigger gián đoạn.

### Trạng thái nguồn
- Build PASS 18:14; nguồn khớp ảnh chụp hash /data/data/com.termux/files/home/None/active/DrawUI/artifacts/source_hashes_adaptive_20261205_190837.txt. Không có Git.
- Chưa tuyên bố "Sạch": bố cục ngang chưa test.

### Nghi vấn / chưa xác minh
- Hai file tên toàn số ở gốc dự án (6127, 6456) xuất hiện trong danh sách thay đổi lúc build 18:13, không còn lúc 18:21; nguồn gốc chưa rõ.
- Log build 14:04 (clean_rebuild), 14:15 (wrapper), 14:17 (wrapper_fixed), 14:42 (logcat) tồn tại nhưng chưa đọc kết quả.
- Lệnh build 18:13 chạy 27.9 s, sát giới hạn 30 s của runner lệnh.
- Hành vi mở app từ nền trên HyperOS/Android 17 chưa đo.
- Các thiếu sót theo ghi chép cũ, chưa xác minh lại: xuất PNG chưa có (chỉ JSON), phân tích ảnh tĩnh bằng OpenCV chưa có, endFlow chưa xuất kho chính, simulateFlow chưa vẽ overlay, GraphRunner phụ thuộc đường dẫn nguồn trên máy. Đã thấy trực tiếp: nút Tap ở tab Flow gọi performTap(540, 1200) toạ độ cứng; nút Bắt đầu gọi simulateFlow(emptyList()).
- Mã nguồn chưa có UI chọn app đích (đã đọc trọn MainActivity.kt) và chưa thấy từ khoá mở app trong 12 file .kt.

### Việc dừng / loại & lý do
- Bỏ 7 nút Log.d ở tab Đơn: trùng nút thật ở Flow/Graph (bằng chứng diff 18:07).
- Khối kiểm tra ngang 18:24 dừng đúng thiết kế (FAIL: DrawUI không ở trước màn hình, Termux đang chiếm màn hình); chưa có số đo ngang.
- Khối ghi sổ 19:06 dừng ở precheck vì mẫu pgrep bắt nhầm Kotlin Compile Daemon thường trú; chưa chạm file nào; đã đổi mẫu kiểm tra.

### Đối chiếu section cũ
- [ĐÃ XỬ LÝ] "Cập nhật 20261205_105014": build FAIL, đã có build PASS ở 110122.
- [ĐÃ XỬ LÝ] "Cập nhật 20261205_133915": build FAIL, đã sửa và PASS ở 135326.
- [LỖI THỜI] "Đang làm: (trống — bắt đầu mới theo sổ neo mới)" ở section đầu: xem mục "Đang làm / tiếp theo" của section này.
- [LỖI THỜI] "Test UI 3 tab trên device" (13:53): đã làm các lần dump 13:59-18:21.
- [LỖI THỜI] các mục "Trạng thái nguồn" của section cũ: xem section này.

### Kết quả kiểm chứng gần nhất
- MainActivity.kt trước: 864228d68e3d8217e35035233b51b76936e3bd53cf7d9d58616021bb5ec049ad; sau: ba97ec034025d33e3cbd3b07c99531b52149c1b522bf32ccd7b8adcd642885ea.
- AndroidManifest.xml trước: e71257b78ea2dfd6c4b8bcee18f97481502c33d329d98ba48043ef2e89c2c10f; sau: 9201dc24108b0480003368243503e3f0652c24f5980d306a7783f81dd4d6dadf.
- app-debug.apk (18:14:09): 7cc1a1aff3295a45115abeadfe448799459e6fc110fcf0fba7853298ce70a4c5.
- Backup lần ghi sổ này: /data/data/com.termux/files/home/None/backup/DrawUI/20261205_190837 (Anchor.md.bak, Progress.md.bak). Hash hai sổ không ghi trong sổ theo điều chỉnh quy tắc 7; lấy từ output lệnh.

## Cập nhật 20261205_192838 (siết quyền receiver + sửa script)

### Việc xong & bằng chứng
- 19:26 backup AndroidManifest.xml và capture_flow.sh vào ~/None/backup/DrawUI/20261205_192632/ (cmp khớp gốc).
- 19:26 áp dụng: thêm `android:permission="android.permission.DUMP"` vào hai receiver (CaptureReceiver, ActionReceiver); sửa capture_flow.sh dòng 28 đổi `.CaptureReceiver` thành `.service.CaptureReceiver`. Diff chỉ thêm 2 dòng manifest, 1 dòng script đổi.
- 19:28 build_secperm_20261205_192838.log: BUILD SUCCESSFUL in 3s, BUILD_STATUS=PASS.
- 19:28 cài APK: Success, INSTALL_STATUS=PASS.
- 19:28 chạy capture_flow.sh: broadcast đến đúng `.service.CaptureReceiver`, `result=0`; logcat có "Capture triggered via broadcast", "Captured 18 nodes (com.termux)", "Exported JSON via MediaStore"; PNG và JSON được pull về artifacts. CAPTURE_FLOW_STATUS=PASS, BROADCAST_TEST=PASS.

### Trạng thái nguồn
- Build PASS 19:28. Hash mới: AndroidManifest.xml=5406ad0591607ed89f67e9769cac8b00cb3b96b2f309c513f8fba7c6ed61d1b8; capture_flow.sh=431d65767de2f72a19fac53d9181c4617308a06d059f4ab28b7636711b02a867; app-debug.apk=9f3896f13f93baa7dd365b7eed15693b0f8f4bfaf440bbd19fad7b3625f8cfb9.
- Chưa tuyên bố "Sạch": chưa test âm tính (app thường gọi broadcast bị từ chối).

### Nghi vấn / chưa xác minh
- Capture đang bắn vào Termux (18 nodes com.termux), chưa phải app đích; việc chọn và đưa app đích lên front là bước tiếp theo theo neo.
- Chưa test âm tính: chạy `am broadcast` trực tiếp trong Termux (không qua adb) để xác nhận app thường bị từ chối quyền DUMP.
- Hành vi mở app từ nền trên HyperOS/Android 17 chưa đo.
- Các thiếu sót theo ghi chép cũ, chưa xác minh lại: xuất PNG chưa có (chỉ JSON), phân tích ảnh tĩnh bằng OpenCV chưa có, endFlow chưa xuất kho chính, simulateFlow chưa vẽ overlay, GraphRunner phụ thuộc đường dẫn nguồn trên máy. Đã thấy trực tiếp: nút Tap ở tab Flow gọi performTap(540, 1200) toạ độ cứng; nút Bắt đầu gọi simulateFlow(emptyList()).

### Việc dừng / loại & lý do
- Khối 19:25 dừng ở bước 3 vì tao dùng `$m_new` trong heredoc Python không có nháy, Bash thay biến trước khi Python đọc; hai file đích chưa bị chạm, backup đã PASS. Đã sửa bằng cách export biến môi trường và đọc bằng os.environ trong Python.
- Khối 19:26 PASS, đã áp dụng cả hai thay đổi.

### Đối chiếu section cũ
- [ĐÃ XỬ LÝ] "Siết android:permission cho CaptureReceiver và ActionReceiver (đang exported=true không có permission)" ở section trước: đã làm ở 19:26, test PASS ở 19:28.
- [ĐÃ XỬ LÝ] "Lệnh build 18:13 chạy 27.9 s, sát giới hạn 30 s của runner lệnh" ở section trước: build 19:28 chỉ 3 s, không còn vấn đề.
- [LỖI THỜI] "Nghi vấn / chưa xác minh" của section trước về hai receiver exported không permission: xem section này.

### Kết quả kiểm chứng gần nhất
- AndroidManifest.xml: 5406ad0591607ed89f67e9769cac8b00cb3b96b2f309c513f8fba7c6ed61d1b8.
- capture_flow.sh: 431d65767de2f72a19fac53d9181c4617308a06d059f4ab28b7636711b02a867.
- app-debug.apk (19:28): 9f3896f13f93baa7dd365b7eed15693b0f8f4bfaf440bbd19fad7b3625f8cfb9.
- Backup lần ghi sổ này: ~/None/backup/DrawUI/20261205_192838/ (Progress.md.bak). Hash hai sổ không ghi trong sổ theo quy tắc 7; lấy từ output lệnh.

## 2026-12-05 21:38 - Bố cục mới (SingleTabLayout)
- Đã tách bố cục SingleTab ra file riêng (SingleTabLayout.kt).
- Đã sửa TabContent (gọi SingleTabLayout thay SingleTab).
- Build thành công (BUILD SUCCESSFUL in 6s).
- Cài thành công (Performing Streamed Install / Success).
- Dump UI xác nhận: package=com.bosz.drawui, có "Mở app đích" và "Package đích".
- Bố cục mới đã hiển thị.

## Cập nhật 20261210_170445 (Git + Nâng cấp build max-latest & OpenCV 5.1.0 + M3 1.5.0)

### Việc xong & bằng chứng
- Khởi tạo Git sạch cho `~/DrawUI` (nhánh `main`, baseline `4f38525`, nâng cấp `4426600`); thay trạm backup thủ công bằng Git.
- Dời toàn bộ bộ build cũ (`build.sh`, `gradlew*`, `gradle/wrapper`, `local.properties`, `.gradle`, `.kotlin`, `app/build`) sang `/data/data/com.termux/files/home/None/tmp/DrawUI/migrate_ab_20261210_161910_3570/legacy-build-removed`.
- Nâng cấp lên `android-build v1.4.2` (`max-latest`): Gradle `9.9.3`, AGP `9.5.3` Built-in Kotlin `2.5.0`, Compose BOM `2026.12.00` (`Material3 1.5.0`), `core-ktx 1.19.1`, `activity-compose 1.13.0`, `lifecycle 2.11.1`, **OpenCV `5.1.0`**, `org.json 20260814`, `compileSdk 37.2`, `targetSdk 37`, `minSdk 29`, `arm64-v8a`.
- Vá 2 dòng tương thích Material 3 `1.5.0` (`ExposedDropdownMenuAnchorType.PrimaryEditable`) tại `MainActivity.kt:131` và `SingleTabLayout.kt:118`.
- Viết mới script build ngoài source tại `~/None/active/DrawUI/artifacts/build.sh` (SHA256 `55ede010b113f3d99b1d0453ac4254f0c56123737315d83e8c693bce86edebd4`; hậu kiểm `zipalign -P 16` + ADB IP động cứng cổng `:5555`).
- Kiểm chứng Debug + cài chạy thật Android 17 PASS: `app-debug.apk` (`68222562` bytes, `-59.0%` so với bản cũ 166.2 MB, SHA256 `690f3cadbcdcf6b0c18c9988a06aece691235e334821310e4aab42e9b7255faa`, `192.168.1.68:5555`, `pid=14977`, cold start `1934ms`, 0 crash).
- Kiểm chứng Release R8 APK + AAB (`tmp-smoke-pkcs12`) PASS: `app-release.apk` (`36835245` bytes, `-46.0%`, SHA256 `f1b9ea6ff76c356c2ebad6bc5ebb28fdf3d5e7c06f3cf6962705ab592e862f09`, v2+v3, ELF=`PASS`); `app-release.aab` (`16158424` bytes, SHA256 `38372e1b02f9abfcebfddbcc4bb03ee17d07427979a4e2c43fe10b0f93b0600c`, `jar verified.`).
- Cập nhật trọn bộ hướng dẫn build Debug + Release vào `Anchor.md` của `DrawUI` và đã đồng bộ luật ADB cứng cổng `:5555` sang `local-fm`.

### Trạng thái nguồn
- Git `~/DrawUI`: **SẠCH** (`main @ 4426600`, 0 file bẩn, build Debug + Release + runtime Android 17 PASS).

### Đối chiếu section cũ
- [ĐÃ XỬ LÝ] Toolchain cũ trỏ `multi-action` (Gradle 8.11.1 / AGP 8.10.1 / API 36 / OpenCV 4.12.0 / APK 166 MB đa ABI / thiếu Git / không có Release R8): đã thay thế hoàn toàn bằng `android-build v1.4.2` + Git + OpenCV `5.1.0`.

### Kết quả kiểm chứng gần nhất
- `artifacts/build.sh`: `55ede010b113f3d99b1d0453ac4254f0c56123737315d83e8c693bce86edebd4`
- `app-debug.apk`: `690f3cadbcdcf6b0c18c9988a06aece691235e334821310e4aab42e9b7255faa`
- `app-release.apk`: `f1b9ea6ff76c356c2ebad6bc5ebb28fdf3d5e7c06f3cf6962705ab592e862f09`
- `app-release.aab`: `38372e1b02f9abfcebfddbcc4bb03ee17d07427979a4e2c43fe10b0f93b0600c`

## Cập nhật 20261210_174247 (Dọn kho tạm & Kết phiên — 2026-12-10 17:42 +0700)

### Việc xong & bằng chứng
- Dọn sạch `~/None/tmp/DrawUI/`: `1.1G` (`92` mục) -> `4.0K` (`0` mục); giữ nguyên `~/None/backup/DrawUI/`, `~/None/active/DrawUI/` và toàn bộ mã nguồn (cấu hình gốc đã khóa trong Git baseline `4f38525`).

### Trạng thái nguồn
- Git `~/DrawUI`: **SẠCH** (`main @ 4426600`).


## Cập nhật 20261211_001440 (đồng bộ lại sổ Cloud-first)

### Việc xong & bằng chứng
- Chuyển thao tác cập nhật sổ sang worktree local `ai/add-project-ledgers` vì thao tác ghi qua GitHub MCP trả `403 Resource not accessible by integration`.
- Đối chiếu và sửa thông tin Anchor: trạng thái quyền receiver, đường dẫn nguồn Cloud và ranh giới giữa checkout lịch sử với worktree hiện tại.
- Ghi nhận rõ kiểm thử âm tính của receiver chưa được xác minh; không nâng trạng thái này thành PASS.
- HEAD trước cập nhật, sau pre-sync: `886003a0384bdef13a92327677db8f9f109fe761`.
- Backup hai sổ trước khi sửa: `/data/data/com.termux/files/home/None/backup/DrawUI/20261211_001440`.
- Cập nhật chỉ giới hạn ở `.dossier/Anchor.md` và `.dossier/Progress.md`; không sửa mã ứng dụng.

### Đã hoàn tất đồng bộ Cloud
- `giit sync` đã đẩy commit `b2b77319f5ee0ecfdd2af744293c5cfec841df7d` lên `origin/ai/add-project-ledgers`.
- Hậu kiểm lượt đồng bộ trước: SHA local và remote cùng `b2b77319f5ee0ecfdd2af744293c5cfec841df7d`; worktree `CLEAN`.
- Phạm vi thay đổi lượt trước chỉ gồm `.dossier/Anchor.md` và `.dossier/Progress.md`; không sửa mã ứng dụng.

### Đang làm / tiếp theo
- Kiểm tra và tạo Pull Request từ `ai/add-project-ledgers` vào `main`.
- Chờ review; không tự merge.

### Trạng thái nguồn
- Không chạy build hoặc kiểm thử Android trong lượt cập nhật tài liệu này.
- Không tuyên bố build/runtime mới PASS; bằng chứng build gần nhất vẫn là mốc 2026-12-10.

### Nghi vấn / chưa xác minh
- Chưa kiểm tra script build ngoài repository `~/None/active/DrawUI/artifacts/build.sh` đang trỏ tới checkout source nào.
- Chưa có kiểm thử âm tính chứng minh app thông thường không thể gửi broadcast tới hai receiver.


## Cập nhật 20261211_011436 (merge sổ vận hành và xóa nhánh phụ)

### Việc xong & bằng chứng
- Đã merge `ai/add-project-ledgers` vào `main`; commit kết quả: `2b3921160cfcf88c3449d8adc30ed4517171e6e8`.
- Đã xác minh `main` và `origin/main` cùng SHA `2b3921160cfcf88c3449d8adc30ed4517171e6e8` sau merge.
- Đã xóa nhánh `ai/add-project-ledgers` trên GitHub, ref local và worktree local.
- Hậu kiểm: GitHub chỉ còn nhánh `main`; `main` không đổi SHA sau khi xóa nhánh phụ.
- `Anchor.md` và `Progress.md` được đặt tại root repository; đã đọc lại nội dung trên Cloud sau merge.
- Runtime xóa nhánh: `DELETE PASS`, exit `0`; pre-sync và post-sync đều khớp, không có commit mới.
- Cập nhật section này chỉ nhằm đồng bộ tài liệu với trạng thái repo; không sửa mã ứng dụng, không chạy build hoặc kiểm thử Android.

### Trạng thái nguồn
- Repository chuẩn: `th3h3m0i-del/ten-reepo-1`, nhánh `main`.
- Commit nguồn hiện tại trước cập nhật sổ: `2b3921160cfcf88c3449d8adc30ed4517171e6e8`.
- Nhánh phụ và worktree của `ai/add-project-ledgers` đã bị xóa.
- Việc cập nhật hai sổ trong lượt này chưa được commit/đẩy; cần hậu kiểm diff và duyệt riêng trước khi commit/đẩy.

### Đối chiếu section cũ
- [ĐÃ XỬ LÝ] Các ghi chép cho rằng nhánh làm việc là `ai/add-project-ledgers`, hai sổ nằm trong `.dossier/` và worktree nhánh phụ còn tồn tại: trạng thái sau merge là `main`, hai sổ ở root, nhánh phụ đã bị xóa.
- Giữ nguyên các section lịch sử trước đó; không xóa nội dung cũ.
