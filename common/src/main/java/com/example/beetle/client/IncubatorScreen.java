package com.example.beetle.client;

import com.example.beetle.core.Vessel;
import com.example.beetle.item.VesselItem;
import com.example.beetle.menu.IncubatorMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Sơ đồ tầng kệ của tủ mát, nút chỉnh nhiệt, ô cấp ẩm. Vẽ bằng khối màu, không cần texture. */
public class IncubatorScreen extends AbstractContainerScreen<IncubatorMenu> {
    public IncubatorScreen(IncubatorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageHeight = IncubatorMenu.inventoryTop(menu.tier) + 82;
        this.inventoryLabelY = IncubatorMenu.inventoryTop(menu.tier) - 11;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(Button.builder(Component.literal("-"), b -> click(0))
                .bounds(leftPos + 106, topPos + 30, 30, 14).build());
        addRenderableWidget(Button.builder(Component.literal("+"), b -> click(1))
                .bounds(leftPos + 140, topPos + 30, 30, 14).build());
    }

    private void click(int button) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFFC6C6C6);
        g.fill(leftPos + 4, topPos + 16, leftPos + 102, topPos + 20 + menu.tier.rows() * 22, 0xFF263238);
        for (int row = 0; row < menu.tier.rows(); row++) { // thanh kệ
            int y = topPos + 37 + row * 22;
            g.fill(leftPos + 4, y, leftPos + 102, y + 2, 0xFF90A4AE);
        }
        int index = 0;
        for (Slot slot : menu.slots) {
            int x = leftPos + slot.x, y = topPos + slot.y;
            g.fill(x - 1, y - 1, x + 17, y + 17, 0xFF555555);
            g.fill(x, y, x + 16, y + 16, 0xFF8B8B8B);
            if (index++ < menu.tier.jarSlots && slot.getItem().getItem() instanceof VesselItem) {
                Vessel v = VesselItem.read(slot.getItem()); // vạch xanh lá: thức ăn, xanh dương: ẩm
                if (v.hasSubstrate()) g.fill(x, y + 17, x + (int) (16 * v.food), y + 19,
                        v.food < 0.3 ? 0xFFFF7043 : 0xFF66BB6A);
                g.fill(x, y + 19, x + (int) (16 * v.humidity / 100), y + 21,
                        v.humidity < 55 || v.humidity > 78 ? 0xFFEF5350 : 0xFF42A5F5);
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 6, 5, 0x303030, false);
        if (menu.data.get(6) > 1) g.drawString(font, "Hệ " + menu.data.get(6) + " tủ", 106, 100, 0x0D47A1, false);
        g.drawString(font, "Đặt " + menu.data.get(0) + "°C", 106, 19, 0x303030, false);
        g.drawString(font, "Ẩm " + menu.data.get(1) + "%", 106, 47, 0x303030, false);
        boolean on = menu.data.get(4) == 1;
        g.drawString(font, on ? "Đang chạy" : "Hết đá/điện", 106, 57, on ? 0x1B5E20 : 0xB71C1C, false);
        g.drawString(font, menu.data.get(2) + " ph | ngoài " + menu.data.get(5) + "°", 106, 68, 0x303030, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
    }
}
