package com.example.beetle.core;

/** Đường đào hang của ấu trùng trong khối mùn, toạ độ 0..1, tất định theo cá thể và thời gian. */
public final class Burrow {
    private Burrow() {}

    /** @return {x, y, z}; y = 0 là đáy hũ, ấu trùng ở phần dưới lâu hơn phần trên */
    public static double[] path(int seed, double time) {
        double a = (seed & 1023) / 163.0, b = ((seed >>> 10) & 1023) / 163.0;
        double x = 0.5 + 0.38 * Math.sin(time * 0.0071 + a) + 0.04 * Math.sin(time * 0.031 + b);
        double z = 0.5 + 0.38 * Math.cos(time * 0.0053 + b) + 0.04 * Math.cos(time * 0.037 + a);
        double s = 0.5 + 0.5 * Math.sin(time * 0.0033 + a * 0.7);
        double y = 0.10 + 0.68 * s * s;
        return new double[]{x, y, z};
    }
}
