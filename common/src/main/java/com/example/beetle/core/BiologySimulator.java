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
        b.stageDays += days;

        switch (b.stage) {
            case EGG -> egg(b, env, days);
            case L1, L2, L3 -> larva(b, env, temp, days);
            case PREPUPA -> prepupa(b);
            case PUPA -> pupa(b, days, rng);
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
        if (temp > 30) {
            b.damage((temp - 30) * 4 * days, "Sốc nhiệt");
            if (b.stage.isFeedingLarva()) b.weight *= Math.pow(0.99, days);
        } else if (temp < 10) {
            b.damage((10 - temp) * days, "Nhiễm lạnh");
        } else if (temp >= b.species.tempLo && temp <= b.species.tempHi) {
            b.health = Math.min(100, b.health + days);
        }
    }

    private static void egg(BeetleData b, Environment env, double days) {
        if (env.humidity() < 60 || env.humidity() > 70) {
            double off = env.humidity() < 60 ? 60 - env.humidity() : env.humidity() - 70;
            b.eggRot += off * 0.004 * days;
            if (b.eggRot >= 1) b.kill(env.humidity() < 60 ? "Trứng khô héo" : "Trứng thối mốc");
        }
        if (b.isAlive() && b.stageDays >= b.species.eggDays) advance(b);
    }

    private static void larva(BeetleData b, Environment env, double temp, double days) {
        Species s = b.species;
        if (env.food() <= 0) b.damage(2 * days, "Chết đói");
        if (env.humidity() < s.humidLo - 15 || env.humidity() > s.humidHi + 15) {
            b.damage(1.5 * days, "Độ ẩm mùn sai kéo dài");
        }

        // Chỉ kẹp kìm ăn gỗ mục mới ăn được nấm; loài chuyên gỗ ăn mùn thường thì chậm lớn
        if (env.kinshi() && !s.needsWood()) b.damage(3 * days, "Sai thức ăn (bình Kinshi)");
        double q = quality(s, temp, env);
        if (!env.kinshi() && s.diet == Species.Diet.KINSHI_OR_WOOD) q *= 0.6;
        double max = (b.sex == Sex.MALE ? s.maleMaxW : s.femaleMaxW)
                * b.bloodline.weightFactor
                * (1 - 0.05 * b.inbreedingPenaltySteps());
        if (env.kinshi() && s.needsWood()) max *= 1.08;

        double cap, rate;
        switch (b.stage) {
            case L1 -> { cap = 0.04; rate = 0.08; }
            case L2 -> { cap = 0.20; rate = 0.07; }
            default -> { cap = 1.00; rate = 0.018; }
        }
        double target = max * cap * (0.45 + 0.55 * q);
        if (env.food() > 0 && temp <= 30) {
            // Tiến dần tới target; môi trường xấu làm target thấp nên có thể sụt cân
            b.weight += (target - b.weight) * (1 - Math.exp(-rate * days));
        } else {
            b.weight *= Math.pow(0.995, days);
        }
        b.peakWeight = Math.max(b.peakWeight, b.weight);
        if (b.stage == Stage.L3) {
            b.l3TempSum += temp * days;
            b.l3TempDays += days;
        }

        int need = b.stage == Stage.L1 ? s.l1Days : b.stage == Stage.L2 ? s.l2Days : s.l3Days;
        if (b.isAlive() && b.stageDays >= need) advance(b);
    }

    private static double quality(Species s, double temp, Environment env) {
        double tOff = Math.max(0, Math.max(s.tempLo - temp, temp - s.tempHi));
        double hOff = Math.max(0, Math.max(s.humidLo - env.humidity(), env.humidity() - s.humidHi));
        double t = Math.max(0, 1 - tOff / 8.0);
        double h = Math.max(0, 1 - hOff / 30.0);
        return t * h * Math.min(1, env.food());
    }

    private static void prepupa(BeetleData b) {
        // Ngừng ăn, sút nhẹ khi nén kén; size vẫn tính theo đỉnh cân
        b.weight = b.peakWeight * (1 - 0.1 * Math.min(1, b.stageDays / b.species.prepupaDays));
        if (b.stageDays >= b.species.prepupaDays) advance(b);
    }

    private static void pupa(BeetleData b, double days, Random rng) {
        if (b.cellBroken && !b.artificialCell) b.damage(3 * days, "Nhộng chết do sập kén");
        if (!b.isAlive() || b.stageDays < b.species.pupaDays) return;
        b.sizeMm = computeSize(b, rng);
        advance(b);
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

    /** Size (mm) = f(cân đỉnh L3, dòng máu, nhiệt độ L3, cận huyết, dị tật). */
    public static double computeSize(BeetleData b, Random rng) {
        Species s = b.species;
        double base;
        if (b.sex == Sex.MALE) {
            double x = clamp((b.peakWeight - s.maleMinW) / (s.maleMaxW - s.maleMinW), 0, 1.1);
            base = s.maleMinMm + (s.maleMaxMm - s.maleMinMm) * Math.pow(x, 0.85);
        } else {
            base = s.femaleMaxMm * Math.cbrt(clamp(b.peakWeight / s.femaleMaxW, 0.1, 1.15));
        }
        double meanTemp = b.l3TempDays > 0 ? b.l3TempSum / b.l3TempDays : s.tempHi;
        double mid = (s.tempLo + s.tempHi) / 2;
        double tempFactor = clamp(1 - 0.006 * (meanTemp - mid), 0.94, 1.02); // mát hơn thì to hơn chút
        double size = base * b.bloodline.sizeFactor * tempFactor
                * (1 - 0.04 * b.inbreedingPenaltySteps())
                * (1 + rng.nextGaussian() * 0.01);
        if (b.deformed) size *= 0.92;
        return Math.round(size * 10) / 10.0;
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
        else if (roll < 0.70) b.deformed = true; // hỏng cánh, cong sừng
    }

    /** Lôi bọ đang ngủ đông ra ngoài hoặc ép ăn. */
    public static void disturbDormant(BeetleData b, Random rng) {
        if (b.stage != Stage.DORMANT) return;
        double done = b.stageDays / b.species.dormancyDays;
        b.damage(40 + 40 * (1 - done) + rng.nextInt(30), "Stress khi đang ngủ đông");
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
    public static int eggBudget(BeetleData female) {
        return 8 + (int) Math.min(10, female.jellyDays / 3) + Math.min(10, female.proteinFeeds * 2);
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
                b.damage(0.5 * days, "Chết đói trong túi");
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
