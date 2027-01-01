package com.example.beetle.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** Tìm chỗ bọ bị mùi dụ tới. */
public final class Attractors {
    private Attractors() {}

    public static boolean attracts(Level level, BlockPos pos) {
        if (level.getBlockState(pos).getBlock() instanceof TreeSapBlock) return true;
        return level.getBlockEntity(pos) instanceof Attracting a && a.attracting();
    }

    /** Nguồn mùi gần nhất trong bán kính r (ngang), null nếu không có. */
    public static BlockPos nearest(Level level, BlockPos origin, int r) {
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(origin.offset(-r, -3, -r), origin.offset(r, 5, r))) {
            if (!attracts(level, p)) continue;
            double d = p.distSqr(origin);
            if (d < bestDistance) {
                bestDistance = d;
                best = p.immutable();
            }
        }
        return best;
    }
}
