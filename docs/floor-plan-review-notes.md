# Floor plan revision 3 — để duyệt

[PNG](floor-plan-preview.png) · [SVG phóng to](floor-plan-preview.svg) · [Directory đủ ID/tên](floor-plan-review.html).

Revision 2 bị sinh viên phản hồi là méo, xẻ nhánh và giống polygon subdivision. Bản này bỏ toàn bộ Voronoi/seed/quota; từng block, độ sâu và chiều rộng mặt tiền được chỉ định trong `tools/floor_plan.py`.

| Phản hồi | Thay đổi revision 3 |
|---|---|
| Biên ngoài bị cắt xéo | Footprint hình chữ nhật, toàn bộ cạnh ngoài vuông góc |
| Nhiều gian méo/tam giác | 178 hình chữ nhật; chỉ UNIQLO và KOHNAN chữ L ôm sảnh vào có ghế nghỉ; tối đa 6 đỉnh |
| Dải gian dài hẹp | SHOP có diện tích 4.900–55.800 world units²; chỉ 3/164 có tỷ lệ dài/ngắn >3, so với 95 ở bản đầu |
| Hành lang xẻ nhánh vô cớ | Vòng chính có hai bậc đổi hướng vuông góc, một cross hall và trục giữa; gallery phụ nối tuyến hoặc dẫn tới entrance/cinema |
| Các cụm giống nhau | Boutique bốn đảo nhỏ; dining hai dãy nhà hàng và quầy; cánh cinema có gian lớn/nhỏ; gallery home/tech; arcade ngoài phía nam |

## Các điểm để xem trên preview

- UNIQLO tây bắc, H&M đông bắc, CGV trong cánh tây nam, MUJI phía nam và KOHNAN đông nam. Anchor không bố trí đối xứng quanh vườn.
- Garden Court là pocket garden 120×140, diện tích 16.800 world units² (bản đầu 184.000); nằm cạnh trục giữa và có lối đi quanh, không chiếm khối trung tâm lớn.
- Dining Terrace lệch về đông: quầy ăn uống phía bắc, nhà hàng hai cạnh, 5 bàn dùng chung; hai miệng nối vào vòng phía đông và lối mở về cross hall.
- Sảnh chữ L của hai anchor có chỗ ngồi và cửa vào cửa hàng, không phải cắt góc trang trí giữa các retail units. Các vách riêng giữa gian hàng khít nhau.
- Giữ nguyên 180 ID/tên/category/base state. 34 khối retail được chỉ định kích thước; 5 anchors + 164 shops + 11 kiosks. Không đổi số lượng 8 ngành hàng.

## Kiểm tra

Validator và 10 tests PASS. Không overlap, không diện tích chưa phân bổ; tất cả frontage nối public space. Public Paths đã trừ garden, bàn/ghế; grid 10 world units tiếp tục trừ kiosk: 19.809/19.809 ô nối được entrance. [Báo cáo](data-validation.md).

Rectangle dùng bounds, hai anchor chữ L dùng point-in-polygon cùng geometry vẽ. Công cụ Shapely chỉ ghép/kiểm tra offline; app không có GIS hay phép chia hình học runtime. Preview có thể rút gọn tên, ID vẫn hiện; tên đầy đủ ở tooltip SVG và directory.

[Nguồn tham khảo](references/sources.md): cách tổ chức anchor, gallery/court và storefront của Dolphin Mall, Vaughan Mills, AEON được diễn giải thành mặt bằng mới. Không tuyên bố đây là mặt bằng thật có đo đạc. Đang dừng ở Phase 1; chưa test Canvas/gesture Android hoặc usability trên thiết bị.
