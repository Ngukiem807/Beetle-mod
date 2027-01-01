package com.example.beetle.item;

import com.example.beetle.block.FloralFoamBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.List;

/** Mút xốp cắm hoa: đặt được như khối, đặt vào khay kén, làm nguồn ẩm trong tủ mát. */
public class FloralFoamItem extends BlockItem {
    public FloralFoamItem(Block block, Properties props) { super(block, props); }

    public static double water(ItemStack stack) {
        return stack.getTag() != null && stack.getTag().contains("Water") ? stack.getTag().getDouble("Water") : 100;
    }

    public static void setWater(ItemStack stack, double value) {
        stack.getOrCreateTag().putDouble("Water", Math.max(0, Math.min(100, value)));
    }

    @Override
    protected BlockState getPlacementState(BlockPlaceContext context) {
        BlockState state = super.getPlacementState(context);
        return state == null ? null : state.setValue(FloralFoamBlock.WET, water(context.getItemInHand()) > 50);
    }

    /** Chấm vào nước để ngâm lại. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        if (hit.getType() != HitResult.Type.BLOCK || !level.getFluidState(hit.getBlockPos()).is(FluidTags.WATER)) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide && stack.getTag() != null) stack.getTag().remove("Water");
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Ngậm nước " + (int) water(stack) + "%").withStyle(ChatFormatting.GRAY));
    }
}
