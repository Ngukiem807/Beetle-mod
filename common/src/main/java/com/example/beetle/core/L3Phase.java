package com.example.beetle.core;

/** Ba pha sinh lý của ấu trùng tuổi 3. */
public enum L3Phase {
    EARLY("sơ kỳ"),            // dựng khung đầu và thân
    MID("trung kỳ"),           // tích mỡ, đạt đỉnh cân
    LATE("mạt kỳ, ngả vàng");  // ngừng ăn, thải sạch ruột, chuẩn bị đào kén

    public static final double MID_START = 0.30, LATE_START = 0.85;

    public final String label;

    L3Phase(String label) { this.label = label; }
}
