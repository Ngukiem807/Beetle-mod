package com.example.beetle.client;

import com.example.beetle.core.Mutation;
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
                if (part.group.equals("leg") || part.group.equals("wing") || part.group.equals("eye")
                        || part.group.equals("ant")) continue;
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
        if (look.mutation() != Mutation.NONE && !variant.equals("pupa") && !variant.equals("teneral")) {
            decorate(pose, buffers, look.mutation(), anim.time(), light, overlay);
        }
    }

    private float[] bounds; // x0, x1, đỉnh lưng, z đuôi, z đầu ngực

    private float[] bounds() {
        if (bounds == null) {
            float[] b = {9, -9, -9, 9, -9};
            for (Part part : parts) {
                if (!part.group.equals("ely") && !part.group.equals("body")) continue;
                for (float[] box : part.boxes) {
                    b[0] = Math.min(b[0], box[0]);
                    b[1] = Math.max(b[1], box[3]);
                    if (part.group.equals("ely")) b[2] = Math.max(b[2], box[4]);
                    b[3] = Math.min(b[3], box[2]);
                    b[4] = Math.max(b[4], box[5]);
                }
            }
            bounds = b[2] > -9 ? b : new float[]{-0.2f, 0.2f, 0.25f, -0.3f, 0.2f};
        }
        return bounds;
    }

    private static final ResourceLocation[] MUTANT_SKINS = new ResourceLocation[Mutation.values().length];

    private static ResourceLocation mutantSkin(Mutation m) {
        int i = m.ordinal();
        if (MUTANT_SKINS[i] == null) {
            MUTANT_SKINS[i] = new ResourceLocation(BeetleContent.ID,
                    "textures/item/mutant/" + m.name().toLowerCase(java.util.Locale.ROOT) + ".png");
        }
        return MUTANT_SKINS[i];
    }

    /** Phụ kiện riêng của từng dòng đột biến: giáp, lõi điện, gai băng, tinh thể, vương miện... */
    private void decorate(PoseStack pose, MultiBufferSource buffers, Mutation m, float t, int light, int overlay) {
        float[] b = bounds();
        float x0 = b[0], x1 = b[1], y = b[2], z0 = b[3], w = x1 - x0, cx = (x0 + x1) / 2;
        float len = (b[4] - z0) * 0.72f; // phần lưng, không tính đầu
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(mutantSkin(m)));
        int glow = m.glow ? 0xF000F0 : light;
        Matrix4f mat = pose.last().pose();
        Matrix3f normal = pose.last().normal();
        switch (m) {
            case IRON -> {
                for (float side : new float[]{x0 + 0.005f, x1 - 0.035f}) {
                    cube(out, mat, normal, side, y - 0.03f, z0 + 0.04f, 0.03f, 0.045f, len * 0.8f, 0.8f, glow, overlay);
                }
                for (int k = 0; k < 4; k++) {
                    cube(out, mat, normal, cx - 0.09f + (k % 2) * 0.15f, y, z0 + 0.08f + (k / 2) * len * 0.45f,
                            0.03f, 0.025f, 0.03f, 1f, glow, overlay);
                }
                cube(out, mat, normal, cx - w * 0.28f, y + 0.005f, z0 + len * 0.86f, w * 0.56f, 0.03f, 0.07f, 0.9f, glow, overlay);
            }
            case ENERGY -> {
                for (int k = 0; k < 3; k++) {
                    float s = 0.045f + 0.02f * (float) Math.sin(t * 0.3f + k * 2);
                    cube(out, mat, normal, cx - s / 2, y, z0 + len * (0.18f + 0.3f * k), s, s, s, 1f, glow, overlay);
                }
                for (float side : new float[]{x0 + 0.02f, x1 - 0.04f}) {
                    cube(out, mat, normal, side, y, z0 + len * 0.95f, 0.02f, 0.1f + 0.02f * (float) Math.sin(t * 0.8f), 0.02f,
                            1f, glow, overlay);
                }
            }
            case EMBER -> {
                for (int k = 0; k < 5; k++) {
                    float h = 0.025f + 0.04f * Math.abs((float) Math.sin(t * 0.25f + k * 1.7f));
                    cube(out, mat, normal, x0 + w * (0.15f + 0.17f * k), y - 0.005f, z0 + len * ((k * 37 % 10) / 11f),
                            0.035f, h, 0.035f, 1f, glow, overlay);
                }
            }
            case FROST, CRYSTAL -> {
                int n = m == Mutation.FROST ? 5 : 4;
                for (int k = 0; k < n; k++) {
                    float h = 0.06f + 0.035f * ((k * 3) % 4);
                    float px = x0 + w * (k % 2 == 0 ? 0.22f : 0.66f), pz = z0 + len * (k + 0.5f) / (n + 0.5f);
                    cube(out, mat, normal, px, y - 0.01f, pz, 0.05f, h * 0.6f, 0.05f, 0.85f, glow, overlay);
                    cube(out, mat, normal, px + 0.012f, y + h * 0.55f, pz + 0.012f, 0.026f, h * 0.55f, 0.026f, 1f, glow, overlay);
                }
            }
            case GOLDEN -> {
                float cz = z0 + len * 0.9f;
                cube(out, mat, normal, cx - 0.08f, y, cz, 0.16f, 0.03f, 0.05f, 0.85f, glow, overlay);
                for (int k = 0; k < 3; k++) {
                    cube(out, mat, normal, cx - 0.08f + 0.065f * k, y + 0.03f, cz + 0.01f, 0.03f,
                            k == 1 ? 0.07f : 0.045f, 0.03f, 1f, glow, overlay);
                }
            }
            case PHANTOM -> {
                for (int k = 0; k < 3; k++) {
                    double a = t * 0.08 + k * 2.094;
                    cube(out, mat, normal, cx + (float) Math.cos(a) * w * 0.75f, y + 0.04f + 0.03f * (float) Math.sin(a * 2),
                            z0 + len * 0.5f + (float) Math.sin(a) * len * 0.6f, 0.035f, 0.035f, 0.035f, 0.9f, 0xF000F0, overlay);
                }
            }
            case NONE -> { }
        }
    }

    private static void cube(VertexConsumer out, Matrix4f m, Matrix3f n, float x, float y, float z,
                             float sx, float sy, float sz, float shade, int light, int overlay) {
        box(out, m, n, new float[]{x, y, z, x + sx, y + sy, z + sz, 0, 0}, shade, shade, shade, light, overlay);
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
        Mutation mutation = look.mutation();
        for (float[] box : part.boxes) {
            int layer = (int) box[6];
            // Iron/Golden/Crystal/Phantom phủ toàn thân; các dòng khác phủ lưng và ngực
            boolean coated = !eye && mutation != Mutation.NONE && skin.length > 1 && (layer == 0 || mutation == Mutation.IRON
                    || mutation == Mutation.GOLDEN || mutation == Mutation.CRYSTAL || mutation == Mutation.PHANTOM);
            int boxLight = coated && mutation.glow && layer == 0 ? 0xF000F0 : light;
            VertexConsumer out = buffers.getBuffer(
                    RenderType.entityCutoutNoCull(eye ? WHITE : coated ? mutantSkin(mutation) : skin[layer]));
            float shade = anim.dead() ? 0.6f
                    : anim.metallic() ? 0.86f + 0.14f * (float) Math.sin(anim.time() * 0.07 + box[2] * 9 + box[0] * 5)
                    : 1f;
            float r = eye ? look.eye().r : look.r(), g = eye ? look.eye().g : look.g(),
                    b = eye ? look.eye().b : look.b();
            if (coated) r = g = b = 1;
            box(out, pose.last().pose(), pose.last().normal(), box,
                    Math.min(1, shade * r), Math.min(1, shade * g), Math.min(1, shade * b), boxLight, overlay);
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
            case "ant" -> { // râu ve vẩy đánh hơi
                if (!a.dead()) {
                    ry(pose, (float) (Math.sin(t * 0.17 + i * 2.1) * 9));
                    rx(pose, (float) (Math.sin(t * 0.23 + i) * 6));
                }
            }
            default -> { }
        }
    }

    private static void rx(PoseStack pose, float deg) { pose.mulPose(Axis.XP.rotationDegrees(deg)); }
    private static void ry(PoseStack pose, float deg) { pose.mulPose(Axis.YP.rotationDegrees(deg)); }
    private static void rz(PoseStack pose, float deg) { pose.mulPose(Axis.ZP.rotationDegrees(deg)); }
}
