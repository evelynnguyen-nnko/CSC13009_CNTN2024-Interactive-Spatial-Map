# Onni — Bản đồ tương tác trung tâm thương mại

| MSSV | Họ tên |
|---|---|
| 24120114 | Nguyễn Ngọc Kiều Oanh |

Bài thi giữa kỳ học phần **Phát triển phần mềm cho thiết bị di động** (CSC13009). Ứng dụng Android hiển thị sơ đồ một tầng của trung tâm thương mại Onni với 180 gian hàng, vẽ hoàn toàn trên một Canvas duy nhất.

- Đề tài: số 3, sơ đồ gian hàng trung tâm thương mại.
- Công nghệ: Android native, Java + XML, một Custom View. `minSdk` 24.
- Dữ liệu: giả lập. Vị trí, giờ mở cửa, mô tả và trạng thái đều là dữ liệu mock; tên thương hiệu và logo chỉ để minh họa.

## 1. Mô tả đề tài

Người dùng xem sơ đồ mặt bằng, kéo và phóng to để quan sát, chạm vào từng gian để xem thông tin, lưu gian yêu thích, tìm kiếm và lọc theo ngành hàng.

**Quy mô và bố cục**

- 180 gian hàng thuộc 8 ngành hàng: Fashion & Sports 45, Food & Beverage 42, Home & Lifestyle 25, Beauty & Wellness 20, Jewelry & Accessories 18, Technology 12, Services & Specialty 10, Entertainment 8.
- Sáu khu A–F (North Arcade, West Mews, Garden Court, East Gallery, South Gallery, Dining Terrace), có hành lang, Garden Court và khu ẩm thực. Năm gian lớn (UNIQLO, H&M, CGV, MUJI, KOHNAN) đặt ở các đầu tuyến. Các gian cùng ngành hàng được gom thành cụm.
- 9 lối vào, 4 nhà vệ sinh, 3 ATM và 1 quầy thông tin nằm trên hành lang, các tiện ích đặt sát tường gian hàng.

**Trạng thái trực quan**

| Trạng thái | Biểu diễn |
|---|---|
| Open (144 gian) | Chấm đặc |
| Closed (24 gian) | Vòng tròn có gạch ngang |
| Unavailable (12 gian) | Dấu gạch chéo |
| Đang chọn | Viền xanh đậm kèm viền vàng nhạt bên ngoài |
| Đã lưu | Biểu tượng trái tim |
| Ngoài bộ lọc | Làm mờ |
| Chuột đang rê qua | Viền vàng |

**Chức năng**

- Pan có giới hạn biên. Pinch-to-Zoom quanh tâm hai ngón, giới hạn từ mức vừa màn hình đến 12 lần.
- Chạm để chọn hoặc bỏ chọn. Gian đang chọn có viền nổi bật; bỏ chọn thì về đúng giao diện cũ.
- Tìm kiếm theo tên gian, lọc theo 8 ngành hàng; có thông báo khi không có kết quả và nút xóa điều kiện.
- Bảng chú thích (Legend), Reset View có hiệu ứng chuyển động mượt (chỉ đổi góc nhìn).
- Bottom Sheet thu gọn/mở rộng: thông tin tóm tắt hoặc chi tiết, danh sách kết quả, danh sách đã lưu; Locate để định vị và Remove để xóa; đồng bộ hai chiều với Canvas.
- Hiển thị theo ba mức, giống ứng dụng bản đồ: logo thương hiệu khi đủ chỗ (104 gian), huy hiệu tròn theo ngành hàng (mỗi ngành một màu và một biểu tượng) khi chưa đủ chỗ cho logo, và chỉ một chấm tròn khi gian quá nhỏ. Gian chưa có logo hiện tên thương hiệu khi đủ rộng. Icon tiện ích hiện khi zoom gần.
- Giao diện dọc và ngang; trạng thái được giữ khi xoay màn hình.

## 2. Hướng dẫn chạy

Yêu cầu: Android Studio (kèm JBR), Android SDK, emulator hoặc thiết bị Android API 24 trở lên. Lần đầu cần mạng để Gradle tải thư viện.

**Android Studio:** mở thư mục dự án, chờ Gradle Sync, chọn thiết bị và chạy cấu hình `app`.

**Dòng lệnh (PowerShell):**

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
```

APK nằm ở `app/build/outputs/apk/debug/app-debug.apk`. Test Android chạy trên thiết bị đang kết nối:

```powershell
.\gradlew.bat :app:assembleDebugAndroidTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -e class com.example.florea.MapInteractionTest com.example.florea.test/androidx.test.runner.AndroidJUnitRunner
```

**Thao tác trên emulator:** giữ **Ctrl** để hiện hai điểm chạm, giữ chuột trái và kéo ra xa để phóng to, kéo lại gần để thu nhỏ. Kéo một ngón để di chuyển. Rê chuột lên gian để thấy viền vàng.

**Tạo lại dữ liệu (không bắt buộc, không cần để build):** `pip install -r tools/requirements.txt`, rồi `python tools/generate_mall.py` và `python tools/validate_mall.py`.

## 3. Kiến trúc mã nguồn

```
app/src/main/java/com/example/florea/
├── MainActivity.java      Gắn UI với ViewModel, sheet, tìm kiếm, chip, Legend
├── data/                  MallRepository (JSON), BrandAssets (logo)
├── model/                 MallData, Store, MapShape (bất biến)
├── state/                 MapState (hành động và snapshot), MapViewModel
├── map/                   MallMapView (Canvas + gesture), MapRenderer,
│                          Viewport, HitTester, LabelPolicy
└── ui/                    SheetAdapter, LegendDialog, WordmarkView,
                           FacilityIcons, Typography
```

Luồng dữ liệu: `MallRepository` đọc JSON (luồng nền) → model bất biến → `MapState` nhận hành động, xuất `Snapshot` → `MapViewModel` (LiveData) → `MallMapView`/`MapRenderer` và các thành phần giao diện native cùng quan sát một snapshot. `Viewport`, `HitTester` và `LabelPolicy` là Java thuần nên kiểm thử được bằng unit test. Không dùng View riêng cho từng gian hàng. Chi tiết trong [kiến trúc kỹ thuật](docs/technical-architecture.md).

## 4. Tổ chức dữ liệu

Bốn tệp JSON trong `app/src/main/assets/data/`, đọc một lần khi khởi động:

| Tệp | Nội dung |
|---|---|
| `mall_layout.json` | Kích thước thế giới 3000×1280, đường viền, hành lang, Garden Court, danh mục và màu |
| `stores.json` | 180 gian: id, tên, ngành hàng, khu, trạng thái, giờ mở cửa, mô tả, hình học, điểm đặt nhãn |
| `zones.json` | Sáu khu A–F |
| `facilities.json` | Lối vào, nhà vệ sinh, ATM, quầy thông tin |

Hình học của gian là hình chữ nhật hoặc đa giác (tối đa 31 đỉnh), dùng chung một nguồn cho cả vẽ và hit-testing. Logo là PNG trong `assets/brand_logos/` (tra qua `brand_logos.json`). Dữ liệu được sinh và kiểm tra bằng các script Python trong `tools/`, nằm ngoài ứng dụng.

## 5. Công thức chuyển đổi tọa độ

```
screen = world * scale + translation
world  = (screen - translation) / scale
```

- `scale` nằm trong khoảng `[fit, 12 × fit]`; `fit` là mức bản đồ vừa vùng nhìn thấy kèm padding 16dp.
- Pan: cộng độ dịch vào `translation` rồi kẹp biên. Trục nhỏ hơn vùng nhìn thì căn giữa; trục lớn hơn thì mép bản đồ không vượt vào trong mép vùng nhìn, nên không thể kéo bản đồ ra khỏi màn hình.
- Pinch: lấy điểm thế giới `w` dưới tâm hai ngón cũ, tính `scale` mới bằng tỷ lệ khoảng cách hai ngón, rồi đặt `translation` sao cho `w` nằm dưới tâm mới; sau đó kẹp. Cách này giữ điểm dưới tâm hai ngón cố định.
- Mọi tọa độ dùng hệ tọa độ cục bộ của `MallMapView`, nên vẫn đúng khi Bottom Sheet hoặc bàn phím làm đổi kích thước vùng bản đồ.

## 6. Phương pháp hit-testing

1. Đổi điểm chạm từ màn hình sang tọa độ thế giới bằng công thức nghịch đảo ở trên (đã tính cả zoom và pan).
2. Với từng gian, kiểm tra điểm có nằm trong **hình học thật**: hình chữ nhật dùng so sánh biên; đa giác (kể cả lõm) dùng kiểm tra điểm trên cạnh rồi ray casting.
3. Điểm trên biên chung của hai gian chọn gian có id nhỏ hơn; dung sai chỉ 1e-6 đơn vị thế giới cho sai số làm tròn, không mở rộng vùng chạm sang gian bên cạnh.
4. Gian nằm ngoài bộ lọc không nhận chạm. Chạm sau khi kéo hoặc pinch bị bỏ qua để không chọn nhầm.

Vì phép kiểm tra thực hiện trong tọa độ thế giới nên kết quả vẫn đúng sau khi Pan hoặc Zoom và khi chạm gần biên gian.

## 7. Quản lý trạng thái

- `MapState` giữ selection, favorites, truy vấn, ngành hàng và chế độ Bottom Sheet. Mỗi hành động tạo ra một `Snapshot` bất biến; Canvas, chip, bộ đếm và sheet cùng quan sát snapshot này nên luôn nhất quán.
- Selection và favorites tách khỏi trạng thái vận hành (Open, Closed, Unavailable), nên chọn hoặc bỏ chọn không làm đổi trạng thái gốc của gian.
- Tìm kiếm kết hợp AND với ngành hàng. Nếu bộ lọc loại gian đang chọn thì bỏ chọn nhưng giữ danh sách yêu thích. Locate một gian ngoài bộ lọc sẽ xóa điều kiện và báo bằng Snackbar. Reset chỉ đổi góc nhìn.
- `MapViewModel` sống qua xoay màn hình và giữ dữ liệu, snapshot và viewport (zoom tương đối và tâm thế giới). Không khóa hướng màn hình. Trạng thái không được lưu khi hệ thống hủy tiến trình.

## 8. Tối ưu hiệu năng

- Dựng sẵn `Path`, `Paint`, `RectF`, `FontMetrics`, độ rộng chữ và dòng nhãn; `onDraw` không tạo đối tượng nặng, không đọc tệp, không giải mã ảnh.
- JSON và logo được đọc và giải mã một lần trên luồng nền. Một bộ nhớ đệm bitmap duy nhất dùng chung cho Canvas, Bottom Sheet, Search Results và Saved (104 logo, khoảng 7,7 MiB).
- Bỏ qua các gian ngoài vùng nhìn. Logo, huy hiệu và chấm chọn theo diện tích chỗ trống của từng gian ở mức zoom hiện tại.
- Chỉ gọi `invalidate()` khi viewport, selection, hover hoặc trạng thái thay đổi; đứng yên thì không vẽ lại.
- Chưa đo khung hình mỗi giây (FPS) và chưa thử trên thiết bị thật.

## 9. Kiểm thử

- Unit test JVM (30 test): `Viewport` (chuyển đổi tọa độ, kẹp biên, zoom quanh tâm), `HitTester` (hình chữ nhật, đa giác lõm, biên chung), `MapState` (chọn, lọc, yêu thích, Locate) và `LabelPolicy` (chọn logo, huy hiệu hoặc chấm).
- Test Android (17 test, `MapInteractionTest`) trên emulator Medium Phone API 35: pan, pinch, chạm sau pan/zoom, chọn và bỏ chọn kể cả gian Closed/Unavailable, tìm kiếm và lọc, yêu thích và Locate hai chiều, Reset View giữ trạng thái, xoay màn hình, bàn phím và Legend, logo dùng chung bộ nhớ đệm, hover chuột, chu trình lặp pan/pinch/tap/lọc/Reset.
- Công cụ dữ liệu: `validate_mall.py` kiểm tra 180 gian, không chồng lấn, mặt tiền và liên thông lối đi; 10 test Python; `validate_brand_assets.py` kiểm tra bộ logo.
- Lint: 0 lỗi, 6 cảnh báo (phiên bản thư viện mới hơn, `notifyDataSetChanged`, overdraw, `performClick`).
- Giới hạn: pinch và hover được kiểm tra bằng sự kiện giả lập; chưa thử trên thiết bị thật hoặc API 24.

## 10. Video minh họa

**Đường dẫn video (1–5 phút):** [Xem video minh họa trên Google Drive](https://drive.google.com/file/d/14jtO7SmH7xuGYuf8UQK-U3ksHve3jaCn/view?usp=sharing)

## 11. Tài nguyên bên thứ ba

- Phông chữ: Cormorant Garamond và Be Vietnam Pro (SIL OFL).
- Biểu tượng: Lucide và Lucide Lab (ISC).
- Logo thương hiệu: PNG đóng gói cục bộ, dùng để minh họa; nguồn và giấy phép từng logo ở [docs/references/brand-asset-sources.md](docs/references/brand-asset-sources.md). Các nguồn tham khảo bố cục ở [docs/references/sources.md](docs/references/sources.md). Kế hoạch và quy trình làm việc ở [docs/project-plan.md](docs/project-plan.md).

## 12. Nhật ký sử dụng AI Agent

| STT | Công cụ AI | Nội dung Prompt | Hạng mục sử dụng |
|---|---|---|---|
| 1 | Codex | Đọc đề thi và tài liệu tham khảo, rà soát project Android có sẵn, rồi đề xuất phạm vi tập trung vào kiến thức di động (Canvas, gesture, tọa độ, state), bỏ backend và các tính năng ngoài đề. Sau khi nhận đề xuất, tôi yêu cầu rút gọn quy trình và đa dạng hóa hình học các gian | Phân tích yêu cầu, chốt phạm vi |
| 2 | Codex | Đề xuất kiến trúc: tách dữ liệu, trạng thái và lớp vẽ; schema JSON cho gian hàng, khu và tiện ích; quy ước tọa độ. Tôi đọc lại và đối chiếu từng mục với mục 3 của đề trước khi chấp nhận | Thiết kế kiến trúc và dữ liệu |
| 3 | Codex | Tạo bộ dữ liệu 180 gian (tên, ngành hàng, trạng thái, giờ mở cửa, mô tả) và script sinh mặt bằng cùng script kiểm tra. Tôi xem ảnh xuất ra, đối chiếu số lượng ngành hàng và trạng thái, và chạy lại validator | Sinh dữ liệu giả lập, công cụ kiểm tra |
| 4 | Codex | Dựng mặt bằng bằng hình học thật dựa trên các sơ đồ trung tâm thương mại tham khảo. Hai bản đầu bị tôi loại vì đa giác méo, lối đi không hợp lý; yêu cầu làm lại cho ngay ngắn hơn. Cuối cùng tôi chọn một mẫu sơ đồ thực tế làm nền hình học và giữ nguyên dữ liệu gian | Thiết kế bố cục, vòng lặp chỉnh sửa |
| 5 | Codex | Viết lớp Canvas: chuyển đổi tọa độ, Pan có kẹp biên, Pinch-to-Zoom quanh tâm hai ngón, hit-testing trên hình học thật (hình chữ nhật và đa giác lõm). Kèm unit test JVM cho phần tính toán | Canvas, tọa độ, gesture |
| 6 | Codex | Sửa lỗi pinch: không thu nhỏ về hết mức fit vì `ScaleGestureDetector` ngừng gọi lại khi hai ngón gần nhau. Tôi tự thao tác bằng Ctrl và chuột trên emulator để xác nhận lỗi, sau đó đối chiếu test hồi quy với hành vi thật. Cũng sửa tap nhanh bị listener double-tap nuốt | Debug gesture |
| 7 | Codex | Làm UI và quản lý trạng thái theo đề: tìm kiếm, lọc, favorites, Legend, Bottom Sheet, Locate, Reset View, giữ trạng thái khi xoay. Tôi đối chiếu với các ảnh phác thảo giao diện đã chuẩn bị | Chức năng UI, state, Bottom Sheet |
| 8 | Codex | Gỡ lỗi bố cục khi bàn phím và Bottom Sheet làm đổi kích thước vùng bản đồ (zoom lệch, Locate chạy khi layout chưa ổn định). Tôi kiểm tra lại bằng test Android và thao tác trực tiếp | Debug layout và đồng bộ |
| 9 | Codex | Gom các gian cùng ngành hàng thành cụm chức năng trên đúng 180 vị trí cũ; giữ nguyên ranh giới, hành lang, khu A–F và vị trí 5 gian lớn. Tôi so lại số lượng, vị trí gian lớn và xem ảnh kết quả | Tinh chỉnh dữ liệu |
| 10 | Codex | Hoàn thiện giao diện: phông chữ, bộ icon Lucide, logo thương hiệu lưu cục bộ, nhãn theo mức zoom, panel bên ở chế độ ngang, viền chọn và hover chuột. Tôi xem ảnh chụp trên emulator, báo các chỗ chưa ổn (căn lề Legend, số trên nút Saved bị cắt, WC đặt giữa lối đi) và yêu cầu sửa | Thiết kế giao diện, tài nguyên |
| 11 | Codex | Tìm nguyên nhân khi app crash lúc khởi động và khi chạy test: cú pháp SVG của icon, bộ nhớ đệm logo vượt ngưỡng, lỗi native khi vẽ chữ trong vùng cắt đa giác. Tôi kiểm tra logcat, khởi động lại emulator và chạy lại toàn bộ test | Debug, ổn định |
| 12 | Codex | Đối chiếu từng mục của đề (yêu cầu chức năng, kỹ thuật, danh mục kiểm tra) với mã nguồn; bổ sung test cho gian Closed/Unavailable và chu trình thao tác lặp; rà soát `onDraw` không tạo đối tượng nặng | Kiểm thử, rà soát cuối |
| 13 | Codex | Thêm huy hiệu tròn theo ngành hàng (màu và biểu tượng riêng) cho gian chưa đủ chỗ hiện logo, chấm tròn cho gian nhỏ hơn; bỏ tên khi đã có logo và bỏ mã gian khỏi giao diện; bổ sung tài liệu kế hoạch dự án. Tôi xem ảnh ở nhiều mức zoom, báo icon hơi to và yêu cầu thu nhỏ | Tinh chỉnh hiển thị bản đồ |
| 14 | Codex | Nới giới hạn zoom từ 8 lên 12 lần fit nhưng vẫn giữ giới hạn trên và dưới theo đề; đổi tên thương hiệu thành Onni với dấu chấm chữ i cách điệu hình chiếc lá; dọn tài liệu nội bộ khỏi repo | Tinh chỉnh cuối |

**Cách kiểm soát kết quả AI:** mọi đề xuất được đối chiếu với đề thi trước khi dùng; mã được build, chạy unit test và test Android trên emulator, đồng thời xem ảnh chụp màn hình để kiểm tra giao diện. Lỗi do AI tạo ra (gesture, layout, crash) được ghi lại và sửa theo nguyên nhân thực tế, không loại bỏ hay làm yếu test. Các giới hạn còn lại: chưa đo FPS, chưa thử trên thiết bị thật, video do tôi tự quay.
