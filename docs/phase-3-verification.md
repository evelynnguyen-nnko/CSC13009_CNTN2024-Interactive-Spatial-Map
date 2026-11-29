# Phase 3 — UI và đồng bộ trạng thái

Ngày kiểm tra: 29/11/2026. Phạm vi theo đề §2.2–2.3 và §3.3, brief và bốn ảnh draft sinh viên bổ sung. Phase 1 revision 4 đã chốt ở `ff675ce`; Phase 2 Canvas/core đã có trước đó. Không thay bốn JSON, geometry Katy Mills, tenant, category palette hoặc font direction. Không backend, routing hay tính năng tài khoản.

## Hành vi đã triển khai

- Search tên/mã, 8 category + All, số kết quả, Clear, thông báo rỗng; làm mờ và bỏ qua tap store không khớp. Filter loại selection thì bỏ selection, giữ favorites/base status.
- Legend mở theo yêu cầu, giải thích 8 màu, ba base states, selected/saved/faded và facility/court symbols; có cuộn và nút Done.
- Bottom Sheet native kéo/mở/thu, summary/details, danh sách kết quả/saved dùng RecyclerView. Mở rộng giữ vùng map tương tác, nội dung dài cuộn được.
- Favorite từ details cập nhật heart/count/saved; Remove từ saved cập nhật Canvas, không bỏ selection. Không có ID trùng. Saved không bị mất vì filter.
- Locate chọn/highlight và animate camera trong vùng Canvas đang thấy. Saved ngoài filter được hiện bằng cách clear điều kiện với Snackbar; kết quả phù hợp giữ filter.
- Reset chỉ đổi camera/hủy Locate đang chờ; giữ query/category/favorites/selection. ViewModel giữ dữ liệu và UI state khi recreate/xoay, có XML dọc/ngang và xử lý IME/system insets.

## Kiểm tra thực tế

- Build app và Android test APK offline: PASS. `:app:testDebugUnitTest`: **24/24 PASS** (Viewport 10, HitTester 6, MapState 8).
- Android regression: **11/11 PASS**, 34,722 giây ở lượt cuối sau khi gỡ probe; xem [log runner](testing/phase-3-android.txt).
- Chạy riêng lại case IME search→Locate→Legend sau lượt full: **1/1 PASS**, 8,524 giây; không tính thành test thứ 12.
- Lint: **0 errors, 7 warnings**: AGP/dependency có bản mới (2), NotifyDataSetChanged (1), Overdraw heuristic (3), ClickableViewAccessibility (1; performClick nằm trong GestureDetector). Giữ toolchain sẵn có và RecyclerView 1.2.1 đã cache; không nâng cấp để xử lý advisory.
- Agent xem snapshot native View dọc details/saved/no-results và ngang saved tại `artifacts/previews/phase-3-*.png`. Chúng là ảnh draw View tree, không phải bằng chứng thao tác tay/FPS. Ảnh/ref/PDF không stage.
- Git diff xác nhận `app/src/main/assets/data/` và tools geometry không đổi trong Phase 3.

Test Android gồm 6 case Canvas cũ và 5 case UI: search/AND filter/empty/clear; favorite→saved→locate→remove; Locate ngoài filter và Reset; recreate + landscape giữ selection/favorites/filter/sheet; IME search→result→Locate→Legend. Gesture phát MotionEvents vào View; UI dùng native controls/Espresso, không phải sinh viên thao tác tay.

Lỗi integration đã tìm thấy: callback layout đọc top tạm bằng 0 trước khi Coordinator áp dụng Behavior làm Canvas resize sai và pinch lệch focal; chuyển bước đọc sang sau layout. Camera action có thể mắc khi IME/sheet hoàn tất cùng một lượt layout; retry sau layout/insets và chỉ consume Locate khi kích thước map ổn định. Probe log tạm đã gỡ. Test chờ layout stable trước khi đo gesture.

## Chạy lại

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
$env:GRADLE_USER_HOME = "$env:USERPROFILE\.gradle"
.\gradlew.bat :app:assembleDebug :app:assembleDebugAndroidTest :app:testDebugUnitTest :app:lintDebug --offline --console=plain
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
& $adb install -r app/build/outputs/apk/debug/app-debug.apk
& $adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
& $adb shell am instrument -w -r -e class com.example.florea.MapInteractionTest com.example.florea.test/androidx.test.runner.AndroidJUnitRunner
```

Thiết bị đã dùng: Medium Phone emulator API 35, 1080×2400. Không dùng `connectedAndroidTest --offline` vì cache thiếu UTP; cài hai APK và chạy AndroidJUnitRunner bằng ADB. Chưa đo FPS/kiểm tra điện thoại thật hoặc API 24. Không tuyên bố phục hồi qua process death. Video demo 1–5 phút vẫn do sinh viên quay/cung cấp.

## Review local

Run app → chạm store → heart → mở Saved → Locate/Remove. Search MUJI hoặc mã E-001, thử đổi Fashion để không có kết quả, Clear, mở Legend. Zoom rồi Reset, xoay khi Saved mở và kiểm tra count/selection/filter còn nguyên. Màn hình ngang khi sheet mở có vùng map nhỏ, nhãn tổng quan còn dày; cân nhắc tinh chỉnh LOD/spacing ở Phase 4 sau review, không đổi mặt bằng.

Dừng sau Phase 3 để sinh viên review. Phase 4 polish và Phase 5 audit/video chưa thực hiện.
