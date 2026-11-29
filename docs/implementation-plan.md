# Kế hoạch ngắn theo phase

Ngày 29/11/2026: sinh viên cho phép làm Phase 0–1 và tự chốt lựa chọn hợp lý; yêu cầu tập trung kiến thức mobile, geometry đa dạng, Conventional Commits có scope phase. Chỉ dẫn này thay cho gate dừng sau Phase 0 trong draft gốc. Vẫn duyệt preview trước Phase 2.

| Phase | Kết quả / gate | Trạng thái |
|---|---|---|
| 0 | Đọc đề/ref; xác minh build; chốt schema/state/visual; Git + README | Hoàn thành |
| 1 | 180 stores, geometry, validator, preview từ JSON; build assets | Đang thực hiện |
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

## Các mốc commit

`chore(p0)` scaffold/đề → `docs(p0)` quyết định triển khai → `feat(p1)` dataset/geometry/preview. Các phase sau commit theo chức năng thực tế (renderer, gesture, state, sheet, filter, polish/testing), không backdate hoặc tạo commit rỗng cho đủ số.
