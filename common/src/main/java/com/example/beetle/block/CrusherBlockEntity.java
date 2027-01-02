package com.example.beetle.block;

import com.example.beetle.BeetleContent;
import com.example.beetle.net.Notify;
import com.example.beetle.power.PowerSink;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** Máy nghiền nguyên liệu: quay tay (chuột phải tay không) hoặc chạy điện. */
public class CrusherBlockEntity extends BeetleBlockEntity implements PowerSink {
    private record Result(Item item, int count) {}

    private static final int BUFFER = 2000;

    private ItemStack input = ItemStack.EMPTY, output = ItemStack.EMPTY;
    private int progress, energy;

    public CrusherBlockEntity(BlockPos pos, BlockState state) {
        super(BeetleContent.CRUSHER_BE.get(), pos, state);
    }

    private static Result result(ItemStack in) {
        if (in.is(Items.OAK_LOG) || in.is(Items.BIRCH_LOG) || in.is(Items.JUNGLE_LOG) || in.is(Items.ACACIA_LOG)
                || in.is(Items.DARK_OAK_LOG) || in.is(Items.MANGROVE_LOG) || in.is(Items.CHERRY_LOG)) {
            return new Result(BeetleContent.SAWDUST.get(), 6);
        }
        if (in.is(Items.SPRUCE_LOG)) return new Result(BeetleContent.CONIFER_SAWDUST.get(), 6);
        if (in.is(Items.WHEAT)) return new Result(BeetleContent.BRAN.get(), 3);
        if (in.is(Items.BONE)) return new Result(Items.BONE_MEAL, 5);
        if (in.is(Items.SUGAR_CANE)) return new Result(Items.SUGAR, 2);
        if (in.is(BeetleContent.CHITIN.get())) return new Result(BeetleContent.CHITIN_POWDER.get(), 2);
        if (in.is(BeetleContent.SAP_BOTTLE.get())) return new Result(BeetleContent.RESIN.get(), 2);
        if (in.is(BeetleContent.FLORAL_FOAM.get())) return new Result(BeetleContent.FOAM_PIECE.get(), 6);
        if (in.is(BeetleContent.ROTTEN_WOOD.get().asItem())) return new Result(BeetleContent.SAWDUST.get(), 8);
        if (in.is(BeetleContent.CONIFER_ROTTEN_WOOD.get().asItem())) {
            return new Result(BeetleContent.CONIFER_SAWDUST.get(), 8);
        }
        return null;
    }

    private boolean canWork() {
        Result r = input.isEmpty() ? null : result(input);
        return r != null && (output.isEmpty() || output.is(r.item()) && output.getCount() + r.count() <= 64);
    }

    private void advance(int amount) {
        if (!canWork()) {
            progress = 0;
            return;
        }
        progress += amount;
        if (progress < 100) return;
        progress = 0;
        Result r = result(input);
        if (output.isEmpty()) output = new ItemStack(r.item(), r.count());
        else output.grow(r.count());
        input.shrink(1);
        level.playSound(null, worldPosition, SoundEvents.COMPOSTER_FILL, SoundSource.BLOCKS, 0.7f, 0.8f);
        setChanged();
    }

    @Override
    public int receivePower(int amount, boolean simulate) {
        int taken = Math.max(0, Math.min(amount, BUFFER - energy));
        if (!simulate) energy += taken;
        return taken;
    }

    @Override
    public void serverTick() {
        if (energy < 5 || !canWork()) return;
        energy -= 5;
        advance(2);
    }

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        if (result(stack) == null) return false;
        if (input.isEmpty()) {
            input = stack.copy();
            if (!player.getAbilities().instabuild) stack.shrink(stack.getCount());
        } else if (ItemStack.isSameItem(input, stack)) {
            int move = Math.min(stack.getCount(), 64 - input.getCount());
            input.grow(move);
            if (!player.getAbilities().instabuild) stack.shrink(move);
        } else {
            say(player, "Đang nghiền loại khác. Shift + tay không để lấy ra.");
            return true;
        }
        say(player, "Đã bỏ vào máy. Chuột phải tay không để quay, hoặc cấp điện.");
        setChanged();
        return true;
    }

    @Override
    public void useEmpty(Player player, boolean sneaking) {
        if (!output.isEmpty()) {
            give(player, output);
            output = ItemStack.EMPTY;
        } else if (sneaking && !input.isEmpty()) {
            give(player, input);
            input = ItemStack.EMPTY;
            progress = 0;
        } else if (canWork()) {
            level.playSound(null, worldPosition, SoundEvents.WOOD_HIT, SoundSource.BLOCKS, 0.6f, 0.7f);
            advance(25);
        } else {
            Notify.panel(player, "Máy nghiền", List.of("Bỏ vào: gỗ, lúa mì, xương, mía, kitin, chai nhựa cây,",
                    "gỗ mục, mút xốp.", "Quay 4 lần được một mẻ; cắm điện thì tự chạy."));
        }
        setChanged();
    }

    @Override
    public List<ItemStack> removeContents() {
        List<ItemStack> out = new ArrayList<>();
        if (!input.isEmpty()) out.add(input.copy());
        if (!output.isEmpty()) out.add(output.copy());
        input = output = ItemStack.EMPTY;
        return out;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("In", input.save(new CompoundTag()));
        tag.put("Out", output.save(new CompoundTag()));
        tag.putInt("Progress", progress);
        tag.putInt("Energy", energy);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        input = ItemStack.of(tag.getCompound("In"));
        output = ItemStack.of(tag.getCompound("Out"));
        progress = tag.getInt("Progress");
        energy = tag.getInt("Energy");
    }
}
