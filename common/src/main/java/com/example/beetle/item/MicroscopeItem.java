package com.example.beetle.item;

import com.example.beetle.net.Notify;
import com.example.beetle.core.Mutation;
import java.util.List;
import java.util.ArrayList;
import com.example.beetle.core.BeetleData;
import com.example.beetle.core.Genome;
import com.example.beetle.core.Stage;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * Kính hiển vi: cầm kính một tay, mẫu tay kia, giữ chuột phải 3 giây (tốn 1 tấm kính làm tiêu bản).
 * Đây là cách duy nhất biết trứng có thụ tinh không, và cá thể có mang gene chết hay không.
 */
public class MicroscopeItem extends Item {
    public MicroscopeItem(Properties props) { super(props); }

    @Override public int getUseDuration(ItemStack stack) { return 60; }
    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.BOW; }

    private static BeetleData sample(Player player, InteractionHand scope) {
        return BeetleItem.read(player.getItemInHand(
                scope == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND));
    }

    private static int slideSlot(Player player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(Items.GLASS_PANE)) return i;
        }
        return -1;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean ready = sample(player, hand) != null
                && (player.getAbilities().instabuild || slideSlot(player) >= 0);
        if (!ready) {
            if (level.isClientSide) {
                Notify.toast(player, "Cần mẫu ở tay kia và một tấm kính trong túi.");
            }
            return InteractionResultHolder.pass(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity living) {
        if (level.isClientSide || !(living instanceof Player player)) return stack;
        BeetleData b = sample(player, player.getUsedItemHand());
        if (b == null) return stack;
        if (!player.getAbilities().instabuild) {
            int slot = slideSlot(player);
            if (slot < 0) return stack;
            player.getInventory().getItem(slot).shrink(1);
        }
        report(player, b);
        return stack;
    }

    private static void report(Player player, BeetleData b) {
        List<String> out = new ArrayList<>();
        out.add("#" + b.species.vi + ", " + b.stage.label);
        if (b.stage == Stage.EGG) {
            out.add(b.fertile ? "+Phôi đang phân chia." : "!Không có phôi: trứng KHÔNG thụ tinh.");
        }
        Genome g = b.genome;
        out.add(g.lethalHomozygous() ? "!Mang HAI alen gene chết: sẽ chết non."
                : g.lethalCarrier() ? "!Mang một alen gene chết (khoẻ, nhưng truyền cho con)."
                : "+Không thấy gene chết.");
        if (b.weak) out.add("!Phát hiện bất thường phát triển.");
        for (String hidden : g.carried()) out.add("Gene lặn: " + hidden);
        if (b.mutation != Mutation.NONE) out.add("+Gene đột biến: " + b.mutation.displayName(b.species));
        out.add(String.format(java.util.Locale.ROOT, "Cận huyết: %d bậc phạt", b.inbreedingPenaltySteps()));
        Notify.panel(player, "Kính hiển vi", out);
    }


}
