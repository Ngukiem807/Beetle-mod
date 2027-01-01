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

    /** 10 ngày Minecraft tính ra ngày sinh học. */
    public static final double SKIP_DAYS = 10 * BioTime.BIO_DAYS_PER_MC_DAY;

    private boolean pickedUp;

    protected BeetleBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public abstract void serverTick();
    /** @return true nếu item đã được xử lý */
    public abstract boolean useItem(ItemStack stack, Player player);
    public abstract void useEmpty(Player player, boolean sneaking);
    /** Lấy hết đồ bên trong khi block bị phá. */
    public abstract List<ItemStack> removeContents();

    /** Lấy một sinh vật ra bằng xẻng hoặc vợt. */
    public void takeOut(Player player, boolean withNet) {}

    // ---------- Block <-> Item ----------

    /** Có thể nhấc nguyên khối kèm dữ liệu hay không. */
    public boolean portable() { return false; }
    /** Có gì đáng lưu vào item không (hộp rỗng thì xếp chồng được). */
    protected boolean hasContent() { return false; }
    public void onRoughBreak() {}
    /** Cập nhật hình dạng block theo dữ liệu vừa nạp. */
    public void refresh() {}
    /** Đồng hồ thử nghiệm. @param care tự giữ ẩm và thay mùn trong lúc tua */
    public void skip(double bioDays, boolean care) {}

    public ItemStack toItem() {
        ItemStack stack = new ItemStack(getBlockState().getBlock());
        if (hasContent()) {
            CompoundTag data = saveWithoutMetadata();
            data.remove("LastTime"); // không tính bù thời gian nằm trong túi
            data.remove("AirTemp");
            stack.addTagElement("BlockEntityTag", data);
        }
        return stack;
    }

    public void markPickedUp() { pickedUp = true; }
    public boolean pickedUp() { return pickedUp; }

    // ---------- Đồng bộ ----------

    /** Thuộc tính blockstate riêng của lớp con. */
    protected BlockState decorate(BlockState state) { return state; }

    /** Lưu, đổi trạng thái block và gửi dữ liệu cho client. */
    protected void sync(int look) {
        setChanged();
        if (level != null && !level.isClientSide) {
            BlockState state = getBlockState();
            BlockState next = decorate(state.setValue(BeetleBlock.LOOK, look));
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
