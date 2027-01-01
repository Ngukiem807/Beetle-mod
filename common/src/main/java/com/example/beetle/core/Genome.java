package com.example.beetle.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Bộ gene của một cá thể, mỗi locus hai alen (một từ mẹ, một từ bố).
 * Kích thước là đa gene cộng gộp (6 locus) nên phải chọn giống nhiều đời mới "ép" được size kỷ lục.
 * Mắt, màu, dáng sừng di truyền kiểu Mendel: alen đứng trước trong enum là trội.
 */
public final class Genome {
    public enum Eye {
        BLACK("Đen", 0.05f, 0.04f, 0.04f), ORANGE("Cam", 1.0f, 0.55f, 0.05f),
        RED("Đỏ", 0.85f, 0.06f, 0.06f), WHITE("Trắng", 0.95f, 0.95f, 0.9f);

        public final String label;
        public final float r, g, b;
        Eye(String label, float r, float g, float b) { this.label = label; this.r = r; this.g = g; this.b = b; }
    }

    /** r, g, b: hệ số nhân lên texture khi vẽ. MUTANT dùng texture đột biến riêng của loài. */
    public enum Color {
        NORMAL("Thường", 1f, 1f, 1f), BLACK("Hắc hoá", 0.35f, 0.33f, 0.36f),
        RED("Đỏ", 1.35f, 0.6f, 0.5f), AMBER("Hổ phách", 1.45f, 1.05f, 0.45f),
        MUTANT("Ánh kim đột biến", 1f, 1f, 1f);

        public final String label;
        public final float r, g, b;
        Color(String label, float r, float g, float b) { this.label = label; this.r = r; this.g = g; this.b = b; }
    }

    public enum Horn {
        NORMAL("Chuẩn"), WIDE("Xoè rộng"), HOOKED("Cong móc"), SPLIT("Chẻ ngọn");

        public final String label;
        Horn(String label) { this.label = label; }
    }

    private static final int SIZE = 0, SIZE_LOCI = 6, HORN = 12, BUILD = 14, EYE = 16, COLOR = 18, SHAPE = 20,
            LETHAL = 22, LENGTH = 24;
    private final int[] a = new int[LENGTH];

    private Genome() {}

    /** Gene trung tính, dùng khi chưa có dữ liệu. */
    public static Genome average() {
        Genome g = new Genome();
        for (int i = SIZE; i < HORN; i++) g.a[i] = i % 3 == 0 ? 1 : (i % 2);
        g.a[HORN] = g.a[HORN + 1] = 2;
        g.a[BUILD] = g.a[BUILD + 1] = 1;
        return g;
    }

    /** Quần thể hoang dã: size tiềm năng thấp-trung bình, gene lạ rất hiếm. */
    public static Genome wild(Random r) {
        Genome g = new Genome();
        for (int i = SIZE; i < HORN; i++) {
            double x = r.nextDouble();
            g.a[i] = x < 0.45 ? 0 : x < 0.85 ? 1 : 2;
        }
        for (int i = HORN; i < HORN + 2; i++) g.a[i] = clamp((int) Math.round(2 + r.nextGaussian() * 0.8), 0, 4);
        for (int i = BUILD; i < BUILD + 2; i++) g.a[i] = r.nextInt(2) + r.nextInt(2);
        for (int i = 0; i < 2; i++) {
            g.a[EYE + i] = pick(r, 0.01, 0.01, 0.005);
            g.a[COLOR + i] = pick(r, 0.01, 0.01, 0.008, 0.015);
            g.a[SHAPE + i] = pick(r, 0.02, 0.015, 0.004);
        }
        // gene chết lặn: hiếm, cá thể trưởng thành hoang dã chỉ có thể mang một alen
        for (int i = LETHAL; i < LENGTH; i++) g.a[i] = r.nextDouble() < 0.03 ? 1 : 0;
        if (g.lethalHomozygous()) g.a[LETHAL + 1] = 0;
        return g;
    }

    /** Hai alen chết: ấu trùng sẽ chết non. */
    public boolean lethalHomozygous() { return a[LETHAL] == 1 && a[LETHAL + 1] == 1; }
    /** Mang ít nhất một alen chết (chỉ kính hiển vi mới thấy). */
    public boolean lethalCarrier() { return a[LETHAL] == 1 || a[LETHAL + 1] == 1; }

    private static int pick(Random r, double... rare) {
        double x = r.nextDouble();
        for (int i = 0; i < rare.length; i++) {
            if (x < rare[i]) return i + 1;
            x -= rare[i];
        }
        return 0;
    }

    /** Lai: mỗi locus lấy ngẫu nhiên một alen của mẹ và một của bố, kèm đột biến hiếm. */
    public static Genome cross(Genome mother, Genome father, Random r) {
        Genome g = new Genome();
        for (int i = 0; i < LENGTH; i += 2) {
            g.a[i] = mother.a[i + r.nextInt(2)];
            g.a[i + 1] = father.a[i + r.nextInt(2)];
        }
        for (int i = 0; i < LENGTH; i++) {
            if (i < HORN) {
                if (r.nextDouble() < 0.02) g.a[i] = clamp(g.a[i] + (r.nextBoolean() ? 1 : -1), 0, 2);
            } else if (i < BUILD) {
                if (r.nextDouble() < 0.02) g.a[i] = clamp(g.a[i] + (r.nextBoolean() ? 1 : -1), 0, 4);
            } else if (i >= LETHAL) {
                if (r.nextDouble() < 0.002) g.a[i] = 1;
            } else if (i >= EYE && r.nextDouble() < 0.004) { // đột biến mới phát sinh
                int alleles = i < COLOR ? Eye.values().length : i < SHAPE ? Color.values().length : Horn.values().length;
                g.a[i] = 1 + r.nextInt(alleles - 1);
            }
        }
        return g;
    }

    /** Tiềm năng kích thước 0..1. */
    public double sizeScore() {
        int sum = 0;
        for (int i = SIZE; i < SIZE + SIZE_LOCI * 2; i++) sum += a[i];
        return sum / (SIZE_LOCI * 4.0);
    }

    /** Gene sừng/kìm dài 0..1. */
    public double hornScore() { return (a[HORN] + a[HORN + 1]) / 8.0; }
    /** Gene thân mập 0..1. */
    public double buildScore() { return (a[BUILD] + a[BUILD + 1]) / 4.0; }

    public Eye eye() { return Eye.values()[Math.min(a[EYE], a[EYE + 1])]; }
    public Color color() { return Color.values()[Math.min(a[COLOR], a[COLOR + 1])]; }
    public Horn hornShape() { return Horn.values()[Math.min(a[SHAPE], a[SHAPE + 1])]; }

    /** Gene lặn đang mang nhưng không biểu hiện. */
    public List<String> carried() {
        List<String> out = new ArrayList<>();
        if (a[EYE] != a[EYE + 1]) out.add("mắt " + Eye.values()[Math.max(a[EYE], a[EYE + 1])].label);
        if (a[COLOR] != a[COLOR + 1]) out.add("màu " + Color.values()[Math.max(a[COLOR], a[COLOR + 1])].label);
        if (a[SHAPE] != a[SHAPE + 1]) out.add("sừng " + Horn.values()[Math.max(a[SHAPE], a[SHAPE + 1])].label);
        return out;
    }

    public Genome copy() {
        Genome g = new Genome();
        System.arraycopy(a, 0, g.a, 0, LENGTH);
        return g;
    }

    /** Đặt cả hai alen (thuần chủng), dùng cho mẫu trưng bày và đọc dữ liệu cũ. */
    public Genome with(Eye v) { a[EYE] = a[EYE + 1] = v.ordinal(); return this; }
    public Genome with(Color v) { a[COLOR] = a[COLOR + 1] = v.ordinal(); return this; }
    public Genome with(Horn v) { a[SHAPE] = a[SHAPE + 1] = v.ordinal(); return this; }
    public Genome withHorn(int allele) { a[HORN] = a[HORN + 1] = clamp(allele, 0, 4); return this; }
    public Genome withBuild(int allele) { a[BUILD] = a[BUILD + 1] = clamp(allele, 0, 2); return this; }
    public Genome withSize(int allele) {
        for (int i = SIZE; i < HORN; i++) a[i] = clamp(allele, 0, 2);
        return this;
    }

    public String encode() {
        StringBuilder s = new StringBuilder(LENGTH);
        for (int v : a) s.append(v);
        return s.toString();
    }

    public static Genome decode(String s) {
        if (s.length() == LETHAL) s += "00"; // bản trước chưa có gene chết
        if (s.length() != LENGTH) return average();
        Genome g = new Genome();
        for (int i = 0; i < LENGTH; i++) g.a[i] = s.charAt(i) - '0';
        // chặn dữ liệu sai gây tràn enum
        for (int i = EYE; i < EYE + 2; i++) g.a[i] = clamp(g.a[i], 0, Eye.values().length - 1);
        for (int i = COLOR; i < COLOR + 2; i++) g.a[i] = clamp(g.a[i], 0, Color.values().length - 1);
        for (int i = SHAPE; i < SHAPE + 2; i++) g.a[i] = clamp(g.a[i], 0, Horn.values().length - 1);
        return g;
    }

    private static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }
}
