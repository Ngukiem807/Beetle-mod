package com.example.beetle.item;

import com.example.beetle.BeetleContent;
import com.example.beetle.core.BeetleData;
import com.example.beetle.core.BiologySimulator;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Locale;

public class BeetleItem extends Item {
    private static final int CARRY_INTERVAL = 600;

    public BeetleItem(Properties props) { super(props); }

    private static BeetleData read(ItemStack stack) {
        CompoundTag tag = stack.getTagElement(BeetleContent.NBT_KEY);
        return tag == null ? null : BeetleData.load(tag);
    }

    @Override
    public Component getName(ItemStack stack) {
        BeetleData b = read(stack);
        if (b == null) return super.getName(stack);
        String sex = b.stage.ordinal() >= 5 ? (b.sex == BeetleData.Sex.MALE ? " ♂" : " ♀") : "";
        return Component.literal(b.species.vi + " (" + b.species.latin + ") " + b.stage + sex + (b.isAlive() ? "" : " (chết)"));
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        BeetleData b = read(stack);
        if (b == null) return;
        line(tooltip, b.generationLabel() + " | " + b.bloodline.label);
        if (b.sizeMm > 0) line(tooltip, String.format(Locale.ROOT, "Dài %.1f mm", b.sizeMm));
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
        BiologySimulator.onCarried(b, 1);
        stack.addTagElement(BeetleContent.NBT_KEY, b.save());
    }
}
