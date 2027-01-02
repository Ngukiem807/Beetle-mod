package com.example.beetle.block;

import com.example.beetle.power.PowerSink;
import com.example.beetle.BeetleContent;
import com.example.beetle.core.BeetleData;
import com.example.beetle.core.BioTime;
import com.example.beetle.core.Habitat;
import com.example.beetle.core.Species;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Bẫy bọ F0. Cả hai loại đều phải đặt mồi lure mới dẫn dụ được bọ (bẫy trái cây: 2 ngày Minecraft
 * mỗi mồi, bẫy đèn: 1 ngày). Bẫy đèn chỉ chạy ban đêm, thấy trời và có redstone hoặc bột glowstone.
 * LOOK: trái cây 0 trống, 1 có mồi, 2 có mồi + bọ, 3 hết mồi còn bọ.
 *       đèn      0 tắt, 1 sáng, 2 sáng + bọ, 3 tắt còn bọ.
 */
public class TrapBlockEntity extends BeetleBlockEntity implements PowerSink {
    private static final int CAPACITY = 4;
    private static final int INTERVAL = 200;
    private static final int DUST_TICKS = 12000, MAX_FUEL = 48000;

    private final boolean lightTrap;
    private final List<BeetleData> catches = new ArrayList<>();
    private final Random rng = new Random();
    private int supply; // bẫy đèn: tick nhiên liệu còn lại
    private int lure;   // tick mồi lure còn lại
    private boolean active;
    private int energy;  // bẫy đèn: điện từ lưới, thay cho glowstone

    @Override
    public int receivePower(int amount, boolean simulate) {
        if (!lightTrap) return 0;
        int taken = Math.max(0, Math.min(amount, 800 - energy));
        if (!simulate) energy += taken;
        return taken;
    }

    private TrapBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, boolean lightTrap) {
        super(type, pos, state);
        this.lightTrap = lightTrap;
    }

    public static TrapBlockEntity fruit(BlockPos pos, BlockState state) {
        return new TrapBlockEntity(BeetleContent.FRUIT_TRAP_BE.get(), pos, state, false);
    }

    public static TrapBlockEntity light(BlockPos pos, BlockState state) {
        return new TrapBlockEntity(BeetleContent.LIGHT_TRAP_BE.get(), pos, state, true);
    }

    @Override
    public void serverTick() {
        if (level.getGameTime() % INTERVAL != 0) return;
        boolean night = level.isNight();
        if (lightTrap) {
            boolean powered = level.hasNeighborSignal(worldPosition) || energy >= 200;
            if (night && energy >= 200) energy -= 200;
            active = night && level.canSeeSky(worldPosition.above()) && (powered || supply > 0);
            if (active && !powered) supply = Math.max(0, supply - INTERVAL);
        } else {
            active = lure > 0;
        }
        if (active && lure > 0) {
            lure = Math.max(0, lure - INTERVAL);
            if (catches.size() < CAPACITY && rng.nextDouble() < chance(night)) attract(night);
        }
        sync(look());
    }

    private double chance(boolean night) {
        double c = lightTrap ? 0.045 : night ? 0.035 : 0.008;
        if (level.isRainingAt(worldPosition.above())) c *= 0.3;
        if (Attractors.nearest(level, worldPosition, 5) != null) c *= 1.5;
        return treeNearby() ? c : c * 0.2;
    }

    private boolean treeNearby() {
        for (BlockPos p : BlockPos.betweenClosed(worldPosition.offset(-6, -2, -6), worldPosition.offset(6, 4, 6))) {
            if (level.getBlockState(p).is(BlockTags.LOGS)) return true;
        }
        return false;
    }

    /** Đèn hút bọ hung và kẹp kìm; trái cây hút mọi nhóm, ban ngày chỉ có bọ hoa. */
    private void attract(boolean night) {
        Species s = Habitat.pick(Climate.region(level, worldPosition), x -> {
            boolean flower = x.family == Species.Family.CETONIINAE;
            return lightTrap ? !flower : night || flower;
        }, rng);
        if (s != null) catches.add(BeetleData.wildAdult(s, rng));
    }

    private int look() {
        boolean caught = !catches.isEmpty();
        boolean on = lightTrap ? active : lure > 0;
        if (on) return caught ? 2 : 1;
        return caught ? 3 : 0;
    }

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        if (stack.is(BeetleContent.BEETLE_LURE.get())) {
            int full = (lightTrap ? 1 : 2) * BioTime.TICKS_PER_MC_DAY;
            if (lure > full / 2) {
                say(player, "Mồi trong bẫy còn tốt.");
                return true;
            }
            lure = full;
            consume(stack, player);
            say(player, lightTrap ? "Đã đặt mồi lure. Đèn cần thêm bột glowstone hoặc redstone."
                    : "Đã đặt mồi lure, mùi lên men sẽ dẫn dụ bọ.");
        } else if (lightTrap && stack.is(Items.GLOWSTONE_DUST)) {
            if (supply + DUST_TICKS > MAX_FUEL) {
                say(player, "Đèn đã đầy nhiên liệu.");
                return true;
            }
            supply += DUST_TICKS;
            consume(stack, player);
            say(player, "Đã nạp đèn. Đèn chỉ bật vào ban đêm dưới trời thoáng.");
        } else {
            return false;
        }
        sync(look());
        return true;
    }

    /** Tua 10 ngày: coi như mỗi đêm bẫy bắt được thêm (không cần mồi khi thử nghiệm). */
    @Override
    public void skip(double bioDays, boolean care) {
        for (int i = 0; i < 6 && catches.size() < CAPACITY; i++) attract(true);
        sync(look());
    }

    @Override
    public void useEmpty(Player player, boolean sneaking) {
        if (!catches.isEmpty()) {
            int count = catches.size();
            removeContents().forEach(s -> give(player, s));
            say(player, "Thu được " + count + " con bọ.");
            sync(look());
            return;
        }
        String bait = lure > 0 ? String.format(Locale.ROOT, "mồi còn %.1f phút", lure / 1200.0)
                : "CHƯA CÓ MỒI LURE";
        say(player, lightTrap
                ? String.format(Locale.ROOT, "Bẫy đèn | %s | nhiên liệu %.1f phút", bait, supply / 1200.0)
                : "Bẫy trái cây | " + bait);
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
        tag.putInt("Supply", supply);
        tag.putInt("Lure", lure);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        catches.clear();
        ListTag list = tag.getList("Catches", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) catches.add(BeetleData.load(list.getCompound(i)));
        supply = tag.getInt("Supply");
        lure = tag.getInt("Lure");
    }
}
