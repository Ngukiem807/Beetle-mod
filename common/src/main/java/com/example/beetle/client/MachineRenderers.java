package com.example.beetle.client;

import com.example.beetle.block.ConduitBlockEntity;
import com.example.beetle.block.EthanolBoxBlockEntity;
import com.example.beetle.block.GeneratorBlockEntity;
import com.example.beetle.core.BeetleData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Locale;

/** Renderer cho hộp ngâm cồn, lồng phát điện và tường luồn dây. */
public final class MachineRenderers {
    private MachineRenderers() {}

    /** Vẽ một con bọ sao cho thân dài cỡ {@code size} khối, tại gốc toạ độ hiện tại. */
    private static void specimen(PoseStack pose, MultiBufferSource buffers, BeetleData b, float size, float time,
                                 float walk, int light, int overlay) {
        boolean adult = b.stage.isImago();
        String rig = adult ? b.species.name().toLowerCase(Locale.ROOT) + (b.sex == BeetleData.Sex.MALE ? "_m" : "_f")
                : "larva";
        String variant = adult ? BeetleLook.variant(b) : "l3";
        BeetleRig model = BeetleRig.get(rig);
        float scale = size / Math.max(0.2f, model.length());
        pose.scale(scale, scale, scale);
        model.render(pose, buffers, light, overlay,
                new BeetleRig.Anim(time, walk, time * 0.25f, 0, false, false), variant,
                adult ? BeetleLook.of(b) : BeetleLook.PLAIN);
    }

    public static class Ethanol implements BlockEntityRenderer<EthanolBoxBlockEntity> {
        public Ethanol(BlockEntityRendererProvider.Context context) {}

        @Override
        public void render(EthanolBoxBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers,
                           int light, int overlay) {
            float time = be.getLevel() == null ? 0 : (be.getLevel().getGameTime() % 72000L) + partialTick;
            for (int i = 0; i < be.specimens().size(); i++) {
                pose.pushPose();
                float bob = (float) Math.sin(time * 0.04 + i * 1.7) * 0.015f;
                pose.translate(i % 2 == 0 ? 0.33f : 0.67f, (i < 2 ? 0.16f : 0.46f) + bob, 0.5f);
                pose.mulPose(Axis.XP.rotationDegrees(-70)); // thả nghiêng trong cồn
                specimen(pose, buffers, be.specimens().get(i), 0.24f, 0, 0, light, overlay);
                pose.popPose();
            }
        }
    }

    public static class BioCage implements BlockEntityRenderer<GeneratorBlockEntity> {
        public BioCage(BlockEntityRendererProvider.Context context) {}

        @Override
        public void render(GeneratorBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers,
                           int light, int overlay) {
            BeetleData b = be.beetle();
            if (b == null) return;
            float time = be.getLevel() == null ? 0 : (be.getLevel().getGameTime() % 72000L) + partialTick;
            pose.pushPose();
            pose.translate(0.5f, 0.2f, 0.5f);
            pose.mulPose(Axis.YP.rotationDegrees(time * 1.5f % 360));
            specimen(pose, buffers, b, 0.42f, time, b.isAlive() ? 0.6f : 0, light, overlay);
            pose.popPose();
        }
    }

    public static class Conduit implements BlockEntityRenderer<ConduitBlockEntity> {
        public Conduit(BlockEntityRendererProvider.Context context) {}

        @Override
        public void render(ConduitBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers,
                           int light, int overlay) {
            BlockState mimic = be.mimicState();
            if (mimic != null) BeetleBoxRenderer.cube(pose, buffers, mimic, 0, 0, 0, 1, 1, 1, light, overlay);
        }
    }
}
