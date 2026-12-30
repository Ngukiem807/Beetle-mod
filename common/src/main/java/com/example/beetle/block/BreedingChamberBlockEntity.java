package com.example.beetle.block;

import com.example.beetle.BeetleContent;
import com.example.beetle.core.Vessel;
import com.example.beetle.item.FloralFoamItem;
import com.example.beetle.item.VesselItem;
import com.example.beetle.menu.IncubatorMenu;
import net.minecraft.core.BlockPos;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Tủ mát điều nhiệt (mini / tiêu chuẩn / công nghiệp). Giữ nhiệt đã chỉnh khi có đá hoặc điện,
 * và chạy sinh học cho từng hũ nằm trên kệ, ghi thẳng vào BlockEntityTag của item.
 */
public class BreedingChamberBlockEntity extends BeetleBlockEntity implements Container, MenuProvider {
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
                default -> (int) Math.round(outside);
            };
        }
        @Override public void set(int i, int value) {}
        @Override public int getCount() { return 6; }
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

    public int receiveEnergy(int amount, boolean simulate) {
        int taken = Math.max(0, Math.min(amount, MAX_ENERGY - energy));
        if (!simulate && taken > 0) { energy += taken; setChanged(); }
        return taken;
    }

    public void adjustTemp(int delta) {
        setTemp = Math.max(MIN_TEMP, Math.min(MAX_TEMP, setTemp + delta));
        sync(running ? 1 : 0);
    }

    private boolean isHumidifier(int slot) {
        ItemStack s = items.get(slot);
        return s.is(Items.WATER_BUCKET) || s.is(BeetleContent.FLORAL_FOAM.get()) && FloralFoamItem.water(s) > 0;
    }

    public double airHumidity() {
        for (int i = tier.jarSlots; i < tier.size(); i++) if (isHumidifier(i)) return 75;
        return 40;
    }

    @Override
    public void serverTick() {
        long now = level.getGameTime();
        if (now % STEP != 0) return;
        outside = Climate.outsideTemp(level, worldPosition);
        double load = 1 + Math.abs(outside - setTemp) / 10; // lệch nhiệt càng nhiều càng tốn
        boolean on = false;
        if (energy >= FE_PER_STEP * load) { energy -= (int) (FE_PER_STEP * load); on = true; }
        else if (coolant >= STEP * load) { coolant -= (int) (STEP * load); on = true; }
        if (on != running) { running = on; sync(on ? 1 : 0); }
        else setChanged();

        if (now % ITEM_INTERVAL != 0) return;
        if (lastItemTick < 0) lastItemTick = now;
        double days = Math.min(30, (now - lastItemTick) / TICKS_PER_BIO_DAY);
        lastItemTick = now;
        tickItems(days);
    }

    private void tickItems(double days) {
        double inside = running ? setTemp : outside;
        double humidity = airHumidity();
        boolean changed = false;
        for (int i = 0; i < tier.jarSlots; i++) {
            ItemStack stack = items.get(i);
            if (!(stack.getItem() instanceof VesselItem)) continue;
            Vessel vessel = VesselItem.read(stack);
            if (vessel.beetles.isEmpty() && !vessel.hasSubstrate()) continue;
            for (double left = days; left > 1e-9; left -= 1) {
                vessel.tick(inside, humidity, Math.min(1, left), rng);
            }
            VesselItem.write(stack, vessel);
            changed = true;
        }
        drainHumidifier(days);
        if (changed) sync(running ? 1 : 0);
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
        if (stack.is(BeetleContent.DEBUG_CLOCK.get()) && player.getAbilities().instabuild) {
            tickItems(10);
            say(player, "Đã tua 10 ngày sinh học cho các hũ trong tủ.");
            return true;
        }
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
