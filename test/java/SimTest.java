import com.example.beetle.core.*;
import java.util.*;

public class SimTest {
    static void check(boolean ok, String name) {
        if (!ok) throw new AssertionError(name);
        System.out.println("OK  " + name);
    }
    static void run(BeetleData b, Environment e, int days, Random r) {
        for (int i = 0; i < days; i++) BiologySimulator.onBiologicalTick(b, e, 1, r);
    }
    public static void main(String[] args) {
        Random r = new Random(1);
        for (Species s : Species.values()) {
            BeetleData b = BeetleData.wild(s, r);
            b.sex = BeetleData.Sex.MALE; b.bloodline = Bloodline.COMMON;
            double t = (s.tempLo + s.tempHi) / 2, h = 67;
            Environment e = new Environment(t, t, h, 1, s.needsWood());
            int total = s.eggDays + s.l1Days + s.l2Days + s.l3Days + s.prepupaDays + s.pupaDays
                    + s.teneralDays + s.dormancyDays;
            run(b, e, total + 2, r);
            System.out.printf("    %s: đỉnh %.1f g -> %.1f mm%n", s.latin, b.peakWeight, b.sizeMm);
            check(b.isAlive() && b.stage == Stage.ADULT, s + " đi hết vòng đời");
            check(b.deformity == Deformity.NONE && !b.deformed, s + " nuôi tốt thì không dị tật");
            check(b.peakWeight > 0.9 * s.maleMaxW, s + " đạt gần cân tối đa");
            BeetleData c = BeetleData.load(b.save());
            check(c.stage == b.stage && c.sizeMm == b.sizeMm && c.id.equals(b.id), s + " lưu/đọc NBT");
        }
        BeetleData l = BeetleData.wild(Species.HERCULES, r);
        l.stage = Stage.L1;
        BiologySimulator.onBiologicalTick(l, new Environment(22, 50, 65, 1, false), 1, r);
        check(!l.isAlive(), "mùn 50°C luộc chín ấu trùng");

        BeetleData hot = BeetleData.wild(Species.CAUCASUS, r);
        run(hot, new Environment(40, 40, 65, 1, false), 10, r);
        check(hot.deathCause.equals("Sốc nhiệt"), "sốc nhiệt");

        BeetleData dry = BeetleData.wild(Species.TITANUS, r);
        run(dry, new Environment(26, 26, 30, 1, false), 15, r);
        check(!dry.isAlive(), "trứng khô bị hỏng");

        BeetleData p = BeetleData.wild(Species.HERCULES, r);
        p.stage = Stage.PUPA; p.cellBroken = true;
        run(p, new Environment(22, 22, 65, 1, false), 60, r);
        check(!p.isAlive(), "kén sập không cứu thì chết");

        List<BeetleData> box = new ArrayList<>();
        for (int i = 0; i < 2; i++) { BeetleData x = BeetleData.wild(Species.TITANUS, r); x.stage = Stage.L3; box.add(x); }
        for (int i = 0; i < 300; i++) BiologySimulator.cannibalism(box, 1, r);
        check(box.stream().filter(BeetleData::isAlive).count() == 1, "cắn nhau còn 1 con");

        BeetleData m = adult(BeetleData.Sex.MALE), f = adult(BeetleData.Sex.FEMALE);
        BeetleData a = child(m, f, r), b2 = child(m, f, r);
        check(a.generation == 1 && a.inbreedingDepth == 0, "F1 không cận huyết");
        int depth = 0;
        for (int gen = 0; gen < 3; gen++) {
            a.sex = BeetleData.Sex.MALE; b2.sex = BeetleData.Sex.FEMALE;
            mature(a); mature(b2);
            BeetleData n1 = child(b2, a, r), n2 = child(b2, a, r);
            a = n1; b2 = n2; depth = a.inbreedingDepth;
        }
        check(depth == 3 && a.inbreedingPenaltySteps() == 1, "phạt cận huyết từ đời thứ 3");

        // giao phối, đẻ trứng
        BeetleData dad = adult(BeetleData.Sex.MALE), mum = adult(BeetleData.Sex.FEMALE);
        dad.species = mum.species = Species.TITANUS;
        dad.mandibleTied = true;
        check(BiologySimulator.mate(dad, mum, r) == BiologySimulator.PairResult.OK && mum.eggsLeft >= 8, "giao phối khi đã buộc kìm");
        BeetleData mum2 = BeetleData.load(mum.save());
        check(mum2.sire != null && mum2.sire.id.equals(dad.id), "lưu dữ liệu con đực");
        int budget = mum2.eggsLeft, laid = 0;
        for (int i = 0; i < 100; i++) if (BiologySimulator.tryLay(mum2, 1, r) != null) laid++;
        check(laid == budget, "đẻ đúng số trứng rồi dừng (" + laid + ")");
        int killed = 0;
        for (int i = 0; i < 200; i++) {
            BeetleData he = adult(BeetleData.Sex.MALE), she = adult(BeetleData.Sex.FEMALE);
            he.species = she.species = Species.TITANUS;
            she.jellyDays = 0;
            if (BiologySimulator.mate(he, she, r) == BiologySimulator.PairResult.FEMALE_KILLED) killed++;
        }
        check(killed > 50 && killed < 130, "không buộc kìm, cái chưa sẵn sàng hay bị kẹp (" + killed + "/200)");

        check(Fermentation.temperature(2, 22) == 50 && Fermentation.temperature(14, 22) < 27, "mùn ủ nóng rồi nguội");

        for (Species s : Species.values()) {
            check(BeetleData.wildAdult(s, r).sizeMm > 0, s + " F0 trưởng thành có size");
            check(BeetleData.wildLarva(s, r).stage.isFeedingLarva(), s + " F0 ấu trùng");
        }
        java.util.Set<Integer> ids = new java.util.HashSet<>();
        for (Species s : Species.values()) for (BeetleData.Sex x : BeetleData.Sex.values())
            for (Stage st : new Stage[]{Stage.PUPA, Stage.TENERAL, Stage.ADULT}) {
                BeetleData d = new BeetleData(); d.species = s; d.sex = x; d.stage = st; ids.add(d.modelId());
                d.bloodline = Bloodline.COLOR_MUTANT; ids.add(d.modelId());
            }
        check(Species.values().length == 80, "đủ 80 loài");
        check(ids.size() == 640, "mã model không trùng");

        BeetleData bag = adult(BeetleData.Sex.MALE);
        for (int i = 0; i < 400; i++) BiologySimulator.onCarried(bag, 1);
        check(!bag.isAlive(), "bọ trong túi vẫn già đi");

        newFeatures(r);
    }
    static void newFeatures(Random r) {
        check(Math.round(365 * BioTime.TICKS_PER_BIO_DAY) == 7 * 24000, "7 ngày Minecraft = 365 ngày thật");
        Species h = Species.HERCULES;
        check(h.minJarMl == 3200 && Species.KABUTO.minJarMl == 1400 && Species.RECTUS.minJarMl == 800
                && Species.CERVUS.minJarMl == 1400, "dung tích hũ tối thiểu");
        for (Species s : Species.values()) {
            check(s.eggDays >= 14 && s.eggDays <= 28 && s.pupaDays >= 28 && s.pupaDays <= 56
                    && s.teneralDays >= 7 && s.teneralDays <= 14 && s.dormancyDays >= 30
                    && s.dormancyDays <= 90 && s.l3Days >= 45, s + " mốc vòng đời hợp lý");
        }

        // Ba pha L3: mạt kỳ ngừng ăn và nhẹ đi, đỉnh cân được giữ lại
        BeetleData l = larva(Stage.L1);
        Environment good = new Environment(22, 22, 68, 1, false);
        run(l, good, h.l1Days + h.l2Days + 1, r);
        check(l.stage == Stage.L3 && l.l3Phase() == L3Phase.EARLY, "vào L3 sơ kỳ");
        run(l, good, (int) (h.l3Days * 0.5), r);
        check(l.l3Phase() == L3Phase.MID && l.isEating(), "L3 trung kỳ còn ăn");
        run(l, good, (int) (h.l3Days * 0.45), r);
        check(l.l3Phase() == L3Phase.LATE && !l.isEating() && l.weight < 0.93 * l.peakWeight,
                "L3 mạt kỳ ngả vàng, ngừng ăn, nhẹ đi");
        double hp = l.health;
        run(l, new Environment(22, 22, 68, 0, false), 5, r);
        check(l.health >= hp, "mạt kỳ không chết đói");

        // Sốc vi sinh
        BeetleData first = larva(Stage.L1);
        check(!first.moveToSubstrate(false, false, r) && first.gutSeeded, "hũ đầu tiên không sốc");
        check(!first.moveToSubstrate(true, false, r), "đã trộn mùn cũ không sốc");
        check(!first.moveToSubstrate(false, true, r), "bình Kinshi không sốc");
        first.stage = Stage.L2;
        first.weight = first.peakWeight = 8;
        check(first.moveToSubstrate(false, false, r), "chuyển hũ không trộn mùn cũ thì sốc");
        double mc = BioTime.mcDays(first.shockDays);
        check(mc >= 1 && mc <= 2, "sốc kéo dài 1-2 ngày Minecraft");
        BeetleData reloaded = BeetleData.load(first.save());
        check(reloaded.shockDays == first.shockDays && reloaded.gutSeeded, "lưu trạng thái sốc");
        double w = first.weight, days = first.stageDays;
        run(first, good, 30, r);
        check(first.stageDays == days && first.weight < w, "đang sốc: đứng phát triển, sụt cân");
        run(first, good, 80, r);
        check(first.shockDays == 0 && first.stageDays > days, "hết sốc thì lớn tiếp");

        // Hũ chật: còi cọc và dị tật
        int deformed = 0;
        double smallPeak = 0, bigPeak = 0;
        for (int i = 0; i < 40; i++) {
            BeetleData small = larva(Stage.L3), big = larva(Stage.L3);
            run(small, new Environment(22, 22, 68, 1, false, 800), h.l3Days + h.prepupaDays + h.pupaDays + 3, r);
            run(big, new Environment(22, 22, 68, 1, false, 3200), h.l3Days + h.prepupaDays + h.pupaDays + 3, r);
            check0(big.deformity == Deformity.NONE, "hũ đủ rộng không dị tật");
            smallPeak = small.peakWeight;
            bigPeak = big.peakWeight;
            if (small.deformity != Deformity.NONE) deformed++;
        }
        check(smallPeak < 0.8 * bigPeak, "hũ 800ml làm Hercules còi cọc");
        check(deformed > 20, "hũ chật hay gây dị tật (" + deformed + "/40)");

        // Khay kén khô cũng gây dị tật, lưu/đọc được
        BeetleData dry = larva(Stage.PUPA);
        dry.artificialCell = true;
        run(dry, new Environment(22, 22, 0, 1, false), h.pupaDays + 2, r);
        check(dry.stress >= 0.85, "kén khô tích luỹ căng thẳng cao");
        dry.deform(Deformity.SHORT_HORN);
        check(BeetleData.load(dry.save()).deformity == Deformity.SHORT_HORN, "lưu dạng dị tật");

        // Dữ liệu v2.0.0: chỉ có cờ Deformed
        BeetleData old = larva(Stage.ADULT);
        old.deformed = true;
        net.minecraft.nbt.CompoundTag tag = old.save();
        tag.remove("Deformity");
        check(BeetleData.load(tag).deformity == Deformity.CURVED_HORN, "đọc dị tật kiểu v2");

        // Bọ thả tự do: cứng vỏ, ngủ đông rồi thành thục
        BeetleData young = larva(Stage.TENERAL);
        for (int i = 0; i < h.teneralDays + h.dormancyDays + 2; i++) BiologySimulator.ageFree(young, 1);
        check(young.stage == Stage.ADULT, "bọ non tự cứng vỏ, hết ngủ đông");

        for (Habitat.Zone z : Habitat.Zone.values()) {
            check(Habitat.pick(z, s -> true, r) != null, "sinh cảnh " + z + " có loài");
        }
        for (Species s : Species.values()) {
            check0(Habitat.lives(s, Habitat.Zone.JUNGLE) || Habitat.lives(s, Habitat.Zone.FOREST),
                    s + " có nơi sinh sống");
        }
        check(Habitat.pick(Habitat.Zone.COOL, s -> s.family == Species.Family.CETONIINAE, r) == null,
                "vùng lạnh không có bọ hoa");
    }
    static BeetleData larva(Stage st) {
        BeetleData d = new BeetleData();
        d.stage = st;
        if (st == Stage.L3) d.weight = d.peakWeight = 30;
        if (st == Stage.PUPA) d.weight = d.peakWeight = 120;
        return d;
    }
    static void check0(boolean ok, String name) { if (!ok) throw new AssertionError(name); }
    static void mature(BeetleData d) { d.stage = Stage.ADULT; d.jellyDays = 7; d.health = 100; d.deathCause = ""; }
    static BeetleData adult(BeetleData.Sex s) { BeetleData d = new BeetleData(); d.sex = s; mature(d); return d; }
    static BeetleData child(BeetleData x, BeetleData y, Random r) {
        BeetleData mo = x.sex == BeetleData.Sex.FEMALE ? x : y;
        return BeetleData.breed(mo, mo == x ? y : x, r);
    }
}
