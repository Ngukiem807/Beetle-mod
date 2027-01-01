package com.example.beetle.client;

import com.example.beetle.block.BreedingChamberBlockEntity;
import com.example.beetle.block.IncubatorBlock;
import com.example.beetle.item.VesselItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** Nhìn qua cửa kính: hũ, chai nấm, khay kén thu nhỏ trên từng tầng kệ. */
public class IncubatorRenderer implements BlockEntityRenderer<BreedingChamberBlockEntity> {
    public IncubatorRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(BreedingChamberBlockEntity be, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light, int overlay) {
        IncubatorBlock.Tier tier = be.tier();
        BlockState state = be.getBlockState();
        if (!state.hasProperty(IncubatorBlock.FACING)) return;
        float x0 = tier == IncubatorBlock.Tier.MINI ? 0.25f : 0.08f;
        float y0 = 0.09f;
        float y1 = tier == IncubatorBlock.Tier.MINI ? 0.5f : tier == IncubatorBlock.Tier.STANDARD ? 0.9f : 0.85f;
        float width = 1 - 2 * x0;
        float cellW = width / tier.columns, cellH = (y1 - y0) / tier.rows();
        float size = Math.min(cellW, cellH) * 0.8f;
        float time = be.getLevel() == null ? 0 : (be.getLevel().getGameTime() % 72000L) + partialTick;

        pose.pushPose();
        pose.translate(0.5f, 0, 0.5f);
        pose.mulPose(Axis.YP.rotationDegrees(180 - state.getValue(IncubatorBlock.FACING).toYRot()));
        pose.translate(-0.5f, 0, -0.5f);
        for (int i = 0; i < tier.jarSlots; i++) {
            ItemStack stack = be.getItem(i);
            if (!(stack.getItem() instanceof VesselItem)) continue;
            int row = i / tier.columns, col = i % tier.columns;
            // hàng 0 ở tầng trên cùng, mặt trước hướng -Z
            float x = x0 + col * cellW + (cellW - size) / 2;
            float y = y1 - (row + 1) * cellH;
            RackRenderer.jar(pose, buffers, VesselItem.read(stack), x, y, 0.3f, size, time + i * 97, light, overlay);
        }
        pose.popPose();
    }
}
