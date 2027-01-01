package com.example.beetle.client;

import com.example.beetle.block.RackBlock;
import com.example.beetle.block.RackBlockEntity;
import com.example.beetle.core.Vessel;
import com.example.beetle.item.VesselItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Hũ xếp trên kệ: 2 tầng, mỗi tầng 3 hũ, quay mặt ra trước. */
public class RackRenderer implements BlockEntityRenderer<RackBlockEntity> {
    public RackRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(RackBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        BlockState state = be.getBlockState();
        if (!state.hasProperty(RackBlock.FACING)) return;
        float time = be.getLevel() == null ? 0 : (be.getLevel().getGameTime() % 72000L) + partialTick;
        pose.pushPose();
        pose.translate(0.5f, 0, 0.5f);
        pose.mulPose(Axis.YP.rotationDegrees(180 - state.getValue(RackBlock.FACING).toYRot()));
        pose.translate(-0.5f, 0, -0.5f);
        for (int i = 0; i < RackBlockEntity.SLOTS; i++) {
            ItemStack stack = be.jar(i);
            if (!(stack.getItem() instanceof VesselItem)) continue;
            Vessel v = VesselItem.read(stack);
            float x = 0.04f + (i % 3) * 0.32f, y = i < 3 ? 0.565f : 0.065f, z = 0.2f;
            jar(pose, buffers, v, x, y, z, 0.28f, time + i * 97, light, overlay);
        }
        pose.popPose();
    }

    /** Một hũ thu nhỏ: vỏ kính, nắp, ruột. Dùng chung cho kệ và tủ mát. */
    static void jar(PoseStack pose, MultiBufferSource buffers, Vessel v, float x, float y, float z, float size,
                    float time, int light, int overlay) {
        boolean cell = v.kind == Vessel.Kind.CELL;
        float height = size * (cell ? 0.35f : v.volumeMl >= 3200 ? 0.95f : v.volumeMl >= 1400 ? 1.3f
                : v.volumeMl >= 800 ? 1.15f : 0.9f);
        height = Math.min(height, 0.4f);
        if (cell) {
            BeetleBoxRenderer.cube(pose, buffers, Blocks.LIME_CONCRETE_POWDER.defaultBlockState(), x, y, z,
                    size, height * 0.6f, size, light, overlay);
        } else {
            JarRenderer.draw(pose, buffers, v, x + size * 0.06f, y + 0.005f, z + size * 0.06f,
                    size * 0.88f, height * 0.85f, size * 0.88f, time, light, overlay);
            BeetleBoxRenderer.cube(pose, buffers, Blocks.GLASS.defaultBlockState(), x, y, z, size, height, size,
                    light, overlay);
            BeetleBoxRenderer.cube(pose, buffers, Blocks.WHITE_CONCRETE.defaultBlockState(), x - 0.005f,
                    y + height, z - 0.005f, size + 0.01f, 0.025f, size + 0.01f, light, overlay);
            return;
        }
        JarRenderer.draw(pose, buffers, v, x, y + 0.005f, z, size, height, size, time, light, overlay);
    }
}
