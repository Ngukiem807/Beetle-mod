package com.example.beetle.net;

import com.example.beetle.client.ClientScreens;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.BiConsumer;

/** Cửa duy nhất để báo tin cho người chơi. Mỗi loader gán {@link #sender} để gửi gói tin. */
public final class Notify {
    private Notify() {}

    public static final String TITLE = "Trại bọ";
    public static BiConsumer<ServerPlayer, Notice> sender;

    public static void toast(Player player, String line) {
        toast(player, TITLE, line, ItemStack.EMPTY);
    }

    public static void toast(Player player, String title, String line, ItemStack icon) {
        send(player, new Notice(false, title, List.of(line), icon));
    }

    public static void panel(Player player, String title, List<String> lines) {
        panel(player, title, ItemStack.EMPTY, lines);
    }

    public static void panel(Player player, String title, ItemStack icon, List<String> lines) {
        send(player, new Notice(true, title, List.copyOf(lines), icon));
    }

    private static void send(Player player, Notice notice) {
        if (player == null) return;
        if (player.level().isClientSide) ClientScreens.notice(notice);
        else if (player instanceof ServerPlayer server && sender != null) sender.accept(server, notice);
    }
}
