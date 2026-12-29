package com.example.beetle.block;

import com.example.beetle.core.BioTime;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public abstract class BeetleBlockEntity extends BlockEntity {
    /** 7 ngày Minecraft = 1 năm thật, xem {@link BioTime}. */
    public static final double TICKS_PER_BIO_DAY = BioTime.TICKS_PER_BIO_DAY;

    protected BeetleBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public abstract void serverTick();
    /** @return true nếu item đã được xử lý */
    public abstract boolean useItem(ItemStack stack, Player player);
    public abstract void useEmpty(Player player, boolean sneaking);
    /** Lấy hết đồ bên trong khi block bị phá. */
    public abstract List<ItemStack> removeContents();

    /** Lưu, đổi trạng thái block và gửi dữ liệu cho client. */
    protected void sync(int look) {
        setChanged();
        if (level != null && !level.isClientSide) {
            BlockState state = getBlockState();
            BlockState next = state.setValue(BeetleBlock.LOOK, look);
            if (next != state) level.setBlock(worldPosition, next, 3);
            level.sendBlockUpdated(worldPosition, state, next, 3);
        }
    }

    protected static void say(Player player, String message) {
        player.sendSystemMessage(Component.literal(message).withStyle(ChatFormatting.YELLOW));
    }

    protected static void consume(ItemStack stack, Player player) {
        if (!player.getAbilities().instabuild) stack.shrink(1);
    }

    protected static void give(Player player, ItemStack stack) {
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }

    @Override
    public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
