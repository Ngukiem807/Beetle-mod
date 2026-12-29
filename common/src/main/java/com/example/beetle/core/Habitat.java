package com.example.beetle.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;

/** Chọn loài F0 theo khí hậu sinh cảnh. Không phụ thuộc Minecraft nên test được ngoài game. */
public final class Habitat {
    private Habitat() {}

    public enum Zone { JUNGLE, FOREST, COOL, DRY_HOT }

    /** @param baseTemp nhiệt độ gốc của biome (rừng 0,7; rừng taiga 0,25; savanna 2,0). */
    public static Zone zone(boolean jungle, float baseTemp) {
        if (jungle) return Zone.JUNGLE;
        if (baseTemp >= 1.5f) return Zone.DRY_HOT;
        if (baseTemp < 0.5f) return Zone.COOL;
        return Zone.FOREST;
    }

    public static boolean lives(Species s, Zone zone) {
        return switch (zone) {
            case JUNGLE -> s.jungle;
            case FOREST -> !s.jungle;
            case COOL -> s.tempHi <= 22;
            case DRY_HOT -> s.tempLo >= 22;
        };
    }

    /** Loài càng khổng lồ càng hiếm. */
    public static double rarityWeight(Species s) { return 1 / (1 + s.maleMaxW / 25); }

    /** @return null nếu vùng này không có loài nào thoả bộ lọc */
    public static Species pick(Zone zone, Predicate<Species> filter, Random rng) {
        List<Species> pool = new ArrayList<>();
        double total = 0;
        for (Species s : Species.values()) {
            if (lives(s, zone) && filter.test(s)) {
                pool.add(s);
                total += rarityWeight(s);
            }
        }
        if (pool.isEmpty()) return null;
        double roll = rng.nextDouble() * total;
        for (Species s : pool) {
            roll -= rarityWeight(s);
            if (roll <= 0) return s;
        }
        return pool.get(pool.size() - 1);
    }
}
