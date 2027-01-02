package com.example.beetle.core;

import java.util.LinkedHashMap;
import java.util.Map;

/** Mục "Vật phẩm" của sổ tay: công dụng và cách dùng / cách dựng của từng món. Công thức đọc từ game. */
public final class ItemGuide {
    private ItemGuide() {}

    public record Entry(String use, String how) {}

    public static final Map<String, Entry> ENTRIES = new LinkedHashMap<>();

    private static void add(String id, String use, String how) { ENTRIES.put(id, new Entry(use, how)); }

    static {
        // Bắt và quan sát
        add("insect_net", "Bắt bọ trưởng thành, không làm bọ bị thương.", "Chuột phải vào bọ. Có 128 lần dùng.");
        add("magnifier", "Xem tình trạng bọ, ấu trùng: giai đoạn, sức khoẻ, sốc, dị tật, đột biến.",
                "Chuột phải vào bọ, ấu trùng, hộp nuôi, kệ, tủ trưng bày, hoặc cầm mẫu ở tay kia.");
        add("digital_scale", "Cân khối lượng, lưu kỷ lục.", "Cầm bọ hoặc ấu trùng ở tay kia rồi chuột phải. Không cân xuyên hộp.");
        add("digital_caliper", "Đo chiều dài, xếp hạng S/A/B/C.", "Dùng như cân, cho bọ trưởng thành.");
        add("gene_analyzer", "Đọc gene mắt, màu, dáng sừng.", "Cầm mẫu ở tay kia rồi chuột phải.");
        add("microscope", "Soi phôi trong trứng, gene chết, gene lặn, gene đột biến.",
                "Cầm mẫu ở tay kia, cần một tấm kính trong túi.");
        add("beetle_encyclopedia", "Tra 80 loài, cẩm nang, vật phẩm và kỷ lục.", "Chuột phải để mở.");
        add("beetle_spawn_egg", "Gọi bọ ra thế giới (Creative).", "Chuột phải lên khối.");
        add("debug_clock", "Tua 10 ngày để thử nghiệm (Creative).", "Chuột phải lên hộp hoặc máy.");
        add("beetle", "Một con bọ, ấu trùng hoặc trứng kèm đầy đủ dữ liệu.", "Shift + chuột phải lên khối để thả bọ trưởng thành.");
        String old = "Khối cũ, chỉ còn trong thế giới từ bản trước.";
        add("mini_breeding_chamber", "Tủ mát 4 ngăn.", old);
        add("large_breeding_chamber", "Tủ mát 18 ngăn.", old);
        add("large_egg_box", "Hộp đẻ cỡ lớn.", old);
        // Nguyên liệu và chuỗi sản xuất
        add("sawdust", "Nguyên liệu chính để ủ mùn; đốt được trong máy phát.",
                "Chế từ gỗ, hoặc nghiền gỗ bằng máy nghiền (được 6, lợi hơn).");
        add("conifer_sawdust", "Ủ mùn gỗ thông cho loài ưa gỗ lá kim.", "Nghiền gỗ vân sam hoặc gỗ thông mục.");
        add("bran", "Cung cấp đạm cho mẻ ủ.", "Chế từ lúa mì, hoặc nghiền lúa mì (được 3).");
        add("yeast", "Men khởi động mẻ ủ, làm mồi và cồn.", "Nấm nâu + đường.");
        add("additive_powder", "Biến mùn thường thành Super Flake.", "Bột xương + đường + men, hoặc từ bột kitin.");
        add("chitin", "Vỏ cứng của bọ: rèn giáp, sửa vũ khí.", "Dao giải phẫu tách từ xác, hoặc nhặt khi bọ lột vỏ.");
        add("chitin_powder", "Thay bột xương khi làm bột dinh dưỡng.", "Nghiền kitin bằng máy nghiền.");
        add("resin", "Nhựa để đúc mút xốp.", "Nghiền chai nhựa cây, hoặc nung chai nhựa cây.");
        add("sap_bottle", "Làm thạch, mồi lure, nhựa resin.", "Rạch vỏ cây bằng dao khoét kén rồi hứng bằng chai.");
        add("ethanol", "Đổ vào hộp ngâm cồn, mỗi chai ngâm được 2 xác.", "Chai thuỷ tinh + đường + men.");
        add("frass", "Phân ấu trùng: bón cây, đốt trong máy phát.", "Thu khi thay mùn cho hũ.");
        add("flake_soil", "Mùn ăn của ấu trùng bọ hung.", "Ủ mùn cưa + cám + men trong thùng ủ hoặc máy trộn.");
        add("super_flake_soil", "Mùn giàu dinh dưỡng, ấu trùng to hơn.", "Ủ thêm bột dinh dưỡng.");
        add("fresh_flake_soil", "Mùn còn nóng, chưa dùng được.", "Chờ chín trong thùng ủ.");
        add("conifer_flake_soil", "Mùn cho loài ưa gỗ thông.", "Ủ mùn cưa gỗ thông.");
        add("peat_moss", "Giữ ẩm lâu trong hộp.", "Đặt vào hộp nuôi, hộp ghép, hộp đẻ.");
        add("soaked_rotten_wood", "Chỗ đẻ cho loài đẻ trong gỗ.", "Đặt vào hộp đẻ sau khi nén mùn.");
        add("white_rotten_wood", "Gỗ mục trắng, ngâm rồi dùng cho hộp đẻ; nghiền ra mùn cưa.",
                "Thân gỗ chết để lâu sẽ mục thành.");
        add("conifer_rotten_wood", "Gỗ thông mục.", "Từ thân gỗ thông chết.");
        add("dead_log", "Gỗ chết sẽ mục dần, có ấu trùng sinh sống.", "Gặp trong rừng hoặc chế từ gỗ.");
        add("dead_conifer_log", "Gỗ thông chết, mục dần.", "Gặp trong rừng thông hoặc chế từ gỗ thông.");
        // Chăm sóc
        add("soil_scoop", "Xúc mùn cũ còn tốt trộn sang hũ mới (chống sốc vi sinh), lấy ấu trùng nhẹ tay.",
                "Chuột phải hũ cũ để xúc, chuột phải hũ mới để trộn.");
        add("water_sprayer", "Phun sương tăng ẩm nhẹ, an toàn.", "Chuột phải vào hũ, hộp, khay kén.");
        add("mite_treatment", "Khử mạt.", "Chuột phải vào hộp có mạt.");
        add("mandible_tie", "Buộc kìm đực để không kẹp chết con cái.", "Chuột phải vào đực trong hộp ghép.");
        add("beetle_jelly", "Thức ăn cho bọ trưởng thành; đủ 7 ngày mới sinh sản.", "Bỏ vào hộp có bọ.");
        add("protein_jelly", "Thạch đạm: bọ cái đẻ nhiều hơn.", "Thạch thường + trứng gà.");
        add("beetle_lure", "Mồi cho bẫy trái cây, bẫy đèn, bẫy 3x3x3.", "Chuột phải vào bẫy.");
        add("cell_carver", "Khoét lòng kén (3 nhát), cắt khối mút thành 6 cục nhỏ, rạch vỏ cây lấy nhựa.",
                "Chuột phải lên khối mút đã đặt để cắt; lên mút trong khay để khoét.");
        add("floral_foam_block", "Khối mút: cấp ẩm không khí khi đã ngâm nước; cắt ra làm buồng nhộng.",
                "Đặt xuống, dùng dao khoét cắt nhỏ; hoặc dùng máy cắt đá, máy nghiền.");
        add("foam_piece", "Cục mút nhỏ để làm buồng nhộng.", "Đặt lên khay kén rồi khoét 3 nhát và cấp ẩm.");
        // Hũ và hộp
        add("rearing_jar_500ml", "Ươm ấu trùng L1, L2.", "Ghép hũ với mùn trong bàn chế tạo để đổ sẵn.");
        add("rearing_box", "Nuôi L2, L3 loài nhỏ và vừa.", "Shift + tay không để nhấc nguyên hũ.");
        add("rearing_box_1400ml", "Nuôi L3 loài lớn.", "Đặt được vào kệ và tủ mát tiêu chuẩn.");
        add("rearing_box_3200ml", "Bắt buộc cho L3 bọ sừng khổng lồ.", "Đặt trên kệ hoặc dưới đất.");
        add("rearing_jar_5000ml", "Hũ đại: loài khổng lồ nặng thêm 4%, mùn lâu hết.",
                "Cần 6 phần mùn. Đặt được lên kệ, chiếm 2 ô cạnh nhau.");
        add("kinshi_bottle", "Phôi nấm cho kẹp kìm; không cần trộn mùn cũ.", "Khoét lỗ bằng xẻng rồi thả ấu trùng.");
        add("kinshi_bottle_1400ml", "Nấm cỡ lớn cho kìm đực to.", "Giữ dưới 25°C, để lâu nóng sẽ chết tơ.");
        add("mating_box", "Ghép cặp đực cái đã chín sinh dục.", "Cho hai con cùng loài vào, cho ăn thạch.");
        add("egg_box", "Bọ cái đẻ trứng.", "Nén 2 lớp mùn (4 lớp cho loài khổng lồ), thêm gỗ mục nếu loài cần.");
        add("artificial_pupal_cell", "Buồng nhộng nhân tạo, quan sát vũ hoá.",
                "Đặt khay, thêm cục mút nhỏ, khoét 3 nhát, cấp ẩm, đặt nhộng.");
        add("ethanol_box", "Ngâm xác bọ 3 ngày Minecraft thành mẫu tiêu bản.",
                "Đổ cồn, chuột phải bằng xác bọ (tối đa 4). Tay không lấy mẫu đã xong.");
        add("fermentation_barrel", "Ủ mùn lên men.", "Bỏ mùn cưa, cám, men, nước; chờ nguội rồi lấy.");
        add("beetle_rack", "Kệ 2 tầng x 3 ô cho hũ.", "Cầm hũ bấm vào ô. Xếp kệ cạnh nhau để nối dài.");
        add("breeding_chamber", "Tủ mát giữ nhiệt độ, 9 ngăn, chứa tới 1400ml.", "Cấp điện từ lưới hoặc dùng đá lạnh.");
        add("specimen_frame", "Trưng bày tiêu bản.", "Chuột phải bằng mẫu đã ngâm cồn; tay không để sải cánh.");
        add("beetle_arena", "Cho hai bọ đực đấu sumo.", "Đặt lần lượt hai bọ đực lên khúc gỗ.");
        // Bẫy
        add("fermented_fruit_trap", "Dụ bọ về đêm, bọ hoa cả ban ngày.", "Đặt gần cây, cho mồi lure.");
        add("light_trap", "Dụ bọ hung, kẹp kìm ban đêm.", "Cho mồi và bột glowstone, hoặc cấp điện.");
        add("trap_core", "Lõi bẫy 3x3x3: ép bọ xuất hiện, dụ và bắt giữ tới 12 con.",
                "Tầng đáy: lõi ở giữa, 8 khung bẫy quanh. Tầng 2-3: khung ở 4 góc. Ô trên lõi trống. Giữa nóc: đèn. "
                        + "Cho mồi lure; cấp điện thì mạnh gấp đôi.");
        add("trap_frame", "Khung của bẫy 3x3x3 (cần 16 cái).", "Xem mục Lõi bẫy.");
        add("sun_shade", "Che nắng: không còn cộng nhiệt và làm khô.", "Đặt phía trên chỗ nuôi, cách tối đa 8 khối.");
        // Điện và máy
        add("fuel_generator", "Phát 20 FE/tick khi đốt.", "Nạp than, mùn cưa, phân ấu trùng, que.");
        add("solar_panel", "Phát 8 FE/tick ban ngày.", "Đặt ngoài trời, không bị che.");
        add("bio_generator", "Bọ đột biến Energy phát 40 FE/tick.", "Bỏ bọ Energy vào, cho ăn thạch.");
        add("battery", "Lưu 200.000 FE, cấp lại khi máy phát ngừng.", "Nối cạnh dây hoặc máy.");
        add("power_cable", "Dẫn điện 6 hướng.", "Nối máy phát với tủ mát, bẫy, máy nghiền, máy trộn, pin.");
        add("conduit_wall", "Tường luồn dây âm: dẫn điện mà trông như tường thường.",
                "Đặt thay dây, cầm khối đặc bấm vào để nguỵ trang. Shift + tay không để gỡ.");
        add("material_crusher", "Nghiền gỗ, lúa, xương, mía, kitin, nhựa, mút.",
                "Bỏ nguyên liệu, chuột phải tay không 4 lần, hoặc cấp điện.");
        add("auto_humidifier", "Tự phun ẩm cho hộp trong bán kính 3.", "Đặt cạnh nước để tự đầy bồn.");
        add("auto_mixer", "Tự trộn và ủ mùn, thay mùn cho kệ và tủ.", "Bỏ nguyên liệu và nước; có điện ủ nhanh gấp đôi.");
        // Từ bọ
        add("flower_scale", "Vảy lấp lánh của bọ hoa: may giáp vảy.", "Dao giải phẫu, hoặc rơi khi bọ hoa chết.");
        add("dissection_knife", "Tách sừng, kìm, kitin, vảy từ xác bọ.",
                "Trong túi đồ: cầm dao trên con trỏ, chuột phải lên xác. Hoặc chuột phải lên xác trên đất.");
        add("beetle_horn", "Làm giáo sừng.", "Tách từ xác bọ sừng đực.");
        add("giant_beetle_horn", "Làm giáo sừng khổng lồ.", "Tách từ đực cỡ lớn mang gene sừng dài.");
        add("beetle_mandible", "Làm song đao kìm.", "Tách từ xác kẹp kìm đực.");
        add("giant_beetle_mandible", "Làm đại đao kìm.", "Tách từ kẹp kìm đực khổng lồ.");
        add("horn_lance", "Vũ khí đâm mạnh, đánh chậm.", "Sừng + que.");
        add("giant_horn_lance", "Giáo nặng, sát thương cao nhất.", "Sừng khổng lồ + que.");
        add("mandible_blade", "Đao nhanh.", "2 kìm + que.");
        add("giant_mandible_blade", "Đao lớn, nhanh và mạnh.", "2 kìm khổng lồ + que.");
        String chitin = "Đủ bộ: Kháng sát thương. Sửa bằng kitin.";
        add("chitin_helmet", "Giáp kitin nhẹ mà cứng.", chitin);
        add("chitin_chestplate", "Giáp kitin nhẹ mà cứng.", chitin);
        add("chitin_leggings", "Giáp kitin nhẹ mà cứng.", chitin);
        add("chitin_boots", "Giáp kitin nhẹ mà cứng.", chitin);
        add("scale_helmet", "Nhìn đêm khi đội.", "Đủ bộ vảy: tàng hình.");
        add("scale_chestplate", "Ngồi lén (Shift) thì tàng hình.", "Đủ bộ vảy: tàng hình luôn.");
        add("scale_leggings", "Đi nhanh hơn.", "Đủ bộ vảy: tàng hình.");
        add("scale_boots", "Nhảy cao, rơi chậm.", "Đủ bộ vảy: tàng hình.");
    }
}
