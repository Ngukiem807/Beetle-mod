package com.example.beetle.item;

import com.example.beetle.client.ClientScreens;
import com.example.beetle.data.RecordStore;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Sổ tay bách khoa. Server chép kỷ lục vào item, màn hình đọc từ item đang cầm. */
public class EncyclopediaItem extends Item {
    public EncyclopediaItem(Properties props) { super(props); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) ClientScreens.openEncyclopedia(hand);
        else stack.getOrCreateTag().put("Records", RecordStore.snapshot(player));
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
