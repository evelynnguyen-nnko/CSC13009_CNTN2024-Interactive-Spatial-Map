# Nguồn và ảnh tham khảo

Đã kiểm tra ngày 29/11/2026. Tất cả vị trí/giờ mở cửa/trạng thái/mô tả trong Onni là mock; thương hiệu thật không có nghĩa đang thuê gian tại Onni.

| ID | Nguồn | Dùng cho |
|---|---|---|
| aeon-bt | https://aeonmall-binhtan.com.vn/ban-do-san | Tenant mix và phân khu; truy cập được |
| aeon-tp | https://aeonmall-tanphuceladon.com.vn/ban-do-san | Tenant/facilities; truy cập được |
| aeon-directory | https://aeonmall-tanphuceladon.com.vn/danh-muc-cua-hang | Tên/category, không sao chép trạng thái tenant thật; truy cập được |
| dolphin-web | https://www.simon.com/mall/dolphin-mall/map | Trang map chính thức đã truy cập; sơ đồ tương tác phụ thuộc JavaScript |
| dolphin-pdf | https://mallmaverick.imgix.net/web/property_managers/1/properties/726/all/20251120040018/24735_oct27.p2.pdf | Directory PDF 11/25: đã tải qua CLI, render và xem trực tiếp để đối chiếu tuyến/anchor |
| vaughan-official | https://www.vaughanmills.com/directory/ | Website directory chính thức đã truy cập; phần map động không trích được bằng text fetch |
| vaughan-historical | https://visitorfun.com/storage/engage/Media/prf_4774/Docs/map.pdf | Bản directory Vaughan Mills lưu trên VisitorFun, đã render/xem: tham khảo loop/neighbourhood/court; không dùng làm dữ liệu tenant hiện tại |
| katy-simon | https://www.simon.com/assets/mall/1253/MALL_FLOORPLAN_DOC/Katy%20Mills.pdf | Sơ đồ tầng chính thức của Katy Mills (Simon): nguồn tham khảo cho vị trí anchor, vòng hành lang và cách đặt tiện ích |
| katy-student | `ref/katy mills.pdf` (máy cục bộ, không nằm trong repo) | Mẫu sơ đồ được chọn làm nền hình học: chỉ trích footprint, vách ngăn và vòng hành lang; tenant, màu và phông chữ thay bằng của Onni |
