package com.example.beetle.forge;

import com.example.beetle.BeetleContent;
import com.example.beetle.block.BeetleContainerBlockEntity;
import com.example.beetle.client.BeetleBoxRenderer;
import com.example.beetle.client.BeetleEntityRenderer;
import com.example.beetle.client.IncubatorRenderer;
import com.example.beetle.client.IncubatorScreen;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = BeetleContent.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class BeetleForgeClient {
    private BeetleForgeClient() {}

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.<BeetleContainerBlockEntity>registerBlockEntityRenderer(
                BeetleContent.REARING_BOX_BE.get(), BeetleBoxRenderer::new);
        event.<BeetleContainerBlockEntity>registerBlockEntityRenderer(
                BeetleContent.CELL_BE.get(), BeetleBoxRenderer::new);
        event.<BeetleContainerBlockEntity>registerBlockEntityRenderer(
                BeetleContent.MATING_BOX_BE.get(), BeetleBoxRenderer::new);
        event.<BeetleContainerBlockEntity>registerBlockEntityRenderer(
                BeetleContent.EGG_BOX_BE.get(), BeetleBoxRenderer::new);
        event.registerBlockEntityRenderer(BeetleContent.CHAMBER_BE.get(), IncubatorRenderer::new);
        event.registerEntityRenderer(BeetleContent.BEETLE_ENTITY.get(), BeetleEntityRenderer::new);
    }

    @SubscribeEvent
    public static void screens(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(BeetleContent.MINI_MENU.get(), IncubatorScreen::new);
            MenuScreens.register(BeetleContent.STANDARD_MENU.get(), IncubatorScreen::new);
            MenuScreens.register(BeetleContent.LARGE_MENU.get(), IncubatorScreen::new);
        });
    }
}
