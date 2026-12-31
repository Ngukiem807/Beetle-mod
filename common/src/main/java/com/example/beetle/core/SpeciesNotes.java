package com.example.beetle.core;

import static com.example.beetle.core.Species.*;

import java.util.EnumMap;
import java.util.Map;

/** Chú thích ngắn cho Sổ tay bách khoa. */
public final class SpeciesNotes {
    private SpeciesNotes() {}

    private static final Map<Species, String> NOTES = new EnumMap<>(Species.class);

    static {
        NOTES.put(HERCULES, "Nam Mỹ, Caribe. Bọ hung dài nhất thế giới; cánh đổi màu theo độ ẩm không khí.");
        NOTES.put(NEPTUNE, "Rừng mây Andes. Sừng rất dài và mảnh, chịu nóng kém.");
        NOTES.put(SATANAS, "Bolivia. Đen bóng, lông vàng cam dưới sừng; ngoài đời được bảo vệ nghiêm ngặt.");
        NOTES.put(TITYUS, "Miền đông nước Mỹ. Bọ Hercules cỡ nhỏ, dễ nuôi.");
        NOTES.put(GRANTII, "Vùng khô tây nam nước Mỹ. Cánh màu xám trắng.");
        NOTES.put(HYLLUS, "Mexico. Họ hàng Hercules, sừng ngắn và dày.");
        NOTES.put(MAYA, "Mexico và Guatemala. Loài Dynastes vùng rừng núi.");
        NOTES.put(ACTAEON, "Amazon. Thuộc nhóm bọ hung nặng nhất, thân đen mờ; ấu trùng cần rất nhiều mùn.");
        NOTES.put(ELEPHAS, "Trung Mỹ. Phủ lông tơ vàng như voi ma mút.");
        NOTES.put(MARS, "Amazon. Đen bóng, thân to, sừng ngực ngắn.");
        NOTES.put(ANUBIS, "Nam Brazil. Lông xám, chịu mát tốt.");
        NOTES.put(GYAS, "Brazil. Megasoma lông nâu, khá hiếm.");
        NOTES.put(OCCIDENTALE, "Colombia, Ecuador. Megasoma cỡ lớn vùng ven Thái Bình Dương.");
        NOTES.put(CAUCASUS, "Đông Nam Á. Ba sừng, cực hung dữ; ấu trùng cắn nhau.");
        NOTES.put(ATLAS, "Đông Nam Á. Ba sừng, cánh ánh đồng.");
        NOTES.put(MOELLENKAMPI, "Borneo. Chalcosoma sừng đầu cong đặc trưng.");
        NOTES.put(KABUTO, "Nhật Bản, Đông Á. Loài kinh điển, dễ nuôi nhất cho người mới.");
        NOTES.put(GRACILICORNIS, "Đông Nam Á. Bọ năm sừng, cánh vàng nâu.");
        NOTES.put(BIRMANICUS, "Myanmar, Thái Lan. Eupatorus cỡ nhỏ toàn thân đen.");
        NOTES.put(BECCARII, "Cao nguyên New Guinea. Ba sừng, thích mát.");
        NOTES.put(GIDEON, "Đông Nam Á. Bọ hai sừng phổ biến, hay đánh nhau.");
        NOTES.put(ULYSSES, "Úc, New Guinea. Xylotrupes sừng chẻ đôi.");
        NOTES.put(PORTERI, "Núi cao Colombia. Sừng dài cong vút, cánh vàng mượt.");
        NOTES.put(CLAVIGER, "Nam Mỹ. Sừng ngực hình chuỳ ba cạnh.");
        NOTES.put(EACUS, "Andes. Golofa nhỏ, sừng dựng đứng.");
        NOTES.put(AUGOSOMA, "Trung Phi. Bọ nhân mã, sừng dài cong.");
        NOTES.put(RHINOCEROS, "Đông Nam Á. Bọ kiến vương đục ngọn dừa.");
        NOTES.put(NASICORNIS, "Châu Âu. Bọ tê giác sống trong đống mùn cưa.");
        NOTES.put(ALOEUS, "Châu Mỹ. Bọ bò mộng với ba gai ngực.");
        NOTES.put(BARBAROSSA, "Úc, New Guinea. Đen bóng, sừng ngắn.");
        NOTES.put(DAVIDIS, "Núi Hoa Nam, Việt Nam. Hiếm, ưa mát.");
        NOTES.put(TITANUS, "Đông Nam Á. Kẹp kìm dẹt khoẻ; nhộng hoá đứng trong kén.");
        NOTES.put(HOPEI, "Đông Á. Ookuwagata, sống lâu nhiều năm, được giới nuôi săn size.");
        NOTES.put(CURVIDENS, "Himalaya, Đông Dương. Kìm cong tròn.");
        NOTES.put(ANTAEUS, "Himalaya. Kìm cong lớn, đen bóng.");
        NOTES.put(GRANDIS, "Lào, Việt Nam, Ấn Độ. Ookuwagata cỡ lớn nhất.");
        NOTES.put(ALCIDES, "Sumatra. Đầu rất to, lực kẹp mạnh.");
        NOTES.put(BUCEPHALUS, "Java. Kìm cong móc, hung dữ.");
        NOTES.put(RECTUS, "Nhật, Hàn, Trung. Kẹp kìm nhỏ rất phổ biến.");
        NOTES.put(SCHENKLINGI, "Đài Loan. Dorcus đen bóng.");
        NOTES.put(REICHEI, "Himalaya, Đông Nam Á. Cỡ nhỏ, ưa mát.");
        NOTES.put(GIRAFFA, "Ấn Độ tới Indonesia. Kẹp kìm dài nhất thế giới.");
        NOTES.put(INCLINATUS, "Nhật Bản. Kìm cưa, hoạt động sớm đầu hè.");
        NOTES.put(BISON, "New Guinea, Indonesia. Cánh có mảng cam.");
        NOTES.put(ZEBRA, "Đông Nam Á. Sọc vàng đen.");
        NOTES.put(SAVAGEI, "Châu Phi. Vệt vàng trên cánh.");
        NOTES.put(ASTACOIDES, "Ấn Độ, Đông Nam Á. Màu nâu vàng.");
        NOTES.put(CERVUS, "Châu Âu. Kìm như gạc hươu; ấu trùng sống nhiều năm trong gỗ mục.");
        NOTES.put(MIYAMA, "Núi Nhật Bản. Đầu có gờ, rất sợ nóng.");
        NOTES.put(ELAPHUS, "Đông Bắc Mỹ. Nâu đỏ, kìm mảnh dài.");
        NOTES.put(FORMOSANUS, "Đài Loan. Lucanus núi cao.");
        NOTES.put(METALLIFER, "Sulawesi. Ánh kim, kìm dài hơn thân.");
        NOTES.put(CYC_ELAPHUS, "Sumatra. Kìm cực dài và mảnh.");
        NOTES.put(MNISZECHI, "Trung Quốc, Đài Loan. Nâu vàng ánh nhẹ.");
        NOTES.put(ROSENBERGI, "Java. Cánh xanh ô liu vàng óng.");
        NOTES.put(ALLO_MOELL, "Myanmar. Allotopus xanh vàng quý hiếm.");
        NOTES.put(TARANDUS, "Châu Phi. Bóng như sơn mài, rung cơ khi bị chạm.");
        NOTES.put(MELLYI, "Trung Phi. Cánh vàng đen, đầu có u.");
        NOTES.put(MANDIBULARIS, "Sumatra, Borneo. Kìm cực dài, tính nóng.");
        NOTES.put(PARRYI, "Himalaya, Đông Nam Á. Nửa cánh màu vàng cam.");
        NOTES.put(CUVERA, "Himalaya, Hoa Nam. Viền cánh vàng.");
        NOTES.put(FEMORALIS, "Malaysia. Cánh viền nâu đỏ.");
        NOTES.put(SIVA, "Ấn Độ, Trung Quốc. Odontolabis đầu to.");
        NOTES.put(MUELLERI, "Úc, New Guinea. Kẹp kìm cầu vồng.");
        NOTES.put(ADOLPHINAE, "New Guinea. Nhỏ, ánh kim nhiều màu.");
        NOTES.put(WESTWOODI, "Himalaya. Kìm xoè như sừng trâu, rất được săn đón.");
        NOTES.put(DIDIERI, "Malaysia. Kìm dài ba nhánh.");
        NOTES.put(CRENATUS, "Đài Loan. Kìm cong nhiều răng.");
        NOTES.put(CHIASOGNATHUS, "Chile, Argentina. Loài Darwin từng ghi chép; kìm dài cong.");
        NOTES.put(NEOLUCANUS, "Trung Quốc, Việt Nam. Tròn, cánh dày, hay đi dưới đất.");
        NOTES.put(GOLIATUS, "Trung Phi. Bọ hoa nặng nhất thế giới.");
        NOTES.put(ORIENTALIS, "Đông Phi. Goliath hoa văn trắng đen.");
        NOTES.put(TORQUATA, "Trung Phi. Bọ hoa xanh đốm trắng, đực có sừng.");
        NOTES.put(POLYPHEMUS, "Tây và Trung Phi. Xanh lục đốm trắng.");
        NOTES.put(DERBYANA, "Đông và Nam Phi. Xanh lá viền trắng.");
        NOTES.put(RUCKERI, "Himalaya, Thái Lan. Đốm lớn trên cánh.");
        NOTES.put(MARGINATA, "Tây Phi. Nâu viền đen, rất dễ nuôi.");
        NOTES.put(GUTTATA, "Tây, Trung Phi. Xanh lốm đốm trắng.");
        NOTES.put(GRALLI, "Châu Phi. Nhiều màu rực rỡ, đực có sừng chữ Y.");
        NOTES.put(SPECIOSA, "Trung Đông. Xanh ánh kim như ngọc.");
    }

    public static String of(Species s) { return NOTES.getOrDefault(s, ""); }
}
