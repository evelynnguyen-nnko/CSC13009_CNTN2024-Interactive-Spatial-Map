# Floréa — Shopping Gallery

Bài giữa kỳ Phát triển phần mềm cho thiết bị di động: bản đồ trung tâm thương mại tương tác, một tầng, 180 gian hàng. Android Java + XML + một Custom Canvas View. Mọi vị trí, giờ, mô tả và trạng thái là dữ liệu giả lập; tên thương hiệu chỉ để minh họa.

## Tiến độ

Phase 0–2 hoàn thành, dừng để sinh viên review trước Phase 3. Mặt bằng revision 3 đã được sinh viên duyệt. Phase 2 có Canvas, fit/pan/pinch/tap, animated Reset và giữ selection khi xoay. Chưa triển khai Phase 3: search/filter/favorites, Legend đầy đủ và expandable Bottom Sheet; summary hiện tại chỉ phục vụ kiểm tra chọn. [Kế hoạch](docs/implementation-plan.md) · [Đề gốc](docs/De_thi_giua_ky_CNTN2024.md) · [Brief](docs/project-brief.md).

**Review sơ đồ:** [PNG tổng quan](docs/floor-plan-preview.png) · [SVG phóng to](docs/floor-plan-preview.svg) · [HTML + directory đủ 180 ID/tên](docs/floor-plan-review.html) · [Báo cáo validation](docs/data-validation.md).
Tải/clone rồi mở HTML trong trình duyệt; đây chỉ là artifact duyệt dữ liệu, không phải app web.

## Build và chạy

Mở root project trong Android Studio, Sync, chọn thiết bị/emulator API >=24 và Run `app`. Project hiện dùng compile/target SDK 37, AGP 9.4.1, Gradle Wrapper 9.6.0, Gradle daemon toolchain Java 25 theo cấu hình có sẵn; source compatibility Java 11. `local.properties` chỉ tồn tại trên máy và không commit.

PowerShell trên máy hiện tại (đường dẫn cần điều chỉnh trên máy khác):

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
$env:GRADLE_USER_HOME = "$env:USERPROFILE\.gradle"
.\gradlew.bat :app:assembleDebug --offline --console=plain
```

`--offline` dùng cache sẵn; máy mới cần mạng để Gradle tải dependencies/SDK. APK: `app/build/outputs/apk/debug/app-debug.apk`. Phase 2: build PASS, 14 unit tests PASS, 5 Android tests PASS; lint 0 errors/5 warnings. Xem [biên bản kiểm tra](docs/phase-2-verification.md).

Test nhanh trên emulator Windows: đặt chuột trong bản đồ, giữ **Ctrl** để hiện hai điểm, giữ chuột trái và kéo **tăng khoảng cách hai điểm** để phóng to, kéo lại gần để thu nhỏ. Phóng to rồi kéo một ngón để test pan; chạm gian hàng để chọn/bỏ chọn; Reset giữ selection, xoay dọc/ngang vẫn giữ selection. Phần trăm ở góc Running Devices chỉ là tỷ lệ hiển thị màn hình điện thoại trong IDE. Phase 2 hiện có summary tĩnh; search/filter/favorites và Bottom Sheet mở rộng sẽ làm Phase 3.

## Kiến trúc và dữ liệu

[Kiến trúc ngắn](docs/technical-architecture.md): `MallRepository` đọc JSON → immutable models → `MapViewModel` → `MallMapView`/`MapRenderer` và Activity. `Viewport`/`HitTester` tách riêng để kiểm thử toán tọa độ. Sheet và các state mở rộng sẽ thêm Phase 3.
180 stores: Fashion 45, F&B 42, Beauty 20, Jewelry/Accessories 18, Home 25, Technology 12, Entertainment 8, Services 10. Geometry rectangle/polygon dùng cùng tọa độ cho renderer và hit-test.
`app/src/main/assets/data/` có `mall_layout.json`, `stores.json`, `zones.json`, `facilities.json`: 5 anchors, 164 shops, 11 kiosks. **Revision 3** dùng các khối retail vuông góc với kích thước mặt tiền/depth chỉ định rõ: 178 rectangle và hai anchor chữ L ôm sảnh vào có ghế nghỉ, tối đa 6 đỉnh. Không dùng Voronoi/seed/quota hay chia polygon thành các gian méo. Vòng chính có hai bậc đổi hướng, gallery phụ, Garden Court nhỏ và Dining Terrace có bàn chung.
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

Revision 3, 29/11/2026: validator PASS; 10 tests PASS, gồm giữ nguyên catalog, bắt khoảng bỏ trống và kiểm tra regular shops chữ nhật/biên ngoài vuông góc. Corridor sau khi trừ garden/bàn ghế/kiosk nối 19.809/19.809 ô (grid 10 world units); mọi storefront có đoạn nối công cộng tới vùng đã flood-fill. Không có diện tích chưa phân bổ. Số SHOP có tỷ lệ dài/ngắn >3 giảm từ 95 xuống 3/164; diện tích SHOP 4.900–55.800 world units². Garden từ 184.000 còn 16.800 world units². Đây là kiểm tra dữ liệu offline; kiểm thử Android ghi riêng ở Phase 2. Không cần Python/Shapely/Pillow để build hoặc chạy APK.

Input geometry nằm trong `tools/floor_plan.py`, tenant input ở `tools/tenant_catalog.json`; assets và preview được generate lại từ hai input này. Xem [lý do đổi bố cục](docs/floor-plan-review-notes.md) và [kết quả kiểm tra](docs/data-validation.md).
Revision 3 đã build `:app:assembleDebug` thành công. Regenerate 7 artifacts cho kết quả ổn định; SVG hợp lệ đủ 180 IDs. Agent đã xem PNG và điều chỉnh nhãn nhỏ để ID còn đọc được khi zoom; tên đầy đủ ở directory/tooltip.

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
