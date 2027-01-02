package com.example.beetle.block;

import com.example.beetle.BeetleContent;
import com.example.beetle.core.BeetleData;
import com.example.beetle.core.BioTime;
import com.example.beetle.core.Habitat;
import com.example.beetle.core.Mutation;
import com.example.beetle.core.Species;
import com.example.beetle.entity.BeetleEntity;
import com.example.beetle.net.Notify;
import com.example.beetle.power.PowerSink;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Lõi bẫy sinh thái 3x3x3. Khi dựng đúng và có mồi: gọi bọ hoang tới quanh bẫy, dụ bọ gần đó
 * và giữ lại những con đi vào lồng. Có điện thì mạnh gấp đôi.
 */
public class TrapCoreBlockEntity extends BeetleBlockEntity implements Attracting, PowerSink {
    private static final int CAPACITY = 12, INTERVAL = 100, MAX_NEARBY = 8, BUFFER = 4000, BOOST_COST = 500;

    private final List<BeetleData> catches = new ArrayList<>();
    private final Random rng = new Random();
    private int lure, energy;
    private boolean formed;

    public TrapCoreBlockEntity(BlockPos pos, BlockState state) {
        super(BeetleContent.TRAP_CORE_BE.get(), pos, state);
    }

    @Override public boolean attracting() { return formed && lure > 0 && catches.size() < CAPACITY; }

    @Override
    public int receivePower(int amount, boolean simulate) {
        int taken = Math.max(0, Math.min(amount, BUFFER - energy));
        if (!simulate && taken > 0) energy += taken;
        return taken;
    }

    private boolean frame(int dx, int dy, int dz) {
        return level.getBlockState(worldPosition.offset(dx, dy, dz)).is(BeetleContent.TRAP_FRAME.get());
    }

    /** Những phần còn thiếu của cấu trúc; rỗng là đã dựng đúng. */
    private List<String> missing() {
        int floor = 0, posts = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if ((dx != 0 || dz != 0) && !frame(dx, 0, dz)) floor++;
                if (dx != 0 && dz != 0) {
                    if (!frame(dx, 1, dz)) posts++;
                    if (!frame(dx, 2, dz)) posts++;
                }
            }
        }
        List<String> out = new ArrayList<>();
        if (floor > 0) out.add("!Tầng đáy: thiếu " + floor + "/8 khung bẫy quanh lõi");
        if (posts > 0) out.add("!Cột góc tầng 2-3: thiếu " + posts + "/8 khung bẫy");
        if (!level.getBlockState(worldPosition.above()).isAir()) out.add("!Ô ngay trên lõi phải để trống");
        BlockState lamp = level.getBlockState(worldPosition.above(2));
        if (!(lamp.is(Blocks.GLOWSTONE) || lamp.is(Blocks.SHROOMLIGHT) || lamp.is(Blocks.SEA_LANTERN)
                || lamp.is(Blocks.LANTERN) || lamp.is(BeetleContent.LIGHT_TRAP.get()))) {
            out.add("!Giữa nóc: cần đèn (glowstone, shroomlight, đèn biển, đèn lồng hoặc bẫy đèn)");
        }
        return out;
    }

    @Override
    public void serverTick() {
        if (level.getGameTime() % INTERVAL != 0) return;
        formed = missing().isEmpty();
        if (formed && lure > 0) {
            lure = Math.max(0, lure - INTERVAL);
            boolean boost = energy >= BOOST_COST;
            if (boost) energy -= BOOST_COST;
            catchInside();
            if (catches.size() < CAPACITY && rng.nextDouble() < (boost ? 0.2 : 0.09)) summon();
        }
        int look = catches.isEmpty() ? formed && lure > 0 ? 1 : 0 : 2;
        if (getBlockState().getValue(BeetleBlock.LOOK) != look) sync(look);
        else setChanged();
    }

    private void catchInside() {
        AABB box = new AABB(worldPosition.above()).inflate(1.2, 0.6, 1.2);
        for (BeetleEntity beetle : level.getEntitiesOfClass(BeetleEntity.class, box,
                e -> e.isAlive() && !e.isReleased() && !e.isClinging())) {
            BeetleData data = beetle.beetle();
            if (data == null || catches.size() >= CAPACITY) continue;
            catches.add(data);
            beetle.discard();
            level.playSound(null, worldPosition, SoundEvents.HONEY_BLOCK_PLACE, SoundSource.BLOCKS, 0.8f, 1.3f);
        }
    }

    /** Ép một con bọ hoang xuất hiện quanh bẫy, đúng loài theo vùng khí hậu. */
    private void summon() {
        if (!(level instanceof ServerLevel server)) return;
        if (level.getEntitiesOfClass(BeetleEntity.class, new AABB(worldPosition).inflate(14), e -> true).size()
                >= MAX_NEARBY) {
            return;
        }
        Species species = Habitat.pick(Climate.region(level, worldPosition), s -> true, rng);
        if (species == null) return;
        BeetleEntity beetle = BeetleContent.BEETLE_ENTITY.get().create(server);
        if (beetle == null) return;
        int dx = (2 + rng.nextInt(4)) * (rng.nextBoolean() ? 1 : -1);
        int dz = (2 + rng.nextInt(4)) * (rng.nextBoolean() ? 1 : -1);
        BlockPos at = server.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, worldPosition.offset(dx, 0, dz));
        if (Math.abs(at.getY() - worldPosition.getY()) > 6) at = worldPosition.above(3);
        beetle.setBeetle(BeetleData.wildAdult(species, rng));
        beetle.moveTo(at.getX() + 0.5, at.getY() + 0.1, at.getZ() + 0.5, rng.nextFloat() * 360, 0);
        server.addFreshEntity(beetle);
        server.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.getX() + 0.5, at.getY() + 0.4, at.getZ() + 0.5,
                6, 0.3, 0.2, 0.3, 0);
    }

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        if (stack.is(BeetleContent.MAGNIFIER.get())) {
            report(player);
            return true;
        }
        if (!stack.is(BeetleContent.BEETLE_LURE.get())) return false;
        int full = 2 * BioTime.TICKS_PER_MC_DAY;
        if (lure > full / 2) {
            say(player, "Mồi trong bẫy còn tốt.");
            return true;
        }
        lure = full;
        consume(stack, player);
        say(player, missing().isEmpty() ? "+Bẫy đã dựng đúng, bắt đầu dụ bọ."
                : "Đã đặt mồi. Cấu trúc chưa đủ: chuột phải tay không để xem.");
        setChanged();
        return true;
    }

    private void report(Player player) {
        List<String> lines = new ArrayList<>(missing());
        if (lines.isEmpty()) lines.add("+Cấu trúc 3x3x3 hoàn chỉnh.");
        lines.add(lure > 0 ? "Mồi còn " + lure / 1200 + " phút" : "!Chưa có mồi lure");
        lines.add("%" + energy * 100 / BUFFER + "|Điện tăng lực");
        lines.add("Đang giữ " + catches.size() + "/" + CAPACITY + " con");
        long rare = catches.stream().filter(b -> b.mutation != Mutation.NONE).count();
        if (rare > 0) lines.add("+★ Có " + rare + " con đột biến!");
        Notify.panel(player, "Bẫy sinh thái 3x3x3", lines);
    }

    @Override
    public void useEmpty(Player player, boolean sneaking) {
        if (!catches.isEmpty() && !sneaking) {
            int count = catches.size();
            removeContents().forEach(s -> give(player, s));
            say(player, "Thu được " + count + " con bọ.");
            sync(0);
        } else {
            report(player);
        }
    }

    @Override
    public void skip(double bioDays, boolean care) {
        for (int i = 0; i < 6 && catches.size() < CAPACITY; i++) {
            Species s = Habitat.pick(Climate.region(level, worldPosition), x -> true, rng);
            if (s != null) catches.add(BeetleData.wildAdult(s, rng));
        }
        sync(2);
    }

    @Override
    public List<ItemStack> removeContents() {
        List<ItemStack> out = new ArrayList<>();
        for (BeetleData b : catches) out.add(BeetleContent.beetleStack(b));
        catches.clear();
        return out;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ListTag list = new ListTag();
        for (BeetleData b : catches) list.add(b.save());
        tag.put("Catches", list);
        tag.putInt("Lure", lure);
        tag.putInt("Energy", energy);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        catches.clear();
        ListTag list = tag.getList("Catches", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) catches.add(BeetleData.load(list.getCompound(i)));
        lure = tag.getInt("Lure");
        energy = tag.getInt("Energy");
    }
}
