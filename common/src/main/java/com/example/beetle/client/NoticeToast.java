package com.example.beetle.client;

import com.example.beetle.net.Notice;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Thẻ thông báo góc phải màn hình. Nhiều tin liền nhau gộp chung một thẻ. */
public final class NoticeToast implements Toast {
    private static final Object TOKEN = new Object();
    private static final int WIDTH = 200, SHOW_MS = 4500, MAX_LINES = 7;

    private final List<FormattedCharSequence> lines = new ArrayList<>();
    private final List<Integer> colors = new ArrayList<>();
    private String title;
    private ItemStack icon;
    private boolean changed = true;
    private long since;

    private NoticeToast(Notice notice) { append(notice); }

    static void show(Notice notice) {
        ToastComponent toasts = Minecraft.getInstance().getToasts();
        NoticeToast current = toasts.getToast(NoticeToast.class, TOKEN);
        if (current == null) toasts.addToast(new NoticeToast(notice));
        else current.append(notice);
    }

    private void append(Notice notice) {
        title = notice.title();
        icon = notice.icon();
        Font font = Minecraft.getInstance().font;
        for (String raw : notice.lines()) {
            int color = InfoScreen.colorOf(raw);
            for (FormattedCharSequence part : font.split(Component.literal(InfoScreen.textOf(raw)), WIDTH - 14)) {
                lines.add(part);
                colors.add(color);
            }
        }
        while (lines.size() > MAX_LINES) {
            lines.remove(0);
            colors.remove(0);
        }
        changed = true;
    }

    @Override
    public Object getToken() { return TOKEN; }

    public int width() { return WIDTH; }
    public int height() { return Math.max(32, 22 + lines.size() * 10); }

    @Override
    public Toast.Visibility render(GuiGraphics g, ToastComponent component, long time) {
        if (changed) {
            since = time;
            changed = false;
        }
        Font font = Minecraft.getInstance().font;
        int h = height();
        g.fill(0, 0, WIDTH, h, 0xF0241C14);
        g.fill(0, 0, 3, h, 0xFFC89A2C);
        int x = 8;
        if (!icon.isEmpty()) {
            g.renderItem(icon, 6, 2);
            x = 26;
        }
        g.drawString(font, title, x, 6, 0xFFFFD27F, false);
        for (int i = 0; i < lines.size(); i++) {
            g.drawString(font, lines.get(i), 8, 19 + i * 10, colors.get(i), false);
        }
        return time - since >= SHOW_MS ? Toast.Visibility.HIDE : Toast.Visibility.SHOW;
    }
}
