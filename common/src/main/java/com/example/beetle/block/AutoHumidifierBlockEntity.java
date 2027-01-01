package com.example.beetle.block;

import com.example.beetle.BeetleContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Locale;

/** Máy cấp ẩm tự động: giữ các hũ, hộp, kệ, tủ trong bán kính 3 khối ở mức ẩm đã chọn. */
public class AutoHumidifierBlockEntity extends BeetleBlockEntity {
    private static final int CAPACITY = 4000;
    private int water, target = 65;

    public AutoHumidifierBlockEntity(BlockPos pos, BlockState state) {
        super(BeetleContent.HUMIDIFIER_BE.get(), pos, state);
    }

    private boolean plumbed() {
        if (getBlockState().getValue(BeetleBlock.WATERLOGGED)) return true;
        for (Direction d : Direction.values()) {
            if (level.getFluidState(worldPosition.relative(d)).is(FluidTags.WATER)) return true;
        }
        return false;
    }

    @Override
    public void serverTick() {
        if (level.getGameTime() % 100 != 0) return;
        if (plumbed()) water = CAPACITY;
        if (water > 0) {
            for (BlockPos p : BlockPos.betweenClosed(worldPosition.offset(-3, -1, -3), worldPosition.offset(3, 3, 3))) {
                if (level.getBlockEntity(p) instanceof Humidifiable h) {
                    water = Math.max(0, water - (int) Math.ceil(h.humidify(target) * 5));
                    if (water == 0) break;
                }
            }
        }
        sync(water > 0 ? 1 : 0);
    }

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        int add;
        ItemStack back;
        if (stack.is(Items.WATER_BUCKET)) {
            add = 1000;
            back = new ItemStack(Items.BUCKET);
        } else if (stack.is(Items.POTION) && PotionUtils.getPotion(stack) == Potions.WATER) {
            add = 250;
            back = new ItemStack(Items.GLASS_BOTTLE);
        } else {
            return false;
        }
        if (water + add > CAPACITY) { say(player, "Bình đã đầy."); return true; }
        water += add;
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
            give(player, back);
        }
        report(player);
        sync(1);
        return true;
    }

    @Override
    public void useEmpty(Player player, boolean sneaking) {
        target = target >= 75 ? 55 : target + 10;
        report(player);
        setChanged();
    }

    private void report(Player player) {
        say(player, String.format(Locale.ROOT, "Máy cấp ẩm | đích %d%% | nước %d/%d%s", target, water, CAPACITY,
                plumbed() ? " (nối nguồn nước)" : ""));
    }

    @Override public List<ItemStack> removeContents() { return List.of(); }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Water", water);
        tag.putInt("Target", target);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        water = tag.getInt("Water");
        target = tag.contains("Target") ? tag.getInt("Target") : 65;
    }
}
