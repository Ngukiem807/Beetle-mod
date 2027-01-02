package com.example.beetle.block;

import com.example.beetle.BeetleContent;
import com.example.beetle.net.Notify;
import com.example.beetle.power.PowerNetwork;
import com.example.beetle.power.PowerSink;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** Pin lưu điện: nhận phần dư của máy phát, cấp lại cho máy khi thiếu. */
public class BatteryBlockEntity extends BeetleBlockEntity implements PowerSink {
    private static final int CAPACITY = 200000;
    private int stored;

    public BatteryBlockEntity(BlockPos pos, BlockState state) {
        super(BeetleContent.BATTERY_BE.get(), pos, state);
    }

    @Override public boolean isStorage() { return true; }

    @Override
    public int receivePower(int amount, boolean simulate) {
        int taken = Math.max(0, Math.min(amount, CAPACITY - stored));
        if (!simulate && taken > 0) {
            stored += taken;
            setChanged();
        }
        return taken;
    }

    @Override
    public void serverTick() {
        long now = level.getGameTime();
        if (now % 20 != 0) return;
        int sent = PowerNetwork.push(level, worldPosition, Math.min(stored, 800), true);
        stored -= sent;
        int look = Math.min(3, (int) Math.ceil(stored * 3.0 / CAPACITY));
        if (getBlockState().getValue(BeetleBlock.LOOK) != look) sync(look);
        else if (sent > 0) setChanged();
    }

    @Override public boolean useItem(ItemStack stack, Player player) { return false; }

    @Override
    public void useEmpty(Player player, boolean sneaking) {
        Notify.panel(player, "Pin lưu điện",
                List.of("%" + stored * 100 / CAPACITY + "|Đã nạp", stored + " / " + CAPACITY + " FE"));
    }

    @Override public List<ItemStack> removeContents() { return List.of(); }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Stored", stored);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        stored = tag.getInt("Stored");
    }
}
