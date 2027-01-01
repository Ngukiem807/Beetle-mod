package com.example.beetle.block;

import com.example.beetle.BeetleContent;
import com.example.beetle.core.*;
import com.example.beetle.item.JarOps;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Set đẻ. Bọ hung, bọ hoa và kẹp kìm đẻ trong mùn: 2 lớp mùn (đáy nén chặt, trên tơi xốp).
 * Kẹp kìm đẻ trong gỗ: 1 lớp mùn + gỗ mục đã ngâm, vùi một nửa.
 */
public class EggBoxBlockEntity extends BeetleContainerBlockEntity {
    private int layers;
    private boolean wood;
    private double substrateTemp = 22;

    public EggBoxBlockEntity(BlockPos pos, BlockState state) {
        super(BeetleContent.EGG_BOX_BE.get(), pos, state);
    }

    private BeetleData mother() {
        for (BeetleData b : beetles) {
            if (b.stage == Stage.ADULT && b.sex == BeetleData.Sex.FEMALE && b.sire != null) return b;
        }
        return null;
    }

    /** Nén đủ 4 lớp mùn sâu là đủ cho bọ sừng khổng lồ. */
    private boolean large() { return layers >= 4 || getBlockState().is(BeetleContent.LARGE_EGG_BOX.get()); }

    @Override protected boolean hasContent() { return layers > 0 || wood || !beetles.isEmpty(); }

    private boolean setupReady(Species s) {
        return s.needsWood() ? layers >= 1 && wood : layers >= 2;
    }

    @Override
    protected void simulate(double days) {
        substrateTemp = airTemp + (substrateTemp - airTemp) * Math.exp(-0.15 * days);
        double temp = Math.max(airTemp, substrateTemp);
        Environment env = new Environment(temp, substrateTemp, humidity(), layers > 0 ? 1 : 0, false);
        for (BeetleData b : beetles) BiologySimulator.onBiologicalTick(b, env, days, rng);
        BiologySimulator.cannibalism(beetles, days, rng);

        BeetleData f = mother();
        if (f == null || !setupReady(f.species) || humidity() < 55 || humidity() > 75 || temp > 30 || temp < 15) return;
        // Bọ sừng khổng lồ cần hộp đẻ lớn với nhiều mùn nén; hộp thường chỉ đẻ lác đác
        boolean cramped = f.species.minJarMl >= 3200 && !large();
        BeetleData egg = BiologySimulator.tryLay(f, cramped ? days * 0.25 : days, rng);
        if (egg != null) beetles.add(egg);
    }

    @Override
    protected String reject(BeetleData b) {
        if (!b.isAlive() || b.stage != Stage.ADULT || b.sex != BeetleData.Sex.FEMALE || b.sire == null) {
            return "Chỉ nhận bọ cái đã giao phối.";
        }
        return mother() != null ? "Hộp đã có một bọ cái." : null;
    }

    /** Lấy bằng vợt/xẻng chỉ lấy bọ mẹ. */
    @Override
    protected int extractIndex() {
        BeetleData f = mother();
        return f == null ? -1 : beetles.indexOf(f);
    }

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        boolean soil = stack.is(BeetleContent.FLAKE_SOIL.get());
        boolean fresh = stack.is(BeetleContent.FRESH_FLAKE_SOIL.get());
        soil |= stack.is(BeetleContent.SUPER_FLAKE_SOIL.get());
        if (soil || fresh) {
            if (layers >= 4) { say(player, "Hộp đã đầy mùn."); return true; }
            layers++;
            if (fresh) substrateTemp = 50;
            setHumidity(65);
            consume(stack, player);
            say(player, "Đã nén " + layers + "/4 lớp mùn" + (layers == 4 ? " (đủ cho loài khổng lồ)." : "."));
        } else if (stack.is(BeetleContent.SOAKED_WOOD.get())) {
            if (wood) { say(player, "Đã có gỗ."); return true; }
            wood = true;
            consume(stack, player);
            say(player, "Đã vùi gỗ mục một nửa trong mùn.");
        } else if (stack.is(BeetleContent.SOIL_SCOOP.get())) {
            harvest(player);
        } else {
            return super.useItem(stack, player);
        }
        sync(look());
        return true;
    }

    /** Đổ hộp ra khay: nhặt từng trứng/ấu trùng và bọ mẹ. */
    /** Thu tối đa 8 trứng/ấu trùng mỗi lần; hũ rỗng đã đổ mùn trong túi được thả thẳng vào. */
    private void harvest(Player player) {
        int taken = 0;
        List<BeetleData> rest = new ArrayList<>();
        for (BeetleData b : beetles) {
            if (!b.isAlive() && b.stage != Stage.ADULT) continue; // trứng hỏng bỏ đi
            if (taken >= 8 && b.stage != Stage.ADULT) {
                rest.add(b);
                continue;
            }
            if (b.stage != Stage.ADULT) taken++;
            if (b.stage == Stage.ADULT || !JarOps.intoInventoryJar(player, b, rng)) {
                give(player, BeetleContent.beetleStack(b));
            }
        }
        beetles.clear();
        beetles.addAll(rest);
        if (rest.isEmpty()) {
            layers = 0;
            wood = false;
        }
        say(player, "Thu được " + taken + " trứng/ấu trùng" + (rest.isEmpty() ? "." : ", còn " + rest.size() + "."));
    }

    @Override
    protected String header() {
        return String.format(Locale.ROOT, "%s | %.0f°C | ẩm %.0f%% (%s) | mùn %d/2 | gỗ: %s",
                large() ? "Hộp đẻ lớn" : "Hộp đẻ", Math.max(airTemp, substrateTemp), humidity(), moistureName(),
                layers, wood ? "có" : "không");
    }

    @Override
    public BlockState soilState() {
        if (layers == 0) return null;
        return (look() == 0 ? Blocks.COARSE_DIRT : look() == 1 ? Blocks.DIRT : Blocks.MUD).defaultBlockState();
    }

    @Override public float soilHeight() { return layers == 0 ? 1 / 16f : (1 + 2.2f * layers) / 16f; }
    @Override public boolean hasWood() { return wood; }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Layers", layers);
        tag.putBoolean("Wood", wood);
        tag.putDouble("SubstrateTemp", substrateTemp);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        layers = tag.getInt("Layers");
        wood = tag.getBoolean("Wood");
        substrateTemp = tag.getDouble("SubstrateTemp");
    }
}
