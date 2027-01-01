package com.example.beetle.block;

import com.example.beetle.BeetleContent;
import com.example.beetle.core.Vessel;
import com.example.beetle.item.JarOps;
import com.example.beetle.item.VesselItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/** 6 ô hũ trên kệ. Ô 0-2 tầng trên, 3-5 tầng dưới, đếm từ trái sang của người đứng trước. */
public class RackBlockEntity extends BeetleBlockEntity implements Humidifiable {
    public static final int SLOTS = 6;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private final Random rng = new Random();

    public RackBlockEntity(BlockPos pos, BlockState state) {
        super(BeetleContent.RACK_BE.get(), pos, state);
    }

    public ItemStack jar(int slot) { return items.get(slot); }

    @Override
    public void serverTick() {
        long now = level.getGameTime();
        if (now % 100 != 0) return;
        double temp = Climate.airTemp(level, worldPosition), rh = Climate.airHumidity(level, worldPosition);
        boolean changed = false;
        for (ItemStack stack : items) changed |= VesselItem.advance(stack, now, temp, rh, 1.0, rng);
        if (changed) sync(0);
    }

    /** Ô được bấm, tính theo toạ độ điểm chạm trên mặt trước. */
    private int slotAt(BlockHitResult hit, Direction facing) {
        double x = hit.getLocation().x - worldPosition.getX();
        double y = hit.getLocation().y - worldPosition.getY();
        double z = hit.getLocation().z - worldPosition.getZ();
        double across = switch (facing) {
            case SOUTH -> x;
            case EAST -> 1 - z;
            case WEST -> z;
            default -> 1 - x;
        };
        int column = Math.max(0, Math.min(2, (int) (across * 3)));
        return (y >= 0.5 ? 0 : 3) + column;
    }

    public void click(Player player, InteractionHand hand, BlockHitResult hit, Direction facing) {
        ItemStack held = player.getItemInHand(hand);
        int slot = slotAt(hit, facing);
        if (held.getItem() instanceof VesselItem) {
            if (!items.get(slot).isEmpty()) slot = firstEmpty();
            if (slot < 0) { say(player, "Kệ đã đầy."); return; }
            ItemStack one = held.copy();
            one.setCount(1);
            Vessel v = VesselItem.read(one);
            if (v.hasSubstrate() || !v.beetles.isEmpty()) {
                v.lastTime = level.getGameTime();
                VesselItem.write(one, v);
            }
            items.set(slot, one);
            consume(held, player);
        } else if (held.isEmpty()) {
            if (hand != InteractionHand.MAIN_HAND || items.get(slot).isEmpty()) return;
            give(player, items.get(slot));
            items.set(slot, ItemStack.EMPTY);
        } else {
            if (!(items.get(slot).getItem() instanceof VesselItem)) {
                say(player, "Bấm vào ô có hũ.");
                return;
            }
            Vessel v = VesselItem.read(items.get(slot));
            String message = JarOps.apply(v, held, player, Climate.airTemp(level, worldPosition), rng);
            if (message == null) {
                say(player, String.format(Locale.ROOT, "%s | thức ăn %.0f%% | ẩm %.0f%%",
                        v.substrate.label, v.food * 100, v.humidity));
                return;
            }
            v.lastTime = level.getGameTime();
            VesselItem.write(items.get(slot), v);
            say(player, message);
        }
        sync(0);
    }

    private int firstEmpty() {
        for (int i = 0; i < SLOTS; i++) if (items.get(i).isEmpty()) return i;
        return -1;
    }

    /** Máy trộn thay mùn cho hũ còn dưới 30% thức ăn. */
    public void restock(ItemStack soil, Vessel.Substrate substrate) {
        boolean changed = false;
        for (ItemStack stack : items) changed |= VesselItem.restock(stack, soil, substrate);
        if (changed) sync(0);
    }

    @Override
    public double humidify(double target) {
        double used = 0;
        for (ItemStack stack : items) used += VesselItem.humidify(stack, target);
        if (used > 0) sync(0);
        return used;
    }

    @Override
    public void skip(double bioDays, boolean care) {
        double temp = Climate.airTemp(level, worldPosition), rh = Climate.airHumidity(level, worldPosition);
        for (ItemStack stack : items) VesselItem.skip(stack, level.getGameTime(), bioDays, temp, rh, care, rng);
        sync(0);
    }

    @Override public boolean useItem(ItemStack stack, Player player) { return false; }
    @Override public void useEmpty(Player player, boolean sneaking) {}

    @Override
    public List<ItemStack> removeContents() {
        List<ItemStack> out = new ArrayList<>();
        for (ItemStack s : items) if (!s.isEmpty()) out.add(s.copy());
        items.clear();
        return out;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.clear();
        ContainerHelper.loadAllItems(tag, items);
    }
}
