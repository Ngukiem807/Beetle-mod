package com.example.beetle.block;

import com.example.beetle.BeetleContent;
import com.example.beetle.core.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.phys.Vec3;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Locale;

/** Một đực + một cái. Sau mỗi ngày ghép đôi được xét một lần. */
public class MatingBoxBlockEntity extends BeetleContainerBlockEntity {
    private double pairTimer;
    private String lastResult = "";

    public MatingBoxBlockEntity(BlockPos pos, BlockState state) {
        super(BeetleContent.MATING_BOX_BE.get(), pos, state);
    }

    private BeetleData find(BeetleData.Sex sex) {
        for (BeetleData b : beetles) if (b.sex == sex && b.isAlive()) return b;
        return null;
    }

    @Override
    protected void simulate(double days) {
        Environment env = new Environment(airTemp, airTemp, humidity(), 1, false);
        for (BeetleData b : beetles) BiologySimulator.onBiologicalTick(b, env, days, rng);

        BeetleData male = find(BeetleData.Sex.MALE), female = find(BeetleData.Sex.FEMALE);
        if (male == null || female == null || female.sire != null) { pairTimer = 0; return; }
        pairTimer += days;
        if (pairTimer < 1) return;
        pairTimer = 0;
        lastResult = switch (BiologySimulator.mate(male, female, rng)) {
            case OK -> {
                if (level instanceof ServerLevel server) {
                    ExperienceOrb.award(server, Vec3.atCenterOf(worldPosition), 3 + rng.nextInt(5));
                }
                yield "Giao phối thành công!";
            }
            case NOT_READY -> "Chưa chín sinh dục (cần ăn jelly đủ 7 ngày).";
            case FEMALE_KILLED -> "Con đực đã kẹp chết con cái!";
            case INVALID -> "Cặp không hợp lệ.";
        };
    }

    @Override
    protected String reject(BeetleData b) {
        if (!b.isAlive() || b.stage != Stage.ADULT) return "Chỉ nhận bọ trưởng thành còn sống.";
        for (BeetleData other : beetles) {
            if (other.species != b.species) return "Hai con phải cùng loài.";
            if (other.sex == b.sex) return "Chỉ nhận một đực và một cái.";
        }
        return null;
    }

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        if (!stack.is(BeetleContent.MANDIBLE_TIE.get())) return super.useItem(stack, player);
        BeetleData male = find(BeetleData.Sex.MALE);
        if (male == null || !male.species.isStag()) {
            say(player, "Cần có một con đực kẹp kìm trong hộp.");
        } else {
            male.mandibleTied = !male.mandibleTied;
            say(player, male.mandibleTied ? "Đã buộc kìm." : "Đã tháo dây.");
        }
        sync(look());
        return true;
    }

    @Override
    protected String header() {
        return String.format(Locale.ROOT, "Hộp ghép đôi | %.0f°C %s", airTemp,
                lastResult.isEmpty() ? "" : "| " + lastResult);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putDouble("PairTimer", pairTimer);
        tag.putString("LastResult", lastResult);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        pairTimer = tag.getDouble("PairTimer");
        lastResult = tag.getString("LastResult");
    }
}
