package com.example.beetle.item;

import com.example.beetle.core.BeetleData;
import com.example.beetle.core.Observe;
import com.example.beetle.entity.BeetleEntity;
import com.example.beetle.entity.LarvaEntity;
import com.example.beetle.net.Notify;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Kính lúp quan sát: xem tình trạng bọ, ấu trùng (ngoài tự nhiên, trong hộp, hoặc cầm ở tay kia). */
public class MagnifierItem extends Item {
    public MagnifierItem(Properties props) { super(props); }

    public static void report(Player player, ItemStack lens, BeetleData b) {
        if (b != null) Notify.panel(player, "Kính lúp quan sát", lens, Observe.lines(b));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        ItemStack other = player.getItemInHand(
                hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        BeetleData data = BeetleItem.read(other);
        if (!level.isClientSide) {
            if (data != null) report(player, stack, data);
            else Notify.toast(player, "Soi vào bọ, ấu trùng, hộp nuôi, hoặc cầm mẫu ở tay kia.");
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target,
                                                  InteractionHand hand) {
        BeetleData data;
        if (target instanceof BeetleEntity beetle) data = beetle.beetle();
        else if (target instanceof LarvaEntity larva) data = larva.larva();
        else return InteractionResult.PASS;
        if (!player.level().isClientSide) report(player, stack, data);
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }
}
