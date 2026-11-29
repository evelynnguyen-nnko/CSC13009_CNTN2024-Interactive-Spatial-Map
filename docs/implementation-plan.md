# Kế hoạch ngắn theo phase

Ngày 29/11/2026: sinh viên cho phép làm Phase 0–1 và tự chốt lựa chọn hợp lý; yêu cầu tập trung kiến thức mobile, geometry đa dạng, Conventional Commits có scope phase. Chỉ dẫn này thay cho gate dừng sau Phase 0 trong draft gốc. Vẫn duyệt preview trước Phase 2.

| Phase | Kết quả / gate | Trạng thái |
|---|---|---|
| 0 | Đọc đề/ref; xác minh build; chốt schema/state/visual; Git + README | Hoàn thành |
| 1 | 180 stores, geometry, validator, preview từ JSON; build assets | Hoàn thành; chờ sinh viên duyệt preview |
| 2 | Một Canvas, fit/pan/pinch/tap/Reset; test tọa độ và gesture | Chưa làm; chờ duyệt preview |
| 3 | Shared state, Bottom Sheet, favorite, search/filter/Legend, rotation | Chưa làm |
| 4 | Tinh chỉnh botanical, nhãn/icon, landscape; regression | Chưa làm |
| 5 | Audit đề, README/evidence, build/test; sinh viên cung cấp video | Chưa làm |

## Thu gọn Phase 1

Giữ đủ 180 gian và category counts. Dùng row/band biến thiên kích thước để tạo geometry có thể kiểm chứng; 5 anchors, boutique vát góc và kiosk bát giác. Garden giữa, corridor vòng và nhánh nối. Tenant có thương hiệu thật + cửa hàng hư cấu hợp lý; description một câu theo ngành. Không lấy 180 logo, không mô phỏng kiến trúc công trình thật, không làm Figma.

## Môi trường / bằng chứng Phase 0

- Android scaffold Java/XML, minSdk 24, compile/target 37; AGP 9.4.1, Gradle 9.6.0. Giữ cấu hình đã tạo.
- JBR của Android Studio; Gradle daemon toolchain 25 theo file đã có. SDK và Gradle cache có sẵn trên máy.
- `:app:assembleDebug --offline --console=plain`: BUILD SUCCESSFUL (29/11/2026), sau khi chạy với quyền truy cập cache thật và GRADLE_USER_HOME đúng. Lần trước wrapper bị sandbox chặn tải, không phải lỗi biên dịch app.
- Remote được kiểm tra bằng `git ls-remote`, không có ref được trả về; đã khởi tạo main và commit scaffold. Không đổi global Git identity.
- 8 ảnh trong `../ref` đã xem. AEON floor maps/directory truy cập được; Dolphin PDF quá lớn cho web tool, dùng ảnh local.
- Chưa chạy emulator hoặc test gesture. App vẫn là scaffold trong Phase 0–1.

## Kết quả Phase 1

- 4 JSON assets trong `app/src/main/assets/data/`: đúng 180 cửa hàng, category counts đúng brief, 6 zones, 5 anchors, 11 kiosks, 3 base states; ID và geometry ổn định.
- Geometry: 107 rectangles, 46 chamfers, 16 trapezoids, 11 octagons. Mall có hành lang vòng, nhánh qua vườn, food stalls, seating/fountain và facilities. Shape convex đơn giản đủ để học Canvas Path + hit-test polygon.
- `python tools/validate_mall.py`: PASS về count/IDs/metadata/shape/bounds/overlap/frontage; 10.380/10.380 ô corridor (10 world units) nối được với entrance sau khi trừ kiosk.
- `python -m unittest discover -s tools -p 'test_*.py' -v`: 7 tests PASS; các fixture sai được validator từ chối. Đây là test checker dữ liệu, không phải test app mobile.
- Generate lại cho 4 JSON + SVG/PNG/HTML: byte-identical. `:app:assembleDebug --offline --console=plain`: BUILD SUCCESSFUL sau khi thêm assets.
- Preview từ chính JSON: [SVG](floor-plan-preview.svg), [PNG](floor-plan-preview.png), [HTML directory](floor-plan-review.html). Agent đã xem PNG; sửa glyph Closed trong Legend. Chờ sinh viên duyệt hình học/bố cục; chưa có kết quả review của sinh viên.
- Không mở rộng sang Phase 2: app vẫn scaffold. Chưa test touch/animation/rotation; chưa chứng nhận clearance kiến trúc. Chi tiết [validation](data-validation.md).

## Các mốc commit

`chore(p0)` scaffold/đề → `docs(p0)` quyết định triển khai → `feat(p1)` dataset/geometry/preview. Các phase sau commit theo chức năng thực tế (renderer, gesture, state, sheet, filter, polish/testing), không backdate hoặc tạo commit rỗng cho đủ số.
