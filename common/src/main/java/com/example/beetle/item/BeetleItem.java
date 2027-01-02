package com.example.beetle.item;

import com.example.beetle.net.Notify;
import com.example.beetle.core.Mutation;
import com.example.beetle.BeetleContent;
import com.example.beetle.block.BeetleBlock;
import com.example.beetle.block.CorpseBlockEntity;
import com.example.beetle.core.BioTime;
import com.example.beetle.core.BeetleData;
import com.example.beetle.core.BiologySimulator;
import com.example.beetle.core.Stage;
import com.example.beetle.core.Genome;
import com.example.beetle.core.SizeModel;
import com.example.beetle.entity.BeetleEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Items;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Locale;
import java.util.Random;

public class BeetleItem extends Item {
    private static final int CARRY_INTERVAL = 600;

    /** Chuột phải vào không khí: cho bọ trưởng thành bò lên người. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        ItemStack other = player.getItemInHand(
                hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        BeetleData data = read(stack);
        if (other.getItem() instanceof MeasureToolItem || data == null || !data.isAlive() || data.stage != Stage.ADULT
                || getPlayerPOVHitResult(level, player, ClipContext.Fluid.NONE).getType() != HitResult.Type.MISS) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide) {
            BeetleEntity beetle = BeetleContent.BEETLE_ENTITY.get().create(level);
            if (beetle == null) return InteractionResultHolder.pass(stack);
            beetle.moveTo(player.getX(), player.getY() + 0.5, player.getZ(), player.getYRot() + 180, 0);
            beetle.setBeetle(data);
            beetle.setReleased(true);
            if (!beetle.climbOnto(player)) return InteractionResultHolder.pass(stack);
            level.addFreshEntity(beetle);
            if (!player.getAbilities().instabuild) stack.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** Đặt xác xuống thành khối nhỏ. */
    private static InteractionResult placeCorpse(UseOnContext context, BeetleData data) {
        Level level = context.getLevel();
        BlockPos at = context.getClickedPos().relative(context.getClickedFace());
        if (!level.getBlockState(at).isAir() && !level.getFluidState(at).is(FluidTags.WATER)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            boolean water = level.getFluidState(at).is(FluidTags.WATER);
            level.setBlock(at, BeetleContent.CORPSE.get().defaultBlockState()
                    .setValue(BeetleBlock.WATERLOGGED, water), 3);
            if (level.getBlockEntity(at) instanceof CorpseBlockEntity corpse) corpse.setSpecimen(data);
            Player player = context.getPlayer();
            if (player == null || !player.getAbilities().instabuild) context.getItemInHand().shrink(1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Trong túi đồ: cầm cồn trên con trỏ, chuột phải lên xác để ngâm. */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack stack, ItemStack other, Slot slot, ClickAction action,
                                            Player player, SlotAccess access) {
        BeetleData data = read(stack);
        if (action != ClickAction.SECONDARY || data == null || data.isAlive()) return false;
        if (other.is(BeetleContent.ETHANOL.get())) {
            if (player.level().isClientSide) Notify.toast(player, "Xác bọ phải ngâm trong Hộp ngâm cồn (3 ngày).");
            return true;
        }
        if (!other.is(BeetleContent.KNIFE.get()) || data.stage == Stage.EGG) return false;
        if (!player.level().isClientSide) {
            for (ItemStack part : Dissection.parts(data, new java.util.Random())) {
                if (!player.getInventory().add(part)) player.drop(part, false);
            }
            other.hurtAndBreak(1, player, p -> { });
            stack.shrink(1);
        }
        return true;
    }

    /** Shift + chuột phải lên khối: thả bọ đã vũ hoá ra ngoài. Xác thì đặt được luôn. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        BeetleData corpse = read(context.getItemInHand());
        if (corpse != null && !corpse.isAlive() && corpse.stage != Stage.EGG) return placeCorpse(context, corpse);
        if (player == null || !player.isShiftKeyDown()) return InteractionResult.PASS;
        Level level = context.getLevel();
        BlockPos clicked = context.getClickedPos();
        if (level.getBlockState(clicked).getBlock() instanceof BeetleBlock) return InteractionResult.PASS;
        BeetleData data = read(context.getItemInHand());
        if (data == null || !data.isAlive() || !data.stage.isImago()) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;

        BeetleEntity beetle = BeetleContent.BEETLE_ENTITY.get().create(level);
        if (beetle == null) return InteractionResult.FAIL;
        BlockPos at = clicked.relative(context.getClickedFace());
        beetle.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, player.getYRot() + 180, 0);
        BiologySimulator.disturbTeneral(data, new Random());
        BiologySimulator.disturbDormant(data, new Random());
        beetle.setBeetle(data);
        beetle.setReleased(true);
        level.addFreshEntity(beetle);
        if (!player.getAbilities().instabuild) context.getItemInHand().shrink(1);
        return InteractionResult.CONSUME;
    }

    public BeetleItem(Properties props) { super(props); }

    /** null nếu item không phải bọ có dữ liệu. */
    public static BeetleData read(ItemStack stack) {
        CompoundTag tag = stack.getTagElement(BeetleContent.NBT_KEY);
        return tag == null ? null : BeetleData.load(tag);
    }

    @Override
    public Component getName(ItemStack stack) {
        BeetleData b = read(stack);
        if (b == null) return super.getName(stack);
        String sex = b.stage.ordinal() >= Stage.PUPA.ordinal() ? (b.sex == BeetleData.Sex.MALE ? " ♂" : " ♀") : "";
        String name = b.mutation == Mutation.NONE ? b.species.vi + " (" + b.species.latin + ")"
                : "★ " + b.mutation.displayName(b.species);
        return Component.literal(name + " " + b.stage.label + sex + (b.isAlive() ? "" : " (chết)"));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        BeetleData b = read(stack);
        return b != null && b.mutation != Mutation.NONE;
    }

    /** Chỉ hiện những gì nhìn thấy được, cộng kết quả đã đo bằng dụng cụ. */
    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        BeetleData b = read(stack);
        if (b == null) return;
        if (b.mutation != Mutation.NONE) line(tooltip, "Đột biến " + b.mutation.vi + ": " + b.mutation.effect);
        if (b.deformed && b.stage.isImago()) line(tooltip, "Dị tật: " + b.deformity.label);
        if (!b.isAlive()) line(tooltip, b.preserved ? "Đã ngâm cồn: làm được tiêu bản" : b.deathCause);
        CompoundTag tag = stack.getTag();
        boolean measured = false;
        if (tag != null && tag.contains("SeenWeight")) {
            line(tooltip, String.format(Locale.ROOT, "Cân được: %.1f g", tag.getDouble("SeenWeight")));
            measured = true;
        }
        if (tag != null && tag.contains("SeenLength")) {
            line(tooltip, "Đo được: " + tag.getString("SeenLength"));
            measured = true;
        }
        if (tag != null && tag.contains("SeenGenes")) {
            line(tooltip, tag.getString("SeenGenes"));
            measured = true;
        }
        if (!measured && b.isAlive()) line(tooltip, "Chưa đo: dùng cân, thước, máy gen hoặc kính lúp");
        if (b.stage.isImago() && b.isAlive()) line(tooltip, "Shift + chuột phải lên khối để thả");
    }

    private static void line(List<Component> tooltip, String text) {
        tooltip.add(Component.literal(text).withStyle(ChatFormatting.GRAY));
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide) return;
        if (level.getGameTime() % 40 == 0 && entity instanceof Player holder
                && (selected || holder.getOffhandItem() == stack)) {
            BeetleData held = read(stack);
            if (held != null && held.isAlive() && held.stage.isImago()) MutationEffects.apply(holder, held.mutation);
        }
        if (level.getGameTime() % CARRY_INTERVAL != 0) return;
        if (!(entity instanceof Player player) || player.getAbilities().instabuild) return;
        BeetleData b = read(stack);
        if (b == null || !b.isAlive()) return;
        BiologySimulator.onCarried(b, CARRY_INTERVAL / BioTime.TICKS_PER_BIO_DAY);
        stack.addTagElement(BeetleContent.NBT_KEY, b.save());
    }
}
