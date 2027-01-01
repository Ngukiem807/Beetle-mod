# BeetleBreeding v3 – mốc `gd4-base` (01/01/2027)

Giai đoạn 3 + toàn bộ mã Giai đoạn 4 khôi phục từ lịch sử trò chuyện, thêm 1 dòng `import` thiếu trong `EggBoxBlockEntity`.

## Đã kiểm
- Biên dịch với thư viện Minecraft/Forge/Fabric **giả lập**: 0 lỗi.
- Test lõi `SimTest`: 638 phép kiểm đạt.
- Chạy lại: `sh tools/compile-check/check.sh`

## Chưa kiểm
- Chưa build thật bằng Gradle và chưa chạy trong game. Hãy chạy workflow `.github/workflows/build.yml` trên GitHub.

## Còn thiếu (làm ở Bước 2)
- Blockstate + loot table: auto_humidifier, auto_mixer, beetle_arena, beetle_corpse, beetle_rack, conifer_rotten_wood, dead_conifer_log, dead_log, floral_foam_block, specimen_frame.
- Model item: auto_humidifier, auto_mixer, beetle_arena, beetle_rack, chitin, conifer_flake_soil, conifer_rotten_wood, conifer_sawdust, dead_conifer_log, dead_log, ethanol, frass, microscope, specimen_frame.
- Tên vi_vn/en_us và công thức chế tạo cho các món mới ở trên.
