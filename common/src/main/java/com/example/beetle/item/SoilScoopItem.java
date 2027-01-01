package com.example.beetle.item;

import com.example.beetle.block.BeetleBlockEntity;
import com.example.beetle.block.DugSoilBlock;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.List;

/** Xẻng: xúc mùn cũ còn tốt, trộn vào hũ mới, khoét lỗ nấm; Shift để lấy ấu trùng/nhộng ra. */
public class SoilScoopItem extends Item {
    public SoilScoopItem(Properties props) { super(props); }

    public static boolean seeded(ItemStack stack) {
        return stack.getTag() != null && stack.getTag().getBoolean("Seeded");
    }

    public static void setSeeded(ItemStack stack, boolean value) {
        stack.getOrCreateTag().putBoolean("Seeded", value);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (DugSoilBlock.diggable(level.getBlockState(context.getClickedPos()))) {
            if (!level.isClientSide) {
                DugSoilBlock.dig(level, context.getClickedPos());
                level.playSound(null, context.getClickedPos(), SoundEvents.GRAVEL_BREAK, SoundSource.BLOCKS, 0.8f, 1f);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return takeOut(context, false);
    }

    /** Dùng chung với vợt: Shift + chuột phải lấy sinh vật ra khỏi hộp. */
    static InteractionResult takeOut(UseOnContext context, boolean withNet) {
        Player player = context.getPlayer();
        Level level = context.getLevel();
        if (player == null || !player.isShiftKeyDown()
                || !(level.getBlockEntity(context.getClickedPos()) instanceof BeetleBlockEntity be)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) be.takeOut(player, withNet);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal(seeded(stack) ? "Đang chứa mùn cũ còn tốt" : "Trống")
                .withStyle(ChatFormatting.GRAY));
    }
}
