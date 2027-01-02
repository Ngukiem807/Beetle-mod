package com.example.beetle.block;

import net.minecraft.world.level.block.CampfireBlock;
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
        if (sunExposed(level, pos)) rh -= 10; // nắng làm khô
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

    /** Nắng chiếu thẳng: ban ngày, trời quang, thấy trời và không có màn chắn phía trên. */
    public static boolean sunExposed(Level level, BlockPos pos) {
        if (!level.isDay() || level.isRaining() || !level.canSeeSky(pos.above())) return false;
        for (int i = 1; i <= 8; i++) {
            if (level.getBlockState(pos.above(i)).getBlock() instanceof SunShadeBlock) return false;
        }
        return true;
    }

    /** Sức toả nhiệt (dương) hoặc toả lạnh (âm) của một khối ở sát bên. */
    private static double heatOf(BlockState s) {
        if (s.getFluidState().is(FluidTags.LAVA)) return 8;
        if (s.is(Blocks.FIRE)) return 6;
        if (s.getBlock() instanceof CampfireBlock) return s.getValue(CampfireBlock.LIT) ? 5.5 : 0;
        if (s.getBlock() instanceof AbstractFurnaceBlock) return s.getValue(AbstractFurnaceBlock.LIT) ? 5.5 : 0;
        if (s.is(Blocks.MAGMA_BLOCK)) return 4;
        if (s.is(Blocks.GLOWSTONE) || s.is(Blocks.SHROOMLIGHT)) return 1.5;
        if (s.is(Blocks.TORCH) || s.is(Blocks.WALL_TORCH)) return 0.6;
        if (s.is(Blocks.BLUE_ICE)) return -9;
        if (s.is(Blocks.PACKED_ICE)) return -7;
        if (s.is(Blocks.ICE)) return -6;
        if (s.is(Blocks.SNOW_BLOCK)) return -5;
        return s.is(Blocks.SNOW) ? -1 : 0;
    }

    /** Nhiệt lan từ các khối trong bán kính 3, càng xa càng yếu; cộng thêm nắng chiếu. */
    private static double temperature(Level level, BlockPos pos, boolean chambers) {
        double base = 10 + 15 * level.getBiome(pos).value().getBaseTemperature();
        double heat = 0, cold = 0;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-3, -2, -3), pos.offset(3, 2, 3))) {
            BlockState s = level.getBlockState(p);
            int dx = Math.abs(p.getX() - pos.getX()), dy = Math.abs(p.getY() - pos.getY()),
                    dz = Math.abs(p.getZ() - pos.getZ());
            if (chambers && dx <= 2 && dy <= 1 && dz <= 2 && s.getBlock() instanceof IncubatorBlock
                    && s.getValue(BeetleBlock.LOOK) == 1
                    && level.getBlockEntity(p) instanceof BreedingChamberBlockEntity chamber) {
                return chamber.setTemp();
            }
            double source = heatOf(s) * (1 - Math.max(dx, Math.max(dy, dz)) / 4.0);
            if (source > 0) heat += source;
            else cold -= source;
        }
        double t = base + Math.min(heat, 14);
        if (sunExposed(level, pos)) t += base > 28 ? 6 : 4;
        if (cold > 0 && t > 22) t = Math.max(22, t - cold);
        return t;
    }
}
