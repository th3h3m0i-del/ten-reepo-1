DRAWUI — KIẾN TRÚC TỔNG THỂ

Phiên bản: 0.1 — Đề xuất để xác nhận
Nền tảng: Android native
Định hướng: Local-first · Modular · Offline-capable · Recoverable
Trạng thái: Chưa triển khai, chưa tạo source, chưa khóa các quyết định đang chờ duyệt.

---

1. MỤC TIÊU VÀ PHẠM VI

1.1. Mục tiêu sản phẩm

DrawUI là ứng dụng Android dùng để phân tích giao diện ứng dụng, xác định các thành phần giao diện (Node), mô tả hành động và chuyển tiếp giữa các màn hình, sau đó tổ chức chúng thành ba loại tài liệu có thể chỉnh sửa:

- Build: Một màn hình hoặc một ảnh giao diện, chứa Nodes, Node Transitions, dữ liệu phân tích và lớp hiển thị chú thích.
- Flow: Một tập hợp nhiều màn hình được kết nối thành luồng chuyển tiếp. Có thể mô phỏng luồng Offline hoặc ghi lại luồng Live.
- Template: Quy trình có thể tái sử dụng, gồm các bước phân tích, hành động và điều kiện kiểm tra.

Ba loại tài liệu có ba kho quản lý độc lập: Build Vault, Flow Vault và Template Vault.

Ứng dụng phải hỗ trợ hai môi trường làm việc:

- Offline: Làm việc với ảnh và dữ liệu đã lưu, không cần mở ứng dụng đích.
- Live: Làm việc với màn hình thực tế của thiết bị, có thể ghi nhận trạng thái trước/sau hành động và sử dụng cửa sổ nổi để điều khiển.

1.2. Mục tiêu kỹ thuật

1. Không phụ thuộc máy chủ để vận hành các chức năng cốt lõi.
2. Dữ liệu được lưu cục bộ và có thể mở lại để tiếp tục chỉnh sửa.
3. Build, Flow và Template dùng chung một mô hình dữ liệu nền.
4. Phân tích, chụp màn hình, điều khiển thao tác và xuất ảnh phải là các bộ phận độc lập.
5. Không để lỗi một tính năng làm hỏng dữ liệu của tính năng khác.
6. Không âm thầm thay phương pháp phân tích hoặc thay đổi hành động mà Template đã chỉ định.
7. Mọi phiên Live phải có trạng thái, điểm dừng, khả năng hủy và lưu phần kết quả đã hoàn thành.

1.3. Những gì không thuộc phạm vi

- Không kế thừa source hoặc kiến trúc DrawUI cũ.
- Không cần tài khoản hoặc máy chủ để chạy chức năng chính.
- Không tự động tải dữ liệu, ảnh màn hình hoặc thông tin ứng dụng đích lên mạng.
- Không vượt qua cơ chế bảo vệ nội dung của Android.
- Không thực hiện thao tác ẩn trên thiết bị hoặc ứng dụng đích.
- Không tự nâng cấp SDK, Gradle, NDK hoặc cài thêm công cụ trong giai đoạn thiết kế.

---

2. NGUYÊN TẮC KIẾN TRÚC

2.1. Phân lớp

Ứng dụng chia thành bốn lớp:

Lớp| Trách nhiệm
Presentation| Màn hình, điều hướng, trạng thái giao diện và thao tác người dùng
Domain| Quy tắc nghiệp vụ, Use Case, trạng thái Build/Flow/Template và phiên Live
Data| Repository, cơ sở dữ liệu, quản lý tệp, lịch sử và khôi phục
Platform| Tích hợp Android: chụp màn hình, Accessibility, cửa sổ nổi, quyền hệ thống

Presentation không được gọi trực tiếp cơ sở dữ liệu, hệ thống tệp hoặc Android Service.

Domain không phụ thuộc Jetpack Compose, Activity hoặc Android Context.

Platform chỉ cung cấp năng lực cho Domain thông qua các giao diện đã định nghĩa. Điều này giúp thay thế hoặc kiểm thử từng cơ chế mà không phải sửa toàn bộ ứng dụng.

2.2. Luồng dữ liệu một chiều

Mọi tính năng tuân theo luồng:

"Người dùng → UI → ViewModel → Use Case → Repository/Platform → Kết quả → UI State"

Mỗi màn hình có trạng thái giao diện riêng. ViewModel phát trạng thái bất biến qua StateFlow; giao diện quan sát trạng thái và gửi hành động ngược về ViewModel.

Không để Activity giữ dữ liệu nghiệp vụ vì Activity có thể bị Android hủy và tạo lại.

2.3. Một nguồn dữ liệu chuẩn

- Room là nguồn chuẩn cho dữ liệu có cấu trúc.
- File Store là nguồn chuẩn cho ảnh và tệp nhị phân.
- DataStore chỉ giữ tùy chọn và thiết lập ứng dụng.
- Cache không được xem là dữ liệu gốc.
- Export là bản sao có định dạng, không thay thế dữ liệu nội bộ đang làm việc.

---

3. MÔ HÌNH NGHIỆP VỤ

3.1. Workspace

Workspace là phạm vi chứa tài liệu và dữ liệu của một phiên làm việc.

Một Workspace có thể chứa:

- Nhiều Build.
- Nhiều Flow.
- Nhiều Template.
- Nhiều Execution Session.
- Nhiều ảnh và tệp xuất.

3.2. Build

Build đại diện cho một màn hình giao diện.

Dữ liệu chính:

Thành phần| Ý nghĩa
Build ID| Định danh duy nhất
Screen Snapshot| Ảnh màn hình gốc
Screen Geometry| Kích thước, mật độ, hướng màn hình và hệ tọa độ
Nodes| Các thành phần giao diện đã nhận diện hoặc do người dùng tạo
Node Transitions| Các chuyển tiếp được định nghĩa từ Node
Annotations| Lớp chú thích, vùng đánh dấu và hình biểu diễn
Analysis Result| Kết quả phân tích, phương pháp và nguồn dữ liệu
Revision| Phiên bản tài liệu
Action Records| Các hành động đã được ghi nhận

Build phải mở lại được với đầy đủ dữ liệu đã lưu, không chỉ mở lại ảnh gốc.

3.3. Node

Node là một thành phần giao diện hoặc một vùng được người dùng xác định trên màn hình.

Một Node có các thuộc tính cơ bản:

- "id": mã định danh ổn định.
- "screenRevisionId": phiên bản màn hình sở hữu Node.
- "bounds": vùng tọa độ.
- "label": tên hoặc nội dung nhận diện được.
- "role": loại thành phần, ví dụ Button, Text, Input, Image hoặc Unknown.
- "className": tên lớp giao diện nếu có.
- "packageName": ứng dụng sở hữu Node nếu xác định được.
- "source": phương pháp tạo Node.
- "confidence": mức tin cậy của kết quả phân tích.
- "isEditable": trạng thái có cho phép người dùng chỉnh sửa hay không.

Mỗi Node có thể được người dùng di chuyển, đổi kích thước, đổi tên, sửa thuộc tính và liên kết với hành động.

Node do hệ thống phát hiện và Node do người dùng tạo phải được phân biệt bằng nguồn gốc dữ liệu.

3.4. Node Transition và Flow Edge

Hai khái niệm được tách riêng:

- Node Transition: Mô tả hành động hoặc chuyển tiếp xuất phát từ một Node. Ví dụ: nhấn nút để chuyển sang bước kế tiếp.
- Flow Edge: Liên kết một Flow Screen nguồn với Flow Screen đích, đồng thời tham chiếu Node Transition tương ứng.

Một Node Transition có thể tồn tại trong Build mà chưa được gắn với màn hình đích cụ thể.

Khi đưa Build vào Flow, Flow Edge sẽ xác định màn hình đích thực tế.

3.5. Flow

Flow là một đồ thị gồm nhiều Flow Screen và Flow Edge.

Một Flow Screen tham chiếu tới phiên bản Build bất biến để tránh trường hợp sửa Build gốc làm thay đổi dữ liệu của Flow đã lưu.

Flow có các dữ liệu:

- Flow ID và phiên bản.
- Danh sách Flow Screen.
- Danh sách Flow Edge.
- Màn hình bắt đầu.
- Trạng thái mô phỏng.
- Action Records phát sinh trong phiên Live.
- Lịch sử chỉnh sửa.

Flow hỗ trợ nhánh, vòng lặp và nhiều màn hình đích nếu người dùng định nghĩa chúng. Không tự suy đoán hoặc tự nối các màn hình chưa được xác nhận.

3.6. Template

Template là một quy trình tái sử dụng, không phải bản sao của một phiên Live đã chạy.

Template gồm nhiều Template Step.

Mỗi bước có thể chứa:

Thuộc tính| Ý nghĩa
Step ID| Định danh bước
Step Type| Phân tích, hành động, chờ, kiểm tra hoặc checkpoint
Analysis Method| Phương pháp phân tích được chỉ định
Target Selector| Quy tắc xác định Node mục tiêu
Action Specification| Hành động cần thực hiện
Expected Result| Kết quả mong đợi
Timeout| Thời gian chờ tối đa
Confirmation Mode| Có cần người dùng xác nhận hay không
On Failure| Quy tắc dừng khi thất bại

Template không được thay đổi nội dung gốc khi chạy. Mỗi lần chạy tạo một Execution Session độc lập.

3.7. Action Record — hợp đồng dữ liệu chung

Đây là thành phần trung tâm kết nối Build, Flow, Template và hệ thống xuất PNG.

Mỗi Action Record có:

- Action ID.
- Thứ tự thực hiện.
- Workspace ID.
- Build/Flow/Template Run liên quan.
- Node ID liên quan.
- Action Type.
- Before Snapshot.
- After Snapshot.
- Node Bounds trước và sau.
- Overlay Geometry.
- Analysis Method.
- Metadata.
- Thời điểm ghi nhận.
- Trạng thái hoàn thành.
- Phiên bản dữ liệu.

Action ID phải ổn định và được sử dụng thống nhất trong:

- Build/Flow/Template Run.
- Ảnh Full.
- Ảnh Crop.
- Metadata Panel.
- JSON Manifest.

Đây là hợp đồng dữ liệu bắt buộc giữa các module. Không module nào tự đặt một mã Action khác cho cùng một hành động.

---

4. KIẾN TRÚC MODULE

4.1. Cấu trúc đề xuất

DrawUI/
│
├── app/
│   ├── Application
│   ├── MainActivity
│   ├── AppGraph
│   ├── DependencyInjection
│   └── AndroidManifest
│
├── core/
│   ├── common/
│   ├── model/
│   ├── domain/
│   ├── designsystem/
│   ├── navigation/
│   │
│   ├── data/
│   ├── database/
│   ├── datastore/
│   ├── filesystem/
│   │
│   ├── analysis-api/
│   ├── analysis/
│   ├── analysis-accessibility/
│   ├── analysis-vision/
│   │
│   ├── platform-capture/
│   ├── platform-accessibility/
│   ├── overlay/
│   │
│   ├── session/
│   ├── execution/
│   │
│   ├── export-image/
│   └── export-json/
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

4.2. Trách nhiệm của từng module

Module| Trách nhiệm
app| Điểm khởi tạo, ghép module, Manifest và cấu hình ứng dụng
common| Result, Error, Dispatcher, ID, Clock và tiện ích chung
model| Các kiểu dữ liệu nghiệp vụ thuần Kotlin
domain| Use Case và hợp đồng giao tiếp giữa các lớp
designsystem| Màu sắc, chữ, nút, thẻ, biểu tượng và thành phần giao diện chung
navigation| Điều hướng và quản lý Back Stack
data| Các Repository triển khai quy tắc truy xuất dữ liệu
database| Room, Entity, DAO và Migration
datastore| Cài đặt và tùy chọn ứng dụng
filesystem| Quản lý ảnh, tệp, cache, checksum và thao tác lưu an toàn
analysis-api| Hợp đồng chung cho các phương pháp phân tích
analysis| Điều phối và hợp nhất kết quả phân tích
analysis-accessibility| Chuyển cây Accessibility thành Nodes
analysis-vision| Phân tích ảnh bằng thị giác máy tính
platform-capture| MediaProjection và chụp ảnh màn hình
platform-accessibility| Kết nối AccessibilityService và thao tác được cấp quyền
overlay| Bong bóng nổi, popup thu nhỏ và điều khiển phiên Live
session| Quản lý trạng thái phiên làm việc
execution| Điều phối Template Step và ghi nhận Action
export-image| Tạo ảnh Full/Crop và Metadata Panel
export-json| Xuất dữ liệu có cấu trúc và Manifest
feature:home| Trang chính
feature:build| Biên tập Build
feature:flow| Biên tập và mô phỏng Flow
feature:template| Quản lý và biên tập Template
feature:vault| Ba kho tài liệu
feature:live-session| Điều khiển và theo dõi phiên Live
feature:permissions| Trạng thái và hướng dẫn cấp quyền
feature:settings| Thiết lập ứng dụng

4.3. Quy tắc phụ thuộc

feature/*
    │
    ├── core:designsystem
    ├── core:navigation
    └── core:domain
            │
            └── core:model

core:data
    ├── core:domain
    ├── core:model
    ├── core:database
    └── core:filesystem

core:analysis
    ├── core:analysis-api
    └── core:model

core:analysis-accessibility
    ├── core:analysis-api
    └── core:platform-accessibility

core:analysis-vision
    ├── core:analysis-api
    └── core:model

core:export-image
    ├── core:model
    └── core:filesystem

core:execution
    ├── core:domain
    ├── core:session
    └── core:model

app
    └── kết nối các module và cung cấp phần triển khai phụ thuộc

Quy tắc quan trọng:

- Module Feature không được gọi DAO trực tiếp.
- Module Feature không được tự quản lý MediaProjection.
- Export Image không được phụ thuộc Build, Flow hoặc Template UI.
- Execution không được phụ thuộc giao diện Compose.
- Platform không được chứa quy tắc nghiệp vụ của Build/Flow/Template.
- Các module giao tiếp qua hợp đồng, Repository, Use Case và dữ liệu chuẩn.

---

5. THIẾT KẾ GIAO DIỆN

5.1. Căn cứ giao diện

Sử dụng thiết kế Figma đã được duyệt làm nguồn chuẩn.

Không tự thiết kế lại cấu trúc màn hình đã được duyệt trong quá trình triển khai, trừ khi phát hiện giới hạn kỹ thuật hoặc mâu thuẫn nghiệp vụ và được xác nhận.

5.2. Hệ thống màu

Thành phần| Định hướng
Nền chính| Cosmic Black, Midnight Navy, Graphite
Build| Fire: Amber, Orange, Coral
Flow| Metal: Silver, Platinum
Template| Wood: Jade, Emerald
Màu chữ| Trắng/xám theo cấp độ tương phản
Màu cảnh báo| Màu trạng thái riêng, không dùng thay màu nhận diện module

Tỷ trọng thẩm mỹ dự kiến: 85% nền tối trung tính, 15% màu nhận diện và điểm nhấn.

5.3. Điều hướng

- Một Activity chính.
- Điều hướng giữa các màn hình bằng Navigation3.
- Home là màn hình gốc.
- 13 màn hình phụ theo thiết kế Figma có nút Back riêng.
- Nút Back phải thực hiện đúng thao tác quay lại trong Navigation Back Stack.
- Không tạo màn hình trùng lặp khi người dùng mở lại một tài liệu đang có.

5.4. Cửa sổ nổi

Cửa sổ nổi gồm ba trạng thái:

1. Floating Bubble: bong bóng nhỏ nằm trên ứng dụng đích.
2. Mini Popup: bảng điều khiển thu gọn.
3. Expanded: đưa DrawUI lên trước để thao tác đầy đủ.

Các nút Cancel/Stop nhỏ nằm cạnh nút điều khiển chính theo thiết kế đã duyệt.

Cửa sổ nổi phải có:

- Kéo thả.
- Thu gọn và mở rộng.
- Ẩn trước thao tác chụp ảnh.
- Trạng thái phiên Live.
- Nút dừng rõ ràng.
- Khả năng đóng cửa sổ mà không xóa dữ liệu đã ghi.

Cửa sổ nổi là một module riêng, không được nhúng logic điều khiển phiên Live vào chính giao diện bong bóng.

---

6. PHÂN TÍCH GIAO DIỆN

6.1. Các phương pháp phân tích

DrawUI hỗ trợ ba phương pháp:

Phương pháp| Nguồn dữ liệu
Accessibility| Cây thành phần giao diện do Android cung cấp
Vision| Ảnh màn hình được phân tích bằng thuật toán thị giác máy tính
Hybrid| Kết hợp hai nguồn trên

6.2. Accessibility Analysis

"analysis-accessibility" nhận dữ liệu từ "platform-accessibility".

Quy trình:

1. Lấy cây giao diện được phép truy xuất.
2. Duyệt các Node.
3. Đọc thuộc tính phù hợp.
4. Chuẩn hóa tọa độ.
5. Chuyển thành mô hình Node chung.
6. Ghi nhận nguồn dữ liệu.

Không giả định mọi ứng dụng đều cung cấp đầy đủ cây giao diện. Nội dung Canvas, SurfaceView, thành phần tự vẽ hoặc vùng được bảo vệ có thể không cung cấp dữ liệu mong muốn.

6.3. Vision Analysis

"analysis-vision" nhận ảnh màn hình và thực hiện:

- Tìm vùng có hình dạng giống thành phần giao diện.
- Phân tích biên và vùng ảnh.
- Xác định vùng chứa chữ hoặc thành phần hình học.
- Tạo vùng Node đề xuất.
- Ghi lại tọa độ và nguồn nhận diện.

OpenCV được đặt sau một giao diện phân tích riêng để có thể thay đổi thư viện hoặc thuật toán mà không ảnh hưởng nghiệp vụ.

Không bắt buộc dùng mô hình AI bên ngoài trong phiên bản đầu.

6.4. Hybrid Analysis

Bộ điều phối nhận kết quả từ hai phương pháp và hợp nhất theo quy tắc xác định:

1. So khớp tọa độ.
2. So khớp vùng giao nhau.
3. So khớp nhãn và thuộc tính.
4. Phân biệt Node trùng nhau và Node độc lập.
5. Ghi nguồn gốc và độ tin cậy.

Không được xóa nguồn gốc ban đầu của Node khi hợp nhất.

Nếu một phương pháp không khả dụng, kết quả phải thể hiện rõ trạng thái. Không tự động chuyển sang phương pháp khác khi Template yêu cầu một phương pháp cụ thể.

Ngưỡng so khớp và cách tính độ tin cậy sẽ được khóa sau khi có bộ ảnh kiểm thử đại diện.

---

7. LIVE SESSION VÀ QUYỀN ANDROID

7.1. Phân biệt ba năng lực

Không gộp ba khả năng dưới một quyền chung:

Năng lực| Cơ chế
Chụp ảnh màn hình| MediaProjection
Đọc cây giao diện và gửi thao tác| AccessibilityService
Hiển thị cửa sổ nổi| SYSTEM_ALERT_WINDOW

Mỗi quyền được yêu cầu đúng thời điểm khi người dùng mở chức năng cần nó.

7.2. MediaProjection

"platform-capture" chịu trách nhiệm:

- Yêu cầu người dùng cho phép chụp màn hình.
- Khởi động foreground service đúng loại.
- Khởi tạo MediaProjection.
- Tạo VirtualDisplay.
- Nhận frame ảnh.
- Chuyển frame thành Screen Snapshot.
- Dừng và giải phóng tài nguyên.

Một Live Session duy trì một phiên MediaProjection. Sau khi khởi tạo VirtualDisplay, các lần chụp Before/After lấy frame từ phiên hiện tại, không tạo lại VirtualDisplay cho từng Action.

Trên Android 14 trở lên, người dùng phải cấp quyền cho từng phiên MediaProjection; token bị giới hạn cách sử dụng và không được tái sử dụng tùy tiện để tạo nhiều phiên VirtualDisplay. Đây là ràng buộc phải xử lý ngay từ kiến trúc.

Ảnh từ vùng nội dung được Android bảo vệ bằng cơ chế secure surface có thể không chụp được. DrawUI phải tôn trọng giới hạn này, không tìm cách vượt qua.

7.3. AccessibilityService

"platform-accessibility" có hai nhóm nhiệm vụ:

- Đọc dữ liệu cây giao diện khi người dùng đã bật dịch vụ.
- Gửi thao tác được cho phép, ví dụ click hoặc gesture.

Chỉ bật các capability cần thiết.

Template lưu rõ phương pháp phân tích và hành động. Nếu một bước yêu cầu Accessibility nhưng dịch vụ không khả dụng, phiên phải Pause hoặc chuyển sang trạng thái Blocked. Không âm thầm đổi sang Vision.

Việc dùng Accessibility API để tự động hóa bị Google Play kiểm soát nghiêm ngặt. Chính sách hiện hành cấm việc dùng API này để cho phép ứng dụng tự khởi động, tự lập kế hoạch và tự thực hiện quyết định/hành động một cách tự chủ. Nếu định phát hành trên Google Play, cơ chế Template Runner phải được đánh giá chính sách riêng trước khi khóa thiết kế. Không được giả định rằng kỹ thuật chạy được đồng nghĩa với việc được phép phát hành.

7.4. Overlay Permission

"overlay" sử dụng cửa sổ "TYPE_APPLICATION_OVERLAY".

Chỉ hiển thị khi người dùng đã cấp quyền phù hợp. Nếu quyền bị thu hồi, bong bóng phải biến mất và phiên Live chuyển trạng thái an toàn.

Overlay không được giữ quyền điều khiển khi người dùng đã Stop Session.

7.5. Trạng thái Live Session

Đề xuất state machine:

CREATED
   |
   v
PERMISSION_PENDING
   |
   v
STARTING
   |
   v
RUNNING <------> PAUSED
   |
   v
STOPPING
   |
   v
STOPPED

Các nhánh lỗi:
BLOCKED
FAILED
INTERRUPTED

Ý nghĩa:

- CREATED: Phiên đã được tạo.
- PERMISSION_PENDING: Đang chờ người dùng cấp quyền.
- STARTING: Đang khởi tạo các dịch vụ.
- RUNNING: Đang hoạt động.
- PAUSED: Tạm dừng nhưng giữ dữ liệu.
- STOPPING: Đang giải phóng tài nguyên.
- STOPPED: Đã kết thúc bình thường.
- BLOCKED: Không thể tiếp tục vì thiếu quyền hoặc điều kiện.
- FAILED: Lỗi vận hành.
- INTERRUPTED: Bị gián đoạn do hệ thống hoặc tiến trình bị hủy.

Khi Android hủy tiến trình, dữ liệu đã ghi vẫn phải tồn tại. Phiên được đánh dấu INTERRUPTED và có thể mở lại để kiểm tra, tiếp tục chỉnh sửa hoặc khởi tạo phiên Live mới.

Không cam kết khôi phục được token MediaProjection sau khi tiến trình bị hủy.

---

8. BA LUỒNG NGHIỆP VỤ CHÍNH

8.1. Build Offline

Import Image
    |
    v
Create Build
    |
    v
Select Analysis Method
    |
    v
Analyze
    |
    v
Create / Edit Nodes
    |
    v
Create Node Transitions
    |
    v
Preview Overlay
    |
    v
Save Revision
    |
    v
Export JSON / PNG

Yêu cầu:

- Ảnh gốc không bị ghi đè.
- Dữ liệu Node có thể chỉnh sửa.
- Có thể thêm Node thủ công.
- Có thể xóa hoặc sửa kết quả phân tích.
- Có thể lưu phiên bản và mở lại.
- Có thể xem trước lớp Overlay.

8.2. Build Live

Open Live Build
    |
    v
Check Permissions
    |
    v
Start Capture Session
    |
    v
Capture Current Screen
    |
    v
Analyze
    |
    v
Edit Nodes / Transitions
    |
    v
Save Revision
    |
    v
Export

Live Build phải lưu được dữ liệu từng phần. Stop không đồng nghĩa với xóa phiên làm việc.

8.3. Flow Offline

Import Screen Images
    |
    v
Create Flow Screens
    |
    v
Analyze / Edit Nodes
    |
    v
Define Node Transitions
    |
    v
Connect Flow Edges
    |
    v
Arrange Flow
    |
    v
Simulate
    |
    v
Save Flow
    |
    v
Optional: Save as Template

Trong mô phỏng, người dùng phải chọn Flow Edge để chuyển sang màn hình kế tiếp.

Không tự đoán Edge hoặc tự chọn nhánh.

Nếu không có Edge được chọn thì dừng tại màn hình hiện tại.

8.4. Flow Live — Manual

Start Flow Live
    |
    v
Capture Before
    |
    v
User Operates Target App
    |
    v
Return to DrawUI
    |
    v
Select Node Transition
    |
    v
Press Next
    |
    v
Capture After
    |
    v
Validate Screen
    |
    v
Record Action / Flow Screen
    |
    v
Continue or Stop

Quy tắc:

- Không tự chọn Node Transition.
- Nếu chưa chọn Transition, không tạo chuyển tiếp.
- Nếu không đủ dữ liệu, dừng và giữ trạng thái hiện tại.
- Nếu phát hiện màn hình trùng, cảnh báo và không tự tạo Flow Screen mới.
- Có thể dừng giữa phiên và lưu phần đã ghi.

8.5. Flow Live — Template-driven

Select Template
    |
    v
Create Execution Session
    |
    v
Read Template Step
    |
    v
Apply Exact Analysis Method
    |
    v
Resolve Target
    |
    v
Execute / Request User Action
    |
    v
Capture Before / After
    |
    v
Validate Expected Result
    |
    v
Record Action and Flow State
    |
    v
Next Step

Nếu bước thực tế khác kết quả đã khai báo hoặc không tìm được Node:

- Dừng hoặc Pause phiên.
- Ghi lỗi và bằng chứng.
- Không tự sửa Template.
- Không tự đổi phương pháp phân tích.
- Không tiếp tục bước tiếp theo khi bước hiện tại chưa đạt điều kiện.

Kết quả Template Run tạo ra Flow hoặc dữ liệu phiên độc lập. Không sửa nội dung Template gốc.

---

9. KIẾN TRÚC XUẤT PNG FULL / CROP

Đây là module độc lập "core:export-image".

Build, Flow và Template Run chỉ cung cấp dữ liệu qua Action Record. Export Image không gọi trực tiếp vào logic của từng tính năng.

9.1. Hợp đồng đầu vào

Mỗi Action được đưa vào hệ thống xuất cần có:

Trường| Nội dung
Action ID| Mã ổn định
Sequence| Vị trí trong chuỗi
Before Asset| Ảnh trước hành động
After Asset| Ảnh sau hành động
Node Geometry| Vùng Node liên quan
Overlay Geometry| Dữ liệu hình vẽ đè lên ảnh
Action Type| Loại hành động
Metadata| Thông tin mô tả hành động
Screen Geometry| Hệ tọa độ và kích thước nguồn

Thiếu ảnh Before hoặc After thì Action chưa đủ điều kiện xuất hoàn chỉnh.

Không âm thầm thay ảnh thiếu bằng ảnh khác.

9.2. Layout bốn panel

Mỗi Action tạo một hàng gồm bốn panel theo thứ tự:

Panel| Nội dung
1. Before| Ảnh màn hình trước hành động
2. Action Overlay| Ảnh Before có hình biểu diễn hành động được vẽ trên Node
3. After| Ảnh màn hình sau hành động
4. Panel Metadata| Thông tin của Action

Đề xuất bố cục ảnh nhiều Action:

+----------+----------+----------+----------+
| BEFORE   | OVERLAY  | AFTER    | METADATA |
+----------+----------+----------+----------+
| ACTION 1 — bốn panel trên cùng một hàng     |
+----------+----------+----------+----------+
| ACTION 2 — bốn panel trên cùng một hàng     |
+----------+----------+----------+----------+
| ACTION 3 — bốn panel trên cùng một hàng     |
+----------+----------+----------+----------+

Tức là bốn panel nằm ngang, mỗi Action chiếm một hàng, các Action xếp dọc theo thứ tự. Đây là cách bố cục đề xuất để vừa giữ được cấu trúc bốn panel, vừa chứa được nhiều Action trong một ảnh.

9.3. Full Variant

- Giữ toàn cảnh màn hình.
- Mỗi ảnh chứa tối đa 3 Action.
- Action được xếp đúng thứ tự gốc.
- Trên 3 Action thì chia thành nhiều ảnh liên tiếp.

Ví dụ 8 Action:

Full[1] = Action 1, 2, 3
Full[2] = Action 4, 5, 6
Full[3] = Action 7, 8

9.4. Crop Variant

- Cùng bốn panel như Full.
- Ảnh được phóng gần vùng Node/Action.
- Mỗi ảnh chứa tối đa 5 Action.
- Trên 5 Action thì chia thành nhiều ảnh liên tiếp.

Ví dụ 8 Action:

Crop[1] = Action 1, 2, 3, 4, 5
Crop[2] = Action 6, 7, 8

Crop bổ sung cho Full, không thay thế Full.

9.5. Crop Engine

Crop Engine nhận vùng Node và hình học của Action.

Quy trình đề xuất:

1. Đọc tọa độ Node trước và sau.
2. Đọc vùng Overlay.
3. Xác định vùng bao phủ cần giữ.
4. Thêm khoảng đệm xung quanh vùng hành động.
5. Giới hạn vùng Crop trong kích thước ảnh nguồn.
6. Tạo phép biến đổi tọa độ tương ứng.
7. Áp dụng cùng hệ tọa độ cho Before, Overlay và After.

Vùng Crop cần giữ đủ bối cảnh để hiểu Action đang tác động lên thành phần nào.

Nếu Node dịch chuyển lớn giữa Before và After, phải xét vùng bao phủ của cả hai trạng thái để không cắt mất đối tượng quan trọng.

Không được lấy ảnh đã Crop rồi dùng trực tiếp tọa độ Overlay của ảnh gốc mà không biến đổi tọa độ.

9.6. Overlay Renderer

Overlay Renderer phải thể hiện được hành động trên Node trong ảnh Before.

Các kiểu hình có thể được hỗ trợ:

- Khung bao quanh Node.
- Điểm chạm.
- Mũi tên chỉ hướng.
- Đường đi của gesture.
- Vùng được nhấn mạnh.

Hình vẽ phải dựa trên dữ liệu Action, không tự suy diễn hành động chưa được ghi nhận.

9.7. Metadata Panel

Metadata Panel được tạo từ dữ liệu Action Record.

Các trường đề xuất:

- Action ID.
- Sequence.
- Action Type.
- Node ID.
- Tên Node.
- Màn hình nguồn.
- Màn hình đích nếu có.
- Analysis Method.
- Thời điểm.
- Kết quả.
- Thông tin bổ sung.

Metadata phải ánh xạ được chính xác với Action nằm trong cùng hàng.

Không dùng thứ tự mảng làm định danh duy nhất. Phải liên kết bằng Action ID.

9.8. Batch Splitter

Batch Splitter nhận danh sách Action đã sắp xếp và chia thành hai nhóm độc lập:

FULL:
batchSize = 3

CROP:
batchSize = 5

Ví dụ 8 Action:

FULL:
8 / 3 = 3 ảnh
3 + 3 + 2

CROP:
8 / 5 = 2 ảnh
5 + 3

Thứ tự Action phải giống nhau giữa Full và Crop.

Không được bỏ Action, đổi thứ tự hoặc tạo ID mới khi chia lô.

9.9. Export Manifest

Mỗi lần xuất có một Manifest JSON đi kèm.

Manifest lưu:

- Export Job ID.
- Nguồn Build/Flow/Template Run.
- Phiên bản dữ liệu.
- Danh sách Action ID.
- Danh sách ảnh Full.
- Danh sách ảnh Crop.
- Action thuộc từng ảnh.
- Kích thước từng ảnh.
- Phiên bản Render Engine.
- SHA256 của từng tệp.
- Thời điểm tạo.

Manifest là bản đồ liên kết giữa các ảnh và dữ liệu gốc.

9.10. Đặt tên tệp

Đề xuất:

<document-id>_FULL_001.png
<document-id>_FULL_002.png

<document-id>_CROP_001.png
<document-id>_CROP_002.png

<document-id>_manifest.json

Tên thực tế có thể bổ sung mã phiên hoặc timestamp để tránh ghi đè.

9.11. Điều kiện xuất

- Chỉ xuất các Action được chọn.
- Kiểm tra đủ Before, After, Node Geometry và Metadata.
- Không đủ dữ liệu thì báo danh sách Action lỗi.
- Không xóa hoặc bỏ mất Action lỗi khỏi tài liệu gốc.
- Có thể cho người dùng loại Action không đủ dữ liệu khỏi đợt xuất, nhưng phải thể hiện rõ trong kết quả.
- Ghi tệp tạm, kiểm tra nội dung và checksum, sau đó mới đưa vào vị trí đích.
- Lỗi khi xuất không được làm hỏng Build/Flow/Template.

PNG là định dạng ảnh chính. JSON Manifest là dữ liệu liên kết đi kèm.

---

10. LƯU TRỮ VÀ PHỤC HỒI

10.1. Room Database

Room lưu dữ liệu có cấu trúc:

- Workspace.
- Build.
- Build Revision.
- Screen Snapshot Metadata.
- Node.
- Node Transition.
- Flow.
- Flow Screen.
- Flow Edge.
- Template.
- Template Step.
- Execution Session.
- Action Record.
- Export Job.
- Asset Metadata.

Dùng khóa ngoại và Migration có kiểm soát.

Không lưu toàn bộ ảnh PNG lớn thành một khối trong bảng Room. Database chỉ lưu đường dẫn và metadata của tài sản.

10.2. File Store

Phân loại tệp:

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
│
└── cache/

Ảnh gốc là tài sản bất biến. Ảnh xử lý, Preview và ảnh xuất là tài sản riêng.

10.3. Transaction giữa Database và File

Room và hệ thống tệp không có chung một transaction nguyên tử. Vì vậy dùng quy trình ghi hai giai đoạn:

1. Ghi tài sản vào vùng tạm.
2. Kiểm tra kích thước, định dạng và checksum.
3. Chuyển tệp tới vị trí chính thức.
4. Ghi metadata và quan hệ bằng transaction Room.
5. Nếu lỗi, đánh dấu trạng thái để phục hồi.
6. Không xóa ảnh gốc chỉ vì bước ghi metadata thất bại.

Cần có cơ chế phát hiện tệp mồ côi và bản ghi tham chiếu bị thiếu.

10.4. Phiên bản và khôi phục

- Mỗi lần Save tạo hoặc cập nhật Revision theo quy tắc rõ ràng.
- Flow tham chiếu phiên bản Build bất biến.
- Template Run không sửa Template gốc.
- Action Record đã hoàn thành không bị xóa khi phiên Live bị dừng.
- Khi mở lại ứng dụng, kiểm tra các Session ở trạng thái RUNNING nhưng không còn tiến trình tương ứng và chuyển chúng thành INTERRUPTED.

10.5. Xuất dữ liệu ra ngoài

Dữ liệu nội bộ nằm trong app-private storage.

Khi xuất để người dùng sử dụng độc lập, dùng Storage Access Framework hoặc MediaStore phù hợp.

Ảnh, JSON và Manifest được ghi tới vị trí người dùng chọn. Với URI cần dùng lại, lưu quyền truy cập lâu dài khi Android cấp loại quyền đó.

---

11. BẢO MẬT VÀ QUYỀN RIÊNG TƯ

11.1. Local-first

- Không cần mạng để phân tích ảnh, chỉnh sửa Build, Flow hoặc Template.
- Không tự tải dữ liệu lên Cloud.
- Không gửi ảnh màn hình ra ngoài.
- Không lưu token hoặc thông tin đăng nhập của ứng dụng khác.
- Không ghi nội dung nhạy cảm của màn hình vào Logcat.

11.2. Kiểm soát quyền

Mỗi quyền phải có:

- Mô tả mục đích.
- Hướng dẫn cấp quyền.
- Trạng thái hiện tại.
- Nút mở trang cài đặt hệ thống.
- Cách xử lý khi bị từ chối hoặc thu hồi.

Không yêu cầu toàn bộ quyền ngay khi cài đặt.

11.3. Phiên Live

Khi phiên Live hoạt động:

- Có thông báo foreground phù hợp.
- Có nút Stop.
- Thể hiện trạng thái đang chụp màn hình.
- Không chạy ngầm sau khi người dùng dừng.
- Giải phóng tài nguyên khi kết thúc.
- Không tự động khởi động lại sau khi bị hệ thống chấm dứt.

---

12. HIỆU NĂNG VÀ ĐỘ ỔN ĐỊNH

12.1. Quản lý ảnh

Không giữ đồng thời toàn bộ ảnh gốc, ảnh Before, ảnh After, ảnh Crop và ảnh xuất trong RAM.

Quy trình đề xuất:

- Lưu tài sản gốc trên đĩa.
- Chỉ giải mã ảnh cần sử dụng.
- Dùng ảnh preview có kích thước phù hợp trong UI.
- Xuất PNG theo từng batch.
- Giải phóng bitmap sau khi dùng.
- Có kiểm tra dung lượng trống trước các tác vụ nặng.

12.2. Xử lý nền

Tác vụ tương tác Live thuộc Foreground Service khi Android yêu cầu.

Tác vụ xuất ảnh cần có tiến độ, khả năng hủy và trạng thái rõ ràng.

WorkManager chỉ dùng cho công việc nền phù hợp, không dùng để duy trì phiên chụp màn hình hoặc điều khiển ứng dụng đích.

12.3. Lỗi cần xử lý

- Người dùng thu hồi quyền.
- MediaProjection bị dừng.
- AccessibilityService mất kết nối.
- Overlay không thể hiển thị.
- Thiết bị đổi hướng màn hình.
- Ảnh đầu vào hỏng.
- Không tìm thấy Node.
- Node thay đổi vị trí.
- Bộ nhớ thiết bị không đủ.
- Tiến trình bị Android hủy.
- Ghi tệp thất bại.
- Database Migration thất bại.
- Export bị hủy giữa chừng.

Mỗi lỗi phải có trạng thái và thông tin chẩn đoán, không xử lý bằng cách bỏ qua lỗi.

---

13. KIỂM THỬ VÀ TIÊU CHÍ NGHIỆM THU

13.1. Unit Test

Kiểm tra:

- Tạo và cập nhật Node.
- Liên kết Node Transition.
- Tạo Flow Edge.
- Quy tắc chuyển trạng thái Session.
- Quy tắc Template Step.
- Phân tách Batch.
- Tính toán tọa độ Crop.
- Biến đổi tọa độ Overlay.
- Ánh xạ Action ID.
- Tạo Metadata.
- Sinh Manifest.

13.2. Integration Test

Kiểm tra:

- Import ảnh.
- Phân tích ảnh.
- Lưu Build.
- Đóng và mở lại Build.
- Tạo Flow từ nhiều Build.
- Mô phỏng Flow.
- Tạo Template.
- Chạy Template.
- Dừng giữa phiên và mở lại.
- Xuất PNG và JSON.
- Phục hồi khi ghi tệp thất bại.

13.3. PNG Golden Test

Bộ kiểm thử bắt buộc:

Số Action| Full| Crop
0| 0| 0
1| 1| 1
3| 1| 1
4| 2| 1
5| 2| 1
6| 2| 2
8| 3| 2
10| 4| 2
11| 4| 3

Mỗi trường hợp phải kiểm tra:

- Không thiếu Action.
- Không trùng Action.
- Thứ tự đúng.
- Tối đa 3 Action trong mỗi Full.
- Tối đa 5 Action trong mỗi Crop.
- Đủ bốn panel.
- Metadata khớp Action ID.
- Crop không làm lệch Overlay.
- Manifest ánh xạ đúng ảnh với Action.

13.4. Kiểm thử thiết bị

Ưu tiên kiểm tra thực tế trên:

- Android 17 hiện có.
- Thiết bị Xiaomi/HyperOS.
- Màn hình đổi hướng.
- Thu hồi quyền khi phiên đang hoạt động.
- Chuyển qua lại giữa DrawUI và ứng dụng đích.
- Bộ nhớ thấp.
- Chạy phiên Live kéo dài.
- Xuất ảnh có độ phân giải lớn.

---

14. CÔNG NGHỆ VÀ TOOLCHAIN ĐỀ XUẤT

14.1. Công nghệ chính

Thành phần| Lựa chọn
Ngôn ngữ| Kotlin
UI| Jetpack Compose
Thiết kế| Material 3, Design System riêng
Điều hướng| Navigation3
Kiến trúc| Layered Architecture + UDF
Trạng thái| ViewModel + StateFlow
Tác vụ bất đồng bộ| Kotlin Coroutines + Flow
Database| Room
Cài đặt| DataStore
Phân tích ảnh| OpenCV qua adapter riêng
Chụp màn hình| MediaProjection
Đọc/điều khiển giao diện| AccessibilityService
Floating UI| WindowManager Overlay
Xuất hình| Android Bitmap/Canvas và PNG
Xuất cấu trúc| JSON có version schema
Build| Gradle Kotlin DSL

Navigation3 đã có bản ổn định 1.2.2 trong tháng 11/2026. Room sử dụng nhánh ổn định 2.x làm phương án an toàn ban đầu; không tự chọn Room3 chỉ vì số phiên bản mới hơn. Phiên bản thư viện cuối cùng phải được khóa theo ma trận tương thích lúc thiết lập dự án.

14.2. Toolchain đang có

Theo kết quả khảo sát môi trường trước đó:

- JDK 21.
- Gradle 9.9.3.
- Android SDK API 37.
- Build Tools 36.0.0 và 37.0.0.
- NDK 28.2.13676358.

Đề xuất giữ nguyên toolchain đã khảo sát làm baseline. Không nâng cấp nếu chưa chứng minh được nhu cầu.

AGP, Kotlin Gradle Plugin, minSdk và targetSdk phải được kiểm tra tương thích trước khi khóa.

Không cần Flutter cho ứng dụng Android native này.

NDK không phải điều kiện bắt buộc cho phần lõi. Chỉ sử dụng khi một thư viện native thực sự cần nó. Mọi thư viện ".so" được đưa vào phải kiểm tra ABI và yêu cầu căn chỉnh bộ nhớ trang 16 KB trước khi phát hành.

---

15. KẾ HOẠCH TRIỂN KHAI THEO GIAI ĐOẠN

Giai đoạn 0 — Khóa thiết kế

- Xác nhận mô hình dữ liệu.
- Xác nhận kiến trúc module.
- Xác nhận quy tắc Full/Crop.
- Xác nhận hành vi Live.
- Xác nhận chính sách lưu trữ và quyền.
- Chốt các quyết định đang mở.

Điều kiện qua: Bản kiến trúc được duyệt.

Giai đoạn 1 — Khung ứng dụng

- Tạo ứng dụng Android native mới.
- Cấu hình Gradle và thư viện.
- Tạo module nền.
- Tạo Design System.
- Dựng điều hướng theo Figma.
- Tích hợp cơ sở dữ liệu và File Store.

Điều kiện qua: Build được APK, mở ứng dụng, điều hướng được và lưu được dữ liệu kiểm thử.

Giai đoạn 2 — Build Offline

- Import ảnh.
- Phân tích.
- Tạo và chỉnh sửa Node.
- Tạo Node Transition.
- Preview Overlay.
- Save/Load Revision.

Điều kiện qua: Dữ liệu vẫn đầy đủ sau khi đóng và mở lại.

Giai đoạn 3 — PNG Full/Crop

- Xây Action Record.
- Overlay Renderer.
- Crop Engine.
- Full Composer.
- Crop Composer.
- Batch Splitter.
- Metadata Renderer.
- Manifest JSON.

Điều kiện qua: Bộ PNG Golden Test đạt toàn bộ tiêu chí.

Giai đoạn 4 — Flow Offline

- Quản lý Flow Screen.
- Kết nối Flow Edge.
- Mô phỏng.
- Save/Load.
- Save as Template.

Điều kiện qua: Flow không tự chọn chuyển tiếp và mở lại đúng trạng thái.

Giai đoạn 5 — Live Foundation

- MediaProjection.
- Foreground Service.
- Accessibility Adapter.
- Overlay.
- Live Session State Machine.
- Before/After Capture.
- Khôi phục phiên gián đoạn.

Điều kiện qua: Có thể bắt đầu, Pause, Stop, lưu và mở lại dữ liệu mà không làm mất Action đã ghi.

Giai đoạn 6 — Template và Execution

- Template Editor.
- Template Step.
- Chỉ định Analysis Method.
- Execution Engine.
- Kiểm tra kết quả thực tế.
- Tạo Flow từ phiên Template Run.

Điều kiện qua: Không đổi phương pháp phân tích hoặc tự vượt qua bước thất bại.

Giai đoạn 7 — Hoàn thiện và kiểm thử

- Kiểm thử thiết bị thực.
- Kiểm thử quyền Android.
- Đo RAM và tốc độ.
- Kiểm thử lỗi.
- Kiểm thử xuất dữ liệu.
- Đối chiếu UI với Figma.
- Kiểm tra khả năng phát hành theo kênh phân phối được chọn.

Điều kiện qua: Tất cả tiêu chí nghiệm thu đã xác định đều PASS.

---

16. CÁC QUYẾT ĐỊNH CẦN XÁC NHẬN

Những mục sau là đề xuất thiết kế, chưa được coi là quyết định cuối cùng.

ID| Quyết định| Đề xuất hiện tại
D-01| Nền tảng| Android native Kotlin
D-02| UI| Jetpack Compose + Material 3
D-03| Điều hướng| Single Activity + Navigation3
D-04| Database| Room 2.x ổn định
D-05| Lưu trữ| App-private File Store + SAF khi xuất
D-06| Phân tích| Accessibility, Vision và Hybrid
D-07| Live Capture| MediaProjection
D-08| Live Interaction| Accessibility Adapter, có kiểm soát quyền
D-09| Floating UI| WindowManager Overlay
D-10| PNG Layout| Bốn panel ngang, mỗi Action một hàng, Action xếp dọc
D-11| Full| Tối đa 3 Action/ảnh
D-12| Crop| Tối đa 5 Action/ảnh
D-13| Liên kết| Action ID dùng chung Full, Crop và Manifest
D-14| Lưu dữ liệu| Local-first, không tự đồng bộ mạng
D-15| Phiên bản| Baseline JDK 21, Gradle 9.9.3, SDK API 37
D-16| NDK| Không bắt buộc, chỉ dùng khi có nhu cầu native
D-17| Template Run| Không đổi phương pháp phân tích; lỗi thì dừng
D-18| Live Manual| Không chọn Transition thay người dùng
D-19| Dữ liệu Flow| Tham chiếu Build Revision bất biến
D-20| Khôi phục| Lưu checkpoint; phiên Live bị ngắt chuyển INTERRUPTED

16.1. Những điểm chưa thể khóa thay mày

1. Bố cục nhiều Action trong PNG: Tao đề xuất mỗi Action là một hàng có bốn cột. Cần xác nhận cách hiểu này.
2. Kênh phân phối: Chỉ cài riêng trên thiết bị hay có kế hoạch Google Play. Điều này ảnh hưởng trực tiếp đến giới hạn của Accessibility và Template Runner.
3. Mức tự động hóa Template: Chạy có xác nhận của người dùng hay chạy theo chuỗi tự động. Phải đối chiếu chính sách phân phối trước khi thiết kế chức năng cuối.
4. Phạm vi thiết bị hỗ trợ: Chỉ Android hiện tại hay cần hỗ trợ các phiên bản Android thấp hơn.
5. Min SDK / Target SDK: Chưa khóa cho tới khi kiểm tra tương thích build và yêu cầu phát hành.
6. Các trường Metadata: Danh sách ở trên là mặc định đề xuất; cần chốt trường nào bắt buộc xuất hiện trên ảnh.

---

17. TIÊU CHÍ DUYỆT KIẾN TRÚC

Bản kiến trúc chỉ được coi là đã duyệt khi các nguyên tắc sau được chấp thuận:

- [ ] DrawUI mới được thiết kế độc lập, không tái sử dụng source cũ.
- [ ] Build, Flow, Template là ba loại tài liệu độc lập nhưng dùng chung Action Record.
- [ ] Build Revision được quản lý bất biến khi Flow tham chiếu.
- [ ] Template gốc không bị thay đổi khi chạy.
- [ ] Phân tích Accessibility, Vision và Hybrid độc lập.
- [ ] Phiên Live có state machine và checkpoint.
- [ ] Quyền Capture, Accessibility và Overlay tách biệt.
- [ ] PNG Full/Crop dùng chung Action ID.
- [ ] Full tối đa 3 Action/ảnh; Crop tối đa 5 Action/ảnh.
- [ ] Bốn panel có thứ tự cố định.
- [ ] Crop và Overlay dùng phép biến đổi tọa độ chính xác.
- [ ] Manifest có thể truy ngược ảnh về Action.
- [ ] Database và File Store có cơ chế phục hồi khi lỗi.
- [ ] UI theo đúng Figma đã duyệt.
- [ ] Không phát triển Template Runner trái với giới hạn Android hoặc chính sách phân phối đã chọn.

Trạng thái cuối: Chờ xác nhận kiến trúc. Không có source mới, không có thay đổi repository và chưa có lệnh triển khai.

DRAWUI — PHỤ LỤC KIẾN TRÚC V0.2

Ngày khảo sát: 11/12/2026
Nền tảng: Xiaomi 15T Pro · Android 17 · API 37
Phạm vi: Ứng dụng cá nhân, cài đặt riêng, không phát hành công khai
Trạng thái: Bản cập nhật kỹ thuật để xác nhận trước khi triển khai.

---

1. CÁC QUYẾT ĐỊNH ĐÃ CHỐT

Hạng mục| Quyết định
Kiến trúc| Android native, Kotlin
Giao diện| Jetpack Compose, Material 3
Thiết bị mục tiêu| Android 17 trở lên
Min SDK đề xuất| 37
Compile SDK| 37
Target SDK| 37
Phân phối| Cài APK riêng
Mạng| Local-first, không tự gửi dữ liệu ra ngoài
Build / Flow / Template| Giữ ba module nghiệp vụ độc lập
Template Live| Tự động chạy toàn bộ sau khi khởi động phiên
PNG| Mỗi Action một hàng, bốn cột
Full| Tối đa 3 Action/ảnh
Crop| Tối đa 5 Action/ảnh
Metadata| Dùng đầy đủ bộ trường đã đề xuất
Quyền Android| Ưu tiên khai thác đầy đủ năng lực cần thiết

Không cần hỗ trợ Android cũ. "minSdk = 37" là lựa chọn phù hợp nếu ứng dụng chỉ phục vụ máy Android 17 trở lên.

2. MODULE MỚI BỔ SUNG

Giữ toàn bộ module trong v0.1 và thêm năm module:

core/
├── device-capabilities/
├── analysis-ocr/
├── analysis-genai/
├── termux-bridge/
└── platform-adb/

2.1. Device Capabilities

Module này kiểm tra năng lực thật của thiết bị trước khi chạy một chức năng.

Nó theo dõi:

- Phiên bản Android và API.
- ABI và khả năng nạp thư viện native.
- Dung lượng RAM và bộ nhớ trống.
- Trạng thái Accessibility Service.
- Khả năng chụp ảnh màn hình.
- Khả năng hiển thị cửa sổ nổi.
- Trạng thái MediaProjection.
- Trạng thái cài đặt và phiên bản Termux.
- Khả năng RUN_COMMAND và quyền cho ứng dụng ngoài gọi lệnh.
- Sự tồn tại và phiên bản ADB trong Termux.
- Trạng thái Developer Options và Wireless Debugging.
- Trạng thái ghép đôi ADB.
- Trạng thái kết nối ADB và endpoint IP động:cổng 5555.
- Danh tính shell và khả năng thực hiện từng thao tác ADB được cho phép.
- Trạng thái AICore và mô hình Gemini Nano.
- Khả năng chạy OpenCV.

Khi một chức năng không khả dụng, UI phải giải thích đúng nguyên nhân và chỉ cách bật năng lực tương ứng.

Không được đánh dấu PASS chỉ vì quyền đã được khai báo trong Manifest. Phải kiểm tra quyền và khả năng hoạt động thực tế.

2.2. Analysis OCR

Module nhận ảnh và trả về các vùng chữ cùng tọa độ.

Kết quả phải có:

- Text.
- Bounding Box.
- Ngôn ngữ nếu xác định được.
- Độ tin cậy nếu thư viện cung cấp.
- Nguồn ảnh.
- Phương pháp nhận diện.

OCR chỉ cung cấp dữ liệu chữ và vị trí; không tự quyết định Node nào được click.

2.3. Analysis GenAI

Module AI chạy riêng, có thể bật hoặc tắt.

Ứng dụng dự kiến dùng AI để:

- Mô tả thành phần giao diện bằng ngôn ngữ tự nhiên.
- So sánh ảnh Before và After.
- Gợi ý tên và loại Node.
- Gợi ý Metadata cho Action.
- Phát hiện những thay đổi ngữ nghĩa có thể chưa được thuật toán hình học nhận ra.

AI không được trực tiếp gửi thao tác click, swipe hoặc gesture.

Kết quả AI phải được phân tích, kiểm tra kiểu dữ liệu và đối chiếu với thông tin hình học trước khi lưu vào tài liệu.

2.4. Termux Bridge

Module cầu nối giữa DrawUI và Termux.

DrawUI gọi Termux thông qua RUN_COMMAND Intent và nhận kết quả bằng callback hoặc PendingIntent.

Trách nhiệm:

- Kiểm tra Termux đã cài và phiên bản tương thích.
- Kiểm tra quyền RUN_COMMAND.
- Kiểm tra tùy chọn cho phép ứng dụng ngoài gọi lệnh.
- Chỉ gọi các action ID đã định nghĩa trong danh sách cho phép.
- Truyền tham số theo kiểu dữ liệu đã định nghĩa và kiểm tra trước.
- Nhận, chuẩn hóa và phân loại kết quả trả về.
- Quản lý timeout, lỗi, hủy và trạng thái tiến trình.

Ranh giới bảo mật:

- Không ghép chuỗi đầu vào thành lệnh shell tùy ý.
- Không cho AI sinh và thực thi trực tiếp lệnh shell.
- Không cho Template truyền lệnh tùy ý.
- Mỗi action phải ánh xạ tới script hoặc thao tác cố định đã được kiểm tra.
- Không ghi pairing code, private key hoặc thông tin xác thực vào log.

2.5. Platform ADB

Module quản lý kết nối và thao tác ADB thông qua Termux.

Trách nhiệm:

- Kiểm tra binary ADB và phiên bản.
- Kiểm tra trạng thái Wireless Debugging và ghép đôi.
- Kiểm tra thiết bị có trạng thái device trong adb devices.
- Chuẩn hóa endpoint kết nối theo IP động và TCP port 5555.
- Phát hiện IP thay đổi và yêu cầu kiểm tra lại kết nối.
- Chuẩn hóa stdout, stderr, exit code và trạng thái lỗi.
- Phân loại lỗi kết nối, lỗi xác thực, giới hạn quyền và lỗi hệ thống.

Nguồn phát hiện IP theo thứ tự:

1. Android ConnectivityManager, NetworkCallback và LinkProperties.
2. Termux:API termux-wifi-connectioninfo.
3. ifconfig làm phương án dự phòng.

Không dùng ip addr hoặc ip route chạy trực tiếp trong Termux làm nguồn chính vì giới hạn netlink trên Android.

Quy tắc endpoint:

- IP được phát hiện tại thời điểm chạy, không hardcode.
- TCP port đích là 5555 theo cấu hình đã chốt.
- Endpoint có dạng <IP_ĐỘNG>:5555.
- Không tự chuyển sang một cổng động khác khi endpoint không hoạt động.
- Wireless Debugging pairing có thể sử dụng cổng riêng do Android cấp; không đồng nhất cổng ghép đôi với endpoint TCP 5555.

Để sử dụng TCP 5555, thiết bị phải có phiên ADB được ủy quyền và chế độ TCP/IP tương ứng đã được kích hoạt hợp lệ. Việc kích hoạt là thao tác thay đổi trạng thái thiết bị, không tự thực hiện âm thầm.

Điều kiện READY:

- Termux và RUN_COMMAND sẵn sàng.
- ADB tồn tại và chạy được.
- Thiết bị xuất hiện với trạng thái device.
- Endpoint IP động:5555 có thể kết nối.
- Danh tính shell và phạm vi quyền được xác định.

ADB Shell chạy dưới UID shell, không phải root. Không được thiết kế tính năng dựa trên giả định có quyền root.

Khi ADB mất kết nối, tác vụ cần ADB phải chuyển sang BLOCKED hoặc FAILED theo loại tác vụ; không tự bỏ qua bước bắt buộc.

3. BỘ THƯ VIỆN VÀ TOOLCHAIN ĐỀ XUẤT

3.1. Bộ công cụ biên dịch

Thành phần| Phiên bản đề xuất| Ghi chú
JDK| 21| Giữ môi trường hiện có
Kotlin| 2.5.0| Bản ổn định mới
AGP| 9.4.1| Tương thích đầy đủ với Kotlin 2.5.0
Gradle Wrapper| 9.8.1| Nằm trong dải tương thích đầy đủ của Kotlin 2.5.0
KSP| 2.3.15| Dùng cho Room3
Android SDK| API 37| Đúng thiết bị mục tiêu
Build Tools| 37.0.0| Đã có trong môi trường
NDK| 28.2.13676358| Đã có, dùng khi cần thư viện native

Không sửa Gradle cài đặt toàn hệ thống chỉ để đổi phiên bản dự án. Dự án sẽ dùng Gradle Wrapper riêng.

Gradle 9.9.4 và AGP 9.5.3 là các bản mới hơn, nhưng Kotlin 2.5.0 có dải tương thích đầy đủ được công bố tới AGP 9.4.1 và Gradle 9.8.1. Vì vậy, tao chọn cặp có tương thích rõ ràng làm nền triển khai. Gradle 9.9.4 được giữ làm ứng viên nâng cấp sau khi kiểm tra build, không mặc định ghép vào ngay.

Không dùng bản alpha, beta hoặc nightly cho các thành phần lõi.

3.2. Giao diện

Thư viện| Phiên bản
Compose BOM| 2026.12.00
Compose UI| 1.13.1
Compose Foundation| 1.13.1
Compose Runtime| 1.13.1
Material 3| 1.5.0
Material 3 Adaptive| 1.3.0
Navigation3| 1.2.2
Lifecycle| 2.11.1

Nâng cấp trải nghiệm:

- Sử dụng Material 3 Expressive để có các thành phần giao diện mới, chuyển động và trạng thái tương tác phong phú hơn.
- Sử dụng Material 3 Adaptive để tổ chức bố cục dạng danh sách–chi tiết và các khung nội dung hỗ trợ.
- Dùng Navigation3 để kiểm soát Back Stack, nhiều luồng điều hướng và truyền kết quả giữa màn hình.
- Dùng Compose Canvas để vẽ Node, vùng chọn, mũi tên, điểm chạm và đường gesture.

Không dùng các API alpha chỉ để có hiệu ứng mới. Giao diện phải ưu tiên độ chính xác và khả năng thao tác.

3.3. Database và lưu trữ

Thư viện| Phiên bản
Room3| 3.0.3
DataStore| 1.3.0
WorkManager| 2.12.0

Chọn Room3 thay cho Room2 vì đây là ứng dụng mới, chưa có cơ sở dữ liệu cũ cần di trú.

Room3 sử dụng namespace "androidx.room3", có API hướng Kotlin và hỗ trợ KSP. Không trộn Room2 và Room3 trong cùng một lớp dữ liệu của DrawUI.

DataStore dùng cho thiết lập và trạng thái tùy chọn.

WorkManager chỉ dùng cho tác vụ nền có thể trì hoãn, chẳng hạn xuất nhiều ảnh, tạo bản xem trước hoặc kiểm tra dữ liệu. Không dùng WorkManager để duy trì Live Session hoặc tự động điều khiển ứng dụng đích.

3.4. Phân tích hình ảnh

Thư viện| Phiên bản / hướng dùng
OpenCV| 5.1.0
ML Kit Text Recognition| Bản bundled 16.0.1 cho Offline mặc định
ML Kit Text Recognition| Bản Play Services 19.0.2 là tùy chọn khác

OpenCV chịu trách nhiệm phân tích hình học, vùng ảnh, biên và các đặc trưng thị giác.

OCR chịu trách nhiệm nhận diện chữ và tọa độ văn bản.

Tao đề xuất dùng bản OCR bundled làm cấu hình mặc định vì mô hình đi kèm ứng dụng, không phải đợi Google Play Services tải mô hình lần đầu. Đổi lại, kích thước APK lớn hơn.

Bản OCR Play Services có thể dùng trong một cấu hình khác khi thiết bị đáp ứng đầy đủ điều kiện. Không đưa cả hai bản vào cùng đường chạy nếu chúng gây xung đột hoặc tăng dung lượng không cần thiết.

3.5. AI chạy trên thiết bị

Sử dụng ML Kit GenAI Prompt API 1.0.0 làm ứng viên chính.

Mô hình Gemini Nano chạy trên thiết bị thông qua thành phần hệ thống AICore.

Các trường hợp sử dụng:

1. Phân tích ngữ nghĩa ảnh giao diện.
2. So sánh Before và After.
3. Mô tả thay đổi trên màn hình.
4. Gợi ý loại Node.
5. Gợi ý nội dung Metadata.
6. Tóm tắt kết quả một phiên Flow.

AI là lớp hỗ trợ. Kết quả phân tích hình học, tọa độ Node và lịch sử Action vẫn phải có nguồn dữ liệu xác định.

Tính năng GenAI phải có kiểm tra tình trạng mô hình trước khi sử dụng. Nếu AICore hoặc mô hình không sẵn sàng, Build/Flow/Template vẫn chạy bằng các phương pháp phân tích còn lại.

Không lấy Agent API alpha hoặc Structured Output thử nghiệm làm thành phần bắt buộc của sản phẩm.

3.6. Termux Bridge và ADB

Thành phần| Cấu hình
Termux| 0.118.3 đã khảo sát
ADB| 37.0.0p1 đã khảo sát
Termux API| 0.60.0 đã khảo sát
Giao tiếp| RUN_COMMAND Intent + callback/PendingIntent
ADB endpoint| IP động + TCP 5555

Không tự cài lại các thành phần đã có trên thiết bị.

Phiên bản thực tế phải được kiểm tra lại trước khi tích hợp. Không coi kết quả khảo sát hiện tại là bảo đảm tương thích cho mọi phiên bản tương lai.

Việc ghép đôi Wireless Debugging do người dùng thao tác qua giao diện Android. Ứng dụng không giả định có thể âm thầm bật Developer Options, Wireless Debugging hoặc tự phê duyệt ghép đôi.

Kết nối TCP 5555 cần được kiểm chứng sau khi kích hoạt hợp lệ. Không giả định endpoint luôn tồn tại sau khi khởi động lại, thay đổi IP hoặc tắt Wireless Debugging.


---

4. THIẾT KẾ QUYỀN ANDROID — FULL LOCAL CAPABILITY

Tạo một khu vực riêng trong Settings:

Full Local Capability

Khu vực này hiển thị từng năng lực, trạng thái hiện tại, mục đích, cách bật và kết quả kiểm tra.

Không có nút giả lập rằng ứng dụng đã có quyền khi Android chưa cấp.

4.1. Quyền và năng lực chính

Năng lực| Cơ chế| Mức ưu tiên
Đọc cây giao diện| AccessibilityService| Bắt buộc cho Live đầy đủ
Click và gesture| AccessibilityService| Bắt buộc cho Template tự động
Chụp ảnh cửa sổ| Accessibility screenshot API| Ưu tiên cao
Chụp toàn màn hình dự phòng| MediaProjection| Khi cần
Cửa sổ nổi| Accessibility Overlay| Ưu tiên cao
Cửa sổ nổi dự phòng| SYSTEM_ALERT_WINDOW| Tùy trường hợp
Thông báo phiên chạy| Notification| Khuyến nghị
Tiến trình chụp màn hình| MediaProjection Foreground Service| Khi dùng MediaProjection
Truy vấn ứng dụng cài đặt| Package visibility| Tùy nhu cầu
Thao tác ADB có kiểm soát| Termux Bridge + Platform ADB| Khi tính năng yêu cầu
Chạy nền ổn định| Cài đặt pin/Autostart HyperOS| Khi cần

4.2. AccessibilityService

Khai báo những capability cần thiết:

- "canRetrieveWindowContent".
- "canPerformGestures".
- "canTakeScreenshot".
- "FLAG_RETRIEVE_INTERACTIVE_WINDOWS".

Có thể thêm "FLAG_INCLUDE_NOT_IMPORTANT_VIEWS" để quét sâu những thành phần mà ứng dụng đích không đánh dấu là quan trọng cho Accessibility.

Cờ quét sâu nên có tùy chọn bật/tắt vì nó có thể làm cây giao diện lớn hơn và tăng chi phí xử lý.

Các thao tác chính:

- Đọc nội dung và cấu trúc Node.
- Tìm Node theo điều kiện.
- Gửi click thông qua Accessibility Node Action.
- Gửi gesture thông qua "dispatchGesture".
- Chụp ảnh màn hình hoặc cửa sổ.
- Phát hiện thay đổi cửa sổ và ứng dụng đang hoạt động.

Người dùng phải bật AccessibilityService trong phần cài đặt Android. Ứng dụng không thể tự bật quyền này.

4.3. Capture Architecture

Ưu tiên chụp ảnh qua AccessibilityService:

CAPTURE REQUEST
      |
      v
Accessibility Screenshot
      |
      ├── Window Screenshot
      |
      └── Display Screenshot
      |
      v
Validate Frame
      |
      v
Create Snapshot Asset
      |
      v
Save Action Record

API chụp ảnh cửa sổ được ưu tiên khi chỉ cần nội dung ứng dụng đích.

MediaProjection là đường dự phòng khi cần chụp toàn màn hình hoặc trường hợp Accessibility Capture không đáp ứng yêu cầu.

MediaProjection vẫn phải xin phép người dùng theo quy định hệ thống cho mỗi phiên. Không có cách hợp lệ để bỏ qua hộp thoại đồng ý này.

Ảnh từ cửa sổ bảo vệ bằng "FLAG_SECURE" có thể không chụp được. DrawUI không tìm cách vượt cơ chế bảo vệ đó.

4.4. Floating Overlay

Ưu tiên:

"TYPE_ACCESSIBILITY_OVERLAY"

Lý do:

- Chỉ hoạt động khi AccessibilityService đã được kết nối.
- Phù hợp với cửa sổ hỗ trợ truy cập.
- Tránh phải phụ thuộc SYSTEM_ALERT_WINDOW trong đường chạy chính.

Nếu thiết bị hoặc tình huống cụ thể không đáp ứng, mới dùng:

"TYPE_APPLICATION_OVERLAY"

Khi đó người dùng phải tự bật quyền hiển thị trên ứng dụng khác.

Overlay phải có khả năng ẩn trước khi chụp ảnh, tránh để bong bóng DrawUI lọt vào ảnh Before/After.

4.5. Các quyền tùy chọn

- "SYSTEM_ALERT_WINDOW": chỉ dùng làm đường dự phòng.
- "POST_NOTIFICATIONS": để hiển thị trạng thái phiên rõ ràng.
- "QUERY_ALL_PACKAGES": chỉ khai báo nếu thật sự cần liệt kê tất cả ứng dụng đã cài.
- "PACKAGE_USAGE_STATS": chỉ dùng khi cần dữ liệu thống kê sử dụng ứng dụng.
- Quyền bỏ tối ưu pin và Autostart: cấu hình thủ công trên HyperOS khi thử nghiệm chứng minh tiến trình bị hệ thống dừng.

Không xin "MANAGE_EXTERNAL_STORAGE" mặc định. Dùng thư mục riêng của ứng dụng và Storage Access Framework.

Không xin "WRITE_SECURE_SETTINGS", quyền quản trị thiết bị hoặc quyền root khi chưa có chức năng cụ thể cần chúng.

---

5. TEMPLATE RUNNER — AUTOMATIC MODE

Template sẽ tự động thực hiện toàn bộ các bước sau khi người dùng khởi động phiên.

Không yêu cầu người dùng bấm xác nhận từng bước.

5.1. Cơ chế hoạt động

USER START
    |
    v
CHECK CAPABILITIES
    |
    v
CREATE SESSION
    |
    v
LOAD TEMPLATE
    |
    v
RUN STEP
    |
    ├── Capture Before
    ├── Analyze by exact method
    ├── Resolve Node
    ├── Execute specified action
    ├── Capture After
    ├── Validate expected result
    └── Record Action
    |
    v
NEXT STEP
    |
    v
COMPLETE

5.2. Không yêu cầu xác nhận từng bước

Khi phiên đã được khởi động, Template Runner tự chạy theo thứ tự đã định nghĩa.

Người dùng vẫn có thể:

- Pause.
- Resume.
- Stop.
- Xem bước đang chạy.
- Mở kết quả từng Action.
- Lưu phần đã hoàn thành.

5.3. Kiểm soát lỗi

Mỗi Step có:

- Timeout.
- Điều kiện trước khi thực hiện.
- Điều kiện kết quả sau thực hiện.
- Retry Policy.
- Số lần thực hiện tối đa.
- Điều kiện dừng.
- Action ID.

Mặc định không tự thử lại khi chưa được cấu hình.

Nếu Node không tồn tại, kết quả sai, phương pháp phân tích không khả dụng hoặc quyền bị mất, phiên phải dừng với trạng thái phù hợp và giữ nguyên dữ liệu đã ghi.

Không tự chuyển Accessibility sang Vision hoặc ngược lại.

Để tránh vòng lặp:

- Có giới hạn thời gian toàn phiên.
- Có giới hạn số lần lặp.
- Có phát hiện trạng thái màn hình lặp lại.
- Có giới hạn số Action.
- Có nút Stop độc lập với Template Runner.

5.4. AI không điều khiển trực tiếp

Gemini Nano có thể gợi ý thông tin hoặc giải thích trạng thái.

Nhưng việc điều khiển ứng dụng đích chỉ do Execution Engine thực hiện từ Action Specification đã được xác định.

Không cho AI tự nghĩ ra lệnh rồi gửi trực tiếp tới AccessibilityService.

5.5. Điểm dừng bảo vệ

Không tự động xác nhận các hộp thoại nhạy cảm như:

- Cấp quyền hệ thống.
- Xác nhận giao dịch hoặc thanh toán.
- Nhập mật khẩu, mã OTP hoặc thông tin bí mật.
- Các hộp thoại bảo mật của Android.
- Màn hình khóa hoặc nội dung được bảo vệ.

Đây là điểm dừng an toàn, không phải xác nhận cho từng bước Template thông thường.

---

6. YÊU CẦU RIÊNG CHO ANDROID 17

Android 17 là API 37. Có các điểm phải đưa vào tiêu chí kiểm thử:

1. Các thư viện native ".so" phải đáp ứng yêu cầu nạp mã native an toàn; tệp được nạp qua "System.load()" cần ở trạng thái chỉ đọc.
2. Mọi thư viện native có sẵn phải kiểm tra tương thích trang nhớ 16 KB.
3. NDK r28 trở lên hỗ trợ căn chỉnh ELF 16 KB khi build theo cấu hình phù hợp.
4. OpenCV Android package phải kiểm tra ABI "arm64-v8a".
5. Không tự sao chép hoặc nạp thư viện native từ vùng có thể ghi nếu không có lý do kỹ thuật được kiểm soát.

Đây là một cổng kiểm thử bắt buộc trước khi coi APK là tương thích Android 17.

---

7. QUY TẮC OFFLINE VÀ DỮ LIỆU

- Ảnh màn hình lưu cục bộ.
- Database lưu cục bộ.
- Action Record lưu cục bộ.
- Export PNG/JSON thực hiện cục bộ.
- GenAI xử lý bằng mô hình trên thiết bị khi khả dụng.
- Không tự tải ảnh hoặc metadata ra máy chủ.
- Không cần tài khoản.
- Không cần API Key.
- Không có chức năng đồng bộ Cloud trong ứng dụng.

Quyền truy cập mạng không được khai báo nếu không có chức năng cụ thể cần tới nó. Việc hệ thống AICore hoặc Google Play Services tự quản lý tải mô hình là hoạt động của thành phần hệ thống, không đồng nghĩa DrawUI gửi ảnh màn hình lên dịch vụ đám mây.

---

8. KIỂM THỬ NÂNG CAO

Bổ sung các bài kiểm tra sau so với v0.1:

Android 17

- Nạp OpenCV native libraries.
- Kiểm tra thư viện ".so" chỉ đọc.
- Kiểm tra căn chỉnh bộ nhớ 16 KB.
- Kiểm tra ảnh đầu ra ở API 37.
- Kiểm tra quyền Accessibility sau khi khởi động lại thiết bị.

Accessibility Capture

- Chụp cửa sổ ứng dụng đích.
- Chụp toàn màn hình.
- Chụp khi có Overlay.
- Chụp khi thay đổi ứng dụng.
- Chụp khi ứng dụng đích thay đổi hướng.
- Kiểm tra secure window.
- Kiểm tra giới hạn tốc độ chụp.

Template Automatic Mode

- Chạy nhiều Step liên tục.
- Không xuất hiện hộp thoại xác nhận từng bước.
- Pause/Resume.
- Stop giữa chừng.
- Node không tìm thấy.
- Kết quả sai.
- Hết Timeout.
- Mất Accessibility.
- Mất Overlay.
- Android hủy tiến trình.

On-device AI

- Kiểm tra AICore.
- Kiểm tra mô hình Gemini Nano.
- So sánh ảnh Before/After.
- Kiểm tra kết quả AI sai cấu trúc.
- Kiểm tra khi AI không khả dụng.
- Kiểm tra khi tắt mạng sau khi mô hình đã sẵn sàng.

Termux Bridge và ADB

- Kiểm tra Termux đã cài và phiên bản.
- Kiểm tra RUN_COMMAND permission.
- Kiểm tra tùy chọn cho phép ứng dụng ngoài gọi lệnh.
- Kiểm tra callback/PendingIntent và kết quả trả về.
- Kiểm tra action ID không nằm trong allowlist.
- Kiểm tra tham số sai kiểu và dữ liệu không hợp lệ.
- Kiểm tra timeout, hủy và lỗi tiến trình.
- Kiểm tra ADB binary và phiên bản.
- Kiểm tra trạng thái ghép đôi.
- Kiểm tra kết nối endpoint IP động:5555.
- Kiểm tra IP thay đổi khi chuyển mạng hoặc DHCP cấp lại.
- Kiểm tra kết nối lại sau khi endpoint thay đổi.
- Kiểm tra mất kết nối giữa phiên chạy.
- Kiểm tra khởi động lại thiết bị.
- Kiểm tra tắt Wireless Debugging.
- Kiểm tra trạng thái ADB không phải device.
- Kiểm tra UID shell và giới hạn quyền thực tế.
- Kiểm tra không ghi thông tin xác thực vào log.
- Kiểm tra không có đường thực thi shell tùy ý từ AI hoặc Template.
- Kiểm tra tác vụ phụ thuộc ADB chuyển BLOCKED/FAILED khi mất kết nối.
---

9. CỔNG DUYỆT BẢN V0.2

Những phần đã được người dùng quyết định:

- [x] Ứng dụng cá nhân, không phát hành công khai.
- [x] Android 17 trở lên.
- [x] Template tự động toàn bộ.
- [x] PNG bốn cột, mỗi Action một hàng.
- [x] Full tối đa 3 Action.
- [x] Crop tối đa 5 Action.
- [x] Metadata theo bộ trường đề xuất.
- [x] Ưu tiên quyền Android để sử dụng tối đa chức năng.

Những đề xuất kỹ thuật cần xác nhận:

- [ ] Chọn toolchain Kotlin 2.5.0 + AGP 9.4.1 + Gradle Wrapper 9.8.1.
- [ ] Chọn Room3 3.0.3 và KSP 2.3.15.
- [ ] Chọn Compose BOM 2026.12.00, Material3 1.5.0 và Navigation3 1.2.2.
- [ ] Bổ sung OpenCV 5.1.0.
- [ ] Bổ sung ML Kit OCR bundled làm mặc định.
- [ ] Bổ sung ML Kit GenAI Prompt API làm module AI tùy chọn.
- [ ] Ưu tiên Accessibility Screenshot và Accessibility Overlay.
- [ ] MediaProjection làm phương án chụp dự phòng.
- [x] Termux Bridge + Platform ADB là phương án tích hợp đã được duyệt.
- [ ] Template Runner tự động, nhưng dừng tại các hộp thoại bảo mật và tình huống vượt phạm vi đã định nghĩa.

Kết luận: v0.2 nâng DrawUI từ ứng dụng phân tích giao diện thành một môi trường phân tích, ghi nhận và tự động hóa giao diện Android chạy cục bộ, có thị giác máy tính, OCR và AI trên thiết bị. Các module vẫn tách biệt để lỗi hoặc thay thư viện không kéo sập toàn hệ thống.

DRAWUI ARCHITECTURE AMENDMENT — V0.2.2

Căn cứ: Kiến trúc Android native v0.2 đã được duyệt; phương án Termux Bridge + Platform ADB được chốt làm cầu nối thao tác hệ thống có kiểm soát.

Thay đổi kiến trúc

1. Bổ sung core/termux-bridge.
2. Bổ sung core/platform-adb.
3. Mở rộng core/device-capabilities để kiểm tra Termux, RUN_COMMAND, ADB, Wireless Debugging, ghép đôi, kết nối và danh tính shell.
4. Termux cung cấp môi trường chạy các thao tác ADB.
5. DrawUI giao tiếp với Termux bằng RUN_COMMAND Intent và callback/PendingIntent.
6. Mọi thao tác được ánh xạ tới action ID cố định, có allowlist và tham số kiểu dữ liệu rõ ràng.
7. Không cho AI hoặc Template thực thi shell tùy ý.
8. Không giả định root; ADB Shell có UID shell.
9. Tác vụ cần ADB phải có trạng thái BLOCKED hoặc FAILED khi mất kết nối.

Phát hiện IP và kết nối

- Nguồn chính: ConnectivityManager, NetworkCallback và LinkProperties.
- Dự phòng: Termux:API termux-wifi-connectioninfo.
- Dự phòng cuối: ifconfig.
- Không dùng ip addr hoặc ip route trực tiếp trong Termux làm nguồn IP chính.
- IP được phát hiện động tại thời điểm chạy.
- Endpoint TCP/IP đã chốt: <IP_ĐỘNG>:5555.
- Không hardcode IP hiện tại.
- Không tự chuyển sang cổng động khác.
- Cổng ghép đôi Wireless Debugging do Android cấp là một cơ chế riêng, không đồng nhất với endpoint TCP 5555.
- Việc kích hoạt chế độ TCP/IP 5555 chỉ thực hiện sau khi có phiên ADB được ủy quyền và theo thao tác đã được duyệt.

Quy tắc bảo mật và quyền

- Người dùng chủ động bật Developer Options và Wireless Debugging.
- Người dùng chủ động thao tác ghép đôi qua giao diện Android.
- Không tự động bật Wireless Debugging hoặc tự phê duyệt ghép đôi.
- Không nối chuỗi dữ liệu đầu vào thành shell command.
- Không cho AI tạo lệnh shell tùy ý.
- Không ghi pairing code, private key hoặc thông tin xác thực vào log.
- ADB Shell là UID shell, không phải root.
- Lỗi bị Android từ chối phải được phân loại là giới hạn quyền hoặc giới hạn hệ thống.
- Khi IP, endpoint hoặc kết nối thay đổi, phải kiểm tra lại trạng thái trước khi chạy tác vụ phụ thuộc ADB.

Trạng thái xác minh

- Kiến trúc Android native v0.2: ĐƯỢC DUYỆT.
- Termux Bridge + Platform ADB: ĐƯỢC DUYỆT VỀ MẶT KIẾN TRÚC.
- Termux 0.118.3: ĐÃ KHẢO SÁT.
- ADB 37.0.0p1: ĐÃ KHẢO SÁT.
- Termux:API 0.60.0: ĐÃ KHẢO SÁT.
- IP động hiện tại và endpoint TCP 5555: ĐÃ XÁC MINH TẠI THỜI ĐIỂM KHẢO SÁT.
- Tự phát hiện IP trong ứng dụng qua ConnectivityManager: CHƯA TÍCH HỢP.
- RUN_COMMAND end-to-end từ DrawUI: CHƯA KIỂM CHỨNG.
- Khả năng phục hồi sau đổi IP hoặc khởi động lại: CHƯA KIỂM CHỨNG.
- Chưa tạo source, chưa cài thêm gói và chưa thay đổi cấu hình thiết bị trong đợt khảo sát.
