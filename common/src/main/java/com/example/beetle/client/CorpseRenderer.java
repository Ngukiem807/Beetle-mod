package com.example.beetle.client;

import com.example.beetle.block.CorpseBlockEntity;
import com.example.beetle.core.BeetleData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

import java.util.Locale;

/** Xác nằm ngửa; đang thối thì sạm màu. */
public class CorpseRenderer implements BlockEntityRenderer<CorpseBlockEntity> {
    public CorpseRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(CorpseBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        BeetleData b = be.specimen();
        if (b == null) return;
        boolean larva = !b.stage.isImago();
        String name = larva ? "larva"
                : b.species.name().toLowerCase(Locale.ROOT) + (b.sex == BeetleData.Sex.MALE ? "_m" : "_f");
        BeetleRig rig = BeetleRig.get(name);
        double mm = b.sizeMm > 0 ? b.sizeMm : 35;
        float scale = (float) Math.min(0.6, Math.max(0.2, mm / 220)) / rig.length();
        pose.pushPose();
        pose.translate(0.5f, larva ? 0.04f : scale * 0.3f, 0.5f);
        pose.mulPose(Axis.YP.rotationDegrees(Math.floorMod(b.id.hashCode(), 360)));
        if (!larva) pose.mulPose(Axis.ZP.rotationDegrees(180));
        pose.scale(scale, scale, scale);
        rig.render(pose, buffers, light, overlay,
                new BeetleRig.Anim(0, 0, 0, 0, be.decaying(), false),
                larva ? "l3" : BeetleLook.variant(b), larva ? BeetleLook.PLAIN : BeetleLook.of(b));
        pose.popPose();
    }
}
