package com.example.beetle.client;

import com.example.beetle.net.Notice;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/** Bảng thông tin: tình trạng máy, kết quả quan sát, kính hiển vi... */
public class InfoScreen extends Screen {
    private static final int WIDTH = 250, ROW = 11, VISIBLE = 14;

    private record Row(FormattedCharSequence text, int color, int percent) {}

    private final Notice notice;
    private final List<Row> rows = new ArrayList<>();
    private int scroll;

    public InfoScreen(Notice notice) {
        super(Component.literal(notice.title()));
        this.notice = notice;
    }

    static int colorOf(String line) {
        return line.startsWith("!") ? 0xFFFF8A65 : line.startsWith("+") ? 0xFF9CCC65
                : line.startsWith("#") ? 0xFFFFD27F : 0xFFE8E0D0;
    }

    static String textOf(String line) {
        return line.startsWith("!") || line.startsWith("+") || line.startsWith("#") ? line.substring(1) : line;
    }

    @Override
    public boolean isPauseScreen() { return false; }

    private int visible() { return Math.min(VISIBLE, Math.max(1, rows.size())); }
    private int panelHeight() { return 44 + visible() * ROW; }

    @Override
    protected void init() {
        rows.clear();
        for (String line : notice.lines()) {
            int bar = line.startsWith("%") ? line.indexOf('|') : -1;
            int percent = -1;
            if (bar > 1) {
                try {
                    percent = Integer.parseInt(line.substring(1, bar));
                    line = line.substring(bar + 1);
                } catch (NumberFormatException ignored) {
                    percent = -1;
                }
            }
            int width = percent >= 0 ? 110 : WIDTH - 20;
            for (FormattedCharSequence part : font.split(Component.literal(textOf(line)), width)) {
                rows.add(new Row(part, colorOf(line), percent));
                percent = -1;
            }
        }
        addRenderableWidget(Button.builder(Component.literal("Đóng"), b -> onClose())
                .bounds((width - 60) / 2, (height + panelHeight()) / 2 - 18, 60, 14).build());
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        scroll = Math.max(0, Math.min(Math.max(0, rows.size() - VISIBLE), scroll - (int) Math.signum(amount)));
        return true;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        int h = panelHeight(), x = (width - WIDTH) / 2, y = (height - h) / 2;
        g.fill(x - 2, y - 2, x + WIDTH + 2, y + h + 2, 0xFF8D6E40);
        g.fill(x, y, x + WIDTH, y + h, 0xF4241C14);
        g.fill(x, y, x + WIDTH, y + 18, 0xFF5D4037);
        int left = x + 8;
        if (!notice.icon().isEmpty()) {
            g.renderItem(notice.icon(), x + 3, y + 1);
            left = x + 24;
        }
        g.drawString(font, notice.title(), left, y + 5, 0xFFFFFFFF, false);
        for (int i = 0; i < visible() && scroll + i < rows.size(); i++) {
            Row row = rows.get(scroll + i);
            int line = y + 23 + i * ROW;
            g.drawString(font, row.text(), x + 10, line, row.color(), false);
            if (row.percent() >= 0) {
                int p = Math.min(100, row.percent());
                g.fill(x + 124, line, x + 214, line + 8, 0xFF111111);
                g.fill(x + 124, line, x + 124 + p * 90 / 100, line + 8, p < 25 ? 0xFFFF7043 : 0xFF66BB6A);
                g.drawString(font, p + "%", x + 218, line, 0xFFFFFFFF, false);
            }
        }
        if (rows.size() > VISIBLE) g.drawString(font, "▼ lăn chuột", x + 8, y + h - 14, 0xFF9E9E9E, false);
        super.render(g, mouseX, mouseY, partialTick);
    }
}
