# Kiến trúc và quyết định mobile

Giữ project native hiện tại, một MainActivity; không thêm framework hoặc nhiều module.

| Phần | Trách nhiệm |
|---|---|
| model/data | Đọc JSON assets một lần; store/category/zone/facility và geometry read-only |
| state | MapState xử lý actions và snapshot immutable; MapViewModel giữ scene, selection/favorites/filter/sheet và numeric Viewport qua rotation |
| map | Một MallMapView; cache Paint/Path/RectF và nhãn; viewport/gesture/hit-test tách helper khi cần |
| ui | MainActivity + XML, BottomSheetBehavior và RecyclerView SheetAdapter; LegendDialog mở theo yêu cầu |

## Schema v1

`mall_layout.json`: version, floorId, worldBounds, outline polygon, walkways, garden/decorations, category styles và disclaimer.
`stores.json`: version, stores[] gồm id/name/category/zoneId/floorId/status/openingHours/description/kind/geometry/frontage/labelPoint/nameOrigin/referenceIds.
`zones.json`: ID/tên/labelPoint; zone là vị trí, không phải category.
`facilities.json`: ID/type/name/position; entrance thêm accessPoint trên mạng corridor.

Geometry rectangle có x/y/width/height; polygon có vertices [[x,y],...], không lặp điểm cuối. Chỉ một geometry gốc; bounds được suy ra. Đơn vị world trừu tượng, gốc trên trái, X sang phải/Y xuống dưới. Frontage có segment hai điểm trên biên và accessPoint ngay ngoài cửa trong walkway. Kiosk nằm trên corridor nhưng không chắn phần đường còn lại.

Revision 4: world 3000×1280; 40 rectangle và 140 polygon từ mẫu Katy Mills, tối đa 31 đỉnh ở anchor. Hit-test bounds cho rectangle, point-on-segment + ray casting cho polygon, không dùng bounding box thay shape lõm/chéo. `labelPoint/labelRadius/statusPoint` tính offline. Giữ 180 ID/tên/category/status; zoneId là vị trí mới, không suy ra từ tiền tố ID. Category palette và toàn bộ font/cỡ chữ/resources UI giữ nguyên.

`tools/tenant_catalog.json` là tenant input; `tools/katy_geometry.json` giữ footprint và source ID đã trích từ PDF, không giữ ảnh/logo/font/màu PDF. `tools/import_katy.py` là công cụ import một lần (cần PyMuPDF); build/generate thường ngày không cần PDF hoặc PyMuPDF. `tools/floor_plan.py` chuyển source tọa độ sang world, gắn anchor/court/facilities. Ba cặp gian liền kề được ghép và một quầy nguồn dùng làm information service để có đúng 180 retail units. Android không chạy GIS; 982 public subpaths được cache thành một Path.

## Tọa độ và gesture (Phase 2)

`screen = world * scale + translation`; `world = (screen - translation) / scale`, dùng tọa độ local của MapView.
Fit có padding 16dp trên **vùng map nhìn được**, minScale = fit, maxScale = fit * 8 (điều chỉnh nếu kiểm tra nhãn cần). Axis nhỏ hơn viewport thì căn giữa; axis lớn thì clamp translation để mép map không vượt mép viewport vào trong. Không kéo bản đồ mất khỏi màn hình.
Pinch lưu world dưới focal cũ rồi đặt nó dưới focal mới ở scale mới, sau đó clamp. Dùng touchSlop và theo dõi multi-touch để không phát sinh tap sau drag/pinch.

Sau review pinch-out: ScaleGestureDetector nhận diện bắt đầu pinch và tính span/focus. Khi đã nhận diện, MallMapView dùng tỷ lệ hai span liên tiếp để tiếp tục zoom trong cùng cử chỉ, kể cả khi span xuống dưới minimum span của detector. Kết thúc/rebase khi nhấc, thêm ngón hoặc cancel; không chặn phần cuối khiến người dùng mắc ở trên fit. Đây vẫn dùng phép focal zoom/clamp của Viewport, không ép tỷ lệ nhảy về 1×.
Rectangle kiểm tra bounds, polygon kiểm tra point-on-segment + ray casting chính shape. Biên chung chọn theo ID tăng dần; không thêm tolerance khiến chọn nhầm gian bên cạnh. Paint border không làm thay đổi footprint.
Reset và Locate dùng ValueAnimator 300ms, hủy khi gesture mới bắt đầu, resize hoặc View detach. Locate đưa label point vào tâm vùng MapView đang nhìn thấy, chọn scale theo bounds rồi clamp trong 1,5–8 lần fit. Reset chỉ đổi camera và hủy Locate đang chờ; giữ selection/filter/favorites. Geometry tạo Path/cache trước onDraw; idle không có vòng invalidate.

### Các lớp đã triển khai

- `data/MallRepository`: đọc bốn JSON assets trên executor của ViewModel, một lần cho vòng đời ViewModel.
- `model/MapShape`, `Store`, `MallData`: dữ liệu immutable; rectangle bounds và ray casting có kiểm tra cạnh cho polygon lõm.
- `map/Viewport`, `HitTester`: pure Java, không phụ thuộc Android; phép biến đổi, clamp và tìm store theo shape.
- `map/MallMapView`: một Canvas, GestureDetector + ScaleGestureDetector, animation Reset; không tạo View riêng cho gian hàng.
- `map/MapRenderer`: cache Paths, Paints, RectF, FontMetrics, màu và dòng nhãn; cull gian ngoài viewport, tăng chi tiết nhãn theo mức zoom. Nhãn/logo dùng clipRect theo bounds và được đặt trong hình tròn nội tiếp của shape; không dùng clipPath cho text vì gây native crash libhwui trên emulator API 35 (Phase 4).
- `state/MapState`, `MapViewModel`: selection/favorites là overlay ID, không ghi đè OPEN/CLOSED/UNAVAILABLE. Activity mới nối lại scene/UI snapshot/viewport khi xoay; không giữ View/Activity trong ViewModel.

Biên chung được giải quyết bằng thứ tự ID ổn định. Tolerance chỉ 1e-6 world unit cho sai số số học, không mở rộng vùng chạm sang gian lân cận. Pinch có bước clamp nên focal có thể dịch ở biên hoặc khi một trục nhỏ hơn viewport; đây là ràng buộc giữ bản đồ trong màn hình.

## State và rotation (Phase 3)

SheetMode = DEFAULT/DETAILS/SAVED/RESULTS; expanded/collapsed độc lập mode. MapState xử lý actions rồi xuất snapshot read-only, Canvas/count/list/details cùng observe một LiveData trong MapViewModel. Favorites là tập ID duy nhất, danh sách hiển thị theo ID ổn định. ViewModel giữ state qua Activity recreation; chưa lưu qua process death/đóng app. Không khóa orientation hoặc chặn recreate bằng configChanges.
Resize tính lại fit, giữ tâm world và hệ số zoom tương đối nếu còn hợp lệ, rồi clamp. Keyboard/sheet/insets thay đổi vùng map nhìn được; không hardcode pixel màn hình.

- Query tên/mã không phân biệt hoa/dấu, kết hợp AND với category. Không khớp được làm mờ, không nhận tap. Nếu filter loại store đang chọn thì bỏ selection, giữ favorites/base status; điều kiện và số kết quả hiển thị cùng nút Clear. X trong ô tìm kiếm chỉ xóa query.
- Saved hiển thị toàn bộ favorites dù có filter. Locate từ saved ngoài filter sẽ xóa điều kiện không tương thích và báo Snackbar; Locate kết quả đang khớp giữ điều kiện. Remove favorite chỉ đổi tập ID/heart/count, không bỏ selection.
- Sheet thu gọn có tên/category/mã/status; mở rộng có details hoặc danh sách cuộn, Locate và Remove. Native BottomSheetBehavior hỗ trợ kéo và nút chevron hỗ trợ mở/thu. Chiều cao mở rộng 58% vùng body, vùng Canvas luôn ở phía trên sheet.
- CoordinatorLayout tạm bố trí sheet ở y=0 trước khi Behavior offset. Callback layout đọc top bằng post sau lượt bố trí, rồi resize Canvas. Locate chờ sheet collapsed, IME đóng và map height khớp sheet top; chạy lại sau layout/insets để tránh bỏ sót camera action.
- Renderer nhận selectedId/favoriteIds/matchingIds cùng snapshot; category fill giữ nguyên, base status và heart vẽ riêng. Path heart được cache một lần. Sheet dùng các row RecyclerView, không dùng View thay 180 gian Canvas.

## Kiểm tra dữ liệu (Phase 1)

Offline Python/Shapely kiểm tra schema/count/reference/bounds/polygon/overlap/frontage và phủ kín mặt bằng. Public Paths trừ garden/bàn ghế; exact polygon topology xác nhận mọi accessPoint cùng thành phần nối entrance, tolerance 1e-4 world unit chỉ cho sai số export. Grid 10 world units giữ làm diagnostic: 4-neighbour sampling có thể bỏ sót tuyến chéo/hẹp của mẫu. Đây không phải chứng nhận kiến trúc/tiếp cận xe lăn. Không xây graph routing trong app.
