# Nguồn và ảnh tham khảo

Đã kiểm tra ngày 29/11/2026. Tất cả vị trí/giờ mở cửa/trạng thái/mô tả trong Floréa là mock; thương hiệu thật không có nghĩa đang thuê gian tại Floréa.

| ID | Nguồn | Dùng cho |
|---|---|---|
| aeon-bt | https://aeonmall-binhtan.com.vn/ban-do-san | Tenant mix và phân khu; truy cập được |
| aeon-tp | https://aeonmall-tanphuceladon.com.vn/ban-do-san | Tenant/facilities; truy cập được |
| aeon-directory | https://aeonmall-tanphuceladon.com.vn/danh-muc-cua-hang | Tên/category, không sao chép trạng thái tenant thật; truy cập được |
| dolphin-local | `../ref/Screenshot 2026-11-29 123626.png` (tính từ project root) | Circulation/anchor; ảnh sinh viên cung cấp |
| dolphin-web | https://www.simon.com/mall/dolphin-mall/map | Trang map chính thức đã truy cập; sơ đồ tương tác phụ thuộc JavaScript |
| dolphin-pdf | https://mallmaverick.imgix.net/web/property_managers/1/properties/726/all/20251120040018/24735_oct27.p2.pdf | Directory PDF 11/25: đã tải qua CLI, render và xem trực tiếp để đối chiếu tuyến/anchor |
| vaughan-official | https://www.vaughanmills.com/directory/ | Website directory chính thức đã truy cập; phần map động không trích được bằng text fetch |
| vaughan-historical | https://visitorfun.com/storage/engage/Media/prf_4774/Docs/map.pdf | Bản directory Vaughan Mills lưu trên VisitorFun, đã render/xem: tham khảo loop/neighbourhood/court; không dùng làm dữ liệu tenant hiện tại |
| katy-student | `MIDTERM/ref/katy mills.pdf`, fallback `katymills1.png`–`katymills4.png` | Sinh viên chọn làm layout revision 4; PDF ghi 11/07. Đã render và trích vector trực tiếp, giữ footprint/vách/loop; thay tenant/style bằng Floréa. Không đóng gói PDF/ảnh/màu/font của mẫu vào app hoặc Git |

Phase 0: PDF Dolphin trong brief không tải qua web tool do dung lượng ~21.7MB. Revision 2: đã tải PDF directory khác ở link `dolphin-pdf` bằng CLI và xem ảnh render; cũng đã xem PDF Vaughan Mills ở nguồn lưu trữ nêu trên. Các file tải nằm tạm ngoài repo, không đóng gói vào app. Không tuyên bố bản Vaughan là sơ đồ hiện hành lấy từ website chính thức. Bố cục Floréa được dựng mới, không trace nguyên sơ đồ.

Diễn giải áp dụng: Dolphin gợi ý các tuyến chuyển hướng, cụm lệch trục và anchor ở các đầu tuyến; Vaughan gợi ý loop gắn court/neighbourhood; AEON gợi ý storefront liền nhau, chênh lệch diện tích và food/facilities. Những quyết định geometry cụ thể là thiết kế mới cho Floréa, không phải thuộc tính được đo từ các sơ đồ nguồn.

## Mapping ảnh local (thư mục MIDTERM/ref)

| Tên | Nội dung / mục đích |
|---|---|
| design1.jpg | Cành hoa nền sage, botanical accent |
| Screenshot 2026-11-29 103809.png | BOTANICA wordmark/ivory/olive |
| Screenshot 2026-11-29 120054.png | Floral line art |
| Screenshot 2026-11-29 120125.png | Chinoiserie chim/cành hoa |
| Screenshot 2026-11-29 122652.png | AEON ground-floor plan, storefront/anchors |
| Screenshot 2026-11-29 122727.png | AEON ground-floor plan, tenant/facilities |
| Screenshot 2026-11-29 123626.png | Dolphin loop/anchor arrangement |
| Screenshot 2026-11-29 130650.png | Mobile map + floating controls + bottom card |

Ảnh dùng để tham khảo tại máy, không đóng gói ảnh thương mại vào app/repo. Không cản build nếu thiếu thư mục ref khi clone.
`referenceIds` trong store chỉ ghi nguồn đã quan sát tên tương ứng; tên thật khác là curated example, không tuyên bố đã xác minh tenant. `nameOrigin=FICTIONAL` đánh dấu tên hư cấu. Giữ category Floréa nhất quán dù directory nguồn có thể phân nhóm khác.

## Draft UI sinh viên bổ sung cho Phase 3

Các ảnh đính kèm ngày 29/11/2026 nằm tại máy sinh viên trong `OneDrive/Pictures/Screenshots 1`; không phải ảnh app đã triển khai.

| Screenshot | Ý nghĩa tham khảo |
|---|---|
| `Screenshot 2026-11-29 145356.png` | Header, search, category chips, Legend, Reset và thẻ thông tin ở đáy |
| `Screenshot 2026-11-29 145405.png` | Legend đầy đủ; lọc làm mờ đối tượng khác; Reset chỉ đổi góc nhìn |
| `Screenshot 2026-11-29 145432.png` | Bottom Sheet thu gọn/mở rộng, giữ phần bản đồ tương tác |
| `Screenshot 2026-11-29 145439.png` | Canvas ↔ sheet/saved: chọn, bỏ chọn, favorite, locate/remove và giữ state khi xoay |

Dùng chúng để làm rõ hành vi và vị trí UI. Grid minh họa, bốn màu category và mã MUJI A-025 trong ảnh không thay thế mặt bằng revision 4 Katy Mills đã duyệt, tám category và mã MUJI E-001 trong dataset. Phase 3 đã triển khai sheet/search/filter/favorites/Legend theo hướng này; ảnh draft không phải ảnh kết quả app.
