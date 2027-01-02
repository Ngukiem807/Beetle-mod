package com.example.beetle.core;

import com.example.beetle.core.BeetleData.Sex;
import java.util.List;
import java.util.Random;

/** Toàn bộ logic sinh học. Không phụ thuộc Level nên test được ngoài game. */
public final class BiologySimulator {
    private BiologySimulator() {}

    /** @param days số ngày sinh học trôi qua, nên <= 1 */
    public static void onBiologicalTick(BeetleData b, Environment env, double days, Random rng) {
        if (!b.isAlive()) return;
        double temp = b.stage.isFeedingLarva() ? env.larvaTemp() : env.airTemp();

        heatAndCold(b, env, temp, days);
        if (!b.isAlive()) return;
        stress(b, env, temp, days);

        // Sốc vi sinh: bỏ ăn, sụt cân nhẹ, đứng phát triển
        if (b.shockDays > 0) {
            if (b.stage.isFeedingLarva()) {
                b.shockDays = Math.max(0, b.shockDays - days);
                b.weight *= Math.pow(0.999, days);
                return;
            }
            b.shockDays = 0;
        }
        // Ấu trùng nuôi mát phát triển chậm hơn, nuôi ấm nhanh hơn
        b.stageDays += b.stage.isFeedingLarva() ? days * SizeModel.developmentRate(b.species, temp) : days;

        switch (b.stage) {
            case EGG -> egg(b, env, days);
            case L1, L2, L3 -> larva(b, env, temp, days);
            case PREPUPA -> prepupa(b);
            case PUPA -> pupa(b, days, rng);
            case TENERAL -> teneral(b);
            case DORMANT -> dormant(b);
            case ADULT -> adult(b, days);
        }
    }

    private static void heatAndCold(BeetleData b, Environment env, double temp, double days) {
        // Mùn đang sinh nhiệt: "luộc chín" ấu trùng
        if (b.stage.isFeedingLarva() && env.substrateTemp() >= 40) {
            b.kill("Bị luộc chín trong mùn chưa nguội");
            return;
        }
        if (temp > 30 && b.mutation != Mutation.EMBER) {
            b.damage((temp - 30) * 4 * days, "Sốc nhiệt");
            if (b.stage.isFeedingLarva()) b.weight *= Math.pow(0.99, days);
        } else if (temp < 10 && b.mutation != Mutation.FROST) {
            b.damage((10 - temp) * days, "Nhiễm lạnh");
        } else if (temp >= b.species.tempLo && temp <= b.species.tempHi) {
            b.health = Math.min(100, b.health + days);
        }
    }

    /** Căng thẳng sinh lý ở giai đoạn tạo hình sừng/cánh: nóng, khô, hũ chật. */
    private static void stress(BeetleData b, Environment env, double temp, double days) {
        if (b.stage != Stage.L3 && b.stage != Stage.PREPUPA && b.stage != Stage.PUPA) return;
        Species s = b.species;
        if (temp > s.tempHi + 2) b.stress += (temp - s.tempHi - 2) * 0.002 * days;
        double dry = s.humidLo - 10 - env.humidity();
        if (dry > 0) b.stress += dry * 0.0004 * days;
        if (b.stage == Stage.L3 && jarTooSmall(env, s)) {
            b.stress += (1 - (double) env.jarMl() / s.minJarMl) * 1.2 / s.l3Days * days;
        }
    }

    private static boolean jarTooSmall(Environment env, Species s) {
        return env.jarMl() > 0 && env.jarMl() < s.minJarMl;
    }

    private static void egg(BeetleData b, Environment env, double days) {
        if (!b.fertile) { // trông như trứng thường, rồi lặng lẽ hỏng
            if (b.stageDays > b.species.eggDays * 1.6) b.kill("Trứng không nở");
            return;
        }
        if (env.humidity() < 60 || env.humidity() > 70) {
            double off = env.humidity() < 60 ? 60 - env.humidity() : env.humidity() - 70;
            b.eggRot += off * 0.004 * days;
            if (b.eggRot >= 1) b.kill(env.humidity() < 60 ? "Trứng khô héo" : "Trứng thối mốc");
        }
        if (b.isAlive() && b.stageDays >= b.species.eggDays) advance(b);
    }

    private static void larva(BeetleData b, Environment env, double temp, double days) {
        Species s = b.species;
        if (b.stage == Stage.L1 && b.genome.lethalHomozygous() && b.stageDays > s.l1Days * 0.5
                || b.stage == Stage.L2 && b.weak && b.stageDays > s.l2Days * 0.3) {
            b.kill("Chết không rõ nguyên nhân");
            return;
        }
        if (env.toxic()) {
            b.damage(2.5 * days, "Trúng độc gỗ lá kim");
            b.weight *= Math.pow(0.995, days);
            if (!b.isAlive()) return;
        }
        L3Phase phase = b.l3Phase();
        boolean feeding = phase != L3Phase.LATE;
        if (feeding && env.food() <= 0) b.damage(2 * days, "Chết đói");
        if (env.humidity() < s.humidLo - 15 || env.humidity() > s.humidHi + 15) {
            b.damage(1.5 * days, "Độ ẩm mùn sai kéo dài");
        }

        // Chỉ kẹp kìm ăn gỗ mục mới ăn được nấm; loài chuyên gỗ ăn mùn thường thì chậm lớn
        if (env.kinshi() && !s.needsWood()) b.damage(3 * days, "Sai thức ăn (bình Kinshi)");

        if (!feeding) {
            // Ngả vàng: thải sạch ruột, nhẹ đi khoảng 12% so với đỉnh
            double floor = b.peakWeight * 0.88;
            double loss = b.peakWeight * 0.12 * days / ((1 - L3Phase.LATE_START) * s.l3Days);
            if (b.weight > floor) b.weight = Math.max(floor, b.weight - loss);
        } else {
            grow(b, env, temp, days, phase);
        }
        b.peakWeight = Math.max(b.peakWeight, b.weight);
        if (b.stage == Stage.L3) {
            b.l3TempSum += temp * days;
            b.l3TempDays += days;
        }

        int need = b.stage == Stage.L1 ? s.l1Days : b.stage == Stage.L2 ? s.l2Days : s.l3Days;
        if (b.isAlive() && b.stageDays >= need) advance(b);
    }

    private static void grow(BeetleData b, Environment env, double temp, double days, L3Phase phase) {
        Species s = b.species;
        double q = quality(s, temp, env);
        if (!env.kinshi() && s.diet == Species.Diet.KINSHI_OR_WOOD) q *= 0.6;
        double max = SizeModel.geneticMaxWeight(b) * SizeModel.temperatureFactor(s, temp);
        if (env.kinshi() && s.needsWood()) max *= 1.08;
        if (env.quality() > 1) max *= 1 + 0.4 * (env.quality() - 1); // Super Flake: +6% cân
        // Hũ chật: còi cọc
        if (b.stage == Stage.L3 && jarTooSmall(env, s)) max *= 0.6 + 0.4 * env.jarMl() / s.minJarMl;
        // hũ đại 5 lít cho loài khổng lồ thêm 4% cân nặng
        if (b.stage == Stage.L3 && env.jarMl() >= 5000 && s.minJarMl >= 3200) max *= 1.04;

        double cap, baseRate, duration;
        switch (b.stage) {
            case L1 -> { cap = 0.04; baseRate = 0.08; duration = s.l1Days; }
            case L2 -> { cap = 0.20; baseRate = 0.07; duration = s.l2Days; }
            default -> {
                boolean early = phase == L3Phase.EARLY;
                cap = early ? 0.60 : 1.00;
                baseRate = 0.018;
                duration = s.l3Days * (early ? L3Phase.MID_START : L3Phase.LATE_START - L3Phase.MID_START);
            }
        }
        double rate = Math.max(baseRate, 3.5 / duration);
        double target = max * cap * (0.45 + 0.55 * q);
        if (env.food() > 0 && temp <= 30) {
            // Tiến dần tới target; môi trường xấu làm target thấp nên có thể sụt cân
            b.weight += (target - b.weight) * (1 - Math.exp(-rate * days));
        } else {
            b.weight *= Math.pow(0.995, days);
        }
    }

    private static double quality(Species s, double temp, Environment env) {
        double tOff = Math.max(0, Math.max(s.tempLo - temp, temp - s.tempHi));
        double hOff = Math.max(0, Math.max(s.humidLo - env.humidity(), env.humidity() - s.humidHi));
        double t = Math.max(0, 1 - tOff / 8.0);
        double h = Math.max(0, 1 - hOff / 30.0);
        return t * h * (env.food() > 0.1 ? 1 : env.food() * 10) * Math.min(1, env.quality());
    }

    private static void prepupa(BeetleData b) {
        // Sút thêm khi nén kén; size vẫn tính theo đỉnh cân
        double done = Math.min(1, b.stageDays / b.species.prepupaDays);
        b.weight = Math.min(b.weight, b.peakWeight * (0.90 - 0.08 * done));
        if (b.stageDays >= b.species.prepupaDays) advance(b);
    }

    private static void pupa(BeetleData b, double days, Random rng) {
        if (b.cellBroken && !b.artificialCell) {
            b.damage(200.0 / b.species.pupaDays * days, "Nhộng chết do sập kén");
        }
        if (!b.isAlive() || b.stageDays < b.species.pupaDays) return;
        if (b.deformity == Deformity.NONE && rng.nextDouble() < Math.min(0.85, b.stress)) {
            b.deform(Deformity.pick(b.species, b.sex == Sex.MALE, rng));
        }
        b.sizeMm = computeSize(b, rng);
        advance(b);
    }

    private static void teneral(BeetleData b) {
        if (b.stageDays >= b.species.teneralDays) advance(b);
    }

    private static void dormant(BeetleData b) {
        if (b.stageDays >= b.species.dormancyDays) advance(b);
    }

    private static void adult(BeetleData b, double days) {
        b.adultDays += days;
        if (b.jellyStock > 0) {
            double eaten = Math.min(days, b.jellyStock);
            double before = b.jellyDays;
            b.jellyDays += eaten;
            // trừ 1 phần jelly mỗi khi đủ tròn một ngày ăn
            b.jellyStock -= (int) (Math.floor(b.jellyDays) - Math.floor(before));
        }
        if (b.diarrhea > 0) {
            b.diarrhea = Math.max(0, b.diarrhea - days);
            b.lifeLost += days * 4;
        }
        if (b.adultDays + b.lifeLost >= b.species.adultDays) b.kill("Hết tuổi thọ");
    }

    /** Chiều dài (mm), xem {@link SizeModel}. */
    public static double computeSize(BeetleData b, Random rng) {
        return SizeModel.length(b, rng);
    }

    private static void advance(BeetleData b) {
        b.stage = b.stage.next();
        b.stageDays = 0;
    }

    /** Kén bị sập (đập hộp, đào bới). */
    public static void collapseCell(BeetleData b, Random rng) {
        if (b.stage != Stage.PUPA && b.stage != Stage.PREPUPA) return;
        b.cellBroken = true;
        b.artificialCell = false;
        double roll = rng.nextDouble();
        if (roll < 0.25) b.kill("Nhộng chết do sập kén");
        else if (roll < 0.70) b.deform(Deformity.pick(b.species, b.sex == Sex.MALE, rng));
    }

    /** Lôi bọ đang ngủ đông ra ngoài hoặc ép ăn. */
    public static void disturbDormant(BeetleData b, Random rng) {
        if (b.stage != Stage.DORMANT) return;
        double done = b.stageDays / b.species.dormancyDays;
        b.damage(40 + 40 * (1 - done) + rng.nextInt(30), "Stress khi đang ngủ đông");
    }

    /** Động vào bọ non khi vỏ còn mềm: dễ nhăn cánh. */
    public static void disturbTeneral(BeetleData b, Random rng) {
        if (b.stage != Stage.TENERAL || b.deformity != Deformity.NONE) return;
        if (rng.nextDouble() < 0.35) b.deform(Deformity.WRINKLED_ELYTRA);
    }

    /** Bọ thả ngoài tự nhiên: chỉ già đi và cứng vỏ, không xét hộp nuôi. */
    public static void ageFree(BeetleData b, double days) {
        if (!b.isAlive() || !b.stage.isImago()) return;
        b.stageDays += days;
        switch (b.stage) {
            case TENERAL -> teneral(b);
            case DORMANT -> dormant(b);
            default -> adult(b, days);
        }
    }

    /** Nuôi chung ấu trùng L2/L3 của loài hung dữ: cắn nhau. */
    public static void cannibalism(List<BeetleData> box, double days, Random rng) {
        List<BeetleData> fighters = box.stream()
                .filter(b -> b.isAlive() && b.species.cannibal
                        && (b.stage == Stage.L2 || b.stage == Stage.L3))
                .toList();
        if (fighters.size() < 2) return;
        double chance = 1 - Math.exp(-0.05 * (fighters.size() - 1) * days);
        if (rng.nextDouble() < chance) {
            fighters.stream().min((a, c) -> Double.compare(a.weight, c.weight))
                    .ifPresent(v -> v.kill("Bị ấu trùng khác cắn chết"));
        }
    }

    public enum PairResult { OK, NOT_READY, INVALID, FEMALE_KILLED }

    /** Ghép đôi. Kẹp kìm đực chưa buộc kìm có thể kẹp chết con cái. */
    public static PairResult pair(BeetleData male, BeetleData female, Random rng) {
        if (male.species != female.species || male.sex != Sex.MALE || female.sex != Sex.FEMALE
                || !male.isAlive() || !female.isAlive()) return PairResult.INVALID;
        boolean ready = male.readyToMate() && female.readyToMate();
        if (male.species.isStag() && !male.mandibleTied && rng.nextDouble() < (ready ? 0.05 : 0.45)) {
            female.kill("Bị con đực kẹp chết");
            return PairResult.FEMALE_KILLED;
        }
        return ready ? PairResult.OK : PairResult.NOT_READY;
    }

    public static final double DAYS_PER_EGG = 1.5;

    /** Jelly càng lâu và càng giàu đạm thì đẻ càng nhiều. */
    /** Một lứa 20-80 trứng: bọ hoa đẻ nhiều, kẹp kìm ít; ăn thạch và đạm thì đẻ nhiều hơn. */
    public static int eggBudget(BeetleData female) {
        int base = switch (female.species.family) {
            case CETONIINAE -> 40;
            case DYNASTINAE -> 30;
            case LUCANIDAE -> 20;
        };
        return Math.min(80, base + (int) Math.min(25, female.jellyDays) + Math.min(25, female.proteinFeeds * 5));
    }

    /** Ghép đôi và ghi lại con đực vào con cái nếu thành công. */
    public static PairResult mate(BeetleData male, BeetleData female, Random rng) {
        PairResult result = pair(male, female, rng);
        if (result == PairResult.OK) {
            female.sire = BeetleData.load(male.save());
            female.eggsLeft = eggBudget(female);
        }
        return result;
    }

    /** Gọi khi set đẻ đạt yêu cầu. @return trứng mới hoặc null */
    public static BeetleData tryLay(BeetleData female, double days, Random rng) {
        if (!female.isAlive() || female.stage != Stage.ADULT
                || female.sire == null || female.eggsLeft <= 0) return null;
        female.layTimer += days;
        if (female.layTimer < DAYS_PER_EGG) return null;
        female.layTimer -= DAYS_PER_EGG;
        female.eggsLeft--;
        return BeetleData.breed(female, female.sire, rng);
    }

    /** Cá thể nằm trong túi đồ: không lớn thêm, ấu trùng đói dần, bọ vẫn già đi. */
    public static void onCarried(BeetleData b, double days) {
        if (!b.isAlive()) return;
        switch (b.stage) {
            case EGG -> {
                b.eggRot += 0.02 * days;
                if (b.eggRot >= 1) b.kill("Trứng hỏng vì để trong túi quá lâu");
            }
            case L1, L2, L3 -> {
                b.weight *= Math.pow(0.995, days);
                if (b.l3Phase() != L3Phase.LATE) b.damage(0.5 * days, "Chết đói trong túi");
            }
            case ADULT -> {
                b.adultDays += days;
                if (b.adultDays + b.lifeLost >= b.species.adultDays) b.kill("Hết tuổi thọ");
            }
            default -> { }
        }
    }

    private static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }
}
