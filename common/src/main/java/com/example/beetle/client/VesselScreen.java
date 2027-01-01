package com.example.beetle.client;

import com.example.beetle.block.BeetleContainerBlockEntity;
import com.example.beetle.block.RearingBoxBlockEntity;
import com.example.beetle.core.BeetleData;
import com.example.beetle.core.Vessel;
import com.example.beetle.item.VesselItem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Locale;

/** Bảng theo dõi hũ, hộp, khay (đặt ngoài hoặc đang cầm): thức ăn, độ ẩm bằng số và lời nhắc. */
public class VesselScreen extends Screen {
    private final BlockPos pos;
    private final InteractionHand hand;

    public VesselScreen(BlockPos pos) { this(pos, null); }
    public VesselScreen(InteractionHand hand) { this(null, hand); }

    private VesselScreen(BlockPos pos, InteractionHand hand) {
        super(Component.literal("Hộp nuôi"));
        this.pos = pos;
        this.hand = hand;
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        if (minecraft == null || minecraft.level == null || minecraft.player == null) return;
        Vessel v = null;
        BeetleContainerBlockEntity box = null;
        if (pos != null) {
            if (minecraft.level.getBlockEntity(pos) instanceof BeetleContainerBlockEntity be) {
                box = be;
                if (be instanceof RearingBoxBlockEntity jar) v = jar.vessel();
            }
        } else {
            ItemStack stack = minecraft.player.getItemInHand(hand);
            if (stack.getItem() instanceof VesselItem) v = VesselItem.read(stack);
        }
        if (v == null && box == null) {
            onClose();
            return;
        }
        int w = 230, h = 176, x = (width - w) / 2, y = (height - h) / 2;
        g.fill(x, y, x + w, y + h, 0xF0252018);
        g.fill(x, y, x + w, y + 14, 0xFF6B4A24);
        text(g, v == null ? "Hộp nuôi" : v.kind == Vessel.Kind.CELL ? "Khay kén"
                : String.format(Locale.ROOT, "Hũ %d ml | %s", v.volumeMl, v.substrate.label), x + 6, y + 3, -1);
        int line = y + 20;
        double humidity = v != null ? v.humidity : box.humidity();
        if (v != null && v.kind != Vessel.Kind.CELL && v.hasSubstrate()) {
            bar(g, x + 6, line, "Thức ăn", v.food * 100, v.food < 0.3 ? 0xFFFF8A65 : 0xFF8BC34A);
            text(g, v.food < 0.3 ? "→ Nên thay mùn ngay" : v.food < 0.5 ? "→ Chuẩn bị mùn mới" : "→ Còn đủ ăn",
                    x + 62, line + 11, v.food < 0.3 ? 0xFFFF8A65 : 0xFFBDBDBD);
            line += 26;
        }
        bar(g, x + 6, line, "Độ ẩm", humidity, humidity > 78 || humidity < 55 ? 0xFFE57373 : 0xFF4FC3F7);
        text(g, humidity < 55 ? "→ Cần cấp ẩm" : humidity > 78 ? "→ Quá ẩm, thấm bớt (dễ có mạt)" : "→ Vừa (55-78%)",
                x + 62, line + 11, humidity > 78 || humidity < 55 ? 0xFFE57373 : 0xFFBDBDBD);
        line += 26;
        if (v != null) {
            String flags = (v.acclimated ? "Đã cấy vi sinh  " : "") + (v.mites ? "CÓ MẠT  " : "")
                    + (v.locked ? "Có giữ ẩm  " : "") + (v.kinshi() && !v.holeCarved ? "Chưa khoét lỗ" : "");
            if (!flags.isEmpty()) {
                text(g, flags, x + 6, line, 0xFFFFCC80);
                line += 12;
            }
        }
        List<BeetleData> list = v != null ? v.beetles : box.beetles();
        if (list.isEmpty()) text(g, "Chưa có gì bên trong", x + 6, line, 0xFF9E9E9E);
        int shown = 0, eggs = 0;
        for (BeetleData b : list) {
            if (b.stage.ordinal() == 0) {
                eggs++;
                continue;
            }
            if (shown++ >= 4) continue;
            String extra = !b.isAlive() ? " | đã chết" : b.shockDays > 0 ? " | SỐC VI SINH"
                    : b.stage.isFeedingLarva() ? String.format(Locale.ROOT, " | ~%.1f g", b.weight) : "";
            text(g, b.species.vi, x + 6, line, 0xFFFFE0A3);
            text(g, b.stageLabel() + extra, x + 12, line + 10, -1);
            line += 22;
        }
        if (eggs > 0) text(g, "Trứng: " + eggs, x + 6, line, -1);
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void text(GuiGraphics g, String s, int x, int y, int color) {
        g.drawString(font, s, x, y, color, false);
    }

    private void bar(GuiGraphics g, int x, int y, String label, double percent, int color) {
        text(g, label, x, y, -1);
        g.fill(x + 56, y, x + 176, y + 8, 0xFF111111);
        g.fill(x + 56, y, x + 56 + (int) (1.2 * Math.max(0, Math.min(100, percent))), y + 8, color);
        text(g, String.format(Locale.ROOT, "%.0f%%", percent), x + 182, y, -1);
    }
}
