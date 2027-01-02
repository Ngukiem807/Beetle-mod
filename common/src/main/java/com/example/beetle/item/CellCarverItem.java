package com.example.beetle.item;

import com.example.beetle.block.FloralFoamBlock;
import com.example.beetle.BeetleContent;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.ItemStack;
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
        // Cắt khối mút xốp đã đặt thành 6 cục mút nhỏ để làm buồng nhộng
        if (player != null && level.getBlockState(context.getClickedPos()).getBlock() instanceof FloralFoamBlock) {
            if (!level.isClientSide) {
                level.removeBlock(context.getClickedPos(), false);
                Block.popResource(level, context.getClickedPos(), new ItemStack(BeetleContent.FOAM_PIECE.get(), 6));
                context.getItemInHand().hurtAndBreak(1, player, p -> p.broadcastBreakEvent(context.getHand()));
                level.playSound(null, context.getClickedPos(), SoundEvents.AXE_STRIP, SoundSource.BLOCKS, 0.8f, 1.6f);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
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
