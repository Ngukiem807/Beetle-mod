package com.example.beetle.block;

import com.example.beetle.BeetleContent;
import com.example.beetle.core.BeetleData;
import com.example.beetle.core.BioTime;
import com.example.beetle.core.Stage;
import com.example.beetle.item.BeetleItem;
import com.example.beetle.net.Notify;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** Hộp ngâm cồn xác bọ: ngâm đủ 3 ngày Minecraft mới thành mẫu làm tiêu bản được. */
public class EthanolBoxBlockEntity extends BeetleBlockEntity {
    public static final int SOAK_TICKS = 3 * BioTime.TICKS_PER_MC_DAY;
    private static final int SLOTS = 4, MAX_DOSES = 8;

    private final List<BeetleData> specimens = new ArrayList<>();
    private final List<Long> since = new ArrayList<>();
    private int doses; // mỗi liều cồn đủ ngâm một xác

    public EthanolBoxBlockEntity(BlockPos pos, BlockState state) {
        super(BeetleContent.ETHANOL_BOX_BE.get(), pos, state);
    }

    public List<BeetleData> specimens() { return specimens; }

    private int percent(int i) {
        if (specimens.get(i).preserved) return 100;
        return (int) Math.max(0, Math.min(99, (level.getGameTime() - since.get(i)) * 100 / SOAK_TICKS));
    }

    private int look() {
        if (specimens.isEmpty()) return doses > 0 ? 1 : 0;
        return specimens.stream().allMatch(b -> b.preserved) ? 3 : 2;
    }

    @Override
    public void serverTick() {
        long now = level.getGameTime();
        if (now % 100 != 0) return;
        boolean done = false;
        for (int i = 0; i < specimens.size(); i++) {
            if (specimens.get(i).preserved || now - since.get(i) < SOAK_TICKS) continue;
            specimens.get(i).preserved = true;
            done = true;
        }
        if (done) {
            level.playSound(null, worldPosition, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.7f, 1.2f);
            sync(look());
        }
    }

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        if (stack.is(BeetleContent.ETHANOL.get())) {
            if (doses + 2 > MAX_DOSES) { say(player, "Hộp đã đầy cồn."); return true; }
            doses += 2;
            consume(stack, player);
            if (!player.getAbilities().instabuild) give(player, new ItemStack(Items.GLASS_BOTTLE));
            say(player, "Đã đổ cồn: đủ ngâm thêm " + doses + " xác.");
        } else if (stack.is(BeetleContent.BEETLE.get())) {
            BeetleData b = BeetleItem.read(stack);
            if (b == null || b.isAlive() || b.stage == Stage.EGG) say(player, "Chỉ ngâm xác bọ hoặc ấu trùng đã chết.");
            else if (b.preserved) say(player, "Xác này đã ngâm xong rồi.");
            else if (specimens.size() >= SLOTS) say(player, "Hộp đã đủ 4 mẫu.");
            else if (doses <= 0) say(player, "Đổ cồn vào hộp trước.");
            else {
                doses--;
                specimens.add(b);
                since.add(level.getGameTime());
                consume(stack, player);
                say(player, "Bắt đầu ngâm, 3 ngày Minecraft nữa là xong.");
            }
        } else if (stack.is(BeetleContent.MAGNIFIER.get())) {
            report(player);
            return true;
        } else {
            return false;
        }
        sync(look());
        return true;
    }

    private void report(Player player) {
        List<String> lines = new ArrayList<>();
        lines.add("%" + doses * 100 / MAX_DOSES + "|Cồn dự trữ");
        for (int i = 0; i < specimens.size(); i++) {
            lines.add("%" + percent(i) + "|" + specimens.get(i).species.vi);
        }
        if (specimens.isEmpty()) lines.add("Đổ cồn, rồi chuột phải bằng xác bọ. Ngâm 3 ngày Minecraft.");
        else lines.add("Tay không: lấy mẫu đã xong. Shift + tay không: lấy tất cả.");
        Notify.panel(player, "Hộp ngâm cồn", lines);
    }

    /** Tay không lấy các mẫu đã xong; Shift lấy tất cả (mẫu chưa xong vẫn sẽ phân huỷ). */
    @Override
    public void useEmpty(Player player, boolean sneaking) {
        int taken = 0;
        for (int i = specimens.size() - 1; i >= 0; i--) {
            if (!sneaking && !specimens.get(i).preserved) continue;
            give(player, BeetleContent.beetleStack(specimens.remove(i)));
            since.remove(i);
            taken++;
        }
        if (taken > 0) {
            say(player, "Đã lấy " + taken + " mẫu.");
            sync(look());
        } else {
            report(player);
        }
    }

    @Override
    public void skip(double bioDays, boolean care) {
        long jump = (long) (bioDays * BioTime.TICKS_PER_BIO_DAY);
        for (int i = 0; i < since.size(); i++) since.set(i, since.get(i) - jump);
        sync(look());
    }

    @Override
    public List<ItemStack> removeContents() {
        List<ItemStack> out = new ArrayList<>();
        for (BeetleData b : specimens) out.add(BeetleContent.beetleStack(b));
        specimens.clear();
        since.clear();
        return out;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ListTag list = new ListTag();
        for (int i = 0; i < specimens.size(); i++) {
            CompoundTag one = specimens.get(i).save();
            one.putLong("Since", since.get(i));
            list.add(one);
        }
        tag.put("Specimens", list);
        tag.putInt("Doses", doses);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        specimens.clear();
        since.clear();
        ListTag list = tag.getList("Specimens", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            specimens.add(BeetleData.load(list.getCompound(i)));
            since.add(list.getCompound(i).getLong("Since"));
        }
        doses = tag.getInt("Doses");
    }
}
