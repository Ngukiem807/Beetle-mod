package com.example.beetle.item;

import com.example.beetle.BeetleContent;
import com.example.beetle.block.BeetleContainerBlockEntity;
import com.example.beetle.block.RearingBoxBlockEntity;
import com.example.beetle.block.Climate;
import com.example.beetle.block.VesselHolder;
import com.example.beetle.client.ClientScreens;
import com.example.beetle.core.BioTime;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import com.example.beetle.core.BeetleData;
import com.example.beetle.core.Vessel;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.List;
import java.util.Locale;
import java.util.Random;

/** Hũ nuôi, chai Kinshi, khay kén dạng item: giữ toàn bộ dữ liệu trong BlockEntityTag. */
public class VesselItem extends BlockItem {
    public static final String TAG = "BlockEntityTag";

    public VesselItem(Block block, Properties props) { super(block, props); }

    public Vessel.Kind kind() { return ((VesselHolder) getBlock()).kind(); }
    public int volumeMl() { return ((VesselHolder) getBlock()).volumeMl(); }

    public static Vessel read(ItemStack stack) {
        VesselItem item = (VesselItem) stack.getItem();
        Vessel vessel = new Vessel(item.kind(), item.volumeMl());
        CompoundTag tag = stack.getTagElement(TAG);
        if (tag != null) {
            vessel.load(tag);
            BeetleContainerBlockEntity.loadBeetles(tag, vessel.beetles);
        }
        return vessel;
    }

    public static void write(ItemStack stack, Vessel vessel) {
        CompoundTag tag = stack.getOrCreateTagElement(TAG);
        vessel.save(tag);
        BeetleContainerBlockEntity.saveBeetles(tag, vessel.beetles);
    }

    public static Vessel.Substrate substrateOf(ItemStack soil) {
        return soil.is(BeetleContent.CONIFER_SOIL.get()) ? Vessel.Substrate.CONIFER
                : soil.is(BeetleContent.FLAKE_SOIL.get()) ? Vessel.Substrate.FLAKE
                : soil.is(BeetleContent.SUPER_FLAKE_SOIL.get()) ? Vessel.Substrate.SUPER_FLAKE
                : soil.is(BeetleContent.FRESH_FLAKE_SOIL.get()) ? Vessel.Substrate.FRESH : null;
    }

    // ---------- Nuôi ở dạng item ----------

    /** Cập nhật sinh học từ lần trước tới giờ. @return true nếu item đổi dữ liệu */
    public static boolean advance(ItemStack stack, long now, double temp, double rh, double exposure, Random rng) {
        if (!(stack.getItem() instanceof VesselItem)) return false;
        Vessel v = read(stack);
        if (v.beetles.isEmpty() && !v.hasSubstrate()) return false;
        if (v.lastTime < 0) {
            v.lastTime = now;
            write(stack, v);
            return true;
        }
        double days = Math.min(104, (now - v.lastTime) / BioTime.TICKS_PER_BIO_DAY); // bù tối đa 2 ngày Minecraft
        if (days < 0.2) return false;
        v.exposure = exposure;
        for (double left = days; left > 1e-9; left -= 1) v.tick(temp, rh, Math.min(1, left), rng);
        v.lastTime = now;
        write(stack, v);
        return true;
    }

    /** Đồng hồ thử nghiệm cho hũ trên kệ, trong tủ. */
    public static void skip(ItemStack stack, long now, double days, double temp, double rh, boolean care, Random rng) {
        if (!(stack.getItem() instanceof VesselItem)) return;
        Vessel v = read(stack);
        for (double left = days; left > 1e-9; left -= 1) {
            if (care) {
                if (v.humidity < 58 && v.kind != Vessel.Kind.CELL) v.humidity = 66;
                if (v.kind == Vessel.Kind.CELL && v.carve >= Vessel.CARVED && v.humidity < 58) v.humidity = 75;
                if (v.hasSubstrate() && !v.kinshi() && v.food < 0.2) v.refillSeeded(v.substrate);
            }
            v.tick(temp, rh, Math.min(1, left), rng);
        }
        v.lastTime = now;
        write(stack, v);
    }

    /** Máy trộn: thay mùn khi thức ăn dưới 30%. */
    public static boolean restock(ItemStack jar, ItemStack soil, Vessel.Substrate substrate) {
        if (!(jar.getItem() instanceof VesselItem) || substrate == null) return false;
        Vessel v = read(jar);
        int need = RearingBoxBlockEntity.soilsFor(v.volumeMl);
        if (v.kind != Vessel.Kind.JAR || !v.hasSubstrate() || v.kinshi() || v.food >= 0.3 || soil.getCount() < need) {
            return false;
        }
        v.refillSeeded(substrate);
        soil.shrink(need);
        write(jar, v);
        return true;
    }

    public static double humidify(ItemStack jar, double target) {
        if (!(jar.getItem() instanceof VesselItem)) return 0;
        Vessel v = read(jar);
        if (!v.hasSubstrate() && v.kind != Vessel.Kind.CELL || v.humidity >= target - 1) return 0;
        double before = v.humidity;
        v.humidity = Math.min(target, before + 4);
        write(jar, v);
        return v.humidity - before;
    }

    /** Hũ cất trong túi (nắp kín, ít bay hơi) vẫn nuôi tiếp. */
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || level.getGameTime() % 100 != 0) return;
        BlockPos pos = entity.blockPosition();
        advance(stack, level.getGameTime(), Climate.airTemp(level, pos), Climate.airHumidity(level, pos), 0.35,
                new Random());
    }

    /** Trong túi đồ: cầm vật trên con trỏ rồi chuột phải lên hũ (ấu trùng, mùn, nước, xẻng...). */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack stack, ItemStack other, Slot slot, ClickAction action,
                                            Player player, SlotAccess access) {
        if (action != ClickAction.SECONDARY || other.isEmpty() || stack.getCount() != 1
                || !slot.allowModification(player)) return false;
        return applyInInventory(stack, other, player);
    }

    /** Hoặc cầm hũ trên con trỏ, chuột phải lên ô có trứng/ấu trùng. */
    @Override
    public boolean overrideStackedOnOther(ItemStack stack, Slot slot, ClickAction action, Player player) {
        if (action != ClickAction.SECONDARY || stack.getCount() != 1 || !slot.hasItem()) return false;
        ItemStack target = slot.getItem();
        return target.is(BeetleContent.BEETLE.get()) && applyInInventory(stack, target, player);
    }

    private static boolean applyInInventory(ItemStack jar, ItemStack used, Player player) {
        Vessel v = read(jar);
        String message = JarOps.apply(v, used, player, 22, new Random());
        if (message == null) return false;
        v.lastTime = player.level().getGameTime();
        write(jar, v);
        player.displayClientMessage(Component.literal(message), true);
        return true;
    }

    /** Cầm hũ rỗng ở tay chính, mùn ở tay phụ, chuột phải vào không khí để đổ sẵn mùn. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        ItemStack soil = player.getItemInHand(InteractionHand.OFF_HAND);
        Vessel.Substrate substrate = substrateOf(soil);
        if (hand != InteractionHand.MAIN_HAND || substrate == null || kind() != Vessel.Kind.JAR
                || read(stack).hasSubstrate()) {
            if (getPlayerPOVHitResult(level, player, ClipContext.Fluid.NONE).getType() != HitResult.Type.MISS) {
                return super.use(level, player, hand);
            }
            if (level.isClientSide) ClientScreens.openVessel(hand); // xem chỉ số hũ đang cầm
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        int need = RearingBoxBlockEntity.soilsFor(volumeMl());
        if (!player.getAbilities().instabuild && soil.getCount() < need) {
            if (level.isClientSide) player.displayClientMessage(Component.literal("Cần " + need + " phần mùn."), true);
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide) {
            ItemStack filled = stack.split(1); // chỉ đổ một hũ, không đổ cả chồng
            Vessel vessel = read(filled);
            vessel.fill(substrate, 22, new Random());
            write(filled, vessel);
            if (!player.getAbilities().instabuild) soil.shrink(need);
            if (!player.getInventory().add(filled)) player.drop(filled, false);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        Vessel v = read(stack);
        if (v.kind == Vessel.Kind.CELL) {
            line(tooltip, v.carve < 0 ? "Khay trống" : String.format(Locale.ROOT, "Khoét %d/%d | mút ẩm %.0f%%",
                    v.carve, Vessel.CARVED, v.humidity));
        } else {
            line(tooltip, v.volumeMl + " ml | " + v.substrate.label);
            if (v.hasSubstrate()) {
                line(tooltip, String.format(Locale.ROOT, "Thức ăn %.0f%% | ẩm %.0f%%%s%s", v.food * 100, v.humidity,
                        v.acclimated ? " | đã cấy vi sinh" : "", v.mites ? " | có MẠT" : ""));
            }
        }
        for (BeetleData b : v.beetles) {
            line(tooltip, String.format(Locale.ROOT, "%s: %s%s", b.species.vi, b.stageLabel(),
                    b.stage.isFeedingLarva() ? String.format(Locale.ROOT, " %.1f g", b.weight) : ""));
        }
    }

    private static void line(List<Component> tooltip, String text) {
        tooltip.add(Component.literal(text).withStyle(ChatFormatting.GRAY));
    }
}
