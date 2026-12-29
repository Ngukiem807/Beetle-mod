package com.example.beetle.block;

import com.example.beetle.BeetleContent;
import com.example.beetle.core.BeetleData;
import com.example.beetle.core.BiologySimulator;
import com.example.beetle.core.Environment;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class RearingBoxBlockEntity extends BeetleContainerBlockEntity {
    private static final int CAPACITY = 4;

    private double food;               // 0..1
    private boolean kinshi;
    private boolean filled;            // đã có giá thể
    private double substrateTemp = 22;
    private double logTimer;
    private final List<Integer> weightLog = new ArrayList<>(); // 0.1 g, của cá thể đầu tiên

    public RearingBoxBlockEntity(BlockPos pos, BlockState state) {
        super(BeetleContent.REARING_BOX_BE.get(), pos, state);
    }

    @Override
    protected void simulate(double days) {
        substrateTemp = airTemp + (substrateTemp - airTemp) * Math.exp(-0.15 * days);
        Environment env = new Environment(airTemp, substrateTemp, humidity, food, kinshi);
        int eating = 0;
        for (BeetleData b : beetles) {
            BiologySimulator.onBiologicalTick(b, env, days, rng);
            if (b.isEating()) eating++;
        }
        BiologySimulator.cannibalism(beetles, days, rng);
        food = Math.max(0, food - eating * (kinshi ? 0.008 : 0.006) * days);

        logTimer += days;
        if (logTimer >= 25 && !beetles.isEmpty()) { // 20 mốc phủ khoảng 500 ngày
            logTimer = 0;
            weightLog.add((int) Math.round(beetles.get(0).weight * 10));
            if (weightLog.size() > 20) weightLog.remove(0);
        }
    }

    @Override
    protected String reject(BeetleData b) {
        return beetles.size() >= CAPACITY ? "Hộp đã đầy." : null;
    }

    @Override
    protected String header() {
        return String.format(Locale.ROOT, "Hộp nuôi | khí %.0f°C | mùn %.0f°C | ẩm %.0f%% (%s) | %s %.0f%%",
                airTemp, substrateTemp, humidity, moistureName(), kinshi ? "Kinshi" : "mùn", food * 100);
    }

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        if (stack.is(BeetleContent.FLAKE_SOIL.get())) refill(false, airTemp);
        else if (stack.is(BeetleContent.FRESH_FLAKE_SOIL.get())) refill(false, 50);
        else if (stack.is(BeetleContent.KINSHI_BOTTLE.get())) refill(true, airTemp);
        else return super.useItem(stack, player);
        consume(stack, player);
        sync(look());
        return true;
    }

    private void refill(boolean isKinshi, double temp) {
        kinshi = isKinshi;
        filled = true;
        food = 1;
        substrateTemp = temp;
        humidity = 65;
    }

    @Override
    protected void weigh(Player player) {
        super.weigh(player);
        if (weightLog.isEmpty()) return;
        int max = Math.max(1, weightLog.stream().mapToInt(Integer::intValue).max().orElse(1));
        StringBuilder graph = new StringBuilder("Tăng trưởng: ");
        for (int w : weightLog) graph.append("▁▂▃▄▅▆▇█".charAt(Math.min(7, w * 7 / max)));
        say(player, graph.toString());
    }

    @Override
    protected void onExtract(BeetleData b) {
        super.onExtract(b);
        weightLog.clear();
    }

    @Override
    public BlockState soilState() {
        if (!filled) return null;
        if (kinshi) return (food < 0.15 ? Blocks.SOUL_SOIL : Blocks.MUSHROOM_STEM).defaultBlockState();
        if (substrateTemp >= 35) return Blocks.COARSE_DIRT.defaultBlockState();
        return (look() == 0 ? Blocks.COARSE_DIRT : look() == 1 ? Blocks.DIRT : Blocks.MUD).defaultBlockState();
    }

    @Override public float soilHeight() { return filled ? 5 / 16f : 1 / 16f; }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putDouble("Food", food);
        tag.putBoolean("Kinshi", kinshi);
        tag.putBoolean("Filled", filled);
        tag.putDouble("SubstrateTemp", substrateTemp);
        tag.putDouble("LogTimer", logTimer);
        tag.putIntArray("WeightLog", weightLog);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        food = tag.getDouble("Food");
        kinshi = tag.getBoolean("Kinshi");
        filled = tag.getBoolean("Filled");
        substrateTemp = tag.getDouble("SubstrateTemp");
        logTimer = tag.getDouble("LogTimer");
        weightLog.clear();
        for (int w : tag.getIntArray("WeightLog")) weightLog.add(w);
    }
}
