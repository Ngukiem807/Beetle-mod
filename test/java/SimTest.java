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
            b.sex = BeetleData.Sex.MALE; b.genome = Genome.average();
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
        for (int i = 0; i < 200; i++) if (BiologySimulator.tryLay(mum2, 1, r) != null) laid++;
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
                d.genome = Genome.average().with(Genome.Color.MUTANT); ids.add(d.modelId());
            }
        check(Species.values().length == 80, "đủ 80 loài");
        check(ids.size() == 640, "mã model không trùng");

        BeetleData bag = adult(BeetleData.Sex.MALE);
        for (int i = 0; i < 400; i++) BiologySimulator.onCarried(bag, 1);
        check(!bag.isAlive(), "bọ trong túi vẫn già đi");

        newFeatures(r);
        phaseTwo(r);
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

        phaseThree(r);
        phaseFour(r);
    }
    static void phaseFour(Random r) {
        for (Species s : Species.values()) {
            BeetleData f = adult(BeetleData.Sex.FEMALE);
            f.species = s;
            f.jellyDays = 7 + r.nextInt(30);
            f.proteinFeeds = r.nextInt(6);
            int n = BiologySimulator.eggBudget(f);
            check0(n >= 20 && n <= 80, s + " lứa " + n);
        }
        check(true, "mỗi lứa 20-80 trứng");

        BeetleData mum = adult(BeetleData.Sex.FEMALE), dad = adult(BeetleData.Sex.MALE);
        mum.species = dad.species = Species.KABUTO;
        int infertile = 0, lethal = 0;
        Genome carrier = Genome.decode(Genome.average().encode().substring(0, 22) + "10");
        mum.genome = dad.genome = carrier;
        for (int i = 0; i < 2000; i++) {
            BeetleData egg = BeetleData.breed(mum, dad, r);
            if (!egg.fertile) infertile++;
            if (egg.genome.lethalHomozygous()) lethal++;
        }
        check(infertile > 100 && infertile < 600, "một phần trứng không thụ tinh (" + infertile + "/2000)");
        check(lethal > 380 && lethal < 620, "bố mẹ cùng mang gene chết: khoảng 1/4 con chết (" + lethal + ")");
        check(Genome.decode(Genome.average().encode().substring(0, 22)).encode().length() == 24, "đọc gene bản cũ");

        Environment good = new Environment(22, 22, 68, 1, false);
        BeetleData blank = larva(Stage.EGG);
        blank.fertile = false;
        blank.species = Species.KABUTO;
        run(blank, new Environment(22, 22, 65, 1, false), Species.KABUTO.eggDays * 2, r);
        check(!blank.isAlive() && blank.stage == Stage.EGG, "trứng không thụ tinh không nở");
        BeetleData doomed = larva(Stage.L1);
        doomed.genome = Genome.decode(Genome.average().encode().substring(0, 22) + "11");
        run(doomed, good, Species.HERCULES.l1Days, r);
        check(!doomed.isAlive(), "gene chết đồng hợp: chết ở L1");

        Vessel pine = new Vessel(Vessel.Kind.JAR, 800);
        pine.fill(Vessel.Substrate.CONIFER, 22, r);
        BeetleData eater = larva(Stage.L2);
        eater.weight = eater.peakWeight = 10;
        pine.insert(eater, r);
        for (int i = 0; i < 40; i++) pine.tick(22, 65, 1, r);
        check(eater.health < 60 || !eater.isAlive(), "mùn lá kim gây độc");
        check(!pine.canSeed(), "không lấy mùn độc làm mồi");

        check(Humidity.loss(30, 35, 1) > 3 * Humidity.loss(22, 80, 1), "nóng khô bay hơi nhanh hơn nhiều");
        check(Math.abs(Humidity.loss(22, 65, 1) - 0.45) < 0.08, "22°C, 65% mất khoảng 0,45%/ngày");

        BeetleData big = sized(Species.HERCULES, Genome.average().withSize(2).withHorn(4), 180, r);
        BeetleData small = sized(Species.HERCULES, Genome.average().withSize(0).withHorn(0), 40, r);
        int wins = 0;
        for (int i = 0; i < 100; i++) if (Sumo.winner(big, small, r) == 0) wins++;
        check(wins > 90, "con to thắng sumo (" + wins + "/100)");

        double lowest = 1;
        for (int t = 0; t < 4000; t += 7) {
            double[] p = Burrow.path(12345, t);
            for (double v : p) check0(v >= 0 && v <= 1, "đường hang nằm trong hũ");
            lowest = Math.min(lowest, p[1]);
        }
        check(lowest < 0.15, "ấu trùng đào xuống đáy");

        Vessel aged = new Vessel(Vessel.Kind.JAR, 800);
        aged.lastTime = 123456789L;
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        aged.save(tag);
        Vessel back = new Vessel(Vessel.Kind.JAR, 800);
        back.load(tag);
        check(back.lastTime == 123456789L, "hũ nhớ thời điểm cập nhật");
    }

    static void phaseThree(Random r) {
        // Biome: mọi loài có nơi sống, vùng nào cũng có loài đặc hữu
        for (Species s : Species.values()) {
            check0(!Habitat.regions(s).isEmpty(), s + " có biome");
            check0(!SpeciesNotes.of(s).isEmpty(), s + " có chú thích");
        }
        for (Habitat.Region region : Habitat.Region.values()) {
            int only = 0;
            for (Species s : Species.values()) if (Habitat.exclusive(s) && Habitat.lives(s, region)) only++;
            check0(only >= 2, region + " có ít nhất 2 loài đặc hữu (" + only + ")");
            Species picked = Habitat.pick(region, x -> true, r);
            check0(picked != null && Habitat.lives(picked, region), region + " chọn đúng loài");
        }
        check(true, "16 biome, mỗi biome >= 2 loài đặc hữu, đủ 80 chú thích");
        check(!Habitat.lives(Species.HERCULES, Habitat.Region.FOREST) && Habitat.exclusive(Species.HERCULES),
                "Hercules chỉ ở Jungle");

        // Tính nóng
        Temper t = new Temper();
        check(t.pinchChance(Species.TITANUS, true, false) == 0, "mới chạm thì không kẹp");
        t.disturb(5);
        check(t.pinchChance(Species.TITANUS, true, false) > 0.5, "làm phiền nhiều thì dễ kẹp");
        check(t.pinchChance(Species.HERCULES, true, false) == 0 && t.pinchChance(Species.TITANUS, true, true) == 0,
                "bọ hung không kẹp, buộc kìm thì không kẹp");
        t.calm(600);
        check(t.level() == 0, "để yên thì nguôi");
        check(Temper.pinchDamage(110, true) > Temper.pinchDamage(40, true), "kìm lớn kẹp đau hơn");

        // Kỷ lục
        Records records = new Records();
        BeetleData d = sized(Species.HERCULES, Genome.average(), 130, r);
        d.sex = BeetleData.Sex.MALE;
        check(records.submit(d) && !records.submit(d), "kỷ lục mới chỉ tính một lần");
        BeetleData l = larva(Stage.L3);
        l.species = Species.KABUTO;
        check(records.submit(l) && records.seenCount() == 2, "kỷ lục cân ấu trùng");
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        records.save(tag);
        Records again = Records.load(tag);
        check(again.seenCount() == 2 && again.get(Species.HERCULES).male == d.sizeMm, "lưu/đọc kỷ lục");
    }

    static void phaseTwo(Random r) {
        // Di truyền
        Genome g = Genome.wild(r);
        check(Genome.decode(g.encode()).encode().equals(g.encode()), "mã gene lưu/đọc");
        Genome red = Genome.average().with(Genome.Eye.RED), black = Genome.average();
        Genome f1 = Genome.cross(red, black, new Random(3));
        check(f1.eye() == Genome.Eye.BLACK && f1.carried().contains("mắt Đỏ"), "F1 mang gene mắt đỏ lặn");
        int reds = 0;
        for (int i = 0; i < 2000; i++) if (Genome.cross(f1, f1, r).eye() == Genome.Eye.RED) reds++;
        check(reds > 400 && reds < 600, "F2 phân ly mắt đỏ khoảng 1/4 (" + reds + "/2000)");

        // Chọn giống nhiều đời thì tiềm năng size tăng
        java.util.List<Genome> pool = new java.util.ArrayList<>();
        for (int i = 0; i < 20; i++) pool.add(Genome.wild(r));
        double start = pool.stream().mapToDouble(Genome::sizeScore).average().orElse(0);
        for (int gen = 0; gen < 10; gen++) {
            pool.sort((x, y) -> Double.compare(y.sizeScore(), x.sizeScore()));
            java.util.List<Genome> next = new java.util.ArrayList<>();
            for (int i = 0; i < 20; i++) next.add(Genome.cross(pool.get(r.nextInt(4)), pool.get(r.nextInt(4)), r));
            pool = next;
        }
        double end = pool.stream().mapToDouble(Genome::sizeScore).average().orElse(0);
        check(end > start + 0.25, String.format("chọn giống tăng size %.2f -> %.2f", start, end));

        // Chiều dài nằm trong khoảng thực tế của mọi loài
        for (Species s : Species.values()) {
            BeetleData big = sized(s, Genome.average().withSize(2).withBuild(2).withHorn(4), s.maleMaxW * 1.5, r);
            BeetleData tiny = sized(s, Genome.average().withSize(0), s.maleMaxW * 0.15, r);
            check0(big.sizeMm <= s.maleMaxMm * 1.016 && big.sizeMm >= s.maleMaxMm * 0.96, s + " chạm kỷ lục " + big.sizeMm);
            check0(tiny.sizeMm >= s.maleMinMm * 0.9 && tiny.sizeMm <= s.maleMinMm * 1.12, s + " cỡ nhỏ nhất " + tiny.sizeMm);
            check0(SizeModel.rank(big).equals("S") && SizeModel.rank(tiny).equals("C"), s + " xếp hạng");
            check0(!s.hasWeapon() || SizeModel.weaponScale(big) > 1.6 * SizeModel.weaponScale(tiny), s + " sừng tỉ lệ size");
        }
        check(true, "80 loài: size trong khoảng thực tế, sừng tăng theo size");

        // Ép size bằng nhiệt: mát thì to hơn nhưng lâu hơn
        double[] cool = rearL3(Species.HERCULES, 20.3, Vessel.Substrate.FLAKE);
        double[] warm = rearL3(Species.HERCULES, 23.8, Vessel.Substrate.FLAKE);
        double[] rich = rearL3(Species.HERCULES, 20.3, Vessel.Substrate.SUPER_FLAKE);
        check(cool[0] > warm[0] * 1.05, String.format("mát to hơn: %.0f g / %.0f g", cool[0], warm[0]));
        check(cool[1] > warm[1], String.format("mát lâu hơn: %.0f / %.0f ngày", cool[1], warm[1]));
        check(rich[0] > cool[0] * 1.02, "Super Flake to hơn");

        // Hũ nuôi
        Vessel jar = new Vessel(Vessel.Kind.JAR, 800);
        BeetleData l = larva(Stage.L2);
        l.gutSeeded = true;
        check(jar.reject(l) != null, "hũ chưa có mùn thì không nhận");
        jar.fill(Vessel.Substrate.FLAKE, 22, r);
        check(jar.reject(l) == null && jar.insert(l, r), "chuyển sang mùn mới 100% thì sốc");
        check(jar.reject(larva(Stage.L1)) != null, "mỗi hũ một con");
        jar.beetles.remove(l);
        jar.removed(l);
        l.shockDays = 0;
        check(!jar.insert(l, r), "bỏ lại đúng hũ cũ thì không sốc");
        Vessel fresh = new Vessel(Vessel.Kind.JAR, 1400);
        fresh.fill(Vessel.Substrate.FLAKE, 22, r);
        check(fresh.acclimate(), "trộn mùn cũ");
        jar.beetles.remove(l);
        check(!fresh.insert(l, r), "hũ đã cấy vi sinh thì không sốc");
        Vessel kinshi = new Vessel(Vessel.Kind.KINSHI, 800);
        check(kinshi.reject(larva(Stage.L1)) != null, "Kinshi chưa khoét lỗ");

        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        fresh.save(tag);
        Vessel again = new Vessel(Vessel.Kind.JAR, 1400);
        again.load(tag);
        check(again.acclimated && again.substrate == Vessel.Substrate.FLAKE, "lưu/đọc trạng thái hũ");
        double h = again.humidity, h2 = fresh.humidity;
        again.tick(22, 75, 20, r);
        fresh.tick(22, Double.NaN, 20, r);
        check(h - again.humidity < h2 - fresh.humidity, "tủ có mút ẩm thì giữ ẩm tốt hơn");

        // Khay kén
        Vessel cell = new Vessel(Vessel.Kind.CELL, 0);
        BeetleData pupa = larva(Stage.PUPA);
        check(cell.reject(pupa) != null, "chưa khoét thì không nhận nhộng");
        cell.carve = Vessel.CARVED;
        check(cell.reject(pupa) == null, "khoét xong nhận nhộng");
        cell.insert(pupa, r);
        cell.tick(22, Double.NaN, 1, r);
        for (int i = 0; i < 30; i++) cell.tick(22, Double.NaN, 1, r);
        check(pupa.stress > 0.3, "khay khô gây căng thẳng");
    }

    static BeetleData sized(Species s, Genome g, double weight, Random r) {
        BeetleData d = new BeetleData();
        d.species = s;
        d.genome = g;
        d.stage = Stage.ADULT;
        d.peakWeight = d.weight = weight;
        d.sizeMm = SizeModel.length(d, r);
        return d;
    }

    /** Nuôi từ đầu L3 tới tiền nhộng trong hũ 3200ml. @return {cân đỉnh, số ngày} */
    static double[] rearL3(Species s, double temp, Vessel.Substrate soil) {
        Random r = new Random(7);
        BeetleData d = larva(Stage.L3);
        Vessel jar = new Vessel(Vessel.Kind.JAR, 3200);
        jar.fill(soil, temp, r);
        jar.acclimate();
        jar.insert(d, r);
        int days = 0;
        while (d.isAlive() && d.stage == Stage.L3 && days < 2000) {
            jar.addWater(68 - jar.humidity);
            if (jar.food < 0.3) jar.fill(soil, temp, r);
            jar.tick(temp, Double.NaN, 1, r);
            days++;
        }
        return new double[]{d.peakWeight, days};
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
