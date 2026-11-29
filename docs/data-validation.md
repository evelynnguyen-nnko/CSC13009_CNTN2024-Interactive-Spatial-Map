# Kiểm tra mặt bằng — revision 3

**PASS** — `python tools/validate_mall.py`.

Kiểm tra trực tiếp 4 JSON assets; không phải test Canvas/gesture Android.

| Hạng mục | Kết quả |
|---|---|
| Stores / kinds | 180 / {'ANCHOR': 5, 'SHOP': 164, 'KIOSK': 11} |
| Category counts | {'FASHION_SPORTS': 45, 'JEWELRY_ACCESSORIES': 18, 'BEAUTY_WELLNESS': 20, 'HOME_LIFESTYLE': 25, 'FOOD_BEVERAGE': 42, 'TECHNOLOGY': 12, 'SERVICES_SPECIALTY': 10, 'ENTERTAINMENT': 8} |
| Base states | {'OPEN': 144, 'UNAVAILABLE': 12, 'CLOSED': 24} |
| ID/fields/zone/block/floor/source references | Hợp lệ |
| Shape | {'fitted-corner': 2, 'rectangle': 178}; tối đa 6 đỉnh; nhãn/marker trong shape |
| Overlap / outside / shop chặn corridor | Không có vượt tolerance làm tròn tọa độ |
| Khoảng hở chưa phân bổ | 0.0 world units²; tolerance tổng <2 world units² |
| Frontage | Cửa trên biên shape thật; accessPoint trong public Path, không bị gian khác chắn |
| Connectivity | 19809 / 19809 ô nối entrance, grid 10; tất cả storefront/entrance tới được |
| SHOP diện tích min–max | 4900–55800 world units² |
| SHOP có tỷ lệ dài/ngắn >3 | 3 / 164; đo minimum rotated rectangle |
| Garden Court | 16800 world units²; bản trước 184.000 |

## Phạm vi kiểm tra

Exact polygon intersection dùng cho overlap, bounds và phủ kín floor: không chừa các góc vát trang trí trống. Tolerance từng giao diện tích 0,05 world units²; tọa độ xuất 5 chữ số thập phân. Public Paths đã trừ garden và footprint bàn/ghế; grid connectivity tiếp tục trừ kiosk.

Grid 10 world units không phải chứng nhận clearance/accessibility công trình. Các tiện ích WC/ATM là ký hiệu directory. Preview cần sinh viên duyệt; app còn scaffold, chưa test gesture, hit-test Java, animation, Bottom Sheet hoặc rotation.

SVG/PNG/HTML đều đọc cùng JSON. Tên đầy đủ ở tooltip SVG và bảng HTML; nhãn được clip trong shape. GIS chỉ chạy offline; APK không cần Python/Shapely.

## SHA-256 dữ liệu đã kiểm tra

```text
04457326ba4dc9c95fe0604e242b7510636f721ac970e33773ba67714eba40c4  facilities.json
80b04c2970bfcd4a30e3f653d7d767cf19609fd4ed3a69e544c3f48e4f7ef56d  mall_layout.json
059af146d28ffdcf515c3656b374263d93f436fc0890e4176b82085d69355c2c  stores.json
2c69e936a3814461229388fbba68b586ca82ab9e673a2ce8cb0ac6657ecc1a26  zones.json
```
