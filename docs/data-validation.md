# Kiểm tra mặt bằng — revision 4

**PASS** — `python tools/validate_mall.py`.

Kiểm tra trực tiếp 4 JSON assets; không phải test Canvas/gesture Android.

| Hạng mục | Kết quả |
|---|---|
| Stores / kinds | 180 / {'ANCHOR': 5, 'SHOP': 175} |
| Category counts | {'FASHION_SPORTS': 45, 'JEWELRY_ACCESSORIES': 18, 'BEAUTY_WELLNESS': 20, 'HOME_LIFESTYLE': 25, 'FOOD_BEVERAGE': 42, 'TECHNOLOGY': 12, 'SERVICES_SPECIALTY': 10, 'ENTERTAINMENT': 8} |
| Base states | {'OPEN': 144, 'UNAVAILABLE': 12, 'CLOSED': 24} |
| ID/fields/zone/block/floor/source references | Hợp lệ |
| Shape | {'source-polygon': 140, 'rectangle': 40}; tối đa 31 đỉnh; nhãn/marker trong shape |
| Overlap / outside / shop chặn corridor | Không có vượt tolerance làm tròn tọa độ |
| Khoảng hở chưa phân bổ | 0.0 world units²; tolerance tổng <2 world units² |
| Frontage | Cửa trên biên shape thật; accessPoint trong public Path, không bị gian khác chắn |
| Connectivity chính xác | 1 thành phần public; 180/180 storefront và mọi entrance cùng mạng lối đi |
| Grid tham khảo | 3057/3209 ô, bước 10; grid 4 hướng bỏ sót một số đoạn chéo/hẹp, không dùng để kết luận topology |
| SHOP diện tích min–max | 608–38011 world units² |
| SHOP có tỷ lệ dài/ngắn >3 | 22 / 175; đo minimum rotated rectangle |
| Garden Court | 1008 world units² |

## Phạm vi kiểm tra

Exact polygon intersection dùng cho overlap, bounds và phủ kín floor: không chừa các góc vát trang trí trống. Tolerance từng giao diện tích 0,05 world units²; tọa độ xuất 5 chữ số thập phân. Public Paths đã trừ garden và footprint bàn/ghế; grid connectivity tiếp tục trừ kiosk.

Topology public dùng union polygon chính xác với tolerance 1e-4 world unit để ghép sai số export; mọi accessPoint phải thuộc thành phần nối entrance. Grid chỉ là số liệu tham khảo; cả hai không phải chứng nhận clearance/accessibility công trình. WC/ATM là ký hiệu directory. Kết quả gesture Android ghi riêng trong docs/testing/katy-layout-android.txt.

SVG/PNG/HTML đều đọc cùng JSON, nằm trong artifacts/previews được Git bỏ qua. Geometry lấy từ mẫu Katy Mills sinh viên cung cấp, tenant và style Floréa giữ nguyên. Tên đầy đủ ở tooltip SVG/bảng HTML. GIS chỉ chạy offline; APK không cần Python/Shapely/PDF.

## SHA-256 dữ liệu đã kiểm tra

```text
e38323021f3b4fcd594e2cf4db31e25e5d634e3baf3045394386c11ddefe2dc5  brand_logos.json
43efba7073418959b8008dc9b0e5e0e3a27933fa95b22d19a37c3f5cf624440b  facilities.json
73a940e1464e2f8c0fdc54381be0ea4a0b36e899154022317f68684ce7300a4a  mall_layout.json
e06054bed3a4b5be1881f20ec39f601faa17c096142c3d557e01724a3e289989  stores.json
dcd3f1384835e7c040585c89bba970a79c6bac9b2282925eb9d379b4e6d82bc3  zones.json
```
