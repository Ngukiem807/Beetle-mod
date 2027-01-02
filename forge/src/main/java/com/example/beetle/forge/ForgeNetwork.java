package com.example.beetle.forge;

import com.example.beetle.BeetleContent;
import com.example.beetle.client.ClientScreens;
import com.example.beetle.net.Notice;
import com.example.beetle.net.Notify;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** Gói tin thông báo GUI (server gửi cho client). */
final class ForgeNetwork {
    private ForgeNetwork() {}

    private static final String VERSION = "1";

    static void register() {
        SimpleChannel channel = NetworkRegistry.newSimpleChannel(new ResourceLocation(BeetleContent.ID, "gui"),
                () -> VERSION, VERSION::equals, VERSION::equals);
        channel.registerMessage(0, Notice.class, Notice::write, Notice::read, (notice, context) -> {
            context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> ClientScreens.notice(notice)));
            context.get().setPacketHandled(true);
        });
        Notify.sender = (player, notice) -> channel.send(PacketDistributor.PLAYER.with(() -> player), notice);
    }
}
