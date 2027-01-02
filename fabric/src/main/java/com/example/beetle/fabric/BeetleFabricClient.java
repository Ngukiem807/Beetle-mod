package com.example.beetle.fabric;

import com.example.beetle.client.MachineRenderers;
import com.example.beetle.BeetleContent;
import com.example.beetle.block.BeetleContainerBlockEntity;
import com.example.beetle.client.BeetleBoxRenderer;
import com.example.beetle.client.BeetleEntityRenderer;
import com.example.beetle.client.IncubatorRenderer;
import com.example.beetle.client.IncubatorScreen;
import com.example.beetle.client.ArenaRenderer;
import com.example.beetle.client.CorpseRenderer;
import com.example.beetle.client.LarvaEntityRenderer;
import com.example.beetle.client.RackRenderer;
import com.example.beetle.client.SpecimenRenderer;
import com.example.beetle.client.ClientScreens;
import com.example.beetle.net.Notice;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.resources.ResourceLocation;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

public class BeetleFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(new ResourceLocation(BeetleContent.ID, "gui"),
                (client, handler, buf, sender) -> {
                    Notice notice = Notice.read(buf);
                    client.execute(() -> ClientScreens.notice(notice));
                });
        BlockEntityRendererProvider<BeetleContainerBlockEntity> renderer = BeetleBoxRenderer::new;
        BlockEntityRenderers.register(BeetleContent.REARING_BOX_BE.get(), renderer);
        BlockEntityRenderers.register(BeetleContent.CELL_BE.get(), renderer);
        BlockEntityRenderers.register(BeetleContent.MATING_BOX_BE.get(), renderer);
        BlockEntityRenderers.register(BeetleContent.EGG_BOX_BE.get(), renderer);
        BlockEntityRenderers.register(BeetleContent.CHAMBER_BE.get(), IncubatorRenderer::new);
        EntityRendererRegistry.register(BeetleContent.BEETLE_ENTITY.get(), BeetleEntityRenderer::new);
        EntityRendererRegistry.register(BeetleContent.LARVA_ENTITY.get(), LarvaEntityRenderer::new);
        BlockEntityRenderers.register(BeetleContent.RACK_BE.get(), RackRenderer::new);
        BlockEntityRenderers.register(BeetleContent.FRAME_BE.get(), SpecimenRenderer::new);
        BlockEntityRenderers.register(BeetleContent.ARENA_BE.get(), ArenaRenderer::new);
        BlockEntityRenderers.register(BeetleContent.CORPSE_BE.get(), CorpseRenderer::new);
        BlockEntityRenderers.register(BeetleContent.ETHANOL_BOX_BE.get(), MachineRenderers.Ethanol::new);
        BlockEntityRenderers.register(BeetleContent.BIO_GEN_BE.get(), MachineRenderers.BioCage::new);
        BlockEntityRenderers.register(BeetleContent.CONDUIT_BE.get(), MachineRenderers.Conduit::new);
        MenuScreens.register(BeetleContent.MINI_MENU.get(), IncubatorScreen::new);
        MenuScreens.register(BeetleContent.STANDARD_MENU.get(), IncubatorScreen::new);
        MenuScreens.register(BeetleContent.LARGE_MENU.get(), IncubatorScreen::new);
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(),
                BeetleContent.JAR_500.get(), BeetleContent.REARING_BOX.get(), BeetleContent.JAR_1400.get(),
                BeetleContent.JAR_3200.get(), BeetleContent.KINSHI_JAR.get(), BeetleContent.KINSHI_JAR_LARGE.get(),
                BeetleContent.CELL.get(), BeetleContent.MATING_BOX.get(), BeetleContent.EGG_BOX.get(),
                BeetleContent.LARGE_EGG_BOX.get(), BeetleContent.MINI_CHAMBER.get(),
                BeetleContent.BREEDING_CHAMBER.get(), BeetleContent.LARGE_CHAMBER.get(),
                BeetleContent.FRUIT_TRAP.get(), BeetleContent.LIGHT_TRAP.get(), BeetleContent.SPECIMEN_FRAME.get(),
                BeetleContent.TREE_SAP.get(), BeetleContent.JAR_5000.get(), BeetleContent.ETHANOL_BOX.get(),
                BeetleContent.TRAP_FRAME.get(), BeetleContent.SUN_SHADE.get(), BeetleContent.BIO_GEN.get());
    }
}
