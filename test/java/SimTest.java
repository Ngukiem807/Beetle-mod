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
            int total = s.eggDays + s.l1Days + s.l2Days + s.l3Days + s.prepupaDays + s.pupaDays + s.dormancyDays;
            run(b, e, total + 2, r);
            System.out.printf("    %s: đỉnh %.1f g -> %.1f mm%n", s.latin, b.peakWeight, b.sizeMm);
            check(b.isAlive() && b.stage == Stage.ADULT, s + " đi hết vòng đời");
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
            for (Stage st : new Stage[]{Stage.PUPA, Stage.DORMANT, Stage.ADULT}) {
                BeetleData d = new BeetleData(); d.species = s; d.sex = x; d.stage = st; ids.add(d.modelId());
                d.bloodline = Bloodline.COLOR_MUTANT; ids.add(d.modelId());
            }
        check(Species.values().length == 80, "đủ 80 loài");
        check(ids.size() == 640, "mã model không trùng");

        BeetleData bag = adult(BeetleData.Sex.MALE);
        for (int i = 0; i < 400; i++) BiologySimulator.onCarried(bag, 1);
        check(!bag.isAlive(), "bọ trong túi vẫn già đi");
    }
    static void mature(BeetleData d) { d.stage = Stage.ADULT; d.jellyDays = 7; d.health = 100; d.deathCause = ""; }
    static BeetleData adult(BeetleData.Sex s) { BeetleData d = new BeetleData(); d.sex = s; mature(d); return d; }
    static BeetleData child(BeetleData x, BeetleData y, Random r) {
        BeetleData mo = x.sex == BeetleData.Sex.FEMALE ? x : y;
        return BeetleData.breed(mo, mo == x ? y : x, r);
    }
}
