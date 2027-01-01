package com.example.beetle.item;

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
        if (action != ClickAction.SECONDARY || !other.is(BeetleContent.ETHANOL.get()) || data == null
                || data.isAlive() || data.preserved) return false;
        data.preserved = true;
        stack.addTagElement(BeetleContent.NBT_KEY, data.save());
        if (!player.getAbilities().instabuild) {
            other.shrink(1);
            ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
            if (!player.getInventory().add(bottle)) player.drop(bottle, false);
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
        return Component.literal(b.species.vi + " (" + b.species.latin + ") " + b.stage.label + sex
                + (b.isAlive() ? "" : " (chết)"));
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        BeetleData b = read(stack);
        if (b == null) return;
        line(tooltip, b.generationLabel() + " | " + b.bloodline.label);
        line(tooltip, b.stageLabel());
        if (b.deformed) line(tooltip, "Dị tật: " + b.deformity.label);
        if (b.preserved) line(tooltip, "Đã ngâm cồn");
        if (b.wins > 0) line(tooltip, "Thắng sumo: " + b.wins);
        if (b.shockDays > 0) line(tooltip, "Đang sốc vi sinh");
        if (b.stage.isFeedingLarva() || b.stage == Stage.PREPUPA) {
            line(tooltip, String.format(Locale.ROOT, "Nặng %.1f g | hũ L3 tối thiểu %d ml",
                    b.weight, b.species.minJarMl));
        }
        if (b.stage.isImago()) line(tooltip, "Shift + chuột phải lên khối để thả");
        if (b.sizeMm > 0) line(tooltip, String.format(Locale.ROOT, "Dài %.1f mm | hạng %s", b.sizeMm, SizeModel.rank(b)));
        double horn = SizeModel.weaponMm(b);
        if (b.stage.isImago() && horn > 0) line(tooltip, String.format(Locale.ROOT, "Sừng/kìm ≈ %.1f mm%s",
                horn, SizeModel.longWeapon(b) ? " (dòng dài)" : ""));
        if (b.stage.isImago()) {
            Genome g = b.genome;
            line(tooltip, "Mắt " + g.eye().label + " | màu " + g.color().label
                    + (b.sex == BeetleData.Sex.MALE && b.species.hasWeapon() ? " | sừng " + g.hornShape().label : ""));
        }
        line(tooltip, String.format(Locale.ROOT, "Sức khoẻ %.0f", b.health));
        if (!b.isAlive()) line(tooltip, b.deathCause);
        if (b.sire != null) line(tooltip, "Đã giao phối, còn " + b.eggsLeft + " trứng");
        if (b.cellBroken && !b.artificialCell) line(tooltip, "Kén đã sập!");
    }

    private static void line(List<Component> tooltip, String text) {
        tooltip.add(Component.literal(text).withStyle(ChatFormatting.GRAY));
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || level.getGameTime() % CARRY_INTERVAL != 0) return;
        if (!(entity instanceof Player player) || player.getAbilities().instabuild) return;
        BeetleData b = read(stack);
        if (b == null || !b.isAlive()) return;
        BiologySimulator.onCarried(b, CARRY_INTERVAL / BioTime.TICKS_PER_BIO_DAY);
        stack.addTagElement(BeetleContent.NBT_KEY, b.save());
    }
}
