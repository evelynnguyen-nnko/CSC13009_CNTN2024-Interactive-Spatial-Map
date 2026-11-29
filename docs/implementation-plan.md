# Kế hoạch triển khai mobile

Đề gốc: [De_thi_giua_ky_CNTN2024.md](De_thi_giua_ky_CNTN2024.md). Sinh viên cho phép Phase 0–1 và tự chốt lựa chọn hợp lý, yêu cầu ưu tiên kiến thức mobile, UI đẹp/hợp lý, không phức tạp hóa quy trình.

| Phase | Kết quả / gate | Trạng thái |
|---|---|---|
| 0 | Đọc đề/ref, baseline build, scope/schema/state, Git/README | Hoàn thành |
| 1 | 180 stores, floor plan, validator, preview từ cùng JSON | Hoàn thành; sinh viên chốt revision 4 và phân khu địa lý, yêu cầu commit |
| 2 | Một Canvas; fit/pan/pinch/tap/Reset; test coordinate/hit-test | Hoàn thành; đã kiểm tra lại với revision 4 |
| 3 | Shared state, sheet, favorites, search/filter/Legend, rotation | Hoàn thành; build + 24 unit tests + 11 Android tests PASS, dừng review |
| 4 | Typography, Lucide icon, logo local, nhãn theo zoom, landscape, selection/hover; regression | Hoàn thành; build + 28 unit + 13 Android tests PASS, dừng review |
| 5 | Audit đề, build/test, README/AI log; sinh viên làm video | Hoàn thành phần agent; 15 Android + 28 unit PASS, xem [final audit](final-audit.md). Còn video và nhật ký AI từ cuộc trò chuyện khác |

Sau Phase 3, sinh viên yêu cầu gom tenant thành cụm chức năng trên đúng 180 ranh gian cũ. Đã sửa cách gán trong `tools/retail_clusters.py`, giữ geometry và A–F; điều chỉnh này được commit cùng Phase 4. Xem [Phase 4 verification](phase-4-verification.md).

## Những lựa chọn đang áp dụng

- Java/XML/Custom View; giữ cấu hình scaffold Android Studio. Một ViewModel làm nguồn state, không backend/pathfinding.
- 180 tenant giữ nguyên ID/tên/category/state. `tools/tenant_catalog.json` là input semantic; `tools/floor_plan.py` chỉ định geometry theo khối và mặt tiền.
- Revision 1–3 là các mặt bằng tự dựng trước đây. Sinh viên đổi sang mẫu `MIDTERM/ref/katy mills.pdf`: revision 4 lấy ranh vector/vách ngăn của mẫu, giữ 180 tenant và palette/font/cỡ chữ/UI Floréa. Xem [ghi chú duyệt](floor-plan-review-notes.md).
- Runtime vẫn là JSON → Canvas, không dùng ảnh/PDF làm nền thay thế bản đồ. Nguồn geometry nhẹ ở `tools/katy_geometry.json`; PDF/ref và mọi preview/nháp không stage vào Git.
- Không thêm logo/font/artwork thương mại vào app trong phase này. Preview là artifact duyệt dữ liệu, không thay thế Canvas.

## Bằng chứng thực tế 29/11/2026

- Baseline `:app:assembleDebug --offline --console=plain` đã PASS. Dùng JBR Android Studio và cache Gradle thật; không cần sửa phiên bản Gradle/SDK. Lần đầu sandbox không truy cập được cache không phải lỗi biên dịch.
- Python validator revision 3 PASS; 10 tests PASS, gồm giữ nguyên catalog, phát hiện gap/overlap/frontage sai và kiểm tra regular shops chữ nhật/outline vuông góc.
- Đúng 180 stores/8 category counts, 3 base states; không overlap/outside/unallocated gap. 19.809/19.809 ô public nối entrance, mọi storefront có đoạn nối public tới grid; grid không phải chứng nhận kiến trúc.
- Agent đã xem preview PNG và PDF/web references. Sinh viên đã duyệt revision 3 và cho phép Phase 2; giữ nguyên các JSON geometry đã duyệt.
- Revision 3: regenerate 7 artifacts byte-identical; SVG hợp lệ đủ 180 IDs; `:app:assembleDebug --offline --console=plain` BUILD SUCCESSFUL với assets cuối.
- Git theo Conventional Commits có scope phase. Git ownership đã xử lý bằng safe.directory cho đúng repo dưới tài khoản Admin; không mở ngoại lệ mọi thư mục.

## Phase 3 và điểm dừng

Sinh viên đã chốt Phase 1 Katy Mills với các khu địa lý hiện tại, yêu cầu commit checkpoint và bắt đầu Phase 3. Không sắp tenant lại theo phân khu chức năng. Phase 3 gồm shared state, search/category filter, saved stores, expandable sheet, Legend và Locate, giữ nguyên geometry và style direction. Chỉ commit khi hoàn thành phase; không auto commit từng sửa/test/preview. Preview ở `artifacts/previews/`, bản cũ ở `artifacts/archive/`, đều được ignore.

Đã thêm MallRepository/models, MapViewModel, Viewport/HitTester, một MallMapView và renderer cache Paint/Path/RectF/FontMetrics. Fit/pan clamp, focal pinch, tap chính shape, ba base states và selection overlay, Reset 300ms giữ selection. ViewModel giữ scene/selection/viewport khi recreate/xoay; summary native giúp kiểm tra state.

Phase 2: build PASS, sau review pinch-out có 14 unit tests và 6 Android tests PASS; lint 0 errors/5 warnings. Bằng chứng và giới hạn tại [Phase 2 verification](phase-2-verification.md).

Phase 3 đã thêm MapState/snapshot dùng chung, native search/category/Legend, favorite/saved/Locate và BottomSheetBehavior/RecyclerView. Filter/Reset/rotation/IME giữ state nhất quán; MapView chỉ chiếm vùng phía trên sheet. Build PASS, 24 unit tests và 11 Android tests PASS, lint 0 errors/7 warnings. Xem [Phase 3 verification](phase-3-verification.md). Checkpoint Phase 1 revision 4 là `ff675ce`; Phase 3 gom một commit khi hoàn thành. Dừng để review, chưa làm Phase 4/5.
