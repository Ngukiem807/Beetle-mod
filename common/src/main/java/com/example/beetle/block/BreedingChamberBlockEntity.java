package com.example.beetle.block;

import com.example.beetle.power.PowerSink;
import com.example.beetle.BeetleContent;
import com.example.beetle.core.Vessel;
import com.example.beetle.item.FloralFoamItem;
import com.example.beetle.item.VesselItem;
import com.example.beetle.menu.IncubatorMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Tủ mát điều nhiệt (mini / tiêu chuẩn / công nghiệp). Giữ nhiệt đã chỉnh khi có đá hoặc điện,
 * và chạy sinh học cho từng hũ nằm trên kệ, ghi thẳng vào BlockEntityTag của item.
 */
public class BreedingChamberBlockEntity extends BeetleBlockEntity implements Container, MenuProvider, Humidifiable, PowerSink {
    public static final int MAX_ENERGY = 20000, MIN_TEMP = 16, MAX_TEMP = 28;
    private static final int MAX_COOLANT = 288000;
    private static final int STEP = 20, FE_PER_STEP = 200, ITEM_INTERVAL = 100;

    private final IncubatorBlock.Tier tier;
    private final NonNullList<ItemStack> items;
    private final Random rng = new Random();
    private int coolant, energy, setTemp = 22;
    private boolean running;
    private double outside = 22, bucketDays;
    private long lastItemTick = -1;
    private boolean groupWet;
    private int groupSize = 1;

    /** 0 nhiệt đặt, 1 ẩm, 2 phút đá, 3 FE, 4 đang chạy, 5 nhiệt ngoài. */
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case 0 -> setTemp;
                case 1 -> (int) airHumidity();
                case 2 -> coolant / 1200;
                case 3 -> energy;
                case 4 -> running ? 1 : 0;
                case 6 -> groupSize;
                default -> (int) Math.round(outside);
            };
        }
        @Override public void set(int i, int value) {}
        @Override public int getCount() { return 7; }
    };

    public BreedingChamberBlockEntity(BlockPos pos, BlockState state) {
        super(BeetleContent.CHAMBER_BE.get(), pos, state);
        tier = state.getBlock() instanceof IncubatorBlock block ? block.tier : IncubatorBlock.Tier.STANDARD;
        items = NonNullList.withSize(tier.size(), ItemStack.EMPTY);
    }

    public IncubatorBlock.Tier tier() { return tier; }
    public int setTemp() { return setTemp; }
    public boolean running() { return running; }
    public int energy() { return energy; }

    @Override
    public int receivePower(int amount, boolean simulate) { return receiveEnergy(amount, simulate); }

    public int receiveEnergy(int amount, boolean simulate) {
        int taken = Math.max(0, Math.min(amount, MAX_ENERGY - energy));
        if (!simulate && taken > 0) { energy += taken; setChanged(); }
        return taken;
    }

    /** Chỉnh nhiệt cho cả hệ tủ ghép. */
    public void adjustTemp(int delta) {
        int next = Math.max(MIN_TEMP, Math.min(MAX_TEMP, setTemp + delta));
        for (BreedingChamberBlockEntity c : group()) {
            c.setTemp = next;
            c.sync(c.running ? 1 : 0);
        }
    }

    /** Các tủ cùng loại, cùng hướng đang ghép liền (trái, phải, trên, dưới), kể cả tủ này. */
    public List<BreedingChamberBlockEntity> group() {
        List<BreedingChamberBlockEntity> out = new ArrayList<>();
        BlockState mine = getBlockState();
        if (tier != IncubatorBlock.Tier.STANDARD || level == null) {
            out.add(this);
            return out;
        }
        Direction facing = mine.getValue(IncubatorBlock.FACING);
        Deque<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        queue.add(worldPosition);
        seen.add(worldPosition);
        while (!queue.isEmpty() && out.size() < 64) {
            BlockPos p = queue.poll();
            if (!(level.getBlockEntity(p) instanceof BreedingChamberBlockEntity c)
                    || c.getBlockState().getBlock() != mine.getBlock()
                    || c.getBlockState().getValue(IncubatorBlock.FACING) != facing) continue;
            out.add(c);
            for (Direction d : Direction.values()) {
                if (d == facing || d == facing.getOpposite()) continue;
                BlockPos next = p.relative(d);
                if (seen.add(next)) queue.add(next);
            }
        }
        return out;
    }

    private boolean isHumidifier(int slot) {
        ItemStack s = items.get(slot);
        return s.is(Items.WATER_BUCKET) || s.is(BeetleContent.FLORAL_FOAM.get()) && FloralFoamItem.water(s) > 0;
    }

    private boolean ownHumidifier() {
        for (int i = tier.jarSlots; i < tier.size(); i++) if (isHumidifier(i)) return true;
        return false;
    }

    public double airHumidity() { return ownHumidifier() || groupWet ? 80 : 40; }

    @Override
    public void serverTick() {
        long now = level.getGameTime();
        if (now % STEP != 0) return;
        outside = Climate.outsideTemp(level, worldPosition);
        double load = 1 + Math.abs(outside - setTemp) / 10; // lệch nhiệt càng nhiều càng tốn
        int fe = (int) (FE_PER_STEP * load), ice = (int) (STEP * load);
        boolean on = false;
        List<BreedingChamberBlockEntity> all = group();
        groupSize = all.size();
        // dùng điện/đá của mình trước, hết thì lấy từ tủ khác trong hệ
        for (BreedingChamberBlockEntity c : all) {
            if (c.energy >= fe) { c.energy -= fe; on = true; break; }
            if (c.coolant >= ice) { c.coolant -= ice; on = true; break; }
        }
        groupWet = false;
        for (BreedingChamberBlockEntity c : all) groupWet |= c.ownHumidifier();
        if (on != running) { running = on; sync(on ? 1 : 0); }
        else setChanged();

        if (now % ITEM_INTERVAL != 0) return;
        double inside = running ? setTemp : outside;
        double humidity = airHumidity();
        boolean changed = false;
        for (int i = 0; i < tier.jarSlots; i++) {
            changed |= VesselItem.advance(items.get(i), now, inside, humidity, 1.0, rng);
        }
        if (lastItemTick >= 0) drainHumidifier(Math.min(30, (now - lastItemTick) / TICKS_PER_BIO_DAY));
        lastItemTick = now;
        if (changed) sync(running ? 1 : 0);
    }

    @Override
    public void skip(double bioDays, boolean care) {
        double inside = running ? setTemp : Climate.outsideTemp(level, worldPosition);
        double humidity = care ? 80 : airHumidity();
        for (int i = 0; i < tier.jarSlots; i++) {
            VesselItem.skip(items.get(i), level.getGameTime(), bioDays, inside, humidity, care, rng);
        }
        sync(running ? 1 : 0);
    }

    public void restock(ItemStack soil, Vessel.Substrate substrate) {
        boolean changed = false;
        for (int i = 0; i < tier.jarSlots; i++) changed |= VesselItem.restock(items.get(i), soil, substrate);
        if (changed) sync(running ? 1 : 0);
    }

    @Override
    public double humidify(double target) {
        double used = 0;
        for (int i = 0; i < tier.jarSlots; i++) used += VesselItem.humidify(items.get(i), target);
        if (used > 0) sync(running ? 1 : 0);
        return used;
    }

    private void drainHumidifier(double days) {
        for (int i = tier.jarSlots; i < tier.size(); i++) {
            if (!isHumidifier(i)) continue;
            ItemStack s = items.get(i);
            if (s.is(Items.WATER_BUCKET)) {
                bucketDays += days;
                if (bucketDays > 100) { bucketDays = 0; items.set(i, new ItemStack(Items.BUCKET)); }
            } else {
                FloralFoamItem.setWater(s, FloralFoamItem.water(s) - 0.5 * days);
            }
            return; // mỗi lúc chỉ một nguồn ẩm bay hơi
        }
    }

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        int ticks = stack.is(Items.ICE) || stack.is(Items.SNOW_BLOCK) ? 6000
                : stack.is(Items.PACKED_ICE) ? 24000
                : stack.is(Items.BLUE_ICE) ? 72000 : 0;
        if (ticks == 0) return false;
        if (coolant + ticks > MAX_COOLANT) { say(player, "Ngăn đá đã đầy."); return true; }
        coolant += ticks;
        consume(stack, player);
        setChanged();
        say(player, "Đã nạp đá: còn " + coolant / 1200 + " phút.");
        return true;
    }

    @Override
    public void useEmpty(Player player, boolean sneaking) { player.openMenu(this); }

    @Override
    public List<ItemStack> removeContents() {
        List<ItemStack> out = new ArrayList<>();
        for (ItemStack s : items) if (!s.isEmpty()) out.add(s.copy());
        items.clear();
        return out;
    }

    // ---------- MenuProvider ----------

    @Override
    public Component getDisplayName() { return getBlockState().getBlock().getName(); }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new IncubatorMenu(id, inventory, this, tier, data);
    }

    // ---------- Container ----------

    @Override public int getContainerSize() { return items.size(); }

    @Override
    public boolean isEmpty() {
        for (ItemStack s : items) if (!s.isEmpty()) return false;
        return true;
    }

    @Override public ItemStack getItem(int slot) { return items.get(slot); }

    /** Phễu cũng chỉ đưa được đúng loại vào đúng ô. */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot >= tier.jarSlots) {
            return stack.is(BeetleContent.FLORAL_FOAM.get()) || stack.is(Items.WATER_BUCKET);
        }
        return items.get(slot).isEmpty() && stack.getItem() instanceof VesselItem v && v.volumeMl() <= tier.maxVolume;
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        ItemStack out = ContainerHelper.removeItem(items, slot, count);
        if (!out.isEmpty()) contentsChanged();
        return out;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(items, slot); }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        contentsChanged();
    }

    private void contentsChanged() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return level.getBlockEntity(worldPosition) == this && player.distanceToSqr(
                worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5) <= 64;
    }

    @Override public void clearContent() { items.clear(); }

    // ---------- Lưu ----------

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
        tag.putInt("Coolant", coolant);
        tag.putInt("Energy", energy);
        tag.putInt("SetTemp", setTemp);
        tag.putBoolean("Running", running);
        tag.putDouble("BucketDays", bucketDays);
        tag.putLong("LastTime", lastItemTick);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.clear();
        ContainerHelper.loadAllItems(tag, items);
        coolant = tag.getInt("Coolant");
        energy = tag.getInt("Energy");
        setTemp = tag.contains("SetTemp") ? tag.getInt("SetTemp") : 22;
        running = tag.getBoolean("Running");
        bucketDays = tag.getDouble("BucketDays");
        lastItemTick = tag.contains("LastTime") ? tag.getLong("LastTime") : -1;
    }
}
