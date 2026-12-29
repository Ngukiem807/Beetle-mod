package com.example.beetle.block;

import com.example.beetle.BeetleContent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Nhiệt độ không khí: biome, lò đang cháy, băng/tuyết, tủ mát. */
public final class Climate {
    private Climate() {}

    public static double airTemp(Level level, BlockPos pos) {
        double t = 10 + 15 * level.getBiome(pos).value().getBaseTemperature();
        int heat = 0, cold = 0;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-2, -1, -2), pos.offset(2, 1, 2))) {
            BlockState s = level.getBlockState(p);
            if (s.is(BeetleContent.BREEDING_CHAMBER.get()) && s.getValue(BeetleBlock.LOOK) == 1) return 22;
            if (s.getBlock() instanceof AbstractFurnaceBlock && s.getValue(AbstractFurnaceBlock.LIT)) heat++;
            else if (s.is(Blocks.ICE) || s.is(Blocks.PACKED_ICE) || s.is(Blocks.SNOW_BLOCK)) cold++;
        }
        t += Math.min(heat, 3) * 4;
        if (cold > 0 && t > 22) t = Math.max(22, t - cold * 5);
        return t;
    }
}
