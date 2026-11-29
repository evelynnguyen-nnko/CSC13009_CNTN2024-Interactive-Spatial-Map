# Kiểm tra Phase 2 — 29/11/2026

Phạm vi: một Custom Canvas View vẽ trực tiếp 180 geometry từ assets revision 3 đã duyệt. Không dùng preview bitmap làm bản đồ, không thay đổi JSON mặt bằng. UI hiện chỉ có header, Reset và summary lựa chọn; chưa phải UI/sheet hoàn chỉnh của Phase 3.

## Build và unit tests

Android Studio JBR + cache Gradle thật trên máy hiện tại. Không thay đổi AGP/SDK/Gradle để xử lý lỗi truy cập cache của sandbox.

```powershell
.\gradlew.bat :app:assembleDebug :app:assembleDebugAndroidTest :app:testDebugUnitTest :app:lintDebug --offline --console=plain
```

BUILD SUCCESSFUL. 14 unit tests PASS: 9 Viewport tests và 5 HitTester tests. Kiểm tra round-trip tọa độ, focal cố định/di chuyển, fit/clamp/min/max, resize, input không hợp lệ, rectangle, polygon lõm, cạnh/biên chung và hit-test sau pan/zoom. Các test mẫu scaffold đã được thay bằng test chức năng.

Lint: 0 errors, 5 warnings. Gồm AGP mới hơn, root background overdraw, hai màu template chưa dùng, và ClickableViewAccessibility. `performClick()` thực tế được gọi trong `GestureDetector.onSingleTapUp`, không nằm trực tiếp trong `onTouchEvent`; chưa triển khai accessibility theo từng đối tượng Canvas. Không nâng AGP chỉ để xóa cảnh báo.

## Kiểm thử Android

AVD Medium_Phone, Android 15/API 35, 1080×2400. `MapInteractionTest` phát MotionEvents một/hai ngón qua chính MallMapView để đi qua GestureDetector/ScaleGestureDetector; không chỉ gọi trực tiếp phép biến đổi.

```powershell
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -r -e class com.example.florea.MapInteractionTest com.example.florea.test/androidx.test.runner.AndroidJUnitRunner
```

Kết quả cuối: **5/5 PASS**, runner `OK (5 tests)`, 91,545 giây. [Log](testing/phase-2-instrumentation.txt). Chỉ coi thành công khi cuối log có `OK (5 tests)`; exit code adb riêng lẻ không đủ.

Năm case: load đủ 180/8 và không chọn nhầm sảnh lõm UNIQLO; pinch/pan rồi tap đúng JBL E-004 và bỏ chọn; deselect trả chính xác pixels/base CLOSED; chuyển hai ngón sang một ngón và hủy Reset bằng gesture mới; Activity recreation + xoay landscape thật giữ scene/selection/zoom hợp lệ, Reset vẫn giữ selection.

Các ảnh `phase-2-fit.png`, `phase-2-zoom-selected.png`, `phase-2-landscape.png` là snapshot riêng Canvas View từ Activity đang chạy, không phải ảnh toàn màn hình hoặc mockup UI. Không dùng ảnh để thay bằng chứng gesture.

### Kiểm tra Ctrl + kéo thật trên emulator

Sinh viên ban đầu báo thấy hai điểm chạm nhưng không zoom. Agent dùng một instrumentation probe tạm, chỉ gắn OnTouchListener trả false để quan sát; không tự phát MotionEvents và không thay đổi code xử lý pinch. Sinh viên thử lại và xác nhận zoom được. Log ngày 29/11/2026 ghi nhận hai pointer từ emulator, tỷ lệ tăng từ 1,0 lên 2,9014 lần fit (15:30:41–15:30:43). Probe đã được gỡ sau chẩn đoán. Đây là xác nhận thao tác chuột qua emulator; chưa phải kiểm tra điện thoại thật, và chưa xác định chắc nguyên nhân lần thử ban đầu.

Để thử: đặt chuột trong vùng bản đồ, giữ Ctrl để hiện hai điểm chạm, giữ chuột trái rồi kéo tăng khoảng cách hai điểm để phóng to, giảm khoảng cách để thu nhỏ. Cần kéo đủ khoảng cách để Android nhận cử chỉ; ở min zoom, kéo thu nhỏ thêm sẽ không đổi hình. Tỷ lệ phần trăm ở góc Running Devices là kích thước hiển thị điện thoại trong IDE, không phải zoom của bản đồ. Hướng dẫn emulator: https://developer.android.com/studio/run/emulator#common-actions.

## Lỗi đã xử lý và giới hạn

- Test pinch ban đầu giả định mọi span đều được Android áp dụng. Điều chỉnh fixture để hai pointer nằm trong View và xét minimum span/touch slop; pure Java tests vẫn kiểm tra toán focal/min/max chính xác.
- Phát hiện tap nhanh gần nhau bị nhận thành double-tap, nuốt tap thứ hai. Tắt double-tap listener vì app chỉ dùng tap để chọn/bỏ chọn; giữ phản hồi ngay khi nhấc tay.
- Emulator từng crash SIGSEGV trong RenderThread/libhwui clip mask, kể cả test không chụp ảnh; reboot còn thiếu ActivityManager. Đã cold boot AVD, không wipe data. Rectangle dùng clipRect thay clipPath không cần thiết; hai anchor lõm vẫn clip đúng path. Chưa đủ bằng chứng để quy crash này cho một nguyên nhân driver cụ thể.
- UiAutomation/PixelCopy thử nghiệm cho ảnh lỗi hoặc crash; thay bằng snapshot Canvas View để kiểm tra hình vẽ, không tắt hardware acceleration của app để làm test pass.
- Gradle connectedDebugAndroidTest offline thiếu UTP gradle-work-action trong cache; chạy cùng test APK bằng adb runner. Lint ban đầu cần tải tool dependencies, lần chạy cuối dùng cache offline.
- Chưa đo FPS/benchmark hoặc kiểm tra cảm giác hai ngón trên điện thoại thật. Cần sinh viên review pan/pinch/nhãn/chọn nhanh/Reset ở dọc và ngang. Chưa kiểm tra favorites/filter/sheet vì thuộc Phase 3; chưa có video nộp bài.
