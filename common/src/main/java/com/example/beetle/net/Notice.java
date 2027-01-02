package com.example.beetle.net;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Một thông báo dạng GUI gửi cho người chơi (thẻ nổi hoặc bảng), thay cho chữ trên khung chat.
 * Đầu dòng: "#" tiêu đề, "!" cảnh báo, "+" tin tốt, "%63|Nhãn" thanh tiến độ.
 */
public record Notice(boolean panel, String title, List<String> lines, ItemStack icon) {
    public void write(FriendlyByteBuf buf) {
        buf.writeBoolean(panel);
        buf.writeUtf(title);
        buf.writeVarInt(lines.size());
        for (String line : lines) buf.writeUtf(line);
        buf.writeItem(icon);
    }

    public static Notice read(FriendlyByteBuf buf) {
        boolean panel = buf.readBoolean();
        String title = buf.readUtf();
        int count = Math.min(128, buf.readVarInt());
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < count; i++) lines.add(buf.readUtf());
        return new Notice(panel, title, lines, buf.readItem());
    }
}
