# Kiến trúc và quyết định mobile

Giữ project native hiện tại, một MainActivity; không thêm framework hoặc nhiều module.

| Phần | Trách nhiệm |
|---|---|
| model/data | Đọc JSON assets một lần; store/category/zone/facility và geometry read-only |
| state | Phase 2: MapViewModel giữ scene, selection ID và numeric Viewport qua rotation; favorites/query/sheet thêm Phase 3 |
| map | Một MallMapView; cache Paint/Path/RectF và nhãn; viewport/gesture/hit-test tách helper khi cần |
| ui | Phase 2: MainActivity + XML, Reset và selection summary; adapter/BottomSheetBehavior thêm Phase 3 |

## Schema v1

`mall_layout.json`: version, floorId, worldBounds, outline polygon, walkways, garden/decorations, category styles và disclaimer.
`stores.json`: version, stores[] gồm id/name/category/zoneId/floorId/status/openingHours/description/kind/geometry/frontage/labelPoint/nameOrigin/referenceIds.
`zones.json`: ID/tên/labelPoint; zone là vị trí, không phải category.
`facilities.json`: ID/type/name/position; entrance thêm accessPoint trên mạng corridor.

Geometry rectangle có x/y/width/height; polygon có vertices [[x,y],...], không lặp điểm cuối. Chỉ một geometry gốc; bounds được suy ra. Đơn vị world trừu tượng, gốc trên trái, X sang phải/Y xuống dưới. Frontage có segment hai điểm trên biên và accessPoint ngay ngoài cửa trong walkway. Kiosk nằm trên corridor nhưng không chắn phần đường còn lại.

Revision 3: world 3000×2000; 178 rectangle và hai anchor chữ L (6 đỉnh) ôm sảnh vào. Hit-test dùng bounds cho rectangle, point-in-polygon cho anchor chữ L; không dùng bounding box thay shape lõm. `labelPoint/labelRadius/statusPoint` tính trước offline. Store ID giữ nguyên; zoneId là thuộc tính vị trí riêng, không suy ra từ tiền tố ID.

`tools/tenant_catalog.json` là input tenant giữ nguyên ID/tên/category/trạng thái; `tools/floor_plan.py` chỉ định từng block và chiều rộng/depth của từng hàng gian. Không dùng Voronoi, random seed hoặc quota diện tích. Shapely chỉ ghép/kiểm tra các hình đã định và xuất vertices cố định. Android không chạy boolean/GIS. Public polygon được phân rã không có hole; ghép các subpath vào một Path cache để vẽ nền lối đi, không tạo các Views riêng.

## Tọa độ và gesture (Phase 2)

`screen = world * scale + translation`; `world = (screen - translation) / scale`, dùng tọa độ local của MapView.
Fit có padding 16dp trên **vùng map nhìn được**, minScale = fit, maxScale = fit * 8 (điều chỉnh nếu kiểm tra nhãn cần). Axis nhỏ hơn viewport thì căn giữa; axis lớn thì clamp translation để mép map không vượt mép viewport vào trong. Không kéo bản đồ mất khỏi màn hình.
Pinch lưu world dưới focal cũ rồi đặt nó dưới focal mới ở scale mới, sau đó clamp. Dùng touchSlop và theo dõi multi-touch để không phát sinh tap sau drag/pinch.
Rectangle kiểm tra bounds, polygon kiểm tra point-on-segment + ray casting chính shape. Biên chung chọn theo ID tăng dần; không thêm tolerance khiến chọn nhầm gian bên cạnh. Paint border không làm thay đổi footprint.
Reset dùng ValueAnimator 300ms, hủy khi gesture mới bắt đầu, resize hoặc View detach. Locate sẽ thêm Phase 3 để đưa shape vào phần map còn nhìn thấy. Geometry tạo Path/cache trước onDraw; idle không có vòng invalidate.

### Các lớp đã triển khai

- `data/MallRepository`: đọc bốn JSON assets trên executor của ViewModel, một lần cho vòng đời ViewModel.
- `model/MapShape`, `Store`, `MallData`: dữ liệu immutable; rectangle bounds và ray casting có kiểm tra cạnh cho polygon lõm.
- `map/Viewport`, `HitTester`: pure Java, không phụ thuộc Android; phép biến đổi, clamp và tìm store theo shape.
- `map/MallMapView`: một Canvas, GestureDetector + ScaleGestureDetector, animation Reset; không tạo View riêng cho gian hàng.
- `map/MapRenderer`: cache Paths, Paints, RectF, FontMetrics, màu và dòng nhãn; cull gian ngoài viewport, tăng chi tiết nhãn theo mức zoom. Rectangle dùng clipRect; hai anchor lõm dùng clipPath.
- `state/MapViewModel`: selection là overlay ID, không ghi đè OPEN/CLOSED/UNAVAILABLE. Activity mới nối lại scene/selection/viewport khi xoay; không giữ View/Activity trong ViewModel.

Biên chung được giải quyết bằng thứ tự ID ổn định. Tolerance chỉ 1e-6 world unit cho sai số số học, không mở rộng vùng chạm sang gian lân cận. Pinch có bước clamp nên focal có thể dịch ở biên hoặc khi một trục nhỏ hơn viewport; đây là ràng buộc giữ bản đồ trong màn hình.

## State và rotation (Phase 3)

SheetMode = DEFAULT/DETAILS/SAVED/SEARCH_RESULTS; expanded/collapsed độc lập mode. State actions được xử lý tập trung rồi Canvas, count, list, details cùng observe. Lưu ViewModel qua Activity recreation; SavedStateHandle chỉ thêm nếu cần phục hồi process, không dùng để trì hoãn yêu cầu rotation. Không khóa orientation hoặc chặn recreate bằng configChanges.
Resize tính lại fit, giữ tâm world và hệ số zoom tương đối nếu còn hợp lệ, rồi clamp. Keyboard/sheet/insets thay đổi vùng map nhìn được; không hardcode pixel màn hình.

## Kiểm tra dữ liệu (Phase 1)

Offline Python/Shapely kiểm tra schema/count/reference/bounds/simple polygon/overlap/frontage và phủ kín mặt bằng, bắt khoảng vát bỏ trống. Public Paths đã trừ garden/bàn ghế; flood-fill tiếp tục trừ kiosk theo ô 10 world units. Với cửa ở cạnh chéo, kiểm tra đoạn nối nhìn thấy trong public space tới ô grid gần nhất. Đây không phải chứng nhận kiến trúc/tiếp cận xe lăn. Không xây graph routing trong app.
