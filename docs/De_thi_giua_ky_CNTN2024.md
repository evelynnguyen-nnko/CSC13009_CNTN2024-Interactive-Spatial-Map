# ĐỀ THI GIỮA KỲ

## HỌC PHẦN: PHÁT TRIỂN PHẦN MỀM CHO THIẾT BỊ DI ĐỘNG

| | |
|---|---|
| **Chủ đề** | Ứng dụng bản đồ/sơ đồ tương tác (Interactive Spatial Map) |
| **Hình thức** | Bài làm cá nhân |
| **Thời gian thực hiện** | 01 tuần |
| **Phạm vi dữ liệu** | Sử dụng dữ liệu giả lập (Mock Data); không bắt buộc tích hợp API hoặc cơ sở dữ liệu. |

## 1. Nội dung bài thi

Sinh viên xây dựng ứng dụng di động có màn hình chính là bản đồ hoặc sơ đồ được tự vẽ trên Canvas. Ứng dụng cho phép người dùng di chuyển, phóng to, thu nhỏ và chạm vào từng đối tượng để xem thông tin hoặc thực hiện thao tác.

Sinh viên chọn 01 trong 05 đề tài sau:

1. **Sơ đồ chỗ ngồi Concert/Sân vận động:** Chia theo các khu vực Standing, VIP, Standard; hiển thị trạng thái vị trí như trống, đã đặt, đang chọn và bị khóa.
2. **Sơ đồ phòng chiếu rạp phim:** Gồm màn hình, lối đi, ghế thường, ghế VIP, ghế đôi và trạng thái đặt vé.
3. **Sơ đồ gian hàng trung tâm thương mại:** Phân loại gian hàng theo khu vực; cho phép xem thông tin, đánh dấu yêu thích hoặc thêm vào lộ trình tham quan.
4. **Sơ đồ phòng hội nghị/triển lãm:** Gồm hội trường, phòng họp, gian hàng; hiển thị trạng thái và cho phép đăng ký tham dự mẫu.
5. **Sơ đồ phòng học trong khuôn viên trường đại học:** Gồm tòa nhà, phòng học, phòng Lab, thư viện; hiển thị trạng thái phòng và lịch sử sử dụng hoặc đặt phòng mẫu.

## 2. Yêu cầu chức năng

### 2.1. Bản đồ tương tác

- **Quy mô và bố cục:** Hiển thị từ 50 đến 250 đối tượng trên một Canvas. Các đối tượng được bố trí theo khu vực, có lối đi hoặc khoảng phân cách và có nhãn phân khu rõ ràng. Sơ đồ phải bảo đảm người dùng có thể nhận biết cấu trúc tổng thể ở mức thu phóng mặc định.
- **Trạng thái đối tượng:** Mỗi đối tượng có ít nhất 03 trạng thái trực quan phù hợp với đề tài, ví dụ: trống, đang chọn, đã đặt hoặc không khả dụng. Các trạng thái phải được phân biệt rõ bằng màu sắc, hình dạng, đường viền, biểu tượng hoặc độ trong suốt.
- **Pan - Di chuyển:** Người dùng kéo một ngón tay để di chuyển sơ đồ theo các hướng. Phạm vi dịch chuyển phải được giới hạn để sơ đồ không bị kéo hoàn toàn ra khỏi màn hình.
- **Pinch-to-Zoom - Phóng to/thu nhỏ:** Người dùng sử dụng hai ngón tay để thay đổi tỷ lệ hiển thị. Việc thu phóng phải diễn ra quanh tâm của hai ngón tay, chuyển động liên tục và có giới hạn tỷ lệ tối thiểu, tối đa phù hợp.
- **Tap/Hit-testing - Chạm chọn:** Người dùng có thể chạm chính xác vào từng đối tượng để chọn, bỏ chọn hoặc xem thông tin. Kết quả hit-testing phải đúng sau khi sơ đồ đã được Pan hoặc Zoom và khi chạm gần biên đối tượng.
- **Phản hồi trực quan:** Đối tượng đang được chọn phải có biểu hiện trực quan rõ ràng. Khi bỏ chọn, đối tượng trở về đúng trạng thái trước đó; không làm thay đổi trạng thái của các đối tượng khác ngoài ý muốn.

### 2.2. Công cụ hỗ trợ

- **Bảng chú thích (Legend):** Giải thích đầy đủ màu sắc, ký hiệu và trạng thái được sử dụng. Bảng chú thích phải dễ truy cập nhưng không che khuất đáng kể vùng bản đồ.
- **Bộ lọc hoặc tìm kiếm:** Cho phép lọc theo ít nhất một tiêu chí như khu vực, loại đối tượng hoặc trạng thái. Khi áp dụng bộ lọc, các đối tượng không phù hợp được làm mờ hoặc ẩn; trạng thái lựa chọn hiện có phải được xử lý nhất quán.
- **Kết quả lọc/tìm kiếm:** Người dùng phải nhận biết được điều kiện đang áp dụng và có thể xóa điều kiện để trở về trạng thái hiển thị đầy đủ. Nếu không có kết quả phù hợp, ứng dụng cần hiển thị thông báo rõ ràng.
- **Reset View:** Đưa sơ đồ về vị trí và tỷ lệ mặc định bằng hiệu ứng chuyển động mượt. Chức năng này chỉ đặt lại góc nhìn, không tự động xóa bộ lọc hoặc danh sách đối tượng đang chọn, trừ khi ứng dụng có thông báo rõ cho người dùng.

### 2.3. Expandable Bottom Sheet

- **Trạng thái thu gọn:** Hiển thị thông tin tóm tắt về đối tượng đang được chọn hoặc danh sách lựa chọn, chẳng hạn tên/mã đối tượng, trạng thái, số lượng mục đã chọn hoặc tổng giá trị giả lập.
- **Trạng thái mở rộng:** Hiển thị thông tin chi tiết hoặc danh sách các đối tượng đã chọn. Nội dung phải có thể cuộn khi vượt quá vùng hiển thị và không che phủ hoàn toàn khu vực tương tác chính.
- **Thao tác trên Bottom Sheet:** Người dùng có thể chọn một mục để định vị hoặc làm nổi bật đối tượng tương ứng trên Canvas; với danh sách lựa chọn, cho phép xóa từng mục khi phù hợp với đề tài.
- **Đồng bộ hai chiều:** Chọn hoặc bỏ chọn trên Canvas phải cập nhật Bottom Sheet ngay lập tức. Thao tác xóa, chọn hoặc thay đổi mục trong Bottom Sheet phải cập nhật đúng trạng thái trên Canvas.
- **Tính nhất quán:** Bottom Sheet phải phản ánh đúng kết quả sau khi lọc, Reset View hoặc xoay màn hình; không xuất hiện mục trùng lặp hoặc thông tin không còn phù hợp với trạng thái hiện tại.

## 3. Yêu cầu kỹ thuật bắt buộc

### 3.1. Vẽ bằng Canvas

- Toàn bộ sơ đồ phải được vẽ trên một bề mặt Canvas duy nhất.
- Không tạo 50–250 Button, View, Widget hoặc thành phần giao diện riêng lẻ để thay thế các đối tượng.
- Dữ liệu đối tượng phải được quản lý độc lập với lớp vẽ.
- Có thể sử dụng Custom View/Canvas trên Android, CustomPainter trên Flutter hoặc công nghệ tương đương được giảng viên chấp thuận.

### 3.2. Chuyển đổi tọa độ

Xử lý chính xác phép chuyển đổi giữa tọa độ màn hình (Screen Coordinates) và tọa độ bản đồ (World/Canvas Coordinates), có xét tỷ lệ thu phóng và độ dịch chuyển để bảo đảm hit-testing chính xác.

### 3.3. Quản lý trạng thái

- Tách biệt dữ liệu, trạng thái và lớp vẽ giao diện.
- Canvas, bộ lọc và Bottom Sheet sử dụng nguồn dữ liệu thống nhất hoặc được đồng bộ chính xác.
- Không làm mất danh sách đối tượng đang chọn khi xoay màn hình.
- Giao diện hoạt động ổn định ở cả chế độ dọc và ngang.

### 3.4. Hiệu năng

- Không khởi tạo lặp lại các đối tượng đồ họa nặng trong onDraw() hoặc paint().
- Tái sử dụng Paint, Path, Rect và dữ liệu hình học khi có thể.
- Chỉ vẽ lại khi dữ liệu hoặc trạng thái hiển thị thay đổi.
- Pan, Zoom và thao tác chọn phải phản hồi mượt, không giật hình rõ rệt.

## 4. Quy định sử dụng AI

Sinh viên được phép sử dụng AI Agent để hỗ trợ lập trình, bao gồm phân tích yêu cầu, đề xuất kiến trúc, sinh hoặc chỉnh sửa mã nguồn, hỗ trợ debug, viết kiểm thử và giải thích lỗi.

Sinh viên phải:

- Chịu trách nhiệm về toàn bộ mã nguồn đã nộp và hiểu rõ phần mã đã sử dụng.
- Kiểm tra, điều chỉnh kết quả do AI đề xuất.
- Ghi lại quá trình sử dụng AI Agent trong README.md.
- Tuân thủ quy định học thuật của học phần và nhà trường.

## 5. Yêu cầu nộp bài

### 5.1. GitHub Repository và mã nguồn

- Dự án phải biên dịch và chạy được.
- Cấu trúc thư mục, tên lớp và tên biến rõ ràng.
- Không nộp các tệp sinh tự động hoặc dữ liệu không cần thiết.

### 5.2. Lịch sử Git

- Có tối thiểu 05–07 commit có ý nghĩa, phân bổ trong thời gian thực hiện.
- Thông điệp commit thể hiện rõ nội dung thay đổi.
- Không chấp nhận toàn bộ bài làm được đưa lên trong một hoặc hai commit vào cuối thời hạn.

### 5.3. Video minh họa

Video dài 01–05 phút, thể hiện: Pan, Pinch-to-Zoom, chọn/bỏ chọn đối tượng, bộ lọc hoặc tìm kiếm, Bottom Sheet, đồng bộ trạng thái, Reset View và giữ trạng thái khi xoay màn hình.

### 5.4. README.md

README.md phải trình bày: mô tả đề tài; hướng dẫn chạy; kiến trúc mã nguồn; cách tổ chức dữ liệu; công thức chuyển đổi tọa độ; phương pháp hit-testing; quản lý trạng thái; tối ưu hiệu năng; đường dẫn video; và Nhật ký sử dụng AI Agent.

### 5.5. Nhật ký sử dụng AI

Ghi rõ AI Agent đã sử dụng, nhiệm vụ giao cho Agent, phần mã được sinh hoặc chỉnh sửa, lỗi hoặc hạn chế của kết quả và cách sinh viên kiểm tra, điều chỉnh.

## 6. Thang điểm đánh giá

Tổng điểm: 10,0 điểm.

| STT | Hạng mục | Tỷ trọng | Tiêu chí |
|---|---|---|---|
| 1 | **Canvas, bố cục và hiệu năng** | **25%** | Vẽ đủ 150–250 đối tượng trên một Canvas; bố cục hợp lý, có phân khu, lối đi và nhãn; trạng thái trực quan rõ ràng; tối ưu tài nguyên đồ họa; thao tác mượt. |
| 2 | **Tương tác và xử lý tọa độ** | **25%** | Pan có giới hạn biên; Pinch-to-Zoom đúng tâm điểm và có giới hạn; chuyển đổi tọa độ chính xác; hit-testing chính xác sau Pan/Zoom. |
| 3 | **Chức năng và trải nghiệm người dùng** | **20%** | Có bảng chú thích; bộ lọc hoặc tìm kiếm; Reset View; Bottom Sheet thu gọn/mở rộng; đồng bộ hai chiều với Canvas. |
| 4 | **Kiến trúc và quản lý trạng thái** | **15%** | Tách biệt dữ liệu, trạng thái và lớp vẽ; tổ chức mã nguồn rõ ràng; giữ trạng thái khi xoay màn hình; giao diện hoạt động ở chế độ dọc và ngang. |
| 5 | **Chất lượng mã nguồn và độ ổn định** | **10%** | Mã nguồn rõ ràng, hạn chế lặp; xử lý trường hợp biên; không có lỗi nghiêm trọng trong các luồng chính. |
| 6 | **Hồ sơ và quy trình nộp bài** | **5%** | Lịch sử Git hợp lệ; video thể hiện đầy đủ chức năng; README.md và Nhật ký sử dụng AI Agent đầy đủ. |

## 7. Quy định chấm điểm

- Chức năng không chạy hoặc không thể kiểm tra sẽ không được tính điểm.
- Nếu không sử dụng Canvas đúng yêu cầu, điểm mục Canvas, bố cục và hiệu năng tối đa là 5/25 điểm.
- Nếu hit-testing chỉ đúng ở trạng thái mặc định nhưng sai sau Pan hoặc Zoom, phần hit-testing không được tính điểm.
- Nếu ứng dụng không thể biên dịch hoặc khởi chạy, giảng viên chỉ chấm các phần có thể xác minh; tổng điểm tối đa là 5,0/10,0.
- Chức năng bổ sung không thay thế các yêu cầu bắt buộc.
- Các trường hợp sao chép mã nguồn hoặc vi phạm học thuật được xử lý theo quy định của học phần và nhà trường.

## 8. Danh mục kiểm tra trước khi nộp

- [ ] Có từ 50 đến 250 đối tượng trên một Canvas.
- [ ] Có ít nhất 03 trạng thái trực quan.
- [ ] Pan và Pinch-to-Zoom hoạt động đúng.
- [ ] Hit-testing chính xác sau Pan và Zoom.
- [ ] Có bảng chú thích và bộ lọc hoặc tìm kiếm.
- [ ] Có chức năng Reset View.
- [ ] Bottom Sheet đồng bộ hai chiều với Canvas.
- [ ] Giữ trạng thái khi xoay màn hình.
- [ ] Giao diện hoạt động ở chế độ dọc và ngang.
- [ ] Ứng dụng ổn định trong các luồng chính.
- [ ] Repository có ít nhất 05–07 commit có ý nghĩa.
- [ ] Có video minh họa dài 01–05 phút.
- [ ] README.md và Nhật ký sử dụng AI Agent đầy đủ.
- [ ] Đường dẫn Repository và video có thể truy cập.
