package com.example.beetle.client;

import com.example.beetle.block.ArenaBlockEntity;
import com.example.beetle.core.BeetleData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

import java.util.List;
import java.util.Locale;

/** Hai con húc nhau trên khúc gỗ; gần cuối con thắng nhấc con thua hất xuống. */
public class ArenaRenderer implements BlockEntityRenderer<ArenaBlockEntity> {
    private static final float TOP = 0.5f;

    public ArenaRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(ArenaBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        List<BeetleData> fighters = be.fighters();
        if (be.getLevel() == null) return;
        float time = (be.getLevel().getGameTime() % 72000L) + partialTick;
        boolean fighting = be.start() >= 0 && be.winner() < 0;
        float progress = fighting ? Math.min(1, (be.getLevel().getGameTime() - be.start() + partialTick)
                / ArenaBlockEntity.BOUT_TICKS) : 0;
        float push = fighting ? (float) Math.sin(time * 0.23) * 0.06f + (float) Math.sin(time * 0.61) * 0.02f : 0;
        for (int i = 0; i < fighters.size(); i++) {
            BeetleData b = fighters.get(i);
            String name = b.species.name().toLowerCase(Locale.ROOT) + (b.sex == BeetleData.Sex.MALE ? "_m" : "_f");
            BeetleRig rig = BeetleRig.get(name);
            float scale = (float) Math.min(0.42, Math.max(0.16, b.sizeMm / 330)) / rig.length();
            boolean lost = be.winner() >= 0 && be.winner() != i;
            float x = (i == 0 ? 0.28f : 0.72f) + push, y = TOP, z = 0.5f;
            float lift = 0;
            if (fighting && progress > 0.75f) { // đòn quyết định: con thắng hất đầu lên
                lift = (float) Math.sin((progress - 0.75f) * 12.5f) * 18;
            }
            if (lost) {
                x = i == 0 ? 0.12f : 0.88f;
                y = 0.04f;
                z = 0.85f;
            } else if (be.winner() >= 0) {
                x = 0.5f;
            }
            pose.pushPose();
            pose.translate(x, y, z);
            pose.mulPose(Axis.YP.rotationDegrees(lost ? 200 : i == 0 ? 90 : -90));
            if (lift != 0) pose.mulPose(Axis.XP.rotationDegrees(-Math.abs(lift)));
            if (lost) pose.mulPose(Axis.ZP.rotationDegrees(25));
            pose.scale(scale, scale, scale);
            rig.render(pose, buffers, light, overlay,
                    new BeetleRig.Anim(time * (fighting ? 4 : 1), fighting ? 1 : 0, time * 0.9f, 0, false,
                            b.species.metallic || b.mutantColor()),
                    BeetleLook.variant(b), BeetleLook.of(b));
            pose.popPose();
        }
    }
}
