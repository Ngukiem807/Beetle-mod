# BeetleBreeding v3 – tiến độ Giai đoạn 4

Kiểm tra: `sh tools/compile-check/check.sh` (thư viện giả lập + test lõi (`SimTest`, `Gd4Test`, 649 phép kiểm)) và `python3 tools/audit.py` (tài nguyên).
**Chưa build thật bằng Gradle, chưa chạy trong game.** Thư viện giả lập chỉ kiểm tra được cú pháp và chữ ký do ta tự khai
(phần mới ở `tools/compile-check/stubs4.py`), nên build thật vẫn có thể báo lỗi.

## Đã xong
- Mốc base: mã Giai đoạn 4 khôi phục từ lịch sử.
- Phần 1: đủ model/texture/tên/công thức/loot (`tools/gen_p1.py`); bộ spawn riêng `BeetleSpawner` (bọ phổ biến, không despawn, bọ hoang không già).
- Phần 2 (`tools/gen_p2.py`):
  - **Đất đã đào:** ấu trùng chui xuống hoặc xẻng chuột phải lên đất/cỏ/podzol -> đổi texture, sau một lúc tự lấp lại (tôn trọng mobGriefing).
  - **Nhựa cây:** cây hoang tự rỉ; dao khoét rạch vỏ thân cây; chai nhựa phết lên thân; chai thuỷ tinh hứng nhựa. Bọ bay tới bám ăn; bẫy trái cây gần nhựa +50%.
  - **Vật tự nhiên:** hai đực gặp nhau ở chỗ nhựa thì vật, con thua bị hất bay. **Vật nhân tạo:** đấu trường có diễn biến và tên đòn.
  - **Sừng/kìm dài** (gene horn >= 0,75): vẽ dài hơn 25%, tooltip ghi chiều dài, lợi thế khi vật.
- Phần 3 (`tools/gen_p3.py`, `tools/detail.py`) – bản **Bgd4-3**:
  - **Hũ đại 5000 ml:** đặt được lên kệ (chiếm 2 ô cạnh nhau); loài khổng lồ nặng thêm 4%; cỡ hũ trên kệ nhìn khác nhau.
  - **Bẫy 3x3x3:** `trap_core` + 16 `trap_frame` + đèn giữa nóc; có mồi thì gọi và bắt bọ (tối đa 12), có điện mạnh gấp đôi.
  - **Nhiệt:** lan theo khoảng cách (bán kính 3); nắng làm nóng, khô; `sun_shade` che nắng.
  - **Điện:** máy phát đốt, pin mặt trời, lồng phát điện bọ Energy, pin, dây điện, tường luồn dây âm (nguỵ trang).
  - **Nguyên liệu:** máy nghiền (quay tay hoặc điện), resin, bột kitin, mút cắt thành 6 cục nhỏ.
  - **Đột biến 1/100:** Iron, Energy, Ember, Frost, Crystal, Golden, Phantom; màu, phụ kiện, hạt và hiệu ứng riêng.
  - **Model:** 80 loài đực và cái đều khác hình khối; râu; sừng/kìm khổng lồ; vẽ lại các khối còn là khối đặc.
  - **Hoạt ảnh:** nở trứng, lột xác, hoá nhộng, vũ hoá; nhộng ngọ nguậy.
  - **GUI:** mọi tin nhắn chat thành thẻ hoặc bảng GUI; màn hình hộp nuôi/đẻ mới; sổ tay có tab Vật phẩm (công thức đọc từ game).
  - **Chỉ số:** phải dùng kính lúp, cân, thước, máy gen.
  - **Xác bọ:** hộp ngâm cồn 3 ngày Minecraft; dao giải phẫu lấy sừng, kìm, kitin, vảy.
  - **Trang bị:** 4 vũ khí sừng/kìm, giáp kitin, giáp vảy bọ hoa.

## Thay đổi cách chơi so với Bgd4-2
- Đổ cồn trực tiếp lên xác không còn tác dụng ngay, phải dùng Hộp ngâm cồn.
- Khay kén nhận **cục mút nhỏ**, không nhận nguyên khối.
- Giáp vảy: tàng hình khi Shift (áo) hoặc đủ bộ; ảnh giáp rất thưa vì game vẫn vẽ giáp khi tàng hình.
- Đặt dây vào tủ mát phải Shift + chuột phải.
- Máy phát mới chỉ cấp điện cho lưới của mod (chưa xuất FE sang mod khác).

## Cần thử trong game
1. Build Forge và Fabric qua Actions, sửa lỗi biên dịch nếu có.
2. Thẻ và bảng GUI trên server nhiều người (gói tin `beetlebreeding:gui`).
3. Hũ đại trên kệ; bẫy 3x3x3; dây điện, tường nguỵ trang; giáp và vũ khí.
4. Hoạt ảnh lột xác, vũ hoá (dùng đồng hồ thử nghiệm); hình sổ tay ở độ phóng GUI lớn.

## Kế hoạch Giai đoạn 5
1. **Ổn định:** build thật, chơi thử theo danh sách trên, sửa lỗi hiển thị (vị trí hũ trên kệ, góc hoạt ảnh).
2. **Cân bằng:** tỷ lệ đột biến, sản lượng điện, giá công thức; thêm file cấu hình.
3. **GUI kéo thả:** máy nghiền, máy phát, hộp ngâm cồn có ô vật phẩm; sổ tay ghi cả công thức nghiền.
4. **Dẫn đường:** thành tựu từ bắt F0 đến đột biến đầu tiên.
5. **Không khí:** âm thanh riêng cho bọ, đòn đấu riêng cho từng dòng đột biến.
6. **Tương thích:** xuất FE (Forge) và Team Reborn Energy (Fabric), JEI/REI.
7. **Nhiều người chơi:** giải đấu sumo, trao đổi giống kèm phả hệ.
