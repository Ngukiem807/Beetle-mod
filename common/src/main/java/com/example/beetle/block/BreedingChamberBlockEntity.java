package com.example.beetle.block;

import com.example.beetle.BeetleContent;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Locale;

/** Tủ mát: giữ 22°C cho các hộp cách tối đa 2 block. Chạy bằng đá/tuyết, hoặc FE trên Forge. */
public class BreedingChamberBlockEntity extends BeetleBlockEntity {
    public static final int MAX_ENERGY = 20000;
    private static final int MAX_COOLANT = 288000;
    private static final int STEP = 20, FE_PER_STEP = 200; // 10 FE/tick

    private int coolant, energy;
    private boolean running;

    public BreedingChamberBlockEntity(BlockPos pos, BlockState state) {
        super(BeetleContent.CHAMBER_BE.get(), pos, state);
    }

    public int energy() { return energy; }

    public int receiveEnergy(int amount, boolean simulate) {
        int taken = Math.max(0, Math.min(amount, MAX_ENERGY - energy));
        if (!simulate && taken > 0) { energy += taken; setChanged(); }
        return taken;
    }

    @Override
    public void serverTick() {
        if (level.getGameTime() % STEP != 0) return;
        boolean on = false;
        if (energy >= FE_PER_STEP) { energy -= FE_PER_STEP; on = true; }
        else if (coolant >= STEP) { coolant -= STEP; on = true; }
        if (on != running) { running = on; sync(on ? 1 : 0); }
        else setChanged();
    }

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        int ticks = stack.is(Items.ICE) || stack.is(Items.SNOW_BLOCK) ? 6000
                : stack.is(Items.PACKED_ICE) ? 24000
                : stack.is(Items.BLUE_ICE) ? 72000 : 0;
        if (ticks == 0) return false;
        if (coolant + ticks > MAX_COOLANT) { say(player, "Ngăn đá đã đầy."); return true; }
        coolant += ticks;
        consume(stack, player);
        useEmpty(player, false);
        setChanged();
        return true;
    }

    @Override
    public void useEmpty(Player player, boolean sneaking) {
        say(player, String.format(Locale.ROOT, "Tủ mát | đá còn %.1f phút | %d FE", coolant / 1200.0, energy));
    }

    @Override
    public List<ItemStack> removeContents() { return List.of(); }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Coolant", coolant);
        tag.putInt("Energy", energy);
        tag.putBoolean("Running", running);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        coolant = tag.getInt("Coolant");
        energy = tag.getInt("Energy");
        running = tag.getBoolean("Running");
    }
}
