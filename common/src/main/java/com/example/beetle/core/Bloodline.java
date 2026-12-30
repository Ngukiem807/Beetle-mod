package com.example.beetle.core;

/** Tên dòng, suy ra từ gene (giữ tên enum cũ để đọc dữ liệu v2). */
public enum Bloodline {
    COMMON("Dòng thường"),
    LONG_HORN("Dòng sừng dài"),
    HEAVY_BODY("Dòng thân to"),
    COLOR_MUTANT("Dòng màu đột biến");

    public final String label;

    Bloodline(String label) { this.label = label; }

    public static Bloodline of(Genome g) {
        if (g.color() != Genome.Color.NORMAL) return COLOR_MUTANT;
        if (g.hornScore() >= 0.75) return LONG_HORN;
        if (g.buildScore() >= 0.75) return HEAVY_BODY;
        return COMMON;
    }
}
