package com.example.beetle.item;

import com.example.beetle.block.BeetleBlockEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** Đồng hồ thử nghiệm (Creative): Shift + chuột phải tua 10 ngày Minecraft mà không chăm sóc. */
public class DebugClockItem extends Item {
    public DebugClockItem(Properties props) { super(props); }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        Level level = context.getLevel();
        if (player == null || !player.isShiftKeyDown() || !player.getAbilities().instabuild
                || !(level.getBlockEntity(context.getClickedPos()) instanceof BeetleBlockEntity be)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            be.skip(BeetleBlockEntity.SKIP_DAYS, false);
            player.sendSystemMessage(Component.literal("Đã tua 10 ngày Minecraft, không chăm sóc."));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
