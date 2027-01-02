package com.example.beetle.client;

import com.example.beetle.BeetleContent;
import com.example.beetle.block.BeetleContainerBlockEntity;
import com.example.beetle.block.JarBlock;
import com.example.beetle.block.PupalCellBlockEntity;
import com.example.beetle.block.RearingBoxBlockEntity;
import com.example.beetle.core.BeetleData;
import com.example.beetle.core.L3Phase;
import com.example.beetle.core.Species;
import com.example.beetle.core.Stage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Locale;

/** Vẽ lớp mùn, đường hầm, kén và bọ bên trong hộp trong suốt. Chỉ chạy ở client. */
public class BeetleBoxRenderer implements BlockEntityRenderer<BeetleContainerBlockEntity> {
    private static final float[][] SLOTS = {{0.3f, 0.3f}, {0.7f, 0.7f}, {0.7f, 0.3f}, {0.3f, 0.7f}};

    public BeetleBoxRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(BeetleContainerBlockEntity be, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light, int overlay) {
        float[] inner = be.getBlockState().getBlock() instanceof JarBlock jar ? jar.inner() : null;
        boolean tray = be instanceof PupalCellBlockEntity;
        float top = tray ? 2.2f / 16 : be.soilHeight();
        if (inner != null && be instanceof RearingBoxBlockEntity jar) { // hũ: mùn có đường hầm
            float now = be.getLevel() == null ? 0 : (be.getLevel().getGameTime() % 72000L) + partialTick;
            JarRenderer.draw(pose, buffers, jar.vessel(), inner[0] / 16 + 0.005f, 0.07f, inner[1] / 16 + 0.005f,
                    (inner[2] - inner[0]) / 16 - 0.01f, (inner[4] - 1.5f) / 16, (inner[3] - inner[1]) / 16 - 0.01f,
                    now, light, overlay);
            return;
        }
        BlockState soil = be.soilState();
        if (soil != null) {
            if (inner == null) {
                cube(pose, buffers, soil, 0.06f, 0.01f, 0.06f, 0.88f, top, 0.88f, light, overlay);
            } else {
                cube(pose, buffers, soil, inner[0] / 16 + 0.005f, 0.07f, inner[1] / 16 + 0.005f,
                        (inner[2] - inner[0]) / 16 - 0.01f, Math.max(0.02f, top - 0.07f),
                        (inner[3] - inner[1]) / 16 - 0.01f, light, overlay);
            }
        }
        if (be.hasWood()) {
            BlockState wood = BeetleContent.ROTTEN_WOOD.get().defaultBlockState();
            cube(pose, buffers, wood, 0.15f, top - 0.1f, 0.35f, 0.7f, 0.2f, 0.25f, light, overlay);
        }
        List<BeetleData> list = be.beetles();
        float time = be.getLevel() == null ? 0 : (be.getLevel().getGameTime() % 72000L) + partialTick;
        boolean single = inner != null || tray;
        for (int i = 0; i < Math.min(list.size(), 16); i++) {
            BeetleData b = list.get(i);
            // hũ và khay: một con ở giữa; hộp: 4 con đầu vào 4 góc, còn lại (trứng) xếp lưới
            float x = single ? 0.5f : i < 4 ? SLOTS[i][0] : 0.18f + (i % 4) * 0.21f;
            float z = single ? 0.5f : i < 4 ? SLOTS[i][1] : 0.18f + ((i / 4) - 1) * 0.3f;
            float y = top + 0.01f;
            if (!single && b.stage.isFeedingLarva()) tunnel(pose, buffers, x, top, z, light, overlay);
            if (!tray && (b.stage == Stage.PREPUPA || b.stage == Stage.PUPA)) {
                cell(pose, buffers, b, x, top, z, light, overlay);
            }
            if (!tray && (b.stage == Stage.TENERAL || b.stage == Stage.DORMANT)) y -= 0.03f;
            float room = inner == null ? 1 : Math.min(1.15f, (inner[2] - inner[0]) / 9);
            beetle(b, time, x, y, z, room, !single, pose, buffers, light, overlay);
        }
    }

    private static void beetle(BeetleData b, float time, float x, float y, float z, float room, boolean roam,
                               PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Species s = b.species;
        boolean male = b.sex == BeetleData.Sex.MALE;
        boolean alive = b.isAlive();
        int hash = b.id.hashCode();
        float phase = Math.floorMod(hash, 628) / 100f;
        float heading = Math.floorMod(hash, 360);
        float walk = 0, gait = 0, open = 0, scale;
        String rig = s.name().toLowerCase(Locale.ROOT) + (male ? "_m" : "_f");
        String variant;
        BeetleLook look = BeetleLook.PLAIN;
        boolean metallic = false;

        switch (b.stage) {
            case EGG -> {
                rig = "egg";
                variant = "egg";
                scale = 0.35f;
            }
            case L1, L2, L3, PREPUPA -> {
                rig = "larva";
                // L3 mạt kỳ ngả vàng kem như tiền nhộng
                variant = b.l3Phase() == L3Phase.LATE ? "prepupa" : b.stage.name().toLowerCase(Locale.ROOT);
                double max = male ? s.maleMaxW : s.femaleMaxW;
                scale = (0.2f + 0.36f * (float) Math.cbrt(Math.min(1.3, b.weight / max))) * room;
                walk = !alive || b.shockDays > 0 ? 0 : b.stage == Stage.PREPUPA ? 0.2f : 1;
                if (roam) walk *= 0.7f;
                else heading += time * 0.15f; // xoay nhẹ trong hũ
            }
            default -> {
                double max = male ? s.maleMaxMm : s.femaleMaxMm;
                double mm = b.sizeMm > 0 ? b.sizeMm : max * 0.7; // nhộng chưa có số đo
                scale = (0.2f + 0.18f * (float) Math.min(1, mm / 180)) * room;
                if (b.stage == Stage.PUPA) {
                    variant = "pupa";
                } else {
                    variant = BeetleLook.variant(b);
                    look = BeetleLook.of(b);
                    metallic = s.metallic || b.mutantColor();
                    if (alive && b.stage == Stage.ADULT && roam) { // ngủ đông nằm yên; trưởng thành bò vòng nhỏ
                        double theta = 0.025 * (time + Math.sin(0.04 * time + phase) / 0.04) + phase;
                        x += (float) (0.05 * Math.cos(theta));
                        z += (float) (0.05 * Math.sin(theta));
                        heading = (float) -Math.toDegrees(theta);
                        walk = (float) (1 + Math.cos(0.04 * time + phase)) / 2;
                        gait = (float) (theta * 24);
                        open = (float) Math.max(0, (Math.sin(time * 0.011 + phase) - 0.97) / 0.03);
                    }
                }
            }
        }

        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(Axis.YP.rotationDegrees(heading));
        if (!alive) { // nằm ngửa
            pose.translate(0, scale * 0.3f, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(180));
        }
        // Dorcus titanus hoá nhộng đứng, các loài khác nằm ngang
        if (b.stage == Stage.PUPA && s == Species.TITANUS) {
            pose.translate(0, scale * 0.45f, 0);
            pose.mulPose(Axis.XP.rotationDegrees(-90));
        }
        float molt = MoltAnimation.progress(b);
        if (molt >= 0) {
            MoltAnimation.render(pose, buffers, b, molt, scale, time, light, overlay);
        } else {
            MoltAnimation.twitch(pose, b, time);
            pose.scale(scale, scale, scale);
            BeetleRig.get(rig).render(pose, buffers, light, overlay,
                    new BeetleRig.Anim(time, walk, gait, open, !alive, metallic), variant, look);
        }
        pose.popPose();
    }

    private static void tunnel(PoseStack pose, MultiBufferSource buffers, float x, float top, float z,
                               int light, int overlay) {
        BlockState dark = Blocks.BROWN_CONCRETE_POWDER.defaultBlockState();
        for (int k = 1; k <= 3; k++) {
            cube(pose, buffers, dark, x - 0.04f - 0.05f * k, top - 0.02f * k, z + 0.03f * k,
                    0.09f, 0.025f, 0.09f, light, overlay);
        }
    }

    /** Kén: thành thấp bao quanh nhộng. Kén sập thì thiếu thành, kén nhân tạo màu xanh (mút cắm hoa). */
    private static void cell(PoseStack pose, MultiBufferSource buffers, BeetleData b, float x, float top, float z,
                             int light, int overlay) {
        BlockState wall = (b.artificialCell ? Blocks.GREEN_TERRACOTTA : Blocks.PACKED_MUD).defaultBlockState();
        boolean broken = b.cellBroken && !b.artificialCell;
        cube(pose, buffers, wall, x - 0.2f, top, z - 0.2f, 0.4f, 0.16f, 0.04f, light, overlay);
        cube(pose, buffers, wall, x - 0.2f, top, z - 0.16f, 0.04f, 0.16f, 0.32f, light, overlay);
        if (!broken) {
            cube(pose, buffers, wall, x - 0.2f, top, z + 0.16f, 0.4f, 0.08f, 0.04f, light, overlay);
            cube(pose, buffers, wall, x + 0.16f, top, z - 0.16f, 0.04f, 0.08f, 0.32f, light, overlay);
        }
    }

    static void cube(PoseStack pose, MultiBufferSource buffers, BlockState state,
                     float x, float y, float z, float sx, float sy, float sz, int light, int overlay) {
        pose.pushPose();
        pose.translate(x, y, z);
        pose.scale(sx, sy, sz);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, pose, buffers, light, overlay);
        pose.popPose();
    }
}
