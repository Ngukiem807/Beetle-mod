package com.example.beetle.core;

/** Đường nhiệt của mẻ mùn ủ: tăng tới 50°C trong 2 ngày rồi nguội dần, chín sau 14 ngày. */
public final class Fermentation {
    private Fermentation() {}

    public static final double PEAK_DAY = 2, READY_DAY = 14, PEAK_TEMP = 50;

    public static double temperature(double day, double ambient) {
        if (day < PEAK_DAY) return ambient + (PEAK_TEMP - ambient) * (day / PEAK_DAY);
        return ambient + (PEAK_TEMP - ambient) * Math.exp(-(day - PEAK_DAY) / 5);
    }

    public static boolean ready(double day) { return day >= READY_DAY; }
}
