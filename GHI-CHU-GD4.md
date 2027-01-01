# BeetleBreeding v3 – tiến độ Giai đoạn 4

Kiểm tra: `sh tools/compile-check/check.sh` (thư viện giả lập + test lõi (`SimTest`, `Gd4Test`)) và `python3 tools/audit.py` (tài nguyên).
Chưa build thật bằng Gradle, chưa chạy trong game.

## Đã xong
- Mốc base: mã Giai đoạn 4 khôi phục từ lịch sử.
- Phần 1: đủ model/texture/tên/công thức/loot (`tools/gen_p1.py`); bộ spawn riêng `BeetleSpawner` (bọ phổ biến, không despawn, bọ hoang không già).
- Phần 2 (`tools/gen_p2.py`):
  - **Đất đã đào:** ấu trùng chui xuống hoặc xẻng chuột phải lên đất/cỏ/podzol -> đổi texture, sau một lúc tự lấp lại (tôn trọng mobGriefing).
  - **Nhựa cây:** cây hoang tự rỉ; dao khoét rạch vỏ thân cây; chai nhựa phết lên thân; chai thuỷ tinh hứng nhựa. Bọ bay tới bám ăn; bẫy trái cây gần nhựa +50%.
  - **Vật tự nhiên:** hai đực gặp nhau ở chỗ nhựa thì vật, con thua bị hất bay. **Vật nhân tạo:** đấu trường có diễn biến và tên đòn.
  - **Sừng/kìm dài** (gene horn >= 0,75): vẽ dài hơn 25%, tooltip ghi chiều dài, lợi thế khi vật.

## Còn lại
- P3: bẫy multiblock 3x3x3, lan nhiệt, màn chắn nắng.
- P4: điện năng, dây âm tường, chuỗi sản xuất.
- P5: bọ đột biến, GUI, sổ tay, kế hoạch Giai đoạn 5.
