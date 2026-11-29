# Kết quả kiểm tra dữ liệu Phase 1

**PASS** — `python tools/validate_mall.py`.

Dữ liệu được đọc trực tiếp từ `app/src/main/assets/data/`. Đây là kiểm tra offline, chưa phải kiểm tra ứng dụng Canvas.

| Hạng mục | Kết quả |
|---|---|
| Stores / kinds | 180 / {'ANCHOR': 5, 'SHOP': 164, 'KIOSK': 11} |
| Shape styles | {'chamfer': 46, 'rectangle': 107, 'trapezoid': 16, 'octagon': 11} |
| Base states | {'OPEN': 144, 'UNAVAILABLE': 12, 'CLOSED': 24} |
| Tên thật / hư cấu | {'REAL_BRAND': 154, 'FICTIONAL': 26} |
| IDs, tên, field bắt buộc, category counts, zone/floor/source refs | Hợp lệ |
| Geometry | Hữu hạn, diện tích dương, convex/simple; trong outline; nhãn trong shape |
| Store overlap / garden overlap / shop chắn corridor | Không có |
| Frontage | Segment trên đúng cạnh shape; accessPoint trong walkway và không bị chắn |
| Corridor connectivity | 10380 / 10380 ô nối với entrance, grid 10 world units |
| Storefront / entrance | Tất cả nối vào vùng walkable đã flood-fill |

## Category counts

| Category | Count |
|---|---|
| FASHION_SPORTS | 45 |
| JEWELRY_ACCESSORIES | 18 |
| BEAUTY_WELLNESS | 20 |
| HOME_LIFESTYLE | 25 |
| SERVICES_SPECIALTY | 10 |
| TECHNOLOGY | 12 |
| FOOD_BEVERAGE | 42 |
| ENTERTAINMENT | 8 |

## Giới hạn kiểm tra

Connectivity chỉ đúng ở grid 10 world units; chưa chứng nhận clearance kiến trúc hoặc accessibility. Kiosk là obstacle được trừ trước flood-fill. Facilities là ký hiệu, không phải obstacle vật lý. Preview cần được sinh viên duyệt về bố cục, nhãn và lối đi; map trên điện thoại, gesture, hit-test Java, animation, Bottom Sheet và rotation chưa triển khai/test.

SVG/PNG/HTML được tạo bởi `tools/preview_mall.py` đọc cùng JSON với Android. PNG là ảnh tổng quan; SVG và bảng trong HTML cho phép xem ID/tên đầy đủ. Không dùng các ảnh này thay Canvas.

## SHA-256 dữ liệu đã kiểm tra

```text
cae86cb6828d694490b6dfb83fbf1086a22d8b28bfe06965c79c999000645bbe  facilities.json
dd3784630ef0c4b3e023de35f747aae97cb29f2c8b0b866c625af74e2ebf7170  mall_layout.json
4c1e702542b55b38188c2fd6ebd2a24bbbff16bde827b7a980271e556088322f  stores.json
e57feea879194f9169526a3dd8efe319405f057d116679ea6bf8bf456bce97b4  zones.json
```
