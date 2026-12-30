# Beetle Breeding – Forge + Fabric, Minecraft 1.20.1

## Lấy file jar (làm được trên điện thoại)
1. Tạo repo trên github.com, chọn Add file → Upload files, tải lên nguyên file zip mã nguồn (CI tự giải nén; xoá zip bản cũ nếu còn).
2. Add file → Create new file, đặt tên `.github/workflows/build.yml`, dán nội dung file `build.yml`, Commit.
3. Vào tab Actions, đợi chạy xong, tải jar ở mục Artifacts.

Build trên máy: `cd forge && gradle build` (Gradle 8.8, JDK 17) hoặc `cd fabric && gradle build` (Gradle 9.9.4, JDK 25).
Fabric cần cài thêm Fabric API 0.92.11+1.20.1.

## 80 loài
31 bọ hung, 39 kẹp kìm, 10 bọ hoa. Xem hình trong `preview/`.
- Rừng rậm và rừng thường ra các nhóm loài khác nhau (cột J/F trong `tools/species.txt`).
- Lucanus, Odontolabis, Neolucanus, Chiasognathus và Inclinatus ăn mùn, đẻ trong 2 lớp mùn như bọ hung; không dùng bình nấm.
- Loài ấu trùng dài (Megasoma, Lucanus cervus) mất khoảng 10 giờ chơi.
- Trong hộp: bọ bò, bước chân kiểu ba chân, há kìm, thỉnh thoảng xoè cánh; ấu trùng uốn thân.
  Model khối hộp kiểu voxel; túi đồ, trên tay và trong hộp dùng cùng hình và texture.
- Sửa loài: chỉnh `tools/species.txt` (hình khối trong `tools/gen.py`, model gốc trong `tools/base/`) rồi chạy `python3 tools/gen.py` (cần Pillow).

## Cách chơi (3.0.0, Giai đoạn 1 + 2)
1. **Bọ F0:** bắt bằng vợt, bẫy trái cây (táo, dưa hấu, quả mọng), bẫy đèn (bột glowstone/redstone, ban đêm),
   hoặc đào gỗ mục trắng trong rừng để lấy ấu trùng.
2. **Ủ mùn:** 4 mùn cưa + 2 cám + 1 men vào thùng ủ, chờ 14 ngày. Trộn thêm bột dinh dưỡng ra Super Flake.
3. **Đổ mùn sẵn:** ghép hũ + mùn trên bàn chế tạo (500/800ml: 1 phần, 1400ml: 2, 3200ml: 4), hoặc cầm hũ
   tay chính, mùn tay phụ rồi chuột phải vào không khí.
4. **Nuôi:** mỗi hũ một con. L1-L2 dùng 500/800ml; L3 xem "hũ tối thiểu" trên tooltip (hũ chật: còi, dị tật).
   Kẹp kìm ăn gỗ có thể dùng chai Kinshi (khoét lỗ bằng xẻng trước khi thả).
5. **Chuyển hũ:** xẻng chuột phải hũ cũ (xúc mùn tốt) -> chuột phải hũ mới (trộn) -> Shift + xẻng hũ cũ để lấy
   ấu trùng -> thả vào hũ mới. Bỏ qua bước trộn: sốc vi sinh 1-2 ngày Minecraft (L1 lần đầu và Kinshi miễn).
6. **Độ ẩm:** bình xịt +5, chai nước +20, xô nước +40, giấy -10, mùn cưa -15; rêu/gỗ ngâm giữ ẩm.
   Quá 78% dễ sinh mạt (dùng thuốc khử mạt).
7. **Khay kén:** đặt khay -> đặt mút xốp -> dao khoét 3 nhát -> cấp ẩm -> Shift + xẻng lấy nhộng khỏi hũ -> thả vào khay.
8. **Ghép đôi, đẻ trứng:** như trước; bọ sừng khổng lồ cần **hộp đẻ cỡ lớn**.

## Tủ mát điều nhiệt
| Tủ | Ô hũ | Hũ lớn nhất | Ô cấp ẩm |
|---|---|---|---|
| Mini | 4 | 800ml | 1 |
| Tiêu chuẩn | 9 | 1400ml | 1 |
| Công nghiệp | 18 | 3200ml | 2 |

Chuột phải cầm đá/tuyết để nạp (Forge nhận thêm FE), tay không để mở kệ. Chỉnh 16-28°C bằng nút - / +.
Ô cấp ẩm nhận mút xốp còn nước hoặc xô nước (ẩm 75%); không có thì tủ làm mùn khô nhanh hơn.
Hũ trên kệ vẫn lớn và lưu chỉ số vào item.

## Gene và đột biến
Mỗi cá thể có hai alen ở mỗi locus, con nhận một của mẹ và một của bố, đột biến mới hiếm (0,4%/alen).
- **Size:** đa gene 6 locus, phải chọn giống nhiều đời mới gần kỷ lục.
- **Mắt** (trội -> lặn): đen, cam, đỏ, trắng.
- **Màu:** thường, hắc hoá, đỏ, hổ phách, ánh kim.
- **Dáng sừng/kìm:** chuẩn, xoè, cong móc, chẻ ngọn. Thêm gene sừng dài và gene thân mập.

Trang Creative "Bọ" có sẵn mẫu đột biến của Hercules, Kabuto, Giraffa.

## Ép size
Bố mẹ gene size cao (xem bằng **Máy phân tích gen**) + nuôi L3 ở đầu mát của loài trong tủ (to hơn khoảng 6%,
lâu hơn) + Super Flake (+6% cân) hoặc Kinshi cho kẹp kìm (+8%) + hũ đủ rộng + không sốc, không đói.
Chiều dài tính từ cân đỉnh L3; sừng/kìm lớn nhanh hơn thân nên con nhỏ có vũ khí ngắn.

## Điều khiển
| Cầm | Thao tác |
|---|---|
| Shift + tay không | nhấc hũ/hộp/khay kèm toàn bộ bên trong |
| Tay không | hũ: bảng theo dõi; hộp khác: trạng thái |
| Shift + xẻng / vợt | lấy ấu trùng, nhộng / bọ trưởng thành ra |
| Cân, thước, máy gen | cầm một tay, bọ tay kia, chuột phải (hoặc bấm vào bọ ngoài tự nhiên) |
| Vợt | chuột phải vào bọ để bắt |
| Bọ trưởng thành + Shift | chuột phải lên khối để thả |

Bọ ngoài tự nhiên bay những quãng ngắn tối đa 16 khối (nhiều hơn về đêm hoặc khi bị đánh); bọ hoa bay khép cánh cứng.
7 ngày Minecraft = 1 năm thật. **Đồng hồ thử nghiệm** (Creative) tua 10 ngày.

## Cấu trúc
- common/  sinh học và gene (core/), block, item, menu, recipe, entity, renderer, asset, data
- forge/, fabric/  đăng ký và cấu hình build
- test/    test phần lõi, chạy không cần Minecraft

## Giới hạn
- **Chưa biên dịch với thư viện Forge/Fabric thật và chưa chạy trong game.** Đã test phần sinh học/gene cho 80 loài
  và biên dịch toàn bộ mã với thư viện giả lập.
- Kỷ lục cỡ đực của 59/80 loài theo BE-KUWA 2025; loài còn lại (bọ hoa, một số bọ hung, kẹp kìm), phần lớn cỡ
  nhỏ nhất, cỡ cái bọ hung, cân nặng, nhiệt độ và thời gian là ước lượng.
- 76 loài dựng theo mẫu 4 loài gốc; vài loài cùng chi nhìn khá giống nhau.
- Chưa làm: sổ bách khoa và kỷ lục cá nhân (Giai đoạn 3), đấu trường và khung tiêu bản (Giai đoạn 4).
