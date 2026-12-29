# Beetle Breeding – Forge + Fabric, Minecraft 1.20.1

## Lấy file jar (làm được trên điện thoại)
1. Tạo repo trên github.com, chọn Add file → Upload files, tải lên nguyên file zip mã nguồn (CI tự giải nén; xoá zip bản cũ nếu còn).
2. Add file → Create new file, đặt tên `.github/workflows/build.yml`, dán nội dung file `build.yml`, Commit.
3. Vào tab Actions, đợi chạy xong, tải jar ở mục Artifacts.

Build trên máy: `cd forge && gradle build` (Gradle 8.8, JDK 17) hoặc `cd fabric && gradle build` (Gradle 9.9.4, JDK 25).
Fabric cần cài thêm Fabric API 0.92.11+1.20.1.

## 80 loài (2.0.0)
31 bọ hung, 39 kẹp kìm, 10 bọ hoa. Xem hình trong `preview/`.
- Rừng rậm và rừng thường ra các nhóm loài khác nhau (cột J/F trong `tools/species.txt`).
- Lucanus, Odontolabis, Neolucanus, Chiasognathus và Inclinatus ăn mùn, đẻ trong 2 lớp mùn như bọ hung; không dùng bình nấm.
- Loài ấu trùng dài (Megasoma, Lucanus cervus) mất khoảng 10 giờ chơi.
- Trong hộp: bọ bò, bước chân kiểu ba chân, há kìm, thỉnh thoảng xoè cánh; ấu trùng uốn thân.
  Model khối hộp kiểu voxel; túi đồ, trên tay và trong hộp dùng cùng hình và texture.
- Sửa loài: chỉnh `tools/species.txt` (hình khối trong `tools/gen.py`, model gốc trong `tools/base/`) rồi chạy `python3 tools/gen.py` (cần Pillow).

## Mới trong 3.0.0 (Giai đoạn 1)
- L3 có 3 pha: sơ kỳ, trung kỳ (đạt đỉnh cân), mạt kỳ ngả vàng (ngừng ăn). Thêm giai đoạn bọ non.
- Dị tật sừng/kìm/cánh tích luỹ từ nóng, khô, kén sập.
- Bọ sống ngoài thế giới: bò, leo, bám thân cây; sinh theo rừng, rừng rậm, taiga, savanna.
- **Vợt** bắt bọ (chuột phải vào bọ). Cầm bọ trưởng thành, **Shift + chuột phải lên khối** để thả.
- **Bẫy trái cây:** bỏ táo, lát dưa hấu hoặc quả mọng làm mồi, đặt gần cây. Tay trống để thu bọ.
- **Bẫy đèn:** nạp bột glowstone hoặc cấp redstone, đặt dưới trời thoáng, chạy ban đêm.
- Sốc vi sinh và dung tích hũ tối thiểu đã có trong lõi, sẽ bật khi thêm 4 cỡ hũ ở Giai đoạn 2.

## Cách chơi
1. **Bọ F0:** đào gỗ mục trắng mọc tự nhiên trong rừng và rừng rậm (chỉ có ở chunk mới).
   Rừng rậm ra Hercules, Caucasus, Cầu Vồng; rừng thường ra Titan.
2. **Ủ mùn:** bỏ 4 mùn cưa + 2 cám + 1 men vào thùng ủ, chờ 14 ngày, Shift + tay trống để lấy.
   Lấy sớm ra mùn còn nóng, thả ấu trùng vào sẽ chết.
3. **Nuôi:** hộp nuôi + mùn lên men hoặc bình Kinshi (kẹp kìm), thả mỗi hộp một ấu trùng, giữ ẩm.
4. **Trưởng thành:** chờ hết ngủ đông, cho ăn jelly 2 lần (đủ 7 ngày).
5. **Ghép đôi:** hộp ghép đôi: thả đực, buộc kìm (kẹp kìm), thả cái, chờ 1 ngày.
6. **Set đẻ:** bọ hung cần 2 phần mùn; kẹp kìm cần 1 mùn + gỗ mục đã ngâm. Thả cái đã giao phối,
   xịt ẩm vài phút một lần, sau 2–3 tuần dùng xẻng để thu trứng.
7. **Làm mát:** tủ mát đặt cách hộp tối đa 2 block, nạp đá/tuyết (Forge nhận thêm FE, 10 FE/tick).

7 ngày Minecraft = 1 năm thật (xem `core/BioTime.java`), mọi mốc trong `Species` là ngày thật.
Hercules từ trứng tới lúc ăn thạch khoảng 14 ngày Minecraft (gần 5 giờ chơi). Để thử nhanh trong Creative, dùng
**Đồng hồ thử nghiệm** lên hộp (tua 10 ngày) và nhớ xịt ẩm giữa các lần.

## Điều khiển
| Cầm | Chuột phải lên hộp |
|---|---|
| tay không | xem tiến trình |
| Shift + hai tay trống | lấy bọ ra (nhộng bị lấy ra sẽ sập kén) |
| item bọ | thả vào hộp |
| bình xịt / cân / thước kẹp | +5% ẩm / cân + biểu đồ / đo mm |
| jelly / thạch giàu đạm / dưa hấu | ăn / ăn và đẻ nhiều hơn / gây tiêu chảy |
| kén nhân tạo | cứu nhộng sập kén |

Creative có 2 trang riêng: **Vật phẩm** và **Bọ cánh cứng** (mỗi loài: spawn egg, trứng, L3, đực, cái).
Vật phẩm đều có công thức chế tạo (trừ đồng hồ thử nghiệm và spawn egg).

## Cấu trúc
- common/  sinh học (core/), block, item, renderer, asset, data
- forge/, fabric/  đăng ký và cấu hình build
- test/    test phần lõi, chạy không cần Minecraft

## Công thức size (đực)
    x    = clamp((cânĐỉnh - wMin) / (wMax - wMin), 0, 1.1)
    size = [mmMin + (mmMax - mmMin) * x^0.85] * dòngMáu * hệSốNhiệt * (1 - 0.04*phạtCậnHuyết) * (1 ± 1%) [* 0.92 nếu dị tật]

## Giới hạn
- **Chưa biên dịch với thư viện Forge/Fabric thật và chưa chạy trong game.** Đã test phần sinh học cho cả 80 loài,
  kiểm tra cú pháp toàn bộ mã và tham chiếu asset.
- 76 loài mới dựng theo mẫu 4 loài gốc, phân biệt theo dáng sừng/kìm và màu; vài loài cùng chi (Dorcus) nhìn khá giống nhau.

## Chỗ game khác đời thực
- Kẹp kìm thường làm kén nằm ngang; Titan hoá nhộng đứng là theo yêu cầu thiết kế.
- Chalcosoma trưởng thành thường chỉ sống vài tháng.
- Số liệu cân, size, nhiệt độ, thời gian của 80 loài là ước lượng để cân bằng game, chưa đối chiếu tài liệu.
