package com.example.beetle.fabric;

import com.example.beetle.BeetleContent;
import com.example.beetle.block.BeetleContainerBlockEntity;
import com.example.beetle.client.BeetleBoxRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

public class BeetleFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BlockEntityRendererProvider<BeetleContainerBlockEntity> renderer = BeetleBoxRenderer::new;
        BlockEntityRenderers.register(BeetleContent.REARING_BOX_BE.get(), renderer);
        BlockEntityRenderers.register(BeetleContent.MATING_BOX_BE.get(), renderer);
        BlockEntityRenderers.register(BeetleContent.EGG_BOX_BE.get(), renderer);
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(),
                BeetleContent.REARING_BOX.get(), BeetleContent.MATING_BOX.get(), BeetleContent.EGG_BOX.get());
    }
}
