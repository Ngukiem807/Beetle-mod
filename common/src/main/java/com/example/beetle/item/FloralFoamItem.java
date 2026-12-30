package com.example.beetle.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.List;

/** Mút xốp cắm hoa: đặt vào khay kén, hoặc làm nguồn ẩm trong tủ mát. Chấm vào nước để ngâm lại. */
public class FloralFoamItem extends Item {
    public FloralFoamItem(Properties props) { super(props); }

    public static double water(ItemStack stack) {
        return stack.getTag() != null && stack.getTag().contains("Water") ? stack.getTag().getDouble("Water") : 100;
    }

    public static void setWater(ItemStack stack, double value) {
        stack.getOrCreateTag().putDouble("Water", Math.max(0, Math.min(100, value)));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        if (hit.getType() != HitResult.Type.BLOCK || !level.getFluidState(hit.getBlockPos()).is(FluidTags.WATER)) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide && water(stack) < 100) {
            if (stack.getTag() != null) stack.getTag().remove("Water"); // không còn khoá = đầy nước, xếp chồng được
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Ngậm nước " + (int) water(stack) + "%").withStyle(ChatFormatting.GRAY));
    }
}
