package com.example.beetle.block;

import com.example.beetle.BeetleContent;
import com.example.beetle.core.BeetleData;
import com.example.beetle.core.Vessel;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Locale;

/** Khay kén: đặt mút, khoét 3 nhát, cấp ẩm, đặt nhộng vào bất cứ lúc nào. */
public class PupalCellBlockEntity extends BeetleContainerBlockEntity {
    private final Vessel vessel = new Vessel(Vessel.Kind.CELL, 0, beetles);

    public PupalCellBlockEntity(BlockPos pos, BlockState state) {
        super(BeetleContent.CELL_BE.get(), pos, state);
    }

    @Override public double humidity() { return vessel.humidity; }
    @Override protected void setHumidity(double value) { vessel.humidity = Math.max(0, Math.min(100, value)); }
    @Override protected boolean hasContent() { return vessel.carve >= 0 || !beetles.isEmpty(); }
    @Override protected void simulate(double days) {}
    @Override protected void tickStep(double days) { vessel.tick(airTemp, airRh, days, rng); }
    @Override protected String reject(BeetleData b) { return vessel.reject(b); }
    @Override protected void accept(BeetleData b, Player player) { vessel.insert(b, rng); }

    private int carveState() {
        if (vessel.carve < 0) return 0;
        if (vessel.carve < Vessel.CARVED) return 1 + vessel.carve;
        return vessel.humidity >= 65 ? 5 : 4;
    }

    @Override
    protected BlockState decorate(BlockState state) {
        return state.setValue(PupalCellBlock.CARVE, carveState());
    }

    @Override public int look() { return 0; }

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        if (stack.is(BeetleContent.FLORAL_FOAM.get())) {
            say(player, "Cắt nhỏ mút trước: dùng dao khoét lên khối mút đã đặt, máy nghiền hoặc máy cắt đá.");
        } else if (stack.is(BeetleContent.FOAM_PIECE.get())) {
            if (vessel.carve >= 0) { say(player, "Khay đã có mút."); return true; }
            vessel.carve = 0;
            vessel.humidity = 0;
            consume(stack, player);
            say(player, "Đã đặt mút lên khay. Dùng dao khoét 3 nhát.");
        } else if (stack.is(BeetleContent.CELL_CARVER.get())) {
            if (vessel.carve < 0 || vessel.carve >= Vessel.CARVED) {
                say(player, vessel.carve < 0 ? "Hãy đặt mút trước." : "Lòng kén đã khoét xong.");
                return true;
            }
            vessel.carve++;
            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(InteractionHand.MAIN_HAND));
            say(player, vessel.carve == Vessel.CARVED ? "Khoét xong. Cấp ẩm rồi đặt nhộng vào."
                    : "Đã khoét " + vessel.carve + "/" + Vessel.CARVED + ".");
        } else if (vessel.carve < 0 && !stack.is(BeetleContent.DEBUG_CLOCK.get())) {
            say(player, "Khay trống: đặt cục mút nhỏ lên trước.");
            return true;
        } else {
            return super.useItem(stack, player);
        }
        sync(look());
        return true;
    }

    @Override
    protected String header() {
        return String.format(Locale.ROOT, "Khay kén | %.0f°C | mút ẩm %.0f%% | khoét %d/%d",
                airTemp, vessel.humidity, Math.max(0, vessel.carve), Vessel.CARVED);
    }

    /** Lấy khỏi khay kén nhân tạo không phá kén tự nhiên nào. */
    @Override
    protected void onExtract(BeetleData b) {
        super.onExtract(b);
        b.artificialCell = false;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        vessel.save(tag);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        vessel.load(tag);
    }
}
