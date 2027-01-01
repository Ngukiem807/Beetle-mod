package com.example.beetle.block;

import com.example.beetle.core.Habitat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Nhiệt độ không khí: biome, lò đang cháy, băng/tuyết, tủ mát. */
public final class Climate {
    private Climate() {}

    private static final Map<ResourceKey<Biome>, Habitat.Region> REGIONS = new LinkedHashMap<>();

    @SafeVarargs
    private static void map(Habitat.Region region, ResourceKey<Biome>... biomes) {
        for (ResourceKey<Biome> biome : List.of(biomes)) REGIONS.put(biome, region);
    }

    static {
        map(Habitat.Region.JUNGLE, Biomes.JUNGLE);
        map(Habitat.Region.SPARSE_JUNGLE, Biomes.SPARSE_JUNGLE);
        map(Habitat.Region.BAMBOO_JUNGLE, Biomes.BAMBOO_JUNGLE);
        map(Habitat.Region.MANGROVE, Biomes.MANGROVE_SWAMP);
        map(Habitat.Region.SWAMP, Biomes.SWAMP);
        map(Habitat.Region.FOREST, Biomes.FOREST);
        map(Habitat.Region.FLOWER_FOREST, Biomes.FLOWER_FOREST);
        map(Habitat.Region.BIRCH_FOREST, Biomes.BIRCH_FOREST, Biomes.OLD_GROWTH_BIRCH_FOREST);
        map(Habitat.Region.DARK_FOREST, Biomes.DARK_FOREST);
        map(Habitat.Region.PLAINS, Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS);
        map(Habitat.Region.CHERRY_GROVE, Biomes.CHERRY_GROVE);
        map(Habitat.Region.MOUNTAIN, Biomes.MEADOW, Biomes.WINDSWEPT_FOREST, Biomes.WINDSWEPT_HILLS,
                Biomes.WINDSWEPT_GRAVELLY_HILLS);
        map(Habitat.Region.TAIGA, Biomes.TAIGA, Biomes.OLD_GROWTH_PINE_TAIGA, Biomes.OLD_GROWTH_SPRUCE_TAIGA);
        map(Habitat.Region.SNOWY, Biomes.SNOWY_TAIGA, Biomes.GROVE);
        map(Habitat.Region.SAVANNA, Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU, Biomes.WINDSWEPT_SAVANNA);
        map(Habitat.Region.BADLANDS, Biomes.BADLANDS, Biomes.WOODED_BADLANDS, Biomes.ERODED_BADLANDS);
    }

    /** Vùng phân bố bọ tại vị trí này, null nếu biome không có bọ (biển, sa mạc...). */
    public static Habitat.Region region(LevelReader level, BlockPos pos) {
        Holder<Biome> biome = level.getBiome(pos);
        for (Map.Entry<ResourceKey<Biome>, Habitat.Region> e : REGIONS.entrySet()) {
            if (biome.is(e.getKey())) return e.getValue();
        }
        // biome của mod khác: đoán theo tag
        if (biome.is(BiomeTags.IS_JUNGLE)) return Habitat.Region.JUNGLE;
        if (biome.is(BiomeTags.IS_FOREST)) return Habitat.Region.FOREST;
        if (biome.is(BiomeTags.IS_TAIGA)) return Habitat.Region.TAIGA;
        if (biome.is(BiomeTags.IS_SAVANNA)) return Habitat.Region.SAVANNA;
        return null;
    }

    /** Độ ẩm không khí (%): theo biome, mưa, nước và mút ướt gần đó. */
    public static double airHumidity(Level level, BlockPos pos) {
        Habitat.Region region = region(level, pos);
        double rh;
        if (region == null) {
            rh = level.getBiome(pos).value().getBaseTemperature() >= 1.5f ? 25 : 75; // sa mạc khô, ven biển ẩm
        } else {
            rh = switch (region) {
                case JUNGLE, BAMBOO_JUNGLE, SPARSE_JUNGLE, MANGROVE, SWAMP -> 85;
                case FOREST, FLOWER_FOREST, BIRCH_FOREST, DARK_FOREST, CHERRY_GROVE -> 70;
                case TAIGA, SNOWY -> 62;
                case PLAINS, MOUNTAIN -> 55;
                case SAVANNA -> 38;
                case BADLANDS -> 22;
            };
        }
        if (level.isRainingAt(pos.above())) rh += 20;
        boolean water = false, foam = false;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-2, -1, -2), pos.offset(2, 1, 2))) {
            BlockState s = level.getBlockState(p);
            water |= s.getFluidState().is(FluidTags.WATER);
            foam |= s.getBlock() instanceof FloralFoamBlock && s.getValue(FloralFoamBlock.WET);
        }
        if (water) rh += 8;
        if (foam) rh += 15;
        return Math.min(95, rh);
    }

    public static double airTemp(Level level, BlockPos pos) {
        return temperature(level, pos, true);
    }

    /** Nhiệt độ môi trường, không tính tủ mát. */
    public static double outsideTemp(Level level, BlockPos pos) {
        return temperature(level, pos, false);
    }

    private static double temperature(Level level, BlockPos pos, boolean chambers) {
        double t = 10 + 15 * level.getBiome(pos).value().getBaseTemperature();
        int heat = 0, cold = 0;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-2, -1, -2), pos.offset(2, 1, 2))) {
            BlockState s = level.getBlockState(p);
            if (chambers && s.getBlock() instanceof IncubatorBlock && s.getValue(BeetleBlock.LOOK) == 1
                    && level.getBlockEntity(p) instanceof BreedingChamberBlockEntity chamber) {
                return chamber.setTemp();
            }
            if (s.getBlock() instanceof AbstractFurnaceBlock && s.getValue(AbstractFurnaceBlock.LIT)) heat++;
            else if (s.is(Blocks.ICE) || s.is(Blocks.PACKED_ICE) || s.is(Blocks.SNOW_BLOCK)) cold++;
        }
        t += Math.min(heat, 3) * 4;
        if (cold > 0 && t > 22) t = Math.max(22, t - cold * 5);
        return t;
    }
}
