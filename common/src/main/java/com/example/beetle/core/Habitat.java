package com.example.beetle.core;

import static com.example.beetle.core.Habitat.Region.*;
import static com.example.beetle.core.Species.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Loài nào sống ở biome nào. Mỗi vùng có ít nhất 2 loài đặc hữu chỉ sinh ở đó;
 * vài loài phổ biến xuất hiện ở nhiều vùng. Không phụ thuộc Minecraft nên test được ngoài game.
 */
public final class Habitat {
    private Habitat() {}

    /** label = tên biome trong Minecraft, dùng với /locate biome. */
    public enum Region {
        JUNGLE("Jungle"), SPARSE_JUNGLE("Sparse Jungle"), BAMBOO_JUNGLE("Bamboo Jungle"),
        MANGROVE("Mangrove Swamp"), SWAMP("Swamp"), FOREST("Forest"), FLOWER_FOREST("Flower Forest"),
        BIRCH_FOREST("Birch Forest"), DARK_FOREST("Dark Forest"), PLAINS("Plains"), CHERRY_GROVE("Cherry Grove"),
        MOUNTAIN("Meadow / Windswept"), TAIGA("Taiga"), SNOWY("Snowy Taiga / Grove"), SAVANNA("Savanna"),
        BADLANDS("Badlands");

        public final String label;
        Region(String label) { this.label = label; }
    }

    private static final Map<Species, Set<Region>> TABLE = new EnumMap<>(Species.class);

    private static void only(Region region, Species... list) {
        for (Species s : list) live(s, region);
    }

    private static void live(Species s, Region... regions) {
        Set<Region> set = EnumSet.noneOf(Region.class);
        Collections.addAll(set, regions);
        TABLE.put(s, Collections.unmodifiableSet(set));
    }

    static {
        only(JUNGLE, HERCULES, ACTAEON, ELEPHAS, MARS, ANUBIS, GYAS, OCCIDENTALE, CLAVIGER);
        only(SPARSE_JUNGLE, GOLIATUS, ORIENTALIS, TORQUATA, POLYPHEMUS, AUGOSOMA, MELLYI, TARANDUS);
        only(BAMBOO_JUNGLE, CAUCASUS, ATLAS, GRACILICORNIS, BIRMANICUS, ALLO_MOELL, PARRYI, FEMORALIS, DIDIERI);
        only(MANGROVE, RHINOCEROS, GIDEON, MOELLENKAMPI, MANDIBULARIS, ALCIDES, BUCEPHALUS, CYC_ELAPHUS,
                ROSENBERGI, METALLIFER, ZEBRA);
        only(SWAMP, TITYUS, ALOEUS);
        only(FOREST, INCLINATUS, HOPEI);
        only(FLOWER_FOREST, BECCARII, ULYSSES, BARBAROSSA, BISON, MUELLERI, ADOLPHINAE);
        only(BIRCH_FOREST, ELAPHUS, DAVIDIS);
        only(DARK_FOREST, CERVUS, NEOLUCANUS);
        only(PLAINS, NASICORNIS, SPECIOSA);
        only(CHERRY_GROVE, MIYAMA, FORMOSANUS, SCHENKLINGI, CRENATUS);
        only(MOUNTAIN, ANTAEUS, CURVIDENS, GRANDIS, CUVERA, SIVA, WESTWOODI, RUCKERI, ASTACOIDES);
        only(TAIGA, CHIASOGNATHUS, REICHEI, MNISZECHI);
        only(SNOWY, NEPTUNE, SATANAS, PORTERI, EACUS);
        only(SAVANNA, MARGINATA, DERBYANA, SAVAGEI, GUTTATA, GRALLI);
        only(BADLANDS, GRANTII, HYLLUS, MAYA);
        // loài phổ biến, gặp ở nhiều vùng
        live(KABUTO, FOREST, CHERRY_GROVE);
        live(RECTUS, FOREST, BIRCH_FOREST, DARK_FOREST);
        live(TITANUS, JUNGLE, BAMBOO_JUNGLE, MANGROVE, FOREST);
        live(GIRAFFA, SPARSE_JUNGLE, BAMBOO_JUNGLE, MANGROVE);
    }

    public static Set<Region> regions(Species s) { return TABLE.getOrDefault(s, Collections.emptySet()); }
    public static boolean lives(Species s, Region region) { return regions(s).contains(region); }
    /** Chỉ gặp ở đúng một biome. */
    public static boolean exclusive(Species s) { return regions(s).size() == 1; }

    public static String describe(Species s) {
        StringBuilder out = new StringBuilder();
        for (Region r : regions(s)) out.append(out.length() == 0 ? "" : ", ").append(r.label);
        return out + (exclusive(s) ? " (đặc hữu)" : "");
    }

    /** Loài càng khổng lồ càng hiếm. */
    public static double rarityWeight(Species s) { return 1 / (1 + s.maleMaxW / 25); }

    /** @return null nếu vùng này không có loài nào thoả bộ lọc */
    public static Species pick(Region region, Predicate<Species> filter, Random rng) {
        if (region == null) return null;
        List<Species> pool = new ArrayList<>();
        double total = 0;
        for (Species s : Species.values()) {
            if (lives(s, region) && filter.test(s)) {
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
