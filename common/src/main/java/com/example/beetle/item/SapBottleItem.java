package com.example.beetle.item;

import com.example.beetle.block.TreeSapBlock;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** Chai nhựa cây: phết lên thân gỗ bất kỳ để tạo điểm dụ bọ; cũng là nguyên liệu làm thạch và mồi. */
public class SapBottleItem extends Item {
    public SapBottleItem(Properties props) { super(props); }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null || !TreeSapBlock.bleed(level, context.getClickedPos(), context.getClickedFace())) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide && !player.getAbilities().instabuild) {
            context.getItemInHand().shrink(1);
            ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
            if (!player.getInventory().add(bottle)) player.drop(bottle, false);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
