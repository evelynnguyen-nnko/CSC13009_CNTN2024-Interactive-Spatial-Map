# Phase 4 — Typography, icons, brand logos, labels và landscape

Ngày kiểm tra: 29/11/2026. Sinh viên đã cho phép Phase 4 và yêu cầu phạm vi: typography Floréa, icon Lucide, logo thương hiệu local, nhãn theo zoom, portrait/landscape, selection highlight và hover chuột. Giữ native Android Java/XML với một Custom Canvas View. Không backend, routing hay tính năng ngoài đề.

## Đã triển khai

- **Typography:** Cormorant Garamond Medium cho wordmark/heading, Be Vietnam Pro Regular/Semibold cho UI, chip, nhãn Canvas. Font nằm trong `res/font/`, giấy phép OFL trong `assets/licenses/`. Theme day/night dùng cùng font; XML cục bộ dùng `app:fontFamily` để không bị AppCompat ghi đè.
- **Icon:** Lucide (ISC) cho UI và facility (WC, ATM, entrance, info, escalator matching từ Lucide Lab). Vector được chuẩn hóa arc flags để Android PathParser đọc được. Escalator chỉ có icon, không được thêm vào mặt bằng vì dữ liệu một tầng không có escalator. Nguồn/hash: `docs/references/ui-asset-sources.json`.
- **Logo:** 104 PNG local trong `assets/brand_logos/` + manifest `data/brand_logos.json`; 76 gian dùng tên thương hiệu làm fallback (26 hư cấu, 50 thương hiệu thật chưa có nguồn phù hợp). Không dùng logo giả cho thương hiệu hư cấu. Thường 192px, anchor 256px. Nguồn/giấy phép: `docs/references/brand-asset-sources.md`. Không có quyền Internet và không tải ảnh khi chạy app.
- **Cache ảnh dùng chung:** `BrandAssets` decode một lần trên executor của `MapViewModel`, giữ `Bitmap` chỉ đọc cho Canvas, Bottom Sheet, Search Results và Saved Stores, sống qua xoay màn hình. `onDraw` không đọc file, không decode. Logo, text width và facility icon được tạo trước khi vẽ.
- **Nhãn theo zoom (`LabelPolicy`):** logo nằm trong hình tròn nội tiếp, anchor hiện logo sớm hơn, gian thường hiện logo khi đủ diện tích; tên/mã chỉ hiện khi đủ chỗ; mã quá rộng sẽ bị bỏ thay vì cắt. Zone rút gọn A–F ở mức fit. Facility icon hiện khi zoom, entrance là chấm ở mức fit.
- **Selection/hover:** selected có viền forest đậm, viền vàng nhạt phía ngoài và wash nhẹ. Hover chuột (`onHoverEvent`, hit-test ngược) viền vàng, độc lập selection, không vượt qua filter, xóa khi chạm/đổi kích thước/filter.
- **Layout:** portrait giữ sheet dưới; landscape dùng cột phải khoảng 304dp/40% rộng, map chiếm toàn chiều cao thân. Summary đặt mã/status trước category để không mất status khi ellipsize.
- **Dữ liệu:** 180 store, 8 category, ID/tên/category/status, footprint, hành lang, facilities, Garden Court, Dining Terrace, A–F và 5 anchor giữ nguyên. Cụm chức năng của tenant (đã được duyệt) nằm chung commit này.

## Kiểm tra thực tế

- Build app + Android test APK: PASS. JVM unit tests: **28/28 PASS** (Viewport 10, HitTester 6, MapState 8, LabelPolicy 4). Lint 0 errors, 7 warnings (AGP/RecyclerView mới hơn, NotifyDataSetChanged, Overdraw 3, ClickableViewAccessibility).
- Android regression `MapInteractionTest`: **13/13 PASS** trên emulator Medium Phone API 35 (1080×2400), xem [log runner](testing/phase-4-android.txt). Gồm 11 case cũ (cập nhật cho side panel) + 2 case: cache logo dùng chung giữa Details/Results/Saved/recreate + fallback tên, và hover đúng hình sau zoom, không đổi selection/không bỏ qua filter.
- Cache: log `FloreaAssetTest` ghi `logos=104 decoded=104 bitmapBytes=8104276` (khoảng 7,7 MiB, dưới ngưỡng test 12 MiB). `tools/validate_brand_assets.py` PASS: 180 manifest ID, 104 RGBA logo, 76 fallback, PNG tổng 1.343.020 byte.
- Data: `validate_mall.py` PASS, 10 Python tests PASS; không đổi ba JSON không gian.
- Agent xem snapshot native View dọc (details, canvas zoom MUJI + facility icon) và ngang (side panel Saved) từ lượt test trước sửa ID bị cắt; sửa đó được test hồi quy nhưng chưa xem lại bằng mắt. Ảnh nằm ở `artifacts/previews/` (ignore). Đây là ảnh draw View tree, không phải bằng chứng thao tác tay, FPS hay máy thật.

## Lỗi tìm thấy và nguyên nhân

1. SVG Lucide nén arc flag (`0010`) làm Android PathParser ném lỗi lúc inflate → chuẩn hóa path khi sinh drawable.
2. Cache vượt ngưỡng 12 MiB → giảm logo thường còn 192px, anchor giữ 256px.
3. Locate chờ mãi sau khi bàn phím đóng → retry bằng PreDraw sau khi Coordinator/IME offset ổn định.
4. Wordmark còn sans do theme override `android:fontFamily` → dùng `app:fontFamily`.
5. Emulator bị native `SIGSEGV` (libhwui `drawTextBlob` với `ClipStack` mask) khi vẽ nhãn trong `clipPath` đa giác. Hạn chế: chưa chứng minh cơ chế GPU; đã đổi sang `clipRect` (nhãn đã nằm trong hình tròn nội tiếp). Sau khi cold boot emulator, 13/13 test PASS, không có crash trong buffer crash.
6. ID quá rộng bị cắt (ví dụ `D-02…`) trên gian nhỏ → chỉ vẽ ID khi vừa bán kính nhãn.

## Giới hạn

- 50 thương hiệu thật chưa có nguồn logo phù hợp dùng tên làm fallback; Wikimedia trả HTTP 429 nên không tải lặp.
- Chưa đo FPS, chưa kiểm tra điện thoại thật/API 24; hover chuột chỉ kiểm bằng sự kiện giả lập. Không tuyên bố hồi phục sau process death. Video demo do sinh viên quay.

## Chạy lại

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
$env:GRADLE_USER_HOME = "$env:USERPROFILE\.gradle"
.\gradlew.bat :app:assembleDebug :app:assembleDebugAndroidTest :app:testDebugUnitTest :app:lintDebug --offline --console=plain
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
& $adb install -r app/build/outputs/apk/debug/app-debug.apk
& $adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
& $adb shell am instrument -w -r -e class com.example.florea.MapInteractionTest com.example.florea.test/androidx.test.runner.AndroidJUnitRunner
python tools/validate_mall.py
python tools/validate_brand_assets.py
```
