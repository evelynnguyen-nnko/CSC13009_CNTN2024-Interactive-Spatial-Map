# Kế hoạch triển khai mobile

Đề gốc: [De_thi_giua_ky_CNTN2024.md](De_thi_giua_ky_CNTN2024.md). Sinh viên cho phép Phase 0–1 và tự chốt lựa chọn hợp lý, yêu cầu ưu tiên kiến thức mobile, UI đẹp/hợp lý, không phức tạp hóa quy trình.

| Phase | Kết quả / gate | Trạng thái |
|---|---|---|
| 0 | Đọc đề/ref, baseline build, scope/schema/state, Git/README | Hoàn thành |
| 1 | 180 stores, floor plan, validator, preview từ cùng JSON | Revision 3 hoàn thành; chờ sinh viên duyệt |
| 2 | Một Canvas; fit/pan/pinch/tap/Reset; test coordinate/hit-test | Chưa làm; chờ duyệt mặt bằng |
| 3 | Shared state, sheet, favorites, search/filter/Legend, rotation | Chưa làm |
| 4 | Botanical styling, nhãn/icon, landscape; regression | Chưa làm |
| 5 | Audit đề, build/test, README/AI log; sinh viên làm video | Chưa làm |

## Những lựa chọn đang áp dụng

- Java/XML/Custom View; giữ cấu hình scaffold Android Studio. Một ViewModel làm nguồn state, không backend/pathfinding.
- 180 tenant giữ nguyên ID/tên/category/state. `tools/tenant_catalog.json` là input semantic; `tools/floor_plan.py` chỉ định geometry theo khối và mặt tiền.
- Revision 1 bị phản hồi quá đều và vát góc vô nghĩa; revision 2 dùng chia polygon vẫn quá méo. **Revision 3 bỏ Voronoi/seed/quota**, dùng 178 rectangle và 2 anchor chữ L có sảnh vào, tối đa 6 đỉnh.
- Main loop vuông góc có hai bậc đổi hướng; gallery có độ sâu khác nhau. Garden nhỏ, Dining Terrace có quầy, nhà hàng và bàn chung. Xem [ghi chú duyệt](floor-plan-review-notes.md).
- Không thêm logo/font/artwork thương mại vào app trong phase này. Preview là artifact duyệt dữ liệu, không thay thế Canvas.

## Bằng chứng thực tế 29/11/2026

- Baseline `:app:assembleDebug --offline --console=plain` đã PASS. Dùng JBR Android Studio và cache Gradle thật; không cần sửa phiên bản Gradle/SDK. Lần đầu sandbox không truy cập được cache không phải lỗi biên dịch.
- Python validator revision 3 PASS; 10 tests PASS, gồm giữ nguyên catalog, phát hiện gap/overlap/frontage sai và kiểm tra regular shops chữ nhật/outline vuông góc.
- Đúng 180 stores/8 category counts, 3 base states; không overlap/outside/unallocated gap. 19.809/19.809 ô public nối entrance, mọi storefront có đoạn nối public tới grid; grid không phải chứng nhận kiến trúc.
- Agent đã xem preview PNG và PDF/web references. Các giới hạn/nguồn được ghi đúng; sinh viên chưa duyệt revision 3. Chưa chạy UI/device hoặc test gesture/rotation.
- Revision 3: regenerate 7 artifacts byte-identical; SVG hợp lệ đủ 180 IDs; `:app:assembleDebug --offline --console=plain` BUILD SUCCESSFUL với assets cuối.
- Git theo Conventional Commits có scope phase. Git ownership đã xử lý bằng safe.directory cho đúng repo dưới tài khoản Admin; không mở ngoại lệ mọi thư mục.

## Việc tiếp theo sau khi duyệt

Phase 2 triển khai renderer từ JSON và cache Paint/Path/RectF, transform/inverse, bounded pan, focal pinch, tap chính shape và animated Reset. Kiểm tra pure coordinate math bằng unit test và gesture/rotation trên emulator/device khi có thể. Không thêm polish nặng trước khi các yêu cầu kỹ thuật chạy được.
