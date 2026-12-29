package com.example.beetle.forge;

import com.example.beetle.BeetleContent;
import com.example.beetle.block.BeetleContainerBlockEntity;
import com.example.beetle.client.BeetleBoxRenderer;
import com.example.beetle.client.BeetleEntityRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = BeetleContent.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class BeetleForgeClient {
    private BeetleForgeClient() {}

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.<BeetleContainerBlockEntity>registerBlockEntityRenderer(
                BeetleContent.REARING_BOX_BE.get(), BeetleBoxRenderer::new);
        event.<BeetleContainerBlockEntity>registerBlockEntityRenderer(
                BeetleContent.MATING_BOX_BE.get(), BeetleBoxRenderer::new);
        event.<BeetleContainerBlockEntity>registerBlockEntityRenderer(
                BeetleContent.EGG_BOX_BE.get(), BeetleBoxRenderer::new);
        event.registerEntityRenderer(BeetleContent.BEETLE_ENTITY.get(), BeetleEntityRenderer::new);
    }
}
