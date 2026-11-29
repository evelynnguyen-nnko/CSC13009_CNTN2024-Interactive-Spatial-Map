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
- Lượt xác minh gần nhất: 30 unit test chạy mới đạt; đủ 17 ca Android đạt qua hai lượt. Lượt đầu có một ca recreate lỗi lifecycle và bị ngắt trước khi hoàn tất; 8 ca gặp lỗi hoặc chưa hoàn tất được chạy lại và đạt.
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
| 1 | ChatGPT | Phân tích đề thi, đề xuất hướng triển khai và giải thích các kỹ thuật Canvas, Pan, Zoom, Hit-testing và quản lý trạng thái. | Phân tích yêu cầu, tìm hiểu kỹ thuật |
| 2 | ChatGPT | Đánh giá và điều chỉnh mặt bằng, bố cục giao diện, cách hiển thị gian hàng, logo và icon dựa trên các mẫu tham khảo, đảm bảo phù hợp với yêu cầu đề bài. | Thiết kế bản đồ và UI/UX |
| 3 | ChatGPT | Phân tích lỗi đồ họa trên Emulator và đề xuất phương án khắc phục, kiểm thử lại ứng dụng. | Debug và kiểm thử |
| 4 | ChatGPT | Xây dựng kịch bản video demo, checklist kiểm thử và rà soát nội dung cần chuẩn bị khi nộp bài theo rubric. | Video demo và hoàn thiện bài nộp |
| 5 | Codex | Đọc đề, draft và project hiện có; đề xuất phạm vi ưu tiên kiến thức mobile, tránh quy trình phức tạp. Giữ Java/XML, một Canvas và tách dữ liệu, trạng thái, lớp vẽ để đối chiếu với yêu cầu môn học. | Phân tích yêu cầu; kế hoạch; kiến trúc ứng dụng |
| 6 | Codex | Tạo 180 gian thuộc 8 ngành hàng, kiểm tra dữ liệu và xuất preview. Chỉnh bố cục quá đều, gian méo và hành lang bất hợp lý dựa trên các mẫu mall; chuyển sang Katy Mills, rồi gom cụm chức năng mà giữ nguyên ranh gian, A–F và 5 anchor. | JSON; mặt bằng; phân bổ tenant; công cụ sinh và kiểm tra dữ liệu |
| 7 | Codex | Xây dựng chuyển đổi tọa độ, Pan có biên, Pinch đúng tâm và hit-testing theo hình thật sau biến đổi. Kiểm tra thao tác trên emulator, sửa lỗi tap nhanh và không thu nhỏ hết về fit; điều chỉnh giới hạn zoom theo yêu cầu hiển thị. | `Viewport`, `HitTester`, `MallMapView`; tương tác Canvas |
| 8 | Codex | Dựa trên draft UI, làm Search/Filter, Legend, yêu thích và Bottom Sheet đồng bộ với Canvas; Reset giữ trạng thái, Locate/Remove cập nhật đúng. Xử lý thay đổi vùng map do bàn phím/sheet; kiểm tra xoay bằng nút emulator và cuộn panel ngang tới Locate. | `MapState`, `MapViewModel`, `MainActivity`, `SheetAdapter`; layout dọc/ngang |
| 9 | Codex | Hoàn thiện nhận diện Onni, font, Lucide và logo local có nguồn, dùng tên khi thiếu logo. Điều chỉnh logo–huy hiệu–chấm theo zoom, tên gian, viền chọn và hover; sửa kích thước huy hiệu, mã gian, Legend, bộ đếm Saved và vị trí tiện ích theo phản hồi giao diện. | Typography; icon/logo; `WordmarkView`, `LabelPolicy`, `MapRenderer`, `CategoryBadges`, `LegendDialog` |
| 10 | Codex | Đối chiếu chức năng với đề, phân tích log để sửa lỗi icon, crash Canvas, vùng cắt chữ và cache logo. Tái sử dụng đồ họa, không đọc file/giải mã ảnh trong `onDraw`; chạy build, lint, unit/Android test và các chu trình thao tác lặp, báo rõ giới hạn kiểm tra, không làm yếu test. | Debug; `BrandAssets`; hiệu năng; kiểm thử tọa độ, trạng thái và hồi quy Android |
| 11 | Codex | Rà hồ sơ nộp theo đề; cập nhật hướng dẫn chạy, kiến trúc, cách tổ chức dữ liệu, tọa độ, kết quả kiểm thử và link video. Ghi nguồn tài nguyên, giữ tài liệu cần thiết và loại cache, ref, preview, bản nháp khỏi hồ sơ. | README; tài liệu kỹ thuật và nguồn tham khảo; chuẩn bị hồ sơ nộp |
