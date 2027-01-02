package com.example.beetle.client;

import com.example.beetle.core.BeetleData;
import com.example.beetle.core.Stage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;

import java.util.Locale;

/**
 * Hoạt ảnh chuyển giai đoạn: nở trứng, lột xác, hoá nhộng, vũ hoá.
 * Chạy trong vài ngày sinh học đầu của giai đoạn mới (khoảng 1 phút rưỡi trong game).
 */
final class MoltAnimation {
    private MoltAnimation() {}

    static final double WINDOW = 4;

    /** Tiến độ 0..1 của hiệu ứng chuyển giai đoạn, -1 nếu không có gì đang diễn ra. */
    static float progress(BeetleData b) { return progress(b, 0); }

    /** @param since số ngày sinh học trôi qua từ lần cuối client nhận dữ liệu (thực thể ít đồng bộ). */
    static float progress(BeetleData b, double since) {
        double days = b.stageDays + since;
        if (!b.isAlive() || days >= WINDOW) return -1;
        return switch (b.stage) {
            case L1, L2, L3, PREPUPA, PUPA, TENERAL -> (float) (days / WINDOW);
            default -> -1;
        };
    }

    /** Nhộng thỉnh thoảng ngọ nguậy bụng. */
    static void twitch(PoseStack pose, BeetleData b, float time) {
        if (b.stage != Stage.PUPA || !b.isAlive()) return;
        float t = (time + Math.floorMod(b.id.hashCode(), 200)) % 180;
        if (t < 24) pose.mulPose(Axis.YP.rotationDegrees(Mth.sin(t * 1.3f) * 9));
    }

    private static String adultRig(BeetleData b) {
        return b.species.name().toLowerCase(Locale.ROOT) + (b.sex == BeetleData.Sex.MALE ? "_m" : "_f");
    }

    /**
     * Vẽ thay cho mô hình thường. Pose đã dời tới chỗ con vật và quay đúng hướng, chưa thu phóng.
     * @param s tỉ lệ vẽ của mô hình giai đoạn hiện tại
     */
    static void render(PoseStack pose, MultiBufferSource buffers, BeetleData b, float p, float s, float time,
                       int light, int overlay) {
        float wriggle = Mth.sin(time * 0.6f) * (1 - p);
        switch (b.stage) {
            case L1 -> { // vỏ trứng nứt đôi, ấu trùng ngọ nguậy chui ra
                if (p < 0.9f) {
                    for (int side = -1; side <= 1; side += 2) {
                        part(pose, buffers, "egg", "egg", side * s * 0.22f * p, 0, -s * 0.1f, 0, side * 70 * p,
                                s * 0.35f, s * 0.7f * (1 - 0.4f * p), s * 0.7f, time, 0, 0, light, overlay);
                    }
                }
                float grow = s * (0.35f + 0.65f * p);
                part(pose, buffers, "larva", "l1", 0, s * 0.08f * (1 - p), 0, wriggle * 30, 0,
                        grow, grow, grow, time, 1, 0, light, overlay);
            }
            case L2, L3 -> { // lột xác: tấm da cũ tụt về sau, mảnh đầu cũ rơi ra, thân mới phập phồng
                String old = b.stage == Stage.L2 ? "l1" : "l2";
                float len = BeetleRig.get("larva").length() * s;
                part(pose, buffers, "larva", old, 0, 0, -len * 0.75f * p, 0, 0,
                        s * (0.95f - 0.35f * p), s * (0.85f - 0.65f * p), s * (0.9f - 0.4f * p), time, 0, 0, light, overlay);
                part(pose, buffers, "egg", "egg", s * 0.18f * p, s * 0.25f * (1 - p), len * 0.55f + s * 0.1f * p,
                        0, 200 * p, s * 0.28f, s * 0.22f, s * 0.22f, time, 0, 0, light, overlay);
                float pulse = 1 + 0.14f * Mth.sin(time * 0.45f) * (1 - p);
                float grow = s * (0.8f + 0.2f * p);
                part(pose, buffers, "larva", b.stage.name().toLowerCase(Locale.ROOT), 0, 0, 0, wriggle * 12, 0,
                        grow / pulse, grow * pulse, grow, time, 0.6f, 0, light, overlay);
            }
            case PREPUPA -> part(pose, buffers, "larva", "prepupa", 0, 0, 0, wriggle * 25, wriggle * 10,
                    s, s, s * (1 - 0.15f * p), time, 0.5f, 0, light, overlay);
            case PUPA -> { // hoá nhộng: da ấu trùng tuột dần về đuôi, lộ thân nhộng
                float len = BeetleRig.get(adultRig(b)).length() * s;
                if (p < 0.92f) {
                    part(pose, buffers, "larva", "prepupa", 0, 0, -len * 0.55f * p, 0, 0,
                            s * 0.9f, s * (0.9f - 0.75f * p), s * (1 - 0.75f * p), time, 0, 0, light, overlay);
                }
                float grow = s * (0.75f + 0.25f * p);
                part(pose, buffers, adultRig(b), "pupa", 0, s * 0.02f, len * 0.08f * (1 - p), wriggle * 16, 0,
                        grow, grow, grow, time, 0, 0, light, overlay);
            }
            case TENERAL -> { // vũ hoá: vỏ nhộng tách đôi, bọ non trồi lên và bơm căng cánh
                if (p < 0.85f) {
                    for (int side = -1; side <= 1; side += 2) {
                        part(pose, buffers, adultRig(b), "pupa", side * s * 0.16f * p, 0, -s * 0.05f * p, 0, side * 65 * p,
                                s * 0.55f, s * (1 - 0.45f * p), s, time, 0, 0, light, overlay);
                    }
                }
                float rise = Math.min(1, p * 1.6f);
                float open = p > 0.35f && p < 0.85f ? Mth.sin((p - 0.35f) * 2 * Mth.PI) : 0;
                part(pose, buffers, adultRig(b), "teneral", 0, -(1 - rise) * s * 0.1f, 0, wriggle * 8, 0,
                        s, s * (0.65f + 0.35f * rise), s, time, 1 - rise, Math.max(0, open), light, overlay);
            }
            default -> { }
        }
    }

    private static void part(PoseStack pose, MultiBufferSource buffers, String rig, String variant,
                             float x, float y, float z, float yaw, float roll, float sx, float sy, float sz,
                             float time, float walk, float open, int light, int overlay) {
        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.mulPose(Axis.ZP.rotationDegrees(roll));
        pose.scale(sx, sy, sz);
        BeetleRig.get(rig).render(pose, buffers, light, overlay,
                new BeetleRig.Anim(time, walk, time * 0.2f, open, false, false), variant);
        pose.popPose();
    }
}
