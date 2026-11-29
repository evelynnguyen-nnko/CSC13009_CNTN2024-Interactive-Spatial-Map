# Kiểm tra theo đề

Nguồn: [đề thi](De_thi_giua_ky_CNTN2024.md), chi tiết case trong §11 [brief](project-brief.md). Build thành công không đồng nghĩa UI đã được kiểm tra.

| Nhóm / điểm | Kiểm tra | Bằng chứng hiện tại |
|---|---|---|
| Canvas/layout/performance 25% | 180 stores, zone/lối đi/legend, 3 states; một Canvas; cache đồ họa | Một MapView/renderer cache, 3 base states + selection/favorite/faded và Legend; chưa đo FPS |
| Interaction 25% | Fit/pan clamp; pinch đúng focal; world-screen round-trip; hit-test rect/polygon sau pan/zoom, gần biên; không tap sau drag/pinch | Viewport 10 + HitTester 6 unit tests PASS; Android regression giữ 6 case Canvas cũ |
| UX 20% | Legend, active filter/count/clear/empty, animated Reset giữ state, sheet mở/thu/cuộn, locate/remove đồng bộ | Đã triển khai; 5 case UI Android bổ sung PASS, gồm IME search→Locate→Legend |
| State/architecture 15% | Data/state/render riêng; rotation giữ selected/favorites/filter/sheet; dọc/ngang/keyboard còn map | MapState 8 unit tests PASS; Android recreate/landscape giữ scene/filter/favorites/selection/sheet, map không bị sheet che |
| Stability/code 10% | Lặp pan/pinch/tap/filter; unavailable; xóa favorite đang chọn; rỗng; không crash/stale item | 28 unit + 13 Android tests PASS (Phase 4); build PASS, lint 0 errors/7 warnings; còn audit cuối Phase 5 |
| Submission 5% | Git milestones, README/AI log, repo/video 1–5 phút truy cập được | Git đang ghi nhận; video sinh viên phụ trách, chưa có |

## Lệnh

```powershell
python -m pip install -r tools/requirements.txt
.\gradlew.bat :app:assembleDebug --offline --console=plain
python tools/generate_mall.py
python tools/validate_mall.py
python -m unittest discover -s tools -p 'test_*.py' -v
```

Validator phải fail nếu dữ liệu sai. Revision 4 dùng exact polygon topology cho connectivity; grid 10 world units là diagnostic vì có hành lang chéo/hẹp. Không thay test gesture hay đánh giá bố cục trực quan.
Phase 2 có test Java cho phép biến đổi/hit-test/clamp và test Android; Phase 3 mở rộng kiểm tra rotation/synchronization khi có favorites/filter/sheet. Không tính các ExampleUnitTest của scaffold là test chức năng Floréa.

## Kết quả đã chạy 29/11/2026

- **Phase 5 (cuối):** build sạch + 28 Java unit tests + 15 Android tests PASS (thêm CLOSED/UNAVAILABLE select và chu trình lặp pan/pinch/tap/filter/reset); validators PASS. [Audit đối chiếu đề](final-audit.md), [log](testing/phase-5-android.txt). Video và một phần nhật ký AI do sinh viên hoàn thiện.

- **Phase 3 hiện tại:** build + 24 Java unit tests + 11 Android tests PASS; lint 0 errors/7 warnings. Search/filter/empty/clear, native Legend, saved Locate/Remove, sheet và rotate/IME đã kiểm tra. [Biên bản và giới hạn](phase-3-verification.md), [log](testing/phase-3-android.txt). Dừng review trước Phase 4; chưa có video/điện thoại thật/FPS.
- **Checkpoint revision 4 Katy Mills:** validator + 10 Python tests + build + 14 Java unit tests + 6 Android tests PASS. Giữ catalog/palette; 180/180 label points hit đúng, các cửa cùng mạng public. [Review](floor-plan-review-notes.md), [log Android](testing/katy-layout-android.txt). Phase 3 không sửa geometry/assets.
- Preview/ảnh và các bản nháp nằm trong `artifacts/` được Git bỏ qua. Phần dưới ghi lại các mốc trước khi đổi layout.

- Phase 0 baseline build: PASS; Phase 1 build APK kèm JSON assets: PASS.
- Dataset validator: PASS; [báo cáo](data-validation.md) ghi chi tiết, checksum và giới hạn grid.
- Bản đầu: 7 tests validator PASS. Revision 2: 9 tests PASS nhưng sinh viên không duyệt chất lượng bố cục. Revision 3: 10 tests PASS, kiểm tra thêm SHOP chữ nhật, outline vuông góc, tối đa 6 đỉnh; giữ catalog và phát hiện góc trống.
- Re-generate 4 JSON + SVG/PNG/HTML: byte-identical.
- SVG parse XML hợp lệ, đủ 180 store IDs; 4 JSON đóng gói trong APK trùng byte với assets đã kiểm tra.
- Agent xem preview PNG tổng quan và sửa ký hiệu Legend. Sinh viên đã duyệt map revision 3 và cho phép Phase 2.
- Revision 3: validator exact polygon PASS, gap chưa phân bổ bằng 0; 19.809/19.809 ô lối đi nối được và mọi frontage có đoạn nối public tới grid. Có 178 rectangle và 2 anchor chữ L. Đây là kiểm tra offline, không phải test gesture.
- Phase 2: build app/test APK + 14 JVM tests + 5 Android tests PASS, lint 0 errors/5 warnings. Xem [biên bản Phase 2](phase-2-verification.md) và log Android cuối; không suy ra đầy đủ chức năng đề thi đã hoàn thành.
