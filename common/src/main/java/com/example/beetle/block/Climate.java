package com.example.beetle.block;

import com.example.beetle.core.Habitat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Nhiệt độ không khí: biome, lò đang cháy, băng/tuyết, tủ mát. */
public final class Climate {
    private Climate() {}

    /** Sinh cảnh để chọn loài bọ hoang dã. */
    public static Habitat.Zone zone(LevelReader level, BlockPos pos) {
        Holder<Biome> biome = level.getBiome(pos);
        return Habitat.zone(biome.is(BiomeTags.IS_JUNGLE), biome.value().getBaseTemperature());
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
