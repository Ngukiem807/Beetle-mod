package com.example.beetle.item;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** Phân ấu trùng: phân bón tốt, dùng như bột xương. */
public class FrassItem extends Item {
    public FrassItem(Properties props) { super(props); }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (!BoneMealItem.growCrop(context.getItemInHand(), level, context.getClickedPos())) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) level.levelEvent(1505, context.getClickedPos(), 0);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
