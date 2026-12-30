package com.example.beetle.item;

import com.example.beetle.BeetleContent;
import com.example.beetle.block.BeetleContainerBlockEntity;
import com.example.beetle.block.RearingBoxBlockEntity;
import com.example.beetle.block.VesselHolder;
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
        return soil.is(BeetleContent.FLAKE_SOIL.get()) ? Vessel.Substrate.FLAKE
                : soil.is(BeetleContent.SUPER_FLAKE_SOIL.get()) ? Vessel.Substrate.SUPER_FLAKE
                : soil.is(BeetleContent.FRESH_FLAKE_SOIL.get()) ? Vessel.Substrate.FRESH : null;
    }

    /** Cầm hũ rỗng ở tay chính, mùn ở tay phụ, chuột phải vào không khí để đổ sẵn mùn. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        ItemStack soil = player.getItemInHand(InteractionHand.OFF_HAND);
        Vessel.Substrate substrate = substrateOf(soil);
        if (hand != InteractionHand.MAIN_HAND || substrate == null || kind() != Vessel.Kind.JAR
                || read(stack).hasSubstrate()) {
            return super.use(level, player, hand);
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
