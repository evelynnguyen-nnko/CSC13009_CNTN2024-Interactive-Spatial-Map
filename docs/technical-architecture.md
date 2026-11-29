# Kiến trúc kỹ thuật

Ứng dụng native Android (Java + XML), một `MainActivity`, một Custom View vẽ toàn bộ bản đồ bằng Canvas. Không backend, không routing.

## Phân lớp

| Lớp | Thành phần | Trách nhiệm |
|---|---|---|
| Dữ liệu | `data/MallRepository`, `data/BrandAssets`, `model/*` | Đọc JSON và logo từ `assets/` một lần trên executor nền; model bất biến (`Store`, `MapShape`, `MallData`) |
| Trạng thái | `state/MapState`, `state/MapViewModel` | Selection, favorites, filter, chế độ Bottom Sheet; xuất snapshot bất biến qua LiveData; sống qua xoay màn hình |
| Vẽ và tương tác | `map/MallMapView`, `map/MapRenderer`, `map/Viewport`, `map/HitTester`, `map/LabelPolicy` | Canvas, gesture, phép chuyển tọa độ, hit-testing, quy tắc nhãn theo zoom |
| Giao diện | `MainActivity`, `ui/SheetAdapter`, `ui/LegendDialog`, `ui/WordmarkView`, XML `layout`/`layout-land` | Header, tìm kiếm, chip ngành hàng, Bottom Sheet, Legend |

`Viewport`, `HitTester` và `LabelPolicy` là Java thuần, không phụ thuộc Android nên kiểm thử được bằng unit test JVM.

## Dữ liệu

Bốn tệp JSON trong `app/src/main/assets/data/`:

- `mall_layout.json`: kích thước thế giới (3000×1280), đường viền, hành lang, Garden Court, danh mục và màu.
- `stores.json`: 180 gian hàng (id, tên, ngành hàng, khu, trạng thái, giờ mở cửa, mô tả, hình học, điểm đặt nhãn, điểm trạng thái).
- `zones.json`: sáu khu A–F.
- `facilities.json`: lối vào, nhà vệ sinh, ATM, quầy thông tin.

Hình học là `rectangle` (x, y, width, height) hoặc `polygon` (danh sách đỉnh). Chỉ có một nguồn hình học cho cả vẽ lẫn hit-testing. Điểm đặt nhãn, bán kính nhãn và điểm trạng thái được tính sẵn bằng công cụ Python ngoài ứng dụng (`tools/`). Logo thương hiệu là PNG trong `assets/brand_logos/`, tra qua `data/brand_logos.json`; gian không có logo dùng tên thương hiệu thay thế.

## Chuyển đổi tọa độ

```
screen = world * scale + translation
world  = (screen - translation) / scale
```

- Mức fit: bản đồ vừa vùng nhìn thấy, có padding 16dp. `minScale = fit`, `maxScale = 12 × fit` (`Viewport.MAX_ZOOM`).
- Pan: dịch `translation`, sau đó kẹp biên. Trục nhỏ hơn vùng nhìn thì căn giữa, trục lớn hơn thì mép bản đồ không vào sâu hơn mép vùng nhìn.
- Pinch: lấy điểm thế giới dưới tâm hai ngón cũ, đặt điểm đó dưới tâm mới ở scale mới rồi kẹp. Tỷ lệ hai khoảng cách liên tiếp giữa hai ngón (span) được dùng trong suốt cử chỉ, kể cả khi `ScaleGestureDetector` ngừng gọi lại ở span nhỏ.
- Reset và Locate dùng `ValueAnimator` 300 ms, hủy khi có cử chỉ mới, đổi kích thước hoặc View bị gỡ.

## Hit-testing

Tọa độ chạm được đổi sang tọa độ thế giới rồi so với hình học thật của từng gian:

- Hình chữ nhật: kiểm tra biên (gồm cả biên).
- Đa giác (kể cả lõm): kiểm tra điểm nằm trên cạnh, sau đó ray casting.
- Điểm chạm trên biên chung của hai gian chọn gian có id nhỏ hơn. Sai số chỉ 1e-6 đơn vị thế giới cho lỗi làm tròn, không mở rộng vùng chạm sang gian bên cạnh.
- Gian không khớp bộ lọc không nhận chạm. Chạm sau khi kéo hoặc pinch không tạo sự kiện chọn.

## Quản lý trạng thái

- `MapState` nhận các hành động (chạm gian, đổi truy vấn/ngành hàng, yêu thích, mở Saved, Locate, mở rộng/thu gọn sheet) và xuất `Snapshot` bất biến. Canvas, chip, số lượng, Bottom Sheet và danh sách đều quan sát cùng một snapshot nên luôn đồng bộ hai chiều.
- Selection là một id (hoặc rỗng); favorites là tập id riêng; cả hai tách khỏi trạng thái vận hành OPEN/CLOSED/UNAVAILABLE.
- Truy vấn theo tên gian (không phân biệt hoa thường và dấu) kết hợp AND với ngành hàng. Gian không khớp bị làm mờ. Nếu bộ lọc loại gian đang chọn thì bỏ chọn, giữ nguyên favorites.
- Saved luôn liệt kê toàn bộ favorites. Locate một gian ngoài bộ lọc sẽ xóa điều kiện và báo bằng Snackbar. Remove chỉ bỏ yêu thích, không bỏ selection. Reset chỉ đổi góc nhìn.
- `MapViewModel` giữ dữ liệu, snapshot và viewport khi xoay màn hình; resize giữ tâm thế giới và mức zoom tương đối. Trạng thái không được lưu khi tiến trình bị hệ thống hủy.
- Bottom Sheet dùng `BottomSheetBehavior`. Vùng Canvas luôn nằm phía trên sheet (dọc) hoặc bên trái panel (ngang); Locate chờ layout và bàn phím ổn định rồi mới chạy.

## Hiệu năng

- `MapRenderer` dựng sẵn `Path`, `Paint`, `RectF`, `FontMetrics`, độ rộng chữ, bitmap logo và icon tiện ích; `onDraw` không tạo đối tượng nặng, không đọc tệp, không giải mã ảnh.
- Bỏ qua các gian ngoài vùng nhìn. Mỗi gian hiển thị ở một trong ba mức tùy chỗ trống (hình tròn nội tiếp) và mức zoom: logo thương hiệu; huy hiệu tròn theo ngành hàng (màu và biểu tượng riêng, `CategoryBadges`); hoặc chỉ một chấm. `LabelPolicy.level` quyết định mức. Khi có logo thì không vẽ tên; mã gian không được hiển thị ở đâu. Nhãn dùng `clipRect` theo biên gian (tránh `clipPath` cho chữ vì gây lỗi native trên emulator API 35).
- Một bộ nhớ đệm bitmap duy nhất (`BrandAssets`) dùng chung cho Canvas, Bottom Sheet, Search Results và Saved: 104 logo, khoảng 7,7 MiB.
- Chỉ gọi `invalidate()` khi viewport, selection, hover hoặc trạng thái thay đổi; không có vòng vẽ lặp khi đứng yên.

## Công cụ dữ liệu (ngoài ứng dụng)

`tools/generate_mall.py` sinh lại bốn JSON từ `tools/katy_geometry.json`, `tools/tenant_catalog.json` và `tools/retail_clusters.py`; `tools/validate_mall.py` kiểm tra số lượng, trùng lặp, tràn ranh giới, mặt tiền và liên thông lối đi bằng hình học chính xác (Shapely); `tools/validate_brand_assets.py` kiểm tra bộ logo. Không cần Python để build hay chạy ứng dụng.
