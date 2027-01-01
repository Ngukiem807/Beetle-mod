package com.example.beetle.client;

import com.example.beetle.block.SpecimenFrameBlock;
import com.example.beetle.block.SpecimenFrameBlockEntity;
import com.example.beetle.core.BeetleData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Locale;

/** Bọ ghim phẳng trong khung: lưng quay ra, đầu hướng lên, có thể xoè cánh. */
public class SpecimenRenderer implements BlockEntityRenderer<SpecimenFrameBlockEntity> {
    public SpecimenRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(SpecimenFrameBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        BeetleData b = be.specimen();
        BlockState state = be.getBlockState();
        if (b == null || !state.hasProperty(SpecimenFrameBlock.FACING)) return;
        String rigName = b.species.name().toLowerCase(Locale.ROOT) + (b.sex == BeetleData.Sex.MALE ? "_m" : "_f");
        BeetleRig rig = BeetleRig.get(rigName);
        double mm = b.sizeMm > 0 ? b.sizeMm : 40;
        float scale = (float) Math.min(0.72, Math.max(0.28, mm / 190)) / rig.length();
        pose.pushPose();
        pose.translate(0.5f, 0.5f, 0.5f);
        pose.mulPose(Axis.YP.rotationDegrees(180 - state.getValue(SpecimenFrameBlock.FACING).toYRot()));
        pose.translate(0, 0, 0.39f); // sát tấm lưng phía +Z
        pose.mulPose(Axis.XP.rotationDegrees(-90));
        pose.scale(scale, scale, scale);
        rig.render(pose, buffers, light, overlay,
                new BeetleRig.Anim(0, 0, 0, be.spread() ? 1 : 0, false, b.species.metallic || b.mutantColor()),
                BeetleLook.variant(b), BeetleLook.of(b));
        pose.popPose();
    }
}
