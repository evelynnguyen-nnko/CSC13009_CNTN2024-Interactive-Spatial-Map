# Kiến trúc và quyết định mobile

Giữ project native hiện tại, một MainActivity; không thêm framework hoặc nhiều module.

| Phần | Trách nhiệm |
|---|---|
| model/data | Đọc JSON assets một lần; store/category/zone/facility và geometry read-only |
| state | ViewModel giữ selection ID, Set favorite IDs, query/category, sheet mode; matching IDs là dữ liệu suy ra |
| map | Một MallMapView; cache Paint/Path/RectF và nhãn; viewport/gesture/hit-test tách helper khi cần |
| ui | XML, Activity, adapter và BottomSheetBehavior; gửi action vào state, không giữ bản sao favorites |

## Schema v1

`mall_layout.json`: version, floorId, worldBounds, outline polygon, walkways, garden/decorations, category styles và disclaimer.
`stores.json`: version, stores[] gồm id/name/category/zoneId/floorId/status/openingHours/description/kind/geometry/frontage/labelPoint/nameOrigin/referenceIds.
`zones.json`: ID/tên/labelPoint; zone là vị trí, không phải category.
`facilities.json`: ID/type/name/position; entrance thêm accessPoint trên mạng corridor.

Geometry rectangle có x/y/width/height; polygon có vertices [[x,y],...], không lặp điểm cuối. Chỉ một geometry gốc; bounds được suy ra. Đơn vị world trừu tượng, gốc trên trái, X sang phải/Y xuống dưới. Frontage có segment hai điểm trên biên và accessPoint ngay ngoài cửa trong walkway. Kiosk nằm trên corridor nhưng không chắn phần đường còn lại.

## Tọa độ và gesture (Phase 2)

`screen = world * scale + translation`; `world = (screen - translation) / scale`, dùng tọa độ local của MapView.
Fit có padding 16dp trên **vùng map nhìn được**, minScale = fit, maxScale = fit * 8 (điều chỉnh nếu kiểm tra nhãn cần). Axis nhỏ hơn viewport thì căn giữa; axis lớn thì clamp translation để mép map không vượt mép viewport vào trong. Không kéo bản đồ mất khỏi màn hình.
Pinch lưu world dưới focal cũ rồi đặt nó dưới focal mới ở scale mới, sau đó clamp. Dùng touchSlop và theo dõi multi-touch để không phát sinh tap sau drag/pinch.
Rectangle kiểm tra bounds, polygon kiểm tra point-on-segment + ray casting chính shape. Biên chung chọn theo ID tăng dần; không thêm tolerance khiến chọn nhầm gian bên cạnh. Paint border không làm thay đổi footprint.
Reset/Locate dùng ValueAnimator, hủy khi gesture mới bắt đầu. Locate tâm shape vào tâm vùng map còn nhìn thấy, không vào sau sheet. Geometry tạo Path/cache trước onDraw; idle không có vòng invalidate.

## State và rotation (Phase 3)

SheetMode = DEFAULT/DETAILS/SAVED/SEARCH_RESULTS; expanded/collapsed độc lập mode. State actions được xử lý tập trung rồi Canvas, count, list, details cùng observe. Lưu ViewModel qua Activity recreation; SavedStateHandle chỉ thêm nếu cần phục hồi process, không dùng để trì hoãn yêu cầu rotation. Không khóa orientation hoặc chặn recreate bằng configChanges.
Resize tính lại fit, giữ tâm world và hệ số zoom tương đối nếu còn hợp lệ, rồi clamp. Keyboard/sheet/insets thay đổi vùng map nhìn được; không hardcode pixel màn hình.

## Kiểm tra dữ liệu (Phase 1)

Offline Python kiểm tra schema/count/reference/bounds/simple polygon/overlap/frontage. Flood-fill corridor trừ kiosk theo ô 10 world units chứng minh kết nối ở độ phân giải đó; không phải chứng nhận kiến trúc/tiếp cận xe lăn. Xem preview thủ công để đánh giá độ rộng lối đi và bố cục. Không xây graph routing trong app.
