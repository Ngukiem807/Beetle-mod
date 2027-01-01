package com.example.beetle.item;

import com.example.beetle.BeetleContent;
import com.example.beetle.data.RecordStore;
import com.example.beetle.entity.BeetleEntity;
import com.example.beetle.entity.LarvaEntity;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Vợt bắt côn trùng: chuột phải vào bọ, hoặc quơ vào khoảng không trước mặt. */
public class InsectNetItem extends Item {
    private static final double REACH = 3.5;

    public InsectNetItem(Properties props) { super(props); }

    /** Shift + chuột phải lên hộp: lấy bọ trưởng thành ra. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        return SoilScoopItem.takeOut(context, true);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target,
                                                  InteractionHand hand) {
        if (target instanceof LarvaEntity larva) {
            if (!player.level().isClientSide) {
                larva.collect(player);
                stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
            }
            return InteractionResult.sidedSuccess(player.level().isClientSide);
        }
        if (!(target instanceof BeetleEntity beetle)) return InteractionResult.PASS;
        if (!player.level().isClientSide) capture(stack, player, beetle, hand);
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.swing(hand);
        if (!level.isClientSide) {
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getLookAngle();
            AABB area = player.getBoundingBox().expandTowards(look.scale(REACH)).inflate(1.0);
            List<BeetleEntity> found = level.getEntitiesOfClass(BeetleEntity.class, area,
                    e -> e.isAlive() && e.position().subtract(eye).normalize().dot(look) > 0.85
                            && player.hasLineOfSight(e));
            if (!found.isEmpty()) capture(stack, player, found.get(0), hand);
            player.getCooldowns().addCooldown(this, 10);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private static void capture(ItemStack net, Player player, BeetleEntity beetle, InteractionHand hand) {
        if (!beetle.isAlive() || beetle.beetle() == null) return;
        beetle.disturbBeforeCatch();
        RecordStore.see(player, beetle.beetle().species);
        ItemStack caught = BeetleContent.beetleStack(beetle.beetle());
        if (!player.getInventory().add(caught)) player.drop(caught, false);
        player.level().playSound(null, beetle.getX(), beetle.getY(), beetle.getZ(),
                SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.6f, 1.2f);
        beetle.discard();
        net.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
    }
}
