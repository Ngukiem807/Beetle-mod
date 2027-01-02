package com.example.beetle.client;

import com.example.beetle.BeetleContent;
import com.example.beetle.core.BeetleData;
import com.example.beetle.core.L3Phase;
import com.example.beetle.entity.LarvaEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;

import java.util.Locale;

/** Ấu trùng ngoài tự nhiên: bò như sâu đo, khi đào thì chỉ lộ lưng giữa ụ đất. */
public class LarvaEntityRenderer extends EntityRenderer<LarvaEntity> {
    private static final ResourceLocation FALLBACK =
            new ResourceLocation(BeetleContent.ID, "textures/item/beetle/pupa.png");

    public LarvaEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.1f;
    }

    @Override
    public void render(LarvaEntity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light) {
        BeetleData b = entity.larva();
        if (b != null) {
            BeetleRig rig = BeetleRig.get("larva");
            double max = b.sex == BeetleData.Sex.MALE ? b.species.maleMaxW : b.species.femaleMaxW;
            float length = 0.12f + 0.3f * (float) Math.cbrt(Math.min(1.2, b.weight / max));
            float scale = length / rig.length();
            float time = entity.tickCount + partialTick;
            float walk = Math.min(1, entity.walkAnimation.speed(partialTick) * 5);
            boolean burrowed = entity.burrowed();
            String variant = b.l3Phase() == L3Phase.LATE ? "prepupa" : b.stage.name().toLowerCase(Locale.ROOT);
            if (burrowed) { // ụ đất quanh miệng hang
                BeetleBoxRenderer.cube(pose, buffers, Blocks.COARSE_DIRT.defaultBlockState(),
                        -length * 0.45f, 0, -length * 0.45f, length * 0.9f, 0.025f, length * 0.9f,
                        light, OverlayTexture.NO_OVERLAY);
            }
            pose.pushPose();
            if (burrowed) pose.translate(0, -length * 0.16f + (float) Math.sin(time * 0.08) * 0.01f, 0);
            pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot)));
            float molt = MoltAnimation.progress(b, entity.daysSinceSync());
            if (molt >= 0 && b.stage.isFeedingLarva()) {
                MoltAnimation.render(pose, buffers, b, molt, scale, time, light, OverlayTexture.NO_OVERLAY);
            } else {
                pose.scale(scale, scale, scale);
                rig.render(pose, buffers, light,
                        OverlayTexture.pack(OverlayTexture.u(0), OverlayTexture.v(entity.hurtTime > 0)),
                        new BeetleRig.Anim(time, burrowed ? 1 : walk, 0, 0, entity.isDeadOrDying(), false), variant);
            }
            pose.popPose();
        }
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(LarvaEntity entity) { return FALLBACK; }
}
