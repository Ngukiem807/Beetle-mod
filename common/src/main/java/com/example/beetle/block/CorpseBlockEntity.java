package com.example.beetle.block;

import com.example.beetle.item.Dissection;
import com.example.beetle.item.MagnifierItem;
import net.minecraft.world.InteractionHand;
import com.example.beetle.BeetleContent;
import com.example.beetle.core.BeetleData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

/** Xác bọ/ấu trùng: nửa ngày thì bắt đầu thối (bốc mùi), hai ngày thì rữa thành phân. Ngâm cồn thì giữ được. */
public class CorpseBlockEntity extends BeetleBlockEntity {
    private static final int DECAY = 12000, ROTTEN = 48000;

    private BeetleData specimen;
    private int age;

    public CorpseBlockEntity(BlockPos pos, BlockState state) {
        super(BeetleContent.CORPSE_BE.get(), pos, state);
    }

    public BeetleData specimen() { return specimen; }
    public boolean decaying() { return specimen != null && !specimen.preserved && age >= DECAY; }

    public void setSpecimen(BeetleData b) {
        specimen = b;
        sync(look());
    }

    /** Mùi thối làm chóng mặt người đứng gần. */
    public static void stink(Level level, BlockPos pos, double radius) {
        for (Player p : level.getEntitiesOfClass(Player.class, new AABB(pos).inflate(radius), x -> true)) {
            p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 160));
        }
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5,
                    4, 0.25, 0.15, 0.25, 0.01);
        }
    }

    private int look() { return specimen != null && specimen.preserved ? 2 : decaying() ? 1 : 0; }

    private void advance(int ticks) {
        if (specimen == null || specimen.preserved) return;
        age += ticks;
        if (age >= ROTTEN) {
            Block.popResource(level, worldPosition, new ItemStack(BeetleContent.FRASS.get()));
            specimen = null;
            markPickedUp();
            level.removeBlock(worldPosition, false);
        }
    }

    @Override
    public void serverTick() {
        long now = level.getGameTime();
        if (now % 40 != 0 || specimen == null) return;
        boolean wet = getBlockState().getValue(BeetleBlock.WATERLOGGED);
        int before = look();
        advance(wet ? 120 : 40);
        if (specimen == null) return;
        if (decaying()) stink(level, worldPosition, 3);
        if (before != look()) sync(look());
        else setChanged();
    }

    @Override
    public void skip(double bioDays, boolean care) {
        advance((int) Math.min(ROTTEN, bioDays * TICKS_PER_BIO_DAY));
        if (specimen != null) sync(look());
    }

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        if (specimen == null) return false;
        if (stack.is(BeetleContent.ETHANOL.get())) {
            say(player, "Nhặt xác rồi bỏ vào Hộp ngâm cồn (ngâm 3 ngày).");
        } else if (stack.is(BeetleContent.MAGNIFIER.get())) {
            MagnifierItem.report(player, stack, specimen);
        } else if (stack.is(BeetleContent.KNIFE.get())) {
            Dissection.parts(specimen, new java.util.Random()).forEach(s -> give(player, s));
            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(InteractionHand.MAIN_HAND));
            specimen = null;
            level.removeBlock(worldPosition, false);
        } else {
            return false;
        }
        return true;
    }

    @Override
    public void useEmpty(Player player, boolean sneaking) {
        for (ItemStack s : removeContents()) give(player, s);
        markPickedUp();
        level.removeBlock(worldPosition, false);
    }

    @Override
    public List<ItemStack> removeContents() {
        List<ItemStack> out = new ArrayList<>();
        if (specimen != null) out.add(BeetleContent.beetleStack(specimen));
        specimen = null;
        return out;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (specimen != null) tag.put("Specimen", specimen.save());
        tag.putInt("Age", age);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        specimen = tag.contains("Specimen") ? BeetleData.load(tag.getCompound("Specimen")) : null;
        age = tag.getInt("Age");
    }
}
