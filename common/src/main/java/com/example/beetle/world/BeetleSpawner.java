package com.example.beetle.world;

import com.example.beetle.BeetleContent;
import com.example.beetle.block.Climate;
import com.example.beetle.block.DeadLogBlock;
import com.example.beetle.block.RottenWoodBlock;
import com.example.beetle.entity.BeetleEntity;
import com.example.beetle.entity.LarvaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/**
 * Bộ sinh bọ riêng. Không dùng chung giới hạn sinh vật với dơi (nguyên nhân cũ khiến bọ hiếm).
 * Bọ không bao giờ despawn, nên mật độ được giới hạn quanh từng người chơi.
 */
public final class BeetleSpawner {
    private BeetleSpawner() {}

    public static final int INTERVAL = 100;
    private static final int NEAR = 48, FAR = 128, FAR_CAP = 72, PER_CYCLE = 4, TRIES = 48;
    private static final int DAY_TARGET = 14, NIGHT_TARGET = 22, LARVA_TARGET = 5;

    public static void tick(ServerLevel level) {
        SapFlow.tick(level);
        if (level.getGameTime() % INTERVAL != 0) return;
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator()) around(level, player.blockPosition());
        }
    }

    private static int count(ServerLevel level, Class<? extends Mob> type, BlockPos c, int r) {
        return level.getEntitiesOfClass(type, new AABB(c).inflate(r, 48, r)).size();
    }

    private static void around(ServerLevel level, BlockPos center) {
        if (count(level, BeetleEntity.class, center, FAR) < FAR_CAP) {
            int want = (level.isNight() ? NIGHT_TARGET : DAY_TARGET) - count(level, BeetleEntity.class, center, NEAR);
            for (int i = 0, done = 0; i < TRIES && done < Math.min(want, PER_CYCLE); i++) {
                if (beetle(level, center)) done++;
            }
        }
        if (count(level, LarvaEntity.class, center, NEAR) < LARVA_TARGET) {
            for (int i = 0; i < TRIES; i++) if (larva(level, center)) break;
        }
    }

    /** Một cột ngẫu nhiên cách người chơi 12-48 khối, ở biome có bọ; null nếu không dùng được. */
    private static BlockPos column(ServerLevel level, BlockPos center) {
        RandomSource r = level.random;
        double angle = r.nextDouble() * Math.PI * 2;
        int dist = 12 + r.nextInt(NEAR - 12);
        int x = center.getX() + (int) (Math.cos(angle) * dist), z = center.getZ() + (int) (Math.sin(angle) * dist);
        if (!level.hasChunk(x >> 4, z >> 4)) return null;
        BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        return Climate.region(level, pos) == null ? null : pos;
    }

    private static boolean open(ServerLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        return (s.isAir() || s.canBeReplaced()) && s.getFluidState().isEmpty();
    }

    private static boolean wood(BlockState s) {
        return s.is(BlockTags.LOGS) || s.getBlock() instanceof DeadLogBlock || s.getBlock() instanceof RottenWoodBlock;
    }

    private static boolean beetle(ServerLevel level, BlockPos center) {
        BlockPos pos = column(level, center);
        if (pos == null) return false;
        RandomSource r = level.random;
        // ưu tiên đậu cạnh thân cây gần đó
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-3, 0, -3), pos.offset(3, 2, 3))) {
            if (!level.getBlockState(p).is(BlockTags.LOGS)) continue;
            BlockPos side = p.relative(Direction.from2DDataValue(r.nextInt(4)));
            if (open(level, side)) return place(level, BeetleContent.BEETLE_ENTITY.get().create(level), side);
        }
        BlockState ground = level.getBlockState(pos.below());
        if (!ground.getFluidState().isEmpty() || !open(level, pos) || r.nextInt(3) == 0) return false;
        return place(level, BeetleContent.BEETLE_ENTITY.get().create(level), pos);
    }

    private static boolean larva(ServerLevel level, BlockPos center) {
        BlockPos pos = column(level, center);
        if (pos == null || !open(level, pos)) return false;
        BlockState ground = level.getBlockState(pos.below());
        if (!ground.is(BlockTags.DIRT) && !wood(ground)) return false;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-3, -1, -3), pos.offset(3, 2, 3))) {
            if (wood(level.getBlockState(p))) {
                return place(level, BeetleContent.LARVA_ENTITY.get().create(level), pos);
            }
        }
        return false;
    }

    public static boolean place(ServerLevel level, Mob mob, BlockPos pos) {
        if (mob == null) return false;
        mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.random.nextFloat() * 360, 0);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.NATURAL, null, null);
        return level.addFreshEntity(mob);
    }
}
