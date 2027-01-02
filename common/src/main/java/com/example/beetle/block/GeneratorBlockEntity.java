package com.example.beetle.block;

import com.example.beetle.BeetleContent;
import com.example.beetle.core.BeetleData;
import com.example.beetle.core.BioTime;
import com.example.beetle.core.BiologySimulator;
import com.example.beetle.core.Mutation;
import com.example.beetle.core.Stage;
import com.example.beetle.item.BeetleItem;
import com.example.beetle.net.Notify;
import com.example.beetle.power.PowerNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** Ba loại máy phát: đốt nhiên liệu, pin mặt trời, lồng phát điện bằng bọ Energy. */
public class GeneratorBlockEntity extends BeetleBlockEntity {
    public enum Kind { FUEL, SOLAR, BIO }

    private static final int CAPACITY = 20000, PUSH = 800, FEED_TICKS = 24000;

    private final Kind kind;
    private int buffer, burn;          // điện đệm, tick nhiên liệu/thức ăn còn lại
    private BeetleData beetle;         // chỉ dùng cho Kind.BIO
    private boolean running;

    private GeneratorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, Kind kind) {
        super(type, pos, state);
        this.kind = kind;
    }

    public static GeneratorBlockEntity fuel(BlockPos pos, BlockState state) {
        return new GeneratorBlockEntity(BeetleContent.FUEL_GEN_BE.get(), pos, state, Kind.FUEL);
    }

    public static GeneratorBlockEntity solar(BlockPos pos, BlockState state) {
        return new GeneratorBlockEntity(BeetleContent.SOLAR_BE.get(), pos, state, Kind.SOLAR);
    }

    public static GeneratorBlockEntity bio(BlockPos pos, BlockState state) {
        return new GeneratorBlockEntity(BeetleContent.BIO_GEN_BE.get(), pos, state, Kind.BIO);
    }

    public BeetleData beetle() { return beetle; }

    private int rate() {
        return switch (kind) {
            case FUEL -> burn > 0 ? 20 : 0;
            case SOLAR -> Climate.sunExposed(level, worldPosition) ? 8 : 0;
            case BIO -> beetle != null && beetle.isAlive() && burn > 0 ? 40 : 0;
        };
    }

    @Override
    public void serverTick() {
        long now = level.getGameTime();
        int rate = rate();
        boolean produce = rate > 0 && buffer < CAPACITY;
        if (produce) {
            buffer = Math.min(CAPACITY, buffer + rate);
            if (kind != Kind.SOLAR) burn--;
        }
        if (now % 20 != 0) return;
        buffer -= PowerNetwork.push(level, worldPosition, Math.min(buffer, PUSH), false);
        if (beetle != null && now % 200 == 0) {
            BiologySimulator.ageFree(beetle, 200 / BioTime.TICKS_PER_BIO_DAY);
        }
        if (produce != running) {
            running = produce;
            sync(running ? 1 : 0);
        } else {
            setChanged();
        }
    }

    private static int burnTime(ItemStack stack) {
        if (stack.is(Items.COAL) || stack.is(Items.CHARCOAL)) return 1600;
        if (stack.is(BeetleContent.FRASS.get())) return 300;
        if (stack.is(BeetleContent.SAWDUST.get()) || stack.is(BeetleContent.CONIFER_SAWDUST.get())) return 200;
        return stack.is(Items.STICK) ? 100 : 0;
    }

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        if (kind == Kind.FUEL && burnTime(stack) > 0) {
            if (burn > 64000) { say(player, "Buồng đốt đã đầy."); return true; }
            int each = burnTime(stack);
            int count = player.isShiftKeyDown() ? Math.min(stack.getCount(), (64000 - burn) / each + 1) : 1;
            burn += each * count;
            if (!player.getAbilities().instabuild) stack.shrink(count);
            say(player, "Đã nạp nhiên liệu: còn " + burn / 20 + " giây đốt.");
        } else if (kind == Kind.BIO && stack.is(BeetleContent.BEETLE.get())) {
            BeetleData b = BeetleItem.read(stack);
            if (beetle != null) say(player, "Lồng đã có bọ.");
            else if (b == null || !b.isAlive() || b.stage != Stage.ADULT || b.mutation != Mutation.ENERGY) {
                say(player, "Chỉ bọ trưởng thành đột biến Energy mới phát điện.");
            } else {
                beetle = b;
                consume(stack, player);
                say(player, burn > 0 ? "Bọ Energy bắt đầu phát điện." : "Cho bọ ăn thạch để nó phát điện.");
                sync(running ? 1 : 0);
            }
        } else if (kind == Kind.BIO && (stack.is(BeetleContent.BEETLE_JELLY.get())
                || stack.is(BeetleContent.PROTEIN_JELLY.get()))) {
            if (burn > FEED_TICKS * 4) { say(player, "Bọ đã đủ thức ăn."); return true; }
            burn += FEED_TICKS;
            consume(stack, player);
            say(player, "Đã cho ăn: đủ sức phát điện " + burn / 24000 + " ngày.");
        } else {
            return false;
        }
        setChanged();
        return true;
    }

    @Override
    public void useEmpty(Player player, boolean sneaking) {
        if (sneaking && beetle != null) {
            for (ItemStack s : removeContents()) give(player, s);
            sync(0);
            return;
        }
        String name = kind == Kind.FUEL ? "Máy phát nhiên liệu" : kind == Kind.SOLAR ? "Pin mặt trời" : "Lồng phát điện sinh học";
        List<String> lines = new ArrayList<>();
        lines.add("%" + buffer * 100 / CAPACITY + "|Điện đệm");
        int rate = rate();
        lines.add(rate > 0 ? "+Đang phát " + rate + " FE mỗi tick" : "!Không phát điện");
        if (kind == Kind.FUEL) lines.add("Nhiên liệu còn " + burn / 20 + " giây. Nạp than, mùn cưa, phân ấu trùng.");
        if (kind == Kind.SOLAR) lines.add("Cần ban ngày, trời quang, không bị che.");
        if (kind == Kind.BIO) {
            lines.add(beetle == null ? "!Chưa có bọ Energy." : "Bọ: " + beetle.mutation.displayName(beetle.species)
                    + (beetle.isAlive() ? "" : " (đã chết)"));
            lines.add("Thức ăn còn " + burn / 1200 + " phút. Shift + tay không để lấy bọ ra.");
        }
        Notify.panel(player, name, lines);
    }

    @Override
    public void skip(double bioDays, boolean care) {
        if (kind == Kind.SOLAR) buffer = CAPACITY;
        int ticks = (int) Math.min(burn, bioDays * BioTime.TICKS_PER_BIO_DAY);
        if (kind == Kind.FUEL) buffer = (int) Math.min(CAPACITY, buffer + ticks * 20L);
        burn -= ticks;
        sync(running ? 1 : 0);
    }

    @Override
    public List<ItemStack> removeContents() {
        List<ItemStack> out = new ArrayList<>();
        if (beetle != null) out.add(BeetleContent.beetleStack(beetle));
        beetle = null;
        return out;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Buffer", buffer);
        tag.putInt("Burn", burn);
        if (beetle != null) tag.put("Cage", beetle.save());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        buffer = tag.getInt("Buffer");
        burn = tag.getInt("Burn");
        beetle = tag.contains("Cage") ? BeetleData.load(tag.getCompound("Cage")) : null;
    }
}
