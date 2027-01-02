package com.example.beetle.block;

import com.example.beetle.BeetleContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** Nhớ khối dùng để nguỵ trang. Khối đó không bị tiêu hao. */
public class ConduitBlockEntity extends BeetleBlockEntity {
    private String mimic = "";

    public ConduitBlockEntity(BlockPos pos, BlockState state) {
        super(BeetleContent.CONDUIT_BE.get(), pos, state);
    }

    public BlockState mimicState() {
        return mimic.isEmpty() ? null : BuiltInRegistries.BLOCK.get(new ResourceLocation(mimic)).defaultBlockState();
    }

    @Override public void serverTick() {}

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        if (!(stack.getItem() instanceof BlockItem item)) return false;
        Block block = item.getBlock();
        if (block instanceof EntityBlock || block == getBlockState().getBlock()
                || !block.defaultBlockState().isCollisionShapeFullBlock(level, worldPosition)) {
            say(player, "Chỉ nguỵ trang được bằng khối đặc thường (gỗ, đá, gạch...).");
            return true;
        }
        mimic = BuiltInRegistries.BLOCK.getKey(block).toString();
        sync(1);
        return true;
    }

    @Override
    public void useEmpty(Player player, boolean sneaking) {
        if (sneaking && !mimic.isEmpty()) {
            mimic = "";
            sync(0);
            say(player, "Đã gỡ lớp nguỵ trang.");
        } else {
            say(player, "Cầm một khối đặc bấm vào để giấu dây. Shift + tay không để gỡ.");
        }
    }

    @Override public List<ItemStack> removeContents() { return List.of(); }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putString("Mimic", mimic);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        mimic = tag.getString("Mimic");
    }
}
