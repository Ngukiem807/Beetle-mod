package com.example.beetle.block;

import com.example.beetle.BeetleContent;
import com.example.beetle.core.Fermentation;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Thùng ủ: 4 mùn cưa + 2 cám + 1 men -> 4 mùn lên men. */
public class FermentationBarrelBlockEntity extends BeetleBlockEntity {
    private static final int SAWDUST = 4, BRAN = 2, YEAST = 1;

    private int sawdust, bran, yeast;
    private double day = -1;           // -1 = chưa bắt đầu
    private boolean enriched;          // đã trộn bột dinh dưỡng -> Super Flake
    private boolean conifer;           // có mùn cưa lá kim -> mẻ mùn độc
    private long lastGameTime = -1;

    public FermentationBarrelBlockEntity(BlockPos pos, BlockState state) {
        super(BeetleContent.BARREL_BE.get(), pos, state);
    }

    private int look() { return day < 0 ? 0 : Fermentation.ready(day) ? 2 : 1; }

    @Override
    public void skip(double bioDays, boolean care) {
        if (day >= 0) day = Math.min(1000, day + bioDays);
        sync(look());
    }

    @Override
    public void serverTick() {
        long now = level.getGameTime();
        if (now % 100 != 0) return;
        if (lastGameTime < 0) lastGameTime = now;
        if (day >= 0) day = Math.min(1000, day + (now - lastGameTime) / (double) TICKS_PER_BIO_DAY);
        lastGameTime = now;
        sync(look());
    }

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        if (stack.is(BeetleContent.SAWDUST.get())) {
            if (day < 0 && sawdust < SAWDUST) { sawdust++; consume(stack, player); }
        } else if (stack.is(BeetleContent.CONIFER_SAWDUST.get())) {
            if (day < 0 && sawdust < SAWDUST) { sawdust++; conifer = true; consume(stack, player); }
        } else if (stack.is(BeetleContent.BRAN.get())) {
            if (day < 0 && bran < BRAN) { bran++; consume(stack, player); }
        } else if (stack.is(BeetleContent.ADDITIVE_POWDER.get())) {
            if (day >= 0 && !enriched) { enriched = true; consume(stack, player); }
        } else if (stack.is(BeetleContent.YEAST.get())) {
            if (day < 0 && yeast < YEAST) { yeast++; consume(stack, player); }
        } else {
            return false;
        }
        if (day < 0 && sawdust == SAWDUST && bran == BRAN && yeast == YEAST) day = 0;
        status(player);
        sync(look());
        return true;
    }

    @Override
    public void useEmpty(Player player, boolean sneaking) {
        if (sneaking) {
            removeContents().forEach(s -> give(player, s));
            sync(look());
        } else {
            status(player);
        }
    }

    private void status(Player player) {
        if (day < 0) {
            say(player, String.format(Locale.ROOT, "Thùng ủ | mùn cưa %d/%d, cám %d/%d, men %d/%d",
                    sawdust, SAWDUST, bran, BRAN, yeast, YEAST));
            return;
        }
        double air = Climate.airTemp(level, worldPosition);
        say(player, String.format(Locale.ROOT, "Ngày ủ %.0f | %.0f°C | %s", day,
                Fermentation.temperature(day, air),
                Fermentation.ready(day) ? "Đã chín, màu nâu đen" : "Đang sinh nhiệt, chưa dùng được"));
    }

    @Override
    public List<ItemStack> removeContents() {
        List<ItemStack> out = new ArrayList<>();
        if (day >= 0) {
            Item soil = conifer ? BeetleContent.CONIFER_SOIL.get()
                    : !Fermentation.ready(day) ? BeetleContent.FRESH_FLAKE_SOIL.get()
                    : enriched ? BeetleContent.SUPER_FLAKE_SOIL.get() : BeetleContent.FLAKE_SOIL.get();
            out.add(new ItemStack(soil, 4));
        } else {
            if (sawdust > 0) out.add(new ItemStack(BeetleContent.SAWDUST.get(), sawdust));
            if (bran > 0) out.add(new ItemStack(BeetleContent.BRAN.get(), bran));
            if (yeast > 0) out.add(new ItemStack(BeetleContent.YEAST.get(), yeast));
        }
        sawdust = bran = yeast = 0;
        day = -1;
        enriched = false;
        conifer = false;
        return out;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Sawdust", sawdust);
        tag.putInt("Bran", bran);
        tag.putInt("Yeast", yeast);
        tag.putDouble("Day", day);
        tag.putBoolean("Enriched", enriched);
        tag.putBoolean("Conifer", conifer);
        tag.putLong("LastTime", lastGameTime);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        sawdust = tag.getInt("Sawdust");
        bran = tag.getInt("Bran");
        yeast = tag.getInt("Yeast");
        day = tag.contains("Day") ? tag.getDouble("Day") : -1;
        enriched = tag.getBoolean("Enriched");
        conifer = tag.getBoolean("Conifer");
        lastGameTime = tag.contains("LastTime") ? tag.getLong("LastTime") : -1;
    }
}
