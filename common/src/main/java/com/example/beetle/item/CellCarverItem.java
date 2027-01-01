package com.example.beetle.item;

import com.example.beetle.block.TreeSapBlock;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** Dao khoét: khoét khay kén, hoặc rạch vỏ thân cây cho rỉ nhựa. */
public class CellCarverItem extends Item {
    public CellCarverItem(Properties props) { super(props); }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null || !TreeSapBlock.bleed(level, context.getClickedPos(), context.getClickedFace())) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            context.getItemInHand().hurtAndBreak(4, player, p -> p.broadcastBreakEvent(context.getHand()));
            level.playSound(null, context.getClickedPos(), SoundEvents.AXE_STRIP, SoundSource.BLOCKS, 1f, 1.2f);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
