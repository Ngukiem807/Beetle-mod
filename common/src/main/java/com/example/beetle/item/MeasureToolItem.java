package com.example.beetle.item;

import com.example.beetle.client.ClientScreens;
import com.example.beetle.core.BeetleData;
import com.example.beetle.data.RecordStore;
import com.example.beetle.entity.BeetleEntity;
import com.example.beetle.entity.LarvaEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Cân, thước kẹp, máy phân tích gen: cầm dụng cụ một tay, bọ tay kia, chuột phải. */
public class MeasureToolItem extends Item {
    public enum Kind { SCALE, CALIPER, GENES }

    private final Kind kind;

    public MeasureToolItem(Properties props, Kind kind) {
        super(props);
        this.kind = kind;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        BeetleData data = BeetleItem.read(player.getItemInHand(
                hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND));
        if (level.isClientSide) {
            if (data != null) ClientScreens.openMeasure(data, kind);
            else player.displayClientMessage(Component.literal("Cầm bọ hoặc ấu trùng ở tay còn lại."), true);
        } else if (kind != Kind.GENES) {
            RecordStore.submit(player, data); // cân, thước tự lưu kỷ lục
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target,
                                                  InteractionHand hand) {
        if (target instanceof LarvaEntity larva) {
            if (player.level().isClientSide) {
                if (larva.larva() != null) ClientScreens.openMeasure(larva.larva(), kind);
            } else if (kind != Kind.GENES) {
                RecordStore.submit(player, larva.larva());
            }
            return InteractionResult.sidedSuccess(player.level().isClientSide);
        }
        if (!(target instanceof BeetleEntity beetle)) return InteractionResult.PASS;
        if (player.level().isClientSide) {
            if (beetle.beetle() != null) ClientScreens.openMeasure(beetle.beetle(), kind);
        } else if (kind != Kind.GENES) {
            RecordStore.submit(player, beetle.beetle());
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }
}
