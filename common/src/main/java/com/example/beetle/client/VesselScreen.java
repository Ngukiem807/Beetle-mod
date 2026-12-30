package com.example.beetle.client;

import com.example.beetle.block.RearingBoxBlockEntity;
import com.example.beetle.core.BeetleData;
import com.example.beetle.core.Vessel;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/** Bảng theo dõi hũ nuôi: mùn, thức ăn, độ ẩm, ấu trùng. */
public class VesselScreen extends Screen {
    private final BlockPos pos;

    public VesselScreen(BlockPos pos) {
        super(Component.literal("Hũ nuôi"));
        this.pos = pos;
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        if (minecraft == null || minecraft.level == null
                || !(minecraft.level.getBlockEntity(pos) instanceof RearingBoxBlockEntity jar)) {
            onClose();
            return;
        }
        Vessel v = jar.vessel();
        int w = 200, h = 150, x = (width - w) / 2, y = (height - h) / 2;
        g.fill(x, y, x + w, y + h, 0xF0252018);
        g.fill(x, y, x + w, y + 14, 0xFF6B4A24);
        text(g, String.format(Locale.ROOT, "Hũ %d ml | %s", v.volumeMl, v.substrate.label), x + 6, y + 3, 0xFFFFFF);
        bar(g, x + 6, y + 20, "Thức ăn", v.food, 0xFF8BC34A);
        bar(g, x + 6, y + 34, "Độ ẩm", v.humidity / 100, v.humidity > 82 || v.humidity < 55 ? 0xFFE57373 : 0xFF4FC3F7);
        String flags = (v.acclimated ? "Đã cấy vi sinh  " : "") + (v.mites ? "CÓ MẠT  " : "")
                + (v.locked ? "Có vật liệu giữ ẩm  " : "") + (v.kinshi() && !v.holeCarved ? "Chưa khoét lỗ" : "");
        text(g, String.format(Locale.ROOT, "Nhiệt độ %.1f°C", Math.max(jar.airTemp(), v.substrateTemp)),
                x + 6, y + 50, 0xFFD7B377);
        text(g, flags, x + 6, y + 62, 0xFFBDBDBD);
        int line = y + 78;
        if (v.beetles.isEmpty()) {
            text(g, "Chưa có ấu trùng", x + 6, line, 0xFF9E9E9E);
        }
        for (BeetleData b : v.beetles) {
            text(g, b.species.vi, x + 6, line, 0xFFFFE0A3);
            text(g, b.stageLabel(), x + 6, line + 12, 0xFFFFFFFF);
            text(g, b.stage.isFeedingLarva()
                    ? String.format(Locale.ROOT, "Cân nặng (ước qua thành hũ) ~%.0f g", b.weight)
                    : "Sức khoẻ " + (int) b.health, x + 6, line + 24, 0xFFFFFFFF);
            if (b.shockDays > 0) text(g, "SỐC VI SINH: bỏ ăn", x + 6, line + 36, 0xFFFF7043);
            else if (!b.isAlive()) text(g, b.deathCause, x + 6, line + 36, 0xFFFF7043);
            else if (jar.weightLog().size() > 1) {
                int last = jar.weightLog().get(jar.weightLog().size() - 1);
                int before = jar.weightLog().get(jar.weightLog().size() - 2);
                text(g, String.format(Locale.ROOT, "25 ngày gần nhất: %+.1f g", (last - before) / 10.0),
                        x + 6, line + 36, 0xFFB0BEC5);
            }
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void text(GuiGraphics g, String s, int x, int y, int color) {
        g.drawString(font, s, x, y, color, false);
    }

    private void bar(GuiGraphics g, int x, int y, String label, double value, int color) {
        text(g, label, x, y, 0xFFFFFFFF);
        g.fill(x + 56, y, x + 176, y + 8, 0xFF111111);
        g.fill(x + 56, y, x + 56 + (int) (120 * Math.max(0, Math.min(1, value))), y + 8, color);
    }
}
