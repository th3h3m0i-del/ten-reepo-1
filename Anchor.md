# DRAWUI — ANCHOR KIẾN TRÚC CHUẨN

> **Document ID:** DRAWUI-ANCHOR
> **Revision:** 0.2.3 — architecture lock
> **Ngày cập nhật:** 12/12/2026
> **Trạng thái:** Kiến trúc nền và bộ cấu hình mục tiêu đã được duyệt/khóa tại revision 0.2.3; tương thích, tích hợp và build thực tế vẫn được đánh dấu riêng.
> **Phạm vi:** Ứng dụng DrawUI mới, Android native, cài đặt cá nhân trên Android 17 trở lên.

---

## 0. Cách đọc và quy ước trạng thái

Tài liệu này là bản Anchor chuẩn duy nhất cho DrawUI mới. Nội dung từ kiến trúc v0.1, phụ lục v0.2 và Amendment v0.2.2 đã được hợp nhất vào đúng một cấu trúc. Các phụ lục lặp, bảng checkbox cũ và câu hỏi đã được quyết định không còn là nguồn quyết định song song.

### 0.1. Trạng thái quyết định

| Trạng thái | Ý nghĩa |
|---|---|
| `APPROVED` | Người dùng đã duyệt quyết định hoặc hướng kiến trúc. |
| `PROPOSED` | Phương án thiết kế đang đề xuất; chưa được coi là quyết định cuối. |
| `UNVERIFIED` | Chưa có phép đo hoặc kiểm thử thực tế đủ để kết luận. |
| `DEFERRED` | Cố ý để mở; cần quyết định ở giai đoạn được chỉ định. |
| `OUT_OF_SCOPE` | Không thuộc phạm vi DrawUI mới hoặc bị loại khỏi thiết kế. |

Một quyết định `APPROVED` về kiến trúc không đồng nghĩa tính năng đã được triển khai hoặc kiểm chứng. Một thư viện có phiên bản được ghi trong tài liệu cũng không đồng nghĩa phiên bản đó đã được xác nhận tương thích.

### 0.2. Quy tắc bằng chứng

- Chỉ ghi `PASS` khi có kết quả đo hoặc kiểm thử cụ thể.
- Không có bằng chứng thì giữ `UNVERIFIED`, không suy diễn thành `PASS`.
- Phân biệt rõ: quyết định sản phẩm, đề xuất kỹ thuật, trạng thái môi trường đã khảo sát và trạng thái tích hợp thực tế.
- Mọi trạng thái môi trường có ngày khảo sát chỉ mô tả thời điểm khảo sát; phải đo lại trước khi build hoặc tích hợp.
- Không tự thay phương pháp phân tích, hành động Template hoặc nguồn dữ liệu khi phương án được chỉ định không khả dụng.

### 0.3. Thứ tự ưu tiên nguồn chuẩn

1. Quyết định được người dùng duyệt trong Decision Register của tài liệu này.
2. Thiết kế Figma đã duyệt và đặc tả PNG Full/Crop đã duyệt.
3. Source DrawUI mới được tạo sau này, nếu có, cùng các kiểm thử đã PASS.
4. Các ghi chú kỹ thuật được đánh dấu `PROPOSED` hoặc `UNVERIFIED`.

Source và kiến trúc DrawUI cũ không phải nguồn kế thừa của dự án mới.

---

## 1. Tổng quan sản phẩm và phạm vi

### 1.1. Mục tiêu

DrawUI là ứng dụng Android dùng để phân tích giao diện ứng dụng, xác định các thành phần giao diện (`Node`), mô tả hành động và chuyển tiếp giữa các màn hình, sau đó tổ chức dữ liệu thành ba loại tài liệu độc lập:

- **Build:** Một màn hình hoặc ảnh giao diện, gồm ảnh gốc, Nodes, Node Transitions, dữ liệu phân tích và lớp chú thích.
- **Flow:** Một tập hợp màn hình được kết nối thành đồ thị chuyển tiếp. Hỗ trợ mô phỏng Offline và ghi nhận Live.
- **Template:** Quy trình có thể tái sử dụng, gồm các bước phân tích, hành động và điều kiện kiểm tra.

Ba loại tài liệu có ba Vault độc lập: `Build Vault`, `Flow Vault` và `Template Vault`. Cùng sử dụng mô hình dữ liệu nền và hợp đồng `Action Record`.

### 1.2. Hai môi trường làm việc

**Offline**
- Làm việc với ảnh và dữ liệu đã lưu.
- Không cần mở ứng dụng đích.
- Hỗ trợ phân tích, chỉnh sửa, mô phỏng và xuất dữ liệu cục bộ.

**Live**
- Làm việc với màn hình thực tế của thiết bị.
- Ghi nhận trạng thái Before/After và Action.
- Sử dụng các năng lực Android đã được người dùng cấp quyền.
- Có trạng thái phiên, Pause/Resume/Stop, điểm dừng an toàn và lưu phần dữ liệu đã hoàn thành.

### 1.3. Mục tiêu kỹ thuật

1. Local-first; không cần máy chủ cho chức năng cốt lõi.
2. Dữ liệu có thể lưu, mở lại và tiếp tục chỉnh sửa.
3. Build, Flow và Template dùng chung mô hình dữ liệu nền nhưng không nhập nhằng vòng đời.
4. Phân tích, chụp màn hình, thao tác thiết bị và xuất ảnh là các module độc lập.
5. Lỗi một tính năng không được làm hỏng dữ liệu của tính năng khác.
6. Không âm thầm đổi phương pháp phân tích hoặc sửa hành động đã định nghĩa trong Template.
7. Phiên Live có khả năng dừng, lưu checkpoint và ghi nhận gián đoạn.
8. AI chỉ hỗ trợ phân tích/gợi ý; không trực tiếp phát lệnh thao tác hoặc lệnh hệ thống.

### 1.4. Phạm vi được duyệt và ngoài phạm vi

| Hạng mục | Trạng thái | Ghi chú |
|---|---|---|
| Ứng dụng Android native mới | `APPROVED` | Không kế thừa source/kiến trúc DrawUI cũ. |
| Phân phối cá nhân, cài APK riêng | `APPROVED` | Không đặt mục tiêu phát hành công khai/Google Play trong phạm vi hiện tại. |
| Android 17 trở lên | `APPROVED` | `minSdk=37`, `targetSdk=37`; compile API 37, minor API 2. Build thực tế vẫn phải xác minh. |
| Xử lý cốt lõi tại thiết bị | `APPROVED` | Không tự gửi ảnh hoặc dữ liệu dự án lên Cloud. |
| Tài khoản/máy chủ bắt buộc | `OUT_OF_SCOPE` | Không cần cho chức năng cốt lõi. |
| Vượt qua `FLAG_SECURE` hoặc cơ chế bảo vệ nội dung | `OUT_OF_SCOPE` | Phải tôn trọng giới hạn Android và ứng dụng đích. |
| Tự bật Developer Options/Wireless Debugging hoặc tự phê duyệt ghép đôi | `OUT_OF_SCOPE` | Người dùng thao tác thủ công trong Android. |
| Tự thực thi shell tùy ý do AI/Template sinh ra | `OUT_OF_SCOPE` | Chỉ action ID cố định, allowlist và tham số có kiểu. |
| Tái sử dụng source DrawUI cũ | `OUT_OF_SCOPE` | Không khảo sát hoặc lấy lại logic cũ để triển khai mới. |

---

## 2. Nguyên tắc kiến trúc

### 2.1. Phân lớp

| Lớp | Trách nhiệm |
|---|---|
| Presentation | Màn hình, điều hướng, trạng thái giao diện và thao tác người dùng. |
| Domain | Quy tắc nghiệp vụ, Use Case, mô hình trạng thái và các hợp đồng/port. |
| Data | Repository, database, file store, lịch sử và phục hồi. |
| Platform | Adapter Android: Accessibility, capture, overlay, Termux/ADB và năng lực thiết bị. |

Quy tắc phụ thuộc:

- Presentation không gọi trực tiếp DAO, hệ thống tệp hoặc Android Service.
- Domain không phụ thuộc Compose, Activity, Android Context hoặc module triển khai Platform.
- Platform triển khai các hợp đồng do Domain/API định nghĩa; không chứa quy tắc nghiệp vụ Build/Flow/Template.
- Data triển khai Repository; UI không truy cập trực tiếp Data Source.
- `app` là composition root, nơi ghép implementation và cấu hình phụ thuộc.

### 2.2. Luồng dữ liệu một chiều

```text
User Action
   ↓
Feature UI
   ↓
ViewModel / UI State
   ↓
Use Case
   ↓
Repository / Domain Port
   ↓
Data hoặc Platform Adapter
   ↓
Result / Domain Event
   ↓
UI State
```

Mỗi màn hình giữ trạng thái riêng. ViewModel phát trạng thái bất biến bằng `StateFlow`; UI quan sát trạng thái và gửi intent ngược về ViewModel. Không giữ dữ liệu nghiệp vụ quan trọng trong Activity vì Activity có thể bị Android hủy/tạo lại.

### 2.3. Nguồn dữ liệu chuẩn

| Dữ liệu | Nguồn chuẩn |
|---|---|
| Dữ liệu nghiệp vụ có cấu trúc | Room 3.0.3 (`androidx.room3`), dùng `AndroidSQLiteDriver` qua SQLite Framework. |
| Ảnh và tệp nhị phân | App-private File Store. |
| Thiết lập ứng dụng | DataStore. |
| Ảnh xem trước/cache | Cache có thể tái tạo; không phải dữ liệu gốc. |
| PNG/JSON đã xuất | Bản xuất độc lập; không thay thế dữ liệu nội bộ. |

### 2.4. Tính xác định và khả năng truy vết

- Mỗi tài liệu, Revision, Node, Action và phiên chạy có ID ổn định.
- Kết quả phân tích lưu phương pháp, nguồn dữ liệu, thời điểm và độ tin cậy nếu có.
- Hợp nhất nhiều bộ phân tích không được xóa nguồn gốc ban đầu.
- Một bước chưa đạt điều kiện không được tự động cho phép bước kế tiếp.
- Dữ liệu chưa đầy đủ phải thể hiện rõ; không tự thay bằng giá trị giả định.

---

## 3. Mô hình dữ liệu nghiệp vụ

### 3.1. Workspace

`Workspace` là phạm vi chứa dữ liệu của một phiên làm việc. Một Workspace có thể chứa nhiều Build, Flow, Template, Execution Session và tài sản liên quan.

### 3.2. Build

Build đại diện cho một màn hình giao diện. Dữ liệu tối thiểu:

- `buildId`, `workspaceId`, tên và thời điểm tạo/cập nhật.
- `screenSnapshotId` và tham chiếu tài sản ảnh gốc bất biến.
- `screenGeometry`: kích thước pixel, density, hướng màn hình và hệ tọa độ.
- Danh sách Nodes và Node Transitions.
- Annotations/Overlay Geometry.
- Analysis Result và nguồn dữ liệu.
- Revision và Action Records liên quan.

Build phải mở lại được với đầy đủ dữ liệu đã lưu, không chỉ ảnh nguồn.

### 3.3. Node

Node là thành phần giao diện được hệ thống nhận diện hoặc vùng do người dùng tự định nghĩa.

| Thuộc tính | Ý nghĩa |
|---|---|
| `nodeId` | ID ổn định. |
| `screenRevisionId` | Revision màn hình sở hữu Node. |
| `bounds` | Hình chữ nhật trong hệ tọa độ màn hình nguồn. |
| `label` | Tên/nội dung nhận diện hoặc do người dùng đặt. |
| `role` | Button, Text, Input, Image, Container hoặc Unknown. |
| `className` | Tên lớp giao diện nếu thu thập được. |
| `packageName` | Ứng dụng sở hữu Node nếu xác định được. |
| `source` | Accessibility, Vision, OCR, Hybrid hoặc Manual. |
| `confidence` | Độ tin cậy nếu nguồn cung cấp. |
| `isEditable` | Có cho phép người dùng chỉnh sửa hay không. |

Node do hệ thống phát hiện và Node do người dùng tạo phải phân biệt được nguồn gốc. Người dùng có thể di chuyển, đổi kích thước, đổi tên và sửa thuộc tính Node.

### 3.4. Node Transition và Flow Edge

- **Node Transition:** Hành động/chuyển tiếp xuất phát từ một Node; có thể tồn tại trong Build dù chưa xác định màn hình đích.
- **Flow Edge:** Liên kết Flow Screen nguồn với Flow Screen đích và tham chiếu Node Transition tương ứng.

Không tự suy đoán hoặc tự nối màn hình chưa được người dùng xác nhận.

### 3.5. Flow

Flow là đồ thị gồm Flow Screen và Flow Edge.

- Flow Screen tham chiếu Build Revision bất biến.
- Flow có ID, Revision, danh sách màn hình/edge và màn hình bắt đầu.
- Hỗ trợ nhánh/vòng lặp khi người dùng định nghĩa.
- Có trạng thái mô phỏng, Action Records và lịch sử chỉnh sửa.
- Khi mô phỏng, người dùng chọn Edge; không tự chọn nhánh.

### 3.6. Template

Template là quy trình tái sử dụng, không phải bản sao của một phiên Live đã chạy. Template gồm các Template Step.

| Trường | Ý nghĩa |
|---|---|
| `stepId` | ID ổn định của bước. |
| `stepType` | Phân tích, hành động, chờ, kiểm tra hoặc checkpoint. |
| `analysisMethod` | Phương pháp được chỉ định. |
| `targetSelector` | Quy tắc xác định Node đích. |
| `actionSpecification` | Hành động đã định nghĩa. |
| `expectedResult` | Kết quả mong đợi. |
| `timeout` | Thời gian chờ tối đa. |
| `retryPolicy` | Chính sách thử lại được cấu hình; mặc định không tự thử lại. |
| `onFailure` | Quy tắc dừng khi thất bại. |

Template gốc không bị thay đổi trong quá trình chạy. Mỗi lần chạy tạo Execution Session riêng.

### 3.7. Action Record — hợp đồng dữ liệu chung

`Action Record` là hợp đồng dữ liệu trung tâm giữa Build, Flow, Template Run và PNG Export.

Các trường cốt lõi:

- `actionId` ổn định và duy nhất.
- `sequence` thứ tự trong luồng.
- `workspaceId` và tham chiếu Build/Flow/Template Run.
- `nodeId` liên quan nếu có.
- `actionType` và Action Specification đã thực hiện.
- Before Snapshot và After Snapshot.
- Node Bounds trước/sau và Overlay Geometry.
- Analysis Method, Metadata, timestamp, kết quả và trạng thái.
- Phiên bản schema dữ liệu.

Cùng một `actionId` phải được dùng trong Build/Flow/Template Run, ảnh Full, ảnh Crop, Metadata Panel và JSON Manifest. Module không được tự tạo ID khác cho cùng một Action.

### 3.8. Revision và tính bất biến

- Flow tham chiếu Build Revision bất biến, không phụ thuộc sửa đổi Build mới hơn.
- Template Run không sửa Template gốc.
- Action đã hoàn thành không bị xóa chỉ vì người dùng Stop hoặc phiên bị gián đoạn.
- Chỉnh sửa tạo Revision mới theo quy tắc lưu đã chọn; không âm thầm ghi đè dữ liệu lịch sử.

---

## 4. Kiến trúc module và ranh giới phụ thuộc

### 4.1. Cây module mục tiêu

```text
DrawUI/
├── app/
│   ├── Application
│   ├── MainActivity
│   ├── AppGraph / DI Composition Root
│   └── AndroidManifest
│
├── core/
│   ├── common/                 # Result, Error, ID, Clock, Dispatcher
│   ├── model/                  # Domain data types
│   ├── domain/                 # Use Case, Repository và Platform Port
│   ├── designsystem/           # Theme, typography, tokens, shared UI
│   ├── navigation/             # Navigation3 setup và Back Stack
│   │
│   ├── data/                   # Repository implementations
│   ├── database/               # Room entities, DAO, migration
│   ├── datastore/              # User/app preferences
│   ├── filesystem/             # Asset store, checksum, atomic file ops
│   │
│   ├── analysis-api/           # Hợp đồng Analysis Provider
│   ├── analysis/               # Điều phối/hợp nhất kết quả
│   ├── analysis-accessibility/ # Chuyển Accessibility tree thành Node
│   ├── analysis-vision/        # Phân tích hình học/ảnh, OpenCV adapter
│   ├── analysis-ocr/           # Văn bản và bounding box
│   ├── analysis-genai/         # AI on-device tùy chọn
│   │
│   ├── platform-capture/       # Accessibility screenshot/MediaProjection
│   ├── platform-accessibility/ # AccessibilityService và thao tác cho phép
│   ├── platform-overlay/       # Accessibility Overlay / app overlay fallback
│   ├── termux-bridge/          # RUN_COMMAND và callback
│   ├── platform-adb/           # Kết nối và lệnh ADB allowlisted
│   ├── device-capabilities/    # Kiểm tra năng lực thực tế
│   │
│   ├── session/                # Live Session state và checkpoint
│   ├── execution/              # Template Execution Engine
│   ├── export-image/           # Full/Crop/Overlay/Metadata PNG
│   └── export-json/            # JSON schema và Manifest
│
└── feature/
    ├── home/
    ├── build/
    ├── flow/
    ├── template/
    ├── vault/
    ├── live-session/
    ├── permissions/
    └── settings/
```

Cây trên là ranh giới kiến trúc đã chốt. Cấu hình mục tiêu gồm 34 module Gradle: 1 `app`, 25 `core` và 8 `feature`. Đây là số lượng/ranh giới được duyệt, không phải bằng chứng các module đã được tạo trong source repo.

### 4.2. Trách nhiệm chính

| Module | Trách nhiệm |
|---|---|
| `app` | Khởi tạo ứng dụng, Manifest và ghép implementation. |
| `common` | Kiểu Result/Error, ID, Clock, Dispatcher và tiện ích thuần. |
| `model` | Kiểu dữ liệu nghiệp vụ thuần Kotlin. |
| `domain` | Use Case, Repository contract và Platform port. |
| `designsystem` | Theme, token, typography và UI component dùng chung. |
| `navigation` | Back Stack, route và điều phối điều hướng. |
| `data` | Repository triển khai quy tắc truy xuất/lưu dữ liệu. |
| `database` | Schema, DAO, migration và transaction Room. |
| `datastore` | Tùy chọn và cấu hình người dùng. |
| `filesystem` | Tài sản, đường dẫn, checksum, atomic write và phục hồi. |
| `analysis-api` | Hợp đồng đầu vào/đầu ra của bộ phân tích. |
| `analysis` | Điều phối và hợp nhất các Analysis Provider. |
| `analysis-accessibility` | Chuyển dữ liệu Accessibility thành Node. |
| `analysis-vision` | Phân tích vùng/hình học ảnh. |
| `analysis-ocr` | Nhận diện chữ và bounding box; không tự chọn hành động. |
| `analysis-genai` | Gợi ý ngữ nghĩa/Metadata bằng mô hình on-device; tùy chọn. |
| `platform-capture` | Chụp ảnh qua Accessibility hoặc MediaProjection. |
| `platform-accessibility` | Đọc cây và thực hiện thao tác được cho phép. |
| `platform-overlay` | Bong bóng, mini popup và expanded overlay. |
| `termux-bridge` | Gọi Termux qua RUN_COMMAND; nhận trạng thái/kết quả. |
| `platform-adb` | Adapter ADB dùng Termux Bridge. |
| `device-capabilities` | Đo trạng thái quyền, service, thiết bị và bridge. |
| `session` | State machine, checkpoint và vòng đời Live Session. |
| `execution` | Đọc Template Step, chạy điều kiện/hành động và ghi Action. |
| `export-image` | Dựng Full/Crop, Overlay, Metadata và batch. |
| `export-json` | Xuất dữ liệu có schema version và Manifest. |
| `feature/*` | UI và tương tác theo từng nghiệp vụ. |

### 4.3. Quy tắc phụ thuộc

```text
feature/*
   ├── core:designsystem
   ├── core:navigation
   └── core:domain + core:model

core:data
   ├── core:domain + core:model
   ├── core:database
   ├── core:datastore
   └── core:filesystem

core:analysis
   └── core:analysis-api + core:model

core:analysis-accessibility
   ├── core:analysis-api
   └── domain/platform ports

core:analysis-vision / analysis-ocr / analysis-genai
   ├── core:analysis-api
   └── core:model

core:platform-adb
   └── core:termux-bridge + domain/platform ports

core:execution
   ├── core:domain
   ├── core:session
   └── core:model

core:export-image
   ├── core:model
   └── core:filesystem

app
   └── composition root: kết nối các implementation
```

Quy tắc bắt buộc:

- Feature không gọi DAO trực tiếp.
- Feature không tự quản lý MediaProjection hoặc ADB process.
- Export Image không phụ thuộc UI của Build/Flow/Template.
- Execution không phụ thuộc Compose.
- Domain không phụ thuộc Android implementation.
- AI không gọi trực tiếp Accessibility, ADB hoặc shell.
- Không tạo vòng phụ thuộc giữa Analysis, Platform, Data và Feature.

---

## 5. UI/UX, điều hướng và cửa sổ nổi

### 5.1. Nguồn chuẩn UI

Thiết kế Figma đã được duyệt là nguồn chuẩn cho giao diện:

- **Figma file key:** `c0i10G7ckZ0Xa7FPaHzp62`
- **Figma URL:** https://www.figma.com/design/c0i10G7ckZ0Xa7FPaHzp62

Không tự thiết kế lại bố cục đã duyệt nếu chưa có giới hạn kỹ thuật hoặc mâu thuẫn nghiệp vụ được xác nhận. Thiết kế Figma không thay thế đặc tả hành vi và dữ liệu.

### 5.2. Hướng dẫn thị giác

| Thành phần | Định hướng |
|---|---|
| Nền | Cosmic Black, Midnight Navy, Graphite. |
| Build | Amber, Orange, Coral. |
| Flow | Silver, Platinum. |
| Template | Jade, Emerald. |
| Chữ | Trắng/xám theo cấp tương phản. |
| Cảnh báo | Dùng màu trạng thái; không thay màu nhận diện module. |

Tỷ trọng thẩm mỹ tham chiếu: 85% nền tối trung tính, 15% màu nhận diện/điểm nhấn. Giá trị cụ thể phải đối chiếu Figma.

### 5.3. Điều hướng

- Một Activity chính.
- Jetpack Compose và Navigation3 là hướng kiến trúc đã duyệt.
- Home là màn hình gốc.
- 13 màn hình phụ theo thiết kế có nút Back riêng.
- Back phải điều khiển Navigation Back Stack đúng hành vi prototype `GO_BACK`.
- Không tạo bản sao màn hình/tài liệu khi mở lại tài liệu đang tồn tại.
- Hệ thống nút Cancel/Stop nhỏ và vị trí theo thiết kế đã duyệt.

### 5.4. Floating UI

Ba trạng thái hiển thị:

1. **Floating Bubble:** bong bóng nhỏ trên ứng dụng đích.
2. **Mini Popup:** bảng điều khiển thu gọn.
3. **Expanded:** đưa DrawUI lên trước để thao tác đầy đủ.

Yêu cầu:
- Kéo thả, thu gọn/mở rộng và đóng độc lập.
- Có trạng thái Live và nút Stop rõ ràng.
- Ẩn trước khi chụp ảnh để tránh lọt vào ảnh Before/After.
- Đóng cửa sổ không đồng nghĩa xóa dữ liệu hoặc tự Stop nếu người dùng chưa yêu cầu; vòng đời phải theo Session Controller.
- UI overlay không chứa logic điều khiển Session.

### 5.5. Màu sắc và component

Design System là module dùng chung. Mọi component có trạng thái disabled/loading/error/selected khi cần. Không để màu module thay thế màu trạng thái cảnh báo hoặc an toàn.

---

### 5.6. Figma UI Architecture Snapshot — Fallback khi API bị giới hạn

**Mục đích và trạng thái bằng chứng**

- Figma nguồn chuẩn: `https://www.figma.com/design/c0i10G7ckZ0Xa7FPaHzp62` (file key `c0i10G7ckZ0Xa7FPaHzp62`).
- Đây là bản ghi dự phòng từ inventory Figma đã khảo sát trước đó và số liệu đã lưu tại `Progress.md` mục 12. Không phải bản đồng bộ mới nhất từ Figma.
- Lần gọi lại Figma MCP ngày 2026-12-13 bị giới hạn lượt gọi của gói Starter; không lấy được metadata, screenshot hoặc interaction detail mới.
- Khi Figma API không truy cập được, dùng mục này làm nguồn fallback có giới hạn. Không tự suy đoán node ID, tọa độ, kích thước component, spacing, corner radius, variant hoặc hành vi chưa được ghi nhận.

**5.6.1. Inventory đã biết**

- Trang `01 — Foundations`: nền tảng màu sắc, typography và metric.
- Trang `02 — Components`: bộ component dùng chung.
- Trang `03 — Screens & Prototype`: màn hình và luồng tương tác.
- Inventory trước đó ghi nhận 14 màn hình chính, 2 Live mini overlays và 38 prototype interactions.
- Hệ biến đã ghi nhận: 17 semantic color variables, 17 primitive color variables, 19 metric/motion variables và 9 text styles.
- Home frame đã được ghi nhận ở kích thước tham chiếu `390 × 844`.

**5.6.2. Visual tokens fallback**

| Vai trò | Giá trị đã ghi nhận |
|---|---|
| Canvas | `#070A10` |
| Surface | `#0B1019` |
| Elevated surface | `#121A25` |
| Primary text | `#EAF0F6` |
| Secondary text | `#8291A3` |
| Build accent | `#F47C3C` |
| Flow accent | `#BCC8D4` |
| Template accent | `#48B783` |
| Typeface | `Inter` |
| Touch target tối thiểu | `48 px` |
| Motion durations đã ghi nhận | `120 / 200 / 320 ms` |

Các giá trị trên là snapshot fallback đã thu thập trước lần bị giới hạn API; cần đối chiếu lại với Figma khi quota được khôi phục. Không tự gán từng motion duration cho một animation cụ thể nếu chưa có mapping.

**5.6.3. Home và điều hướng đã biết**

- Home là màn hình gốc của ứng dụng, tham chiếu frame `390 × 844`.
- Từ Home có luồng tới `Target App Picker`.
- Ba Workspace Cards dẫn tới `Build Vault`, `Flow` và `Template` tương ứng.
- Lối tắt Android Permissions dẫn tới màn hình quyền.
- Anchor mục 5.3 quy định 13 màn hình phụ có nút Back; thao tác Back phải thực hiện đúng prototype `GO_BACK` qua Navigation Back Stack.
- Khi mở lại tài liệu đã tồn tại, không tạo bản sao màn hình/tài liệu.
- Inventory trước đó có 38 prototype interactions nhưng bản fallback này không có danh sách đầy đủ từng interaction, trigger, destination và transition animation.

**5.6.4. Ánh xạ kiến trúc giao diện sang module Android**

| Module / file | Trách nhiệm giao diện |
|---|---|
| `app/.../MainActivity.kt` | Single Activity, chỉ khởi tạo Compose entry; không giữ state nghiệp vụ quan trọng. |
| `app/.../AppGraph.kt` | Composition root, ghép DrawUI Theme, Navigation Host và destination graph. |
| `core/navigation` | Route/NavKey có kiểu, Navigation3 Host, Back Stack và xử lý `GO_BACK`. |
| `core/designsystem` | Semantic color tokens, Inter typography, Theme và component dùng chung. |
| `feature/home` | HomeScreen, HomeUiState và HomeViewModel; state phát qua StateFlow. |
| Destination modules | Ở Chặng 1 chỉ cần route/placeholder đủ xác minh điều hướng; chưa triển khai nghiệp vụ Build, Flow, Template hoặc quyền Android thật. |

Luồng UI giữ một chiều theo mục 2.2: User Action → Feature UI → ViewModel/UI State → Use Case → Repository/Platform Port. Presentation không gọi trực tiếp DAO, File Store hoặc Android Service. Home chỉ điều phối hiển thị và điều hướng; không chứa nghiệp vụ của Build/Flow/Template.

**5.6.5. Component contract cho Chặng 1**

- Component dùng chung dự kiến cần có: Button, Workspace Card và Status Pill; đây là phạm vi triển khai đã ghi ở `Progress.md` mục 12.2, không phải khẳng định rằng source đã có implementation.
- Component phải hỗ trợ trạng thái `disabled`, `loading`, `error` và `selected` khi phù hợp.
- Workspace Card phải giữ màu nhận diện: Build `#F47C3C`, Flow `#BCC8D4`, Template `#48B783`; màu trạng thái cảnh báo/an toàn không được thay bằng màu nhận diện module.
- Vùng chạm không nhỏ hơn `48 px`; typography dùng Inter theo snapshot. Spacing, radius, elevation, icon, font weight và line-height chi tiết vẫn `UNVERIFIED` cho đến khi có Figma node/screenshot.

**5.6.6. Live overlay boundary**

- Anchor mục 5.4 là hợp đồng hành vi chính: Floating Bubble, Mini Popup và Expanded là ba trạng thái hiển thị.
- Inventory Figma trước đó có 2 Live mini overlay components. Bản fallback không suy đoán tên node hoặc variant cụ thể của hai component này.
- Overlay chỉ là lớp trình bày; không chứa logic điều khiển Live Session. Đóng cửa sổ không tự xóa dữ liệu hoặc tự Stop session.

**5.6.7. Dữ liệu còn thiếu và quy tắc phục hồi**

- Chưa có node IDs, cây layer chi tiết, screenshot mới, bounds, spacing, radius, component properties/variants hoặc bảng đầy đủ 38 prototype interactions trong snapshot này.
- Khi Figma API hoạt động lại, phải khảo sát lại ba trang, lấy screenshot Home và các component liên quan, lấy interaction detail và đối chiếu từng route/Back behavior trước khi chốt UI implementation.
- Nếu một quyết định triển khai phụ thuộc vào dữ liệu đang thiếu, trạng thái là `UNKNOWN`; không tự điền bằng phỏng đoán và không tuyên bố UI fidelity `PASS`.
- Mục 5.6 là bản ghi fallback bổ sung cho Anchor revision 0.2.3; không mở khóa hoặc thay đổi các quyết định kiến trúc, dependency, SDK hay topology module đã khóa.
## 6. Kiến trúc phân tích giao diện

### 6.1. Các nguồn phân tích

| Phương pháp | Nguồn dữ liệu | Vai trò |
|---|---|---|
| Accessibility | Cây giao diện Android | Cấu trúc, nhãn, role, bounds khi được cung cấp. |
| Vision | Ảnh màn hình | Hình học, biên, vùng và thành phần trực quan. |
| OCR | Ảnh màn hình | Văn bản và bounding box. |
| Hybrid | Nhiều nguồn | Hợp nhất theo quy tắc xác định, giữ nguồn gốc. |
| GenAI | Dữ liệu được chọn trên thiết bị | Gợi ý ngữ nghĩa/diễn giải; không là nguồn tọa độ hoặc lệnh thực thi có thẩm quyền. |
| Manual | Người dùng | Node/thuộc tính do người dùng tạo hoặc sửa. |

### 6.2. Analysis API

Mỗi Provider nhận input có định danh và hệ tọa độ rõ ràng, trả về danh sách candidate Node cùng metadata nguồn. Hợp đồng phải mang:

- ID của input snapshot/revision.
- Method/provider và version.
- Bounds trong hệ tọa độ đã khai báo.
- Text/label và role nếu có.
- Confidence nếu provider cung cấp.
- Trạng thái `SUCCESS`, `PARTIAL`, `UNAVAILABLE` hoặc `FAILED`.
- Thông tin lỗi có thể chẩn đoán; không chứa dữ liệu nhạy cảm không cần thiết.

### 6.3. Accessibility Analysis

Nguồn từ `platform-accessibility`. Quy trình: lấy cây được phép truy xuất → duyệt Node → đọc thuộc tính → chuẩn hóa tọa độ → map sang Node model → lưu nguồn.

Không giả định mọi ứng dụng cung cấp đầy đủ cây. Canvas, SurfaceView, custom drawing, nội dung bảo vệ hoặc cấu trúc bị giới hạn có thể không cung cấp kết quả mong muốn.

### 6.4. Vision Analysis

Nguồn là ảnh màn hình/snapshot. Có thể phân tích biên, vùng hình học, component candidate và bounding box. OpenCV đặt sau adapter riêng để có thể thay đổi thuật toán/thư viện mà không ảnh hưởng Domain.

### 6.5. OCR

OCR chỉ cung cấp text, bounding box, ngôn ngữ/độ tin cậy nếu provider hỗ trợ, source asset và method. OCR không tự quyết định Node nào được click hoặc hành động nào phải thực hiện.

### 6.6. Hybrid Analysis

Hợp nhất Accessibility, Vision và OCR theo quy tắc minh bạch:

1. Chuẩn hóa hệ tọa độ.
2. So khớp bounds/vùng giao nhau.
3. So khớp label/role/thuộc tính nếu có.
4. Phân biệt Node trùng và Node độc lập.
5. Giữ danh sách nguồn gốc và kết quả từng provider.
6. Ghi rõ provider không khả dụng hoặc lỗi.

Không xóa provenance. Nếu một Template chỉ định một method cụ thể, không tự chuyển sang method khác khi method đó không khả dụng.

Ngưỡng matching và confidence chỉ được khóa sau khi có bộ ảnh kiểm thử đại diện.

### 6.7. GenAI on-device

GenAI là module tùy chọn. Có thể gợi ý mô tả giao diện, so sánh ngữ nghĩa Before/After, loại Node và Metadata. Kết quả phải được parse theo schema, validate kiểu dữ liệu và đối chiếu hình học trước khi lưu.

AI không được:
- Tự gửi click/swipe/gesture.
- Gọi ADB hoặc shell.
- Thay đổi Template.
- Tự quyết định bỏ qua điểm dừng bảo vệ.
- Ghi đè Node/Action mà không qua quy tắc nghiệp vụ và quyền chỉnh sửa.

Nếu AICore/Gemini Nano không khả dụng, các chức năng cốt lõi phải tiếp tục bằng nguồn phân tích còn lại khi phù hợp.

---

## 7. Live Session và nền tảng Android

### 7.1. Tách năng lực Android

| Năng lực | Cơ chế chính |
|---|---|
| Đọc cây giao diện | AccessibilityService |
| Gửi thao tác được cho phép | AccessibilityService |
| Chụp cửa sổ/màn hình | Accessibility screenshot API khi đáp ứng; MediaProjection dự phòng |
| Floating UI | Accessibility Overlay ưu tiên; Application Overlay dự phòng |
| Chạy tác vụ Live cần tiến trình foreground | Foreground Service phù hợp quy định Android |
| Trạng thái thiết bị/bridge | Device Capabilities + Termux Bridge + Platform ADB |

Không gom tất cả dưới một quyền tổng quát. Chỉ yêu cầu quyền khi người dùng mở chức năng cần nó.

### 7.2. Capture Architecture

Ưu tiên chụp qua Accessibility Screenshot API khi API và ứng dụng đích hỗ trợ. MediaProjection là đường dự phòng cho trường hợp cần capture toàn màn hình hoặc Accessibility capture không đáp ứng.

```text
CAPTURE REQUEST
   ↓
Accessibility Screenshot (ưu tiên nếu khả dụng)
   ├── Window Screenshot
   └── Display Screenshot
   ↓ (nếu không đáp ứng và người dùng đã cấp quyền)
MediaProjection
   ↓
Validate Frame → Create Snapshot Asset → Action Record
```

Với MediaProjection:
- Người dùng phải cấp quyền theo yêu cầu hệ thống cho từng phiên.
- Foreground Service phải đúng loại khi Android yêu cầu.
- Tài nguyên VirtualDisplay/frame phải được giải phóng khi dừng.
- Không giả định token có thể khôi phục sau khi tiến trình bị hủy.
- Nội dung `FLAG_SECURE` có thể không chụp được; không tìm cách vượt giới hạn này.

Việc duy trì một MediaProjection/VirtualDisplay cho nhiều frame trong cùng phiên là hướng thiết kế cần kiểm chứng trên API mục tiêu, không được coi là đã PASS chỉ dựa vào sơ đồ kiến trúc.

### 7.3. AccessibilityService

Capability chỉ bật ở mức cần thiết, có thể gồm:
- `canRetrieveWindowContent`.
- `canPerformGestures`.
- `canTakeScreenshot` nếu API và thiết bị hỗ trợ.
- `FLAG_RETRIEVE_INTERACTIVE_WINDOWS`.
- `FLAG_INCLUDE_NOT_IMPORTANT_VIEWS` chỉ là tùy chọn vì có thể làm cây lớn và tăng chi phí xử lý.

Người dùng phải tự bật AccessibilityService trong cài đặt Android. Nếu service mất kết nối hoặc thiếu capability, tác vụ phụ thuộc phải chuyển `BLOCKED`/`FAILED`; không âm thầm chuyển sang Vision.

### 7.4. Overlay

Ưu tiên `TYPE_ACCESSIBILITY_OVERLAY` khi phù hợp và service đã kết nối. `TYPE_APPLICATION_OVERLAY` là phương án dự phòng, yêu cầu người dùng cấp `SYSTEM_ALERT_WINDOW`.

Overlay phải:
- Có thể ẩn trước capture.
- Biến mất khi quyền/service bị thu hồi.
- Không duy trì điều khiển sau Stop.
- Không che khuất nội dung ứng dụng đích quá mức cần thiết.

### 7.5. Live Session State Machine

```text
CREATED
   ↓
PERMISSION_PENDING
   ↓
STARTING
   ↓
RUNNING ↔ PAUSED
   ↓
STOPPING
   ↓
STOPPED

Các nhánh bất thường: BLOCKED / FAILED / INTERRUPTED
```

| Trạng thái | Ý nghĩa |
|---|---|
| `CREATED` | Session đã tạo. |
| `PERMISSION_PENDING` | Chờ người dùng cấp quyền. |
| `STARTING` | Khởi tạo service/capture/bridge cần thiết. |
| `RUNNING` | Đang thực hiện. |
| `PAUSED` | Tạm dừng, dữ liệu đã ghi vẫn giữ. |
| `STOPPING` | Đang dừng và giải phóng tài nguyên. |
| `STOPPED` | Kết thúc bình thường. |
| `BLOCKED` | Thiếu quyền/năng lực hoặc gặp điểm dừng bảo vệ. |
| `FAILED` | Lỗi vận hành không thể tiếp tục. |
| `INTERRUPTED` | Bị Android/hệ thống/tiến trình làm gián đoạn. |

Khi tiến trình bị hủy, dữ liệu đã commit vẫn phải tồn tại. Khi mở lại ứng dụng, Session từng RUNNING nhưng không còn tiến trình tương ứng phải được kiểm tra và chuyển `INTERRUPTED`. Không cam kết khôi phục MediaProjection token.

### 7.6. Quy tắc phục hồi

- Action đã commit không mất khi Stop hoặc bị gián đoạn.
- Checkpoint ghi rõ Step/Action cuối đã hoàn thành.
- Resume chỉ được tiếp tục khi điều kiện trước bước kế tiếp được kiểm tra lại.
- Không tự chạy lại một hành động có thể gây tác động lặp nếu chưa có idempotency/Retry Policy rõ ràng.

---

## 8. Termux Bridge và Platform ADB

### 8.1. Mục tiêu và ranh giới

Termux là môi trường thực thi các thao tác ADB được kiểm soát. DrawUI giao tiếp qua Termux `RUN_COMMAND` Intent và callback/PendingIntent.

Hai module:
- `core:termux-bridge`: kiểm tra Termux, RUN_COMMAND, action ID, tham số, timeout, hủy và kết quả.
- `core:platform-adb`: điều phối ADB trên nền Termux Bridge, kiểm tra endpoint/trạng thái thiết bị và chuẩn hóa kết quả.

### 8.2. Hợp đồng gọi lệnh an toàn

- Chỉ gọi action ID đã đăng ký trong allowlist.
- Mỗi action ánh xạ tới script/thao tác cố định đã kiểm tra.
- Tham số có kiểu dữ liệu, giới hạn độ dài/giá trị và được validate trước khi gửi.
- Không ghép dữ liệu đầu vào thành chuỗi shell tùy ý.
- AI và Template không được sinh lệnh shell tùy ý.
- Không ghi pairing code, private key hoặc thông tin xác thực vào log.
- Mọi action trả về stdout/stderr đã chuẩn hóa, exit code, timeout và trạng thái.
- Action không nằm trong allowlist hoặc tham số sai phải bị từ chối trước khi thực thi.

### 8.3. Phát hiện IP động

Thứ tự nguồn:

1. Android `ConnectivityManager`, `NetworkCallback`, `LinkProperties`.
2. Termux:API `termux-wifi-connectioninfo`.
3. `ifconfig` làm phương án dự phòng.

Không hardcode `wlan0` hoặc IP hiện tại. Không dùng `ip addr`/`ip route` chạy trực tiếp trong Termux làm nguồn IP chính vì giới hạn quyền netlink trên Android.

### 8.4. Quy tắc ADB endpoint

- Địa chỉ IP được phát hiện tại thời điểm chạy.
- Endpoint TCP/IP đích đã duyệt: `<IP_ĐỘNG>:5555`.
- Không tự chuyển sang cổng động khác khi endpoint 5555 không hoạt động.
- Cổng Wireless Debugging Pairing do Android cấp là cổng riêng, có thể thay đổi; không đồng nhất nó với TCP endpoint 5555.
- Việc kích hoạt chế độ TCP/IP 5555 chỉ thực hiện sau một phiên ADB được ủy quyền và theo hành động đã được người dùng duyệt.
- Không giả định kết nối 5555 tồn tại sau reboot, đổi IP, tắt Wireless Debugging hoặc thay đổi trạng thái thiết bị.

### 8.5. Điều kiện READY và lỗi

READY chỉ khi các kiểm tra runtime liên quan đều đạt:
- Termux được cài và tương thích.
- RUN_COMMAND được phép và callback hoạt động.
- ADB binary chạy được.
- `adb devices -l` cho thiết bị mục tiêu trạng thái `device`.
- Endpoint IP động:5555 kết nối được.
- Danh tính shell và quyền thực tế đã xác định.

ADB shell là UID `shell`/SELinux shell context, không phải root. Không thiết kế tính năng cần root dựa trên giả định sai.

Khi mất kết nối, IP đổi, endpoint sai, trạng thái thiết bị khác `device`, callback timeout hoặc lệnh bị từ chối, tác vụ phụ thuộc phải chuyển `BLOCKED` hoặc `FAILED` theo loại lỗi. Không bỏ qua lỗi hoặc chuyển sang cổng khác.

### 8.6. Trạng thái khảo sát đã có

Các giá trị dưới đây là kết quả khảo sát thiết bị trước đó, không phải bảo đảm trạng thái hiện tại:

| Hạng mục | Kết quả khảo sát | Giới hạn kết luận |
|---|---|---|
| Termux | 0.118.3 | Phải đo lại trước tích hợp. |
| ADB | 37.0.0p1 | Phải đo lại trước tích hợp. |
| Termux:API | 0.60.0 | Phải đo lại trước tích hợp. |
| IP hiện tại/endpoint 5555 | Đã kết nối tại thời điểm khảo sát; `adb devices -l` từng hiển thị endpoint `:5555` trạng thái `device`. | Không chứng minh endpoint bền sau reboot/đổi IP. |
| UID shell | Đã xác định là shell, không phải root. | Không cấp thêm quyền ngoài shell. |
| ConnectivityManager trong app | `UNVERIFIED` | Chưa tích hợp callback thực tế. |
| RUN_COMMAND end-to-end từ DrawUI | `UNVERIFIED` | Chưa kiểm chứng end-to-end. |
| Phục hồi sau đổi IP/reboot | `UNVERIFIED` | Chưa kiểm thử. |

---

## 9. Template Execution Engine — Automatic Mode

### 9.1. Hành vi đã duyệt

Sau khi người dùng Start một Template Session, Template Runner tự động chạy các Step theo thứ tự đã định nghĩa; không yêu cầu xác nhận từng Step thông thường.

Người dùng luôn có quyền:
- Pause.
- Resume sau khi kiểm tra lại năng lực/điều kiện.
- Stop.
- Theo dõi Step hiện tại.
- Xem Action đã ghi.
- Giữ lại phần kết quả đã hoàn thành.

### 9.2. Luồng thực thi

```text
USER START
   ↓
CHECK CAPABILITIES
   ↓
CREATE EXECUTION SESSION
   ↓
LOAD TEMPLATE REVISION
   ↓
READ STEP
   ↓
CHECK PRECONDITIONS
   ↓
CAPTURE BEFORE (nếu yêu cầu)
   ↓
ANALYZE BY EXACT METHOD
   ↓
RESOLVE TARGET
   ↓
EXECUTE SPECIFIED ACTION
   ↓
CAPTURE AFTER (nếu yêu cầu)
   ↓
VALIDATE EXPECTED RESULT
   ↓
COMMIT ACTION / CHECKPOINT
   ↓
NEXT STEP hoặc COMPLETE
```

### 9.3. Hợp đồng Step

Mỗi Step phải định nghĩa rõ:
- Step ID và thứ tự.
- Phương pháp phân tích chính xác.
- Selector/điều kiện xác định đích.
- Hành động được phép.
- Điều kiện trước và kết quả mong đợi.
- Timeout.
- Retry Policy và số lần tối đa nếu được cấu hình.
- Điều kiện dừng và xử lý thất bại.
- Action ID hoặc quy tắc tạo Action ID ổn định.

Mặc định không tự retry. Không tìm thấy Node, kết quả sai, method không khả dụng, quyền mất hoặc timeout phải dừng/Pause theo policy và ghi bằng chứng.

### 9.4. Điểm dừng bảo vệ

Dừng tự động và yêu cầu người dùng xử lý khi gặp:
- Hộp thoại cấp quyền hệ thống.
- Thanh toán, giao dịch hoặc xác nhận tài chính.
- Nhập mật khẩu, OTP hoặc thông tin bí mật.
- Hộp thoại bảo mật của Android.
- Màn hình khóa hoặc nội dung được bảo vệ.
- Secure window/`FLAG_SECURE`.
- Quyền/service/ADB bắt buộc bị thu hồi hoặc mất.
- Trạng thái màn hình bất ngờ hoặc vượt phạm vi Template.

Không tự xác nhận các hộp thoại nhạy cảm. Không tự thay đổi Template để vượt qua điểm dừng.

### 9.5. Kiểm soát vòng lặp và AI

- Có giới hạn thời gian toàn phiên, số lần lặp và số Action.
- Có phát hiện trạng thái màn hình lặp lại.
- Nút Stop độc lập với Template Runner.
- AI chỉ đưa gợi ý có cấu trúc; Execution Engine chỉ thực thi Action Specification đã được xác định và validate.

---

## 10. PNG Export Engine — Full / Crop

`core:export-image` là module độc lập. Build, Flow và Template Run chỉ cung cấp Action Record theo hợp đồng chung. Export không gọi trực tiếp logic UI của từng Feature.

### 10.1. Hợp đồng đầu vào

Mỗi Action đủ điều kiện xuất cần:
- Action ID và Sequence.
- Before Asset và After Asset.
- Node Geometry/Overlay Geometry.
- Action Type và Metadata.
- Screen Geometry và hệ tọa độ nguồn.

Thiếu Before hoặc After thì Action không đủ điều kiện xuất hoàn chỉnh. Không tự thay ảnh thiếu bằng ảnh khác.

### 10.2. Bố cục bốn panel

Mỗi Action tạo một hàng gồm đúng bốn panel theo thứ tự:

1. **Before:** ảnh màn hình trước hành động.
2. **Action Overlay:** ảnh Before có hình biểu diễn hành động trên Node.
3. **After:** ảnh màn hình sau hành động.
4. **Metadata:** thông tin của Action.

Mỗi Action chiếm một hàng; các Action xếp dọc theo thứ tự. Bốn panel xếp ngang.

### 10.3. Full Variant

- Giữ toàn cảnh màn hình.
- Tối đa **3 Action/ảnh**.
- Giữ thứ tự gốc.
- Trên 3 Action thì chia batch liên tiếp.

Ví dụ 8 Action: Full `[1,2,3]`, `[4,5,6]`, `[7,8]`.

### 10.4. Crop Variant

- Giữ bốn panel giống Full.
- Phóng gần vùng Node/Action nhưng giữ đủ ngữ cảnh.
- Tối đa **5 Action/ảnh**.
- Trên 5 Action thì chia batch liên tiếp.
- Crop bổ sung cho Full, không thay thế Full.

Ví dụ 8 Action: Crop `[1,2,3,4,5]`, `[6,7,8]`.

### 10.5. Crop Engine và tọa độ

1. Đọc tọa độ Node Before và After.
2. Đọc Overlay Geometry.
3. Tính vùng bao phủ cần giữ, xét cả vị trí trước/sau khi Node dịch chuyển.
4. Thêm padding phù hợp.
5. Giới hạn crop trong ảnh nguồn.
6. Tạo phép biến đổi tọa độ nguồn → crop output.
7. Áp dụng phép biến đổi nhất quán cho Before, Overlay và After.

Không vẽ Overlay bằng tọa độ ảnh gốc trực tiếp lên ảnh đã Crop nếu chưa biến đổi tọa độ. Nếu không đủ dữ liệu để tạo crop chính xác, đánh dấu Action không đủ điều kiện và báo rõ.

### 10.6. Overlay Renderer

Các kiểu biểu diễn có thể gồm khung Node, điểm chạm, mũi tên, đường gesture và vùng nhấn mạnh. Hình vẽ chỉ dựa trên Action đã ghi nhận, không tự suy diễn hành động.

### 10.7. Metadata Panel

Bộ trường Metadata được duyệt gồm các trường nghiệp vụ trong Action Record, tối thiểu:
- Action ID.
- Sequence.
- Action Type.
- Node ID và tên Node nếu có.
- Màn hình nguồn/đích nếu có.
- Analysis Method.
- Timestamp.
- Kết quả/trạng thái.
- Thông tin bổ sung đã có trong dữ liệu nguồn.

Metadata của hàng phải liên kết bằng Action ID, không dựa vào chỉ số mảng.

### 10.8. Batch Splitter và tính toàn vẹn

```text
FULL batch size = 3
CROP batch size = 5
```

Full và Crop giữ cùng thứ tự Action. Không bỏ, nhân đôi, đảo thứ tự hoặc tạo ID mới khi chia batch.

### 10.9. Export Manifest và tên tệp

Manifest JSON ghi:
- Export Job ID.
- Nguồn Build/Flow/Template Run và Revision.
- Danh sách Action ID.
- Danh sách ảnh Full/Crop và Action thuộc từng ảnh.
- Kích thước, phiên bản Render Engine và SHA256 từng tệp.
- Thời điểm tạo và trạng thái từng phần.

Tên tệp tham chiếu:

```text
<document-id>_FULL_001.png
<document-id>_FULL_002.png
<document-id>_CROP_001.png
<document-id>_CROP_002.png
<document-id>_manifest.json
```

Tên thực tế phải tránh ghi đè; có thể thêm session ID hoặc timestamp.

### 10.10. Ghi tệp an toàn

- Chỉ xuất Action được chọn.
- Validate Before, After, Geometry và Metadata trước khi render.
- Báo danh sách Action lỗi; không xóa chúng khỏi tài liệu gốc.
- Ghi vào tệp tạm, kiểm tra nội dung/checksum, sau đó mới chuyển tới vị trí đích.
- Lỗi export không được làm hỏng Build/Flow/Template.

PNG là định dạng ảnh chính; Manifest JSON đi kèm để truy vết.

---

## 11. Database, File Store và phục hồi

### 11.1. Dữ liệu có cấu trúc

Database dự kiến lưu Workspace, Build, Build Revision, Screen Snapshot Metadata, Node, Node Transition, Flow, Flow Screen, Flow Edge, Template, Template Step, Execution Session, Action Record, Export Job và Asset Metadata.

Room 3.0.3 (`androidx.room3`) là lựa chọn duy nhất. `AndroidSQLiteDriver` qua SQLite Framework là driver mục tiêu; không đưa Room 2 vào source. API/compiler/driver và build thực tế vẫn `UNVERIFIED`; lỗi tương thích thì dừng, không hạ về Room 2.

### 11.2. File Store

```text
files/
├── workspaces/
│   └── <workspace-id>/
│       ├── builds/
│       ├── flows/
│       ├── templates/
│       ├── snapshots/
│       ├── overlays/
│       ├── exports/
│       └── manifests/
└── cache/
```

Ảnh gốc bất biến. Ảnh xử lý, preview và ảnh export là tài sản riêng. Database lưu đường dẫn/metadata, không nhúng ảnh PNG lớn vào bảng.

### 11.3. Transaction Database và File

Room và File Store không chung transaction nguyên tử. Quy trình ghi hai giai đoạn:

1. Ghi tài sản vào vùng tạm.
2. Kiểm tra định dạng, kích thước và checksum.
3. Chuyển tệp tới vị trí chính thức.
4. Ghi metadata/quan hệ bằng transaction Room.
5. Nếu lỗi, ghi trạng thái phục hồi; không xóa ảnh gốc.
6. Có tác vụ phát hiện tệp mồ côi và bản ghi thiếu tài sản.

### 11.4. Dọn dẹp và phục hồi

- Không xóa dữ liệu gốc chỉ vì export thất bại.
- Cache có thể tái tạo; dữ liệu nguồn không được coi là cache.
- Session RUNNING không còn tiến trình tương ứng khi mở app phải được đánh dấu INTERRUPTED sau khi kiểm tra.
- Không tự xóa file mồ côi khi chưa có chính sách và bằng chứng an toàn.

### 11.5. Xuất ra ngoài

Dữ liệu nội bộ nằm trong app-private storage. Dùng Storage Access Framework hoặc MediaStore tùy loại dữ liệu và quyền người dùng. Khi Android cho phép persist URI permission, lưu quyền truy cập dài hạn phù hợp.

---

## 12. Bảo mật và quyền riêng tư

### 12.1. Local-first

- Ảnh màn hình, database, Action Record, PNG và JSON xử lý cục bộ.
- Không tự tải ảnh/metadata lên máy chủ.
- Không yêu cầu tài khoản/API key cho chức năng cốt lõi.
- Không lưu token hoặc thông tin đăng nhập của ứng dụng đích.
- Không ghi nội dung màn hình nhạy cảm vào Logcat.
- Không khai báo quyền mạng nếu không có chức năng cụ thể cần; mọi ngoại lệ phải được ghi trong Decision Register và lý do.

### 12.2. Quyền Android

Mỗi quyền/năng lực có mục đích, trạng thái runtime, hướng dẫn cấp, cách mở Settings và xử lý khi bị từ chối/thu hồi. Không xin tất cả quyền ngay khi cài.

Không mặc định yêu cầu `MANAGE_EXTERNAL_STORAGE`, `WRITE_SECURE_SETTINGS`, quyền quản trị thiết bị hoặc root. Dùng app-private storage và SAF trước.

### 12.3. Live Session

- Có thông báo foreground phù hợp khi hệ điều hành yêu cầu.
- Có trạng thái rõ ràng và nút Stop.
- Dừng capture/overlay/ADB process khi người dùng Stop.
- Giải phóng tài nguyên khi phiên kết thúc.
- Không âm thầm tự khởi động lại sau khi tiến trình bị hệ thống chấm dứt.

### 12.4. ADB Bridge

Pairing code, private key, token hoặc thông tin xác thực không được ghi log, xuất vào Metadata hoặc lưu dưới dạng văn bản thuần không cần thiết. Không có đường gọi shell tùy ý từ AI/Template/UI.

---

## 13. Hiệu năng, độ ổn định và xử lý lỗi

### 13.1. Quản lý ảnh/RAM

- Không giữ tất cả ảnh gốc, Before, After, Crop và export trong RAM cùng lúc.
- Lưu asset gốc trên đĩa; UI dùng preview có kích thước phù hợp.
- Render PNG theo batch; giải phóng bitmap sau khi sử dụng.
- Kiểm tra dung lượng trống trước công việc nặng.
- Có tiến độ, trạng thái hủy và lỗi cụ thể cho export.

### 13.2. Tác vụ nền

- Live operation dùng cơ chế foreground phù hợp Android.
- WorkManager chỉ cho tác vụ nền có thể trì hoãn như export/preview/kiểm tra dữ liệu.
- Không dùng WorkManager để giữ MediaProjection hoặc duy trì điều khiển app đích.

### 13.3. Danh sách lỗi bắt buộc xử lý

- Người dùng thu hồi quyền.
- MediaProjection dừng hoặc capture thất bại.
- AccessibilityService mất kết nối.
- Overlay không hiển thị/bị thu hồi.
- Thiết bị đổi hướng hoặc kích thước màn hình.
- Ảnh đầu vào hỏng.
- Node không tìm thấy hoặc dịch chuyển.
- Dữ liệu phân tích không đầy đủ.
- Không đủ dung lượng.
- Tiến trình bị Android hủy.
- Ghi tệp thất bại.
- Database migration/transaction thất bại.
- Export bị hủy giữa chừng.
- Termux/RUN_COMMAND không sẵn sàng.
- ADB offline, unauthorized, mất kết nối hoặc endpoint đổi.
- AICore/GenAI không khả dụng hoặc trả sai schema.

Mỗi lỗi phải có trạng thái, nguồn, mã lỗi và bằng chứng có thể chẩn đoán. Không bỏ qua lỗi bằng cách tiếp tục bước tiếp theo.

---

## 14. Công nghệ và toolchain

### 14.1. Bộ nền tảng và thư viện đã chốt về kiến trúc

| Thành phần | Cấu hình mục tiêu | Trạng thái |
|---|---|---|
| Ngôn ngữ / Android build | Kotlin 2.5.0 qua AGP Built-in Kotlin; AGP 9.5.3; Gradle Wrapper 9.9.3 | `APPROVED`; build dự án mới `UNVERIFIED` |
| UI | Jetpack Compose + Material 3; Compose BOM 2026.12.00 | `APPROVED`; compatibility/build `UNVERIFIED` |
| Design | Material 3 + Design System riêng | `APPROVED` về hướng |
| Navigation | Single Activity + Navigation3 1.2.2 | `APPROVED`; runtime/build `UNVERIFIED` |
| State | ViewModel + StateFlow | `APPROVED` |
| Async | Coroutines + Flow 1.11.0 | `APPROVED` về lựa chọn; tương thích Kotlin 2.5.0 `UNVERIFIED` |
| Database | Room 3.0.3 duy nhất, KSP 2.3.15, `AndroidSQLiteDriver` qua SQLite Framework | `APPROVED` về kiến trúc; artifact/compiler/build `UNVERIFIED` |
| Preferences | DataStore 1.3.0 | `APPROVED`; build/runtime `UNVERIFIED` |
| Background work | WorkManager 2.12.0; chỉ dùng việc có thể trì hoãn như export/preview | `APPROVED`; build/runtime `UNVERIFIED` |
| Image processing | OpenCV 5.1.0 qua adapter riêng | `APPROVED`; ABI/16 KB/runtime `UNVERIFIED` |
| OCR | ML Kit Text Recognition bundled 16.0.1 | `APPROVED`; dependency/runtime `UNVERIFIED` |
| On-device AI | ML Kit GenAI Prompt API 1.0.0, tùy chọn | `APPROVED` về lựa chọn; AICore/model/runtime `UNVERIFIED` |
| Capture | Accessibility Screenshot ưu tiên, MediaProjection dự phòng | `APPROVED` về hướng; API coverage `UNVERIFIED` |
| Interaction | AccessibilityService có kiểm soát | `APPROVED` về hướng; capability cụ thể `UNVERIFIED` |
| Floating UI | Accessibility Overlay ưu tiên, Application Overlay dự phòng | `APPROVED` về hướng; device behavior `UNVERIFIED` |
| Bridge | Termux `RUN_COMMAND` + callback; Platform ADB với action ID allowlist và tham số có kiểu | `APPROVED` về kiến trúc; end-to-end `UNVERIFIED` |
| ADB endpoint | IP động, TCP `:5555`; không hardcode IP hoặc fallback cổng khác | `APPROVED`; runtime sau đổi IP/reboot `UNVERIFIED` |
| Android SDK | `minSdk=37`, `targetSdk=37`, compile API 37 / minor API 2 | `APPROVED` về cấu hình mục tiêu; build/install `UNVERIFIED` |
| Package ID | `com.bosz.drawui.next` | `APPROVED`; manifest/APK `UNVERIFIED` |
| Module topology | 34 module Gradle: 1 app + 25 core + 8 feature | `APPROVED` về phân ranh; source/build `UNVERIFIED` |
| Build helper | `~/None/active/DrawUI/artifacts/build.sh`, nằm ngoài source repo | `APPROVED` về vị trí; nội dung phải hậu kiểm |

`APPROVED` ở bảng này khóa lựa chọn kiến trúc/phiên bản mục tiêu, không đồng nghĩa dependency đã tải được, tương thích, build được hoặc chạy được trên thiết bị. Mọi hạng mục đó chỉ chuyển `PASS` khi có bằng chứng.

### 14.2. Toolchain môi trường từng khảo sát

| Thành phần | Kết quả khảo sát trước đó | Trạng thái sử dụng |
|---|---|---|
| JDK | 21.0.13.1 | Đã đo tại lần khảo sát; đo lại trước build. |
| Gradle cài đặt | 9.9.3 | Đã đo; không đồng nghĩa Gradle Wrapper dự án. |
| Android SDK | API 37.1 và 37.2 | Đã đo; phải kiểm tra lại. |
| Build Tools | 36.0.0 và 37.0.0 | Đã đo; phải chọn sau khi build kiểm chứng. |
| NDK | 28.2.13676358 | Đã đo; không bắt buộc cho phần lõi. |

Môi trường đã có Build Doctor ở trạng thái PASS tại lần khảo sát đó. Đây không phải bằng chứng build DrawUI; chưa có source mới và chưa có APK DrawUI.

### 14.3. Ma trận phiên bản mục tiêu đã khóa tại revision 0.2.3

Các phiên bản sau là cấu hình mục tiêu đã được duyệt. Cột xác minh tách riêng bằng chứng từ Build Guide/môi trường với các thành phần chưa được build thực tế.

| Thành phần | Phiên bản/cấu hình mục tiêu | Trạng thái xác minh |
|---|---:|---|
| Android Gradle Plugin | 9.5.3 | Build Guide 1.4.2 xác nhận trong hệ build; dự án DrawUI mới chưa build |
| Gradle Wrapper | 9.9.3 | Hệ build đã có bản Gradle tương ứng; wrapper trong source mới chưa xác minh |
| Kotlin | 2.5.0, AGP Built-in Kotlin | Build Guide 1.4.2 xác nhận cấu hình; plugin dự án chưa build |
| KSP | 2.3.15 | Phiên bản mục tiêu; tương thích Room 3.0.3 `UNVERIFIED` |
| Compose BOM | 2026.12.00 | `UNVERIFIED` trong dự án mới |
| Navigation3 | 1.2.2 | `UNVERIFIED` trong dự án mới |
| Lifecycle | 2.11.1 | `UNVERIFIED` trong dự án mới |
| Room | 3.0.3 (`androidx.room3`) duy nhất | `UNVERIFIED`; không dùng Room 2 |
| Room driver | `AndroidSQLiteDriver` qua SQLite Framework | `UNVERIFIED` compile/runtime |
| DataStore | 1.3.0 | `UNVERIFIED` trong dự án mới |
| WorkManager | 2.12.0 | `UNVERIFIED` trong dự án mới |
| OpenCV | 5.1.0 | `UNVERIFIED`; phải kiểm tra ABI `arm64-v8a` và ELF 16 KB |
| ML Kit Text Recognition bundled | 16.0.1 | `UNVERIFIED` dependency/runtime |
| ML Kit GenAI Prompt API | 1.0.0 | `UNVERIFIED` dependency, AICore và model availability |
| Coroutines + Flow | 1.11.0 | `UNVERIFIED` compatibility với Kotlin 2.5.0 |
| SDK | min 37 / target 37 / compile API 37 minor 2 | `UNVERIFIED` trong build config cuối |

Build Guide 1.4.2 kiểm chứng hệ build Android Kotlin/Compose với AGP 9.5.3, Built-in Kotlin 2.5.0, Gradle 9.9.3 và KSP 2.3.15. Guide chỉ xác nhận Room 2.8.5; nó **không** chứng minh Room 3.0.3 tương thích. Room 3 là cổng độc lập bắt buộc: xác minh artifact/plugin/compiler/driver và build trên môi trường thực tế. Không trộn Room 2 và Room 3; nếu Room 3 lỗi thì dừng, không tự đổi sang Room 2.

Room 3 dùng namespace `androidx.room3`. Driver mục tiêu là `AndroidSQLiteDriver` thông qua SQLite Framework, không thêm SQLite native nếu chưa có quyết định kỹ thuật mới được duyệt. Việc chọn driver không thay thế kiểm thử schema, DAO, migration, transaction và lưu/đọc thực tế.

Coroutines 1.11.0 phải qua kiểm tra tương thích với Kotlin 2.5.0. OpenCV phải được kiểm tra thư viện `.so`, ABI và căn chỉnh 16 KB trong APK thực tế. ML Kit OCR dùng biến thể bundled để không phụ thuộc tải mô hình từ Google Play Services. GenAI phải kiểm tra trạng thái Prompt API/AICore/model khi chạy. Xiaomi 15T Pro được ghi nhận trong danh sách thiết bị hỗ trợ, nhưng điều đó không bảo đảm runtime trên máy luôn `AVAILABLE`; phải đo thực tế.

### 14.4. Android 17 và native libraries

- Mọi `.so` phải được kiểm tra ABI, nguồn, quyền ghi và yêu cầu căn chỉnh trang nhớ 16 KB.
- NDK r28 trở lên có thể hỗ trợ căn chỉnh ELF 16 KB khi cấu hình phù hợp; vẫn phải kiểm tra artifact thực tế.
- OpenCV/third-party native libraries phải kiểm tra `arm64-v8a` và tương thích API mục tiêu.
- Không nạp thư viện native từ vùng có thể ghi nếu không có lý do kỹ thuật và kiểm soát phù hợp.
- NDK chỉ là phụ thuộc khi thư viện native thực sự yêu cầu.

Cấu hình kiến trúc đã khóa là `minSdk=37`, `targetSdk=37`, compile API 37/minor API 2, AGP 9.5.3, Built-in Kotlin 2.5.0 và Gradle Wrapper 9.9.3. Các giá trị này chưa được chứng minh bằng build/APK DrawUI mới; phải xác minh trong build config và artifact thực tế trước khi đánh dấu `PASS`.

### 14.5. Cấu hình ứng dụng và build helper

- Source mới đặt tại `~/ten-reepo-1/DrawUI/`; package ID `com.bosz.drawui.next` để tách khỏi app cũ.
- Không đọc, sửa, di chuyển hoặc tái sử dụng source DrawUI cũ.
- Build helper đặt ngoài source tại `~/None/active/DrawUI/artifacts/build.sh`; không đưa script cá nhân này vào `DrawUI/`.
- Các chế độ helper: `check`, `debug`, `install-test`, `release`, `bundle`. `check` phải chạy Build Doctor và `ab-build.sh --check`; `debug` phải build và hậu kiểm APK; `install-test` chỉ cài khi đúng một ADB device trạng thái `device` tại endpoint động `:5555`; `release`/`bundle` chỉ chạy khi có cấu hình ký hợp lệ.
- Helper gọi hệ build `ab-build.sh` theo Build Guide 1.4.2; không tự cài/nâng cấp SDK, không tự tạo `local.properties`, không ghi bí mật keystore vào source hoặc log.
- Tệp tạm và log đặt tại `~/None/tmp/drawui/<session>/`. Không chủ động xóa cache hoặc dữ liệu ngoài phạm vi.
- Cài đặt lên điện thoại và thao tác phát hành là cổng riêng; build thành công không đồng nghĩa app đã cài hoặc chạy thành công.

---

## 15. Kiểm thử và tiêu chí nghiệm thu

### 15.1. Unit Test

- Tạo/cập nhật Node.
- Liên kết Node Transition và Flow Edge.
- Revision bất biến.
- Session state transitions.
- Template Step precondition/result/retry/stop.
- Phân chia batch Full/Crop.
- Tính crop bounds và transform overlay.
- Action ID consistency.
- Metadata mapping và Manifest.

### 15.2. Integration Test

- Import ảnh và tạo Build.
- Phân tích/biên tập Node.
- Save/Load sau khi đóng app.
- Tạo Flow từ nhiều Build Revision.
- Mô phỏng Flow không tự chọn Edge.
- Tạo Template và Template Run.
- Pause/Resume/Stop và mở lại Session.
- Export PNG/JSON.
- Phục hồi khi ghi file/database thất bại.

### 15.3. PNG Golden Test

| Số Action | Số ảnh Full | Số ảnh Crop |
|---:|---:|---:|
| 0 | 0 | 0 |
| 1 | 1 | 1 |
| 3 | 1 | 1 |
| 4 | 2 | 1 |
| 5 | 2 | 1 |
| 6 | 2 | 2 |
| 8 | 3 | 2 |
| 10 | 4 | 2 |
| 11 | 4 | 3 |

Mỗi trường hợp phải kiểm tra:
- Không thiếu/trùng Action.
- Thứ tự đúng.
- Full không quá 3 Action/ảnh.
- Crop không quá 5 Action/ảnh.
- Đủ bốn panel đúng thứ tự.
- Metadata khớp Action ID.
- Crop không làm lệch Overlay.
- Manifest ánh xạ chính xác ảnh với Action.

### 15.4. Thiết bị thật

Ưu tiên thiết bị Android 17 mục tiêu và HyperOS:
- Orientation change.
- Quyền bị thu hồi khi Live.
- Chuyển qua lại DrawUI/app đích.
- Capture cửa sổ/toàn màn hình và secure window.
- RAM/dung lượng thấp.
- Live Session kéo dài và tiến trình bị Android hủy.
- Overlay bị ẩn/hiện/dừng.
- Export ảnh độ phân giải lớn.

### 15.5. Termux/ADB Bridge

- Termux, RUN_COMMAND và quyền gọi từ app ngoài.
- Callback/PendingIntent và kết quả trả về.
- Action ID ngoài allowlist.
- Tham số sai kiểu/dữ liệu quá giới hạn.
- Timeout, hủy, lỗi process.
- ADB binary/version.
- Wireless Debugging pairing và endpoint TCP 5555 được phân biệt.
- IP thay đổi/DHCP cấp lại và kết nối lại.
- Reboot/tắt Wireless Debugging.
- `adb devices -l` state khác `device`.
- UID shell và giới hạn quyền.
- Không ghi thông tin xác thực vào log.
- Không có shell tùy ý từ AI/Template.
- Tác vụ phụ thuộc ADB bị `BLOCKED`/`FAILED` khi mất kết nối.

### 15.6. Cổng tương thích Android 17

Trước khi PASS phải kiểm tra native library, quyền nạp `.so`, 16 KB alignment, ABI và hoạt động thực tế trên API 37. Chỉ có cấu hình hoặc tài liệu thư viện không đủ để đánh dấu PASS.

---

## 16. Lộ trình triển khai

| Giai đoạn | Phạm vi | Điều kiện qua |
|---|---|---|
| 0 — Architecture Lock | Khóa Decision Register, model và module boundaries | Các mục cần quyết định được duyệt; các mục chưa xác minh giữ trạng thái rõ. |
| 1 — App Foundation | App native, Gradle Wrapper, module nền, Design System, Figma navigation, storage skeleton | APK build được; mở app, điều hướng và lưu/đọc dữ liệu kiểm thử. |
| 2 — Build Offline | Import ảnh, Analysis, Node editor, Transition, Save/Load Revision | Dữ liệu còn nguyên sau khi đóng/mở app. |
| 3 — PNG Export | Action Record, Overlay, Crop, Full/Crop batch, Metadata, Manifest | Toàn bộ PNG Golden Test PASS. |
| 4 — Flow Offline | Flow Screen/Edge, graph editor, simulation, Save/Load | Không tự chọn Edge; Revision tham chiếu đúng. |
| 5 — Live Foundation | Capture, Accessibility, Overlay, Session state, checkpoint | Start/Pause/Stop/Interrupted được kiểm chứng; dữ liệu không mất. |
| 6 — Template Execution | Template editor, automatic runner, validation, safety stop | Không đổi method; lỗi/điểm dừng bảo vệ hoạt động đúng. |
| 7 — Bridge Integration | Termux Bridge, ADB endpoint, IP detection, allowlist | End-to-end PASS và các lỗi kết nối được phân loại. |
| 8 — Hardening | Thiết bị thật, hiệu năng, 16 KB, lỗi, export, đối chiếu Figma | Các tiêu chí nghiệm thu đã định nghĩa đều PASS. |

Không bắt đầu giai đoạn sau khi điều kiện qua của giai đoạn trước còn `FAIL` hoặc `UNVERIFIED` ở hạng mục bắt buộc.

---

## 17. Decision Register

| ID | Quyết định | Trạng thái | Ghi chú/điều kiện |
|---|---|---|---|
| D-01 | DrawUI mới, không kế thừa source cũ | `APPROVED` | Source cũ nằm ngoài phạm vi. |
| D-02 | Android native + Kotlin | `APPROVED` | Hướng nền tảng. |
| D-03 | Jetpack Compose + Material 3 | `APPROVED` | Compose BOM `2026.12.00`; compatibility/build dự án mới `UNVERIFIED`. |
| D-04 | Single Activity + Navigation3 `1.2.2` | `APPROVED` | Version đã khóa; compatibility/build dự án mới `UNVERIFIED`. |
| D-05 | Build, Flow, Template là ba loại tài liệu độc lập | `APPROVED` | Dùng chung Action Record. |
| D-06 | Local-first, dữ liệu cốt lõi lưu cục bộ | `APPROVED` | Không tự đồng bộ Cloud. |
| D-07 | Cài đặt cá nhân, không phát hành công khai | `APPROVED` | Không thiết kế theo Google Play trong phạm vi hiện tại. |
| D-08 | Android 17 trở lên | `APPROVED` | `minSdk=37`, `targetSdk=37`; manifest/APK cuối vẫn cần xác minh. |
| D-09 | Build Revision bất biến khi Flow tham chiếu | `APPROVED` | Bắt buộc giữ revision đúng. |
| D-10 | Template Run không sửa Template gốc | `APPROVED` | Session riêng. |
| D-11 | Template Automatic Mode sau Start | `APPROVED` | Không xác nhận từng Step thông thường. |
| D-12 | Pause/Resume/Stop và safety stops | `APPROVED` | Dừng ở bảo mật/quyền/đầu vào nhạy cảm/bất thường. |
| D-13 | Accessibility, Vision, OCR, Hybrid | `APPROVED` về mô hình | Thuật toán/ngưỡng chưa khóa. |
| D-14 | GenAI on-device tùy chọn | `APPROVED` về lựa chọn | Không phải điều kiện cho chức năng cốt lõi; AICore/model availability và runtime `UNVERIFIED`. |
| D-15 | Action Record dùng chung Action ID | `APPROVED` | Hợp đồng xuyên module. |
| D-16 | PNG bốn panel: Before/Overlay/After/Metadata | `APPROVED` | Mỗi Action một hàng, bốn cột. |
| D-17 | Full tối đa 3 Action/ảnh | `APPROVED` | Golden Test bắt buộc. |
| D-18 | Crop tối đa 5 Action/ảnh | `APPROVED` | Bổ sung Full, không thay thế. |
| D-19 | Crop giữ context và biến đổi Overlay Geometry | `APPROVED` | Không dùng raw source coordinate sau crop. |
| D-20 | Accessibility Screenshot ưu tiên, MediaProjection dự phòng | `APPROVED` về hướng | API coverage và hành vi thiết bị `UNVERIFIED`. |
| D-21 | Accessibility Overlay ưu tiên, Application Overlay dự phòng | `APPROVED` về hướng | Runtime behavior `UNVERIFIED`. |
| D-22 | Termux Bridge + Platform ADB | `APPROVED` về kiến trúc | RUN_COMMAND end-to-end `UNVERIFIED`. |
| D-23 | ADB endpoint IP động + TCP 5555 | `APPROVED` | Không hardcode IP, không fallback cổng động. |
| D-24 | Wireless Debugging pairing port khác TCP 5555 | `APPROVED` | Phân biệt cơ chế pairing và endpoint. |
| D-25 | ADB chạy dưới shell, không giả định root | `APPROVED` | Mọi thao tác phải kiểm tra quyền thực tế. |
| D-26 | AI/Template không thực thi shell tùy ý | `APPROVED` | Action ID allowlist và tham số có kiểu. |
| D-27 | Chỉ dùng Room 3; loại Room 2 khỏi source | `APPROVED` | Không trộn hai hệ Room. |
| D-28 | Room 3.0.3 (`androidx.room3`) | `APPROVED` về lựa chọn | Artifact/compiler/driver/build thực tế `UNVERIFIED`; lỗi thì dừng, không hạ Room 2. |
| D-29 | `AndroidSQLiteDriver` qua SQLite Framework | `APPROVED` về hướng triển khai | Schema/DAO/migration/transaction/runtime `UNVERIFIED`. |
| D-30 | AGP 9.5.3 + Built-in Kotlin 2.5.0 + Gradle Wrapper 9.9.3 + KSP 2.3.15 | `APPROVED` | Build Guide xác nhận hệ build nền; Room 3 và dự án mới vẫn cần build. |
| D-31 | Compose BOM 2026.12.00 + Material 3 | `APPROVED` | Compatibility/build dự án mới `UNVERIFIED`. |
| D-32 | Navigation3 1.2.2 + Lifecycle 2.11.1 | `APPROVED` | Compatibility/build dự án mới `UNVERIFIED`. |
| D-33 | `minSdk=37`, `targetSdk=37`, compile API 37/minor API 2 | `APPROVED` | Manifest/APK cuối phải xác minh bằng build. |
| D-34 | DataStore 1.3.0 + WorkManager 2.12.0 | `APPROVED` | Build/runtime `UNVERIFIED`; WorkManager không giữ Live Session. |
| D-35 | Coroutines + Flow 1.11.0 | `APPROVED` về lựa chọn | Compatibility với Kotlin 2.5.0 `UNVERIFIED`. |
| D-36 | OpenCV 5.1.0 qua adapter riêng | `APPROVED` | ABI/ELF 16 KB/runtime `UNVERIFIED`. |
| D-37 | ML Kit Text Recognition bundled 16.0.1 | `APPROVED` | Dependency/runtime `UNVERIFIED`. |
| D-38 | ML Kit GenAI Prompt API 1.0.0, tùy chọn | `APPROVED` về lựa chọn | AICore/model status và runtime `UNVERIFIED`. |
| D-39 | Package ID `com.bosz.drawui.next` | `APPROVED` | Manifest/APK/install `UNVERIFIED`. |
| D-40 | 34 module Gradle: 1 app + 25 core + 8 feature | `APPROVED` về topology | Số lượng module trong source/build thực tế `UNVERIFIED`. |
| D-41 | Build helper ngoài source tại `~/None/active/DrawUI/artifacts/build.sh` | `APPROVED` | Nội dung và các mode phải hậu kiểm. |
| D-42 | Retry policy mặc định | `APPROVED` | Không tự retry nếu Template không cấu hình rõ. |
| D-43 | Google Play distribution | `OUT_OF_SCOPE` | Không phải mục tiêu hiện tại. |

---

## 18. Trạng thái triển khai và điều kiện bắt đầu source

### 18.1. Đã xác minh ở mức tài liệu/quyết định

- Kiến trúc Android native v0.2 đã được người dùng duyệt.
- Amendment v0.2.2 về Termux Bridge + Platform ADB đã được duyệt về mặt kiến trúc.
- Figma UI/UX đã được duyệt.
- PNG Full/Crop và hợp đồng Action ID đã được duyệt.
- Thiết bị từng được khảo sát là Xiaomi 15T Pro, Android 17/API 37, ABI arm64-v8a.
- Môi trường Termux/JDK/Gradle/SDK/NDK có các kết quả khảo sát nêu ở mục 8 và 14.

### 18.2. Chưa được coi là đã triển khai hoặc PASS

- Chưa có source DrawUI mới.
- Chưa có module Gradle DrawUI.
- Chưa có APK DrawUI.
- Chưa có callback ConnectivityManager trong app.
- Chưa có RUN_COMMAND end-to-end từ DrawUI.
- Chưa kiểm chứng tự phục hồi ADB sau đổi IP/reboot.
- Chưa kiểm chứng Template Runner trên ứng dụng đích.
- Chưa kiểm chứng Accessibility screenshot/overlay trên toàn bộ trường hợp mục tiêu.
- Chưa có PNG Golden Test chạy trên implementation.
- Chưa khóa ma trận phiên bản thư viện và build cấu hình cuối.

### 18.3. Cổng trước khi tạo source

Trước khi tạo source mới phải:
1. Đo lại môi trường và realpath, phiên bản, quyền, storage, toolchain.
2. Đo trạng thái Git/branch/HEAD/working tree và Local ⇄ Cloud.
3. Triển khai theo các lựa chọn đã khóa ở revision 0.2.3; không tự hạ phiên bản hoặc thay thư viện khi gặp lỗi.
4. Xác nhận cây 34 module, hợp đồng dữ liệu và API giữa module; các điểm `UNVERIFIED` là cổng kiểm chứng, không phải lý do tự đổi kiến trúc.
5. Tạo source trong repo/worktree đã xác định, không đặt trong vùng chia sẻ.
6. Kiểm chứng từng giai đoạn; không đánh dấu PASS nếu thiếu bằng chứng.

### 18.4. Ranh giới dữ liệu cũ

- Không đọc, sửa, xóa, di chuyển hoặc tái sử dụng source DrawUI cũ.
- Không coi `Progress.md` cũ là tiến độ của DrawUI mới.
- `Progress.md` là sổ tiến độ của DrawUI mới; nội dung DrawUI cũ đã bị loại khỏi vai trò hồ sơ hiện hành. Lịch sử bản cũ còn trong Git history.
- Anchor này chỉ mô tả kiến trúc đích; không tuyên bố source đã được triển khai.

### 18.5. Khóa triển khai được duyệt tại revision 0.2.3

Phạm vi triển khai tiếp theo:
1. Dựng source mới tại `~/ten-reepo-1/DrawUI/`, package `com.bosz.drawui.next`, đủ 34 module theo cây Mục 4.
2. Dùng stack/version ở Mục 14.1–14.3; Room 3.0.3 là cổng tương thích bắt buộc, tuyệt đối không fallback Room 2.
3. Tạo/chuẩn hóa build helper ngoài source tại `~/None/active/DrawUI/artifacts/build.sh`, dùng `ab-build.sh` theo Build Guide 1.4.2.
4. Cấu hình nền cho Room3, DataStore, ViewModel/StateFlow/Coroutines, OpenCV adapter, OCR bundled, GenAI status, Accessibility, Capture, Overlay, Termux Bridge, ConnectivityManager/NetworkCallback/LinkProperties, ADB động `:5555`, Live Session, Execution và Export theo ranh giới module.
5. Không coi adapter/skeleton là tích hợp PASS. Capability cần quyền người dùng phải hiển thị `BLOCKED`/`UNKNOWN` khi chưa được cấp hoặc chưa kiểm tra.

Cổng kiểm chứng theo thứ tự:
- **A — Toolchain:** đo lại môi trường; `ab-doctor.sh max-latest` và `ab-build.sh --check` phải PASS.
- **B — Build:** kiểm tra Gradle Wrapper/dependencies/KSP/Room3 và build `:app:assembleDebug`; bất kỳ lỗi bắt buộc nào thì dừng, không đổi phiên bản.
- **C — APK:** kiểm tra package ID, min/target SDK, chữ ký, ABI, native libraries, ELF 16 KB alignment và SHA256.
- **D — Thiết bị thật:** chỉ cài khi xác định đúng một thiết bị `device` tại endpoint IP động `:5555`; kiểm tra mở app, PID, Logcat và crash.
- **E — Tích hợp:** kiểm tra riêng Room3, DataStore, OpenCV, OCR, GenAI status, ConnectivityManager, RUN_COMMAND/ADB và capability cần quyền. Không gộp kết quả build thành kết quả tích hợp.

Điều kiện dừng: môi trường, Git, Cloud, dependency, module, build, hậu kiểm APK hoặc tích hợp có `FAIL`/`UNKNOWN` thì dừng tại đúng cổng; không tự rollback, cài thêm gói, nâng SDK, đổi thư viện, cài APK hoặc đẩy thay đổi ngoài phạm vi đã duyệt.

---

### Quy ước đầu mối build DrawUI

- Entry point build chuẩn của repository là `BuildDrawUI.sh` tại root: `~/ten-reepo-1/BuildDrawUI.sh`.
- Gate build Debug phải gọi `./BuildDrawUI.sh --debug`; không tự thay bằng lệnh Gradle trực tiếp hoặc tự dựng một luồng build song song.
- `BuildDrawUI.sh` là lớp điều phối: kiểm tra toolchain/profile, chạy `ab-doctor.sh`, gọi `ab-build.sh` với `--verify` và task `:app:assembleDebug`, sau đó hậu kiểm APK.
- `ab-build.sh` là công cụ build bên dưới được entry point gọi; không nhầm nó với entry point của dự án.
- Chỉ dùng `--debug` cho Gate B. Không tự chuyển sang `--prepare` (có thể tải/cài SDK) hoặc `--install-test` (cài APK lên thiết bị) nếu chưa được duyệt riêng.
- Script tự ghi log vào `~/None/tmp/drawui/BuildDrawUI/`; phải lấy đường dẫn log thực tế từ output để báo cáo.
- Hash của script phải được đo lại tại mỗi session; hash ghi trong Progress chỉ là bằng chứng tại session tương ứng.
- `BuildDrawUI.sh` hiện tại đã qua kiểm tra cú pháp Bash tại session cập nhật quy tắc này; điều đó không thay thế việc chạy build và hậu kiểm thực tế.

### Sự cố bộ phân trang khi hiển thị Git diff

- Session ghi nhận: `pager-incident-20261213T001132Z-12215`.
- Một lần cập nhật tài liệu bị ngắt trong lúc hiển thị `git diff`; runtime báo exit 137, signal `SIGKILL`, `interrupted_by=SIGINT`.
- Output lúc đó có dấu hiệu prompt/bộ phân trang và ký tự điều khiển chen vào luồng hiển thị.
- Lần khảo sát read-only sau đó xác nhận `Anchor.md` và `Progress.md` đều tồn tại, không chứa ký tự điều khiển (control_count=0), `git diff --check` PASS.
- Kết luận: sự cố được khoanh vùng ở luồng hiển thị/phân trang; không có bằng chứng nội dung hai sổ bị hỏng.
- Quy tắc vận hành: đặt `PAGER=cat`, `GIT_PAGER=cat`, `GH_PAGER=cat`, `GIT_CONFIG_PAGER=cat`; dùng `git --no-pager`; tránh in diff dài, ưu tiên `diff --check`, `diff --stat`, `diff --numstat`.
- Không coi runtime bị ngắt là PASS; phải khảo sát lại trạng thái file và Git trước khi tiếp tục.

## 19. Kết luận chuẩn

DrawUI là ứng dụng Android native, local-first, cài đặt cá nhân trên Android 17/API 37 trở lên. Kiến trúc revision 0.2.3 khóa 34 module Gradle, package `com.bosz.drawui.next`, `minSdk=37`, `targetSdk=37`, compile API 37/minor API 2 và bộ phiên bản mục tiêu tại Mục 14. Build, Flow và Template độc lập vòng đời, cùng dùng Action Record ổn định. Room 3.0.3 là database duy nhất, với `AndroidSQLiteDriver` qua SQLite Framework; Room 2 bị loại và không được dùng làm phương án fallback. Compose/Material3, Navigation3, DataStore, WorkManager, OpenCV, OCR bundled và GenAI Prompt API được khóa ở cấp lựa chọn, nhưng vẫn phải qua kiểm chứng dependency/build/runtime tương ứng.

Live Session dựa trên năng lực Android được cấp quyền rõ ràng. Termux Bridge + Platform ADB dùng RUN_COMMAND, allowlist, tham số có kiểu và endpoint IP động `:5555`; không giả định root hoặc shell tùy ý. PNG Export dùng bốn panel, Full tối đa 3 Action, Crop tối đa 5 Action, cùng Action ID và Manifest. Build helper đặt ngoài source và build/thiết bị/tích hợp là các cổng độc lập.

Quyết định kiến trúc `APPROVED` không đồng nghĩa source, APK hay tích hợp đã hoàn thành. Mọi nội dung chưa được đo/kiểm thử tiếp tục mang trạng thái `UNVERIFIED`, `BLOCKED` hoặc `FAILED` theo bằng chứng. Không có source mới, APK hay tích hợp nào được tuyên bố hoàn thành chỉ nhờ việc cập nhật Anchor.

**Kết thúc Anchor — Revision 0.2.3 architecture lock.**
