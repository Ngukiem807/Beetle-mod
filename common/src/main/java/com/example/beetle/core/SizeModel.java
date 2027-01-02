package com.example.beetle.core;

import com.example.beetle.core.BeetleData.Sex;
import java.util.Random;

/**
 * Quy luật kích thước:
 * 1. Bọ trưởng thành không lớn thêm; chiều dài chốt lúc vũ hoá theo cân đỉnh của ấu trùng L3.
 * 2. Cân đỉnh = gene + giống đực/cái + thức ăn + hũ đủ rộng + nhiệt (mát thì lớn chậm nhưng to).
 * 3. Sừng/kìm lớn nhanh hơn thân: con nhỏ có vũ khí ngắn hẳn (dạng "đực nhỏ").
 * 4. Không vượt quá kỷ lục nuôi thực tế (nới 1,5% cho "kỷ lục mới").
 */
public final class SizeModel {
    private SizeModel() {}

    /** Cân (so với maleMaxW) tại đó đực chạm chiều dài kỷ lục. */
    private static final double X_MIN = 0.2, X_RECORD = 1.3;

    /** Cân tối đa theo gene, chưa tính môi trường. */
    public static double geneticMaxWeight(BeetleData b) {
        Species s = b.species;
        return (b.sex == Sex.MALE ? s.maleMaxW : s.femaleMaxW)
                * (0.82 + 0.43 * b.genome.sizeScore())
                * (0.96 + 0.10 * b.genome.buildScore())
                * (1 - 0.05 * b.inbreedingPenaltySteps());
    }

    /** Quy luật nhiệt - kích thước: nuôi mát hơn giữa khoảng thích hợp thì cân đỉnh cao hơn. */
    public static double temperatureFactor(Species s, double temp) {
        double mid = (s.tempLo + s.tempHi) / 2, half = (s.tempHi - s.tempLo) / 2 + 1;
        return 1 + 0.06 * clamp((mid - temp) / half, -1.33, 1);
    }

    /** Tốc độ phát triển của ấu trùng: mát thì chậm, ấm thì nhanh. */
    public static double developmentRate(Species s, double temp) {
        double mid = (s.tempLo + s.tempHi) / 2;
        return clamp(1 + 0.05 * (temp - mid), 0.75, 1.2);
    }

    public static double length(BeetleData b, Random rng) {
        Species s = b.species;
        double size, record;
        if (b.sex == Sex.MALE) {
            double x = clamp((b.peakWeight / s.maleMaxW - X_MIN) / (X_RECORD - X_MIN), 0, 1.05);
            record = s.maleMaxMm;
            size = s.maleMinMm + (record - s.maleMinMm) * Math.pow(x, 0.45);
            if (s.hasWeapon()) size *= 1 + 0.08 * (b.genome.hornScore() - 0.5);
        } else {
            double y = clamp((b.peakWeight / s.femaleMaxW - X_MIN) / (X_RECORD - X_MIN), 0, 1.05);
            record = s.femaleMaxMm;
            size = record * (0.55 + 0.45 * Math.sqrt(y));
        }
        size *= 1 + rng.nextGaussian() * 0.008;
        if (b.deformed) size *= b.deformity == Deformity.NONE ? 0.92 : b.deformity.sizeFactor;
        size = Math.min(size, record * 1.015);
        return Math.round(size * 10) / 10.0;
    }

    /** Vị trí của chiều dài trong khoảng thực tế của loài: 0 = nhỏ nhất, 1 = kỷ lục. */
    public static double percentile(BeetleData b) {
        Species s = b.species;
        double lo = b.sex == Sex.MALE ? s.maleMinMm : s.femaleMaxMm * 0.55;
        double hi = b.sex == Sex.MALE ? s.maleMaxMm : s.femaleMaxMm;
        return clamp((b.sizeMm - lo) / (hi - lo), 0, 1.05);
    }

    public static String rank(BeetleData b) {
        double p = percentile(b);
        return p >= 0.9 ? "S" : p >= 0.75 ? "A" : p >= 0.55 ? "B" : "C";
    }

    /** Độ dài sừng/kìm khi vẽ, so với model chuẩn. */
    public static float weaponScale(BeetleData b) {
        if (b.sex != Sex.MALE || !b.species.hasWeapon()) return 1;
        double p = b.sizeMm > 0 ? percentile(b) : 0.6;
        double scale = (0.45 + 0.7 * p) * (0.9 + 0.2 * b.genome.hornScore());
        if (longWeapon(b)) scale *= 1.25;
        if (giantWeapon(b)) scale = Math.min(1.95, scale * 1.35);
        if (b.deformity == Deformity.SHORT_HORN) scale *= 0.5;
        return (float) scale;
    }

    /** Đực mang gene sừng/kìm dài (và không bị cụt sừng). */
    public static boolean longWeapon(BeetleData b) {
        return b.sex == Sex.MALE && b.species.hasWeapon() && b.genome.hornScore() >= 0.75
                && b.deformity != Deformity.SHORT_HORN;
    }

    /** Sừng/kìm khổng lồ: đực cỡ lớn (top 20%) mang gene dài. */
    public static boolean giantWeapon(BeetleData b) {
        return longWeapon(b) && b.sizeMm > 0 && percentile(b) >= 0.8;
    }

    /** Chiều dài sừng/kìm ước tính (mm), 0 nếu không có. */
    public static double weaponMm(BeetleData b) {
        if (b.sex != Sex.MALE || !b.species.hasWeapon() || b.sizeMm <= 0) return 0;
        return Math.round(b.sizeMm * 0.32 * weaponScale(b) * 10) / 10.0;
    }

    private static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }
}
