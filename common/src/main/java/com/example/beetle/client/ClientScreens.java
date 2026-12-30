package com.example.beetle.client;

import com.example.beetle.core.BeetleData;
import com.example.beetle.item.MeasureToolItem;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

/** Cổng mở màn hình; chỉ được gọi ở phía client. */
public final class ClientScreens {
    private ClientScreens() {}

    public static void openVessel(BlockPos pos) {
        Minecraft.getInstance().setScreen(new VesselScreen(pos));
    }

    public static void openMeasure(BeetleData data, MeasureToolItem.Kind kind) {
        Minecraft.getInstance().setScreen(new MeasureScreen(data, kind));
    }
}
