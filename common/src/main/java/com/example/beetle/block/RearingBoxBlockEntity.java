package com.example.beetle.block;

import com.example.beetle.BeetleContent;
import com.example.beetle.core.BeetleData;
import com.example.beetle.core.BiologySimulator;
import com.example.beetle.core.Vessel;
import com.example.beetle.item.SoilScoopItem;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Hũ nuôi và chai Kinshi. Mọi trạng thái nằm trong {@link Vessel}. */
public class RearingBoxBlockEntity extends BeetleContainerBlockEntity {
    private final Vessel vessel;
    private double logTimer;
    private final List<Integer> weightLog = new ArrayList<>(); // 0.1 g

    public RearingBoxBlockEntity(BlockPos pos, BlockState state) {
        super(BeetleContent.REARING_BOX_BE.get(), pos, state);
        VesselHolder holder = state.getBlock() instanceof VesselHolder h ? h : null;
        vessel = new Vessel(holder == null ? Vessel.Kind.JAR : holder.kind(),
                holder == null ? 800 : holder.volumeMl(), beetles);
    }

    public Vessel vessel() { return vessel; }
    public List<Integer> weightLog() { return weightLog; }
    public double airTemp() { return airTemp; }

    @Override public double humidity() { return vessel.humidity; }
    @Override protected void setHumidity(double value) { vessel.humidity = Math.max(0, Math.min(100, value)); }
    @Override protected void lockHumidity() { vessel.locked = true; }
    @Override protected boolean hasContent() { return vessel.hasSubstrate() || !beetles.isEmpty(); }

    @Override protected void simulate(double days) {}

    @Override
    protected void tickStep(double days) {
        vessel.tick(airTemp, Double.NaN, days, rng);
        logTimer += days;
        if (logTimer >= 25 && !beetles.isEmpty()) { // 20 mốc phủ khoảng 500 ngày
            logTimer = 0;
            weightLog.add((int) Math.round(beetles.get(0).weight * 10));
            if (weightLog.size() > 20) weightLog.remove(0);
        }
    }

    @Override protected String reject(BeetleData b) { return vessel.reject(b); }

    @Override
    protected void accept(BeetleData b, Player player) {
        if (vessel.insert(b, rng)) say(player, "Sốc vi sinh! Lần sau hãy trộn mùn cũ còn tốt trước khi chuyển.");
    }

    @Override
    protected void onExtract(BeetleData b) {
        super.onExtract(b);
        vessel.removed(b);
        weightLog.clear();
    }

    /** Số phần mùn cần để đầy hũ. */
    public static int soilsFor(int volumeMl) { return volumeMl >= 3200 ? 4 : volumeMl >= 1400 ? 2 : 1; }

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        Vessel.Substrate soil = stack.is(BeetleContent.FLAKE_SOIL.get()) ? Vessel.Substrate.FLAKE
                : stack.is(BeetleContent.SUPER_FLAKE_SOIL.get()) ? Vessel.Substrate.SUPER_FLAKE
                : stack.is(BeetleContent.FRESH_FLAKE_SOIL.get()) ? Vessel.Substrate.FRESH : null;
        if (soil != null) {
            if (vessel.kinshi()) { say(player, "Chai nấm không đổ thêm mùn."); return true; }
            int need = soilsFor(vessel.volumeMl);
            if (!player.getAbilities().instabuild && stack.getCount() < need) {
                say(player, "Hũ này cần " + need + " phần mùn.");
                return true;
            }
            boolean shocked = vessel.fill(soil, airTemp, rng);
            if (!player.getAbilities().instabuild) stack.shrink(need);
            say(player, shocked ? "Đã thay mùn, ấu trùng bị sốc vi sinh." : "Đã nén mùn vào hũ.");
        } else if (stack.is(BeetleContent.KINSHI_BOTTLE.get()) && vessel.kind == Vessel.Kind.JAR) {
            vessel.fill(Vessel.Substrate.KINSHI, airTemp, rng);
            vessel.holeCarved = true;
            consume(stack, player);
        } else if (stack.is(BeetleContent.SOIL_SCOOP.get())) {
            scoop(stack, player);
        } else if (stack.is(BeetleContent.MITE_TREATMENT.get())) {
            if (!vessel.mites) { say(player, "Hũ không có mạt."); return true; }
            vessel.mites = false;
            consume(stack, player);
            say(player, "Đã khử mạt.");
        } else {
            return super.useItem(stack, player);
        }
        sync(look());
        return true;
    }

    /** Xẻng: khoét lỗ nấm, xúc mùn cũ còn tốt, hoặc trộn mùn cũ vào hũ mới. */
    private void scoop(ItemStack stack, Player player) {
        if (vessel.kinshi() && !vessel.holeCarved) {
            vessel.holeCarved = true;
            say(player, "Đã khoét lỗ trên mặt nấm.");
        } else if (SoilScoopItem.seeded(stack) && vessel.acclimate()) {
            SoilScoopItem.setSeeded(stack, false);
            say(player, "Đã trộn mùn cũ (20-30%) vào mùn mới. Vi sinh đã được cấy.");
        } else if (!SoilScoopItem.seeded(stack) && vessel.canSeed()) {
            SoilScoopItem.setSeeded(stack, true);
            vessel.food = Math.max(0, vessel.food - 0.05);
            say(player, "Đã xúc mùn cũ còn tốt. Chuột phải vào hũ mới để trộn.");
        } else {
            say(player, "Shift + xẻng để lấy ấu trùng ra. Mùn đã hỏng hoặc hũ đã được cấy vi sinh.");
        }
    }

    @Override
    public void useEmpty(Player player, boolean sneaking) {} // client mở màn hình thông tin

    @Override
    protected String header() {
        return String.format(Locale.ROOT, "%d ml | %s | ẩm %.0f%%", vessel.volumeMl, vessel.substrate.label, vessel.humidity);
    }

    @Override
    public BlockState soilState() {
        if (!vessel.hasSubstrate()) return null;
        if (vessel.kinshi()) return (vessel.food < 0.15 ? Blocks.SOUL_SOIL : Blocks.MUSHROOM_STEM).defaultBlockState();
        if (vessel.food < 0.25) return Blocks.SOUL_SOIL.defaultBlockState(); // toàn phân
        if (vessel.substrateTemp >= 35) return Blocks.COARSE_DIRT.defaultBlockState();
        return (look() == 0 ? Blocks.COARSE_DIRT : look() == 1 ? Blocks.DIRT : Blocks.MUD).defaultBlockState();
    }

    /** Mực mùn hạ dần theo lượng thức ăn đã ăn. */
    @Override
    public float soilHeight() {
        float inner = getBlockState().getBlock() instanceof JarBlock jar ? jar.inner()[4] / 16f : 0.6f;
        return vessel.hasSubstrate() ? inner * (0.45f + 0.35f * (float) vessel.food) : 1 / 16f;
    }

    @Override
    public void onRoughBreak() {
        super.onRoughBreak();
        for (BeetleData b : beetles) BiologySimulator.disturbDormant(b, rng);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        vessel.save(tag);
        tag.putDouble("LogTimer", logTimer);
        tag.putIntArray("WeightLog", weightLog);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        vessel.load(tag);
        logTimer = tag.getDouble("LogTimer");
        weightLog.clear();
        for (int w : tag.getIntArray("WeightLog")) weightLog.add(w);
    }
}
