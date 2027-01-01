# BeetleBreeding v3 – tiến độ Giai đoạn 4

Kiểm tra: `sh tools/compile-check/check.sh` (thư viện giả lập + 638 test lõi) và `python3 tools/audit.py` (tài nguyên).
Chưa build thật bằng Gradle, chưa chạy trong game.

## Đã xong
- Mốc base: mã Giai đoạn 4 khôi phục từ lịch sử.
- Phần 1: đủ model/texture/tên/công thức/loot (`tools/gen_p1.py`); bộ spawn riêng `BeetleSpawner` (bọ phổ biến, không despawn, bọ hoang không già).

## Còn lại
- P2: đất đào đổi texture, nhựa cây, đấu vật tự nhiên/nhân tạo, sừng/kìm dài.
- P3: bẫy multiblock 3x3x3, lan nhiệt, màn chắn nắng.
- P4: điện năng, dây âm tường, chuỗi sản xuất.
- P5: bọ đột biến, GUI, sổ tay, kế hoạch Giai đoạn 5.
