# Phạm vi sản phẩm

Nguồn bắt buộc: [đề thi](De_thi_giua_ky_CNTN2024.md). Hướng sản phẩm: [brief](project-brief.md).

Floréa là directory trung tâm thương mại giả lập một tầng, 180 cửa hàng thuộc 8 nhóm theo brief. Mở app vào bản đồ ngay. UI tiếng Anh, native Java/XML. Không backend, đăng nhập, điều hướng đường đi hoặc nhiều tầng.

Luồng chính: pan/pinch → tap cửa hàng → xem Bottom Sheet → lưu yêu thích → locate/remove từ danh sách. Search theo tên/ID và một category kết hợp AND; Legend và Reset luôn truy cập được.

## Chính sách đã chốt ngày 29/11/2026

- Một selection, favorites là tập ID riêng, không ghi đè OPEN/CLOSED/UNAVAILABLE.
- Chạm lại gian đang chọn hoặc lối đi: bỏ chọn. Gian đóng/tạm ngưng vẫn xem và lưu được.
- Lọc loại gian đang chọn: bỏ selection, đóng details; favorites giữ nguyên. Gian bị dim không nhận tap.
- Locate favorite không khớp lọc: xóa toàn bộ điều kiện, thông báo ngắn rồi chọn/định vị.
- Mở Saved hoặc Search Results giữ selection; đóng hai mode này quay lại details nếu còn selection. Đóng details mới bỏ selection.
- Reset chỉ đưa góc nhìn về fit, giữ selection/favorites/filter.
- Xoay màn hình giữ state qua ViewModel; tính lại viewport theo diện tích thực còn nhìn được.

## Hoàn thành MVP khi

Đáp ứng toàn bộ đề: một Canvas, đủ gian và ít nhất 3 trạng thái, pan có biên, pinch đúng tâm, hit-test sau transform, Legend/filter/empty state/Reset, Bottom Sheet hai chiều và cuộn, chạy dọc/ngang, giữ lựa chọn khi xoay. Kiểm tra theo [checklist](testing-checklist.md).

Đồ họa botanical, font và icon tinh chỉnh ở Phase 4. Phase 1 chỉ cần dữ liệu thật trong repo, geometry đa dạng vừa đủ, preview đọc được. Không cần 180 logo hay mô tả dài.
