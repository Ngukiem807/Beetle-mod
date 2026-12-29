package com.example.beetle.core;

public enum Bloodline {
    //            tên                 cân   size  màu đột biến
    COMMON       ("Dòng thường",      1.00, 1.00, false),
    LONG_HORN    ("Dòng sừng dài",    0.98, 1.05, false),
    HEAVY_BODY   ("Dòng thân to",     1.08, 1.01, false),
    COLOR_MUTANT ("Dòng màu đột biến",0.95, 0.98, true);

    public final String label;
    public final double weightFactor, sizeFactor;
    public final boolean mutantColor;

    Bloodline(String label, double weightFactor, double sizeFactor, boolean mutantColor) {
        this.label = label; this.weightFactor = weightFactor;
        this.sizeFactor = sizeFactor; this.mutantColor = mutantColor;
    }
}
