package com.example.beetle.world;

import com.example.beetle.BeetleContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Cây già chết tự nhiên quanh người chơi, thân hoá gỗ chết rồi mục. Chỉ cây "hoang": thân mọc trên đất
 * và còn tán lá tự nhiên, nên nhà gỗ người chơi xây (lá persistent hoặc không lá) không bị đụng tới.
 */
public final class TreeAging {
    private TreeAging() {}

    private static final int INTERVAL = 200, SAMPLES = 4, RANGE = 48, MAX_TRUNK = 48;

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
                    if (random.nextInt(100) == 0) die(level, pos.immutable());
                    break;
                }
            }
        }
    }

    private static void die(ServerLevel level, BlockPos start) {
        List<BlockPos> trunk = new ArrayList<>();
        Deque<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        queue.add(start);
        seen.add(start);
        boolean leaves = false, rooted = false;
        while (!queue.isEmpty()) {
            BlockPos p = queue.poll();
            if (!level.getBlockState(p).is(BlockTags.OVERWORLD_NATURAL_LOGS)) continue;
            trunk.add(p);
            if (trunk.size() > MAX_TRUNK) return; // công trình hoặc cây quá lớn: bỏ qua
            rooted |= level.getBlockState(p.below()).is(BlockTags.DIRT);
            for (BlockPos n : BlockPos.betweenClosed(p.offset(-1, -1, -1), p.offset(1, 1, 1))) {
                BlockState s = level.getBlockState(n);
                if (s.is(BlockTags.LEAVES) && s.hasProperty(LeavesBlock.PERSISTENT)
                        && !s.getValue(LeavesBlock.PERSISTENT)) leaves = true;
                BlockPos copy = n.immutable();
                if (seen.add(copy)) queue.add(copy);
            }
        }
        if (!leaves || !rooted) return;
        for (BlockPos p : trunk) {
            BlockState log = level.getBlockState(p);
            boolean conifer = log.is(Blocks.SPRUCE_LOG) || log.is(Blocks.SPRUCE_WOOD);
            BlockState dead = (conifer ? BeetleContent.DEAD_CONIFER_LOG : BeetleContent.DEAD_LOG).get()
                    .defaultBlockState();
            if (log.hasProperty(RotatedPillarBlock.AXIS)) {
                dead = dead.setValue(RotatedPillarBlock.AXIS, log.getValue(RotatedPillarBlock.AXIS));
            }
            level.setBlock(p, dead, 3); // không thuộc tag logs nên lá tự rụng
        }
    }
}
