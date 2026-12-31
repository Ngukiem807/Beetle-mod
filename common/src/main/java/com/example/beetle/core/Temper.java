package com.example.beetle.core;

/** Độ bực của một con bọ: bị làm phiền liên tục thì kẹp kìm có thể kẹp trúng tay. */
public final class Temper {
    private static final double CALM_TICKS = 100; // mỗi 5 giây nguôi 1 điểm

    private double annoyance;

    public double level() { return annoyance; }

    public void disturb(double amount) { annoyance = Math.min(8, annoyance + amount); }

    public void calm(int ticks) { annoyance = Math.max(0, annoyance - ticks / CALM_TICKS); }

    /** Xác suất kẹp ở lần làm phiền này: chỉ kẹp kìm chưa buộc, sau khi đã bực quá 2 điểm. */
    public double pinchChance(Species s, boolean male, boolean tied) {
        if (!s.isStag() || tied || annoyance <= 2) return 0;
        double p = Math.min(0.8, (annoyance - 2) * 0.2);
        return male ? p : p * 0.5;
    }

    /** Sát thương (1 = nửa tim): kìm càng lớn kẹp càng đau. */
    public static float pinchDamage(double sizeMm, boolean male) {
        return (float) ((1 + Math.max(0, sizeMm - 30) / 60) * (male ? 1 : 0.6));
    }
}
