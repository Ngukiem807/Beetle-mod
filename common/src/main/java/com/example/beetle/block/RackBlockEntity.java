package com.example.beetle.block;

import com.example.beetle.core.Observe;
import com.example.beetle.net.Notify;
import com.example.beetle.core.BeetleData;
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
            boolean big = wide(held);
            slot = findSpace(slot, big);
            if (slot < 0) {
                say(player, big ? "Hũ đại cần 2 ô trống liền nhau trên cùng một tầng." : "Kệ đã đầy.");
                return;
            }
            ItemStack one = held.copy();
            one.setCount(1);
            Vessel v = VesselItem.read(one);
            if (v.hasSubstrate() || !v.beetles.isEmpty()) {
                v.lastTime = level.getGameTime();
                VesselItem.write(one, v);
            }
            items.set(slot, one);
            consume(held, player);
        } else {
            slot = owner(slot);
            if (held.isEmpty()) {
                if (hand != InteractionHand.MAIN_HAND || slot < 0) return;
                give(player, items.get(slot));
                items.set(slot, ItemStack.EMPTY);
            } else if (slot < 0) {
                say(player, "Bấm vào ô có hũ.");
                return;
            } else if (held.is(BeetleContent.MAGNIFIER.get())) {
                inspect(player, held, items.get(slot));
                return;
            } else {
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
        }
        sync(0);
    }

    private void inspect(Player player, ItemStack lens, ItemStack jar) {
        Vessel v = VesselItem.read(jar);
        List<String> lines = new ArrayList<>();
        lines.add("#" + v.volumeMl + " ml | " + v.substrate.label);
        if (v.hasSubstrate()) {
            lines.add("%" + (int) (v.food * 100) + "|Thức ăn");
            lines.add("%" + (int) v.humidity + "|Độ ẩm");
            if (v.mites) lines.add("!Có mạt!");
        }
        for (BeetleData b : v.beetles) lines.addAll(Observe.lines(b));
        Notify.panel(player, "Kính lúp: hũ trên kệ", lens, lines);
    }

    /** Hũ đại (5000 ml) rộng bằng hai ô. */
    public static boolean wide(ItemStack stack) {
        return stack.getItem() instanceof VesselItem vessel && vessel.volumeMl() >= 5000;
    }

    /** Ô thực sự đang giữ hũ phủ lên vị trí này, -1 nếu vị trí trống. */
    private int owner(int slot) {
        if (!items.get(slot).isEmpty()) return slot;
        return slot % 3 > 0 && wide(items.get(slot - 1)) ? slot - 1 : -1;
    }

    private boolean fits(int slot, boolean big) {
        if (slot < 0 || slot >= SLOTS || owner(slot) >= 0) return false;
        return !big || slot % 3 < 2 && owner(slot + 1) < 0;
    }

    private int findSpace(int preferred, boolean big) {
        if (fits(preferred, big)) return preferred;
        if (big && preferred % 3 > 0 && fits(preferred - 1, true)) return preferred - 1;
        for (int i = 0; i < SLOTS; i++) if (fits(i, big)) return i;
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
