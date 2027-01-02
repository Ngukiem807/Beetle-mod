package com.example.beetle.client;

import com.example.beetle.core.Stage;
import com.example.beetle.BeetleContent;
import com.example.beetle.core.BeetleData;
import com.example.beetle.entity.BeetleEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;

/** Vẽ bọ ngoài thế giới bằng cùng rig khối hộp với bọ trong hộp nuôi. */
public class BeetleEntityRenderer extends EntityRenderer<BeetleEntity> {
    private static final ResourceLocation FALLBACK =
            new ResourceLocation(BeetleContent.ID, "textures/item/beetle/pupa.png");

    public BeetleEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.15f;
    }

    @Override
    public void render(BeetleEntity entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        BeetleData b = entity.beetle();
        if (b != null) {
            boolean male = b.sex == BeetleData.Sex.MALE;
            String rig = b.species.name().toLowerCase(Locale.ROOT) + (male ? "_m" : "_f");
            boolean mutant = b.mutantColor();
            String variant = BeetleLook.variant(b);
            BeetleLook look = BeetleLook.of(b);
            double mm = b.sizeMm > 0 ? b.sizeMm : 40;
            // Tỉ lệ thật giữa các con: 180 mm dài đúng 1 khối
            float scale = (float) Math.max(0.14, mm / 180) / BeetleRig.get(rig).length();

            boolean climbing = entity.isClimbing();
            float open = entity.isFlying() || !entity.onGround() && !climbing && !entity.isInWater() ? 1 : 0;
            float walk = Math.min(1, entity.walkAnimation.speed(partialTick) * 4);
            float gait = entity.walkAnimation.position(partialTick) * 2.5f;

            pose.pushPose();
            float bodyYaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
            Player carrier = entity.carrier();
            if (carrier != null) { // bám khít theo người cõng, không giật theo tick
                float carrierYaw = Mth.rotLerp(partialTick, carrier.yBodyRotO, carrier.yBodyRot);
                float age = entity.clingAge() + partialTick;
                Vec3 offset = entity.clingOffset(age, carrierYaw, carrier.getBbHeight() / 1.8f);
                pose.translate(
                        Mth.lerp(partialTick, carrier.xOld, carrier.getX()) + offset.x
                                - Mth.lerp(partialTick, entity.xOld, entity.getX()),
                        Mth.lerp(partialTick, carrier.yOld, carrier.getY()) + offset.y
                                - Mth.lerp(partialTick, entity.yOld, entity.getY()),
                        Mth.lerp(partialTick, carrier.zOld, carrier.getZ()) + offset.z
                                - Mth.lerp(partialTick, entity.zOld, entity.getZ()));
                climbing = entity.clingUpright(age);
                bodyYaw = climbing ? carrierYaw + 180 : carrierYaw;
                open = 0;
                walk = 0.7f;
                gait = age * 0.8f;
            }
            pose.mulPose(Axis.YP.rotationDegrees(-bodyYaw));
            if (climbing) { // đầu hướng lên, bụng áp vào thân cây hoặc người
                if (carrier == null) pose.translate(0, entity.getBbHeight() * 0.5, entity.getBbWidth() * 0.5);
                pose.mulPose(Axis.XP.rotationDegrees(-90));
            }
            float molt = b.stage == Stage.TENERAL ? MoltAnimation.progress(b, entity.daysSinceSync()) : -1;
            if (molt >= 0) {
                MoltAnimation.render(pose, buffers, b, molt, scale, entity.tickCount + partialTick, light,
                        OverlayTexture.NO_OVERLAY);
                pose.popPose();
                super.render(entity, yaw, partialTick, pose, buffers, light);
                return;
            }
            pose.scale(scale, scale, scale);
            float time = entity.isSnapping() ? (entity.tickCount + partialTick) * 12 : entity.tickCount + partialTick;
            BeetleRig.get(rig).render(pose, buffers, light,
                    OverlayTexture.pack(OverlayTexture.u(0), OverlayTexture.v(entity.hurtTime > 0)),
                    new BeetleRig.Anim(time, walk, gait, open,
                            entity.isDeadOrDying(), b.species.metallic || mutant),
                    variant, look);
            pose.popPose();
        }
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(BeetleEntity entity) {
        return FALLBACK;
    }
}
