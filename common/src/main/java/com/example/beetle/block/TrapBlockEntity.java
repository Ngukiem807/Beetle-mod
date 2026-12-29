package com.example.beetle.block;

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
 * Bẫy bọ F0. Bẫy trái cây cần mồi (hỏng sau 2 ngày Minecraft); bẫy đèn chỉ chạy ban đêm,
 * phải thấy trời và có tín hiệu redstone hoặc bột glowstone.
 * LOOK: trái cây 0 trống, 1 có mồi, 2 có mồi + bọ, 3 hết mồi còn bọ.
 *       đèn      0 tắt, 1 sáng, 2 sáng + bọ, 3 tắt còn bọ.
 */
public class TrapBlockEntity extends BeetleBlockEntity {
    private static final int CAPACITY = 4;
    private static final int INTERVAL = 200;
    private static final int BAIT_TICKS = 2 * BioTime.TICKS_PER_MC_DAY;
    private static final int DUST_TICKS = 12000, MAX_FUEL = 48000;

    private final boolean lightTrap;
    private final List<BeetleData> catches = new ArrayList<>();
    private final Random rng = new Random();
    private int supply; // tick mồi hoặc tick nhiên liệu còn lại
    private boolean active;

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
            boolean powered = level.hasNeighborSignal(worldPosition);
            active = night && level.canSeeSky(worldPosition.above()) && (powered || supply > 0);
            if (active && !powered) supply = Math.max(0, supply - INTERVAL);
        } else {
            active = supply > 0;
            supply = Math.max(0, supply - INTERVAL);
        }
        if (active && catches.size() < CAPACITY && rng.nextDouble() < chance(night)) attract(night);
        sync(look());
    }

    private double chance(boolean night) {
        double c = lightTrap ? 0.045 : night ? 0.035 : 0.008;
        if (level.isRainingAt(worldPosition.above())) c *= 0.3;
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
        Species s = Habitat.pick(Climate.zone(level, worldPosition), x -> {
            boolean flower = x.family == Species.Family.CETONIINAE;
            return lightTrap ? !flower : night || flower;
        }, rng);
        if (s != null) catches.add(BeetleData.wildAdult(s, rng));
    }

    private int look() {
        boolean caught = !catches.isEmpty();
        boolean on = lightTrap ? active : supply > 0;
        if (on) return caught ? 2 : 1;
        return caught ? 3 : 0;
    }

    private static boolean isBait(ItemStack stack) {
        return stack.is(Items.APPLE) || stack.is(Items.MELON_SLICE)
                || stack.is(Items.SWEET_BERRIES) || stack.is(Items.GLOW_BERRIES);
    }

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        if (stack.is(BeetleContent.DEBUG_CLOCK.get()) && player.getAbilities().instabuild) {
            if (catches.size() < CAPACITY) attract(true);
            say(player, "Đã thử một lượt dẫn dụ.");
        } else if (!lightTrap && isBait(stack)) {
            if (supply > BAIT_TICKS / 2) {
                say(player, "Mồi trong bẫy còn tốt.");
                return true;
            }
            supply = BAIT_TICKS;
            consume(stack, player);
            say(player, "Đã đặt mồi. Trái cây sẽ lên men và dẫn dụ bọ.");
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

    @Override
    public void useEmpty(Player player, boolean sneaking) {
        if (!catches.isEmpty()) {
            int count = catches.size();
            removeContents().forEach(s -> give(player, s));
            say(player, "Thu được " + count + " con bọ.");
            sync(look());
            return;
        }
        double minutes = supply / 1200.0;
        say(player, lightTrap
                ? String.format(Locale.ROOT, "Bẫy đèn | nhiên liệu %.1f phút | chưa có bọ", minutes)
                : String.format(Locale.ROOT, "Bẫy trái cây | mồi còn %.1f phút | chưa có bọ", minutes));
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
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        catches.clear();
        ListTag list = tag.getList("Catches", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) catches.add(BeetleData.load(list.getCompound(i)));
        supply = tag.getInt("Supply");
    }
}
