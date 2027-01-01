package com.example.beetle.world;

import com.example.beetle.block.TreeSapBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Cây hoang quanh người chơi thỉnh thoảng tự rỉ nhựa (chỉ cây còn tán lá tự nhiên). */
public final class SapFlow {
    private SapFlow() {}

    private static final int INTERVAL = 200, SAMPLES = 6, RANGE = 32;

    public static void tick(ServerLevel level) {
        if (level.getGameTime() % INTERVAL != 0) return;
        RandomSource random = level.random;
        for (ServerPlayer player : level.players()) {
            for (int i = 0; i < SAMPLES; i++) {
                int x = player.getBlockX() + random.nextInt(RANGE * 2 + 1) - RANGE;
                int z = player.getBlockZ() + random.nextInt(RANGE * 2 + 1) - RANGE;
                if (!level.hasChunk(x >> 4, z >> 4)) continue;
                BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(
                        x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z), z);
                for (int depth = 0; depth < 20; depth++) {
                    pos.move(Direction.DOWN);
                    if (!level.getBlockState(pos).is(BlockTags.OVERWORLD_NATURAL_LOGS)) continue;
                    BlockPos base = pos.immutable();
                    for (int k = 0; k < 24 && level.getBlockState(base.below()).is(BlockTags.LOGS); k++) {
                        base = base.below();
                    }
                    if (random.nextInt(5) == 0 && wildTree(level, base)) {
                        TreeSapBlock.bleed(level, base.above(random.nextInt(3)),
                                Direction.from2DDataValue(random.nextInt(4)));
                    }
                    break;
                }
            }
        }
    }

    private static boolean wildTree(ServerLevel level, BlockPos base) {
        for (BlockPos p : BlockPos.betweenClosed(base.offset(-2, 2, -2), base.offset(2, 9, 2))) {
            BlockState s = level.getBlockState(p);
            if (s.is(BlockTags.LEAVES) && s.hasProperty(LeavesBlock.PERSISTENT)
                    && !s.getValue(LeavesBlock.PERSISTENT)) return true;
        }
        return false;
    }
}
