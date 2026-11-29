# Floréa — Shopping Gallery

Bài giữa kỳ Phát triển phần mềm cho thiết bị di động: bản đồ trung tâm thương mại tương tác, một tầng, 180 gian hàng. Android Java + XML + một Custom Canvas View (sẽ triển khai Phase 2). Mọi vị trí, giờ, mô tả và trạng thái là dữ liệu giả lập; tên thương hiệu chỉ để minh họa.

## Tiến độ

Phase 0 hoàn thành; Phase 1 đang làm. Hiện app chạy scaffold, chưa có bản đồ tương tác. [Kế hoạch](docs/implementation-plan.md) · [Đề gốc](docs/De_thi_giua_ky_CNTN2024.md) · [Brief](docs/project-brief.md).

## Build và chạy

Mở root project trong Android Studio, Sync, chọn thiết bị/emulator API >=24 và Run `app`. Project hiện dùng compile/target SDK 37, AGP 9.4.1, Gradle Wrapper 9.6.0, Gradle daemon toolchain Java 25 theo cấu hình có sẵn; source compatibility Java 11. `local.properties` chỉ tồn tại trên máy và không commit.

PowerShell trên máy hiện tại (đường dẫn cần điều chỉnh trên máy khác):

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
$env:GRADLE_USER_HOME = "$env:USERPROFILE\.gradle"
.\gradlew.bat :app:assembleDebug --offline --console=plain
```

`--offline` dùng cache sẵn; máy mới cần mạng để Gradle tải dependencies/SDK. APK: `app/build/outputs/apk/debug/app-debug.apk`. Baseline build đã thành công ngày 29/11/2026; chưa chạy emulator/device.

## Kiến trúc và dữ liệu

[Kiến trúc ngắn](docs/technical-architecture.md): model/data JSON → ViewModel shared state → MapView/Bottom Sheet/UI. Các lớp chức năng sẽ thêm ở Phase 2–3; chưa được triển khai ở scaffold.
180 stores: Fashion 45, F&B 42, Beauty 20, Jewelry/Accessories 18, Home 25, Technology 12, Entertainment 8, Services 10. Geometry rectangle/polygon dùng cùng tọa độ cho renderer và hit-test. Xem `app/src/main/assets/data/` sau Phase 1.

## Tọa độ, hit-testing và trạng thái (thiết kế đã chốt)

`screen = world * scale + translation`; `world = (screen - translation) / scale`. Pinch giữ world point dưới focal; clamp sau transform. Hit-test rectangle/polygon chính xác trong world space; tách tap khỏi drag/pinch. Reset animate fit, không xóa filter/favorites/selection.
Selection nullable ID và favorites Set riêng với operating state. ViewModel giữ state khi xoay; Canvas và sheet cùng observe. Cache Paint/Path/RectF, không parse JSON trong onDraw, chỉ invalidate khi thay đổi. Các hành vi này sẽ được kiểm chứng Phase 2–5.

## Kiểm tra và nguồn

[Checklist và tình trạng](docs/testing-checklist.md) · [Nguồn/ảnh tham khảo](docs/references/sources.md). Không có font/icon/artwork bên thứ ba mới được đóng gói ở Phase 0. Preview sắp tạo là artifact review, không thay thế Android Canvas.

## Demo video

**PENDING — sinh viên quay và cung cấp link video 1–5 phút trước khi nộp.** Repository cần tối thiểu 5–7 commit có ý nghĩa theo đề; lịch sử đang được tạo theo từng mốc thật.

## Nhật ký AI Agent

| Ngày / phase | Agent / nhiệm vụ | File tạo/sửa | Hạn chế / lỗi | Kiểm tra thực tế / sinh viên điều chỉnh |
|---|---|---|---|---|
| 29/11/2026 — review | OpenAI Codex: đối chiếu đề/brief/references, inspect scaffold | Chưa sửa app | Build trong sandbox lần đầu không truy cập được distribution/cache | Agent đọc đề/brief, xem 8 ảnh, thử build; sinh viên yêu cầu đơn giản hóa quy trình và đa dạng geometry |
| 29/11/2026 — p0 | OpenAI Codex: xác minh build, chốt mobile scope/schema/state, Git | AGENTS.md, .gitignore, README và planning docs | Chưa test emulator, chưa có tương tác; Git ownership khác giữa sandbox/user, dùng safe.directory chỉ trong lệnh | Agent chạy assembleDebug offline thành công với cache thật; đọc nguồn AEON; chưa có xác nhận sinh viên test app |
