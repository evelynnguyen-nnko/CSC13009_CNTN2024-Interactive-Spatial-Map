# Kiểm tra theo đề

Nguồn: [đề thi](De_thi_giua_ky_CNTN2024.md), chi tiết case trong §11 [brief](project-brief.md). Build thành công không đồng nghĩa UI đã được kiểm tra.

| Nhóm / điểm | Kiểm tra | Bằng chứng hiện tại |
|---|---|---|
| Canvas/layout/performance 25% | 180 stores, zone/lối đi/legend, 3 states; một Canvas; cache đồ họa | Phase 1: validator/preview; renderer chưa làm |
| Interaction 25% | Fit/pan clamp; pinch đúng focal; world-screen round-trip; hit-test rect/polygon sau pan/zoom, gần biên; không tap sau drag/pinch | Chờ Phase 2: unit test math + emulator/device gestures |
| UX 20% | Legend, active filter/count/clear/empty, animated Reset giữ state, sheet mở/thu/cuộn, locate/remove đồng bộ | Chờ Phase 3 |
| State/architecture 15% | Data/state/render riêng; rotation giữ selected/favorites/filter/sheet; dọc/ngang/keyboard còn map | Chờ Phase 3, test Activity recreation và thao tác thực |
| Stability/code 10% | Lặp pan/pinch/tap/filter; unavailable; xóa favorite đang chọn; rỗng; không crash/stale item | Chờ MVP |
| Submission 5% | Git milestones, README/AI log, repo/video 1–5 phút truy cập được | Git đang ghi nhận; video sinh viên phụ trách, chưa có |

## Lệnh

```powershell
.\gradlew.bat :app:assembleDebug --offline --console=plain
python tools/generate_mall.py
python tools/validate_mall.py
```

Validator phải fail nếu dữ liệu sai. Báo cáo connectivity chỉ là flood-fill grid (10 world units), không thay test gesture hay đánh giá bố cục trực quan.
Phase 2 thêm test Java cho phép biến đổi/hit-test/clamp; Phase 3 kiểm tra rotation, synchronization. Không tính các ExampleUnitTest của scaffold là test chức năng Floréa.
