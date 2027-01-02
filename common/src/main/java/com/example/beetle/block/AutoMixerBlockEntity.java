package com.example.beetle.block;

import com.example.beetle.power.PowerSink;
import com.example.beetle.BeetleContent;
import com.example.beetle.core.Fermentation;
import com.example.beetle.core.Vessel;
import com.example.beetle.item.VesselItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Máy trộn mùn tự động: ô 0 mùn cưa, 1 cám, 2 men, 3 bột dinh dưỡng, 4 thành phẩm (phễu đưa vào/ra được).
 * Có nguồn nước kề bên thì tự lấy nước. Tự thay mùn cho hũ trên kệ/tủ gần đó khi thức ăn còn dưới 30%.
 */
public class AutoMixerBlockEntity extends BeetleBlockEntity implements Container, PowerSink {
    private static final int SAWDUST = 0, BRAN = 1, YEAST = 2, ADDITIVE = 3, OUTPUT = 4;

    private final NonNullList<ItemStack> items = NonNullList.withSize(5, ItemStack.EMPTY);
    private double progress = -1;
    private int water; // số mẻ nước còn trong bồn
    private boolean conifer, enriched;
    private long last = -1;
    private int energy; // có điện thì ủ nhanh gấp đôi

    @Override
    public int receivePower(int amount, boolean simulate) {
        int taken = Math.max(0, Math.min(amount, 1000 - energy));
        if (!simulate) energy += taken;
        return taken;
    }

    public AutoMixerBlockEntity(BlockPos pos, BlockState state) {
        super(BeetleContent.MIXER_BE.get(), pos, state);
    }

    private boolean plumbed() {
        if (getBlockState().getValue(BeetleBlock.WATERLOGGED)) return true;
        for (Direction d : Direction.values()) {
            if (level.getFluidState(worldPosition.relative(d)).is(FluidTags.WATER)) return true;
        }
        return false;
    }

    private Item product() {
        return conifer ? BeetleContent.CONIFER_SOIL.get()
                : enriched ? BeetleContent.SUPER_FLAKE_SOIL.get() : BeetleContent.FLAKE_SOIL.get();
    }

    private void work(double days) {
        ItemStack out = items.get(OUTPUT);
        if (progress >= 0) {
            progress += days;
            if (progress < Fermentation.READY_DAY) return;
            if (!out.isEmpty() && (!out.is(product()) || out.getCount() + 4 > 64)) return; // chờ lấy bớt
            if (out.isEmpty()) items.set(OUTPUT, new ItemStack(product(), 4));
            else out.grow(4);
            progress = -1;
        }
        boolean pine = items.get(SAWDUST).is(BeetleContent.CONIFER_SAWDUST.get());
        if (items.get(SAWDUST).getCount() < 4 || items.get(BRAN).getCount() < 2 || items.get(YEAST).isEmpty()) return;
        if (!plumbed()) {
            if (water <= 0) return;
            water--;
        }
        conifer = pine;
        enriched = !items.get(ADDITIVE).isEmpty();
        items.get(SAWDUST).shrink(4);
        items.get(BRAN).shrink(2);
        items.get(YEAST).shrink(1);
        if (enriched) items.get(ADDITIVE).shrink(1);
        progress = 0;
    }

    /** Thay mùn tốt cho hũ sắp hết thức ăn (mùn mồi giữ lại nên không sốc). */
    private void serveNeighbours() {
        ItemStack out = items.get(OUTPUT);
        if (out.isEmpty() || out.is(BeetleContent.CONIFER_SOIL.get())) return;
        Vessel.Substrate soil = VesselItem.substrateOf(out);
        for (BlockPos p : BlockPos.betweenClosed(worldPosition.offset(-2, -1, -2), worldPosition.offset(2, 3, 2))) {
            if (level.getBlockEntity(p) instanceof RackBlockEntity rack) rack.restock(out, soil);
            else if (level.getBlockEntity(p) instanceof BreedingChamberBlockEntity chamber) chamber.restock(out, soil);
            if (out.isEmpty()) return;
        }
    }

    @Override
    public void serverTick() {
        long now = level.getGameTime();
        if (now % 100 != 0) return;
        if (last < 0) last = now;
        double days = Math.min(30, (now - last) / TICKS_PER_BIO_DAY);
        if (energy >= 100 && progress >= 0) {
            energy -= 100;
            days *= 2;
        }
        work(days);
        last = now;
        serveNeighbours();
        sync(progress >= 0 ? 1 : 0);
    }

    @Override
    public void skip(double bioDays, boolean care) {
        for (double left = bioDays; left > 0; left -= 1) work(1);
        serveNeighbours();
        sync(progress >= 0 ? 1 : 0);
    }

    private int slotFor(ItemStack s) {
        if (s.is(BeetleContent.SAWDUST.get()) || s.is(BeetleContent.CONIFER_SAWDUST.get())) return SAWDUST;
        if (s.is(BeetleContent.BRAN.get())) return BRAN;
        if (s.is(BeetleContent.YEAST.get())) return YEAST;
        if (s.is(BeetleContent.ADDITIVE_POWDER.get())) return ADDITIVE;
        return -1;
    }

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        if (stack.is(Items.WATER_BUCKET)) {
            if (water >= 16) { say(player, "Bồn nước đã đầy."); return true; }
            water += 4;
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
                give(player, new ItemStack(Items.BUCKET));
            }
        } else {
            int slot = slotFor(stack);
            if (slot < 0) return false;
            ItemStack in = items.get(slot);
            if (!in.isEmpty() && !in.is(stack.getItem())) { say(player, "Ngăn đó đang có loại khác."); return true; }
            int move = Math.min(stack.getCount(), 64 - in.getCount());
            if (in.isEmpty()) items.set(slot, new ItemStack(stack.getItem(), move));
            else in.grow(move);
            if (!player.getAbilities().instabuild) stack.shrink(move);
        }
        report(player);
        setChanged();
        return true;
    }

    @Override
    public void useEmpty(Player player, boolean sneaking) {
        if (!items.get(OUTPUT).isEmpty()) {
            give(player, items.get(OUTPUT).copy());
            items.set(OUTPUT, ItemStack.EMPTY);
            setChanged();
        }
        report(player);
    }

    private void report(Player player) {
        say(player, String.format(Locale.ROOT, "Máy trộn | cưa %d cám %d men %d phụ gia %d | nước %s | %s",
                items.get(SAWDUST).getCount(), items.get(BRAN).getCount(), items.get(YEAST).getCount(),
                items.get(ADDITIVE).getCount(), plumbed() ? "nguồn" : String.valueOf(water),
                progress < 0 ? "đang chờ nguyên liệu (4 cưa, 2 cám, 1 men)"
                        : String.format(Locale.ROOT, "đang ủ %.0f%%", 100 * progress / Fermentation.READY_DAY)));
    }

    @Override
    public List<ItemStack> removeContents() {
        List<ItemStack> out = new ArrayList<>();
        for (ItemStack s : items) if (!s.isEmpty()) out.add(s.copy());
        items.clear();
        return out;
    }

    @Override public int getContainerSize() { return items.size(); }

    @Override
    public boolean isEmpty() {
        for (ItemStack s : items) if (!s.isEmpty()) return false;
        return true;
    }

    @Override public ItemStack getItem(int slot) { return items.get(slot); }
    @Override public ItemStack removeItem(int slot, int count) { return ContainerHelper.removeItem(items, slot, count); }
    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(items, slot); }
    @Override public void setItem(int slot, ItemStack stack) { items.set(slot, stack); setChanged(); }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return slotFor(stack) == slot; }
    @Override public boolean stillValid(Player player) { return level.getBlockEntity(worldPosition) == this; }
    @Override public void clearContent() { items.clear(); }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
        tag.putDouble("Progress", progress);
        tag.putInt("Water", water);
        tag.putBoolean("Conifer", conifer);
        tag.putBoolean("Enriched", enriched);
        tag.putLong("LastTime", last);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.clear();
        ContainerHelper.loadAllItems(tag, items);
        progress = tag.contains("Progress") ? tag.getDouble("Progress") : -1;
        water = tag.getInt("Water");
        conifer = tag.getBoolean("Conifer");
        enriched = tag.getBoolean("Enriched");
        last = tag.contains("LastTime") ? tag.getLong("LastTime") : -1;
    }
}
