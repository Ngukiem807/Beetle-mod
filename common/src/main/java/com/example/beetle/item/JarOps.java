package com.example.beetle.item;

import com.example.beetle.BeetleContent;
import com.example.beetle.block.RearingBoxBlockEntity;
import com.example.beetle.core.BeetleData;
import com.example.beetle.core.Vessel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;

import java.util.Locale;
import java.util.Random;

/** Mọi thao tác lên một hũ: dùng chung cho hũ đặt, hũ trên kệ và hũ dạng item trong túi. */
public final class JarOps {
    private JarOps() {}

    /** @return thông báo nếu vật phẩm dùng được cho hũ, null nếu không liên quan */
    public static String apply(Vessel v, ItemStack stack, Player player, double temp, Random rng) {
        Vessel.Substrate soil = VesselItem.substrateOf(stack);
        if (soil != null) {
            if (v.kind == Vessel.Kind.CELL) return "Khay kén không dùng mùn.";
            if (v.kinshi()) return "Chai nấm không đổ thêm mùn.";
            int need = RearingBoxBlockEntity.soilsFor(v.volumeMl);
            if (!player.getAbilities().instabuild && stack.getCount() < need) return "Hũ này cần " + need + " phần mùn.";
            boolean shocked = v.fill(soil, temp, rng);
            if (!player.getAbilities().instabuild) stack.shrink(need);
            return shocked ? "Đã thay mùn, ấu trùng bị sốc vi sinh." : "Đã nén mùn vào hũ.";
        }
        if (stack.is(BeetleContent.KINSHI_BOTTLE.get()) && v.kind == Vessel.Kind.JAR) {
            v.fill(Vessel.Substrate.KINSHI, temp, rng);
            v.holeCarved = true;
            consume(stack, player);
            return "Đã cấy nấm Kinshi.";
        }
        if (stack.is(BeetleContent.SOIL_SCOOP.get())) return scoop(v, stack);
        if (stack.is(BeetleContent.MITE_TREATMENT.get())) {
            if (!v.mites) return "Hũ không có mạt.";
            v.mites = false;
            consume(stack, player);
            return "Đã khử mạt.";
        }
        if (stack.is(BeetleContent.PEAT_MOSS.get()) || stack.is(BeetleContent.SOAKED_WOOD.get())) {
            v.locked = true;
            consume(stack, player);
            return "Đã lót vật liệu giữ ẩm.";
        }
        if (stack.is(BeetleContent.BEETLE.get())) {
            BeetleData b = BeetleItem.read(stack);
            if (b == null) return null;
            String reason = v.reject(b);
            if (reason != null) return reason;
            b.reared = true;
            boolean shocked = v.insert(b, rng);
            consume(stack, player);
            return shocked ? "Sốc vi sinh! Lần sau hãy trộn mùn cũ còn tốt." : "Đã thả " + b.species.vi + " vào hũ.";
        }
        double water;
        ItemStack back = ItemStack.EMPTY;
        if (stack.is(BeetleContent.WATER_SPRAYER.get())) water = 5;
        else if (stack.is(Items.POTION) && PotionUtils.getPotion(stack) == Potions.WATER) {
            water = 20;
            back = new ItemStack(Items.GLASS_BOTTLE);
        } else if (stack.is(Items.WATER_BUCKET)) {
            water = 40;
            back = new ItemStack(Items.BUCKET);
        } else if (stack.is(Items.PAPER)) water = -10;
        else if (stack.is(BeetleContent.SAWDUST.get())) water = -15;
        else return null;
        v.addWater(water);
        if (!stack.is(BeetleContent.WATER_SPRAYER.get()) && !player.getAbilities().instabuild) {
            stack.shrink(1);
            if (!back.isEmpty() && !player.getInventory().add(back)) player.drop(back, false);
        }
        return String.format(Locale.ROOT, "Độ ẩm: %.0f%%", v.humidity);
    }

    private static String scoop(Vessel v, ItemStack scoop) {
        if (v.kinshi() && !v.holeCarved) {
            v.holeCarved = true;
            return "Đã khoét lỗ trên mặt nấm.";
        }
        if (SoilScoopItem.seeded(scoop) && v.acclimate()) {
            SoilScoopItem.setSeeded(scoop, false);
            return "Đã trộn mùn cũ (20-30%) vào mùn mới.";
        }
        if (!SoilScoopItem.seeded(scoop) && v.canSeed()) {
            SoilScoopItem.setSeeded(scoop, true);
            v.food = Math.max(0, v.food - 0.05);
            return "Đã xúc mùn cũ còn tốt. Dùng lên hũ mới để trộn.";
        }
        return "Mùn đã hỏng hoặc hũ đã được cấy vi sinh.";
    }

    private static void consume(ItemStack stack, Player player) {
        if (!player.getAbilities().instabuild) stack.shrink(1);
    }

    /** Thả trứng/ấu trùng thẳng vào một hũ rỗng đã đổ mùn trong túi đồ. */
    public static boolean intoInventoryJar(Player player, BeetleData b, Random rng) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!(stack.getItem() instanceof VesselItem)) continue;
            Vessel v = VesselItem.read(stack);
            if (!v.beetles.isEmpty() || !v.hasSubstrate() || v.reject(b) != null) continue;
            ItemStack jar = stack.getCount() > 1 ? stack.split(1) : stack;
            b.reared = true;
            v.insert(b, rng);
            v.lastTime = player.level().getGameTime();
            VesselItem.write(jar, v);
            if (jar != stack && !player.getInventory().add(jar)) player.drop(jar, false);
            return true;
        }
        return false;
    }
}
