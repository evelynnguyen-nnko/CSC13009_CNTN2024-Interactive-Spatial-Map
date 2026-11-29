# Phase 5 — Audit đối chiếu đề thi

Ngày kiểm tra: 29/11/2026. Đối chiếu từng mục của [đề](De_thi_giua_ky_CNTN2024.md) §2, §3, §5, §8 với mã nguồn và bằng chứng thực chạy. Không thêm tính năng mới trong Phase 5; chỉ bổ sung hai test ổn định và hoàn thiện hồ sơ.

## Danh mục §8

| Mục | Kết quả | Bằng chứng |
|---|---|---|
| 50–250 đối tượng trên một Canvas | Đạt: 180 | `MallMapView`/`MapRenderer` vẽ toàn bộ; không có View riêng cho gian hàng; `localAssetsLoadAll180...` |
| ≥3 trạng thái trực quan | Đạt | OPEN (chấm đặc), CLOSED (vòng gạch ngang), UNAVAILABLE (gạch chéo), cộng selected/favorite/faded; Legend giải thích; test chọn/bỏ chọn CLOSED/UNAVAILABLE |
| Pan và Pinch-to-Zoom | Đạt (MotionEvents giả lập) | `Viewport` clamp; pinch giữ focal (sai số 0,01 px); `pinchAndPan...`, `inwardPinch...`, `pointerTransition...` |
| Hit-testing đúng sau Pan/Zoom | Đạt | `HitTester` 6 unit test; `pinchAndPanThenTap...` chọn đúng gian sau pan + zoom |
| Legend và filter/search | Đạt | `keyboardSearchResultsLocateAndLegend...`, `searchFilterEmptyAndClear...` |
| Reset View | Đạt | Animate 300 ms, giữ filter/favorites/selection; `deselectionRestores...`, `locatingSavedOutsideFilter...` |
| Bottom Sheet đồng bộ hai chiều | Đạt | `favoriteSavedLocateAndRemove...` (Canvas↔Sheet cả hai hướng) |
| Giữ state khi xoay | Đạt | `recreationAndRealLandscape...`, `recreationAndLandscapeRetain...` |
| Dọc/ngang | Đạt | XML `layout`/`layout-land`; map không bị panel che (`mapBoundsReady`) |
| Ổn định luồng chính | Đạt trong phạm vi test | 15 Android test, chu trình lặp 4 vòng pan/pinch/tap/filter/reset, không crash sau cold boot |
| ≥5–7 commit có ý nghĩa | Đạt | 9 commit trước Phase 5, thêm 1 commit Phase 5 |
| Video 1–5 phút | **Chưa có** | Sinh viên quay và điền link ở README |
| README + Nhật ký AI | **Chưa đầy đủ** | README đủ các mục §5.4; nhật ký AI còn thiếu phần ở cuộc trò chuyện khác của sinh viên |
| Link repo/video truy cập được | Repo đạt; video chưa có | Repo đã push `origin/main` |

## Yêu cầu kỹ thuật §3

- **Một Canvas, dữ liệu tách lớp vẽ:** `model`/`data` → `state` → `map`. Danh sách gian nằm ở `MallData`, `MapRenderer` chỉ đọc.
- **Chuyển đổi tọa độ:** `screen = world * scale + translation`, nghịch đảo ở `Viewport`; có 10 unit test, gồm round-trip.
- **Hiệu năng:** Paint, Path, RectF, FontMetrics, bitmap logo, icon facility và độ rộng chữ được tạo trước `onDraw`; JSON và PNG đọc trên executor của ViewModel. Rà soát `MapRenderer.draw`: không có `new Paint/Path/Matrix`, không decode, không mở asset. Chỉ `invalidate()` khi viewport, hover, selection hoặc state đổi. **Chưa đo FPS** và chưa thử máy thật nên không tuyên bố số liệu.

## Việc đã sửa/thêm trong Phase 5

- Thêm 2 test Android: chọn/bỏ chọn gian CLOSED và UNAVAILABLE không đổi trạng thái; lặp 4 vòng pan, pinch, tap, filter, clear, Reset giữ state nhất quán.
- Sửa tài liệu cũ nói polygon dùng `clipPath` (đã đổi sang `clipRect` ở Phase 4 vì crash libhwui).
- Nhìn lại snapshot sau sửa ID bị cắt: ID không còn bị cắt, logo MUJI/UNIQLO/H&M/anchor đúng, KOHNAN dùng tên fallback đọc được.

## Kiểm tra cuối

- Build sạch + 28 unit test JVM PASS; lint 0 errors/6 warnings (RecyclerView mới hơn, NotifyDataSetChanged, Overdraw 3, ClickableViewAccessibility); đếm từ lint-results-debug.txt của lượt build cuối.
- `MapInteractionTest`: **15/15 PASS** trên Medium Phone API 35, cold boot; log [phase-5-android.txt](testing/phase-5-android.txt). Buffer crash trống.
- `validate_mall.py`, `validate_brand_assets.py` và 10 Python test PASS (chạy ở Phase 4, không đổi dữ liệu sau đó).

## Giới hạn còn lại

- Chưa đo FPS, chưa kiểm tra máy thật/API 24; pinch/hover kiểm bằng MotionEvent giả lập, không phải thao tác tay.
- State chỉ sống qua xoay màn hình, không qua process death.
- 76 gian dùng tên thay logo; logo chỉ để minh họa.
- Video demo và phần nhật ký AI từ cuộc trò chuyện khác do sinh viên hoàn thiện.
