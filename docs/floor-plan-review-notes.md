# Mặt bằng revision 4 — cập nhật Phase 1 theo Katy Mills

[PNG tổng quan](../artifacts/previews/floor-plan-preview.png) · [SVG phóng to](../artifacts/previews/floor-plan-preview.svg) · [HTML/directory đủ 180 cửa hàng](../artifacts/previews/floor-plan-review.html).

Preview là file local được generate và Git bỏ qua. Chạy `python tools/generate_mall.py` để tạo lại sau khi clone. Bản cũ nằm ở `artifacts/archive/revision-3/`.

## Phạm vi đã đổi

Theo yêu cầu mới của sinh viên, thay mặt bằng tự dựng bằng bố cục của `MIDTERM/ref/katy mills.pdf` (directory ghi 11/07, không coi là map hiện hành). Đọc trực tiếp vector: đường bao, các cụm retail, vách ngăn, vòng hành lang và các cánh anchor. App vẫn vẽ từng shape trên một Canvas; không dùng ảnh PDF/preview thay bản đồ.

Giữ 180 ID/tên/category/trạng thái từ catalog, tám ngành hàng, 144 OPEN/24 CLOSED/12 UNAVAILABLE. Font, cỡ chữ, category palette và resources UI Floréa giữ nguyên. Không đưa màu, font, logo hoặc artwork của mẫu vào app.

## Phân diện tích

| Vị trí theo mẫu | Tenant Floréa |
|---|---|
| AMC/cánh chéo tây bắc | CGV — B-013 |
| Bass Pro/cánh lớn đông bắc | MUJI — E-001 |
| Future Major phía đông | UNIQLO — A-001 |
| Burlington/cánh nam đông | H&M — A-026 |
| Steve & Barry's/tây nam | KOHNAN — E-024 |

Các diện tích lớn tiếp theo ưu tiên Timezone, tiNiWorld, Decathlon, Nitori, Index Living Mall, JYSK, MINISO, BAYA, MyKingdom, LEGO, Watsons, Guardian và các nhà hàng lớn. Đây là phân bổ mock theo nhu cầu diện tích loại hình cửa hàng; không phải số liệu diện tích thuê thật của thương hiệu.

Để có đúng 180 retail units: ghép ba cặp gian cạnh nhau tại các frontage cũ, dùng một quầy không tên làm information service. Nét stroke kép và lớp fill chồng của PDF được chuẩn hóa, không để các dải nét trở thành gian/corridor giả. Phần lớn ranh ô gốc được giữ. Garden Court nhỏ trong court phía tây; Dining Terrace dùng Food Court gốc và hai cụm bàn chung.

## Dữ liệu và kiểm tra

- 5 anchors + 175 shops/counter bays; 40 rectangle + 140 polygon, tối đa 31 đỉnh ở anchor. Canvas dùng đúng polygon cho cả clip/vẽ và hit-test.
- Validator PASS: không overlap/outside hoặc diện tích chưa phân bổ; cửa nằm trên biên, 180/180 accessPoint cùng mạng public nối entrance. Exact topology có một thành phần. Grid 4 hướng chỉ là diagnostic vì có tuyến chéo/hẹp; không phải chứng nhận kiến trúc/clearance.
- 10 Python tests PASS, gồm bảo toàn catalog/palette và đối chiếu footprint với template đã trích. Build + 14 Java unit tests + 6 Android tests PASS. Android kiểm tra label point của đủ 180 gian hit đúng, courtyard lõm, pan/pinch vào-ra, selection/Reset và rotation. [Log](testing/katy-layout-android.txt).
- Agent đã xem preview PNG và snapshot Canvas. Snapshot local: [dọc](../artifacts/previews/canvas-portrait.png), [ngang](../artifacts/previews/canvas-landscape.png), [zoom](../artifacts/previews/canvas-zoom.png). Chưa đo FPS/điện thoại thật.

`tools/katy_geometry.json` là geometry nhẹ đã trích, có SHA-256 nguồn và source parcel IDs. `tools/import_katy.py` là công cụ import một lần, cần PyMuPDF; build/regenerate thường ngày không cần PDF. `tools/floor_plan.py` gắn geometry vào world; `tools/tenant_catalog.json` giữ semantic tenant. [Báo cáo chi tiết](data-validation.md).

## Điểm dừng và Git

Sinh viên đã chốt revision 4 với phân khu địa lý hiện tại, yêu cầu commit Phase 1 và bắt đầu Phase 3. `ref/`/`artifacts/` cùng ảnh/PDF/nháp/preview được bỏ qua, không stage. Preview cũ đã tracked được chuyển khỏi cây nguồn và ghi nhận xóa ở checkpoint này; không viết lại lịch sử Git. Phase 3 giữ nguyên mặt bằng đã duyệt.
