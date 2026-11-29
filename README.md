# Floréa — Shopping Gallery

Bài giữa kỳ Phát triển phần mềm cho thiết bị di động: bản đồ trung tâm thương mại tương tác, một tầng, 180 gian hàng. Android Java + XML + một Custom Canvas View. Mọi vị trí, giờ, mô tả và trạng thái là dữ liệu giả lập; tên thương hiệu chỉ để minh họa.

## Tiến độ

**Phase 1 revision 4 Katy Mills đã được sinh viên chốt**, gồm phân khu địa lý hiện tại; Phase 2 Canvas/core interaction đã chạy và kiểm tra lại. Sinh viên yêu cầu commit checkpoint và bắt đầu Phase 3: search/filter/favorites, Legend, expandable Bottom Sheet đồng bộ. Giữ geometry, tenant, palette, typography và hướng thiết kế Floréa. [Kế hoạch](docs/implementation-plan.md) · [Đề gốc](docs/De_thi_giua_ky_CNTN2024.md) · [Brief](docs/project-brief.md).

**Review local:** chạy `python tools/generate_mall.py`, mở `artifacts/previews/floor-plan-review.html` (kèm PNG/SVG cùng thư mục). [Báo cáo validation](docs/data-validation.md) · [Ghi chú mặt bằng](docs/floor-plan-review-notes.md). Đây là artifact duyệt dữ liệu, không phải app web.
`artifacts/` và `ref/` được ignore: không stage/commit ảnh, PDF, nháp, preview. Các preview cũ chuyển vào `artifacts/archive/`; các đường dẫn ảnh cũ trong Git được xóa ở lần chốt phase tới. Không viết lại lịch sử Git. Chỉ commit khi chốt phase hoặc sinh viên yêu cầu rõ, không commit rải rác từng sửa/test.

## Build và chạy

Mở root project trong Android Studio, Sync, chọn thiết bị/emulator API >=24 và Run `app`. Project hiện dùng compile/target SDK 37, AGP 9.4.1, Gradle Wrapper 9.6.0, Gradle daemon toolchain Java 25 theo cấu hình có sẵn; source compatibility Java 11. `local.properties` chỉ tồn tại trên máy và không commit.

PowerShell trên máy hiện tại (đường dẫn cần điều chỉnh trên máy khác):

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
$env:GRADLE_USER_HOME = "$env:USERPROFILE\.gradle"
.\gradlew.bat :app:assembleDebug --offline --console=plain
```

`--offline` dùng cache sẵn; máy mới cần mạng để Gradle tải dependencies/SDK. APK: `app/build/outputs/apk/debug/app-debug.apk`. Phase 2 sau review pinch-out: build PASS, 14 unit tests PASS, 6 Android tests PASS; lint 0 errors/5 warnings. Xem [biên bản kiểm tra](docs/phase-2-verification.md).

Test nhanh trên emulator Windows: đặt chuột trong bản đồ, giữ **Ctrl** để hiện hai điểm, giữ chuột trái và kéo **tăng khoảng cách hai điểm** để phóng to, kéo lại gần để thu nhỏ. Phóng to rồi kéo một ngón để test pan; chạm gian hàng để chọn/bỏ chọn; Reset giữ selection, xoay dọc/ngang vẫn giữ selection. Phần trăm ở góc Running Devices chỉ là tỷ lệ hiển thị màn hình điện thoại trong IDE. Phase 2 hiện có summary tĩnh; search/filter/favorites và Bottom Sheet mở rộng sẽ làm Phase 3.

## Kiến trúc và dữ liệu

[Kiến trúc ngắn](docs/technical-architecture.md): `MallRepository` đọc JSON → immutable models → `MapViewModel` → `MallMapView`/`MapRenderer` và Activity. `Viewport`/`HitTester` tách riêng để kiểm thử toán tọa độ. Sheet và các state mở rộng sẽ thêm Phase 3.
180 stores: Fashion 45, F&B 42, Beauty 20, Jewelry/Accessories 18, Home 25, Technology 12, Entertainment 8, Services 10. Geometry rectangle/polygon dùng cùng tọa độ cho renderer và hit-test.
`app/src/main/assets/data/` có `mall_layout.json`, `stores.json`, `zones.json`, `facilities.json`. **Revision 4:** 5 anchors, 175 shops/counter bays; 40 rectangle, 140 polygon, tối đa 31 đỉnh ở anchor. Footprint, vách ngăn và vòng hành lang lấy từ mẫu Katy Mills sinh viên cung cấp (directory ghi 11/07), không phải dữ liệu mall hiện hành. Ghép ba cặp gian liền nhau và dùng một quầy làm information service để giữ đúng 180 retail units. Garden Court gọn trong court phía tây, Dining Terrace dùng food-court của mẫu.
Tenant mix giữ nguyên 180 ID/tên/category/trạng thái từ bản đầu: 154 tên thương hiệu thật và 26 tên hư cấu; chỉ các `referenceIds` đã ghi mới là tên quan sát trong directory. 144 OPEN / 24 CLOSED / 12 UNAVAILABLE; selected là viền overlay riêng, favorite thêm Phase 3. ID là mã ổn định, zoneId là vị trí hiện tại, không suy ra zone từ tiền tố ID.

## Tọa độ, hit-testing và trạng thái (thiết kế đã chốt)

`screen = world * scale + translation`; `world = (screen - translation) / scale`. Pinch giữ world point dưới focal; clamp sau transform. Hit-test rectangle/polygon chính xác trong world space; tách tap khỏi drag/pinch. Reset animate fit, không xóa filter/favorites/selection.
Selection là nullable ID, tách khỏi operating state. `MapViewModel` giữ scene/selection/viewport qua Activity recreation; resize giữ zoom tương đối và world focus trong giới hạn clamp. Rectangle hit-test inclusive bounds; polygon dùng point-on-segment + ray casting, gồm phần lõm của hai anchor. Biên chung chọn theo ID ổn định. Cache Paint/Path/RectF/FontMetrics và nhãn, đọc JSON trên executor, không parse JSON trong onDraw, chỉ invalidate khi thay đổi. Favorites và đồng bộ sheet sẽ bổ sung Phase 3.

## Kiểm tra và nguồn

[Checklist và tình trạng](docs/testing-checklist.md) · [Nguồn/ảnh tham khảo](docs/references/sources.md). Không có font/icon/artwork bên thứ ba mới được đóng gói ở Phase 0–1. Preview là artifact review, không thay thế Android Canvas.

Tạo lại dữ liệu và kiểm tra (Python 3.13 đã dùng tại máy hiện tại; Shapely chỉ cho công cụ offline, Pillow tùy chọn cho PNG):

```powershell
python -m pip install -r tools/requirements.txt
python tools/generate_mall.py
python tools/validate_mall.py
python -m unittest discover -s tools -p 'test_*.py' -v
```

Revision 4, 29/11/2026: validator + 10 tests dữ liệu PASS, gồm bảo toàn catalog/palette, footprint khớp template, bắt overlap/gap/frontage sai. Exact public topology có một thành phần, đủ 180 storefront và mọi entrance nối được; không có diện tích chưa phân bổ. Grid 4 hướng chỉ để tham khảo vì bỏ sót một số đoạn chéo/hẹp. Không phải xác minh kiến trúc công trình. Không cần Python/Shapely/Pillow/PDF để build hoặc chạy APK.

Input geometry ở `tools/katy_geometry.json` và `tools/floor_plan.py`, tenant input ở `tools/tenant_catalog.json`. `tools/import_katy.py` dùng một lần để đọc PDF (cần PyMuPDF riêng); JSON geometry nhẹ đã đủ để regenerate, clone/build không cần `ref/`. Preview đọc cùng JSON runtime; tên đầy đủ ở directory/tooltip. Font/cỡ chữ/UI Android không thay đổi trong lần đổi mặt bằng.

## Demo video

**PENDING — sinh viên quay và cung cấp link video 1–5 phút trước khi nộp.** Repository cần tối thiểu 5–7 commit có ý nghĩa theo đề; lịch sử đang được tạo theo từng mốc thật.

## Nhật ký AI Agent

| Ngày / phase | Agent / nhiệm vụ | File tạo/sửa | Hạn chế / lỗi | Kiểm tra thực tế / sinh viên điều chỉnh |
|---|---|---|---|---|
| 29/11/2026 — review | OpenAI Codex: đối chiếu đề/brief/references, inspect scaffold | Chưa sửa app | Build trong sandbox lần đầu không truy cập được distribution/cache | Agent đọc đề/brief, xem 8 ảnh, thử build; sinh viên yêu cầu đơn giản hóa quy trình và đa dạng geometry |
| 29/11/2026 — p0 | OpenAI Codex: xác minh build, chốt mobile scope/schema/state, Git | AGENTS.md, .gitignore, README và planning docs | Chưa test emulator, chưa có tương tác; Git ownership khác giữa sandbox/user, dùng safe.directory chỉ trong lệnh | Agent chạy assembleDebug offline thành công với cache thật; đọc nguồn AEON; chưa có xác nhận sinh viên test app |
| 29/11/2026 — p1 | OpenAI Codex: tạo 180 tenant và floor plan đa dạng, preview/validator | 4 JSON assets; tools/generate_mall.py, mall_geometry.py, preview_mall.py, validate_mall.py, test_mall_validation.py; preview SVG/PNG/HTML và docs | Legend PNG ban đầu thiếu glyph Closed, đã đổi sang vẽ ký hiệu; connectivity chỉ grid; app chưa có renderer/gesture | Agent chạy validator, 7 tests, kiểm tra deterministic outputs, xem PNG, build APK có assets thành công; chờ sinh viên duyệt preview trước Phase 2 |
| 29/11/2026 — p1 revision 2 (đã loại) | OpenAI Codex: tham khảo Dolphin, Vaughan Mills, AEON; làm vòng chuyển hướng và thu vườn | JSON, floor_plan.py, tenant_catalog.json, generator/validator/preview/tests | Sinh viên nhận xét polygon subdivision vẫn méo/cắt xéo và luồng đi bộ không hợp lý; kết quả pass hình học chưa chứng minh chất lượng bố cục | Agent đã đối chiếu PDF/web/ảnh và chạy 9 tests; sinh viên không duyệt, yêu cầu dựng lại |
| 29/11/2026 — p1 revision 3 | OpenAI Codex: bỏ Voronoi, chỉ định khối và mặt tiền retail vuông vắn, giữ 180 tenant; sửa Git decorations | Geometry/preview/validator/tests và docs; safe.directory giới hạn đúng repo dưới tài khoản Admin | Bản trước quá nhiều góc méo; sửa bằng 178 rectangle + 2 anchor chữ L có sảnh; UI mobile chưa làm | Validator, 10 tests và deterministic outputs PASS; assembleDebug PASS; agent xem PNG, chờ sinh viên duyệt revision 3. Git status dưới Admin đã đọc được repo |
| 29/11/2026 — p2 | OpenAI Codex: sau khi sinh viên duyệt mặt bằng, làm Canvas/core interaction và test Android | model/data/state/map Java; MainActivity/XML/resources; unit/Android tests; docs verification | Fixture pinch ban đầu sai giả định minimum span; phát hiện tap nhanh bị double-tap nuốt, đã tắt listener. Emulator crash libhwui và thiếu service sau reboot, cold boot để chạy lại. UI chưa có sheet/filter/favorites; chưa đo FPS/điện thoại thật | Build + 14 unit tests + 5 Android tests PASS; lint 0 errors/5 warnings; agent xem ba snapshot Canvas dọc/zoom/ngang. Log và giới hạn tại docs/phase-2-verification.md; sinh viên cần review thao tác trước Phase 3 |
| 29/11/2026 — p2 manual review | OpenAI Codex: kiểm tra phản ánh không zoom bằng Ctrl + kéo | Probe instrumentation tạm đã gỡ; README, verification | Test trước phát MotionEvents trực tiếp nên chưa chứng minh thao tác chuột qua emulator; chưa rõ nguyên nhân lần thử ban đầu | Sinh viên thao tác và xác nhận zoom được; log nhận 2 pointer, zoom 1,0 → 2,9014 lần fit; không thay đổi code pinch production |
| 29/11/2026 — p2 pinch-out review | OpenAI Codex: tái hiện và sửa pinch không thu nhỏ hết | MallMapView, Android regression test và docs; AGENTS ghi quy tắc chỉ commit khi chốt phase | Test mới tái hiện dừng 1,0509× do detector ngừng callback ở span nhỏ; test cũ mới phủ zoom vào/Reset | Tiếp tục span/focus cho đến hết cử chỉ; build PASS, 14 unit tests PASS, 6 Android tests PASS. Bản sửa chưa commit/push theo yêu cầu sinh viên |
| 29/11/2026 — p1 revision 4 | OpenAI Codex: đổi layout sang PDF Katy Mills theo yêu cầu; giữ tenant và style Floréa | import_katy.py, katy_geometry.json, floor_plan.py, generator/validator/preview, 4 assets, Android data fixtures và docs | PDF có nét viền kép/lớp màu chồng; chuẩn hóa stroke và shared edges. Ba cặp gian được ghép; một counter làm information service. Grid thô bỏ sót đường chéo nên dùng exact topology | 10 Python tests, 14 Java unit tests, 6 Android tests PASS; build PASS; preview/ảnh nguồn ở artifacts được ignore. Dừng review mặt bằng mới trước Phase 3; chưa commit |
