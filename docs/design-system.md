# Quy tắc hình ảnh

Giữ palette/font/icon trong §2 của [brief](project-brief.md). Các ảnh tham khảo được ghi ở [sources](references/sources.md). Không đưa ảnh tham khảo không rõ giấy phép vào app.

- Ivory `#F5F1E6`, chữ/selection forest `#294536`, secondary olive `#52684B`, garden sage `#8B9D7C`.
- Category fill giữ 8 màu muted của brief; dùng chữ đậm màu forest. Màu category không đại diện operating state.
- OPEN: chấm đặc; CLOSED: dấu gạch ngang trong vòng tròn; UNAVAILABLE: gạch chéo/hatching. Selection: viền forest đậm. Favorite: heart. Excluded: giảm alpha. Legend giải thích tất cả.
- Font (đã đóng gói local, OFL): Cormorant Garamond Medium cho wordmark/heading, Be Vietnam Pro Regular/Semibold cho chức năng và nhãn Canvas. Icon Lucide stroke 1,8 màu forest; logo thương hiệu PNG local trong khung ivory, tên đầy đủ luôn hiện kèm ở UI native. Canvas chỉ hiện logo khi đủ chỗ trong hình tròn nội tiếp, nếu không dùng tên/mã. Hover chuột: viền vàng; selection: viền forest + viền vàng ngoài.
- Bản đồ top-down, corridor sáng, cây chỉ trong garden, không texture sau nhãn. Mặt bằng hiện tại là revision 4 Katy Mills đã duyệt: giữ 180 footprint (40 rectangle/140 polygon), hành lang và 5 anchor; quy tắc chữ nhật/chữ L của revision 3 đã được thay thế. Gom cụm chức năng chỉ chuyển tenant giữa các ô có sẵn, không sửa ranh hoặc thêm góc vát/trang trí vào geometry.
- Garden Court chỉ là điểm nghỉ nhỏ, không chiếm khối trung tâm lớn. Dining Terrace là sảnh ăn uống có storefront và bàn ngồi chung; footprint furniture phải chừa đường lưu thông.
- Fit mặc định đọc được cấu trúc, zone và anchor; phóng to mới hiện tên đầy đủ. Không cố nhét 180 tên vào màn hình điện thoại ở mức fit.
- Header/search/filter gọn. Sheet mở tối đa khoảng 55% vùng nội dung dọc; landscape điều chỉnh chiều cao và dành tối thiểu một vùng map tương tác. Touch target chức năng tối thiểu 48dp.
- Preview Phase 1 minh họa category/base state và hình học; chưa thể hiện selection/favorite động hay UI cuối cùng.
