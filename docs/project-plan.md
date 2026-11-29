# Kế hoạch dự án

Tài liệu mô tả hướng đi đã chọn, cách chia công việc theo giai đoạn và quy trình làm việc với AI Agent. Yêu cầu gốc là đề thi giữa kỳ của học phần; kiến trúc chi tiết ở [technical-architecture.md](technical-architecture.md).

## 1. Mục tiêu và phạm vi

Xây dựng ứng dụng Android bản đồ trung tâm thương mại **Onni** (đề tài 3 của đề thi) với trọng tâm là kiến thức di động: vẽ Canvas, chuyển đổi tọa độ, gesture, hit-testing, quản lý trạng thái và giao diện dọc/ngang. Ứng dụng hoạt động độc lập với dữ liệu giả lập.

**Không làm:** backend, tài khoản, lập lộ trình, đa tầng và mọi tính năng ngoài đề. Chức năng bổ sung không thay thế yêu cầu bắt buộc.

**Ưu tiên theo thang điểm:** Canvas, bố cục và hiệu năng (25%); tương tác và tọa độ (25%); chức năng và trải nghiệm (20%); kiến trúc và trạng thái (15%); chất lượng mã (10%); hồ sơ nộp (5%).

## 2. Các quyết định chính

| Vấn đề | Quyết định | Lý do |
|---|---|---|
| Nền tảng | Android native, Java + XML | Đúng môn học, dễ kiểm soát Canvas và gesture |
| Vẽ bản đồ | Một `MallMapView` tự vẽ, không dùng View cho từng gian | Yêu cầu bắt buộc của đề, tối ưu hiệu năng |
| Dữ liệu | JSON trong `assets/`, sinh bằng script Python ngoài app | Tách dữ liệu khỏi lớp vẽ; tái tạo và kiểm tra được |
| Số lượng | 180 gian, 8 ngành hàng, 3 trạng thái vận hành | Nằm trong khoảng 150–250 theo tiêu chí chấm |
| Mặt bằng | Hình học dựa trên sơ đồ thực tế (Katy Mills), chỉ lấy footprint | Bố cục có hành lang, khu vực và gian lớn thuyết phục hơn tự vẽ |
| Trạng thái | `MapState` + `MapViewModel`, một snapshot cho mọi thành phần | Đồng bộ hai chiều và giữ state khi xoay |
| Nhận diện | Bảng màu kem, xanh rêu, vàng nhạt; tên Onni | Giao diện nhất quán, dễ nhận biết |

## 3. Các giai đoạn

| Giai đoạn | Nội dung | Kết quả |
|---|---|---|
| 0. Chuẩn bị | Đọc đề, chốt phạm vi, schema dữ liệu, kiến trúc, khởi tạo Git | Baseline build chạy được |
| 1. Dữ liệu và mặt bằng | Tạo 180 gian, sinh mặt bằng, script kiểm tra, ảnh xem trước | Bộ JSON hợp lệ; đã đổi bố cục vài lần theo nhận xét trước khi chốt |
| 2. Canvas và tương tác | Viewport, Pan, Pinch, hit-testing, Reset, unit test | Bản đồ tương tác đúng sau Pan/Zoom |
| 3. Giao diện và trạng thái | Tìm kiếm, lọc, yêu thích, Legend, Bottom Sheet, Locate, giữ state khi xoay | Đồng bộ Canvas ↔ Bottom Sheet |
| 4. Hoàn thiện giao diện | Phông chữ, icon, logo thương hiệu, nhãn theo mức zoom, bố cục ngang, viền chọn, hover | Giao diện đẹp, đọc được ở mọi mức zoom |
| 5. Kiểm tra và hồ sơ | Đối chiếu đề, bổ sung test, README, nhật ký AI | Đã bổ sung link video trong README; quyền truy cập và nội dung video cần được kiểm tra trước khi nộp |

Mỗi giai đoạn chỉ bắt đầu khi giai đoạn trước đã chạy và được xem lại. Giai đoạn 1 cần xem ảnh xem trước và chốt thì mới sang giai đoạn 2.
