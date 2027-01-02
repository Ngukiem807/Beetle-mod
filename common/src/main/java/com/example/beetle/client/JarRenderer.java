package com.example.beetle.client;

import com.example.beetle.core.BeetleData;
import com.example.beetle.core.Burrow;
import com.example.beetle.core.L3Phase;
import com.example.beetle.core.Stage;
import com.example.beetle.core.Vessel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Ruột hũ nuôi: lớp mùn là lưới khối nhỏ, đục rỗng theo đường ấu trùng đã đi nên nhìn qua vách kính
 * thấy đường hầm; tiền nhộng/nhộng nằm trong buồng kén đáy hũ.
 */
final class JarRenderer {
    private JarRenderer() {}

    private static final int NX = 8, NY = 7, NZ = 8, TRAIL = 18;
    private static final double TRAIL_STEP = 14;

    private static ResourceLocation texture(Vessel v) {
        String name = v.kinshi() ? (v.food < 0.15 ? "soul_soil" : "mushroom_stem")
                : v.substrate == Vessel.Substrate.CONIFER ? "podzol_top"
                : v.food < 0.25 ? "soul_soil"
                : v.substrate == Vessel.Substrate.FRESH ? "coarse_dirt"
                : v.humidity < 55 ? "coarse_dirt" : v.humidity > 75 ? "mud"
                : v.substrate == Vessel.Substrate.SUPER_FLAKE ? "rooted_dirt" : "dirt";
        return new ResourceLocation("textures/block/" + name + ".png");
    }

    /**
     * Vẽ trong hộp [x, x+w] x [y, y+h] x [z, z+d] (đơn vị khối).
     * @param h chiều cao tối đa của lớp mùn
     */
    static void draw(PoseStack pose, MultiBufferSource buffers, Vessel v, float x, float y, float z,
                     float w, float h, float d, float time, int light, int overlay) {
        BeetleData b = v.beetles.isEmpty() ? null : v.beetles.get(0);
        if (v.kind == Vessel.Kind.CELL) {
            if (b != null) critter(pose, buffers, b, x + w / 2, y + h * 0.25f, z + d / 2, w * 0.8f, 90, time,
                    light, overlay);
            return;
        }
        float top = v.hasSubstrate() ? h * (0.5f + 0.5f * (float) v.food) : 0;
        List<float[]> holes = new ArrayList<>(); // {x, y, z, rx, ry, rz} theo tỉ lệ 0..1
        float cx = 0.5f, cy = 1.02f, cz = 0.5f, heading = 90;
        if (b != null && top > 0 && b.isAlive()) {
            if (b.stage.isFeedingLarva()) {
                int seed = b.id.hashCode();
                double speed = b.shockDays > 0 ? 0.15 : b.l3Phase() == L3Phase.LATE ? 0.35 : 1;
                double t = time * speed;
                float radius = b.stage == Stage.L1 ? 0.10f : b.stage == Stage.L2 ? 0.13f : 0.17f;
                for (int k = 0; k < TRAIL; k++) {
                    double[] p = Burrow.path(seed, t - k * TRAIL_STEP);
                    float r = radius * (1 - k * 0.022f);
                    holes.add(new float[]{(float) p[0], (float) p[1], (float) p[2], r, r * 0.85f, r});
                }
                double[] now = Burrow.path(seed, t), next = Burrow.path(seed, t + 6);
                cx = (float) now[0];
                cy = (float) now[1];
                cz = (float) now[2];
                heading = (float) Math.toDegrees(Math.atan2(next[0] - now[0], next[2] - now[2]));
            } else if (b.stage == Stage.EGG) {
                cx = 0.5f;
                cy = 0.6f;
                cz = 0.12f;
                holes.add(new float[]{cx, cy, cz, 0.1f, 0.1f, 0.12f});
            } else { // tiền nhộng trở đi: buồng kén sát vách trước đáy hũ
                cx = 0.5f;
                cy = 0.24f;
                cz = 0.18f;
                holes.add(new float[]{cx, cy, cz, 0.30f, 0.23f, 0.24f});
            }
        }
        if (top > 0) mesh(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(texture(v))), x, y, z, w, top, d,
                holes, light, overlay);
        if (b != null) {
            float py = b.isAlive() && top > 0 ? y + cy * top - w * 0.06f : y + top + 0.01f;
            critter(pose, buffers, b, x + cx * w, py, z + cz * d, w, heading, time, light, overlay);
        }
    }

    private static void critter(PoseStack pose, MultiBufferSource buffers, BeetleData b, float x, float y, float z,
                                float width, float heading, float time, int light, int overlay) {
        boolean male = b.sex == BeetleData.Sex.MALE;
        String rig, variant;
        BeetleLook look = BeetleLook.PLAIN;
        float size;
        boolean moving = b.isAlive() && b.shockDays <= 0;
        if (b.stage == Stage.EGG) {
            rig = "egg";
            variant = "egg";
            size = 0.12f;
        } else if (b.stage.isFeedingLarva() || b.stage == Stage.PREPUPA) {
            rig = "larva";
            variant = b.l3Phase() == L3Phase.LATE ? "prepupa" : b.stage.name().toLowerCase(Locale.ROOT);
            double max = male ? b.species.maleMaxW : b.species.femaleMaxW;
            size = 0.22f + 0.28f * (float) Math.cbrt(Math.min(1.3, b.weight / max));
            moving &= b.stage != Stage.PREPUPA;
        } else {
            rig = b.species.name().toLowerCase(Locale.ROOT) + (male ? "_m" : "_f");
            variant = b.stage == Stage.PUPA ? "pupa" : BeetleLook.variant(b);
            if (b.stage != Stage.PUPA) look = BeetleLook.of(b);
            size = 0.45f;
            moving = false;
        }
        BeetleRig model = BeetleRig.get(rig);
        float scale = width * size / Math.max(0.3f, model.length()) * 1.3f;
        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(Axis.YP.rotationDegrees(heading));
        if (!b.isAlive()) {
            pose.translate(0, scale * 0.3f, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(180));
        }
        float molt = MoltAnimation.progress(b);
        if (molt >= 0) {
            MoltAnimation.render(pose, buffers, b, molt, scale, time, light, overlay);
        } else {
            MoltAnimation.twitch(pose, b, time);
            pose.scale(scale, scale, scale);
            model.render(pose, buffers, light, overlay,
                    new BeetleRig.Anim(time, moving ? 1 : 0, 0, 0, !b.isAlive(), false), variant, look);
        }
        pose.popPose();
    }

    private static void mesh(PoseStack pose, VertexConsumer out, float x, float y, float z, float w, float h,
                             float d, List<float[]> holes, int light, int overlay) {
        boolean[] empty = new boolean[NX * NY * NZ];
        for (int i = 0; i < NX; i++) {
            for (int j = 0; j < NY; j++) {
                for (int k = 0; k < NZ; k++) {
                    float px = (i + 0.5f) / NX, py = (j + 0.5f) / NY, pz = (k + 0.5f) / NZ;
                    for (float[] o : holes) {
                        float a = (px - o[0]) / o[3], b = (py - o[1]) / o[4], c = (pz - o[2]) / o[5];
                        if (a * a + b * b + c * c <= 1) {
                            empty[(i * NY + j) * NZ + k] = true;
                            break;
                        }
                    }
                }
            }
        }
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        for (int i = 0; i < NX; i++) {
            for (int j = 0; j < NY; j++) {
                for (int k = 0; k < NZ; k++) {
                    if (empty[(i * NY + j) * NZ + k]) continue;
                    float u0 = (float) i / NX, u1 = (float) (i + 1) / NX;
                    float v0 = (float) j / NY, v1 = (float) (j + 1) / NY;
                    float w0 = (float) k / NZ, w1 = (float) (k + 1) / NZ;
                    float ax = x + u0 * w, bx = x + u1 * w, ay = y + v0 * h, by = y + v1 * h;
                    float az = z + w0 * d, bz = z + w1 * d;
                    for (int face = 0; face < 6; face++) {
                        int ni = i + (face == 0 ? -1 : face == 1 ? 1 : 0);
                        int nj = j + (face == 2 ? -1 : face == 3 ? 1 : 0);
                        int nk = k + (face == 4 ? -1 : face == 5 ? 1 : 0);
                        boolean outside = ni < 0 || nj < 0 || nk < 0 || ni >= NX || nj >= NY || nk >= NZ;
                        if (!outside && !empty[(ni * NY + nj) * NZ + nk]) continue;
                        // vách trong đường hầm tối hơn mặt ngoài
                        float shade = !outside ? 0.45f : face == 3 ? 1f : face == 2 ? 0.6f : 0.82f;
                        float[][] q = switch (face) {
                            case 0 -> new float[][]{{ax, ay, az, w0, v0}, {ax, ay, bz, w1, v0}, {ax, by, bz, w1, v1}, {ax, by, az, w0, v1}};
                            case 1 -> new float[][]{{bx, ay, bz, w1, v0}, {bx, ay, az, w0, v0}, {bx, by, az, w0, v1}, {bx, by, bz, w1, v1}};
                            case 2 -> new float[][]{{ax, ay, az, u0, w0}, {bx, ay, az, u1, w0}, {bx, ay, bz, u1, w1}, {ax, ay, bz, u0, w1}};
                            case 3 -> new float[][]{{ax, by, bz, u0, w1}, {bx, by, bz, u1, w1}, {bx, by, az, u1, w0}, {ax, by, az, u0, w0}};
                            case 4 -> new float[][]{{bx, ay, az, u1, v0}, {ax, ay, az, u0, v0}, {ax, by, az, u0, v1}, {bx, by, az, u1, v1}};
                            default -> new float[][]{{ax, ay, bz, u0, v0}, {bx, ay, bz, u1, v0}, {bx, by, bz, u1, v1}, {ax, by, bz, u0, v1}};
                        };
                        float nx = face == 0 ? -1 : face == 1 ? 1 : 0;
                        float ny = face == 2 ? -1 : face == 3 ? 1 : 0;
                        float nz = face == 4 ? -1 : face == 5 ? 1 : 0;
                        for (float[] p : q) {
                            out.vertex(m, p[0], p[1], p[2]).color(shade, shade, shade, 1f).uv(p[3], p[4])
                                    .overlayCoords(overlay).uv2(light).normal(n, nx, ny, nz).endVertex();
                        }
                    }
                }
            }
        }
    }
}
