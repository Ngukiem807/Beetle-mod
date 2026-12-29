package com.example.beetle.core;

import java.util.Random;

/** Dị tật hình thể, chốt lại khi nhộng vũ hoá hoặc khi kén bị sập. */
public enum Deformity {
    NONE("Không", 1.0),
    CURVED_HORN("Cong sừng", 0.94),
    SHORT_HORN("Cụt sừng", 0.88),
    ASYMMETRIC_MANDIBLE("Lệch kìm", 0.94),
    WRINKLED_ELYTRA("Nhăn cánh cứng", 0.96);

    public final String label;
    public final double sizeFactor;

    Deformity(String label, double sizeFactor) {
        this.label = label;
        this.sizeFactor = sizeFactor;
    }

    /** Chọn dị tật hợp với hình thể: chỉ con đực có sừng/kìm mới hỏng sừng/kìm. */
    public static Deformity pick(Species s, boolean male, Random rng) {
        if (!male || !s.hasWeapon() || rng.nextDouble() < 0.3) return WRINKLED_ELYTRA;
        if (s.isStag()) return ASYMMETRIC_MANDIBLE;
        return rng.nextBoolean() ? CURVED_HORN : SHORT_HORN;
    }

    /** Dữ liệu v2.0.0 chỉ có cờ "Deformed": quy về một dạng cố định. */
    public static Deformity legacy(Species s, boolean male) {
        if (!male || !s.hasWeapon()) return WRINKLED_ELYTRA;
        return s.isStag() ? ASYMMETRIC_MANDIBLE : CURVED_HORN;
    }
}
