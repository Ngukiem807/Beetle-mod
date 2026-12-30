package com.example.beetle.client;

import com.example.beetle.BeetleContent;
import com.example.beetle.core.Deformity;
import com.example.beetle.core.Genome;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Model khối dựng từ assets/.../rigs/*.json (sinh bởi tools/gen.py), cùng hình và texture với model item,
 * chia khớp để chuyển động. Đầu hướng +Z, chân chạm y = 0, 1 đơn vị = 20 pixel model.
 */
public final class BeetleRig {
    /**
     * @param time tick (kèm partialTick)
     * @param walk biên độ bò 0..1
     * @param gait pha bước chân (radian)
     * @param open độ mở cánh 0..1
     */
    public record Anim(float time, float walk, float gait, float open, boolean dead, boolean metallic) {}

    private record Part(String group, int index, float px, float py, float pz, float[][] boxes) {}

    private static final Map<String, BeetleRig> CACHE = new HashMap<>();

    private final Map<String, ResourceLocation[]> skins = new HashMap<>();
    private final List<Part> parts = new ArrayList<>();
    private final List<Part> pupa = new ArrayList<>();
    private float length = -1;
    private static final ResourceLocation WHITE =
            new ResourceLocation(BeetleContent.ID, "textures/item/beetle/white.png");

    public static BeetleRig get(String name) {
        return CACHE.computeIfAbsent(name, BeetleRig::load);
    }

    private static BeetleRig load(String name) {
        BeetleRig rig = new BeetleRig();
        ResourceLocation id = new ResourceLocation(BeetleContent.ID, "rigs/" + name + ".json");
        try (Reader reader = Minecraft.getInstance().getResourceManager().getResourceOrThrow(id).openAsReader()) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject("t").entrySet()) {
                JsonArray list = entry.getValue().getAsJsonArray();
                ResourceLocation[] skin = new ResourceLocation[list.size()];
                for (int i = 0; i < skin.length; i++) skin[i] = new ResourceLocation(list.get(i).getAsString());
                rig.skins.put(entry.getKey(), skin);
            }
            read(root.getAsJsonArray("p"), rig.parts);
            if (root.has("pp")) read(root.getAsJsonArray("pp"), rig.pupa);
        } catch (Exception e) {
            System.err.println("[beetlebreeding] Không đọc được model " + id + ": " + e);
        }
        return rig;
    }

    private static void read(JsonArray json, List<Part> out) {
        for (JsonElement element : json) {
            JsonObject o = element.getAsJsonObject();
            JsonArray pivot = o.getAsJsonArray("pv");
            JsonArray list = o.getAsJsonArray("b");
            float[][] boxes = new float[list.size()][8];
            for (int b = 0; b < list.size(); b++) {
                JsonArray values = list.get(b).getAsJsonArray();
                for (int i = 0; i < 8; i++) boxes[b][i] = values.get(i).getAsFloat();
            }
            out.add(new Part(o.get("g").getAsString(), o.get("i").getAsInt(),
                    pivot.get(0).getAsFloat(), pivot.get(1).getAsFloat(), pivot.get(2).getAsFloat(), boxes));
        }
    }

    /** @param variant adult, teneral, mutant, pupa, egg, l1, l2, l3, prepupa */
    public void render(PoseStack pose, MultiBufferSource buffers, int light, int overlay, Anim anim, String variant) {
        render(pose, buffers, light, overlay, anim, variant, BeetleLook.PLAIN);
    }

    /** Chiều dài model (đầu sừng tới đuôi), đơn vị khối ở scale 1. */
    public float length() {
        if (length < 0) {
            float lo = Float.MAX_VALUE, hi = -Float.MAX_VALUE;
            for (Part part : parts) {
                if (part.group.equals("leg") || part.group.equals("wing") || part.group.equals("eye")) continue;
                for (float[] box : part.boxes) {
                    lo = Math.min(lo, box[2]);
                    hi = Math.max(hi, box[5]);
                }
            }
            length = hi > lo ? hi - lo : 1;
        }
        return length;
    }

    public void render(PoseStack pose, MultiBufferSource buffers, int light, int overlay, Anim anim, String variant,
                       BeetleLook look) {
        ResourceLocation[] skin = skins.get(variant);
        if (skin == null) return;
        for (Part part : variant.equals("pupa") ? pupa : parts) {
            if (part.group.equals("wing") && anim.open() <= 0) continue;
            draw(pose, buffers, part, skin, anim, look, light, overlay, 0, 0);
            // Đột biến chẻ ngọn: thêm một nhánh sừng/kìm thứ hai
            if (look.shape() == Genome.Horn.SPLIT && part.group.equals("horn")) {
                draw(pose, buffers, part, skin, anim, look, light, overlay, 0, 14);
                draw(pose, buffers, part, skin, anim, look, light, overlay, 0, -14);
            } else if (look.shape() == Genome.Horn.SPLIT && part.group.equals("mand")) {
                draw(pose, buffers, part, skin, anim, look, light, overlay, -18, 0);
            }
        }
    }

    private void draw(PoseStack pose, MultiBufferSource buffers, Part part, ResourceLocation[] skin, Anim anim,
                      BeetleLook look, int light, int overlay, float forkX, float forkY) {
        boolean eye = part.group.equals("eye");
        pose.pushPose();
        pose.translate(part.px, part.py, part.pz);
        animate(pose, part, anim, look);
        rx(pose, forkX);
        ry(pose, forkY);
        deform(pose, part, look);
        pose.translate(-part.px, -part.py, -part.pz);
        for (float[] box : part.boxes) {
            VertexConsumer out = buffers.getBuffer(
                    RenderType.entityCutoutNoCull(eye ? WHITE : skin[(int) box[6]]));
            float shade = anim.dead() ? 0.6f
                    : anim.metallic() ? 0.86f + 0.14f * (float) Math.sin(anim.time() * 0.07 + box[2] * 9 + box[0] * 5)
                    : 1f;
            float r = eye ? look.eye().r : look.r(), g = eye ? look.eye().g : look.g(),
                    b = eye ? look.eye().b : look.b();
            box(out, pose.last().pose(), pose.last().normal(), box,
                    Math.min(1, shade * r), Math.min(1, shade * g), Math.min(1, shade * b), light, overlay);
        }
        pose.popPose();
    }

    /** Dáng sừng/kìm theo gene và biến dạng do dị tật. */
    private static void deform(PoseStack pose, Part p, BeetleLook look) {
        Genome.Horn shape = look.shape();
        Deformity bad = look.deformity();
        switch (p.group) {
            case "horn" -> {
                float len = look.weapon(), thick = (float) Math.sqrt(len);
                pose.scale(thick * (shape == Genome.Horn.WIDE ? 1.45f : 1), thick, len);
                if (shape == Genome.Horn.HOOKED) rx(pose, 16);
                if (bad == Deformity.CURVED_HORN) ry(pose, 22);
            }
            case "mand" -> {
                int side = p.index == 0 ? -1 : 1;
                float len = look.weapon();
                if (bad == Deformity.ASYMMETRIC_MANDIBLE && p.index == 0) len *= 0.6f;
                if (shape == Genome.Horn.WIDE) ry(pose, side * 14);
                if (shape == Genome.Horn.HOOKED) ry(pose, -side * 14);
                if (bad == Deformity.CURVED_HORN) rx(pose, 15);
                pose.scale((float) Math.sqrt(len), 1, len);
            }
            case "ely" -> {
                if (bad == Deformity.WRINKLED_ELYTRA) {
                    rz(pose, p.index == 0 ? 5 : -4);
                    pose.scale(0.95f, 0.86f, 0.93f);
                }
            }
            default -> { }
        }
    }

    private static void box(VertexConsumer out, Matrix4f m, Matrix3f n, float[] b, float cr, float cg, float cb,
                            int light, int overlay) {
        float[] shade = {cr, cg, cb};
        float x0 = b[0], y0 = b[1], z0 = b[2], x1 = b[3], y1 = b[4], z1 = b[5], uo = b[7];
        // texture 16 pixel phủ 16 pixel model (0,8 đơn vị)
        float dx = (x1 - x0) * 1.25f, dy = (y1 - y0) * 1.25f, dz = (z1 - z0) * 1.25f;
        quad(out, m, n, new float[]{x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0}, uo, dx, dz, 0, 1, 0, shade, light, overlay);
        quad(out, m, n, new float[]{x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1}, uo, dx, dz, 0, -1, 0, shade, light, overlay);
        quad(out, m, n, new float[]{x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0}, uo, dx, dy, 0, 0, -1, shade, light, overlay);
        quad(out, m, n, new float[]{x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1}, uo, dx, dy, 0, 0, 1, shade, light, overlay);
        quad(out, m, n, new float[]{x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1}, 0, dz, dy, -1, 0, 0, shade, light, overlay);
        quad(out, m, n, new float[]{x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0}, 0, dz, dy, 1, 0, 0, shade, light, overlay);
    }

    private static void quad(VertexConsumer out, Matrix4f m, Matrix3f n, float[] p, float u0, float u, float v,
                             float nx, float ny, float nz, float[] c, int light, int overlay) {
        for (int k = 0; k < 4; k++) {
            out.vertex(m, p[k * 3], p[k * 3 + 1], p[k * 3 + 2])
                    .color(c[0], c[1], c[2], 1f)
                    .uv(k < 2 ? u0 : u0 + u, k == 1 || k == 2 ? v : 0)
                    .overlayCoords(overlay)
                    .uv2(light)
                    .normal(n, nx, ny, nz)
                    .endVertex();
        }
    }

    private static void animate(PoseStack pose, Part p, Anim a, BeetleLook look) {
        float t = a.time();
        int i = p.index;
        switch (p.group) {
            case "leg" -> {
                int pair = i / 2, side = i % 2 == 0 ? -1 : 1;
                if (a.dead()) {
                    rz(pose, -side * 35);
                } else {
                    // kiểu bước "ba chân": trái trước + phải giữa + trái sau đi cùng nhịp
                    double phase = a.gait() + ((pair + i % 2) % 2 == 0 ? 0 : Math.PI);
                    ry(pose, (float) (-side * Math.sin(phase) * 20 * a.walk()));
                    rz(pose, (float) (side * Math.max(0, Math.cos(phase)) * 14 * a.walk()));
                }
            }
            case "mand" -> {
                if (!a.dead()) {
                    double snap = Math.pow(Math.max(0, Math.sin(t * 0.045)), 4);
                    ry(pose, (float) ((i == 0 ? -1 : 1) * snap * 14));
                }
            }
            case "ely" -> {
                if (a.open() > 0 && !look.closedElytra()) { // bọ hoa bay mà vẫn khép cánh cứng
                    ry(pose, (i == 0 ? 1 : -1) * a.open() * 30);
                    rx(pose, a.open() * 40);
                }
            }
            case "wing" -> {
                int side = i == 0 ? -1 : 1;
                ry(pose, -side * 55 * a.open());
                rz(pose, (float) (side * Math.sin(t * 3) * 25 * a.open()));
            }
            case "seg" -> { // ấu trùng: sóng co bóp chạy dọc thân
                if (!a.dead()) {
                    float wave = (float) Math.sin(t * 0.12 - i * 0.7);
                    // cong chữ C và nhấp đầu gặm mùn
                    pose.translate(0.012f * (i - 3) * (i - 3) * a.walk(), Math.max(0, wave) * 0.035f * a.walk(), 0);
                    if (i == 0) pose.translate(0, (float) Math.abs(Math.sin(t * 0.45)) * -0.03f * a.walk(), 0);
                    float s = 1 + 0.05f * wave * a.walk();
                    pose.scale(s, s, s);
                }
            }
            default -> { }
        }
    }

    private static void rx(PoseStack pose, float deg) { pose.mulPose(Axis.XP.rotationDegrees(deg)); }
    private static void ry(PoseStack pose, float deg) { pose.mulPose(Axis.YP.rotationDegrees(deg)); }
    private static void rz(PoseStack pose, float deg) { pose.mulPose(Axis.ZP.rotationDegrees(deg)); }
}
