package com.example.beetle.core;

import java.util.Random;

/** Dòng đột biến đặc biệt (Iron Hercules, Energy Atlas...). Bọ/ấu trùng hoang có 1/100 cơ hội mang. */
public enum Mutation {
    NONE("", "", 1f, 1f, 1f, false, ""),
    IRON("Iron", "Sắt", 0.72f, 0.76f, 0.86f, false,
            "Giáp thép: máu gấp 6, vật khoẻ hơn; cầm hoặc cõng được Kháng sát thương; chết rơi phôi sắt."),
    ENERGY("Energy", "Năng lượng", 0.45f, 1.35f, 1.5f, true,
            "Phát điện trong Lồng phát điện sinh học; cầm hoặc cõng được Tốc độ và Nhảy cao."),
    EMBER("Ember", "Dung nham", 1.5f, 0.62f, 0.3f, true,
            "Không sợ nóng và lửa; cầm hoặc cõng được Kháng lửa."),
    FROST("Frost", "Băng giá", 0.75f, 1.1f, 1.5f, true,
            "Không sợ lạnh; cầm hoặc cõng được Rơi chậm."),
    CRYSTAL("Crystal", "Pha lê", 1.25f, 0.85f, 1.45f, true,
            "Phát quang; cầm hoặc cõng được Nhìn đêm; chết rơi mảnh thạch anh tím."),
    GOLDEN("Golden", "Hoàng kim", 1.55f, 1.2f, 0.4f, false,
            "Cầm hoặc cõng được May mắn; chết rơi hạt vàng."),
    PHANTOM("Phantom", "Bóng ma", 0.72f, 0.8f, 1.0f, false,
            "Cầm hoặc cõng rồi ngồi lén (Shift) thì tàng hình.");

    public static final double WILD_CHANCE = 0.01;

    public final String label, vi, effect;
    public final float red, green, blue;
    public final boolean glow;

    Mutation(String label, String vi, float red, float green, float blue, boolean glow, String effect) {
        this.label = label; this.vi = vi; this.red = red; this.green = green; this.blue = blue;
        this.glow = glow; this.effect = effect;
    }

    private static Mutation any(Random r) { return values()[1 + r.nextInt(values().length - 1)]; }

    public static Mutation roll(Random r) {
        return r.nextDouble() < WILD_CHANCE ? any(r) : NONE;
    }

    /** Con lai của dòng đột biến: 25% (một bên) hoặc 70% (cả hai cùng dòng). */
    public static Mutation inherit(Mutation mother, Mutation father, Random r) {
        if (mother == father && mother != NONE) return r.nextDouble() < 0.7 ? mother : NONE;
        double roll = r.nextDouble();
        if (mother != NONE && roll < 0.25) return mother;
        if (father != NONE && roll >= 0.25 && roll < 0.5) return father;
        return r.nextDouble() < 0.002 ? any(r) : NONE;
    }

    public static Mutation byName(String name) {
        for (Mutation m : values()) if (m.name().equals(name)) return m;
        return NONE;
    }

    /** Ví dụ "Iron Hercules". */
    public String displayName(Species s) {
        String[] parts = s.latin.split(" ");
        String last = parts[parts.length - 1];
        return label + " " + Character.toUpperCase(last.charAt(0)) + last.substring(1);
    }
}
