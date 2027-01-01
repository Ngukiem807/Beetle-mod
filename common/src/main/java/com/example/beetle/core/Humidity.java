package com.example.beetle.core;

/**
 * Bay hơi theo "độ thiếu hụt áp suất hơi" (VPD): trời nóng và không khí khô thì giá thể mất nước nhanh,
 * mát và ẩm thì gần như giữ nguyên. Đơn vị: % ẩm giá thể mất mỗi ngày thật.
 */
public final class Humidity {
    private Humidity() {}

    private static final double K = 0.49; // 22°C, không khí 65% -> khoảng 0,45%/ngày

    /** Áp suất hơi bão hoà (kPa), công thức Tetens. */
    public static double saturation(double temp) { return 0.6108 * Math.exp(17.27 * temp / (temp + 237.3)); }

    /** @param exposure độ hở: 1 hũ có lỗ khí, 0,35 hũ cất kín, 1,3 hộp mở rộng */
    public static double loss(double temp, double airRh, double exposure) {
        double deficit = saturation(temp) * Math.max(0.03, 1 - airRh / 100);
        return K * deficit * exposure;
    }
}
