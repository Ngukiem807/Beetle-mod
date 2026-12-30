package com.example.beetle.client;

import com.example.beetle.block.BreedingChamberBlockEntity;
import com.example.beetle.block.IncubatorBlock;
import com.example.beetle.core.BeetleData;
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

import java.util.Locale;

/** Nhìn qua cửa kính: hũ, chai nấm, khay kén thu nhỏ trên từng tầng kệ. */
public class IncubatorRenderer implements BlockEntityRenderer<BreedingChamberBlockEntity> {
    public IncubatorRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(BreedingChamberBlockEntity be, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light, int overlay) {
        IncubatorBlock.Tier tier = be.tier();
        BlockState state = be.getBlockState();
        if (!state.hasProperty(IncubatorBlock.FACING)) return;
        // khoang trong (khối): trái, phải, sàn, trần
        float x0 = tier == IncubatorBlock.Tier.MINI ? 0.25f : tier == IncubatorBlock.Tier.STANDARD ? 0.13f : 0.07f;
        float y0 = tier == IncubatorBlock.Tier.MINI ? 0.09f : 0.08f;
        float y1 = tier == IncubatorBlock.Tier.MINI ? 0.5f : tier == IncubatorBlock.Tier.STANDARD ? 0.8f : 0.85f;
        float width = 1 - 2 * x0;
        float cellW = width / tier.columns, cellH = (y1 - y0) / tier.rows();
        float size = Math.min(cellW, cellH) * 0.82f;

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
            jar(pose, buffers, VesselItem.read(stack), x, y, 0.32f, size, light, overlay);
        }
        pose.popPose();
    }

    private static void jar(PoseStack pose, MultiBufferSource buffers, Vessel v, float x, float y, float z,
                            float size, int light, int overlay) {
        boolean cell = v.kind == Vessel.Kind.CELL;
        float height = cell ? size * 0.35f : size * (v.volumeMl >= 3200 ? 0.95f : v.volumeMl >= 1400 ? 0.9f : 0.75f);
        if (cell) {
            BeetleBoxRenderer.cube(pose, buffers, Blocks.GREEN_TERRACOTTA.defaultBlockState(), x, y, z,
                    size, height, size, light, overlay);
        } else {
            BeetleBoxRenderer.cube(pose, buffers, Blocks.GLASS.defaultBlockState(), x, y, z,
                    size, height, size, light, overlay);
            if (v.hasSubstrate()) {
                BlockState soil = (v.kinshi() ? Blocks.MUSHROOM_STEM : v.food < 0.25 ? Blocks.SOUL_SOIL : Blocks.DIRT)
                        .defaultBlockState();
                BeetleBoxRenderer.cube(pose, buffers, soil, x + size * 0.08f, y + 0.003f, z + size * 0.08f,
                        size * 0.84f, height * (0.3f + 0.4f * (float) v.food), size * 0.84f, light, overlay);
            }
        }
        if (v.beetles.isEmpty()) return;
        BeetleData b = v.beetles.get(0);
        boolean male = b.sex == BeetleData.Sex.MALE;
        String rig = b.stage.isFeedingLarva() || b.stage == com.example.beetle.core.Stage.PREPUPA ? "larva"
                : b.species.name().toLowerCase(Locale.ROOT) + (male ? "_m" : "_f");
        String variant = rig.equals("larva") ? b.stage.name().toLowerCase(Locale.ROOT)
                : b.stage == com.example.beetle.core.Stage.PUPA ? "pupa" : BeetleLook.variant(b);
        if (b.stage == com.example.beetle.core.Stage.EGG) {
            rig = "egg";
            variant = "egg";
        }
        pose.pushPose();
        // nhộng/ấu trùng áp sát thành kính phía trước để nhìn thấy được
        pose.translate(x + size / 2, y + (cell ? height : height * 0.45f), z - 0.012f);
        pose.mulPose(Axis.YP.rotationDegrees(90));
        float scale = size * 0.75f;
        pose.scale(scale, scale, scale);
        BeetleRig.get(rig).render(pose, buffers, light, overlay,
                new BeetleRig.Anim(0, 0, 0, 0, !b.isAlive(), false), variant,
                rig.equals("larva") || rig.equals("egg") ? BeetleLook.PLAIN : BeetleLook.of(b));
        pose.popPose();
    }
}
