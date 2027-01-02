package com.example.beetle.client;

import com.example.beetle.core.BeetleData;
import com.example.beetle.item.MeasureToolItem;
import com.example.beetle.net.Notice;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;

/** Cổng mở màn hình; chỉ được gọi ở phía client. */
public final class ClientScreens {
    private ClientScreens() {}

    public static void openVessel(BlockPos pos) {
        Minecraft.getInstance().setScreen(new VesselScreen(pos));
    }

    public static void openVessel(InteractionHand hand) {
        Minecraft.getInstance().setScreen(new VesselScreen(hand));
    }

    public static void openMeasure(BeetleData data, MeasureToolItem.Kind kind) {
        Minecraft.getInstance().setScreen(new MeasureScreen(data, kind));
    }

    public static void openEncyclopedia(InteractionHand hand) {
        Minecraft.getInstance().setScreen(new EncyclopediaScreen(hand));
    }

    public static void notice(Notice notice) {
        if (notice.panel()) Minecraft.getInstance().setScreen(new InfoScreen(notice));
        else NoticeToast.show(notice);
    }
}
